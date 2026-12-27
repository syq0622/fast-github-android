package com.fastgithub.app

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fastgithub.app.data.Asset
import com.fastgithub.app.data.Release
import com.fastgithub.app.data.Repo
import com.fastgithub.app.dl.DownloadService
import com.fastgithub.app.dl.JobState
import com.fastgithub.app.dl.JobStatus
import com.fastgithub.app.ui.AppBackground
import com.fastgithub.app.ui.FastGitHubTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class Shots {
    @get:Rule val rule = createComposeRule()
    private lateinit var vm: AppVm

    @Before fun setUp() {
        vm = AppVm(ApplicationProvider.getApplicationContext<Application>())
    }

    private fun shot(name: String, dark: Boolean = true, fontScale: Float = 1f, content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent {
            FastGitHubTheme(if (dark) "dark" else "light", "cyan", fontScale) {
                AppBackground { content() }
            }
        }
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    private fun repo(i: Int, name: String, desc: String, stars: Int, lang: String, extra: String = "") = Repo(
        fullName = "$name", owner = name.substringBefore("/"), name = name.substringAfter("/"),
        desc = desc, stars = stars, forks = stars / 7, lang = lang,
        updated = "2026-12-1$i", htmlUrl = "https://github.com/$name", license = "MIT",
        openIssues = stars / 40, sizeKb = 23000 + i * 1000
    )

    private val repos = listOf(
        repo(1, "microsoft/vscode", "Visual Studio Code — 跨平台代码编辑器，插件生态巨大", 168000, "TypeScript")
            .copy(plats = setOf(com.fastgithub.app.data.Plat.WINDOWS, com.fastgithub.app.data.Plat.MACOS, com.fastgithub.app.data.Plat.LINUX), platsChecked = true),
        repo(2, "deepseek-ai/DeepSeek-V3", "开源大模型权重与推理代码", 92000, "Python")
            .copy(plats = emptySet(), platsChecked = true),
        repo(3, "golang/go", "The Go programming language", 128000, "Go")
            .copy(plats = setOf(com.fastgithub.app.data.Plat.WINDOWS, com.fastgithub.app.data.Plat.MACOS, com.fastgithub.app.data.Plat.LINUX), platsChecked = true),
        repo(4, "JetBrains/compose-multiplatform", "Compose Multiplatform，一套 UI 跑多端", 16000, "Kotlin")
            .copy(plats = setOf(com.fastgithub.app.data.Plat.ANDROID), platsChecked = true)
    )

    private val base get() = com.fastgithub.app.UiState().copy(
        mirrorsText = com.fastgithub.app.data.Mirrors.defaultText
    )

    private fun demoJobs() = listOf(
        JobState(1, "vscode-setup-x64-1.96.exe", 104_000_000, 61_000_000, 3_400_000.0,
            JobStatus.RUNNING, channel = "直连"),
        JobState(2, "FastGitHub-android-release.apk", 5_907_992, 3_120_000, 0.0,
            JobStatus.RUNNING, channel = "hk.gh-proxy.com", retrying = true),
        JobState(3, "obs-studio-30.2.zip", 88_000_000, 88_000_000, 0.0, JobStatus.DONE,
            path = "/storage/emulated/0/Download/obs-studio-30.2.zip"),
        JobState(4, "node-v20.11.0-x64.msi", 30_000_000, 12_000_000, 0.0, JobStatus.PAUSED,
            channel = "直连"),
        JobState(5, "toonflow-2.1.0-android-arm64.apk", 179_306_496, 179_306_496, 0.0, JobStatus.FAILED,
            err = "SHA256 和 GitHub 公布的不一致（公共镜像缓存旧版本时会出现）。文件已保存完，可以强行安装试试",
            path = "/storage/emulated/0/Download/toonflow-2.1.0-android-arm64.apk", channel = "gh-proxy.com"),
        JobState(6, "python-3.12.1-amd64.exe", 26_000_000, 0, 0.0, JobStatus.QUEUED)
    )

    /** 0 字节时界面要说清在干嘛：探测通道 / 换通道 / 全挂了给原因和下一步 */
    /** 选了一个只打 tag 没传文件的版本：以前整块不渲染，看着像下载坏了 */
    @Test
    fun urlNoFile() {
        val st = base.copy(
            tab = 2,
            urlInput = "https://github.com/morluto/rea",
            parsedRepo = "morluto/rea",
            releases = listOf(
                Release("rea-agents-7.2.0", "rea-agents-7.2.0", "2026-12-17", "", emptyList()),
                Release("rea-agents-7.1.0", "rea-agents-7.1.0", "2026-12-10", "", emptyList())
            ),
            selectedTag = "rea-agents-7.2.0",
            assets = emptyList()
        )
        shot("27_url_nofile") { com.fastgithub.app.ui.DownloadScreen(vm, st, emptyList()) }
    }

    @Test
    fun downloadProbe() {
        val jobs = listOf(
            JobState(11, "Spotube-android-all-arch.apk", 94_834_905, 0, 0.0,
                JobStatus.RUNNING, channel = "探测通道"),
            JobState(12, "toonflow-2.1.0-android-arm64.apk", 179_306_496, 179_306_496, 0.0,
                JobStatus.FAILED,
                err = "SHA256 和 GitHub 公布的不一致（公共镜像缓存旧版本时会出现）。文件已保存完，可以强行安装试试",
                path = "/storage/emulated/0/Download/toonflow-2.1.0-android-arm64.apk",
                channel = "gh-proxy.com"),
            JobState(13, "Spotube-linux-x86_64.AppImage", 140_500_000, 0, 0.0,
                JobStatus.FAILED,
                err = "所有通道都没通，最后一条：release-assets.githubusercontent.com · Connection reset")
        )
        shot("26_download_probe") { com.fastgithub.app.ui.DownloadScreen(vm, base, jobs) }
    }

    @Test
    fun download() {
        shot("01_download") { com.fastgithub.app.ui.DownloadScreen(vm, base, demoJobs()) }
    }

    /** 系统字号调到最大档时会不会挤爆 */
    @Test
    fun fontBig() {
        shot("07_font_big", fontScale = 1.25f) { com.fastgithub.app.ui.DownloadScreen(vm, base, demoJobs()) }
    }

    @Test
    fun search() {
        val st = base.copy(
            tab = 0, query = "vscode", results = repos, total = 1284,
            recentSearches = listOf("vscode", "compose", "ffmpeg")
        )
        shot("02_search") { com.fastgithub.app.ui.SearchScreen(vm, st) }
    }

    @Test
    fun trend() {
        val st = base.copy(
            tab = 1,
            trending = repos,
            trendTotal = 25,
            trendFromWeb = true,
            trendLabel = "GitHub 官方 Trending",
            trendAt = System.currentTimeMillis()
        )
        shot("03_trend") { com.fastgithub.app.ui.TrendScreen(vm, st) }
    }

    /** 分类筛选：走官方 topic 分类页，结果必须和「全部」明显不同 */
    @Test
    fun trendTopic() {
        val games = listOf(
            com.fastgithub.app.data.Repo(
                "4ian/GDevelop", "4ian", "GDevelop", "Open-source, cross-platform game engine",
                30300, 0, "JavaScript", "", "https://github.com/4ian/GDevelop"
            ),
            com.fastgithub.app.data.Repo(
                "Anuken/Mindustry", "Anuken", "Mindustry", "The automation tower defense RTS",
                30200, 0, "Java", "", "https://github.com/Anuken/Mindustry"
            ),
            com.fastgithub.app.data.Repo(
                "libgdx/libgdx", "libgdx", "libgdx", "Desktop/Android/HTML5/iOS Java game development framework",
                25600, 0, "Java", "", "https://github.com/libgdx/libgdx"
            ),
            com.fastgithub.app.data.Repo(
                "Genymobile/scrcpy", "Genymobile", "scrcpy", "Display and control your Android device",
                118200, 0, "C", "", "https://github.com/ppy/osu"
            )
        )
        val st = base.copy(
            tab = 1,
            trending = games,
            trendTotal = 5354,
            trendFromWeb = false,
            trendLabel = "GitHub 搜索 · Android",
            trendCategory = "全部",
            trendPlatform = "Android",
            trendSince = "monthly",
            trendHidden = 21,
            trendAt = System.currentTimeMillis()
        )
        shot("24_trend_topic") { com.fastgithub.app.ui.TrendScreen(vm, st) }
    }

    @Test
    fun mine() {
        val st = base.copy(tab = 4, favs = listOf("microsoft/vscode", "golang/go"),
            installed = listOf(com.fastgithub.app.data.Installed("microsoft/vscode", "v1.96", 1766000000000)))
        shot("04_mine") { com.fastgithub.app.ui.MineScreen(vm, st) }
    }

    /** 工具入口卡：空数据状态下应该一屏能看到 */
    @Test
    fun mineTools() {
        val st = base.copy(tab = 3)
        shot("08_mine_tools") { com.fastgithub.app.ui.MineScreen(vm, st) }
    }

    @Test
    fun filterScreen() {
        shot("11_filter") {
            com.fastgithub.app.ui.FilterScreen(
                platforms = com.fastgithub.app.data.Filters.PLATFORMS,
                platform = "全部",
                onPlatform = {},
                categories = com.fastgithub.app.data.Filters.CATEGORIES,
                category = "All",
                onCategory = {},
                langOptions = listOf("全部", "Kotlin", "Python", "TypeScript", "Go", "Java", "Rust"),
                lang = "Kotlin",
                onLang = {},
                starOptions = listOf(0 to "不限", 1000 to "1k+", 10000 to "1万+", 50000 to "5万+"),
                minStars = 1000,
                onStars = {},
                activeCount = 2,
                onClear = {},
                onClose = {}
            )
        }
    }

    @Test
    fun moreActions() {
        // 以前这里靠 startMore 触发真实 vm，但渲染用的是静态 st，showMore 永远 false，
        // 于是「更多」页一张图都没被验证过。直接把 detailMore 放进 st。
        val st = base.copy(detail = repos[0], detailDownloads = 47000, detailMore = true)
        shot("12_more") {
            com.fastgithub.app.ui.DetailScreen(vm, st, repos[0])
        }
    }

    /** 浅色主题自查：以前只渲染深色，浅色下覆盖层透明、文字重叠的毛病全被藏住了 */
    @Test
    fun lightSetDownload() {
        val st = base.copy(setting = "download", concurrency = 24, theme = "light")
        shot("20_light_set_download", dark = false) { com.fastgithub.app.ui.SettingDetail(vm, st, "5.19.0") }
    }

    @Test
    fun lightMine() {
        val st = base.copy(
            tab = 3, theme = "light", favs = listOf("microsoft/vscode", "golang/go"),
            installed = listOf(com.fastgithub.app.data.Installed("microsoft/vscode", "v1.96", 1766000000000))
        )
        shot("21_light_mine", dark = false) { com.fastgithub.app.ui.MineScreen(vm, st) }
    }

    @Test
    fun lightDetail() {
        val st = base.copy(
            theme = "light", detail = repos[0],
            releases = listOf(Release("v1.96.0", "1.96.0", "2026-12-01", "", listOf(
                Asset("vscode-setup-x64.exe", 104_000_000L, "https://example.com/a.exe", downloads = 1200)
            ))),
            selectedTag = "v1.96.0",
            dReleases = listOf(Release("v1.96.0", "1.96.0", "2026-12-01", "", emptyList())),
            dTag = "v1.96.0"
        )
        shot("22_light_detail", dark = false) { com.fastgithub.app.ui.DetailScreen(vm, st, repos[0]) }
    }

    @Test
    fun lightSettings() {
        shot("23_light_settings", dark = false) { com.fastgithub.app.ui.SettingsScreen(vm, base.copy(theme = "light"), "5.19.0") }
    }

    /** 四 Tab 版：收藏独立成页 */
    @Test
    fun favoritesPage() {
        val st = base.copy(
            tab = 2,
            favs = listOf("microsoft/vscode", "golang/go", "square/okhttp"),
            favGroups = mapOf("golang/go" to "学习"),
            compare = repos.take(1)
        )
        shot("33_favorites") { com.fastgithub.app.ui.FavoritesScreen(vm, st) }
    }

    /** 榜单：官方 20 条到底时的「继续看更多」 */
    @Test
    fun trendWebEnd() {
        val st = base.copy(
            trending = repos, trendTotal = 0, trendFromWeb = true,
            trendLabel = "GitHub 官方 Trending", trendAt = System.currentTimeMillis()
        )
        shot("38_trend_web_end") { com.fastgithub.app.ui.DiscoverScreen(vm, st) }
    }

    /** 榜单：官方榜 + 接口补充混排，中间要有口径分隔说明 */
    @Test
    fun trendMixed() {
        val web = repos
        val more = listOf(
            repo(1, "torvalds/linux", "Linux kernel source tree", 190000, "C"),
            repo(2, "facebook/react", "The library for web and native user interfaces", 232000, "JavaScript")
        )
        val st = base.copy(
            trending = web + more, trendTotal = 1400, trendFromWeb = false,
            trendMixed = true, trendWebCount = web.size, trendPage = 1,
            trendLabel = "GitHub 官方 Trending", trendAt = System.currentTimeMillis()
        )
        shot("39_trend_mixed") { com.fastgithub.app.ui.DiscoverScreen(vm, st) }
    }

    /** 专题目录：「不知道想装什么」时的入口 */
    @Test
    fun topicsDir() {
        val st = base.copy(
            forYou = repos.take(4),
            forYouNote = "按你装过/收藏过的仓库推的：topic:android",
            favs = listOf("PiggyBackBayonet/MiAuto"),
            installed = listOf(com.fastgithub.app.data.Installed("PiggyBackBayonet/MiAuto", "v0.1.4", 0L))
        )
        shot("40_topics") { com.fastgithub.app.ui.DiscoverScreen(vm, st, initialMode = 2) }
    }

    /** 专题结果：同一个页面里进到某个专题，页头带返回 */
    @Test
    fun topicList() {
        val st = base.copy(
            browseTopic = "android",
            topicItems = repos,
            topicTotal = 286,
            topicPage = 1
        )
        shot("41_topic_list") { com.fastgithub.app.ui.DiscoverScreen(vm, st, initialMode = 2) }
    }

    /** 发现页的搜索态（榜单与搜索合并后） */
    @Test
    fun discoverSearch() {
        val st = base.copy(query = "okhttp", results = repos, total = 1280, searching = false)
        shot("34_discover_search") { com.fastgithub.app.ui.DiscoverScreen(vm, st) }
    }

    @Test
    fun settingLook() {
        shot("35_set_look") { com.fastgithub.app.ui.SettingDetail(vm, base.copy(setting = "look"), "5.19.0") }
    }

    @Test
    fun settingNet() {
        shot("36_set_net") { com.fastgithub.app.ui.SettingDetail(vm, base.copy(setting = "net"), "5.19.0") }
    }

    /** 底部导航：真机里是放在 AnimatedVisibility(align BottomCenter) 里的，
     *  这里同样包一层，复现「整条缩成一截、高光把图标裁掉」的测量事故 */
    @Test
    fun navBar() {
        shot("37_nav_bar") {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = true,
                    modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
                    enter = androidx.compose.animation.EnterTransition.None,
                    exit = androidx.compose.animation.ExitTransition.None
                ) {
                    com.fastgithub.app.ui.LiquidNavBar(
                        items = listOf(
                            com.fastgithub.app.ui.NavItem("发现", androidx.compose.material.icons.Icons.Filled.Search),
                            com.fastgithub.app.ui.NavItem("下载", com.fastgithub.app.ui.IconDownload),
                            com.fastgithub.app.ui.NavItem("收藏", androidx.compose.material.icons.Icons.Filled.Star),
                            com.fastgithub.app.ui.NavItem("我的", androidx.compose.material.icons.Icons.Filled.Person)
                        ),
                        selected = 0,
                        onSelect = {},
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    /** 启动页（动画走完的定格） */
    @Test
    fun splash() {
        shot("16_splash") { com.fastgithub.app.ui.SplashView(settled = true) }
    }

    @Test
    fun settings() {
        shot("05_settings") { com.fastgithub.app.ui.SettingsScreen(vm, base, "5.19.0") }
    }

    /** 设置二级页：外观 / 下载与通道 */
    @Test
    fun setAppearance() {
        val st = base.copy(setting = "appearance")
        shot("13_set_appearance") { com.fastgithub.app.ui.SettingDetail(vm, st, "5.19.0") }
    }

    @Test
    fun setDownload() {
        val st = base.copy(
            setting = "download",
            speedResults = listOf(
                com.fastgithub.app.data.SpeedTest.Result("DIRECT", true, 120, 218_400),
                com.fastgithub.app.data.SpeedTest.Result("https://gh-proxy.com/", true, 320, 205_000)
            )
        )
        shot("14_set_download") { com.fastgithub.app.ui.SettingDetail(vm, st, "5.19.0") }
    }

    @Test
    fun setNetwork() {
        val st = base.copy(setting = "network", apiBase = "https://gh-proxy.com/https://api.github.com")
        shot("15_set_network") { com.fastgithub.app.ui.SettingDetail(vm, st, "5.19.0") }
    }

    @Test
    fun detail() {
        val st = base.copy(
            detail = repos[0],
            detailDownloads = 47000,
            readme = "# Visual Studio Code\n\n跨平台代码编辑器。\n\n## 特性\n- 插件生态\n- 内置 Git\n\n## 安装\n1. 下载对应安装包\n2. 双击安装\n",
            releases = listOf(Release("v1.96.0", "1.96.0", "2026-12-01", "", listOf(
                Asset("vscode-setup-x64.exe", 104_000_000L, "", downloads = 1200),
                Asset("vscode-setup-arm64.exe", 102_000_000L, "", downloads = 300)
            ))),
            selectedTag = "v1.96.0",
            assets = listOf(Asset("vscode-setup-x64.exe", 104_000_000L, "", downloads = 1200)),
            dReleases = listOf(
                Release(
                    "v1.96.0", "1.96.0", "2026-12-01", "",
                    listOf(Asset("vscode-setup-x64.exe", 104_000_000L, "", downloads = 1200))
                )
            ),
            dTag = "v1.96.0",
            dAssets = listOf(Asset("vscode-setup-x64.exe", 104_000_000L, "", downloads = 1200))
        )
        shot("06_detail") { com.fastgithub.app.ui.DetailScreen(vm, st, repos[0]) }
    }

    /** release 只打 tag、不带附件：必须给出「去 Release 页 / 下源码 ZIP」而不是干瞪一个重试 */
    @Test
    fun detailNoAsset() {
        val rea = com.fastgithub.app.data.Repo(
            "morluto/rea", "morluto", "rea",
            "对任何事物进行逆向工程，重塑一切。从应用程序行为到原生二进制文件。",
            506000, 121000, "TypeScript", "", "https://github.com/morluto/rea"
        )
        val st = base.copy(
            detail = rea,
            detailDownloads = 0,
            readme = "# rea\n\n逆向工程工具集。",
            releases = listOf(
                Release("rea-agents-7.2.0", "rea-agents: v7.2.0", "2026-12-17", "", emptyList()),
                Release("rea-agents-7.1.0", "rea-agents: v7.1.0", "2026-12-10", "", emptyList())
            ),
            selectedTag = "rea-agents-7.2.0",
            assets = emptyList(),
            dReleases = listOf(
                Release("rea-agents-7.2.0", "rea-agents: v7.2.0", "2026-12-17", "", emptyList()),
                Release("rea-agents-7.1.0", "rea-agents: v7.1.0", "2026-12-10", "", emptyList())
            ),
            dTag = "rea-agents-7.2.0"
        )
        shot("25_detail_noasset") { com.fastgithub.app.ui.DetailScreen(vm, st, rea) }
    }

    /** 一个 release 挂 20 来个文件时，默认只摊开 apk，其余折起来 */
    @Test
    fun downloadGroup() {
        val names = listOf(
            "toonflow-2.1.0-android-arm64.apk" to 179_306_496L,
            "stable-macos-x64-toonflow.app.tar.zst" to 84_000_000L,
            "stable-macos-x64-update.json" to 346L,
            "stable-win-arm64-2wk7yurn5fkz.patch" to 19_000_000L,
            "stable-win-arm64-checksum.json" to 122L,
            "stable-win-arm64-toonflow.tar.zst" to 87_000_000L,
            "stable-win-arm64-update.json" to 204L,
            "stable-win-x64-2lnvbkpu11xir.patch" to 19_000_000L,
            "stable-win-x64-toonflow.tar.zst" to 95_000_000L,
            "stable-win-x64-update.json" to 201L,
            "toonflow-2.1.0-linux-arm64.deb" to 51_000_000L,
            "toonflow-2.1.0-linux-x64.deb" to 52_000_000L,
            "toonflow-2.1.0-macos-arm64.pkg" to 50_000_000L,
            "toonflow-2.1.0-macos-x64.pkg" to 51_000_000L,
            "toonflow-2.1.0-windows-x64-setup.exe" to 90_000_000L
        )
        val assets = names.map { (n, sz) ->
            Asset(n, sz, "https://example.com/$n", "sha256:5f2a", downloads = 0)
        }
        val st = base.copy(
            urlInput = "https://github.com/pipipi/toonflow",
            parsedRepo = "pipipi/toonflow",
            releases = listOf(Release("toonflow-2.1.0", "toonflow-2.1.0", "2026-12-18", "", assets)),
            selectedTag = "toonflow-2.1.0",
            assets = assets,
            dReleases = listOf(Release("toonflow-2.1.0", "toonflow-2.1.0", "2026-12-18", "", assets)),
            dTag = "toonflow-2.1.0",
            dAssets = assets,
            installPending = emptySet()
        )
        val jobs = listOf(
            JobState(21, "toonflow-2.1.0-android-arm64.apk", 179_306_496, 57_000_000, 1.2,
                JobStatus.RUNNING, channel = "gh-proxy.com")
        )
        shot("28_download_group") { com.fastgithub.app.ui.DownloadScreen(vm, st, jobs) }
    }

    /** 整个仓库都不传安装包：页面上必须先给出结论，而不是先摊一大段英文说明 */
    @Test
    fun downloadNoAssetRepo() {
        val body = "## [23.0.0] - 2026-12-21 - \"Seventeen new skills, restored licensing and a sharper Core\"\n\n" +
                "Seventeen new skills, a catalog-wide license restoration and a rebuilt Core and site experience " +
                "bring the catalog from 3,882 to 3,899. The batch adds local video dubbing alignment, iOS build " +
                "and test evidence, multi-cloud logging coverage, legal citation research and more."
        val rels = listOf("v23.0.0", "v22.9.0", "v22.8.0", "v22.7.0").map {
            Release(it, it, "2026-12-21", body, emptyList())
        }
        val st = base.copy(
            urlInput = "https://github.com/sickn33/agentic-awesome-skills",
            parsedRepo = "sickn33/agentic-awesome-skills",
            releases = rels,
            selectedTag = "v23.0.0",
            assets = emptyList(),
            dReleases = rels,
            dTag = "v23.0.0"
        )
        shot("29_download_noasset") { com.fastgithub.app.ui.DownloadScreen(vm, st, emptyList()) }
    }

    /** 仓库压根没发 Release（codecrafters-io/build-your-own-x 那种）：要有一张说明卡 */
    @Test
    fun downloadNoReleaseRepo() {
        val st = base.copy(
            urlInput = "https://github.com/codecrafters-io/build-your-own-x",
            parsedRepo = "codecrafters-io/build-your-own-x",
            releases = emptyList(),
            assets = emptyList(),
            selectedTag = "",
            noRelease = true,
            repoBranch = "master"
        )
        shot("30_download_norelease") { com.fastgithub.app.ui.DownloadScreen(vm, st, emptyList()) }
    }

    /** 解析中的加载态 */
    @Test
    fun downloadParsing() {
        val st = base.copy(
            urlInput = "https://github.com/codecrafters-io/build-your-own-x",
            parsedRepo = "codecrafters-io/build-your-own-x",
            parsing = true,
            releases = emptyList(),
            assets = emptyList()
        )
        shot("31_download_parsing") { com.fastgithub.app.ui.DownloadScreen(vm, st, emptyList()) }
    }

    /** 搜索空态：图标必须看得见（以前绿底配绿图标，只剩一块绿） */
    @Test
    fun searchEmpty() {
        val st = base.copy(
            query = "",
            results = emptyList(),
            total = 0,
            recentSearches = listOf("ai短剧", "视频", "短剧")
        )
        shot("32_search_empty") { com.fastgithub.app.ui.SearchScreen(vm, st) }
    }

    /** 盲盒：开出一张卡，档位/许愿/why 都要在同一屏里能读懂 */
    @Test
    fun boxDraw() {
        val st = base.copy(
            tab = 0,
            boxTier = "hunt",
            boxCat = "android",
            boxWish = "录屏",
            boxRepo = repos[3],
            boxWhy = "★16.0k，README 写得比星标用心 · 有Android安装包",
            boxDrawn = 3
        )
        shot("42_box_draw") { com.fastgithub.app.ui.BoxScreen(vm, st) }
    }

    /** 盲盒空态：还没摇过 */
    @Test
    fun boxEmpty() {
        shot("43_box_empty") { com.fastgithub.app.ui.BoxScreen(vm, base) }
    }

    /** 猜谜：答错那一帧 —— 正确答案绿、点错的选项红，两个同时在 */
    @Test
    fun quizWrong() {
        val st = base.copy(
            tab = 0,
            quizRepo = repos[1],
            quizOpts = listOf(repos[0], repos[1], repos[2]),
            quizPicked = repos[0].fullName,
            quizRight = false,
            quizStreak = 0,
            quizBest = 5
        )
        shot("44_quiz_wrong") { com.fastgithub.app.ui.QuizScreen(vm, st) }
    }

    /** 擂台：六行对比表 */
    @Test
    fun arena() {
        val list = (repos + listOf(
            repo(5, "Kunzisoft/KeePassDX", "安卓上的 KeePass 密码库客户端", 4800, "Kotlin").copy(
                plats = setOf(com.fastgithub.app.data.Plat.ANDROID), platsChecked = true),
            repo(6, "streetwriters/notesnook", "端到端加密的笔记应用", 12000, "TypeScript").copy(
                plats = setOf(com.fastgithub.app.data.Plat.ANDROID, com.fastgithub.app.data.Plat.WINDOWS), platsChecked = true)
        ))
        val st = base.copy(
            showArena = true,
            arena = list,
            arenaTitle = "手机能装的工具"
        )
        shot("45_arena") { com.fastgithub.app.ui.ArenaSheet(vm, st) }
    }

    /** 版本表：版本多的时候能看清单、知道自己在第几个，不用再猜 */
    @Test
    fun versionSheet() {
        val rels = (1..9).map { i ->
            Release("v2.${10 - i}.0", "v2.${10 - i}.0", "2026-12-${if (10 - i < 10) "0" else ""}${10 - i}",
                "", listOf(
                    Asset("app-arm64-v8a-release.apk", 14_500_000L, "https://example.com/a.apk", sizeExact = false),
                    Asset("app-armeabi-v7a-release.apk", 13_900_000L, "https://example.com/b.apk", sizeExact = false),
                    Asset("source.zip", 2_300_000L, "https://example.com/s.zip", sizeExact = false)
                ))
        }
        val st = base.copy(
            tab = 2,
            parsedRepo = "PiggyBackBayonet/MiAuto",
            releases = rels,
            selectedTag = "v2.6.0",
            showVersions = true
        )
        shot("46_version_sheet") { com.fastgithub.app.ui.VersionSheet(vm, st) }
    }

    /** 下载完成但体积/校验有疑问：黄字提示、文件保留、能装 —— 不再红字判失败 */
    @Test
    fun downloadWarn() {
        val jobs = listOf(
            JobState(21, "MiAuto-0.1.4(3).apk", 15_204_000, 15_204_000, 0.0, JobStatus.DONE,
                path = "/storage/emulated/0/Download/MiAuto-0.1.4(3).apk",
                err = "SHA256 和 GitHub 公布的不一致（镜像缓存旧版本或体积显示值不准时会出现）。文件已保存，能装就直接装")
        )
        val st = base.copy(
            tab = 2, parsedRepo = "PiggyBackBayonet/MiAuto", selectedTag = "v0.1.4",
            releases = listOf(Release("v0.1.4", "v0.1.4", "2026-12-20", "",
                listOf(Asset("MiAuto-0.1.4(3).apk", 15_204_000L, "https://example.com/m.apk", sizeExact = false)))),
            assets = listOf(Asset("MiAuto-0.1.4(3).apk", 15_204_000L, "https://example.com/m.apk", sizeExact = false))
        )
        shot("47_download_warn") { com.fastgithub.app.ui.DownloadScreen(vm, st, jobs) }
    }
}
