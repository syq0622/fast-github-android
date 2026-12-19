package com.fastgithub.app.data

data class Repo(
    val fullName: String,
    val owner: String,
    val name: String,
    val desc: String,
    val stars: Int,
    val forks: Int,
    val lang: String,
    val updated: String,
    val htmlUrl: String,
    val homepage: String = "",
    val archived: Boolean = false,
    val license: String = "",
    val openIssues: Int = 0,
    val sizeKb: Int = 0
) {
    val key: String get() = fullName.lowercase()
}

data class Asset(
    val name: String,
    val size: Long,
    val url: String,
    val digest: String = "",
    /** 该文件在 GitHub 上的累计下载次数；网页兜底解析不到时为 0 */
    val downloads: Int = 0
)

data class Release(
    val tag: String,
    val name: String,
    val published: String,
    val body: String,
    val assets: List<Asset>
) {
    /** 这个版本所有附件的下载次数之和 */
    val downloads: Int get() = assets.sumOf { it.downloads }
}

data class SearchResult(
    val items: List<Repo> = emptyList(),
    val total: Int = 0,
    val error: String? = null
)

data class HistEntry(val kind: String, val a: String, val b: String, val time: Long)

data class StarStat(
    val full: String,
    val now: Int,
    val delta7: Int,
    val points: List<Int>
)

data class Installed(val fullName: String, val tag: String, val time: Long)

fun humanSize(n: Long): String {
    if (n < 0) return "未知"
    if (n < 1024) return "$n B"
    val kb = n / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}

fun humanSpeed(bps: Double): String {
    if (bps <= 0) return "-"
    val kb = bps / 1024.0
    if (kb < 1024) return String.format("%.0f KB/s", kb)
    return String.format("%.1f MB/s", kb / 1024.0)
}

fun shortNum(n: Int): String = when {
    n >= 100000 -> String.format("%.0fk", n / 1000.0)
    n >= 1000 -> String.format("%.1fk", n / 1000.0)
    else -> n.toString()
}
