package com.fastgithub.app.data

import org.json.JSONArray
import org.json.JSONObject

object GitHubApi {

    private val API: String get() = Hx.apiBase.trimEnd('/')

    /**
     * 读接口：自定义通道（镜像套 API）失败时，再用官方地址试一次。
     * 通道被改坏是“什么仓库都拿不到版本”的常见原因，这里兜一层。
     */
    private fun getApi(path: String, token: String? = null): String {
        return try {
            Hx.get(API + path, token)
        } catch (e: Exception) {
            val def = "https://api.github.com"
            if (API != def) Hx.get(def + path, token) else throw e
        }
    }

    // ---------------------------------------------------------------- URL 解析

    /** github.com/owner/repo、.../releases/tag/v1.2、raw 链接都能认出来 */
    private val okOwner = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,38}$")
    private val okRepo = Regex("^[A-Za-z0-9._-]{1,100}$")

    // 从一段话里把仓库地址抠出来：分享文本常带一句说明（"看看这个 … 很棒"），
    // 以前整段当路径切，owner 会变成「看看这个 github.com」
    private val repoUrlRe = Regex(
        """(?:https?://)?(?:www\.)?(?:github\.com|codeload\.github\.com)/([A-Za-z0-9][A-Za-z0-9._-]{0,38})/([A-Za-z0-9._-]{1,100})""",
        RegexOption.IGNORE_CASE
    )

    fun parseRepoUrl(raw: String): Triple<String, String, String?>? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        val m = repoUrlRe.find(text)
        val (owner, repo, tail) = if (m != null) {
            Triple(m.groupValues[1], m.groupValues[2], text.substring(m.range.last + 1))
        } else {
            // 也允许只贴 owner/repo（口令里常这么写）
            val cut = text.indexOfAny(charArrayOf('?', '#', ' ', '\n', '\t'))
            val body = (if (cut >= 0) text.substring(0, cut) else text)
                .replace("https://", "").replace("http://", "")
                .replace("www.", "").removePrefix("github.com/")
            val parts = body.split('/').filter { it.isNotBlank() }
            if (parts.size < 2) return null
            val rest = parts.drop(2).joinToString("/")
            Triple(parts[0], parts[1], if (rest.isBlank()) "" else "/" + rest)
        }

        var r = repo.trim()
        if (r.endsWith(".git")) r = r.dropLast(4)
        if (r.endsWith(".zip")) r = r.dropLast(4)
        // 严格校验字符集：GitHub 的用户名/仓库名不会有空格和中文，宁可报错也别发一个必 404 的请求
        if (!okOwner.matches(owner) || !okRepo.matches(r)) return null
        if (r.isBlank() || r == "." || r == "..") return null

        var tag: String? = null
        val segs = tail.split('/').filter { it.isNotBlank() }
        val ri = segs.indexOf("releases")
        if (ri >= 0 && ri + 2 < segs.size && segs[ri + 1] == "tag") tag = segs[ri + 2]
        return Triple(owner, r, tag)
    }

    // ---------------------------------------------------------------- 搜索

    fun search(
        query: String,
        sort: String,
        token: String?,
        perPage: Int = 50,
        page: Int = 1
    ): SearchResult {
        if (query.isBlank()) return SearchResult(error = "先输入关键词")
        // sort 为空 = GitHub 的最佳匹配（相关性），以前固定 stars，搜什么都先给你一堆巨型仓库，
        // 相关性很差，看着就是「搜出来不对」
        val sortPart = if (sort.isBlank()) "" else "&sort=" + sort + "&order=desc"
        val url = "$API/search/repositories?q=" + enc(query) +
                sortPart + "&per_page=" + perPage + "&page=" + page
        return try {
            val root = JSONObject(Hx.get(url, token))
            val arr = root.optJSONArray("items") ?: JSONArray()
            val list = ArrayList<Repo>(arr.length())
            for (i in 0 until arr.length()) list.add(fromJson(arr.getJSONObject(i)))
            SearchResult(list, root.optInt("total_count", 0))
        } catch (e: HttpException) {
            SearchResult(error = e.message)
        } catch (e: Exception) {
            SearchResult(error = "搜索失败：" + (e.message ?: e.javaClass.simpleName))
        }
    }

    /** 仓库挂的 topics（GitHub 已经在 /repos 默认返回，不用额外 header） */
    fun topics(fullName: String, token: String?): List<String> {
        val root = JSONObject(getApi("/repos/$fullName", token))
        val arr = root.optJSONArray("topics") ?: return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) out.add(arr.optString(i))
        return out
    }

    fun repo(owner: String, name: String, token: String?): Repo? = try {
        fromJson(JSONObject(getApi("/repos/$owner/$name", token)))
    } catch (e: Exception) {
        null
    }

    /** README 原文（markdown），解 base64；没有 README 返回 null */
    fun readme(owner: String, name: String, token: String?): String? = try {
        val root = JSONObject(getApi("/repos/$owner/$name/readme", token))
        val b64 = root.optString("content", "").replace("\n", "").replace("\r", "")
        if (b64.isEmpty()) null
        else String(android.util.Base64.decode(b64, android.util.Base64.DEFAULT), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }

    // ---------------------------------------------------------------- 版本与文件

    private const val WEB = "https://github.com"

    /** 上一次失败的原因，界面上用来解释“为什么没拿到” */
    @Volatile
    var lastNote: String = ""

    /** 仓库的默认分支，源码 ZIP 用。接口不通时按 main 兜底（GitHub 新建仓库默认 main） */
    fun defaultBranch(owner: String, name: String, token: String?): String {
        return try {
            val root = JSONObject(getApi("/repos/$owner/$name", token))
            root.optString("default_branch", "").ifBlank { "main" }
        } catch (e: Exception) {
            "main"
        }
    }

    fun latestTag(owner: String, name: String, token: String?): String? {
        val api = try {
            val root = JSONObject(getApi("/repos/$owner/$name/releases/latest", token))
            root.optString("tag_name", "").ifBlank { null }
        } catch (e: Exception) {
            lastNote = (e as? HttpException)?.message ?: "接口不通"
            null
        }
        if (api != null) return api
        // 接口被限流 / 没网：走 releases.atom，不占 API 配额
        return webTags(owner, name, 1).firstOrNull()?.first
    }

    fun releases(owner: String, name: String, token: String?, limit: Int = 10): List<Release> {
        val api = try {
            val arr = JSONArray(getApi("/repos/$owner/$name/releases?per_page=$limit", token))
            val out = ArrayList<Release>(arr.length())
            for (i in 0 until arr.length()) out.add(releaseFrom(arr.getJSONObject(i)))
            out
        } catch (e: Exception) {
            lastNote = (e as? HttpException)?.message ?: "接口不通"
            emptyList()
        }
        if (api.isNotEmpty()) return api
        return releasesByWeb(owner, name, limit)
    }

    fun releaseByTag(owner: String, name: String, tag: String, token: String?): Release? {
        val api = try {
            releaseFrom(JSONObject(getApi("/repos/$owner/$name/releases/tags/" + enc(tag), token)))
        } catch (e: Exception) {
            lastNote = (e as? HttpException)?.message ?: "接口不通"
            null
        }
        if (api != null && api.assets.isNotEmpty()) return api
        if (tag.isBlank()) return api
        val web = assetsByWeb(owner, name, tag)
        if (web.isEmpty()) return api
        return (api ?: Release(tag, tag, "", "", emptyList())).copy(assets = web)
    }

    /** 拿最新版的完整信息（含文件），接口失败自动走网页 */
    fun latestRelease(owner: String, name: String, token: String?): Release? {
        val fromApi = try {
            releaseFrom(JSONObject(getApi("/repos/$owner/$name/releases/latest", token)))
        } catch (e: Exception) {
            lastNote = (e as? HttpException)?.message ?: "接口不通"
            null
        }
        if (fromApi != null && fromApi.assets.isNotEmpty()) return fromApi
        val tag = fromApi?.tag ?: webTags(owner, name, 1).firstOrNull()?.first ?: return fromApi
        val assets = assetsByWeb(owner, name, tag)
        if (assets.isEmpty()) return fromApi
        return (fromApi ?: Release(tag, tag, "", "", emptyList())).copy(assets = assets)
    }

    // ---------------------------------------------------------------- 网页兜底

    /** releases.atom 里按顺序拿「标签 → 日期」，不受 API 限流影响 */
    fun webTags(owner: String, name: String, limit: Int = 20): List<Pair<String, String>> {
        val xml = try {
            Hx.getWeb("$WEB/$owner/$name/releases.atom")
        } catch (e: Exception) {
            lastNote = "atom 也打不开：" + ((e as? HttpException)?.message ?: "网络错误")
            return emptyList()
        }
        val out = ArrayList<Pair<String, String>>()
        val entryRe = Regex("<entry>([\\s\\S]*?)</entry>")
        for (m in entryRe.findAll(xml)) {
            val body = m.groupValues[1]
            val rawTag = Regex("releases/tag/([^\"'<\\s]+)").find(body)?.groupValues?.get(1) ?: continue
            val tag = try {
                java.net.URLDecoder.decode(rawTag, "UTF-8")
            } catch (e: Exception) {
                rawTag
            }
            val date = Regex("<updated>([^<]+)</updated>").find(body)?.groupValues?.get(1)?.take(10) ?: ""
            if (out.none { it.first == tag }) out.add(tag to date)
            if (out.size >= limit) break
        }
        if (out.isEmpty()) lastNote = "atom 里没有版本条目"
        return out
    }

    /** 某个版本的资源清单：读 releases/expanded_assets 页，顺带解析体积和 sha256 */
    fun assetsByWeb(owner: String, name: String, tag: String): List<Asset> {
        val tagPath = try {
            java.net.URLEncoder.encode(tag, "UTF-8").replace("+", "%20")
        } catch (e: Exception) {
            tag
        }
        val html = try {
            Hx.getWeb("$WEB/$owner/$name/releases/expanded_assets/$tagPath")
        } catch (e: Exception) {
            lastNote = "资源页打不开：" + ((e as? HttpException)?.message ?: "网络错误")
            return emptyList()
        }
        val out = ArrayList<Asset>()
        val seen = HashSet<String>()
        val re = Regex("/[^\"'\\s]+/releases/download/[^\"'\\s<>]+")
        for (m in re.findAll(html)) {
            val path = m.value
            val fname = path.substringAfterLast('/')
            if (fname.isBlank() || !seen.add(fname)) continue
            // 只看到下一个文件链接为止：原来往后扫 6000 字符，
            // 文件本身没写体积时会顺手抓到下一个文件的 "1.2 MB"，体积全串行
            val next = html.indexOf("/releases/download/", m.range.last + 1)
            val end = if (next > 0) next else minOf(html.length, m.range.last + 1500)
            val rest = html.substring(m.range.last + 1, end)
            val size = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*(KB|MB|GB|Bytes|B)\\b")
                .find(rest)?.value?.let { parseSize(it) } ?: -1L
            val sha = Regex("sha256:([0-9a-f]{64})").find(rest)?.groupValues?.get(1)
            // 网页上的体积是四舍五入的显示值，标成「不精确」，下载时以服务器实际总长为准
            out.add(Asset(fname, size, WEB + path, if (sha != null) "sha256:$sha" else "", sizeExact = false))
        }
        if (out.isEmpty()) lastNote = "资源页里没有文件（这个版本可能只发了源码包）"
        return out
    }

    /** 只有标签、没有文件明细时的版本列表（时间线兜底用） */
    private fun releasesByWeb(owner: String, name: String, limit: Int): List<Release> {
        val tags = webTags(owner, name, limit)
        if (tags.isEmpty()) return emptyList()
        return tags.mapIndexed { i, (tag, date) ->
            val assets = if (i < 3) assetsByWeb(owner, name, tag) else emptyList()
            Release(tag, tag, date, "", assets)
        }
    }

    private fun parseSize(text: String): Long {
        val m = Regex("([0-9]+(?:\\.[0-9]+)?)\\s*(KB|MB|GB|Bytes|B)").find(text) ?: return -1L
        val n = m.groupValues[1].toDoubleOrNull() ?: return -1L
        return when (m.groupValues[2]) {
            "GB" -> (n * 1024 * 1024 * 1024).toLong()
            "MB" -> (n * 1024 * 1024).toLong()
            "KB" -> (n * 1024).toLong()
            else -> n.toLong()
        }
    }

    private fun releaseFrom(o: JSONObject): Release {
        val assets = ArrayList<Asset>()
        val arr = o.optJSONArray("assets") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val a = arr.getJSONObject(i)
            assets.add(
                Asset(
                    name = a.optString("name"),
                    size = a.optLong("size", -1),
                    url = a.optString("browser_download_url"),
                    digest = a.optString("digest", ""),
                    downloads = a.optInt("download_count", 0)
                )
            )
        }
        return Release(
            tag = o.optString("tag_name"),
            name = o.optString("name"),
            published = o.optString("published_at", "").take(10),
            body = o.optString("body", ""),
            assets = assets
        )
    }

    // ---------------------------------------------------------------- 排行榜

    data class TrendResult(
        val items: List<Repo> = emptyList(),
        val total: Int = 0,
        /** true = 来自 GitHub 网页（官方 Trending / 官方分类页），false = search 接口近似榜 */
        val fromWeb: Boolean = false,
        /** 界面上直接显示的数据来源说明 */
        val label: String = ""
    )

    /**
     * 榜单第一页。
     *
     * 顺序很重要：**先网页 Trending，再 search 接口**。
     * 官方 Trending 是按「近期 star 涨幅」排的，每天都不一样；
     * 而 search?sort=stars 是按总星数排，头部仓库几年不怎么动，榜单看起来就跟死了一样。
     * 所以「今日/本周/本月」且没加平台分类筛选时，一律走官方榜；带筛选或「新晋/刚更新」才退回接口近似。
     */
    fun trending(
        lang: String,
        since: String,
        token: String? = null,
        platform: String = "全部",
        category: String = "全部",
        errOut: (String) -> Unit = {}
    ): TrendResult {
        val hasP = platform != "全部"
        val hasC = category != "全部"
        val timeBound = since in setOf("daily", "weekly", "monthly")

        // 1) 什么都没筛：走官方 Trending（按近期涨幅，天天不一样）
        if (!hasP && !hasC && timeBound) {
            var path = "https://github.com/trending"
            if (lang.isNotBlank() && lang != "全部语言") {
                path += "/" + enc(lang.lowercase().replace(" ", "-"))
            }
            path += "?since=" + since
            try {
                val list = parseTrending(Hx.getWeb(path, 20, noCache = true))
                if (list.size >= 3) {
                    return TrendResult(list, list.size, true, "GitHub 官方 Trending")
                }
            } catch (e: Exception) {
                errOut("官方榜：" + (e.message ?: "失败"))
            }
        }

        // 2) 带筛选时先走搜索接口：只有接口能表达「本月/全年 + 这个分类」，
        //    topic 页是总星分类榜，写着「本月」却给总星排序，那是骗人；而且接口能翻页拿到几百条。
        val scope = Filters.describe(platform, category)
        val tag = if (scope.isBlank()) "GitHub 搜索" else "GitHub 搜索 · " + scope
        try {
            val r = trendingApi(lang, since, token, Filters.trendTerm(platform, category), 1)
            // 口径要写在标签上：按最近推送取的是「这几天谁在动」，不是涨幅榜
            val how = when (since) {
                "daily", "weekly", "monthly" -> " · 按最近推送"
                "yearly" -> " · 按总星标（近一年有推送）"
                else -> ""
            }
            return r.copy(label = tag + how)
        } catch (e: Exception) {
            errOut("接口：" + (e.message ?: "失败"))
        }

        // 3) 接口不可用（多半是未登录 10 次/分钟被限流）：退回官方 topic 分类页，至少还有内容
        if (hasP != hasC) {
            val topic = Filters.topicOf(platform, category)
            if (!topic.isNullOrBlank()) {
                try {
                    val list = parseTopicPage(
                        Hx.getWeb("https://github.com/topics/" + enc(topic) + "?o=desc&s=stars", 20, noCache = true)
                    )
                    if (list.size >= 3) {
                        return TrendResult(list, list.size, true, "GitHub 分类榜 · " + scope + "（接口限流兜底）")
                    }
                } catch (e: Exception) {
                    errOut("分类页：" + (e.message ?: "失败"))
                }
            }
        }
        return TrendResult()
    }

    /** 官方 topic 页：<article> 里 h3 链接 + 描述 + 星数（星数在 octicon-star 后的 span 里） */
    private fun parseTopicPage(html: String): List<Repo> {
        val out = ArrayList<Repo>()
        for (b in Regex("<article[\\s\\S]*?</article>").findAll(html)) {
            val seg = b.value
            val h = Regex("href=\"/([^/\"]+)/([^/\"]+)\"").find(seg) ?: continue
            val owner = h.groupValues[1]
            val name = h.groupValues[2]
            if (owner in setOf("topics", "sponsors", "collections", "apps", "login", "signup")) continue
            // topic 页的描述前面会粘上「Pull requests / Discussions」这类链接文字，去掉
            val desc = Regex("<p[^>]*>([\\s\\S]{0,400}?)</p>").find(seg)
                ?.groupValues?.get(1)?.let { clean(it) }
                ?.replace(Regex("^(Pull requests|Discussions|Issues|Archived —|-)\\s*"), "")
                ?.trim() ?: ""
            val starSeg = seg.substringAfter("octicon-star", "")
            val stars = Regex("<span[^>]*>([\\d][\\d,.]*)([kKmM]?)</span>").find(starSeg)?.let {
                val v = it.groupValues[1].replace(",", "").toDoubleOrNull() ?: 0.0
                when (it.groupValues[2].lowercase()) {
                    "k" -> (v * 1000).toInt()
                    "m" -> (v * 1_000_000).toInt()
                    else -> v.toInt()
                }
            } ?: 0
            val lang = Regex("itemprop=\"programmingLanguage\">([^<]+)<").find(seg)
                ?.groupValues?.get(1)?.trim() ?: ""
            out.add(
                Repo(
                    fullName = owner + "/" + name,
                    owner = owner,
                    name = name,
                    desc = desc,
                    stars = stars,
                    forks = 0,
                    lang = lang,
                    updated = "",
                    htmlUrl = "https://github.com/" + owner + "/" + name
                )
            )
        }
        return out.distinctBy { it.fullName.lowercase() }
    }

    /** 第 2 页起只能走 API，和第一页同一套排序，不会串 */
    fun trendingMore(
        lang: String,
        since: String,
        token: String?,
        platform: String,
        category: String,
        page: Int
    ): TrendResult = trendingApi(lang, since, token, Filters.trendTerm(platform, category), page)

    /** 用 search/repositories 近似 Trending：最近 N 天有推送、按星数排序 */
    private fun trendingApi(
        lang: String,
        since: String,
        token: String?,
        extra: String = "",
        page: Int = 1
    ): TrendResult {
        val days = when (since) {
            "weekly" -> 7L
            "monthly" -> 30L
            "yearly" -> 365L
            "new" -> 30L
            else -> 2L
        }
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date(System.currentTimeMillis() - days * 86_400_000L))
        // 三种口径：默认看「近期还活跃 + 星多」；新晋只看这阵子才建、已经起量的；刚更新按最近推送排
        val q = StringBuilder()
        var sortKey = "stars"
        // 带平台/分类筛选时门槛放低，否则稀疏标签 + 高门槛会把结果筛空
        val floor = if (extra.isBlank()) 100 else 20
        when (since) {
            "new" -> q.append("stars:>").append(if (extra.isBlank()) 50 else 10).append(" created:>$date")
            "pushed" -> {
                q.append("stars:>").append(floor).append(" pushed:>$date")
                sortKey = "updated"
            }
            // 「全年」不能也按最近推送排：那样和「刚更新」的前几十条完全一样（实测前 5 名一字不差），
            // 用户点过去看不出任何区别。全年看的是「这一年里一直活跃的总星高手」，按总星排、
            // 用 pushed 兜住活跃度，和「刚更新」才真正是两种口径。
            "yearly" -> {
                q.append("stars:>").append(if (extra.isBlank()) 5000 else 500).append(" pushed:>$date")
                sortKey = "stars"
            }
            else -> {
                q.append("stars:>").append(floor).append(" pushed:>$date")
                // 兜底榜如果还按总星排，每天都是同一批仓库，用户看到的就是「榜单从不更新」；
                // 按最近推送排，至少反映「这几天谁在动」，并在 label 里写明口径
                sortKey = "updated"
            }
        }
        if (lang.isNotBlank() && lang != "全部语言") q.append(" language:").append(lang.replace(" ", ""))
        q.append(extra)
        val url = "$API/search/repositories?q=" + enc(q.toString()) +
                "&sort=" + sortKey + "&order=desc&per_page=50&page=" + page
        val root = JSONObject(Hx.get(url, token, 25))
        val items = root.optJSONArray("items") ?: return TrendResult(emptyList(), 0)
        val out = ArrayList<Repo>()
        for (i in 0 until items.length()) out.add(fromJson(items.getJSONObject(i)))
        return TrendResult(out, root.optInt("total_count", 0))
    }

    private fun parseTrending(html: String): List<Repo> {
        val out = ArrayList<Repo>()
        val blocks = Regex("<article[\\s\\S]*?</article>").findAll(html)
        for (b in blocks) {
            val seg = b.value
            val href = Regex("<h2[^>]*>[\\s\\S]*?href=\"/([^\"/]+)/([^\"/]+)\"").find(seg) ?: continue
            val owner = href.groupValues[1]
            val name = href.groupValues[2]
            if (owner in setOf("sponsors", "apps", "topics", "collections")) continue
            val desc = Regex("<p[^>]*class=\"[^\"]*col-9[^\"]*\"[^>]*>([\\s\\S]*?)</p>")
                .find(seg)?.groupValues?.get(1)?.let { clean(it) } ?: ""
            val stars = numIn(seg, "stargazers")
            val forks = numIn(seg, "forks")
            val lang = Regex("itemprop=\"programmingLanguage\">([^<]+)<").find(seg)
                ?.groupValues?.get(1)?.trim() ?: ""
            out.add(
                Repo(
                    fullName = "$owner/$name",
                    owner = owner,
                    name = name,
                    desc = desc,
                    stars = stars,
                    forks = forks,
                    lang = lang,
                    updated = "",
                    htmlUrl = "https://github.com/$owner/$name"
                )
            )
        }
        return out
    }

    /** 数字不在 href 后面直接跟着，而是隔着一段 svg；先剥标签再取数字 */
    private fun numIn(seg: String, kind: String): Int {
        val m = Regex("href=\"[^\"]*/$kind\"[^>]*>([\\s\\S]*?)</a>").find(seg) ?: return 0
        val text = m.groupValues[1].replace(Regex("<[^>]+>"), " ")
        val n = Regex("([\\d][\\d,.]*)\\s*([kKmM]?)").find(text) ?: return 0
        val digits = n.groupValues[1].replace(",", "")
        val unit = n.groupValues[2].lowercase()
        val v = digits.toDoubleOrNull() ?: return 0
        return when (unit) {
            "k" -> (v * 1_000).toInt()
            "m" -> (v * 1_000_000).toInt()
            else -> v.toInt()
        }
    }

    private fun clean(s: String): String = s
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    // ---------------------------------------------------------------- 工具

    private fun fromJson(o: JSONObject): Repo {
        val full = o.optString("full_name", "")
        val owner = o.optJSONObject("owner")?.optString("login") ?: full.substringBefore("/")
        return Repo(
            fullName = full,
            owner = owner,
            name = o.optString("name", full.substringAfter("/")),
            desc = o.optString("description", "") ?: "",
            stars = o.optInt("stargazers_count", 0),
            forks = o.optInt("forks_count", 0),
            lang = o.optString("language", "") ?: "",
            updated = o.optString("pushed_at", "").take(10),
            htmlUrl = o.optString("html_url", "https://github.com/$full"),
            homepage = o.optString("homepage", "") ?: "",
            archived = o.optBoolean("archived", false),
            license = (o.optJSONObject("license")?.optString("spdx_id") ?: "")
                .let { if (it.isBlank() || it == "NOASSERTION") "" else it },
            openIssues = o.optInt("open_issues_count", 0),
            sizeKb = o.optInt("size", 0)
        )
    }

    fun buildQuery(
        keyword: String,
        lang: String,
        minStars: Int,
        updatedWithin: String,
        archived: Boolean
    ): String {
        val sb = StringBuilder(keyword.trim())
        if (lang.isNotBlank() && lang != "任何语言") sb.append(" language:").append(lang.replace(" ", ""))
        if (minStars > 0) sb.append(" stars:>=").append(minStars)
        if (updatedWithin.isNotBlank()) sb.append(" pushed:>=").append(updatedWithin)
        if (archived) sb.append(" archived:true")
        return sb.toString()
    }

    private fun enc(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
