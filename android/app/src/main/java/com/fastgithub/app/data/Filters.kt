package com.fastgithub.app.data

/**
 * 搜索筛选：把界面上的「平台 / 分类」翻译成 GitHub 搜索限定词。
 *
 * 之前每个分类只拼一个 `topic:xxx`：GitHub 上给仓库打 topic 的人本来就少，
 * 再和 `stars:>100 pushed:>N` 叠在一起，剩下的就是那几个把所有 topic 都打了的高星仓库，
 * 于是每个分类点开看着都差不多 —— 等于没筛。
 *
 * 现在每个分类给一组同义词（GitHub 搜索支持大写 OR，与限定词平级拼接），
 * 平台仍用 topic（平台标签覆盖率高）。「游戏」真出游戏引擎，「安全逆向」真出逆向工具。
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

    private val platformTerm = mapOf(
        "Windows" to "topic:windows",
        "macOS" to "topic:macos",
        "Linux" to "topic:linux",
        "Android" to "topic:android",
        "Web" to "topic:web"
    )

    private val categoryTerm = mapOf(
        "桌面工具" to "desktop OR gui OR electron OR tauri",
        "命令行" to "cli OR terminal OR shell OR \"command-line\"",
        "开发框架" to "framework OR sdk OR runtime OR library",
        "AI 大模型" to "llm OR gpt OR transformer OR \"language model\" OR agent",
        "安全逆向" to "security OR \"reverse-engineering\" OR malware OR pentest OR ghidra",
        "学习资料" to "awesome OR tutorial OR roadmap OR course OR guide",
        "游戏" to "game OR gamedev OR \"game engine\" OR unity OR godot"
    )

    /** 搜索页用：只加 topic，和用户关键词是「并且」关系，不会把无关仓库拉进来 */
    fun suffix(platform: String, category: String): String {
        val parts = ArrayList<String>(2)
        platformTopic[platform]?.let { parts.add("topic:" + it) }
        categoryTopic[category]?.let { parts.add("topic:" + it) }
        return if (parts.isEmpty()) "" else " " + parts.joinToString(" ")
    }

    /** 榜单用：分类展开成同义词组，OR 之间才是「这个分类的东西」 */
    fun trendTerm(platform: String, category: String): String {
        val parts = ArrayList<String>(2)
        platformTerm[platform]?.let { parts.add(it) }
        categoryTerm[category]?.let { parts.add(it) }
        return if (parts.isEmpty()) "" else " " + parts.joinToString(" ")
    }

    /** 只选了一个维度时，可以直接去官方 topic 页，覆盖面比关键词宽，也不占接口配额 */
    fun topicOf(platform: String, category: String): String? =
        if (platform != "全部") platformTopic[platform] else categoryTopic[category]

    fun activeCount(platform: String, category: String): Int =
        (if (platformTerm.containsKey(platform)) 1 else 0) +
                (if (categoryTerm.containsKey(category)) 1 else 0)

    /**
     * 平台相关性校验。
     *
     * GitHub 的 topic 是仓库作者自己打的，一个仓库能打二十个 topic 蹭曝光
     * （比如 rea 打了 android / java / linux / rust / react 一整串，可它是 TypeScript 写的逆向工具，
     * 跟安卓没关系）。只看 topic 等于信作者自己说自己属于哪个分类。
     * 这里对结果再做一次语义校验：名字/描述里得提到这个平台，或者主语言属于该平台的常见语言。
     */
    private val platformKeywords = mapOf(
        "Windows" to listOf("windows", "win32", "win64", "wpf", "winui", "uwp", "exe"),
        "macOS" to listOf("macos", "mac os", "osx", "cocoa", "swiftui", "dmg"),
        "Linux" to listOf("linux", "unix", "gtk", "kde", "deb", "rpm", "flatpak", "wayland"),
        "Android" to listOf(
            "android", "apk", "aosp", "kotlin", "jetpack", "gradle", "termux",
            "mobile", "flutter", "react-native", "react native", "uni-app", "xamarin"
        ),
        "Web" to listOf("web", "browser", "html", "css", "javascript", "frontend", "pwa")
    )

    private val platformLangs = mapOf(
        "Windows" to setOf("c#", "c++", "c"),
        "macOS" to setOf("swift", "objective-c", "objective-c++"),
        "Linux" to setOf("c", "c++", "rust", "shell", "python"),
        "Android" to setOf("kotlin", "java", "dart"),
        "Web" to setOf("javascript", "typescript", "html", "css", "vue")
    )

    fun platformRelevant(platform: String, fullName: String, desc: String, lang: String): Boolean {
        if (platform == "全部") return true
        val kws = platformKeywords[platform] ?: return true
        val text = (fullName + " " + desc).lowercase()
        if (kws.any { text.contains(it) }) return true
        val langs = platformLangs[platform] ?: return true
        return langs.contains(lang.lowercase().trim())
    }

    /** 给界面看的筛选用人话，便于确认到底筛了什么 */
    fun describe(platform: String, category: String): String {
        val out = ArrayList<String>(2)
        if (platformTerm.containsKey(platform)) out.add(platform)
        if (categoryTerm.containsKey(category)) out.add(category)
        return out.joinToString(" · ")
    }
}
