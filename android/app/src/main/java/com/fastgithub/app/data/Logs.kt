package com.fastgithub.app.data

import android.content.Context
import java.io.File

/**
 * 关键链路出错时的落盘记录。
 *
 * 这些地方以前是 `catch (_: Exception) {}`——失败得干干净净，用户在界面上只看到
 * 「没反应」，连个可导出的日志都没有。现在统一写进 crash.log（和崩溃共用，
 * 关于页可以一键发出去），并压到 128KB 以内。
 */
object Logs {
    private const val MAX = 128 * 1024

    fun w(ctx: Context?, tag: String, e: Throwable? = null, msg: String = "") {
        val c = ctx?.applicationContext ?: return
        runCatching {
            val f = File(c.filesDir, "crash.log")
            if (f.exists() && f.length() > MAX) f.writeText("")
            val line = buildString {
                append(java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.US)
                    .format(java.util.Date()))
                append(" [").append(tag).append("] ")
                if (msg.isNotBlank()) append(msg).append(' ')
                if (e != null) {
                    append(e.javaClass.simpleName).append(": ").append(e.message ?: "")
                    append('\n').append(android.util.Log.getStackTraceString(e))
                }
                append('\n')
            }
            f.appendText(line)
        }
    }
}
