package com.fastgithub.app.data

/**
 * 加速通道：和桌面版的 res/mirrors.txt 同一份逻辑。
 * DIRECT 表示直连；其余是公共反向代理前缀，用法是 前缀 + 完整 GitHub 地址。
 */
object Mirrors {

    val defaultText: String = """
        DIRECT
        https://gh-proxy.com/
        https://hk.gh-proxy.com/
        https://ghproxy.net/
    """.trimIndent()

    /** 5.10.0 及更早版本的默认表（含多条已失效通道），只用于识别「用户没改过」 */
    val oldDefaultText: String = """
        DIRECT
        https://hk.gh-proxy.com/
        https://gh-proxy.com/
        https://gh-proxy.net/
        https://ghfast.top/
        https://ghproxy.net/
        https://ghproxy.cc/
        https://ghps.cc/
        https://gh.llkk.cc/
        https://gitproxy.click/
        https://github.moeyy.xyz/
    """.trimIndent()

    /** 5.11.0 那版默认表（其中 gh-proxy.net、gitproxy.click 实测只返回 HTML 占位页） */
    val oldDefaultText2: String = """
        DIRECT
        https://gh-proxy.com/
        https://hk.gh-proxy.com/
        https://gh-proxy.net/
        https://ghproxy.net/
        https://gitproxy.click/
    """.trimIndent()

    /** 通道表版本：默认值变了以后，老用户那套不再复测可用性，直接换新 */
    const val VER = 3

    fun parse(text: String): List<String> {
        val out = ArrayList<String>()
        for (line in text.replace("\r", "").split("\n")) {
            val s = line.trim()
            if (s.isEmpty() || s.startsWith("#")) continue
            if (!out.contains(s)) out.add(s)
        }
        if (out.isEmpty()) out.add("DIRECT")
        return out
    }

    fun combine(prefix: String, url: String): String =
        if (prefix == "DIRECT") url else prefix.trimEnd('/') + "/" + url

    fun short(prefix: String): String {
        if (prefix == "DIRECT") return "直连"
        return prefix.replace("https://", "").replace("http://", "").trimEnd('/')
    }
}
