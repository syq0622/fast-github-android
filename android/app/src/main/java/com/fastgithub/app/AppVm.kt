package com.fastgithub.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fastgithub.app.data.Asset
import com.fastgithub.app.data.Diag
import com.fastgithub.app.data.Diagnostics
import com.fastgithub.app.data.Hx
import com.fastgithub.app.data.GitHubApi
import com.fastgithub.app.data.Installable
import com.fastgithub.app.data.Plat
import com.fastgithub.app.data.Gist
import com.fastgithub.app.data.Filters
import com.fastgithub.app.data.HistEntry
import com.fastgithub.app.data.Installed
import com.fastgithub.app.data.Intent
import com.fastgithub.app.data.Topics
import com.fastgithub.app.data.Blind
import com.fastgithub.app.data.Mirrors
import com.fastgithub.app.data.Prefs
import com.fastgithub.app.data.Safe
import com.fastgithub.app.data.Release
import com.fastgithub.app.data.Repo
import com.fastgithub.app.data.SpeedTest
import com.fastgithub.app.data.Store
import com.fastgithub.app.data.Trans
import com.fastgithub.app.dl.DownloadService
import com.fastgithub.app.dl.Enqueue
import com.fastgithub.app.dl.JobStatus
import com.fastgithub.app.dl.Downloader
import com.fastgithub.app.dl.JobState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val tab: Int = 0,

    // 搜索
    val query: String = "",
    /** 空 = GitHub 最佳匹配（相关性）；以前固定 stars，搜什么都先给一堆巨型仓库 */
    val sort: String = "",
    val lang: String = "任何语言",
    val minStars: Int = 0,
    /** 搜索范围扩到 README：默认只查名称/简介/topic，很多仓库的用法写在 README 里，默认搜不到 */
    val inReadme: Boolean = false,
    val searching: Boolean = false,
    val results: List<Repo> = emptyList(),
    val total: Int = 0,
    val searchErr: String? = null,
    val platform: String = "全部",
    val category: String = "全部",
    val page: Int = 1,
    val loadingMore: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val quality: String = "全部",
    val searchHidden: Int = 0,
    /** 搜索页「只看能装」：只看有安装包的（APK / EXE / DMG / AppImage…），滤掉纯源码库 */
    val installOnly: Boolean = false,
    /** 榜单页「只看能装」：和搜索各管各的，以前共用同一个字段，在搜索里打开会悄悄把榜单也筛了 */
    val trendInstallOnly: Boolean = false,
    /** 还在识别安装包的条数，用来显示「正在识别 3/20」 */
    val platsTodo: Int = 0,

    // 榜单
    val trendLang: String = "全部语言",
    val trendSince: String = "daily",
    val trending: List<Repo> = emptyList(),
    val trendLoading: Boolean = false,
    val trendPlatform: String = "全部",
    val trendCategory: String = "全部",
    val trendPage: Int = 1,
    val trendTotal: Int = 0,
    val trendLoadingMore: Boolean = false,
    val trendHidden: Int = 0,
    /** 榜单数据时间戳，用来显示「几点更新」并在隔太久时自动重拉 */
    val trendAt: Long = 0L,
    /** true = 官方 Trending 网页（按涨幅），false = search 接口近似榜（按总星） */
    val trendFromWeb: Boolean = false,
    /** 榜单数据来源说明，直接显示在页头 */
    val trendLabel: String = "",
    /** true = 官方 20 条之后又接了搜索接口的结果，列表里要插一条分隔说明 */
    val trendMixed: Boolean = false,
    /** 官方榜那段有几条，用来决定分隔说明插在哪一位 */
    val trendWebCount: Int = 0,

    // 专题（发现页第三个入口）：browseTopic 空 = 专题目录，非空 = 某个专题的结果
    val browseTopic: String = "",
    val topicItems: List<Repo> = emptyList(),
    val topicLoading: Boolean = false,
    val topicErr: String? = null,
    val topicTotal: Int = 0,
    val topicPage: Int = 1,
    val topicLoadingMore: Boolean = false,
    /** 「你可能还想要」：按已装/收藏仓库的 topics 推出来的同类高星项目 */
    val forYou: List<Repo> = emptyList(),
    val forYouLoading: Boolean = false,
    val forYouNote: String = "",
    /** 搜索时把口语改写成英文关键词的说明，非空才显示 */
    val searchNote: String = "",
    /** 搜索命中 0 条后自动放宽过条件 */
    val searchRelaxed: Boolean = false,

    // 已发现的新版本 tag（非空时弹「去更新」）
    val appUpdate: String? = null,

    // 「我的」页工具二级页：gist / updates / offline / stars
    val tool: String? = null,

    // 设置二级页：appearance / download / translate / network / about
    val setting: String? = null,

    // 详情
    val detail: Repo? = null,
    val detailDownloads: Int = 0,
    val readme: String? = null,
    val readmeLoading: Boolean = false,
    val readmeZh: String? = null,
    val descZh: Map<String, String> = emptyMap(),

    // 正在排队/翻译中的仓库（用来把「译」变成「译…」，让人知道点了有反应）
    val transBusy: Set<String> = emptySet(),
    val translating: Boolean = false,

    // 详情页自己的版本数据。以前详情和下载页共用同一组字段，打开一个项目详情就会
    // 把下载页解析的仓库/版本/文件全换掉，地址框是 A、文件列表是 B。
    val dReleases: List<Release> = emptyList(),
    val dTag: String = "",
    val dAssets: List<Asset> = emptyList(),
    val dAssetsLoading: Boolean = false,
    /** 拿到版本、但文件列表没解析出来时的原因（网络/限流），用来和「这个版本真没文件」区分 */
    val dAssetsNote: String = "",
    /** 详情页「更多」是否是展开的：提到状态里，返回键才能先退这一层 */
    val detailMore: Boolean = false,

    // 下载
    val urlInput: String = "",
    val parsing: Boolean = false,
    val parseErr: String? = null,
    /** 解析完了但仓库压根没发 Release：这时候要给的是一张说明卡，不是一行红字 */
    val noRelease: Boolean = false,
    /** 源码 ZIP 要用的默认分支 */
    val repoBranch: String = "",
    val parsedRepo: String = "",
    val releases: List<Release> = emptyList(),
    val selectedTag: String = "",
    val assets: List<Asset> = emptyList(),

    // 我的
    val favs: List<String> = emptyList(),
    val installed: List<Installed> = emptyList(),
    val histKind: String = "down",
    val history: List<HistEntry> = emptyList(),

    // 设置 / 账号
    val login: String = "",
    val engine: String = "auto",
    val targetLang: String = "ZH",
    val theme: String = "system",
    val accent: String = "cyan",
    val fontScale: Float = 1f,
    val concurrency: Int = 16,
    /** 下载限速，字节/秒；0 = 不限 */
    val maxBps: Long = 0L,
    val mirrorsText: String = "",
    val autoTransDesc: Boolean = true,
    /** 内容过滤：默认关，开了才按屏蔽词挡，设置里可关 */
    val safeOn: Boolean = false,
    val safeWords: String = "",
    val apiBase: String = "https://api.github.com",
    val diag: List<Diag>? = null,
    val diagRunning: Boolean = false,
    val busy: Boolean = false,
    /** 本机缓存占用（翻译缓存 + 图片 + 离线榜单），设置页「清缓存」旁边显示 */
    val cacheBytes: Long = 0L,
    /** 点了「直装」但还没下完的文件，用下载地址做键（同名文件可能来自不同仓库） */
    val installPending: Set<String> = emptySet(),
    // 更新日志中文
    val releaseZh: String? = null,
    val releaseZhLoading: Boolean = false,
    // 选型对比（最多两个）
    val compare: List<Repo> = emptyList(),
    val showCompare: Boolean = false,
    val favGroups: Map<String, String> = emptyMap(),
    val groupFilter: String = "全部",
    val apkLocs: List<com.fastgithub.app.data.Store.ApkLoc> = emptyList(),
    val gistId: String = "",
    val gistUrl: String = "",
    // 发版时间线
    val timeline: List<com.fastgithub.app.data.Release> = emptyList(),
    val timelineLoading: Boolean = false,
    val timelineRepo: String = "",
    val showTimeline: Boolean = false,
    // 网络检查
    val rescueSteps: List<com.fastgithub.app.data.NetworkRescue.Step> = emptyList(),
    val rescueRunning: Boolean = false,
    val showRescue: Boolean = false,
    val rescueDone: Boolean = false,
    // 订阅更新
    val checkingSubs: Boolean = false,
    val updates: List<Triple<String, String, String>> = emptyList(),
    // 离线榜单
    val offlineTrend: List<Repo> = emptyList(),
    // 按用途搜索的解释
    val intentHint: String = "",
    val pendingQuery: String = "",
    // 安装包签名变化警告
    val sigWarn: String? = "",
    // 安装包体检
    val apkInfo: com.fastgithub.app.data.ApkInspect.Info? = null,
    // 平替推荐
    val alts: List<Repo> = emptyList(),
    val altsLoading: Boolean = false,
    val altsFor: String = "",
    /** true = 这是列表行「像这个」弹层；详情页就地展开时为 false。
     *  之前没分开，在详情页点过「找同类」再返回列表，会莫名弹出一个挡住整页的弹层，看着像屏幕滑不动 */
    val altsPeek: Boolean = false,
    // Star 增速
    // 通道测速
    val testing: Boolean = false,
    val speedResults: List<com.fastgithub.app.data.SpeedTest.Result> = emptyList(),

    /** 版本选择表（下载页「换版本」打开） */
    val showVersions: Boolean = false,

    // ---- 盲盒发现
    val boxTier: String = "safe",
    /** 锁住的品类（Topics.id），空 = 不锁 */
    val boxCat: String = "",
    val boxWish: String = "",
    val boxLoading: Boolean = false,
    val boxRepo: Repo? = null,
    val boxWhy: String = "",
    val boxErr: String? = null,
    /** 开箱次数：变一次就重放一次卡片动画，同一个仓库再抽到也能看出来是「又摇了一次」 */
    val boxDrawn: Int = 0,

    // ---- 仓库猜谜
    val quizRepo: Repo? = null,
    val quizOpts: List<Repo> = emptyList(),
    val quizPicked: String = "",
    val quizRight: Boolean? = null,
    val quizStreak: Int = 0,
    val quizBest: Int = 0,
    val quizLoading: Boolean = false,
    val quizErr: String? = null,

    // ---- 同用途擂台
    val arena: List<Repo> = emptyList(),
    val arenaLoading: Boolean = false,
    val arenaTitle: String = "",
    val arenaErr: String? = null,
    val showArena: Boolean = false,

    val toast: String? = null
)

class AppVm(app: Application) : AndroidViewModel(app) {

    companion object {
        /** 搜索每页 50 条，GitHub 搜索最多给到 1000 条 = 20 页。界面和数据层的上限必须用同一个常量，
         *  以前界面写 34、数据层写 20，翻到第 20 页后「加载更多」就变成一个点不动的死按钮 */
        const val SEARCH_MAX_PAGE = 20
        const val SEARCH_PAGE_SIZE = 50
        /** 榜单接口最多翻到这里（每页 50） */
        const val TREND_MAX_PAGE = 12
        /** 专题最多翻到这里（每页 30，共 300 条） */
        const val TOPIC_MAX_PAGE = 10
    }

    val prefs = Prefs(app)
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui

    init {
        Store.init(app)
        Trans.init(app, prefs)
        Hx.apiBase = prefs.apiBase
        // 老版本的默认通道表里有一半已经失效：用户没改过就悄悄换成新的，改过的不动
        if (prefs.mirrorsVer < Mirrors.VER) {
            val cur = prefs.mirrorsText.trim()
            if (cur.isEmpty() ||
                Mirrors.parse(cur) == Mirrors.parse(Mirrors.oldDefaultText) ||
                Mirrors.parse(cur) == Mirrors.parse(Mirrors.oldDefaultText2)
            ) {
                prefs.mirrorsText = Mirrors.defaultText
            }
            prefs.mirrorsVer = Mirrors.VER
        }
        _ui.value = _ui.value.copy(
            login = prefs.login,
            engine = prefs.transEngine,
            targetLang = prefs.targetLang,
            theme = prefs.theme,
            accent = prefs.accent,
            fontScale = prefs.fontScale,
            concurrency = prefs.concurrency,
            maxBps = prefs.maxBps,
            mirrorsText = prefs.mirrorsText.ifBlank { Mirrors.defaultText },
            autoTransDesc = prefs.autoTransDesc,
            apiBase = prefs.apiBase,
            recentSearches = prefs.historyText.lines().filter { it.isNotBlank() },
            installPending = prefs.installPending,
            safeOn = prefs.safeOn,
            safeWords = prefs.safeWords,
            quizBest = prefs.quizBest
        )
        refreshLocal()
        watchAutoInstall()
        watchApkNames()
        loadOffline()
        set { it.copy(cacheBytes = calcCacheBytes()) }
    }

    /** 下载完成后自动拉起系统安装器（只有用户点了「直装」的文件才走这里） */
    private fun watchAutoInstall() {
        viewModelScope.launch {
            DownloadService.jobs.collect { list ->
                val pend = _ui.value.installPending
                if (pend.isEmpty()) return@collect
                val hit = list.firstOrNull { it.status == JobStatus.DONE && pend.contains(it.url) }
                if (hit != null) {
                    setInstallPending(_ui.value.installPending - hit.url)
                    toast("下载完成，正在唤起安装器")
                    com.fastgithub.app.ui.openLocal(getApplication(), hit.path)
                    return@collect
                }
                // 任务没下成（失败/被停/暂停）却还挂着「等安装」，按钮就永远灰着，
                // 用户点它没反应，看着就像「这个下载没有用」。这里把直装意图放掉。
                val dead = list.firstOrNull {
                    pend.contains(it.url) &&
                            (it.status == JobStatus.FAILED ||
                                    it.status == JobStatus.STOPPED ||
                                    it.status == JobStatus.PAUSED)
                }
                if (dead != null) {
                    setInstallPending(_ui.value.installPending - dead.url)
                }
            }
        }
    }

    fun cancelAutoInstall(url: String) = setInstallPending(_ui.value.installPending - url)

    /** 直装意图要落盘：进程被杀后任务恢复、下完仍需能自动拉起安装器 */
    private fun setInstallPending(next: Set<String>) {
        prefs.installPending = next
        set { it.copy(installPending = next) }
    }

    /**
     * 下完的 apk 立刻解析包名，存进 apkLocs。
     * 以前要等用户点「安装」再装完才可能有记录，于是「已装」里全是「还没建立包名关联」——
     * 那个状态对用户毫无用处：看不到应用名、打不开、删不了。现在下载落地就解析。
     */
    private var apkScanStarted = false

    /** 资产名 → (仓库, 版本号)，等文件真的下完再落「已装」记录 */
    private val pendingInstallTag = HashMap<String, Pair<String, String>>()

    private fun watchApkNames() {
        if (apkScanStarted) return
        apkScanStarted = true
        viewModelScope.launch {
            val seen = HashSet<String>()
            DownloadService.jobs.collect { list ->
                var changed = false
                for (j in list) {
                    if (j.status == JobStatus.FAILED || j.status == JobStatus.STOPPED) {
                        pendingInstallTag.remove(j.name)
                        continue
                    }
                    if (j.status != JobStatus.DONE) continue
                    val isApk = j.name.endsWith(".apk", ignoreCase = true)
                    val pend = pendingInstallTag[j.name]
                    if (!isApk && pend == null) continue
                    if (!seen.add(j.path)) continue

                    if (isApk && j.path.isNotBlank() && j.repo.isNotBlank()) {
                        val pkg = withContext(Dispatchers.IO) { resolveApkPkg(j.path) }
                        if (pkg != null) {
                            withContext(Dispatchers.IO) { Store.saveApkLoc(pkg, j.repo, j.path) }
                            changed = true
                        }
                    }
                    // 文件确实落在本地了，才算「装过」
                    if (pend != null) {
                        pendingInstallTag.remove(j.name)
                        val real = if (j.repo.isNotBlank()) j.repo else pend.first
                        withContext(Dispatchers.IO) { Store.markInstalled(real, pend.second) }
                        changed = true
                    }
                }
                if (changed) refreshLocal()
            }
        }
    }

    /** 从「已装」里删掉一条记录（不动本地文件，不动手机上的应用） */
    fun removeInstalled(full: String) {
        Store.removeInstalled(full)
        refreshLocal()
        toast("已从台账移除")
    }

    private fun resolveApkPkg(path: String): String? = try {
        val f = java.io.File(path)
        if (!f.exists() || f.length() <= 0L) null
        else getApplication<Application>().packageManager.getPackageArchiveInfo(path, 0)?.packageName
    } catch (e: Throwable) {
        null
    }

    /** 目录里认不出包名时，让用户手动把仓库和一个已装应用对上 */
    fun relateInstalled(full: String, pkg: String) {
        if (pkg.isBlank()) return
        Store.saveApkLoc(pkg, full, "")
        refreshLocal()
        toast("已关联到 " + pkg)
    }

    /** 从「已装」直接拉起应用；没有启动界面时返回 false，由界面给提示 */
    fun launchInstalled(pkg: String): Boolean {
        if (pkg.isBlank()) return false
        val ctx = getApplication<Application>()
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            com.fastgithub.app.data.Logs.w(ctx, "launch", e, pkg)
            false
        }
    }

    // 请求序号：切筛选/切语言太快时，旧请求回来不许覆盖新结果
    private var searchSeq = 0
    private var topicSeq = 0
    private var trendSeq = 0
    /** 仓库累计下载次数缓存（仓库全名 → 次数），同一次会话里不重复请求 */
    private val dlCache = HashMap<String, Int>()
    /** 仓库 → 版本列表（内存缓存，来回点详情不重复请求） */
    // accessOrder=true 的 LinkedHashMap 才是真 LRU：以前是「随便删一个」，常看的仓库反而被踢
    private val relCache = object : LinkedHashMap<String, List<Release>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Release>>?): Boolean =
            size > 24
    }
    /** 安装包识别的小时级额度计数：以前每次调用都从 0 数，实际远超 60 次/小时 */
    private var platWindowTs = 0L
    private var platWindowCount = 0
    private var detailSeq = 0

    private fun set(f: (UiState) -> UiState) {
        // 下载回调线程也会间接触发这里的更新，读-改-写必须是原子的
        _ui.update(f)
    }

    fun toast(msg: String) = set { it.copy(toast = msg) }

    fun consumeToast() = set { it.copy(toast = null) }

    fun setTab(i: Int) = set { it.copy(tab = i) }

    // ------------------------------------------------------------ 搜索

    fun setQuery(q: String) = set { it.copy(query = q) }

    /** 只记真实搜过的词，最近的排前面，最多留 20 条 */
    private fun pushHistory(raw: String) {
        val q = raw.trim()
        if (q.isBlank()) return
        val list = (listOf(q) + _ui.value.recentSearches.filterNot { it.equals(q, true) }).take(20)
        prefs.historyText = list.joinToString("\n")
        set { it.copy(recentSearches = list) }
    }

    fun removeHistory(q: String) {
        val list = _ui.value.recentSearches.filterNot { it.equals(q, true) }
        prefs.historyText = list.joinToString("\n")
        set { it.copy(recentSearches = list) }
    }

    fun clearSearchHistory() {
        prefs.historyText = ""
        set { it.copy(recentSearches = emptyList()) }
    }

    /** 点历史/热门话题：填词并直接搜 */
    fun searchNow(q: String) {
        set { it.copy(query = q) }
        search()
    }

    private fun reSearch() {
        if (_ui.value.query.isNotBlank()) search()
    }

    fun setQuality(q: String) = set { it.copy(quality = q) }

    fun setSort(s: String) {
        if (s == _ui.value.sort) return
        set { it.copy(sort = s) }
        reSearch()
    }

    fun setLang(l: String) {
        if (l == _ui.value.lang) return
        set { it.copy(lang = l) }
        reSearch()
    }

    fun setMinStars(n: Int) {
        if (n == _ui.value.minStars) return
        set { it.copy(minStars = n) }
        reSearch()
    }
    fun setPlatform(p: String) {
        if (p == _ui.value.platform) return
        set { it.copy(platform = p) }
        reSearch()
    }

    fun setCategory(c: String) {
        if (c == _ui.value.category) return
        set { it.copy(category = c) }
        reSearch()
    }

    fun clearFilters() {
        set { it.copy(platform = "全部", category = "全部") }
        if (_ui.value.query.isNotBlank()) search()
    }

    private fun fullQuery(s: UiState): String =
        (GitHubApi.buildQuery(s.query, s.lang, s.minStars, "", false) +
                (if (s.inReadme) " in:name,description,readme" else "") +
                Filters.suffix(s.platform, s.category)).trim()

    fun setInReadme(on: Boolean) {
        if (on == _ui.value.inReadme) return
        set { it.copy(inReadme = on) }
        reSearch()
    }

    /** 上一次真正发给 GitHub 的查询串。翻页必须用它：
     *  口语改写（"批量加字幕" → subtitle batch）和自动放宽后的查询跟输入框里不是一回事，
     *  以前 loadMore 用 fullQuery() 重算，第 2 页直接换了个搜索词。 */
    private var lastQuery: String = ""

    fun search() {
        val s = _ui.value
        val q = s.pendingQuery.ifBlank { fullQuery(s) }
        if (s.pendingQuery.isNotBlank()) set { it.copy(pendingQuery = "") }
        if (q.isBlank()) { toast("先输入关键词"); return }
        // 口语改写：只对「用户在搜索框里现敲的话」生效，不用改写成灾
        val it0 = if (s.pendingQuery.isNotBlank() || s.query.isNotBlank()) Intent.of(s.query) else Intent.Result(q, q, "")
        val qFinal = if (it0.q.isNotBlank() && (s.lang == "全部" || s.lang.isBlank())) it0.q else q
        if (Safe.queryBlocked(prefs, s.query)) {
            set { it.copy(results = emptyList(), total = 0, searching = false) }
            toast("这类关键词被内容安全策略拦下了")
            return
        }
        val mySeq = ++searchSeq
        set { it.copy(searching = true, searchErr = null, page = 1, loadingMore = false) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val (r, relaxed) = withContext(Dispatchers.IO) {
                // 0 条时自动放宽一次（去掉限定词再搜），别让用户对着空列表猜
                var res = GitHubApi.search(qFinal, s.sort, token, 50, 1)
                var didRelax = false
                if (res.total == 0 && res.error == null) {
                    val loose = Intent.relax(qFinal)
                    if (loose.isNotBlank() && loose != qFinal) {
                        val r2 = GitHubApi.search(loose, s.sort, token, 50, 1)
                        if (r2.total > 0) { res = r2; didRelax = true }
                    }
                }
                Store.log("search", s.query, "")
                res to didRelax
            }
            if (mySeq != searchSeq) return@launch
            if (r.error == null) {
                pushHistory(s.query)
                lastQuery = if (relaxed) Intent.relax(qFinal).ifBlank { qFinal } else qFinal
            }
            val (vis, hid) = Safe.split(prefs, r.items.distinctBy { it.fullName.lowercase() })
            set {
                it.copy(
                    searching = false,
                    results = vis,
                    searchHidden = hid,
                    total = r.total,
                    searchErr = r.error,
                    searchNote = it0.rewritten,
                    searchRelaxed = relaxed
                )
            }
            autoTranslateDescriptions(vis)
            ensurePlats(vis)
            refreshLocal()
        }
    }

    /** 翻页加载，GitHub 搜索最多给到 1000 条 */
    fun loadMore() {
        val s = _ui.value
        if (s.searching || s.loadingMore) return
        // 每页 50，GitHub 搜索最多给到 1000 条 = 20 页
        if (s.results.isEmpty() || s.results.size >= s.total || s.page >= SEARCH_MAX_PAGE) return
        // 用上次实际发出的那条查询翻页，保证第 2 页和第 1 页是同一个搜索结果
        val q = lastQuery.ifBlank { fullQuery(s) }
        val next = s.page + 1
        val mySeq = searchSeq
        set { it.copy(loadingMore = true) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val r = withContext(Dispatchers.IO) { GitHubApi.search(q, s.sort, token, 50, next) }
            if (mySeq != searchSeq) return@launch
            if (r.error != null) {
                set { it.copy(loadingMore = false) }
                toast(r.error)
                return@launch
            }
            val exists = _ui.value.results.map { it.fullName.lowercase() }.toHashSet()
            val (keep, hid) = Safe.split(prefs, r.items.filter { !exists.contains(it.fullName.lowercase()) })
            val more = keep
            set {
                it.copy(
                    loadingMore = false,
                    page = next,
                    results = it.results + more,
                    searchHidden = it.searchHidden + hid
                )
            }
            autoTranslateDescriptions(more)
            ensurePlats(more)
        }
    }

    /**
     * 简介翻译队列：谁滚进可见区谁进来，串行限速翻，翻完直接补到列表上。
     * 以前是「结果回来一次性翻前 6 条」，所以从第 7 条起都得手动点「译」。
     */
    private val transChannel = kotlinx.coroutines.channels.Channel<Repo>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private val transQueued = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val transFailed = java.util.concurrent.ConcurrentHashMap<String, Long>()

    private fun startTransWorker() {
        viewModelScope.launch(Dispatchers.IO) {
            for (r in transChannel) {
                try {
                    if (r.desc.isBlank() || _ui.value.descZh.containsKey(r.key)) continue
                    val bad = transFailed[r.key]
                    if (bad != null && System.currentTimeMillis() - bad < 5 * 60_000L) continue
                    set { it.copy(transBusy = it.transBusy + r.key) }
                    val tr = Trans.doTranslate(r.desc)
                    if (tr.text.isNotBlank() && tr.text != r.desc) {
                        set { it.copy(descZh = it.descZh + (r.key to tr.text)) }
                    } else {
                        transFailed[r.key] = System.currentTimeMillis()
                    }
                    kotlinx.coroutines.delay(70)
                } finally {
                    transQueued.remove(r.key)
                    set { it.copy(transBusy = it.transBusy - r.key) }
                }
            }
        }
    }

    /** 列表把「此刻在屏幕上的仓库」丢进来即可，重复的会自动去重 */
    @Volatile
    private var transWorkerStarted = false

    fun ensureTranslated(list: List<Repo>) {
        if (list.isEmpty() || !prefs.autoTransDesc) return
        if (!transWorkerStarted) {
            transWorkerStarted = true
            startTransWorker()
        }
        for (r in list) {
            if (r.desc.isBlank()) continue
            if (_ui.value.descZh.containsKey(r.key)) continue
            if (transQueued.add(r.key)) transChannel.trySend(r)
        }
    }

    private fun autoTranslateDescriptions(list: List<Repo>) = ensureTranslated(list)

    // ---------------------------------------------------------------- 安装包识别

    private val platChannel =
        kotlinx.coroutines.channels.Channel<String>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    private val platQueued = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    @Volatile private var platWorkersStarted = false

    /** 开三个 worker：一条 release 请求几百毫秒，串行会拖到列表都滚完了还没标完 */
    private fun startPlatWorkers() {
        if (platWorkersStarted) return
        platWorkersStarted = true
        repeat(3) {
            viewModelScope.launch(Dispatchers.IO) {
                for (full in platChannel) {
                    val key = full.lowercase()
                    try {
                        val known = Installable.cached(key)
                        val set = known ?: Installable.fetch(full, prefs.token)
                        if (set != null) applyPlats(key, set)
                    } finally {
                        platQueued.remove(key)
                        set { it.copy(platsTodo = (it.platsTodo - 1).coerceAtLeast(0)) }
                    }
                }
            }
        }
    }

    private fun applyPlats(key: String, plats: Set<Plat>) {
        fun patch(list: List<Repo>) = list.map {
            if (it.key == key) it.copy(plats = plats, platsChecked = true) else it
        }
        set {
            it.copy(
                results = patch(it.results),
                trending = patch(it.trending),
                // 专题、同类、推荐这几个列表以前漏掉了：它们只进过 ensurePlats 的队列，
                // 识别结果回来却没人回填，界面上永远卡在「识别安装包…」
                topicItems = patch(it.topicItems),
                alts = patch(it.alts),
                forYou = patch(it.forYou),
                detail = if (it.detail?.key == key) it.detail.copy(plats = plats, platsChecked = true) else it.detail
            )
        }
    }

    /** 把「此刻列表里的仓库」丢进来，重复的自动去重 */
    fun ensurePlats(list: List<Repo>) {
        if (list.isEmpty()) return
        startPlatWorkers()
        // 小时级额度：未登录 60 次/小时，登录态 400 次/小时；用完就停手，等下一个小时窗口
        val now = System.currentTimeMillis()
        if (now - platWindowTs > 3_600_000L) {
            platWindowTs = now
            platWindowCount = 0
        }
        val budget = ((if (prefs.token.isBlank()) 60 else 400) - platWindowCount).coerceAtLeast(0)
        if (budget <= 0) return
        // 没登录时每小时只有 60 次额度，一条 release 一个请求，全量识别会把搜索额度吃光
        // 一次调用最多放 10 条进队列；真正的天花板是小时级总额度
        val cap = 10
        var added = 0
        for (r in list) {
            if (added >= cap || added >= budget) break
            val k = r.key
            if (r.platsChecked || k.isBlank()) continue
            val known = Installable.cached(k)
            if (known != null) { applyPlats(k, known); continue }
            if (platQueued.add(k)) {
                platChannel.trySend(r.fullName)
                added++
            }
        }
        if (added > 0) {
            platWindowCount += added
            set { it.copy(platsTodo = it.platsTodo + added) }
        }
    }

    fun toggleInstallOnly() {
        val on = !_ui.value.installOnly
        set { it.copy(installOnly = on) }
        if (on) ensurePlats(_ui.value.results + _ui.value.trending)
    }

    /** 榜单自己的「只看能装」：和搜索分开，互不影响 */
    fun toggleTrendInstallOnly() {
        val on = !_ui.value.trendInstallOnly
        set { it.copy(trendInstallOnly = on) }
        if (on) ensurePlats(_ui.value.trending)
    }

    fun translateDesc(repo: Repo) {
        if (repo.desc.isBlank()) { toast("这个仓库没有简介"); return }
        viewModelScope.launch(Dispatchers.IO) {
            val tr = Trans.doTranslate(repo.desc)
            set {
                it.copy(
                    descZh = it.descZh + (repo.key to tr.text),
                    toast = if (tr.err != null && tr.text == repo.desc) tr.err else null
                )
            }
        }
    }

    /**
     * 列表行上的翻译按钮：没译过就译，译过就切回原文。
     * 以前译完按钮直接消失，用户没法看回原文，也没法对照译文对不对。
     */
    fun toggleDesc(repo: Repo) {
        if (_ui.value.descZh.containsKey(repo.key)) {
            set { it.copy(descZh = it.descZh - repo.key) }
        } else {
            translateDesc(repo)
        }
    }

    // ------------------------------------------------------------ 内容安全

    fun setSafeOn(on: Boolean) {
        prefs.safeOn = on
        set { it.copy(safeOn = on) }
        if (on) { search(); loadTrending() }
        toast(if (on) "已开启内容过滤" else "已关闭内容过滤")
    }

    fun setSafeWords(text: String) {
        prefs.safeWords = text
        set { it.copy(safeWords = text) }
        // 以前过滤关着也能存屏蔽词：存完毫无效果，用户以为坏了。存词就顺手把过滤打开
        if (text.isNotBlank() && !prefs.safeOn) {
            prefs.safeOn = true
            set { it.copy(safeOn = true) }
            toast("屏蔽词已保存，内容过滤已一起打开")
            search(); loadTrending()
        } else {
            toast(if (text.isBlank()) "屏蔽词已清空" else "屏蔽词已保存")
        }
    }

    fun blockRepo(repo: Repo) {
        Safe.blockRepo(prefs, repo.fullName)
        set { it.copy(results = it.results.filter { r -> r.fullName != repo.fullName }, trending = it.trending.filter { r -> r.fullName != repo.fullName }) }
        toast("已屏蔽 ${repo.fullName}")
    }

    fun blockOwner(repo: Repo) {
        Safe.blockOwner(prefs, repo.owner)
        set {
            it.copy(
                results = it.results.filter { r -> !r.owner.equals(repo.owner, true) },
                trending = it.trending.filter { r -> !r.owner.equals(repo.owner, true) }
            )
        }
        toast("已屏蔽作者 ${repo.owner}")
    }

    fun clearBlocks() {
        Safe.clearBlocks(prefs)
        set { it.copy() }
        toast("已清空手动屏蔽")
    }

    // ------------------------------------------------------------ 榜单

    fun setTrend(lang: String, since: String) {
        set { it.copy(trendLang = lang, trendSince = since) }
        loadTrending()
    }

    fun setTrendPlatform(p: String) {
        set { it.copy(trendPlatform = p) }
        loadTrending()
    }

    fun setTrendCategory(c: String) {
        set { it.copy(trendCategory = c) }
        loadTrending()
    }

    fun clearTrendFilters() {
        set { it.copy(trendPlatform = "全部", trendCategory = "全部") }
        loadTrending()
    }

    fun refreshTrending() = loadTrending()

    /** 进榜单页时调用：数据为空、或放了 20 分钟以上，就悄悄重拉一次，别让人一直看昨天的榜 */
    fun maybeRefreshTrend() {
        val s = _ui.value
        if (s.trendLoading) return
        if (s.trending.isEmpty()) { loadTrending(); return }
        if (System.currentTimeMillis() - s.trendAt > 20 * 60_000L) loadTrending()
    }

    /**
     * 榜单翻页。
     *
     * 官方 Trending 网页永远只给 20 条（GitHub 自己就这么定的），所以走到底时
     * 不再说「就这一页」，而是接着用 search 接口（按总星）往下补，并在列表中间插一条
     * 分隔说明——前半段是涨幅榜，后半段是总星标，口径不同但都是真数据。
     */
    fun loadMoreTrend() {
        val s = _ui.value
        if (s.trendLoading || s.trendLoadingMore) return
        if (s.trending.isEmpty()) return
        val fromWeb = s.trendFromWeb
        if (!fromWeb && s.trendPage >= TREND_MAX_PAGE) return
        if (!fromWeb && s.trendTotal > 0 && s.trending.size >= s.trendTotal) return
        val mySeq = trendSeq
        val next = if (fromWeb) 1 else s.trendPage + 1
        val webCount = if (fromWeb) s.trending.size else s.trendWebCount
        set { it.copy(trendLoadingMore = true) }
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                GitHubApi.trendingMore(
                    s.trendLang, s.trendSince, prefs.token.ifBlank { null },
                    s.trendPlatform, s.trendCategory, next
                )
            }
            if (mySeq != trendSeq) return@launch
            if (r.items.isEmpty()) {
                set {
                    it.copy(
                        trendLoadingMore = false,
                        trendTotal = it.trending.size,
                        trendPage = if (fromWeb) it.trendPage else it.trendPage
                    )
                }
                toast(if (fromWeb) "接口这次没返回内容，晚点再试" else "没有更多了")
                return@launch
            }
            val exists = _ui.value.trending.map { it.fullName.lowercase() }.toHashSet()
            val (keep0, hid) = Safe.split(prefs, r.items.filter { !exists.contains(it.fullName.lowercase()) })
            val plat = _ui.value.trendPlatform
            val keep = if (plat == "全部") keep0 else keep0.filter {
                com.fastgithub.app.data.Filters.platformRelevant(plat, it.fullName, it.desc, it.lang)
            }
            val dropped = keep0.size - keep.size
            val more = keep
            set {
                it.copy(
                    trending = it.trending + more,
                    trendHidden = it.trendHidden + hid + dropped,
                    trendPage = next,
                    trendTotal = if (r.total > 0) r.total else it.trendTotal,
                    trendLoadingMore = false,
                    // 从官方 20 条接过来：标记混排位置，之后按接口正常翻页
                    trendFromWeb = false,
                    trendMixed = true,
                    trendWebCount = webCount
                )
            }
            autoTranslateDescriptions(more)
            ensurePlats(more)
        }
    }

    // ---------------------------------------------------------------- 专题

    // ---------------------------------------------------------------- 盲盒 / 猜谜 / 擂台

    fun setBoxTier(id: String) { set { it.copy(boxTier = id) } }

    /** 再点一次同一个品类就是解锁；不锁时在全部用途里抽 */
    fun setBoxCat(id: String) { set { it.copy(boxCat = if (it.boxCat == id) "" else id) } }

    fun setBoxWish(w: String) { set { it.copy(boxWish = w) } }

    fun drawBox() {
        val s = _ui.value
        if (s.boxLoading) return
        if (Safe.queryBlocked(prefs, s.boxWish)) { toast("这句许愿里有被内容策略拦下的词"); return }
        val topic = Topics.byId(s.boxCat)
        val tier = s.boxTier
        val q = Blind.query(tier, topic, s.boxWish)
        set { it.copy(boxLoading = true, boxErr = null) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val res = withContext(Dispatchers.IO) { GitHubApi.search(q, "stars", token, 40) }
            if (res.error != null || res.items.isEmpty()) {
                set {
                    it.copy(
                        boxLoading = false,
                        boxErr = if (res.error != null) res.error
                        else "这个档位这一抽是空的，换个档位或解锁品类再摇一次"
                    )
                }
                return@launch
            }
            val (vis, _) = Safe.split(prefs, res.items.distinctBy { it.key })
            val seen = prefs.boxSeen
            // 先避开抽过的；全都抽过就允许重复，别让用户卡在「一直是同一个」
            val fresh = vis.filterNot { it.key in seen }
            val pool = (if (fresh.isNotEmpty()) fresh else vis).take(24)
            val pick = pool.random()
            prefs.boxSeen = seen + pick.key
            set {
                it.copy(
                    boxLoading = false,
                    boxRepo = pick,
                    boxWhy = Blind.why(tier, pick),
                    boxErr = null,
                    boxDrawn = it.boxDrawn + 1
                )
            }
            autoTranslateDescriptions(listOf(pick))
            ensurePlats(listOf(pick))
            Store.log("box", pick.fullName, "盲盒 · " + tier)
        }
    }

    // ---------------- 仓库猜谜：题面全部来自真实数据，不编造

    fun startQuiz() {
        val s = _ui.value
        if (s.quizLoading) return
        set { it.copy(quizLoading = true, quizErr = null, quizPicked = "", quizRight = null) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val base = withContext(Dispatchers.IO) {
                // 用当前榜单/结果当题库；没有就现拉一页热门
                val pool = (s.trending + s.results + s.topicItems).distinctBy { it.key }
                if (pool.size >= 3) pool
                else {
                    val r = GitHubApi.search("stars:>2000 pushed:>" + Blind.daysAgo(120), "stars", token, 30)
                    r.items
                }
            }
            val (vis, _) = Safe.split(prefs, base)
            val usable = vis.filter { it.desc.trim().length >= 12 }
            if (usable.size < 3) {
                set { it.copy(quizLoading = false, quizErr = "题库不够：先把榜单刷出来再玩") }
                return@launch
            }
            val answer = usable.random()
            val others = usable.filter { it.key != answer.key }.shuffled().take(2)
            set {
                it.copy(
                    quizLoading = false,
                    quizRepo = answer,
                    quizOpts = (others + answer).shuffled(),
                    quizPicked = "",
                    quizRight = null,
                    quizBest = maxOf(it.quizBest, it.quizStreak)
                )
            }
        }
    }

    fun answerQuiz(fullName: String) {
        val s = _ui.value
        val ans = s.quizRepo ?: return
        if (s.quizRight != null) return          // 已经答过，别让人连点刷分
        val right = fullName.equals(ans.fullName, true)
        val streak = if (right) s.quizStreak + 1 else 0
        if (streak > prefs.quizBest) prefs.quizBest = streak
        set {
            it.copy(
                quizPicked = fullName,
                quizRight = right,
                quizStreak = streak,
                quizBest = maxOf(it.quizBest, streak)
            )
        }
    }

    // ---------------- 同用途擂台：同一用途下抓 6 个真实仓库摆一张表

    fun openArena(topicId: String? = null, title: String = "") {
        val topic = Topics.byId(topicId ?: _ui.value.boxCat)
        val q = topic?.query ?: "apk stars:200..30000"
        val t = if (title.isNotBlank()) title else (topic?.title ?: "同类擂台")
        set { it.copy(showArena = true, arenaLoading = true, arena = emptyList(), arenaTitle = t, arenaErr = null) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val res = withContext(Dispatchers.IO) { GitHubApi.search(q, "stars", token, 12) }
            val (vis, _) = Safe.split(prefs, res.items.distinctBy { it.key })
            set {
                it.copy(
                    arenaLoading = false,
                    arena = vis.take(6),
                    arenaErr = if (res.error != null) res.error
                    else if (vis.isEmpty()) "这个用途没搜到活的仓库" else null
                )
            }
            ensurePlats(vis.take(6))
        }
    }

    fun closeArena() { set { it.copy(showArena = false) } }

    /** 擂台「一键全下」：按顺序把每个仓库的最新安装包排进下载队列 */
    fun downloadArenaAll() {
        val list = _ui.value.arena
        if (list.isEmpty()) { toast("擂台上还没有可下的"); return }
        for (r in list) downloadLatest(r.fullName)
        toast("已把 " + list.size + " 个仓库的最新版排进下载队列，没带安装包的会单独提示")
    }

    fun openTopic(id: String) {
        if (_ui.value.browseTopic == id) return
        topicSeq++
        set {
            it.copy(
                browseTopic = id, topicItems = emptyList(), topicErr = null,
                topicTotal = 0, topicPage = 1, topicLoading = true, topicLoadingMore = false
            )
        }
        loadTopic(id, 1)
    }

    fun closeTopic() {
        topicSeq++
        set { it.copy(browseTopic = "", topicItems = emptyList(), topicErr = null, topicLoading = false) }
    }

    fun loadMoreTopic() {
        val s = _ui.value
        val t = Topics.byId(s.browseTopic) ?: return
        if (s.topicLoading || s.topicLoadingMore) return
        if (s.topicTotal > 0 && s.topicItems.size >= s.topicTotal) return
        if (s.topicPage >= TOPIC_MAX_PAGE) return
        set { it.copy(topicLoadingMore = true) }
        loadTopic(t.id, s.topicPage + 1)
    }

    private fun loadTopic(id: String, page: Int) {
        val t = Topics.byId(id) ?: return
        val mySeq = topicSeq
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val r = withContext(Dispatchers.IO) { GitHubApi.search(t.query, "stars", token, 30, page) }
            if (mySeq != topicSeq) return@launch
            val (vis, hid) = Safe.split(prefs, r.items.distinctBy { it.fullName.lowercase() })
            if (r.error != null && page == 1) {
                set { it.copy(topicLoading = false, topicLoadingMore = false, topicErr = r.error) }
                return@launch
            }
            set {
                it.copy(
                    topicItems = if (page == 1) vis else (it.topicItems + vis).distinctBy { r0 -> r0.fullName },
                    topicTotal = if (r.total > 0) r.total else it.topicTotal,
                    topicPage = page,
                    topicLoading = false,
                    topicLoadingMore = false,
                    topicErr = null
                )
            }
            autoTranslateDescriptions(vis)
            ensurePlats(vis)
        }
    }

    /**
     * 「你可能还想要」：拿已装和收藏的仓库去问 GitHub「它们挂了哪些 topic」，
     * 用出现最多的那个 topic 搜同类高星项目。没装过也没收藏时什么都不显示，不编造推荐。
     *
     * 「换一批」必须真的换：以前种子固定 → topic 固定 → 查询固定 → 每次都是第 1 页同一批，
     * 用户点了半天列表纹丝不动。现在两件事一起轮换：候选 topic 换一个 + 搜索页往后走。
     */
    private var forYouTurn = 0

    fun loadForYou(force: Boolean = false) {
        val s = _ui.value
        if (s.forYouLoading) return
        if (!force && s.forYou.isNotEmpty()) return
        val seeds = (s.installed.map { it.fullName } + s.favs).distinct().take(6)
        if (seeds.isEmpty()) {
            set { it.copy(forYou = emptyList(), forYouNote = "") }
            return
        }
        if (force) forYouTurn++
        val turn = forYouTurn
        val shown = s.forYou.map { it.fullName.lowercase() }.toSet()
        set { it.copy(forYouLoading = true) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val (note, out) = withContext(Dispatchers.IO) {
                val counts = HashMap<String, Int>()
                for (seed in seeds) {
                    val ts = try { GitHubApi.topics(seed, token) } catch (_: Exception) { emptyList() }
                    // 只认能代表「同类」的 topic，太泛的（awesome、hacktoberfest）会把结果冲淡
                    for (t in ts.map { it.lowercase() }) {
                        if (t in setOf("awesome", "hacktoberfest", "awesome-list", "list")) continue
                        counts[t] = (counts[t] ?: 0) + 1
                    }
                }
                val cands = counts.entries.sortedByDescending { it.value }.map { it.key }
                if (cands.isEmpty()) return@withContext null to emptyList<Repo>()
                val topic = cands[turn % cands.size]
                // 同一个 topic 翻到第 1/2/3 页，保证「换一批」有内容变化
                val page = 1 + (turn / cands.size) % 3
                val known = seeds.map { it.lowercase() }.toSet()
                var got = emptyList<Repo>()
                var usedPage = page
                var last: String = "topic:$topic"
                for (p in listOf(page, page + 1, 1)) {
                    val r = GitHubApi.search("topic:$topic stars:200..50000", "stars", token, 20, p)
                    val fresh = r.items.filterNot { known.contains(it.fullName.lowercase()) }
                        .filterNot { shown.contains(it.fullName.lowercase()) }
                    if (fresh.isNotEmpty()) { got = fresh; usedPage = p; break }
                }
                // 三页都翻不出新东西：退回不过滤，至少不是空卡
                if (got.isEmpty()) {
                    val r = GitHubApi.search("topic:$topic stars:200..50000", "stars", token, 20, 1)
                    got = r.items.filterNot { known.contains(it.fullName.lowercase()) }
                }
                last = "topic:$topic" + (if (usedPage > 1) " · 第 $usedPage 页" else "")
                last to got.take(10)
            }
            if (note == null) {
                set { it.copy(forYouLoading = false, forYou = emptyList(), forYouNote = "") }
                return@launch
            }
            set {
                it.copy(
                    forYouLoading = false,
                    forYou = out,
                    forYouNote = "按你装过/收藏过的仓库推的：" + note
                )
            }
            autoTranslateDescriptions(out)
            ensurePlats(out)
        }
    }

    fun closeAlts() {
        set { it.copy(altsFor = "", altsPeek = false, alts = emptyList(), altsLoading = false) }
    }

    /** 列表行上的「像这个」：就地弹出同类，不用先进详情页 */
    fun altsOf(repo: Repo) = findAlts(repo, peek = true)

    fun loadTrending() {
        val s = _ui.value
        val mySeq = ++trendSeq
        set { it.copy(trendLoading = true) }
        viewModelScope.launch {
            var why = ""
            val r = withContext(Dispatchers.IO) {
                GitHubApi.trending(
                    s.trendLang,
                    s.trendSince,
                    prefs.token.ifBlank { null },
                    s.trendPlatform,
                    s.trendCategory
                ) { why = it }
            }
            if (mySeq != trendSeq) return@launch
            val (safeList, hid) = Safe.split(prefs, r.items.distinctBy { it.fullName.lowercase() })
            // 平台筛选时再剔一遍「只是自己打了 topic」的仓库，否则安卓分类里会混进 TypeScript 写的桌面工具
            val offTopic = if (s.trendPlatform == "全部") emptyList() else
                safeList.filterNot {
                    com.fastgithub.app.data.Filters.platformRelevant(
                        s.trendPlatform, it.fullName, it.desc, it.lang
                    )
                }
            val list = if (offTopic.isEmpty()) safeList else
                safeList.filterNot { r0 -> offTopic.any { it.fullName == r0.fullName } }
            set {
                it.copy(
                    trending = list,
                    trendHidden = hid + offTopic.size,
                    trendTotal = r.total,
                    trendPage = 1,
                    trendLoading = false,
                    trendLoadingMore = false,
                    trendAt = System.currentTimeMillis(),
                    trendFromWeb = r.fromWeb,
                    trendLabel = r.label,
                    trendMixed = false,
                    trendWebCount = 0
                )
            }
            if (list.isEmpty()) {
                toast(if (why.isBlank()) "没抓到榜单" else "抓榜单失败：$why（可在设置里做网络诊断）")
            }
            else {
                autoTranslateDescriptions(list)
                ensurePlats(list)
            }
        }
    }

    // ------------------------------------------------------------ 详情

    fun openDetail(repo: Repo) {
        val mySeq = ++detailSeq
        set {
            it.copy(
                detail = repo,
                detailMore = false,
                detailDownloads = dlCache[repo.key] ?: 0,
                readme = null,
                readmeZh = null,
                readmeLoading = true,
                dReleases = emptyList(),
                dTag = "",
                dAssets = emptyList(),
                dAssetsNote = "",
                dAssetsLoading = true
            )
        }
        if (!repo.platsChecked) ensurePlats(listOf(repo))

        // 版本列表和「累计下载次数」来自同一个接口：以前这里发两遍请求，
        // 未登录（10 次/分钟）打开两个项目就 403。现在只发一次，并按仓库记忆。
        val cached = relCache[repo.key]
        if (cached != null) {
            val sel = cached.firstOrNull()
            set {
                it.copy(
                    dReleases = cached,
                    dTag = sel?.tag ?: "",
                    dAssets = sel?.assets ?: emptyList(),
                    dAssetsLoading = false,
                    detailDownloads = dlCache[repo.key] ?: it.detailDownloads
                )
            }
        } else viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val (rels, relNote) = withContext(Dispatchers.IO) {
                val r = GitHubApi.releases(repo.owner, repo.name, token, 30)
                r to GitHubApi.lastNote
            }
            if (mySeq != detailSeq || _ui.value.detail?.key != repo.key) return@launch
            // 只留最近 24 个仓库的版本列表，淘汰由上面的 LRU 自己按最近访问顺序做。
            // 空结果（限流/断网）不要缓存：缓存了之后「重试」会直接命中这条空记录，
            // 看起来就是按钮点了没用
            if (rels.isEmpty()) relCache.remove(repo.key) else relCache[repo.key] = rels
            val n = rels.sumOf { it.downloads }
            if (rels.isNotEmpty() || !dlCache.containsKey(repo.key)) dlCache[repo.key] = n
            val sel = rels.firstOrNull()
            set {
                it.copy(
                    detailDownloads = if (rels.isNotEmpty()) n else it.detailDownloads,
                    dReleases = rels,
                    dTag = sel?.tag ?: "",
                    dAssets = sel?.assets ?: emptyList(),
                    dAssetsNote = if (sel?.assets.isNullOrEmpty()) relNote else "",
                    dAssetsLoading = false
                )
            }
        }

        viewModelScope.launch(Dispatchers.IO) { Store.log("view", repo.fullName, "") }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val md = withContext(Dispatchers.IO) { GitHubApi.readme(repo.owner, repo.name, token) }
            if (mySeq != detailSeq) return@launch
            set { it.copy(readme = md, readmeLoading = false) }
            if (prefs.autoTransDesc && repo.desc.isNotBlank() && !_ui.value.descZh.containsKey(repo.key)) {
                translateDesc(repo)
            }
            refreshLocal()
        }
    }

    /**
     * 详情页「重试」：先把这个仓库的版本缓存清掉再拉。
     * 以前重试就是再调一次 openDetail，命中缓存里的空结果，界面立刻又变回「没查到版本」——
     * 用户点十次都是一样的画面。
     */
    fun retryDetail() {
        val repo = _ui.value.detail ?: return
        relCache.remove(repo.key)
        openDetail(repo)
    }

    /** 详情页里换版本：只动详情自己的字段，不碰下载页 */
    fun selectDetailTag(tag: String) {
        val r = _ui.value.dReleases.firstOrNull { it.tag == tag } ?: return
        set { it.copy(dTag = tag, dAssets = r.assets) }
    }

    fun setDetailMore(on: Boolean) = set { it.copy(detailMore = on) }

    fun openTimeline(repo: Repo) {
        val mySeq = ++detailSeq
        set {
            it.copy(
                showTimeline = true,
                timelineLoading = true,
                timeline = emptyList(),
                timelineRepo = repo.fullName
            )
        }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val rs = withContext(Dispatchers.IO) {
                try {
                    GitHubApi.releases(repo.owner, repo.name, token, 30)
                } catch (e: Exception) {
                    emptyList()
                }
            }
            if (mySeq != detailSeq) return@launch
            set { it.copy(timelineLoading = false, timeline = rs) }
        }
    }

    fun closeTimeline() = set { it.copy(showTimeline = false) }

    /** 本地工具台账：已装清单导出 CSV，直接发出去 */
    fun exportLedger() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val f = withContext(Dispatchers.IO) {
                try {
                    val locs = Store.apkLocs()
                    val sb = StringBuilder()
                    sb.append("仓库,版本,包名,安装包文件,体积字节,状态,包路径\n")
                    for (i in Store.installed()) {
                        val loc = locs.firstOrNull { it.full.equals(i.fullName, true) }
                        val file = loc?.let { java.io.File(it.path) }
                        val exists = file?.exists() == true
                        sb.append(esc(i.fullName)).append(',')
                            .append(esc(i.tag)).append(',')
                            .append(esc(loc?.pkg ?: "")).append(',')
                            .append(esc(file?.name ?: "")).append(',')
                            .append(if (exists) file!!.length() else 0).append(',')
                            .append(
                                when {
                                    loc == null -> "无包名关联"
                                    exists -> "包在"
                                    else -> "包已删"
                                }
                            ).append(',')
                            .append(esc(loc?.path ?: "")).append('\n')
                    }
                    val dir = java.io.File(ctx.cacheDir, "share").apply { mkdirs() }
                    val name = "FastGitHub台账-" +
                            java.text.SimpleDateFormat("MMdd-HHmm", java.util.Locale.CHINA)
                                .format(java.util.Date()) + ".csv"
                    val out = java.io.File(dir, name)
                    out.writeText(sb.toString(), Charsets.UTF_8)
                    out
                } catch (e: Exception) {
                    null
                }
            }
            if (f == null) {
                toast("导出台账失败")
                return@launch
            }
            try {
                com.fastgithub.app.data.ShareCard.shareFile(
                    ctx, f, "text/csv", "导出台账"
                )
            } catch (e: Exception) {
                toast("打开发送面板失败")
            }
        }
    }

    private fun esc(v: String): String =
        if (v.contains(',') || v.contains('"') || v.contains('\n')) {
            "\"" + v.replace("\"", "\"\"") + "\""
        } else v

    fun openTool(id: String) = set { it.copy(tool = id) }

    fun closeTool() = set { it.copy(tool = null) }

    fun openSetting(id: String) = set { it.copy(setting = id) }

    fun closeSetting() = set { it.copy(setting = null) }

    fun closeDetail() {
        detailSeq++
        set {
            it.copy(
                detail = null,
                detailMore = false,
                readme = null,
                readmeZh = null,
                readmeLoading = false,
                dReleases = emptyList(),
                dTag = "",
                dAssets = emptyList(),
                dAssetsLoading = false
            )
        }
    }

    fun translateReadme() {
        val s = _ui.value
        val md = s.readme ?: return
        if (md.isBlank()) { toast("还没有 README"); return }
        set { it.copy(translating = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val plain = stripMarkdown(md).take(1800)
            val tr = Trans.doTranslate(plain)
            set {
                it.copy(
                    translating = false,
                    readmeZh = if (tr.text.isNotBlank()) tr.text else null,
                    toast = tr.err
                )
            }
        }
    }

    private fun stripMarkdown(md: String): String {
        var s = md
        s = s.replace(Regex("```[\\s\\S]*?```"), " ")
        s = s.replace(Regex("<!--[\\s\\S]*?-->"), " ")
        s = s.replace(Regex("<[^>]+>"), " ")
        s = s.replace(Regex("!\\[[^\\]]*]\\([^)]*\\)"), " ")
        s = s.replace(Regex("\\[([^\\]]*)]\\([^)]*\\)"), "$1")
        s = s.replace(Regex("(?m)^\\s{0,3}#{1,6}\\s*"), "")
        s = s.replace(Regex("(?m)^\\s*[-*+]\\s+"), "· ")
        s = s.replace(Regex("(?m)^\\s*>\\s?"), "")
        s = s.replace(Regex("[`*_~|]"), "")
        s = s.replace(Regex("\\n{2,}"), "\n")
        return s.trim()
    }

    // ------------------------------------------------------------ 收藏 / 已装

    fun toggleFav(repo: Repo) = toggleFavByName(repo.fullName)

    /** 收藏里点一条：直接进详情。以前是跳到下载页再解析一遍，等于绕路 */
    fun openByName(full: String) {
        val p = GitHubApi.parseRepoUrl(full) ?: return
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val r = withContext(Dispatchers.IO) { GitHubApi.repo(p.first, p.second, token) }
            if (r != null) openDetail(r)
            else toast("打不开 $full：网络或限流，稍后再试")
        }
    }

    fun toggleFavByName(full: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = Store.toggleFavorite(full)
            refreshLocal()
            set {
                // 取消收藏顺手从对比里摘掉：不然收藏页还写着「vscode vs X」，
                // 点「对比」还能看到已经不在收藏里的仓库
                it.copy(
                    compare = if (now) it.compare
                    else it.compare.filterNot { c -> c.fullName.equals(full, true) },
                    showCompare = if (now) it.showCompare
                    else it.showCompare && it.compare.count { c -> !c.fullName.equals(full, true) } >= 2,
                    toast = if (now) "已收藏 $full" else "已取消收藏"
                )
            }
        }
    }

    fun refreshLocal() {
        val kind = _ui.value.histKind
        viewModelScope.launch(Dispatchers.IO) {
            val f = Store.favorites()
            val ins = Store.installed()
            val h = Store.history(kind)
            val groups = Store.favGroups()
            val locs = Store.apkLocs()
            set {
                // 分组被清空/改名后，groupFilter 会指向一个已经不存在的分组：
                // 那时列表是空的、上面一排 chip 也没有一个是选中的，用户只会以为收藏丢了
                val gf = it.groupFilter
                val alive = gf == "全部" || gf == "未分组" ||
                        f.any { name -> groups[name] == gf }
                it.copy(
                    favs = f, installed = ins, history = h,
                    favGroups = groups, apkLocs = locs,
                    groupFilter = if (alive) gf else "全部"
                )
            }
        }
    }

    // ------------------------------------------------------------ 安装包体检

    fun inspectApk(path: String, expectedSha: String = "") {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) {
                com.fastgithub.app.data.ApkInspect.inspect(ctx, path, expectedSha)
            }
            val old = if (info.pkg.isBlank()) null else Store.apkRecords()[info.pkg]
            val warn = when {
                old == null || info.signature.isBlank() -> null
                !old.sig.equals(info.signature, ignoreCase = true) ->
                    "签名和上次（${old.sig}…）不一样，可能是换了作者或被人重新打包"
                else -> null
            }
            set { it.copy(apkInfo = info, sigWarn = warn) }
            if (info.pkg.isNotBlank() && info.signature.isNotBlank()) {
                val now = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                    .format(java.util.Date())
                Store.saveApkRecord(
                    Store.ApkRecord(info.pkg, info.versionCode, info.signature, info.sha256, now)
                )
            }
            if (warn != null) {
                com.fastgithub.app.data.Notify.post(getApplication(), 9500, "安装包签名变了", warn)
            }
        }
    }

    fun closeApkInfo() = set { it.copy(apkInfo = null, sigWarn = null) }

    // ------------------------------------------------------------ 找平替

    fun findAlts(repo: Repo, peek: Boolean = false) {
        val q = StringBuilder()
        if (repo.lang.isNotBlank()) q.append("language:").append(repo.lang.replace(" ", ""))
        val floor = maxOf(50, repo.stars / 5)
        q.append(" stars:>=").append(floor)
        // 一直在详情页就地展开，不另开整页
        set { it.copy(altsLoading = true, altsFor = repo.fullName, altsPeek = peek, alts = emptyList()) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val r = withContext(Dispatchers.IO) {
                GitHubApi.search(q.toString(), "stars", token, 24, 1)
            }
            val list = r.items
                .filterNot { it.fullName.equals(repo.fullName, true) }
                .filterNot { it.owner.equals(repo.owner, true) }
                .take(12)
            set {
                it.copy(
                    altsLoading = false,
                    alts = list,
                    toast = if (list.isEmpty()) (r.error ?: "没找到同类仓库") else null
                )
            }
        }
    }

    // ------------------------------------------------------------ 体检卡片

    fun shareHealth(repo: Repo) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val f = withContext(Dispatchers.IO) {
                com.fastgithub.app.data.ShareCard.render(
                    ctx, repo, com.fastgithub.app.data.Health.of(repo)
                )
            }
            if (f == null) { toast("生成图片失败"); return@launch }
            com.fastgithub.app.data.ShareCard.share(ctx, f)
        }
    }

    fun setGroupFilter(g: String) = set { it.copy(groupFilter = g) }

    fun setFavGroup(full: String, group: String) {
        Store.setFavGroup(full, group)
        set { it.copy(favGroups = Store.favGroups(), toast = if (group.isBlank()) "已移出分组" else "已归到「$group」") }
    }

    fun openAppInfo(pkg: String) {
        if (pkg.isBlank()) { toast("还不知道这个仓库的包名，先装一次或体检一次"); return }
        try {
            val ctx = getApplication<Application>()
            val i = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(android.net.Uri.parse("package:$pkg"))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (e: Exception) {
            toast("打不开应用信息页")
        }
    }

    fun deleteLocalApk(path: String?, pkg: String) {
        if (path.isNullOrBlank()) { toast("没有安装包路径记录"); return }
        try {
            val f = java.io.File(path)
            val ok = if (f.exists()) f.delete() else false
            Store.removeApkLoc(pkg)
            set { it.copy(apkLocs = Store.apkLocs(), toast = if (ok) "安装包已删除" else "文件已不在，记录已清") }
        } catch (e: Exception) {
            toast("删除失败：" + (e.message ?: "权限问题"))
        }
    }

    fun setHistKind(kind: String) {
        set { it.copy(histKind = kind, history = Store.history(kind)) }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) { Store.clearHistory() }
        refreshLocal()
        toast("浏览/下载/搜索记录已清空")
    }

    // ------------------------------------------------------------ 下载

    fun setUrlInput(v: String) = set { it.copy(urlInput = v) }

    fun parseUrl(rawIn: String? = null) {
        val raw = (rawIn ?: _ui.value.urlInput).trim()
        if (raw.isBlank()) { toast("先粘贴一个 GitHub 仓库或 releases 地址"); return }
        val p = GitHubApi.parseRepoUrl(raw)
        if (p == null) { toast("这不是 GitHub 仓库地址"); return }
        set {
            it.copy(
                urlInput = raw,
                parsing = true,
                parseErr = null,
                noRelease = false,
                repoBranch = "",
                parsedRepo = "${p.first}/${p.second}",
                releases = emptyList(),
                assets = emptyList(),
                selectedTag = ""
            )
        }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            // 失败原因必须在这一段里就抓走：lastNote 是全局单值，两个仓库同时解析会互相串台
            val (list, note) = withContext(Dispatchers.IO) {
                val rs = GitHubApi.releases(p.first, p.second, token, 30)
                val out = if (rs.isNotEmpty()) rs
                else {
                    val tag = p.third ?: GitHubApi.latestTag(p.first, p.second, token) ?: ""
                    if (tag.isBlank()) emptyList()
                    else listOfNotNull(GitHubApi.releaseByTag(p.first, p.second, tag, token))
                }
                out to GitHubApi.lastNote
            }
            if (list.isEmpty()) {
                // 真没 Release 和「网络/限流没拿到」要分开说：前者这个仓库就是没东西可下，
                // 后者再点一次可能就有了。
                val branch = withContext(Dispatchers.IO) {
                    GitHubApi.defaultBranch(p.first, p.second, token)
                }
                set {
                    it.copy(
                        parsing = false,
                        parseErr = if (note.isNotBlank() && !note.contains("404"))
                            "没拿到版本列表：$note（再点一次解析试试）" else null,
                        noRelease = !(note.isNotBlank() && !note.contains("404")),
                        repoBranch = branch
                    )
                }
                return@launch
            }
            val tag = p.third ?: list.first().tag
            val sel = list.firstOrNull { it.tag == tag } ?: list.first()
            set {
                it.copy(
                    parsing = false,
                    releases = list,
                    selectedTag = sel.tag,
                    assets = sel.assets
                )
            }
        }
    }

    fun selectTag(tag: String) {
        val r = _ui.value.releases.firstOrNull { it.tag == tag } ?: return
        // 换版本顺手把版本表收起来：不然用户选完还得自己关一次
        set { it.copy(selectedTag = tag, assets = r.assets, releaseZh = null, showVersions = false) }
    }

    fun openVersions() {
        if (_ui.value.releases.isEmpty()) { toast("还没解析出任何版本，先在上面点「解析」"); return }
        set { it.copy(showVersions = true) }
    }

    fun closeVersions() = set { it.copy(showVersions = false) }

    fun retryJob(j: JobState) {
        val ok = DownloadService.retry(getApplication(), j)
        toast(if (ok) "已重新加入：${j.name}" else "系统不允许后台启动下载，请保持前台")
    }

    fun cancelJob(j: JobState) {
        DownloadService.cancel(getApplication(), j.id)
        if (_ui.value.installPending.contains(j.url)) {
            setInstallPending(_ui.value.installPending - j.url)
        }
    }

    fun download(asset: Asset, install: Boolean = false, repo: String = "") {
        val ctx = getApplication<Application>()
        // 这三种情况以前都是「点了没反应」，现在每一条都明确说出来
        if (asset.url.isBlank()) { toast("这个文件没有下载地址，换一个版本或去网页下"); return }
        if (asset.name.isBlank()) { toast("这个文件没有文件名，换一个版本"); return }
        val sources = prefs.mirrors().map { Mirrors.combine(it, asset.url) }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
        if (sources.isEmpty()) {
            toast("加速通道配置里没有合法地址，去设置里改一下（第一行写 DIRECT 就是直连）")
            return
        }
        val res = DownloadService.enqueue(
            ctx,
            asset.url,
            asset.name,
            asset.size,
            asset.digest,
            sources,
            repo = repo.ifBlank { _ui.value.parsedRepo },
            exact = asset.sizeExact
        )
        when (res) {
            Enqueue.FAILED -> {
                toast("系统没允许启动下载服务，保持 App 在前台再点一次")
                return
            }
            Enqueue.DUPLICATE -> {
                // 已经在队列里：直接带用户去看那一条，不再谎称「已加入」
                closeDetail()
                set { it.copy(tab = 1, toast = "这个文件已经在下载队列里了：" + asset.name) }
                return
            }
            Enqueue.ADDED -> Unit
        }
        // 详情页盖在最上层，点了下载如果只是悄悄入队，用户完全看不到反应。
        // 这里直接把详情收起来、跳到下载页，进度就在眼前。
        closeDetail()
        if (install) setInstallPending(_ui.value.installPending + asset.url)
        set {
            it.copy(
                tab = 1,
                toast = if (install) "开始下载，完成后自动拉起安装器：${asset.name}" else "已加入下载队列：${asset.name}"
            )
        }
        // 入队自检：服务万一没接住（被系统杀、被电池策略拦），别让用户对着空队列发呆
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500)
            val landed = DownloadService.jobs.value.any { it.url == asset.url }
            if (!landed) toast("下载服务没接住「" + asset.name + "」，再点一次试试")
        }
    }

    /** 下载页里解析出来的仓库，给「这个版本没文件」时的出口用 */
    fun openParsedReleasePage() {
        val parts = _ui.value.parsedRepo.split("/")
        if (parts.size != 2) { toast("地址还没解析好，先在上面点一下「解析」"); return }
        openReleasePage(parts[0], parts[1], _ui.value.selectedTag)
    }

    fun downloadParsedSourceZip() {
        val parts = _ui.value.parsedRepo.split("/")
        if (parts.size != 2) { toast("地址还没解析好，先在上面点一下「解析」"); return }
        downloadSourceZip(parts[0], parts[1], _ui.value.selectedTag)
    }

    /** 当前详情页对应的仓库，供版本卡里的网页/源码包跳转用 */
    fun currentDetailRepo(): Repo? = _ui.value.detail

    /** 有些仓库只发源码，release 里一个附件都没有；这时给用户一个真正能走通的出口 */
    fun openReleasePage(owner: String, name: String, tag: String = "") {
        val url = if (tag.isBlank()) "https://github.com/$owner/$name/releases"
        else "https://github.com/$owner/$name/releases/tag/" + android.net.Uri.encode(tag)
        val ctx = getApplication<Application>()
        try {
            ctx.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            toast("没有可用的浏览器")
        }
    }

    /** 源码包（tag 对应的 zip），至少让「下载不了」有个能下的东西 */
    /** 仓库没有 Release、只有源码时，直接下默认分支的源码包 */
    fun downloadRepoSourceZip() {
        val parts = _ui.value.parsedRepo.split("/")
        if (parts.size != 2) { toast("地址还没解析好，先在上面点一下「解析」"); return }
        val branch = _ui.value.repoBranch.ifBlank { "main" }
        val name = parts[1]
        val url = "https://github.com/${parts[0]}/$name/archive/refs/heads/" +
                android.net.Uri.encode(branch) + ".zip"
        download(Asset("$name-$branch-src.zip", 0L, url, "", downloads = 0), false, _ui.value.parsedRepo)
    }

    /** 用系统浏览器打开仓库主页 */
    fun openParsedRepoPage() {
        val parts = _ui.value.parsedRepo.split("/")
        if (parts.size != 2) { toast("地址还没解析好，先在上面点一下「解析」"); return }
        val ctx = getApplication<Application>()
        try {
            ctx.startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://github.com/${parts[0]}/${parts[1]}")
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            toast("没有可用的浏览器")
        }
    }

    fun downloadSourceZip(owner: String, name: String, tag: String) {
        if (tag.isBlank()) { toast("还不知道版本号，先刷新一下"); return }
        val url = "https://github.com/$owner/$name/archive/refs/tags/" + android.net.Uri.encode(tag) + ".zip"
        download(Asset("$name-$tag-src.zip", 0L, url, "", downloads = 0), false, owner + "/" + name)
    }

    fun downloadLatest(full: String) {
        val p = GitHubApi.parseRepoUrl(full) ?: return
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            // 接口被限流也照样能拿：latestRelease 内部会自动退回网页解析
            val (rel, note) = withContext(Dispatchers.IO) {
                val r = GitHubApi.latestRelease(p.first, p.second, token)
                r to GitHubApi.lastNote
            }
            if (rel == null || rel.assets.isEmpty()) {
                toast(
                    "这个仓库的 Release 没带安装包，只发了源码" +
                            (if (note.isNotBlank()) "（$note）" else "") +
                            "；版本卡里有「去 Release 页面」和「下源码 ZIP」"
                )
                return@launch
            }
            val a = pickBestAsset(rel.assets)
            // 只有文件真正下完落地（见 watchApkNames）才记「已装」。
            // 以前这里立即写记录，下载失败 / 被取消也会留一条「已装」，用户明明没装上却看到台账里有它。
            pendingInstallTag[a.name] = full to rel.tag
            download(a, false, p.first + "/" + p.second)
        }
    }

    /** 优先 apk → 安装类 → 压缩包，跳过校验文件 */
    private fun pickBestAsset(list: List<Asset>): Asset {
        val bad = listOf(".sha256", ".sha512", ".sig", ".asc", ".md5", ".txt", ".json", ".yml", ".yaml")
        val usable = list.filterNot { a -> bad.any { a.name.endsWith(it, true) } }
        if (usable.isEmpty()) return list.first()
        return usable.firstOrNull { it.name.endsWith(".apk", true) }
            ?: usable.firstOrNull {
                it.name.endsWith(".zip", true) || it.name.endsWith(".exe", true) ||
                        it.name.endsWith(".msi", true) || it.name.endsWith(".dmg", true) ||
                        it.name.endsWith(".apk", true)
            }
            ?: usable.firstOrNull { it.name.endsWith(".tar.gz", true) || it.name.endsWith(".tgz", true) }
            ?: usable.maxByOrNull { it.size }
            ?: usable.first()
    }

    // ------------------------------------------------------------ 账号 / 同步

    fun saveAccount(token: String) {
        prefs.token = token.trim()
        if (token.isBlank()) {
            prefs.login = ""
            set { it.copy(login = "") }
            toast("已清除 Token")
            return
        }
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                try {
                    val json = com.fastgithub.app.data.Hx.get("https://api.github.com/user", token.trim())
                    org.json.JSONObject(json).optString("login", "")
                } catch (e: Exception) {
                    ""
                }
            }
            if (name.isBlank()) {
                set { it.copy(login = "") }
                toast("Token 无效或没网")
            } else {
                prefs.login = name
                set { it.copy(login = name) }
                toast("已登录：$name")
            }
        }
    }

    fun gistPush() {
        val ctx = getApplication<Application>()
        if (prefs.token.length < 10) { toast("先在设置里填 GitHub Token"); return }
        set { it.copy(busy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val r = Gist.push(ctx, prefs.token, prefs.gistId)
            if (r.ok) {
                prefs.gistId = r.gistId
                prefs.gistUrl = r.url
                _ui.value = _ui.value.copy(gistId = r.gistId, gistUrl = r.url)
            }
            set { it.copy(busy = false, toast = if (r.ok) "上传成功，${r.url}" else r.message) }
        }
    }

    fun gistPull() {
        val ctx = getApplication<Application>()
        if (prefs.token.length < 10) { toast("先在设置里填 GitHub Token"); return }
        set { it.copy(busy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val r = Gist.pull(ctx, prefs.token, prefs.gistId)
            if (r.ok) {
                prefs.gistId = r.gistId
                prefs.gistUrl = r.url
                _ui.value = _ui.value.copy(gistId = r.gistId, gistUrl = r.url)
                withContext(Dispatchers.Main) { refreshLocal() }
            }
            set { it.copy(busy = false, toast = if (r.ok) "已从云端恢复收藏和记录" else r.message) }
        }
    }

    // ------------------------------------------------------------ 设置

    fun updateSettings(
        theme: String? = null,
        accent: String? = null,
        fontScale: Float? = null,
        engine: String? = null,
        targetLang: String? = null,
        concurrency: Int? = null,
        maxBps: Long? = null,
        mirrors: String? = null,
        autoDesc: Boolean? = null,
        deeplKey: String? = null,
        baiduId: String? = null,
        baiduKey: String? = null
    ) {
        theme?.let { prefs.theme = it }
        accent?.let { prefs.accent = it }
        fontScale?.let { prefs.fontScale = it }
        engine?.let { prefs.transEngine = it }
        targetLang?.let { prefs.targetLang = it }
        concurrency?.let { prefs.concurrency = it }
        maxBps?.let { prefs.maxBps = it; set { st -> st.copy(maxBps = it) } }
        mirrors?.let { raw ->
            // 容错：补协议头、补结尾斜杠、丢掉空行，避免填错一个字符整条通道失效
            prefs.mirrorsText = raw.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map {
                    when {
                        it.equals("DIRECT", true) -> "DIRECT"
                        it.startsWith("http://") || it.startsWith("https://") -> it.trimEnd('/') + "/"
                        else -> "https://" + it.trimEnd('/') + "/"
                    }
                }
                .joinToString("\n")
        }
        autoDesc?.let { prefs.autoTransDesc = it }
        deeplKey?.let { prefs.deeplKey = it }
        baiduId?.let { prefs.baiduId = it }
        baiduKey?.let { prefs.baiduKey = it }

        Trans.init(getApplication(), prefs)

        set {
            it.copy(
                theme = prefs.theme,
                accent = prefs.accent,
                fontScale = prefs.fontScale,
                engine = prefs.transEngine,
                targetLang = prefs.targetLang,
                concurrency = prefs.concurrency,
                mirrorsText = prefs.mirrorsText.ifBlank { Mirrors.defaultText },
                autoTransDesc = prefs.autoTransDesc
            )
        }
    }

    fun applyNetwork(apiBase: String) {
        prefs.apiBase = apiBase.trim().ifBlank { "https://api.github.com" }
        Hx.apiBase = prefs.apiBase
        set { it.copy(apiBase = prefs.apiBase, toast = "网络设置已保存") }
    }

    fun diagnose() {
        if (_ui.value.diagRunning) return
        set { it.copy(diagRunning = true, diag = null) }
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { Diagnostics.run(prefs.mirrors()) }
            set { it.copy(diagRunning = false, diag = list) }
        }
    }

    fun checkUsage() {
        set { it.copy(busy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val msg = Trans.usage()
            set { it.copy(busy = false, toast = msg) }
        }
    }

    fun clearTransCache() {
        Trans.clearCache()
        toast("翻译缓存已清空")
    }

    /** 设置首页「清缓存」：翻译缓存 + README 图片 + 离线榜单，不动收藏和记录 */
    fun clearCaches() {
        Trans.clearCache()
        com.fastgithub.app.data.ImgCache.clear()
        com.fastgithub.app.data.Store.clearOffline()
        set { it.copy(offlineTrend = emptyList(), cacheBytes = calcCacheBytes()) }
        toast("缓存已清空（收藏、记录、已装都没动）")
    }

    /** 缓存占用：翻译缓存文件 + 图片内存缓存，都是本机能算出来的真实值 */
    fun calcCacheBytes(): Long {
        val trans = java.io.File(getApplication<Application>().filesDir, "trans_cache.txt")
            .let { if (it.exists()) it.length() else 0L }
        val offline = java.io.File(getApplication<Application>().filesDir, "offline.txt")
            .let { if (it.exists()) it.length() else 0L }
        return trans + offline + com.fastgithub.app.data.ImgCache.usedBytes()
    }

    /** 详情页右上角分享：真的走系统分享，不再拿分享图标当「在浏览器打开」用 */
    fun shareRepo(repo: com.fastgithub.app.data.Repo) {
        val ctx = getApplication<Application>()
        val link = repo.htmlUrl.ifBlank { "https://github.com/" + repo.fullName }
        val text = buildString {
            append(repo.fullName)
            if (repo.desc.isNotBlank()) append("\n").append(repo.desc)
            append("\n").append(link)
        }
        try {
            val i = android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_SUBJECT, repo.fullName)
                .putExtra(android.content.Intent.EXTRA_TEXT, text)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(android.content.Intent.createChooser(i, "分享这个仓库"))
        } catch (e: Exception) {
            toast("没有能分享的应用")
        }
    }

    /** 语义比较：远端比本机新才提示，避免「本机 5.x 却提示更新到 4.x」 */
    private fun newer(local: String, remote: String): Boolean {
        fun nums(v: String) = v.trim().trimStart('v', 'V').split('.', '-', '+')
            .mapNotNull { p -> p.takeWhile { it.isDigit() }.toIntOrNull() }
        val a = nums(local); val b = nums(remote)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return y > x
        }
        return false
    }

    fun checkUpdate(currentVersion: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val token = prefs.token.ifBlank { null }
            // 安卓版看自己的仓库，不要拿桌面版的 v4.x 当新版
            val tag = GitHubApi.latestTag("syq0622", "fast-github-android", token)
                ?: GitHubApi.latestTag("syq0622", "fast-github-android", null)
            set {
                when {
                    tag == null -> it.copy(toast = "检查更新失败：拿不到 Release 信息，稍后再试或先去设置做网络诊断")
                    newer(currentVersion, tag) -> it.copy(appUpdate = tag, toast = null)
                    else -> it.copy(appUpdate = null, toast = "已是最新版本 v$currentVersion")
                }
            }
        }
    }

    fun closeAppUpdate() = set { it.copy(appUpdate = null) }

    /** 一键更新：直接挑出该版本的 release APK 建任务，下完自动拉起系统安装器 */
    fun goUpdate(tag: String) {
        closeAppUpdate()
        val owner = "syq0622"
        val name = "fast-github-android"
        val page = "https://github.com/$owner/$name"
        viewModelScope.launch {
            set { it.copy(tab = 1, toast = "正在取 v$tag 的安装包…") }
            val token = prefs.token.ifBlank { null }
            val rel = withContext(Dispatchers.IO) {
                GitHubApi.releaseByTag(owner, name, tag, token)
                    ?: GitHubApi.latestRelease(owner, name, token)
            }
            val apks = rel?.assets?.filter { it.name.endsWith(".apk", true) }.orEmpty()
            // 优先装正式包，别把 debug 包塞给用户
            val apk = apks.sortedByDescending { it.name.contains("release", true) }.firstOrNull()
            if (apk == null) {
                setUrlInput(page)
                parseUrl(page)
                toast("没拿到 v$tag 的安装包，已到下载页，点「解析」手动挑一个 apk")
                return@launch
            }
            askInstallPermissionIfNeeded()
            download(apk, install = true, repo = "$owner/$name")
        }
    }

    /** Android 8+ 装 APK 要一次「允许安装未知应用」，没开就先带用户去开 */
    private fun askInstallPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
        val app = getApplication<Application>()
        if (app.packageManager.canRequestPackageInstalls()) return
        toast("这一步要先允许「安装未知应用」，允许后下载完会自动装")
        try {
            app.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    android.net.Uri.parse("package:" + app.packageName)
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) { }
    }

    /** 收藏过的仓库出现在列表里，就顺手记一条当天快照，不额外发请求 */
    // ------------------------------------------------------------ 按用途找

    fun searchByIntent(raw: String) {
        val (q, hint) = com.fastgithub.app.data.IntentSearch.toQuery(raw)
        if (q.isBlank()) { toast("先说你想干什么"); return }
        set { it.copy(query = raw.trim(), pendingQuery = q, intentHint = hint) }
        search()
    }

    // ------------------------------------------------------------ 网络检查

    fun closeRescue() = set { it.copy(showRescue = false, rescueSteps = emptyList(), rescueDone = false) }

    fun startRescue() {
        if (_ui.value.rescueRunning) return
        set { it.copy(showRescue = true, rescueRunning = true, rescueSteps = emptyList(), rescueDone = false) }
        val local = ArrayList<com.fastgithub.app.data.NetworkRescue.Step>()
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                com.fastgithub.app.data.NetworkRescue.run(
                    channels = prefs.mirrors()
                ) { idx, step ->
                    while (local.size <= idx) local.add(step)
                    local[idx] = step
                    val snapshot = local.toList()
                    set { it.copy(rescueSteps = snapshot) }
                }
            }
            // 把救回来的配置真正写下去
            if (r.apiBase.isNotBlank() && r.apiBase != prefs.apiBase) {
                prefs.apiBase = r.apiBase
                Hx.apiBase = r.apiBase
            }
            if (r.channel.isNotBlank()) {
                val list = prefs.mirrors().filterNot { it == r.channel }
                val text = (listOf(r.channel) + list).joinToString("\n")
                prefs.mirrorsText = text
            }
            set {
                it.copy(
                    rescueRunning = false,
                    rescueDone = true,
                    rescueSteps = local.toList(),
                    apiBase = prefs.apiBase,
                    mirrorsText = prefs.mirrorsText,
                    toast = if (r.apiBase.isNotBlank())
                        "已自动修好，正在刷新数据" else "暂时没连上，看下面结论"
                )
            }
            if (r.apiBase.isNotBlank()) {
                loadTrending()
                refreshLocal()
            }
        }
    }



    fun checkUpdates(silent: Boolean = false) {
        if (_ui.value.checkingSubs) return
        val favs = Store.favorites()
        if (favs.isEmpty()) {
            if (!silent) toast("先收藏几个仓库，才会帮你盯更新")
            return
        }
        set { it.copy(checkingSubs = true) }
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val known = Store.subs()
            val found = ArrayList<Triple<String, String, String>>()
            withContext(Dispatchers.IO) {
                for (f in favs.take(30)) {
                    val p = f.split("/")
                    if (p.size < 2) continue
                    val tag = GitHubApi.latestTag(p[0], p[1], token) ?: continue
                    val old = known.entries.firstOrNull { it.key.equals(f, true) }?.value
                    if (old.isNullOrBlank()) {
                        Store.setSub(f, tag)
                    } else if (!tag.equals(old, true)) {
                        Store.setSub(f, tag)
                        found.add(Triple(f, old, tag))
                    }
                }
            }
            prefs.lastCheckTs = System.currentTimeMillis()
            // 没有新版本时必须给个明确结论，否则按钮转一下恢复原样，用户以为没反应
            set {
                it.copy(
                    checkingSubs = false,
                    updates = found,
                    toast = if (!silent && found.isEmpty())
                        "查完了 ${favs.take(30).size} 个收藏，都在最新版" else it.toast
                )
            }
            val ctx = getApplication<Application>()
            for ((i, t) in found.withIndex()) {
                com.fastgithub.app.data.Notify.post(
                    ctx,
                    9000 + i,
                    "有新版本：${t.first}",
                    "${t.second} → ${t.third}，点开去下载"
                )
            }
            if (!silent) toast(
                if (found.isEmpty()) "收藏的仓库都没有新版本" else "发现 ${found.size} 个新版本"
            )
        }
    }

    // ------------------------------------------------------------ 离线榜单

    fun loadOffline() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = Store.offlineTrend()
            set { it.copy(offlineTrend = list) }
        }
    }

    // ------------------------------------------------------------ 更新日志翻译

    fun translateRelease() {
        val st = _ui.value
        val rel = st.releases.firstOrNull { it.tag == st.selectedTag } ?: return
        val body = rel.body
        if (body.isBlank()) { toast("这一版没有更新说明"); return }
        if (st.releaseZhLoading) return
        set { it.copy(releaseZhLoading = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val plain = stripMarkdown(body).replace(Regex("\\s+"), " ").trim().take(1500)
            val tr = Trans.doTranslate(plain)
            set {
                it.copy(
                    releaseZhLoading = false,
                    releaseZh = if (tr.text.isNotBlank()) tr.text else null,
                    toast = if (tr.text.isBlank()) (tr.err ?: "翻译没成功，可换个翻译引擎") else null
                )
            }
        }
    }

    // ------------------------------------------------------------ 选型对比

    fun toggleCompare(repo: Repo) {
        val cur = _ui.value.compare
        val hit = cur.firstOrNull { it.fullName.equals(repo.fullName, true) }
        val next = when {
            hit != null -> cur - hit
            cur.size >= 2 -> { toast("最多同时对比两个，先取消一个"); return }
            else -> cur + repo
        }
        set { it.copy(compare = next, showCompare = if (next.size == 2) true else it.showCompare) }
    }

    /** 收藏页里直接选对比：名字 → 仓库，再走同一套 toggleCompare */
    fun toggleCompareByName(full: String) {
        val cur = _ui.value.compare
        val hit = cur.firstOrNull { it.fullName.equals(full, true) }
        if (hit != null) { set { it.copy(compare = it.compare - hit) }; return }
        if (cur.size >= 2) { toast("最多同时对比两个，先取消一个"); return }
        val p = GitHubApi.parseRepoUrl(full) ?: return
        viewModelScope.launch {
            val token = prefs.token.ifBlank { null }
            val r = withContext(Dispatchers.IO) { GitHubApi.repo(p.first, p.second, token) }
            if (r != null) toggleCompare(r) else toast("拿不到 $full 的信息，稍后再试")
        }
    }

    fun openCompare() {
        if (_ui.value.compare.size < 2) { toast("先长按两个仓库加进对比"); return }
        set { it.copy(showCompare = true) }
    }

    fun closeCompare() = set { it.copy(showCompare = false) }

    fun clearReleaseZh() = set { it.copy(releaseZh = null) }

    fun clearCompare() = set { it.copy(compare = emptyList(), showCompare = false) }

    // ------------------------------------------------------------ 通道测速

    fun testMirrors() {
        if (_ui.value.testing) return
        val list = prefs.mirrors()
        set { it.copy(testing = true, speedResults = emptyList()) }
        viewModelScope.launch(Dispatchers.IO) {
            val rs = SpeedTest.probeAll(list) { r ->
                set { it.copy(speedResults = it.speedResults + r) }
            }
            set { it.copy(testing = false, speedResults = rs) }
            val best = SpeedTest.fastest(rs)
            if (best == null) toast("所有通道都没通，检查一下网络，或到设置里换一个 API 入口") else toast("最快的通道：" + Mirrors.short(best.channel))
        }
    }

    /** 把最快的那条挪到通道列表第一位并保存 */
    fun useFastestMirror() {
        val best = SpeedTest.fastest(_ui.value.speedResults) ?: run { toast("先测一次速"); return }
        val list = prefs.mirrors().filterNot { it == best.channel }
        val text = (listOf(best.channel) + list).joinToString("\n")
        prefs.mirrorsText = text
        set { it.copy(mirrorsText = text, toast = "已把 " + Mirrors.short(best.channel) + " 设为第一条通道") }
    }
}
