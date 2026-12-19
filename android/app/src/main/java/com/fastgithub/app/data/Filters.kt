package com.fastgithub.app.data

/**
 * 搜索筛选：把界面上的「平台 / 分类」翻译成 GitHub 的 topic 限定词。
 * 没选就返回空串，不影响原有搜索。
 */
object Filters {

    val PLATFORMS = listOf("全部", "Windows", "macOS", "Linux", "Android", "Web")

    val CATEGORIES = listOf("全部", "桌面工具", "命令行", "开发框架", "AI 大模型", "安全逆向", "学习资料", "游戏")

    private val platformTopic = mapOf(
        "Windows" to "windows",
        "macOS" to "macos",
        "Linux" to "linux",
        "Android" to "android",
        "Web" to "web"
    )

    private val categoryTopic = mapOf(
        "桌面工具" to "desktop",
        "命令行" to "cli",
        "开发框架" to "framework",
        "AI 大模型" to "ai",
        "安全逆向" to "security",
        "学习资料" to "awesome",
        "游戏" to "game"
    )

    /** 拼到关键词后面的限定词，例如 " topic:windows topic:cli" */
    fun suffix(platform: String, category: String): String {
        val sb = StringBuilder()
        platformTopic[platform]?.let { sb.append(" topic:").append(it) }
        categoryTopic[category]?.let { sb.append(" topic:").append(it) }
        return sb.toString()
    }

    fun activeCount(platform: String, category: String): Int =
        (if (platformTopic.containsKey(platform)) 1 else 0) +
                (if (categoryTopic.containsKey(category)) 1 else 0)
}
