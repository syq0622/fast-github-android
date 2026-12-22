package com.fastgithub.app.dl

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/**
 * 把下好的文件另存到系统的「下载」目录。
 *
 * 应用自己的下载目录在 Android/data/… 下面，普通文件管理器（尤其 Android 11 以后）
 * 根本进不去，用户找不到文件就会觉得"没下下来"。这里复制一份到 Download/FastGitHub，
 * 用系统的「文件」「下载」都能直接看到。
 */
object Saver {

    private const val SUB_DIR = "FastGitHub"

    data class SaveResult(val ok: Boolean, val where: String = "", val why: String = "")

    /** 复制到系统下载目录；失败时带上真实原因，别再让用户去猜「存储权限」 */
    fun exportToDownloads(ctx: Context, src: File): SaveResult {
        if (!src.exists() || !src.isFile) return SaveResult(false, why = "源文件不在了")
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, src.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(src.name))
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + SUB_DIR)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return SaveResult(false, why = "系统没给下载目录的写入位置")
                resolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { it.copyTo(out, 256 * 1024) }
                } ?: return SaveResult(false, why = "打不开下载目录的输出流")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                // 重名时系统会自动改叫 name(1).apk：以实际落地名为准，别报一个不存在的文件名
                var real = src.name
                runCatching {
                    resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c ->
                            if (c.moveToFirst()) {
                                val n = c.getString(0)
                                if (!n.isNullOrBlank()) real = n
                            }
                        }
                }
                SaveResult(true, "下载/FastGitHub/" + real)
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    SUB_DIR
                ).apply { mkdirs() }
                val dst = File(dir, src.name)
                src.inputStream().use { input -> dst.outputStream().use { input.copyTo(it, 256 * 1024) } }
                SaveResult(true, "下载/FastGitHub/" + dst.name)
            }
        } catch (e: SecurityException) {
            SaveResult(false, why = "没有存储写入权限，请在系统设置里允许本应用访问文件")
        } catch (e: Exception) {
            SaveResult(false, why = (e.message ?: e.javaClass.simpleName))
        }
    }

    private fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "apk" -> "application/vnd.android.package-archive"
        "zip" -> "application/zip"
        "gz", "tgz" -> "application/gzip"
        "7z" -> "application/x-7z-compressed"
        "dmg" -> "application/x-apple-diskimage"
        "exe", "msi" -> "application/octet-stream"
        "txt", "md" -> "text/plain"
        else -> "application/octet-stream"
    }
}
