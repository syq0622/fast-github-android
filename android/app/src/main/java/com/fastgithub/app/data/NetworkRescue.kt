package com.fastgithub.app.data

import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 网络检查：访问 GitHub 失败时，不甩一句报错，而是按顺序自己试一遍，
 * 任何一步通了就停，并把配置写回去：
 *   1 直连 API        能用就别动用户配置，问题在别处
 *   2 换通道          先看下载通道通不通（很多情况下只有接口挂）
 *   3 通道套 API      把接口也指向一条能通的中转入口
 *   4 结论            都不通才让用户动手
 *
 * 只做「直连 / 公共镜像通道」两种方式，不做也不接受任何本机代理配置。
 */
object NetworkRescue {

    enum class State { WAIT, RUN, OK, FAIL }

    data class Step(val title: String, val detail: String, val state: State)
    data class Result(val steps: List<Step>, val apiBase: String, val channel: String)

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

    /**
     * 一个地址能不能用。文件探测必须验"拿到的真是文件"：
     * 只判 200 + 有字节的话，中转的 HTML 提示页也会被当成可用通道。
     */
    private fun ok(url: String, file: Boolean = false): Boolean = try {
        val req = Request.Builder().url(url).header("User-Agent", Hx.UA).build()
        quick().newCall(req).execute().use { r ->
            if (!r.isSuccessful) false
            else if (!file) true
            else {
                val input = r.body?.byteStream() ?: return false
                val buf = ByteArray(8 * 1024)
                val n = input.read(buf)
                input.close()
                if (n <= 0) false
                else {
                    // 探测文件固定是一个 zip 包，拿到 HTML 页或空壳就判死
                    val head = String(buf, 0, minOf(n, 4), Charsets.ISO_8859_1)
                    !Hx.isHtmlError(r.header("Content-Type"), url) && !head.trimStart().startsWith("<")
                }
            }
        }
    } catch (_: Exception) {
        false
    }

    /** 逐步执行，每步开始/结束都回调，UI 直接照着画进度。 */
    fun run(
        channels: List<String>,
        onStep: (Int, Step) -> Unit
    ): Result {
        val steps = ArrayList<Step>()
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
        var i = push("直连 GitHub", "正在访问 api.github.com…", State.RUN)
        if (ok(PROBE_API)) {
            update(i, "直连正常，问题不在网络", State.OK)
            return Result(steps.toList(), "https://api.github.com", "")
        }
        update(i, "直连没通（超时或被重置）", State.FAIL)

        // 2. 通道能不能取文件
        i = push("测试加速通道", "逐个试下载通道，最多 4 条…", State.RUN)
        var goodChannel = ""
        var tried = 0
        for (ch in channels) {
            if (ch == "DIRECT") continue
            if (tried >= 4) break
            tried++
            if (ok(Mirrors.combine(ch, PROBE_FILE), file = true)) {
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
        i = push("接口走中转入口", "把接口地址指到通道上再试一次…", State.RUN)
        var apiThrough = ""
        if (goodChannel.isNotBlank()) {
            // 直接拿候选地址试探，不动全局 Hx.apiBase：
            // 检查跑着的时候用户可能正在搜索，改全局会把别人的请求也带偏
            val candidate = goodChannel.trimEnd('/') + "/https://api.github.com"
            if (ok(candidate + "/rate_limit")) apiThrough = candidate
        }
        if (apiThrough.isNotBlank()) {
            update(i, "接口已可经中转入口访问", State.OK)
            return Result(steps.toList(), apiThrough, goodChannel)
        }
        update(i, if (goodChannel.isBlank()) "没有可用通道，跳过" else "这条通道不转发接口请求", State.FAIL)

        // 4. 结论
        i = push("结论", "直连和通道都没通", State.FAIL)
        update(i, "建议：换个网络（Wi-Fi / 流量互换）后重试，或在设置里换一条通道", State.FAIL)
        return Result(steps.toList(), "", goodChannel)
    }
}
