package com.fastgithub.app.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

class HttpException(val code: Int, msg: String) : Exception(msg)

/** 所有网络请求的统一出口：超时、UA、Token、错误翻译都在这里。 */
object Hx {

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val formType = "application/x-www-form-urlencoded; charset=utf-8".toMediaType()

    @Volatile
    var proxyUrl: String = ""

    /** REST 入口，允许换成镜像前缀（例如 https://gh-proxy.com/https://api.github.com） */
    @Volatile
    var apiBase: String = "https://api.github.com"

    const val UA = "FastGitHub-Android/5.10.0"

    private val direct: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val proxyClients = HashMap<String, OkHttpClient>()

    /** 供下载器复用；带代理时单独建一个客户端（按地址缓存，避免每次请求都新建） */
    @Synchronized
    fun client(proxy: String = proxyUrl): OkHttpClient {
        if (proxy.isBlank()) return direct
        proxyClients[proxy]?.let { return it }
        val c = buildProxyClient(proxy)
        proxyClients[proxy] = c
        return c
    }

    private fun buildProxyClient(proxy: String): OkHttpClient {
        return try {
            val u = java.net.URI(proxy)
            val type = if (u.scheme != null && u.scheme.startsWith("socks")) Proxy.Type.SOCKS else Proxy.Type.HTTP
            val port = if (u.port > 0) u.port else if (type == Proxy.Type.SOCKS) 1080 else 8080
            OkHttpClient.Builder()
                .proxy(Proxy(type, InetSocketAddress(u.host, port)))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(40, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        } catch (e: Exception) {
            direct
        }
    }

    fun friendly(code: Int): String = when (code) {
        401 -> "HTTP 401：Token 无效或已过期"
        403 -> "HTTP 403：请求太频繁（未登录约 10 次/分钟），建议登录或稍后再试"
        404 -> "HTTP 404：没找到（仓库、版本或文件不存在）"
        422 -> "HTTP 422：参数被拒绝（仓库名或请求内容不合法）"
        429 -> "HTTP 429：触发限流，稍后再试"
        in 500..599 -> "HTTP $code：GitHub 服务端出错，稍后再试"
        else -> "HTTP $code"
    }

    fun get(url: String, token: String? = null, timeoutSec: Long = 25): String {
        val b = Request.Builder().url(url).header("User-Agent", UA)
        b.header("Accept", "application/vnd.github+json, text/html, */*")
        if (!token.isNullOrBlank()) b.header("Authorization", "Bearer $token")
        return exec(b.build(), timeoutSec)
    }

    /** 取网页（浏览器 UA，不带 Token）：API 被限流时用来兜底 */
    fun getWeb(url: String, timeoutSec: Long = 25): String {
        val b = Request.Builder().url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                        "Chrome/120.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
        return exec(b.build(), timeoutSec)
    }

    fun postForm(
        url: String,
        body: String,
        headers: Map<String, String> = emptyMap(),
        timeoutSec: Long = 25
    ): String {
        val b = Request.Builder().url(url).header("User-Agent", UA)
            .post(body.toRequestBody(formType))
        for ((k, v) in headers) b.header(k, v)
        return exec(b.build(), timeoutSec)
    }

    fun postJson(
        url: String,
        token: String,
        body: String,
        method: String = "POST",
        timeoutSec: Long = 30
    ): String {
        val rb = body.toRequestBody(jsonType)
        val b = Request.Builder().url(url).header("User-Agent", UA)
            .header("Accept", "application/vnd.github+json")
            .header("Authorization", "Bearer $token")
        if (method == "PATCH") b.patch(rb) else b.post(rb)
        return exec(b.build(), timeoutSec)
    }

    /** 按「代理 + 超时」缓存客户端：原来每次请求都 newBuilder().build()，连接池等于没用 */
    private val execClients = HashMap<String, OkHttpClient>()

    @Synchronized
    private fun clientFor(timeoutSec: Long): OkHttpClient {
        val key = proxyUrl + "|" + timeoutSec
        execClients[key]?.let { return it }
        val c = client().newBuilder()
            .readTimeout(timeoutSec, TimeUnit.SECONDS)
            .build()
        execClients[key] = c
        return c
    }

    private fun exec(req: Request, timeoutSec: Long): String {
        val c = clientFor(timeoutSec)
        try {
            c.newCall(req).execute().use { resp ->
                val text = resp.body?.string() ?: ""
                if (!resp.isSuccessful) throw HttpException(resp.code, friendly(resp.code))
                return text
            }
        } catch (e: HttpException) {
            throw e
        } catch (e: java.net.UnknownHostException) {
            throw HttpException(-1, "DNS 解析失败（域名可能被拦截）：" + req.url.host)
        } catch (e: java.net.SocketTimeoutException) {
            throw HttpException(-2, "连接超时：" + req.url.host + "，网络到 GitHub 不通")
        } catch (e: javax.net.ssl.SSLException) {
            throw HttpException(-3, "TLS 握手失败：" + (e.message ?: "可能被中间设备拦截"))
        } catch (e: java.io.IOException) {
            throw HttpException(-4, "网络错误：" + (e.message ?: "连接被重置"))
        }
    }

    /** 只取响应头里的文件大小（Range: bytes=0-0） */
    fun remoteSize(url: String): Long {
        val req = Request.Builder().url(url).header("User-Agent", UA)
            .header("Accept-Encoding", "identity")
            .header("Range", "bytes=0-0").build()
        client().newCall(req).execute().use { resp ->
            val cr = resp.header("Content-Range")
            if (cr != null) {
                val i = cr.lastIndexOf('/')
                if (i > 0) {
                    val n = cr.substring(i + 1).trim().toLongOrNull()
                    if (n != null) return n
                }
            }
            if (resp.code == 200) return resp.body?.contentLength() ?: -1
            return -1
        }
    }

    fun isHtmlError(contentType: String?, url: String): Boolean {
        if (contentType == null) return false
        if (!contentType.contains("text/html", ignoreCase = true)) return false
        val u = url.lowercase()
        return !(u.endsWith(".html") || u.endsWith(".htm") || u.endsWith(".shtml"))
    }
}
