package com.fastgithub.app.data

/**
 * 加速通道：和桌面版的 res/mirrors.txt 同一份逻辑。
 * DIRECT 表示直连；其余是公共反向代理前缀，用法是 前缀 + 完整 GitHub 地址。
 */
object Mirrors {

    val defaultText: String = """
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
