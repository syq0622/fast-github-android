package com.fastgithub.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * 全部本地配置都放这里，键名和桌面版 config.ini 保持一致，
 * 方便两边对照以及以后做导入导出。
 */
private const val KEY_ALIAS = "fgh_secret_v1"

class Prefs(ctx: Context) {

    private val sp: SharedPreferences =
        ctx.applicationContext.getSharedPreferences("config", Context.MODE_PRIVATE)

    private fun put(k: String, v: String) = sp.edit().putString(k, v).apply()

    // ---------------------------------------------------------------- 敏感串加密
    // token、翻译密钥这类东西明文躺在 SharedPreferences 里，root 或备份导出就能直接读。
    // 这里用系统 KeyStore 里的 AES 密钥做一层加密；取不到密钥时（极少数机型）退化成明文，
    // 但会带 "p:" 前缀，保证还能正常用，不会把用户锁在门外。
    private val aesKey: javax.crypto.SecretKey? by lazy {
        try {
            val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val exist = (ks.getEntry(KEY_ALIAS, null) as? java.security.KeyStore.SecretKeyEntry)?.secretKey
            exist ?: run {
                val gen = javax.crypto.KeyGenerator.getInstance(
                    android.security.keystore.KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore"
                )
                gen.init(
                    android.security.keystore.KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                                android.security.keystore.KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                )
                gen.generateKey()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun putSecret(k: String, v: String) {
        if (v.isBlank()) {
            put(k, "")
            return
        }
        val key = aesKey
        if (key == null) {
            put(k, "p:" + v)
            return
        }
        try {
            val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val body = cipher.doFinal(v.toByteArray(Charsets.UTF_8))
            val all = ByteArray(iv.size + body.size)
            System.arraycopy(iv, 0, all, 0, iv.size)
            System.arraycopy(body, 0, all, iv.size, body.size)
            put(k, "e:" + android.util.Base64.encodeToString(all, android.util.Base64.NO_WRAP))
        } catch (e: Exception) {
            put(k, "p:" + v)
        }
    }

    private fun getSecret(k: String): String {
        val raw = sp.getString(k, "") ?: ""
        if (raw.isBlank()) return ""
        if (raw.startsWith("p:")) return raw.substring(2)
        if (!raw.startsWith("e:")) return raw
        val key = aesKey ?: return ""
        return try {
            val all = android.util.Base64.decode(raw.substring(2), android.util.Base64.NO_WRAP)
            if (all.size < 13) return ""
            val iv = all.copyOfRange(0, 12)
            val body = all.copyOfRange(12, all.size)
            val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                javax.crypto.Cipher.DECRYPT_MODE, key,
                javax.crypto.spec.GCMParameterSpec(128, iv)
            )
            String(cipher.doFinal(body), Charsets.UTF_8)
        } catch (e: Exception) {
            ""
        }
    }

    var token: String
        get() = getSecret("ghToken")
        set(v) = putSecret("ghToken", v)

    var login: String
        get() = sp.getString("ghLogin", "") ?: ""
        set(v) = put("ghLogin", v)

    var gistId: String
        get() = sp.getString("gistId", "") ?: ""
        set(v) = put("gistId", v)

    var gistUrl: String
        get() = sp.getString("gistUrl", "") ?: ""
        set(v) = put("gistUrl", v)


    var deeplKey: String
        get() = getSecret("deeplKey")
        set(v) = putSecret("deeplKey", v)

    var baiduId: String
        get() = getSecret("baiduId")
        set(v) = putSecret("baiduId", v)

    var baiduKey: String
        get() = getSecret("baiduKey")
        set(v) = putSecret("baiduKey", v)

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

    /** 点了「直装」但还没下完的下载地址。落盘：进程被杀后下完仍要能拉起安装器 */
    var installPending: Set<String>
        get() = (sp.getString("installPending", "") ?: "")
            .lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        set(v) = put("installPending", v.joinToString("\n"))

    /** 默认通道表的版本，用来判断要不要把老用户那份已失效的默认表换新 */
    var mirrorsVer: Int
        get() = sp.getInt("mirrorsVer", 0)
        set(v) = sp.edit().putInt("mirrorsVer", v).apply()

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

    /** 内容安全过滤总开关。默认关：过滤了什么必须让用户看得见、关得掉 */
    var safeOn: Boolean
        get() = sp.getBoolean("safeOn", false)
        set(v) = sp.edit().putBoolean("safeOn", v).apply()

    /** 自定义屏蔽词，逗号 / 换行 / 竖线分隔 */
    var safeWords: String
        get() = sp.getString("safeWords", "") ?: ""
        set(v) = put("safeWords", v)

    /** 手动屏蔽的仓库（fullName，逗号分隔） */
    var blockedRepos: String
        get() = sp.getString("blockedRepos", "") ?: ""
        set(v) = put("blockedRepos", v)

    /** 盲盒抽中过的仓库（换行分隔），用来避免连续开出同一个 */
    var boxSeen: Set<String>
        get() = (sp.getString("boxSeen", "") ?: "")
            .lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        set(v) = put("boxSeen", v.toList().takeLast(60).joinToString("\n"))

    /** 猜谜最长连击 */
    var quizBest: Int
        get() = sp.getInt("quizBest", 0)
        set(v) = sp.edit().putInt("quizBest", v).apply()

    /** 手动屏蔽的作者（逗号分隔） */
    var blockedOwners: String
        get() = sp.getString("blockedOwners", "") ?: ""
        set(v) = put("blockedOwners", v)

    fun mirrors(): List<String> {
        val raw = mirrorsText.ifBlank { Mirrors.defaultText }
        return Mirrors.parse(raw)
    }
}
