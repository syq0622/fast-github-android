package com.fastgithub.app.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class Diag(
    val name: String,
    val host: String,
    val ok: Boolean,
    val ms: Long,
    val note: String
)

/**
 * 一键网络诊断：分别测 API、网页、raw 和每条加速通道，
 * 哪一段被挡了一眼就能看出来，不用再靠猜。
 */
object Diagnostics {

    fun run(mirrors: List<String>): List<Diag> {
        val out = ArrayList<Diag>()
        out.add(probe("GitHub API", Hx.apiBase.trimEnd('/') + "/rate_limit"))
        out.add(probe("GitHub 网页", "https://github.com/trending"))
        out.add(probe("raw 文件", "https://raw.githubusercontent.com/octocat/Hello-World/master/README"))
        for (m in mirrors) {
            out.add(
                probe(
                    "通道 " + Mirrors.short(m),
                    Mirrors.combine(m, "https://raw.githubusercontent.com/octocat/Hello-World/master/README")
                )
            )
        }
        return out
    }

    private fun probe(name: String, url: String): Diag {
        val host = try { java.net.URI(url).host ?: url } catch (e: Exception) { url }
        val start = System.currentTimeMillis()
        val client: OkHttpClient = Hx.client().newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        return try {
            val req = Request.Builder().url(url).header("User-Agent", Hx.UA).get().build()
            client.newCall(req).execute().use { r ->
                val ms = System.currentTimeMillis() - start
                // 200 但返回网页，等于"通了个假通"：通道挂掉时中转会回占位页
                val fake = r.isSuccessful && Hx.isHtmlError(r.header("Content-Type"), url)
                Diag(
                    name, host, r.isSuccessful && !fake, ms,
                    if (fake) "HTTP ${r.code} 但返回的是网页" else "HTTP ${r.code}"
                )
            }
        } catch (e: java.net.UnknownHostException) {
            Diag(name, host, false, System.currentTimeMillis() - start, "DNS 解析失败（域名被拦）")
        } catch (e: java.net.SocketTimeoutException) {
            Diag(name, host, false, System.currentTimeMillis() - start, "连接超时")
        } catch (e: javax.net.ssl.SSLException) {
            Diag(name, host, false, System.currentTimeMillis() - start, "TLS 被拦截：" + (e.message ?: ""))
        } catch (e: Exception) {
            Diag(name, host, false, System.currentTimeMillis() - start, e.message ?: e.javaClass.simpleName)
        }
    }
}
