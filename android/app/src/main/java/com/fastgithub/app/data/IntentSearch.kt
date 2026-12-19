package com.fastgithub.app.data

/**
 * 按用途找工具：把「你想干什么」翻成 GitHub 能听懂的查询词。
 * 不做大模型调用，走一张常见用途词表 + 英文关键词映射，
 * 命中不了就退回原文本身——至少不会比用户自己搜更差。
 */
object IntentSearch {

    /** 中文用途 -> 英文检索词（GitHub 上真实存在的说法） */
    private val table: List<Pair<List<String>, String>> = listOf(
        listOf("字幕", "字幕识别", "生成字幕") to "subtitle srt whisper",
        listOf("改名", "重命名", "批量改名") to "bulk rename file",
        listOf("去水印", "水印") to "remove watermark",
        listOf("压缩图片", "图片压缩", "压缩") to "image compressor",
        listOf("截图", "截屏") to "screenshot tool",
        listOf("下载", "下载器", "加速下载") to "downloader",
        listOf("视频剪辑", "剪辑", "转码") to "video editor ffmpeg",
        listOf("录屏", "屏幕录制") to "screen recorder",
        listOf("ocr", "文字识别", "识别文字") to "ocr text recognition",
        listOf("翻译", "翻译工具") to "translator",
        listOf("密码", "密码管理") to "password manager",
        listOf("清理", "垃圾清理") to "disk cleanup",
        listOf("备份", "同步") to "backup sync",
        listOf("文件管理", "资源管理") to "file manager",
        listOf("pdf", "pdf处理") to "pdf tool",
        listOf("笔记", "知识库") to "notes knowledge base",
        listOf("图床", "图片上传") to "image hosting",
        listOf("ai", "大模型", "本地模型") to "llm local ai",
        listOf("爬虫", "采集") to "crawler scraper",
        listOf("开机启动", "自启") to "autostart",
        listOf("卸载", "卸载工具") to "uninstaller",
        listOf("驱动", "驱动管理") to "driver tool",
        listOf("听歌", "音乐播放") to "music player",
        listOf("电子书", "阅读器") to "ebook reader",
        listOf("远程", "远程控制") to "remote desktop",
        listOf("监控", "温度监控") to "system monitor",
        listOf("输入法", "打字") to "input method",
        listOf("美化", "主题") to "theme customization",
        listOf("桌面", "桌面整理") to "desktop organizer"
    )

    /** 返回 (实际查询词, 给用户看的解释) */
    fun toQuery(raw: String): Pair<String, String> {
        val text = raw.trim()
        if (text.isEmpty()) return "" to ""
        val low = text.lowercase()
        val hits = table.filter { (keys, _) -> keys.any { low.contains(it) } }
        if (hits.isEmpty()) return text to "按原文搜索"
        val words = hits.map { it.second }.distinct()
        val explain = hits.map { it.first.first() }.joinToString("、")
        // 用途词 + 平台倾向：桌面工具居多，弱加权用 stars 排序即可
        return (words.joinToString(" ") + " in:name,description,readme") to "理解为：$explain"
    }
}
