package com.fastgithub.app.data

/**
 * 场景专题：把「我要什么」换成「我要干什么」。
 *
 * 榜单只能回答「什么火」，搜索要求你先想到关键词；用户说「不知道想装什么」时，
 * 缺的是「按用途浏览」的入口。每个专题就是一条真实的 GitHub 搜索语句，
 * 点进去看到的就是按星标排序的真实仓库，没有手工挑选、没有本地假数据。
 */
data class Topic(
    val id: String,
    val title: String,
    val sub: String,
    /** GitHub search 的 q，原样拼进 /search/repositories */
    val query: String
)

object Topics {

    val all: List<Topic> = listOf(
        Topic(
            "android", "手机能装的工具", "有成品 APK，装上就能用",
            "topic:android stars:>500"
        ),
        Topic(
            "ai", "AI 工具与本地模型", "对话、画图、语音、本地跑模型",
            "topic:llm stars:>2000"
        ),
        Topic(
            "selfhosted", "NAS 与自建服务", "有台机器就能自己托管",
            "self-hosted stars:>2000"
        ),
        Topic(
            "download", "下载器与网盘", "多线程下载、离线缓存、文件同步",
            "topic:downloader stars:>200"
        ),
        Topic(
            "terminal", "终端与效率", "命令行、启动器、快捷操作",
            "topic:cli stars:>1000"
        ),
        Topic(
            "rust", "Rust 写的命令行", "启动快、单文件、好装",
            "language:Rust topic:cli stars:>300"
        ),
        Topic(
            "devtools", "开发者小工具", "抓包、格式转换、调试辅助",
            "topic:developer-tools stars:>1000"
        ),
        Topic(
            "media", "影音与图像", "播放器、图床、转码、修图",
            "topic:media-player stars:>300"
        )
    )

    fun byId(id: String): Topic? = all.firstOrNull { it.id == id }
}
