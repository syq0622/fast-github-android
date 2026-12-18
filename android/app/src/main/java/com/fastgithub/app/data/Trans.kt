package com.fastgithub.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class Tr(val text: String, val usedBy: String = "", val err: String? = null)

/**
 * 三引擎翻译 + 自动降级，和桌面版同一套顺序：缓存 → DeepL → 百度 → MyMemory。
 * 译文按「目标语言 + 原文」哈希缓存到 filesDir，不重复扣额度。
 */
object Trans {

    var engine = "auto"      // auto / deepl / baidu / free / off
    var targetLang = "ZH"    // ZH / ZH-HANT / EN
    var deeplKey = ""
    var baiduId = ""
    var baiduKey = ""
    var lowQuotaSwitch = true

    /** 剩余字符数，-1 = 未知 */
    @Volatile
    var leftChars = -1L

    private val mem = HashMap<String, String>()
    private var cacheFile: File? = null
    private var loaded = false

    fun init(ctx: Context, p: Prefs) {
        engine = p.transEngine
        targetLang = p.targetLang
        deeplKey = p.deeplKey
        baiduId = p.baiduId
        baiduKey = p.baiduKey
        lowQuotaSwitch = p.lowQuotaSwitch
        cacheFile = File(ctx.filesDir, "trans_cache.txt")
        load()
    }

    fun cacheCount(): Int {
        load()
        return mem.size
    }

    fun clearCache() {
        synchronized(mem) { mem.clear() }
        try { cacheFile?.delete() } catch (_: Exception) { }
    }

    fun targetLabel(): String = when (targetLang) {
        "EN" -> "英文"
        "ZH-HANT" -> "繁體"
        else -> "简体中文"
    }

    private fun load() {
        if (loaded) return
        synchronized(mem) {
            if (loaded) return
            loaded = true
            try {
                val f = cacheFile ?: return
                if (!f.exists()) return
                f.forEachLine { line ->
                    val tab = line.indexOf('\t')
                    if (tab > 0) mem[line.substring(0, tab)] = line.substring(tab + 1)
                }
            } catch (_: Exception) { }
        }
    }

    private fun hash(s: String): String {
        val d = MessageDigest.getInstance("SHA-1").digest(s.toByteArray())
        val sb = StringBuilder()
        for (i in 0 until 10) sb.append(String.format("%02x", d[i]))
        return sb.toString()
    }

    private fun save(k: String, v: String) {
        try {
            cacheFile?.appendText(k + "\t" + v.replace("\t", " ").replace("\n", " ") + "\n")
        } catch (_: Exception) { }
    }

    private fun lowQuota(): Boolean = lowQuotaSwitch && leftChars in 0 until 60000

    /** 主入口；失败会把原文返回，err 里带原因 */
    fun doTranslate(raw: String): Tr {
        val text = raw.trim()
        if (text.isEmpty()) return Tr("")
        if (engine == "off") return Tr(text)
        load()
        val k = hash(targetLang + "|" + text)
        synchronized(mem) { mem[k] }?.let { return Tr(it, "缓存") }

        var lastErr: String? = null

        if (engine == "deepl" || engine == "auto") {
            if (!(engine == "auto" && lowQuota() && baiduReady())) {
                val r = deepl(text)
                if (r.text.isNotEmpty()) return remember(k, r, "DeepL")
                lastErr = r.err
            }
        }
        if (engine == "baidu" || engine == "auto") {
            val r = baidu(text)
            if (r.text.isNotEmpty()) return remember(k, r, "百度")
            if (r.err != null) lastErr = r.err
        }
        if (engine != "baidu") {
            val r = myMemory(text)
            if (r.text.isNotEmpty()) return remember(k, r, "免费引擎")
            if (r.err != null) lastErr = r.err
        }
        return Tr(text, "", lastErr ?: "翻译失败")
    }

    private fun remember(k: String, r: Tr, by: String): Tr {
        synchronized(mem) { mem[k] = r.text }
        save(k, r.text)
        return Tr(r.text, by)
    }

    private fun baiduReady(): Boolean = baiduId.isNotBlank() && baiduKey.isNotBlank()

    private fun langCodeForDeepL(): String = when (targetLang) {
        "ZH" -> "ZH-HANS"
        "ZH-HANT" -> "ZH-HANT"
        else -> "EN-US"
    }

    private fun deepl(text: String): Tr {
        if (deeplKey.length < 10) return Tr("", err = "没填 DeepL 密钥")
        val endpoint = if (deeplKey.endsWith(":fx")) {
            "https://api-free.deepl.com/v2/translate"
        } else {
            "https://api.deepl.com/v2/translate"
        }
        return try {
            val body = "text=" + java.net.URLEncoder.encode(text, "UTF-8") +
                    "&target_lang=" + langCodeForDeepL()
            val json = Hx.postForm(endpoint, body, mapOf("Authorization" to "DeepL-Auth-Key $deeplKey"))
            val t = JSONObject(json).getJSONArray("translations").getJSONObject(0).optString("text")
            if (t.isBlank()) Tr("", err = "DeepL 返回内容异常") else Tr(t)
        } catch (e: HttpException) {
            val msg = when (e.code) {
                456 -> "DeepL 本月额度用完"
                403 -> "DeepL 密钥无效"
                else -> e.message ?: "DeepL 失败"
            }
            Tr("", err = msg)
        } catch (e: Exception) {
            Tr("", err = "DeepL 失败：" + (e.message ?: ""))
        }
    }

    private fun baidu(text: String): Tr {
        if (!baiduReady()) return Tr("", err = "没填百度翻译 AppID/密钥")
        return try {
            val salt = (System.currentTimeMillis() % 100000000).toString()
            val sign = md5(baiduId + text + salt + baiduKey)
            val to = if (targetLang == "EN") "en" else "zh"
            val body = "q=" + java.net.URLEncoder.encode(text, "UTF-8") +
                    "&from=auto&to=" + to +
                    "&appid=" + baiduId + "&salt=" + salt + "&sign=" + sign
            val json = JSONObject(
                Hx.postForm("https://fanyi-api.baidu.com/api/trans/vip/translate", body)
            )
            if (json.has("error_code")) {
                Tr("", err = "百度翻译：" + json.optString("error_msg", json.optString("error_code")))
            } else {
                val arr = json.optJSONArray("trans_result")
                if (arr == null || arr.length() == 0) Tr("", err = "百度翻译返回为空")
                else {
                    val sb = StringBuilder()
                    for (i in 0 until arr.length()) {
                        if (i > 0) sb.append('\n')
                        sb.append(arr.getJSONObject(i).optString("dst"))
                    }
                    val out = sb.toString()
                    if (out.isBlank()) Tr("", err = "百度翻译返回为空") else Tr(out)
                }
            }
        } catch (e: Exception) {
            Tr("", err = "百度翻译失败：" + (e.message ?: ""))
        }
    }

    private fun myMemory(text: String): Tr {
        return try {
            val pair = if (targetLang.startsWith("ZH")) "en|zh-CN" else "zh-CN|en"
            val q = if (text.length > 480) text.substring(0, 480) else text
            val url = "https://api.mymemory.translated.net/get?q=" +
                    java.net.URLEncoder.encode(q, "UTF-8") + "&langpair=" + pair
            val root = JSONObject(Hx.get(url, null, 20))
            val t = root.optJSONObject("responseData")?.optString("translatedText") ?: ""
            if (t.isBlank() || t.contains("MYMEMORY WARNING", true)) {
                Tr("", err = "免费翻译额度用尽")
            } else Tr(t)
        } catch (e: Exception) {
            Tr("", err = "免费翻译失败：" + (e.message ?: ""))
        }
    }

    /** 查 DeepL 剩余额度 */
    fun usage(): String {
        if (deeplKey.length < 10) return "没填 DeepL 密钥"
        val endpoint = if (deeplKey.endsWith(":fx")) {
            "https://api-free.deepl.com/v2/usage"
        } else {
            "https://api.deepl.com/v2/usage"
        }
        return try {
            val o = JSONObject(Hx.get(endpoint, deeplKey))
            val used = o.optLong("character_count", 0)
            val limit = o.optLong("character_limit", 0)
            leftChars = (limit - used).coerceAtLeast(0)
            "已用 ${shortNum((used / 1000).toInt())}k / ${shortNum((limit / 1000).toInt())}k 字符，剩 ${leftChars}"
        } catch (e: Exception) {
            "查额度失败：" + (e.message ?: "")
        }
    }

    private fun md5(s: String): String {
        val d = MessageDigest.getInstance("MD5").digest(s.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder()
        for (b in d) sb.append(String.format("%02x", b))
        return sb.toString()
    }
}
