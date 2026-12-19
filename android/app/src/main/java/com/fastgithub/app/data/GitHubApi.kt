package com.fastgithub.app.data

import org.json.JSONArray
import org.json.JSONObject

object GitHubApi {

    private val API: String get() = Hx.apiBase.trimEnd('/')

    // ---------------------------------------------------------------- URL 解析

    /** github.com/owner/repo、.../releases/tag/v1.2、raw 链接都能认出来 */
    fun parseRepoUrl(raw: String): Triple<String, String, String?>? {
        var u = raw.trim()
        if (u.isEmpty()) return null
        u = u.replace("https://", "").replace("http://", "")
        u = u.replace("www.", "")
        if (u.startsWith("github.com/")) u = u.substring("github.com/".length)
        else if (u.startsWith("codeload.github.com/")) u = u.substring("codeload.github.com/".length)
        else if (u.startsWith("raw.githubusercontent.com/")) u = u.substring("raw.githubusercontent.com/".length)
        val cut = u.indexOfAny(charArrayOf('?', '#'))
        if (cut >= 0) u = u.substring(0, cut)
        val parts = u.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        var repo = parts[1]
        if (repo.endsWith(".git")) repo = repo.dropLast(4)
        if (owner.isEmpty() || repo.isEmpty()) return null
        var tag: String? = null
        val ri = parts.indexOf("releases")
        if (ri >= 0 && ri + 2 < parts.size && parts[ri + 1] == "tag") tag = parts[ri + 2]
        return Triple(owner, repo, tag)
    }

    // ---------------------------------------------------------------- 搜索

    fun search(
        query: String,
        sort: String,
        token: String?,
        perPage: Int = 30,
        page: Int = 1
    ): SearchResult {
        if (query.isBlank()) return SearchResult(error = "先输入关键词")
        val url = "$API/search/repositories?q=" + enc(query) +
                "&sort=" + sort + "&order=desc&per_page=" + perPage + "&page=" + page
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

    fun repo(owner: String, name: String, token: String?): Repo? = try {
        fromJson(JSONObject(Hx.get("$API/repos/$owner/$name", token)))
    } catch (e: Exception) {
        null
    }

    /** README 原文（markdown），解 base64；没有 README 返回 null */
    fun readme(owner: String, name: String, token: String?): String? = try {
        val root = JSONObject(Hx.get("$API/repos/$owner/$name/readme", token))
        val b64 = root.optString("content", "").replace("\n", "").replace("\r", "")
        if (b64.isEmpty()) null
        else String(android.util.Base64.decode(b64, android.util.Base64.DEFAULT), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }

    // ---------------------------------------------------------------- 版本与文件

    fun latestTag(owner: String, name: String, token: String?): String? = try {
        val root = JSONObject(Hx.get("$API/repos/$owner/$name/releases/latest", token))
        root.optString("tag_name", "").ifBlank { null }
    } catch (e: Exception) {
        null
    }

    fun releases(owner: String, name: String, token: String?, limit: Int = 10): List<Release> {
        return try {
            val arr = JSONArray(Hx.get("$API/repos/$owner/$name/releases?per_page=$limit", token))
            val out = ArrayList<Release>(arr.length())
            for (i in 0 until arr.length()) out.add(releaseFrom(arr.getJSONObject(i)))
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun releaseByTag(owner: String, name: String, tag: String, token: String?): Release? = try {
        releaseFrom(JSONObject(Hx.get("$API/repos/$owner/$name/releases/tags/$tag", token)))
    } catch (e: Exception) {
        null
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
                    digest = a.optString("digest", "")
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

    data class TrendResult(val items: List<Repo> = emptyList(), val total: Int = 0)

    /**
     * 榜单第一页。优先 API（能翻页、能带平台/分类），API 不通再退回网页 Trending。
     */
    fun trending(
        lang: String,
        since: String,
        token: String? = null,
        platform: String = "全部",
        category: String = "全部",
        errOut: (String) -> Unit = {}
    ): TrendResult {
        val extra = Filters.suffix(platform, category)
        try {
            return trendingApi(lang, since, token, extra, 1)
        } catch (e: Exception) {
            errOut("API：" + (e.message ?: "失败"))
        }
        // 只有没加筛选时才值得退回网页（网页版无法按 topic 过滤）
        if (extra.isBlank()) {
            var path = "https://github.com/trending"
            if (lang.isNotBlank() && lang != "全部语言") {
                path += "/" + enc(lang.lowercase().replace(" ", "-"))
            }
            if (since.isNotBlank()) path += "?since=$since"
            try {
                val list = parseTrending(Hx.get(path, null, 15))
                if (list.size >= 3) return TrendResult(list, list.size)
            } catch (e: Exception) {
                errOut("网页：" + (e.message ?: "失败"))
            }
        }
        return TrendResult()
    }

    /** 第 2 页起只能走 API，和第一页同一套排序，不会串 */
    fun trendingMore(
        lang: String,
        since: String,
        token: String?,
        platform: String,
        category: String,
        page: Int
    ): TrendResult = trendingApi(lang, since, token, Filters.suffix(platform, category), page)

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
            else -> 2L
        }
        val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            .format(java.util.Date(System.currentTimeMillis() - days * 86_400_000L))
        val q = StringBuilder("stars:>100 pushed:>$date")
        if (lang.isNotBlank() && lang != "全部语言") q.append(" language:").append(lang.replace(" ", ""))
        q.append(extra)
        val url = "$API/search/repositories?q=" + enc(q.toString()) +
                "&sort=stars&order=desc&per_page=25&page=" + page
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
