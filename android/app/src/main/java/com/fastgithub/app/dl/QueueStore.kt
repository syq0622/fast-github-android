package com.fastgithub.app.dl

import android.content.Context
import android.util.Base64

/**
 * 下载队列落盘：进程被系统杀掉（后台清理、内存紧张）后，队列和进度不该凭空消失。
 *
 * 只存"还没下完"的任务；下次进 app 时以「已暂停」的形态出现在队列里，
 * 用户点继续就能接着下（.part 文件还在，靠续传接着走）。
 */
object QueueStore {

    private const val SP = "download_queue"
    private const val KEY = "pending_v1"

    fun save(ctx: Context, list: List<JobState>) {
        val keep = list.filter {
            it.status == JobStatus.QUEUED || it.status == JobStatus.RUNNING ||
                    it.status == JobStatus.PAUSED || it.status == JobStatus.STOPPED ||
                    it.status == JobStatus.FAILED
        }
        val sb = StringBuilder()
        for (j in keep) {
            sb.append(j.id).append('|')
                .append(enc(j.name)).append('|')
                .append(enc(j.url)).append('|')
                .append(enc(j.path)).append('|')
                .append(j.sha).append('|')
                .append(j.total).append('|')
                .append(enc(j.repo)).append('|')
                .append(j.status.name).append('\n')
        }
        ctx.applicationContext.getSharedPreferences(SP, Context.MODE_PRIVATE)
            .edit().putString(KEY, sb.toString()).apply()
    }

    fun load(ctx: Context): List<JobState> {
        val raw = ctx.applicationContext.getSharedPreferences(SP, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        val out = ArrayList<JobState>()
        for (line in raw.lineSequence()) {
            if (line.isBlank()) continue
            val p = line.split('|')
            if (p.size < 8) continue
            val url = dec(p[2])
            if (url.isBlank()) continue
            out.add(
                JobState(
                    id = p[0].toLongOrNull() ?: continue,
                    name = dec(p[1]),
                    total = p[5].toLongOrNull() ?: -1L,
                    done = 0,
                    bps = 0.0,
                    // 恢复成暂停态：不偷偷跑掉用户的流量，要他自己点继续
                    status = JobStatus.PAUSED,
                    err = "上次没下完，点继续接着下",
                    path = dec(p[3]),
                    url = url,
                    sha = p[4],
                    repo = dec(p[6])
                )
            )
            if (out.size >= 50) break
        }
        return out
    }

    fun clear(ctx: Context) {
        ctx.applicationContext.getSharedPreferences(SP, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    private fun enc(s: String): String =
        Base64.encodeToString(s.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun dec(s: String): String = try {
        String(Base64.decode(s, Base64.NO_WRAP), Charsets.UTF_8)
    } catch (e: Exception) {
        ""
    }
}
