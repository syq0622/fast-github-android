package com.fastgithub.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * 全部本地配置都放这里，键名和桌面版 config.ini 保持一致，
 * 方便两边对照以及以后做导入导出。
 */
class Prefs(ctx: Context) {

    private val sp: SharedPreferences =
        ctx.applicationContext.getSharedPreferences("config", Context.MODE_PRIVATE)

    private fun put(k: String, v: String) = sp.edit().putString(k, v).apply()

    var token: String
        get() = sp.getString("ghToken", "") ?: ""
        set(v) = put("ghToken", v)

    var login: String
        get() = sp.getString("ghLogin", "") ?: ""
        set(v) = put("ghLogin", v)

    var gistId: String
        get() = sp.getString("gistId", "") ?: ""
        set(v) = put("gistId", v)

    var gistUrl: String
        get() = sp.getString("gistUrl", "") ?: ""
        set(v) = put("gistUrl", v)

    var clientId: String
        get() = sp.getString("ghClient", "") ?: ""
        set(v) = put("ghClient", v)

    var deeplKey: String
        get() = sp.getString("deeplKey", "") ?: ""
        set(v) = put("deeplKey", v)

    var baiduId: String
        get() = sp.getString("baiduId", "") ?: ""
        set(v) = put("baiduId", v)

    var baiduKey: String
        get() = sp.getString("baiduKey", "") ?: ""
        set(v) = put("baiduKey", v)

    /** auto / deepl / baidu / free / off */
    var transEngine: String
        get() = sp.getString("transEngine", "auto") ?: "auto"
        set(v) = put("transEngine", v)

    /** ZH / ZH-HANT / EN */
    var targetLang: String
        get() = sp.getString("targetLang", "ZH") ?: "ZH"
        set(v) = put("targetLang", v)

    var autoTransDesc: Boolean
        get() = sp.getBoolean("autoTransDesc", true)
        set(v) = sp.edit().putBoolean("autoTransDesc", v).apply()

    var lowQuotaSwitch: Boolean
        get() = sp.getBoolean("lowQuotaSwitch", true)
        set(v) = sp.edit().putBoolean("lowQuotaSwitch", v).apply()

    /** dark / light / system */
    var theme: String
        get() = sp.getString("theme", "system") ?: "system"
        set(v) = put("theme", v)

    /** cyan / blue / purple */
    var accent: String
        get() = sp.getString("accent", "cyan") ?: "cyan"
        set(v) = put("accent", v)

    /** 0.85 / 1.0 / 1.15 */
    var fontScale: Float
        get() = sp.getFloat("fontScale", 1f)
        set(v) = sp.edit().putFloat("fontScale", v).apply()

    var concurrency: Int
        get() = sp.getInt("concurrency", 16)
        set(v) = sp.edit().putInt("concurrency", v).apply()

    /** 全局限速，字节/秒，0 = 不限 */
    var maxBps: Long
        get() = sp.getLong("maxBps", 0L)
        set(v) = sp.edit().putLong("maxBps", v).apply()

    var mirrorsText: String
        get() = sp.getString("mirrors", "") ?: ""
        set(v) = put("mirrors", v)

    /** HTTP/SOCKS 代理，例如 http://127.0.0.1:7890、socks5://127.0.0.1:7891；留空=直连 */
    var proxy: String
        get() = sp.getString("proxy", "") ?: ""
        set(v) = put("proxy", v)

    /** REST 入口，可换镜像：https://gh-proxy.com/https://api.github.com */
    var apiBase: String
        get() = sp.getString("apiBase", "https://api.github.com") ?: "https://api.github.com"
        set(v) = put("apiBase", v)

    var lastCheckTs: Long
        get() = sp.getLong("lastCheckTs", 0L)
        set(v) = sp.edit().putLong("lastCheckTs", v).apply()

    /** 搜索历史，最近在前，一行一个 */
    var historyText: String
        get() = sp.getString("history", "") ?: ""
        set(v) = put("history", v)

    /** 内容安全过滤总开关，默认开 */
    var safeOn: Boolean
        get() = sp.getBoolean("safeOn", true)
        set(v) = sp.edit().putBoolean("safeOn", v).apply()

    /** 自定义屏蔽词，逗号 / 换行 / 竖线分隔 */
    var safeWords: String
        get() = sp.getString("safeWords", "") ?: ""
        set(v) = put("safeWords", v)

    /** 手动屏蔽的仓库（fullName，逗号分隔） */
    var blockedRepos: String
        get() = sp.getString("blockedRepos", "") ?: ""
        set(v) = put("blockedRepos", v)

    /** 手动屏蔽的作者（逗号分隔） */
    var blockedOwners: String
        get() = sp.getString("blockedOwners", "") ?: ""
        set(v) = put("blockedOwners", v)

    fun mirrors(): List<String> {
        val raw = mirrorsText.ifBlank { Mirrors.defaultText }
        return Mirrors.parse(raw)
    }
}
