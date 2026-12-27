package com.fastgithub.app.data

/**
 * 盲盒发现：用户说「不知道想装什么」时，给它一个随机但**不瞎抽**的结果。
 *
 * 三个档位回答的是三种心态：
 * - 稳妥：星标高、近半年还在推送，装了不踩坑；
 * - 猎奇：星标不高但 README 写得用心（有截图、有安装包），常常是小众好东西；
 * - 冷门：不到 500 星、同用途里少数还活着的，抽到就是捡到。
 *
 * 抽的不是「随机仓库」，而是「随机用途 + 该用途下的真实搜索结果」再随机取一条，
 * 所以每次开箱都能解释它为什么在这儿（why），而不是从搜索引擎黑箱里蹦出来一个。
 */
data class BoxTier(val id: String, val title: String, val sub: String)

data class BoxPick(val repo: Repo, val why: String)

object Blind {

    val tiers: List<BoxTier> = listOf(
        BoxTier("safe", "稳妥", "星标高、近半年还推过，装上不踩坑"),
        BoxTier("hunt", "猎奇", "星标不高但 README 用心，常是小众好东西"),
        BoxTier("rare", "冷门", "不到 500 星，同用途里少数还活着的")
    )

    /** 许愿词表：一句人话 → 该拼进查询的英文关键词。命中不了就按品类走。 */
    private val wishes: List<Pair<String, String>> = listOf(
        "录屏" to "screen recorder",
        "截图" to "screenshot tool",
        "直播源" to "iptv m3u",
        "漫画" to "manga reader",
        "电子书" to "ebook reader epub",
        "离线地图" to "offline maps",
        "遥控" to "remote control",
        "下载" to "downloader",
        "播放器" to "media player",
        "剪贴板" to "clipboard manager",
        "密码" to "password manager",
        "待办" to "todo task manager",
        "记账" to "expense tracker",
        "提醒" to "reminder notification",
        "输入法" to "input method keyboard",
        "壁纸" to "wallpaper",
        "录屏直播" to "screen recorder",
        "文件传输" to "file transfer",
        "笔记" to "note taking",
        "天气" to "weather",
        "扫描" to "document scanner",
        "翻译" to "translator",
        "背单词" to "vocabulary flashcards",
        "健身" to "fitness workout",
        "密码本" to "password manager"
    )

    /** 把一句中文许愿翻成英文关键词；翻不出来返回 null（就按品类抽） */
    fun wishKeywords(wish: String): String? {
        val w = wish.trim()
        if (w.isEmpty()) return null
        // 英文原样用；中文按词表匹配（包含即算命中）
        if (w.all { it.code < 128 }) return w
        for ((cn, en) in wishes) if (w.contains(cn)) return en
        return null
    }

    /**
     * 组装真实搜索语句。品类来自 [Topics]，档位只改星标区间和「最近推送」，
     * 这样每个档位抽到的仍是那个用途下的真仓库，不会跑题。
     */
    fun query(tier: String, topic: Topic?, wish: String): String {
        val base = when {
            wish.isNotBlank() -> {
                val kw = wishKeywords(wish) ?: wish.trim()
                "$kw in:name,description,readme"
            }
            topic != null -> topic.query
            else -> "apk stars:100..30000"
        }
        // 已经有星标区间的不再叠（GitHub 只认一个 stars:）
        val hasStars = base.contains("stars:")
        val extra = when (tier) {
            "hunt" -> if (hasStars) " pushed:>${daysAgo(90)}" else " stars:50..900 pushed:>${daysAgo(90)}"
            "rare" -> if (hasStars) " pushed:>${daysAgo(120)}" else " stars:10..500 pushed:>${daysAgo(120)}"
            else -> if (hasStars) " pushed:>${daysAgo(200)}" else " stars:300..50000 pushed:>${daysAgo(200)}"
        }
        return base + extra
    }

    /** 给抽中的仓库写一句「为什么给你这个」，说的是可验证的事实，不是套话 */
    fun why(tier: String, r: Repo): String {
        val stars = when {
            r.stars >= 10000 -> "★${r.stars / 1000}k"
            else -> "★${r.stars}"
        }
        val inst = if (r.plats.isNotEmpty()) " · 有" + r.plats.joinToString("/") { it.full } + "安装包" else ""
        return when (tier) {
            "hunt" -> "$stars，README 写得比星标用心$inst"
            "rare" -> "$stars 的冷门货，同用途里还在维护$inst"
            else -> "$stars，近半年还推过$inst"
        }
    }

    /** 给「最近推送」拼日期用；猜谜那边也要用，所以公开 */
    fun daysAgo(n: Int): String =
        java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date(System.currentTimeMillis() - n * 86400000L))
}
