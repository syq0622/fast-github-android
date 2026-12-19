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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fastgithub.app.dl.DownloadService
import com.fastgithub.app.ui.DetailScreen
import com.fastgithub.app.ui.DownloadScreen
import com.fastgithub.app.ui.FastGitHubTheme
import com.fastgithub.app.ui.MineScreen
import com.fastgithub.app.ui.SearchScreen
import com.fastgithub.app.ui.SettingsScreen
import com.fastgithub.app.ui.TrendScreen

class MainActivity : ComponentActivity() {

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        askNotifications()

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
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
            val vm: AppVm = androidx.lifecycle.ViewModelProvider(this)[AppVm::class.java]
            vm.setUrlInput(text.trim())
            vm.setTab(2)
        }
    }

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun Root(vm: AppVm, st: UiState) {
    val snack = remember { SnackbarHostState() }
    val jobs by DownloadService.jobs.collectAsState()

    LaunchedEffect(st.toast) {
        val t = st.toast
        if (t != null) {
            snack.showSnackbar(t)
            vm.consumeToast()
        }
    }

    val detail = st.detail
    val act = LocalContext.current as? Activity
    var lastBack by remember { mutableStateOf(0L) }

    // 返回键 / 右滑返回：先关详情 → 再回搜索页 → 最后双击才退出
    BackHandler {
        when {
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            AnimatedVisibility(
                visible = detail == null,
                enter = slideInVertically(tween(220)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(120))
            ) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    val items = listOf(
                        Triple("搜索", Icons.Filled.Search, 0),
                        Triple("榜单", Icons.Filled.Star, 1),
                        Triple("下载", Icons.Filled.KeyboardArrowDown, 2),
                        Triple("我的", Icons.Filled.Person, 3),
                        Triple("设置", Icons.Filled.Settings, 4)
                    )
                    for ((label, icon, idx) in items) {
                        NavigationBarItem(
                            selected = st.tab == idx,
                            onClick = { vm.setTab(idx) },
                            icon = { Icon(icon, label) },
                            label = { Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            // 详情页从右侧滑入、返回时滑出；底部 Tab 之间淡入 + 轻微上浮
            AnimatedContent(
                targetState = detail,
                transitionSpec = {
                    if (targetState != null) {
                        (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(220))) with
                                (slideOutHorizontally(tween(220)) { -it / 8 } + fadeOut(tween(160)))
                    } else {
                        (slideInHorizontally(tween(240)) { -it / 8 } + fadeIn(tween(200))) with
                                (slideOutHorizontally(tween(240)) { it / 3 } + fadeOut(tween(160)))
                    }
                },
                label = "detail"
            ) { d ->
                if (d != null) {
                    DetailScreen(vm, st, d)
                } else {
                    AnimatedContent(
                        targetState = st.tab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 40 }) with
                                    fadeOut(tween(120))
                        },
                        label = "tab"
                    ) { tab ->
                        when (tab) {
                            0 -> SearchScreen(vm, st)
                            1 -> TrendScreen(vm, st)
                            2 -> DownloadScreen(vm, st, jobs)
                            3 -> MineScreen(vm, st)
                            else -> SettingsScreen(vm, st, BuildConfig.VERSION_NAME)
                        }
                    }
                }
            }
        }
    }
}
