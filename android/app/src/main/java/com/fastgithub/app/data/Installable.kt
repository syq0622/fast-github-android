package com.fastgithub.app.data

/**
 * 这个仓库到底能装在哪个系统上 —— 只看最新版 release 里真实存在的文件扩展名。
 *
 * 之前列表里只有「简介 + 语言」，搜「vscode」出来一堆，你没法判断哪个是安卓的、哪个是 Windows 的。
 * 猜描述不可靠（同一个项目往往一次发全平台），所以直接问 release 的资产清单，
 * 查到就缓存，一次会话里同一个仓库只问一次。
 */
object Installable {

    private val cache = java.util.concurrent.ConcurrentHashMap<String, Set<Plat>>()

    fun cached(key: String): Set<Plat>? = cache[key]

    fun put(key: String, set: Set<Plat>) { cache[key] = set }

    fun of(fileName: String): Plat? {
        val n = fileName.lowercase().trim()
        return when {
            n.endsWith(".apk") || n.endsWith(".apks") || n.endsWith(".xapk") -> Plat.ANDROID
            n.endsWith(".exe") || n.endsWith(".msi") || n.endsWith(".msix") -> Plat.WINDOWS
            n.endsWith(".dmg") || n.endsWith(".pkg") -> Plat.MACOS
            n.endsWith(".appimage") || n.endsWith(".deb") || n.endsWith(".rpm") ||
                n.endsWith(".flatpak") || n.endsWith(".snap") -> Plat.LINUX
            else -> null
        }
    }

    fun platsOf(release: Release?): Set<Plat> {
        if (release == null) return emptySet()
        val out = LinkedHashSet<Plat>()
        for (a in release.assets) of(a.name)?.let { out.add(it) }
        return out
    }

    /** 返回 null 表示「这次没查到」（限流 / 断网），不要当成「只有源码」 */
    fun fetch(fullName: String, token: String?): Set<Plat>? {
        val key = fullName.lowercase()
        cache[key]?.let { return it }
        val parts = fullName.split("/")
        if (parts.size != 2) return emptySet()
        val rel = GitHubApi.latestRelease(parts[0], parts[1], token) ?: return null
        val set = platsOf(rel)
        cache[key] = set
        return set
    }

    fun summary(plats: Set<Plat>, checked: Boolean): String = when {
        !checked -> ""
        plats.isEmpty() -> "只有源码"
        else -> plats.joinToString(" / ") { it.full }
    }
}
