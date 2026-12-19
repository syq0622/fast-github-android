package com.fastgithub.app.data

import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 国产网络自救：抓不到 GitHub 时，不甩一句报错，而是按顺序自己试一遍。
 * 顺序是「改动最小 → 改动最大」，任何一步通了就停，并把配置真正写回去：
 *   1 直连 API        能用就别动用户配置，问题在别处
 *   2 换通道          先看通道层通不通（很多情况下只有网页挂）
 *   3 通道套 API      把 api 走一条能通的通道，最难被墙的一条路
 *   4 本机代理        试常见的 7890/7891/10809，Clash/v2ray 开着就直接用
 *   5 结论            都不通才让用户动手
 */
object NetworkRescue {

    enum class State { WAIT, RUN, OK, FAIL }

    data class Step(val title: String, val detail: String, val state: State)
    data class Result(val steps: List<Step>, val apiBase: String, val channel: String, val proxy: String)

    private const val PROBE_API = "https://api.github.com/rate_limit"
    private const val PROBE_FILE =
        "https://github.com/octocat/Hello-World/archive/refs/heads/master.zip"

    private fun quick(): okhttp3.OkHttpClient {
        val b = okhttp3.OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(false)
        return b.build()
    }

    private fun ok(url: String, bytes: Boolean = false): Boolean = try {
        val req = Request.Builder().url(url).header("User-Agent", Hx.UA).build()
        quick().newCall(req).execute().use { r ->
            if (!r.isSuccessful) false
            else if (!bytes) true
            else {
                val input = r.body?.byteStream() ?: return false
                val buf = ByteArray(8 * 1024)
                val n = input.read(buf)
                input.close()
                n > 0
            }
        }
    } catch (_: Exception) {
        false
    }

    /**
     * 逐步执行，每步开始/结束都回调，UI 直接照着画进度。
     * 返回最后可用的配置（apiBase / channel / proxy），没救回来则为空串。
     */
    fun run(
        channels: List<String>,
        proxyNow: String,
        onStep: (Int, Step) -> Unit
    ): Result {
        val steps = ArrayList<Step>()
        val apiBaseBefore = Hx.apiBase
        val proxyBefore = Hx.proxyUrl
        fun push(title: String, detail: String, s: State): Int {
            steps.add(Step(title, detail, s))
            val i = steps.size - 1
            onStep(i, steps[i])
            return i
        }
        fun update(i: Int, detail: String, s: State) {
            steps[i] = steps[i].copy(detail = detail, state = s)
            onStep(i, steps[i])
        }

        // 1. 直连
        var i = push("直连 GitHub API", "正在请求 api.github.com…", State.RUN)
        if (ok(PROBE_API)) {
            update(i, "直连正常，问题不在网络层", State.OK)
            return Result(steps.toList(), "https://api.github.com", "", "")
        }
        update(i, "直连不通（超时或被重置）", State.FAIL)

        // 2. 通道能不能取文件
        i = push("测试加速通道", "逐个试下载通道，最多 4 条…", State.RUN)
        var goodChannel = ""
        var tried = 0
        for (ch in channels) {
            if (ch == "DIRECT") continue
            if (tried >= 4) break
            tried++
            if (ok(Mirrors.combine(ch, PROBE_FILE), bytes = true)) {
                goodChannel = ch
                break
            }
        }
        if (goodChannel.isBlank()) {
            update(i, "试过的通道都没通", State.FAIL)
        } else {
            update(i, "可用通道：" + Mirrors.short(goodChannel), State.OK)
        }

        // 3. 用通道套 API
        i = push("通道套 API 入口", "把 API 也走通道，绕开直连限制…", State.RUN)
        var apiThrough = ""
        if (goodChannel.isNotBlank()) {
            val candidate = goodChannel.trimEnd('/') + "/https://api.github.com"
            Hx.apiBase = candidate
            if (ok(candidate + "/rate_limit")) {
                apiThrough = candidate
            }
        }
        if (apiThrough.isNotBlank()) {
            update(i, "API 已可经通道访问", State.OK)
            return Result(steps.toList(), apiThrough, goodChannel, "")
        }
        Hx.apiBase = apiBaseBefore
        update(i, if (goodChannel.isBlank()) "没有可用通道，跳过" else "通道不转发 API 请求", State.FAIL)

        // 4. 本机代理
        i = push("探测本机代理", "试 7890 / 7891 / 10809 这几个常用端口…", State.RUN)
        var goodProxy = ""
        if (proxyNow.isNotBlank()) {
            Hx.proxyUrl = proxyNow
            if (ok(PROBE_API)) goodProxy = proxyNow
        }
        if (goodProxy.isBlank()) {
            for (p in listOf("http://127.0.0.1:7890", "http://127.0.0.1:7891", "socks5://127.0.0.1:10809")) {
                Hx.proxyUrl = p
                if (ok(PROBE_API)) {
                    goodProxy = p
                    break
                }
            }
        }
        Hx.proxyUrl = proxyBefore
        if (goodProxy.isNotBlank()) {
            update(i, "发现可用代理：$goodProxy", State.OK)
            return Result(steps.toList(), "https://api.github.com", goodChannel, goodProxy)
        }
        update(i, "本机没有在跑常用代理", State.FAIL)

        // 5. 结论
        i = push("结论", "四条路都不通，需要手动处理", State.FAIL)
        update(i, "建议：开代理填到设置里，或换一个能用的通道后重试", State.FAIL)
        return Result(steps.toList(), "", goodChannel, "")
    }
}
