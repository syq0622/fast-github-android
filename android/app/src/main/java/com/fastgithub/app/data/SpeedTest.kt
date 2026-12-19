package com.fastgithub.app.data

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 通道测速：并发探一遍每条加速通道，看谁能通、响应多快。
 * 国内用 GitHub 最大的不确定性就在这一层——同一条 gh-proxy 今天能用明天 404，
 * 手动试一遍要好几分钟，这里一次给出排名。
 */
object SpeedTest {

    data class Result(
        val channel: String,
        val ok: Boolean,
        val ms: Long,
        val bytes: Long,
        val err: String = ""
    ) {
        val kbps: Double
            get() = if (ms <= 0) 0.0 else bytes / 1024.0 / (ms / 1000.0)
    }

    /** 1.8MB 的公开仓库压缩包：足够看出带宽量级，又不至于耗流量太多 */
    private const val PROBE_URL =
        "https://github.com/octocat/Hello-World/archive/refs/heads/master.zip"

    private const val MAX_BYTES = 512 * 1024

    private fun client(): OkHttpClient {
        val b = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(false)
        return try {
            val p = Hx.proxyUrl
            if (p.isBlank()) b.build() else Hx.client(p).newBuilder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
        } catch (_: Exception) {
            b.build()
        }
    }

    fun probe(channel: String): Result {
        val url = Mirrors.combine(channel, PROBE_URL)
        val t0 = System.currentTimeMillis()
        return try {
            val req = Request.Builder().url(url).header("User-Agent", Hx.UA).build()
            client().newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result(channel, false, System.currentTimeMillis() - t0, 0, "HTTP ${resp.code}")
                }
                var got = 0L
                val buf = ByteArray(32 * 1024)
                val input = resp.body?.byteStream()
                    ?: return Result(channel, false, 0, 0, "空响应")
                while (got < MAX_BYTES) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    got += n
                }
                input.close()
                val ms = System.currentTimeMillis() - t0
                if (ms > 9000) Result(channel, false, ms, got, "太慢，超时")
                else Result(channel, true, ms, got)
            }
        } catch (e: Exception) {
            Result(channel, false, System.currentTimeMillis() - t0, 0, e.message ?: "连接失败")
        }
    }

    /** 直连也一起测；返回按「能通优先、再按速度」排好序的结果 */
    fun probeAll(channels: List<String>, onEach: (Result) -> Unit = {}): List<Result> {
        val results = channels.map { ch ->
            val r = probe(ch)
            onEach(r)
            r
        }
        return results.sortedWith(
            compareBy<Result>({ if (it.ok) 0 else 1 }, { if (it.kbps > 0) -(it.kbps) else 0.0 })
        )
    }

    fun fastest(rs: List<Result>): Result? = rs.firstOrNull { it.ok }
}
