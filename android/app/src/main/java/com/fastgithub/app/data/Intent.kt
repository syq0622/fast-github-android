package com.fastgithub.app.data

/**
 * 把用户的口语转成 GitHub 能搜的词。
 *
 * GitHub 搜索只认英文关键词 + qualifier，用户习惯说「能装手机的下载器」，
 * 以前原样丢过去必然是 0 条，然后给个空列表——用户只会觉得「搜不到东西」。
 * 这里只做词典替换，不联网、不编造：替换不出东西时退回原词，宁可搜不到也不假装懂。
 */
object Intent {

    /** 中文口语 → GitHub 关键词。顺序无关，长的先匹配（「安装包」不能被「装」吃掉） */
    private val dict: List<Pair<String, String>> = listOf(
        "安装包" to "apk", "能装" to "apk", "手机" to "android", "安卓" to "android",
        "下载器" to "download manager", "下载" to "download", "网盘" to "cloud drive",
        "管理器" to "manager", "文件管理" to "file manager",
        "命令行" to "cli", "终端" to "terminal", "效率" to "productivity",
        "笔记" to "note", "截图" to "screenshot", "剪贴板" to "clipboard",
        "音乐" to "music", "播放器" to "player", "视频" to "video", "图片" to "image",
        "自建" to "self-hosted", "服务器" to "server", "博客" to "blog",
        "小说" to "novel", "阅读" to "reader", "输入法" to "ime", "启动器" to "launcher",
        "文件" to "file", "压缩" to "archive", "天气" to "weather", "地图" to "map",
        "相机" to "camera", "大模型" to "llm", "人工智能" to "ai", "模型" to "model",
        "爬虫" to "crawler", "监控" to "monitor", "加速" to "accelerate",
        "神器" to "", "工具" to "tool", "开源" to "open source", "免费" to "free",
        "好用" to "", "好看" to "", "推荐" to "", "一个" to ""
    ).sortedByDescending { it.first.length }

    data class Result(
        /** 真正发给 GitHub 的 q */
        val q: String,
        /** 去掉所有限定符后的裸关键词，搜不到时用它放宽 */
        val plain: String,
        /** 替换后的关键词，非空表示「我改写了你的话」，界面要如实说明 */
        val rewritten: String
    )

    fun of(raw: String): Result {
        val text = raw.trim()
        if (text.isEmpty()) return Result("", "", "")

        var rest = text.lowercase()
        val picked = LinkedHashSet<String>()
        for ((cn, en) in dict) {
            if (!rest.contains(cn)) continue
            rest = rest.replace(cn, " ")
            if (en.isNotBlank()) en.split(" ").forEach { w -> if (w.isNotBlank()) picked.add(w) }
        }
        // 剩下的英文/数字原样保留（用户可能本来就说英文）
        val ascii = rest.split(Regex("[^A-Za-z0-9.+#_-]+"))
            .filter { it.length > 1 }
        val plain = (ascii + picked).distinct().joinToString(" ").trim()
        if (plain.isBlank()) return Result(text, text, "")
        return Result(plain, plain, if (plain != text.lowercase()) plain else "")
    }

    /** 放宽：去掉 stars:/language:/topic:/in: 这些限定，只留纯词 */
    fun relax(q: String): String =
        q.split(" ").filterNot { it.contains(":") }.joinToString(" ").trim()
}
