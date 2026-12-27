package com.fastgithub.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.with
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fastgithub.app.dl.DownloadService
import com.fastgithub.app.ui.DetailScreen
import com.fastgithub.app.ui.DiscoverScreen
import com.fastgithub.app.ui.FavoritesScreen
import com.fastgithub.app.ui.DownloadScreen
import com.fastgithub.app.ui.FastGitHubTheme
import com.fastgithub.app.ui.LiquidNavBar
import com.fastgithub.app.ui.NavItem
import com.fastgithub.app.ui.MineScreen
import com.fastgithub.app.ui.ArenaSheet
import com.fastgithub.app.ui.VersionSheet
import com.fastgithub.app.ui.CompareScreen
import com.fastgithub.app.ui.RescueSheet
import com.fastgithub.app.ui.TimelineSheet
import com.fastgithub.app.ui.ToolSheet
import com.fastgithub.app.ui.ApkInfoDialog
import com.fastgithub.app.ui.SearchScreen
import com.fastgithub.app.ui.SettingDetail
import com.fastgithub.app.ui.SettingsScreen
import com.fastgithub.app.ui.TrendScreen

class MainActivity : ComponentActivity() {

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashLogger()
        WindowCompat.setDecorFitsSystemWindows(window, true)
        // 通知权限不再一进来就要：等用户真的点了下载再问，否则第一屏就是权限弹窗

        setContent {
            val vm: AppVm = viewModel()
            val st by vm.ui.collectAsState()

            FastGitHubTheme(st.theme, st.accent, st.fontScale) {
                Root(vm, st)
            }
        }

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val installPath = intent.getStringExtra("installPath")
        if (!installPath.isNullOrBlank()) {
            com.fastgithub.app.ui.openLocal(this, installPath)
            intent.removeExtra("installPath")
            return
        }
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            val vm: AppVm = androidx.lifecycle.ViewModelProvider(this)[AppVm::class.java]
            val clean = text.trim()
            vm.setUrlInput(clean)
            vm.setTab(1)
            // 分享进来直接解析：以前只把地址填进输入框，用户还得自己再点一下「解析」
            val m = Regex("github\\.com/[A-Za-z0-9._-]+/[A-Za-z0-9._-]+").find(clean)
            if (m != null) vm.parseUrl(clean)
        }
    }

    /** 任何未捕获异常先落盘，方便定位闪退；之后交回系统默认处理 */
    private fun installCrashLogger() {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val f = java.io.File(filesDir, "crash.log")
                // 只留最近 128KB：不设上限的话，反复闪退能把日志堆到几十 MB
                if (f.exists() && f.length() > 128 * 1024) {
                    val tail = f.readBytes().takeLast(64 * 1024).toByteArray()
                    f.writeBytes(tail)
                }
                f.appendText(
                    "\n===== " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                        .format(java.util.Date()) + " =====\n"
                )
                f.appendText(android.util.Log.getStackTraceString(e))
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(t, e)
        }
    }

    /** 第一次真正开始下载时再要通知权限：下载进度要在通知栏看，用户这时才明白为什么要给 */
    fun askNotifyOnce() {
        askNotifications()
    }

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalFoundationApi::class)
@Composable
private fun Root(vm: AppVm, st: UiState) {
    val snack = remember { SnackbarHostState() }
    val jobs by DownloadService.jobs.collectAsState()

    LaunchedEffect(st.toast) {
        val t = st.toast
        if (t != null) {
            // 连续点的时候别排队等上一条消失，新提示立刻顶掉旧的
            snack.currentSnackbarData?.dismiss()
            vm.consumeToast()
            snack.showSnackbar(t, withDismissAction = false, duration = SnackbarDuration.Short)
        }
    }

    // 启动页：冷启动先给一块品牌画面，再淡出到主界面
    var splash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        // 给启动动画留出跑完的时间，再淡出：以前 420ms 就关，进度条永远只画了一半
        kotlinx.coroutines.delay(780)
        splash = false
    }

    val detail = st.detail
    // 详情退场动画期间 detail 已经是 null，用最后一次的值兜住内容，不然会先变空白再滑出
    var lastDetail by remember { mutableStateOf<com.fastgithub.app.data.Repo?>(null) }
    LaunchedEffect(detail) { if (detail != null) lastDetail = detail }
    val act = LocalContext.current as? Activity

    // 状态栏 / 导航栏图标明暗跟着当前主题走：浅色主题下如果还是白图标，等于白底上看不见
    val bgColor = MaterialTheme.colorScheme.background
    val lightBars = bgColor.luminance() > 0.5f
    LaunchedEffect(lightBars) {
        val w = act?.window ?: return@LaunchedEffect
        // 窗口底色也换成当前主题色，浅色用户切页/返回时不再闪一下黑
        w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bgColor.toArgb()))
        val c = WindowCompat.getInsetsController(w, w.decorView)
        c.isAppearanceLightStatusBars = lightBars
        c.isAppearanceLightNavigationBars = lightBars
    }

    // 第一次真的开始下载时再要通知权限
    var askedNotify by remember { mutableStateOf(false) }
    LaunchedEffect(jobs.isNotEmpty()) {
        if (jobs.isNotEmpty() && !askedNotify) {
            askedNotify = true
            (act as? MainActivity)?.askNotifyOnce()
        }
    }

    var lastBack by remember { mutableStateOf(0L) }

    // 返回键 / 右滑返回：先关详情 → 再回搜索页 → 最后双击才退出
    BackHandler {
        when {
            st.showRescue -> vm.closeRescue()
            st.apkInfo != null -> vm.closeApkInfo()
            st.showTimeline -> vm.closeTimeline()
            st.showCompare -> vm.closeCompare()
            // 设置二级页先退回设置首页，再按一次才关掉设置
            st.setting != null && st.setting != "home" -> vm.openSetting("home")
            st.setting != null -> vm.closeSetting()
            st.tool != null -> vm.closeTool()
            detail != null -> vm.closeDetail()
            st.tab != 0 -> vm.setTab(0)
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBack < 2000L) act?.finish()
                else {
                    lastBack = now
                    vm.toast("再按一次返回退出")
                }
            }
        }
    }

    // 进前台时顺手检查一次收藏的更新（12 小时内只查一次，省配额）
    LaunchedEffect(Unit) {
        if (System.currentTimeMillis() - vm.prefs.lastCheckTs > 12 * 3600_000L) {
            vm.checkUpdates(silent = true)
        }
    }

    val pager = rememberPagerState(initialPage = st.tab)
    // st.tab 会不断变化，协程里要读最新值
    val tabNow by rememberUpdatedState(st.tab)

    /**
     * 手势划页的同步：只「跟随」，绝不反向拉回去。
     * 以前是 LaunchedEffect(st.tab, pager.isScrollInProgress)：手一松、isScrollInProgress 变 false，
     * 这个 effect 重启时页码还在回弹中间，于是按旧 tab 又 animate 回去——
     * 表现就是「划过去立马自己划回来」。
     */
    LaunchedEffect(pager) {
        snapshotFlow { Triple(pager.isScrollInProgress, pager.currentPage, pager.currentPageOffsetFraction) }
            .collect { (moving, page, off) ->
                if (!moving && off == 0f && page != tabNow) vm.setTab(page)
            }
    }

    /** 只有「点了底部导航 / 程序切页」才驱动动画 */
    LaunchedEffect(st.tab) {
        val target = st.tab
        if (pager.currentPage != target) {
            if (kotlin.math.abs(pager.currentPage - target) > 1) pager.scrollToPage(target)
            else pager.animateScrollToPage(target, animationSpec = androidx.compose.animation.core.tween(240))
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 四个入口只放「找东西 / 我下载的 / 我存的 / 账号与设置」，其余全部下沉
    val navItems = listOf(
        NavItem("发现", Icons.Filled.Search),
        NavItem("下载", com.fastgithub.app.ui.IconDownload),
        NavItem("收藏", Icons.Filled.Star),
        NavItem("我的", Icons.Filled.Person)
    )

    com.fastgithub.app.ui.AppBackground {
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snack) }
    ) { pad ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = pad.calculateTopPadding())
        ) {
            // 内容铺到底，列表可以滚到玻璃导航下面，形成真正透出来的效果。
            // 注意：pager 必须一直留在组合里，否则进详情再返回，列表会把滚动位置忘掉、跳回第一条。
            Box(
                Modifier
                    .fillMaxSize()
                    // 顶部让开状态栏：不加这层，页面标题会被挖孔/状态栏压住
                    .statusBarsPadding()
                    .padding(bottom = 84.dp + navBottom + 8.dp)
            ) {
                HorizontalPager(
                    pageCount = 4,
                    state = pager,
                    modifier = Modifier.fillMaxSize(),
                    beyondBoundsPageCount = 1
                ) { page ->
                    when (page) {
                        0 -> DiscoverScreen(vm, st)
                        1 -> DownloadScreen(vm, st, jobs)
                        2 -> FavoritesScreen(vm, st)
                        else -> MineScreen(vm, st)
                    }
                }
            }

            // 详情做成盖在列表上的一层，底下那页不销毁，返回时还在原来的位置
            AnimatedVisibility(
                visible = detail != null,
                modifier = Modifier.fillMaxSize(),
                enter = slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { it / 2 } +
                        fadeIn(tween(200)),
                exit = slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 2 } +
                        fadeOut(tween(160))
            ) {
                val d = detail ?: lastDetail
                if (d != null) DetailScreen(vm, st, d)
            }

            // 选了一个还没凑齐两个：浮动提示，点开看对比
            AnimatedVisibility(
                visible = st.compare.isNotEmpty() && !st.showCompare && detail == null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp + navBottom),
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(120))
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { if (st.compare.size == 2) vm.openCompare() else vm.toast("再长按一个仓库就能对比") }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (st.compare.size == 2) "对比 " + st.compare[0].name + " vs " + st.compare[1].name
                        else "已选 ${st.compare.size}/2 · 再长按一个仓库",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "×",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        modifier = Modifier.clickable { vm.clearCompare() }
                    )
                }
            }

            // 网络检查面板
            AnimatedVisibility(
                visible = st.showRescue,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(tween(180)) + slideInVertically(tween(260)) { it / 3 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(200)) { it / 3 }
            ) {
                RescueSheet(vm, st)
            }

            // 发版时间线
            AnimatedVisibility(
                visible = st.showTimeline,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(180)),
                exit = fadeOut(tween(140)) + slideOutVertically(tween(220)) { it / 4 }
            ) {
                TimelineSheet(vm, st)
            }

            // 「我的」工具二级页
            AnimatedVisibility(
                visible = st.tool != null,
                modifier = Modifier.fillMaxSize(),
                enter = slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(180)),
                exit = slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(140))
            ) {
                ToolSheet(vm, st)
            }

            // 设置二级页
            AnimatedVisibility(
                visible = st.setting != null,
                modifier = Modifier.fillMaxSize(),
                enter = slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(180)),
                exit = slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(140))
            ) {
                SettingDetail(vm, st, BuildConfig.VERSION_NAME)
            }

            // 版本选择表
            AnimatedVisibility(
                visible = st.showVersions,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(180)),
                exit = fadeOut(tween(140)) + slideOutVertically(tween(220)) { it / 4 }
            ) {
                VersionSheet(vm, st)
            }

            // 同用途擂台
            AnimatedVisibility(
                visible = st.showArena,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(180)),
                exit = fadeOut(tween(140)) + slideOutVertically(tween(220)) { it / 4 }
            ) {
                ArenaSheet(vm, st)
            }

            // 选型对比：全屏盖上来
            AnimatedVisibility(
                visible = st.showCompare,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically(tween(240)) { it / 4 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(200)) { it / 4 } + fadeOut(tween(140))
            ) {
                CompareScreen(vm, st)
            }

            st.apkInfo?.let { ApkInfoDialog(it, st.sigWarn) { vm.closeApkInfo() } }

            // 列表先淡出到底色，再从玻璃条下方穿过，避免文字硬切
            AnimatedVisibility(
                visible = detail == null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(120))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp + navBottom)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                                1f to MaterialTheme.colorScheme.background
                            )
                        )
                )
            }

            AnimatedVisibility(
                visible = detail == null && st.tool == null && st.setting == null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
                enter = slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(120))
            ) {
                LiquidNavBar(
                    items = navItems,
                    selected = st.tab,
                    onSelect = { vm.setTab(it) },
                    position = pager.currentPage + pager.currentPageOffsetFraction,
                    dragging = pager.isScrollInProgress,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 启动页盖在最上层，淡出后退出组合
            AnimatedVisibility(
                visible = splash,
                modifier = Modifier.fillMaxSize(),
                enter = androidx.compose.animation.EnterTransition.None,
                exit = fadeOut(tween(240))
            ) {
                com.fastgithub.app.ui.SplashView()
            }
        }
    }
    }
}
