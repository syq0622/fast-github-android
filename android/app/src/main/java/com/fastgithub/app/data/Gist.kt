package com.fastgithub.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class SyncResult(
    val ok: Boolean,
    val message: String,
    val gistId: String = "",
    val url: String = ""
)

/**
 * 私有 Gist 同步。三个文件原样上传，桌面版读同一份，手机和 PC 可以互相同步。
 */
object Gist {

    private const val API = "https://api.github.com"
    private const val MARKER = "极速 GitHub 收藏与记录"
    private val FILES = listOf("favorites.txt", "installed.txt", "history.txt")

    private fun read(ctx: Context, name: String): String =
        try { File(ctx.filesDir, name).readText(Charsets.UTF_8) } catch (e: Exception) { "" }

    private fun write(ctx: Context, name: String, content: String) {
        try { File(ctx.filesDir, name).writeText(content, Charsets.UTF_8) } catch (_: Exception) { }
    }

    fun push(ctx: Context, token: String, gistId: String): SyncResult {
        if (token.length < 10) return SyncResult(false, "先登录 GitHub")
        val files = JSONObject()
        for (name in FILES) {
            files.put(name, JSONObject().put("content", read(ctx, name)))
        }
        val body = JSONObject()
            .put("description", "$MARKER（自动同步）")
            .put("public", false)
            .put("files", files)
            .toString()

        return try {
            val json = if (gistId.isNotBlank()) {
                Hx.postJson("$API/gists/$gistId", token, body, "PATCH")
            } else {
                Hx.postJson("$API/gists", token, body, "POST")
            }
            val o = JSONObject(json)
            val id = o.optString("id", gistId)
            val url = o.optString("html_url", "")
            if (id.isBlank()) SyncResult(false, "同步失败：返回里没有 Gist 标识")
            else SyncResult(true, "已上传到私有 Gist", id, url)
        } catch (e: HttpException) {
            val msg = when (e.code) {
                401 -> "同步失败：Token 无效"
                404 -> "同步失败：Gist 找不到（可能被删），清掉本地 Gist ID 后重试"
                else -> "同步失败：" + (e.message ?: "")
            }
            SyncResult(false, msg)
        } catch (e: Exception) {
            SyncResult(false, "同步失败：" + (e.message ?: ""))
        }
    }

    fun pull(ctx: Context, token: String, gistId: String): SyncResult {
        if (token.length < 10) return SyncResult(false, "先登录 GitHub")
        return try {
            var json: String? = null
            if (gistId.isNotBlank()) {
                json = try { Hx.get("$API/gists/$gistId", token) } catch (e: Exception) { null }
            }
            var files = json?.let { filesOf(it) }
            var id = gistId

            if (files == null || !hasData(files)) {
                val found = findRemote(token)
                if (found == null) return SyncResult(false, "账号里还没有云端记录，先在另一台设备点「上传」")
                id = found.first
                json = found.second
                files = filesOf(json)
            }
            if (files == null || !hasData(files)) return SyncResult(false, "云端没有可恢复的内容")

            var any = false
            for (name in FILES) {
                val content = files[name]
                if (!content.isNullOrBlank()) {
                    write(ctx, name, content)
                    any = true
                }
            }
            val url = try { JSONObject(json).optString("html_url", "") } catch (e: Exception) { "" }
            if (any) SyncResult(true, "已从云端恢复", id, url)
            else SyncResult(false, "云端没有可恢复的内容")
        } catch (e: Exception) {
            SyncResult(false, "拉取失败：" + (e.message ?: ""))
        }
    }

    private fun filesOf(gistJson: String): Map<String, String>? {
        return try {
            val root = JSONObject(gistJson)
            val files = root.optJSONObject("files") ?: return null
            val map = HashMap<String, String>()
            for (name in files.keys()) {
                val content = files.optJSONObject(name)?.optString("content", "") ?: ""
                if (content.isNotEmpty()) map[name] = content
            }
            map
        } catch (e: Exception) {
            null
        }
    }

    private fun hasData(files: Map<String, String>): Boolean =
        FILES.any { !files[it].isNullOrBlank() }

    /** 翻最多 3 页找自己那份：先认描述标记，再退一步认有没有 favorites.txt */
    private fun findRemote(token: String): Pair<String, String>? {
        val all = ArrayList<JSONObject>()
        for (page in 1..3) {
            val arr: JSONArray = try {
                JSONArray(Hx.get("$API/gists?per_page=100&page=$page", token))
            } catch (e: Exception) {
                break
            }
            if (arr.length() == 0) break
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { all.add(it) }
            if (arr.length() < 100) break
        }
        if (all.isEmpty()) return null

        for (pass in 0..1) {
            for (o in all) {
                val id = o.optString("id", "")
                if (id.isBlank()) continue
                val files = o.optJSONObject("files") ?: continue
                if (!files.has("favorites.txt")) continue
                val named = o.optString("description", "").contains(MARKER)
                if (pass == 0 && !named) continue
                val json = try { Hx.get("$API/gists/$id", token) } catch (e: Exception) { continue }
                val map = filesOf(json) ?: continue
                if (map.isNotEmpty() && hasData(map)) return id to json
            }
        }
        return null
    }
}
