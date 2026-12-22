package com.fastgithub.app.data

/**
 * 内容安全过滤：仓库名 / 作者 / 简介命中违规词就整条隐藏。
 *
 * 三层来源：
 *  1. 内置词库（BUILTIN，政治违规、色情低俗、赌博毒品、诈骗与黑产工具等大类）
 *  2. 自定义词库（设置里自己加的，逗号 / 换行 / 竖线分隔都认）
 *  3. 手动屏蔽（详情页把某个仓库或作者直接拉黑）
 *
 * 纯本地匹配，不上传任何数据；UI 只显示"已隐藏 N 条"，不显示命中的词，
 * 免得变成教人怎么绕。
 */
object Safe {

    /** 用 | 分隔；匹配前统一归一化（转小写、去掉空格与符号） */
    private const val BUILTIN =
        "反党|反共|反华|反政府|颠覆国家|颠覆政权|分裂国家|煽动颠覆|颜色革命|" +
        "暴恐|恐怖袭击|极端主义|邪教|" +
        "hentai|nhentai|porn|pornhub|nsfw|r18|18禁|成人视频|色情|裸照|guro|" +
        "博彩|赌博|六合彩|私彩|洗钱|毒品|冰毒|大麻交易|枪支买卖|" +
        "诈骗平台|钓鱼盗号|撞库|免杀|木马生成|勒索软件|ddos攻击"

    fun norm(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            if (ch.isLetterOrDigit()) sb.append(ch.lowercaseChar())
        }
        return sb.toString()
    }

    /** 内置 + 自定义，归一化后去重 */
    fun words(p: Prefs): List<String> {
        val out = LinkedHashSet<String>()
        BUILTIN.split("|").forEach { w -> if (w.isNotBlank()) out.add(norm(w)) }
        p.safeWords.split('|', ',', '，', '\n', ' ', '\t').forEach { w ->
            if (w.isNotBlank()) out.add(norm(w))
        }
        return out.filter { it.length >= 2 }
    }

    fun blackRepos(p: Prefs): List<String> =
        p.blockedRepos.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }

    fun blackOwners(p: Prefs): List<String> =
        p.blockedOwners.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }

    /**
     * 命中判断：长词直接 contains；短词（r18 / nsfw 这种三四个字母）必须独立出现，
     * 否则 "vr180" 里也会命 "r18"，把正常仓库也藏掉。
     */
    private fun hits(p: Prefs, text: String): Boolean {
        val n = norm(text)
        if (n.isEmpty()) return false
        val low = text.lowercase()
        return words(p).any { w ->
            if (w.length >= 5) n.contains(w)
            else Regex("(?<![a-z0-9])" + Regex.escape(w) + "(?![a-z0-9])").containsMatchIn(low)
        }
    }

    /** 一段文字是否命中内置/自定义词 */
    fun hit(p: Prefs, text: String): Boolean {
        if (!p.safeOn) return false
        return hits(p, text)
    }

    /** 搜索词本身拦截：这类词直接不发请求，别把违规内容拉回来 */
    fun queryBlocked(p: Prefs, query: String): Boolean = hit(p, query)

    fun repoBlocked(p: Prefs, repo: Repo): Boolean {
        if (blackRepos(p).contains(repo.fullName.lowercase())) return true
        if (blackOwners(p).contains(repo.owner.lowercase())) return true
        if (!p.safeOn) return false
        return hits(p, repo.fullName + " " + repo.desc + " " + repo.name)
    }

    /** 过滤一批结果，返回 (可展示, 被隐藏条数) */
    fun split(p: Prefs, list: List<Repo>): Pair<List<Repo>, Int> {
        var hidden = 0
        val keep = list.filter {
            val bad = repoBlocked(p, it)
            if (bad) hidden++
            !bad
        }
        return keep to hidden
    }

    fun blockRepo(p: Prefs, fullName: String) {
        val cur = blackRepos(p).toMutableList()
        if (!cur.contains(fullName.lowercase())) cur.add(fullName.lowercase())
        p.blockedRepos = cur.joinToString(",")
    }

    fun blockOwner(p: Prefs, owner: String) {
        val cur = blackOwners(p).toMutableList()
        if (!cur.contains(owner.lowercase())) cur.add(owner.lowercase())
        p.blockedOwners = cur.joinToString(",")
    }

    fun blockedCount(p: Prefs): Int = blackRepos(p).size + blackOwners(p).size

    fun clearBlocks(p: Prefs) {
        p.blockedRepos = ""
        p.blockedOwners = ""
    }
}
