package com.fastgithub.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.with
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.fastgithub.app.AppVm
import com.fastgithub.app.UiState
import com.fastgithub.app.data.ApkPick
import com.fastgithub.app.data.Asset
import kotlinx.coroutines.launch
import com.fastgithub.app.data.Filters
import com.fastgithub.app.data.HistEntry
import com.fastgithub.app.data.Repo
import com.fastgithub.app.data.humanSize
import com.fastgithub.app.data.humanSpeed
import com.fastgithub.app.data.shortNum
import com.fastgithub.app.dl.DownloadService
import com.fastgithub.app.dl.JobState
import com.fastgithub.app.dl.JobStatus
import java.io.File

private val LANGS = listOf("任何语言", "Kotlin", "Java", "Python", "C#", "C++", "JavaScript", "TypeScript", "Go", "Rust", "Swift", "Dart", "PHP")
private val SORTS = listOf(
    "" to "最佳匹配", "stars" to "星标", "updated" to "最近更新", "forks" to "Fork"
)
private val STARS = listOf(0 to "不限", 1000 to "1k+", 5000 to "5k+", 10000 to "10k+")

// ================================================================ 搜索

@OptIn(ExperimentalFoundationApi::class, androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun SearchScreen(vm: AppVm, st: UiState, embedded: Boolean = false) {
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    val uiScope = rememberCoroutineScope()
    var showFilters by remember { mutableStateOf(false) }
    // 筛选是整页的下一级，返回键先关筛选
    androidx.activity.compose.BackHandler(enabled = showFilters) { showFilters = false }
    var showIntent by remember { mutableStateOf(false) }
    var intentText by remember { mutableStateOf("") }
    // 剪贴板里的 GitHub 链接：只在用户点「粘贴」时读一次，不后台偷看
    val ctx = LocalContext.current
    var clipRepo by remember { mutableStateOf<String?>(null) }
    fun readClip() {
        val text = try {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.primaryClip?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)?.coerceToText(ctx)?.toString() ?: ""
        } catch (_: Throwable) {
            ""
        }
        if (text.isBlank()) { vm.toast("剪贴板是空的"); return }
        val m = Regex("github\\.com/([A-Za-z0-9._-]+)/([A-Za-z0-9._-]+)").find(text)
        val name = m?.groupValues?.get(2)?.removeSuffix(".git").orEmpty()
        if (m != null && name.isNotBlank() && m.groupValues[1] !in listOf("features", "topics", "pricing")) {
            clipRepo = m.groupValues[1] + "/" + name
        } else {
            // 不是仓库链接就当关键词直接搜，省一次手输
            vm.setQuery(text.trim().take(80))
            vm.toast("剪贴板里没有仓库链接，已填进搜索框")
        }
    }
    val active = Filters.activeCount(st.platform, st.category)
    val favSet = remember(st.favs) { st.favs.map { it.lowercase() }.toSet() }
    val installedMap = remember(st.installed) {
        st.installed.associate { it.fullName.lowercase() to it.tag }
    }
    // 往下滑时把输入框收起来，列表占满屏幕；回到顶部或点收起条再展开
    val collapsed by remember {
        androidx.compose.runtime.derivedStateOf {
            listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 140
        }
    }

    Column(
        Modifier
            .fillMaxSize()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            if (!embedded) {
                TabHead(
                    "搜索",
                    when {
                        st.searching -> "正在搜索…"
                        st.query.isBlank() -> "输入关键词，或直接粘 GitHub 链接"
                        else -> null
                    },
                    Modifier.padding(top = 14.dp, bottom = 10.dp)
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = !collapsed,
                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(100))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Field(
                        value = st.query,
                        onValueChange = { vm.setQuery(it) },
                        label = "",
                        placeholder = "例如 okhttp、compose",
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                        onImeAction = {
                            focus.clearFocus()
                            vm.search()
                        },
                        trailing = {
                            // 清空和粘贴以前紧贴在一起，点小叉经常变成粘剪贴板：隔开 6dp，叉缩到 30dp
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (st.query.isNotEmpty()) {
                                    Box(
                                        Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .clickable { vm.setQuery("") },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Clear,
                                            "清空输入",
                                            Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    "粘贴",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                        .clickable { readClip() }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        focus.clearFocus()
                        vm.search()
                    },
                    shape = RoundedCornerShape(12.dp),
                    enabled = !st.searching,
                    contentPadding = PaddingValues(horizontal = 15.dp, vertical = 12.dp)
                ) { Text(if (st.searching) "…" else "搜索", fontSize = 14.5.sp) }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = collapsed,
                enter = expandVertically(tween(160)) + fadeIn(tween(120)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(90))
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable {
                            uiScope.launch { listState.animateScrollToItem(0) }
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Search,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        st.query.ifBlank { "搜索 GitHub 仓库" },
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (clipRepo != null) {
                Spacer(Modifier.height(8.dp))
                ClipBanner(
                    repo = clipRepo!!,
                    onOpen = {
                        vm.searchNow(clipRepo!!)
                        clipRepo = null
                    },
                    onClose = { clipRepo = null }
                )
            }

            if (st.query.isNotBlank() || st.results.isNotEmpty() || showIntent) {
                Spacer(Modifier.height(8.dp))
                // 分两行排：原来 6 颗挤一行，最后一颗「最新」总被屏幕切掉半个字，像排版坏了
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScrollCompat(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Chip("按用途找", selected = showIntent, onClick = { showIntent = !showIntent })
                    // 「质量」以前是循环切换：点一下换一档，点三下才回到原点，用户不知道自己在哪一档。
                    // 现在跟「排序」一样给下拉，一屏看全所有档位
                    var qOpen by remember { mutableStateOf(false) }
                    Box {
                        Chip(
                            if (st.quality == "全部") "质量" else st.quality,
                            selected = st.quality != "全部",
                            onClick = { qOpen = true }
                        )
                        androidx.compose.material3.DropdownMenu(
                            expanded = qOpen,
                            onDismissRequest = { qOpen = false }
                        ) {
                            for (opt in com.fastgithub.app.data.Health.QUALITY_OPTIONS) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (opt == "全部") "全部质量" else opt,
                                            fontSize = 14.sp,
                                            color = if (opt == st.quality) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = { vm.setQuality(opt); qOpen = false }
                                )
                            }
                        }
                    }
                    Chip(
                        if (active > 0) "筛选 $active" else "筛选",
                        selected = showFilters || active > 0,
                        onClick = { showFilters = !showFilters }
                    )
                    Chip("只看能装", selected = st.installOnly, onClick = { vm.toggleInstallOnly() })
                    // 默认只搜名称/简介/topic，很多项目的用法只写在 README 里，开着才算搜全
                    Chip("含简介页", selected = st.inReadme, onClick = { vm.setInReadme(!st.inReadme) })
                    Spacer(Modifier.width(10.dp))
                }
                Spacer(Modifier.height(6.dp))
                // 排序从三个平行 chip 收成一个：三个都平铺时，和「筛选」挤在一起分不清谁控制什么
                var sortOpen by remember { mutableStateOf(false) }
                Box {
                    Chip(
                        "按" + (SORTS.firstOrNull { it.first == st.sort }?.second ?: "最佳匹配") + " ▾",
                        selected = false,
                        onClick = { sortOpen = true }
                    )
                    androidx.compose.material3.DropdownMenu(
                        expanded = sortOpen,
                        onDismissRequest = { sortOpen = false }
                    ) {
                        for ((key, label) in SORTS) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("按$label") },
                                onClick = { vm.setSort(key); sortOpen = false }
                            )
                        }
                    }
                }
            }

            if (showIntent) {
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(10.dp)
                ) {
                    Field(
                        value = intentText,
                        onValueChange = { intentText = it },
                        label = "你想干什么",
                        placeholder = "例如：批量给视频加字幕、压缩图片",
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                        onImeAction = {
                            focus.clearFocus()
                            showIntent = false
                            vm.searchByIntent(intentText)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.horizontalScrollCompat(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (ex in listOf("给视频加字幕", "批量改文件名", "无障碍去水印", "本地跑大模型", "压缩图片", "PDF 处理")) {
                            Chip(ex, false, {
                                intentText = ex
                                showIntent = false
                                vm.searchByIntent(ex)
                            }, dense = true)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "会用用途词自动拼成 GitHub 查询，比手打关键词命中率高",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (st.searchErr != null) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        st.searchErr,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (st.query.isNotBlank()) {
                        TextButton(onClick = { vm.search() }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text("重试", fontSize = 14.sp)
                        }
                    }
                }
            }
            if (st.results.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "共 " + shortNum(st.total) + " 个结果 · 按" +
                            (SORTS.firstOrNull { it.first == st.sort }?.second ?: "最佳匹配") + "排序" +
                            (if (st.intentHint.isNotBlank()) " · " + st.intentHint else "") +
                            (if (st.searchNote.isNotBlank()) " · 按「" + st.searchNote + "」搜" else "") +
                            (if (st.searchRelaxed) " · 已放宽条件" else "") +
                            (if (st.quality != "全部") {
                                val hidden = st.results.count { !com.fastgithub.app.data.Health.pass(it, st.quality) }
                                " · ${st.quality}（少 $hidden 条）"
                            } else "") +
                            (if (st.searchHidden > 0) " · 屏蔽规则挡了 ${st.searchHidden} 条" else "") +
                            (if (st.platsTodo > 0) " · 识别安装包 ${st.platsTodo} 个中" else
                                if (st.results.count { it.platsChecked } > 0)
                                    " · 能装 " + st.results.count { it.plats.isNotEmpty() } + " 条" else ""),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 真正显示出来的那批：质量筛选和「只看能装」都是客户端过滤，
        // 之前自动翻页拿的是过滤前的 st.results.size，一开筛选就永远滑不到触发点，
        // 表现就是「只出前 50 条，再往下没有了」
        val visible = st.results.filter {
            com.fastgithub.app.data.Health.pass(it, st.quality) &&
                    (!st.installOnly || it.plats.isNotEmpty() || !it.platsChecked)
        }

        // 滑到接近底部自动翻页
        LaunchedEffect(listState, visible.size, st.page) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                .collect { last ->
                    if (visible.isNotEmpty() && last >= visible.size - 3) vm.loadMore()
                }
        }

        // 换关键词/换筛选后回到顶部，不然停在上一次的位置看着像没刷新
        LaunchedEffect(st.searching, st.results.firstOrNull()?.fullName) {
            if (!st.searching && st.results.isNotEmpty() && listState.firstVisibleItemIndex > 0) {
                listState.animateScrollToItem(0)
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                st.searching && st.results.isEmpty() -> SkeletonList()
                st.results.isEmpty() -> EmptySearch(vm, st, listState) { showIntent = true }
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 96.dp)
                ) {
                    // 「只看能装」：还没识别完的先留着，识别完发现只有源码就自动消失
                    items(visible, key = { it.fullName }) { repo ->
                        androidx.compose.foundation.layout.Box(Modifier.animateItemPlacement()) {
                        LaunchedEffect(repo.key) { vm.ensureTranslated(listOf(repo)) }
                        RepoRow(
                            repo = repo,
                            desc = st.descZh[repo.key],
                            fav = favSet.contains(repo.fullName.lowercase()),
                            installedTag = installedMap[repo.fullName.lowercase()],
                            onClick = { vm.openDetail(repo) },
                            onFav = { vm.toggleFav(repo) },
                            onTranslate = { vm.toggleDesc(repo) },
                            onLongClick = { vm.toggleCompare(repo) },
                            translating = st.transBusy.contains(repo.key),
                            compared = st.compare.any { it.fullName.equals(repo.fullName, true) },
                            onAlts = { vm.altsOf(repo) }
                        )
                        }
                    }
                    item {
                        when {
                            st.loadingMore -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp), contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) }

                            // 上限用 AppVm 里的同一个常量：界面写 34、数据层写 20 的时候，
                            // 第 20 页之后这颗按钮点了什么都没发生
                            st.results.size < st.total && st.page < AppVm.SEARCH_MAX_PAGE -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                LoadMoreBar(
                                    // 数字按「已取回的条数」算，不是按可见条数：筛选藏起来的那几条下次翻页还会带回来。
                                    // 另外 GitHub 搜索最多只给前 1000 条，total 写 1.3k 的时候「还有 1280 条」是取不到的
                                    "加载更多 · 还能取 " + (minOf(
                                        st.total,
                                        AppVm.SEARCH_MAX_PAGE * AppVm.SEARCH_PAGE_SIZE
                                    ) - st.results.size).coerceAtLeast(0) + " 条",
                                    loading = st.loadingMore,
                                    onClick = { vm.loadMore() }
                                )
                            }

                            st.results.size < st.total -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "GitHub 搜索最多只给前 ${AppVm.SEARCH_MAX_PAGE * AppVm.SEARCH_PAGE_SIZE} 条，" +
                                            "已到上限 · 关键词写准一点能搜到更多",
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            else -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp), contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (visible.size != st.results.size)
                                        "到底了 · 已取回 ${st.results.size} 条，当前筛选下显示 ${visible.size} 条"
                                    else "到底了 · 共 ${st.results.size} 条",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // 滚远了给一个回顶按钮，长列表里比反复甩拇指省事
            androidx.compose.animation.AnimatedVisibility(
                visible = listState.firstVisibleItemIndex > 6 && st.results.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp),
                enter = androidx.compose.animation.fadeIn(tween(160)) + androidx.compose.animation.scaleIn(tween(180)),
                exit = androidx.compose.animation.fadeOut(tween(120)) + androidx.compose.animation.scaleOut(tween(140))
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                        .clickable { uiScope.launch { listState.animateScrollToItem(0) } },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowUp,
                        "回到顶部",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 筛选是下一级页面：从右侧滑进来，返回原列表
            androidx.compose.animation.AnimatedVisibility(
                visible = showFilters,
                modifier = Modifier.fillMaxSize(),
                enter = androidx.compose.animation.slideInHorizontally(tween(240)) { it / 4 } +
                        fadeIn(tween(180)),
                exit = androidx.compose.animation.slideOutHorizontally(tween(200)) { it / 4 } +
                        fadeOut(tween(140))
            ) {
                FilterScreen(
                    platforms = Filters.PLATFORMS,
                    platform = st.platform,
                    onPlatform = { vm.setPlatform(it) },
                    categories = Filters.CATEGORIES,
                    category = st.category,
                    onCategory = { vm.setCategory(it) },
                    langOptions = LANGS,
                    lang = st.lang,
                    onLang = { vm.setLang(it) },
                    starOptions = STARS,
                    minStars = st.minStars,
                    onStars = { vm.setMinStars(it) },
                    activeCount = active,
                    onClear = { vm.clearFilters() },
                    onClose = { showFilters = false }
                )
            }
        }
    }
}

@Composable
private fun EmptySearch(vm: AppVm, st: UiState, state: LazyListState, onIntent: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 96.dp)
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Search,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "想找点什么",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "输个名字，或者从下面挑一个开始",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (st.recentSearches.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("最近搜索", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "清空",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.clearSearchHistory() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
            items(st.recentSearches, key = { "h-" + it }) { q ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { vm.searchNow(q) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Search,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        q,
                        fontSize = 14.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // 删除按钮原来只有 28dp，手指稍微偏一点就点不到
                    IconButton(
                        onClick = { vm.removeHistory(q) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            "删除这条记录",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable { onIntent() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "不知道搜什么？说说你要干什么",
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text("按用途找", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(16.dp))
            Text("热门话题", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
        }
        items(HOT_TOPICS.chunked(3)) { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (t in row) {
                    Box(Modifier.weight(1f)) {
                        Chip(t, selected = false, onClick = { vm.searchNow(t) })
                    }
                }
                for (i in row.size until 3) Spacer(Modifier.weight(1f))
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            Text(
                if (st.query.isBlank()) "输入关键词开始搜索，也可以在「榜单」里看每日热门"
                else "没搜到相关仓库，换个关键词，或清掉筛选条件试试",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ClipBanner(repo: String, onOpen: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "剪贴板：$repo",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            "查看",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onOpen() }
                .padding(horizontal = 8.dp, vertical = 5.dp)
        )
        IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
            Icon(
                Icons.Filled.Close,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

private val HOT_TOPICS = listOf(
    "android", "compose", "kotlin",
    "ai agent", "rust", "vue",
    "cli", "self-hosted", "docker"
)

// ================================================================ 榜单

@OptIn(ExperimentalFoundationApi::class, androidx.compose.animation.ExperimentalAnimationApi::class)
@Composable
fun TrendScreen(vm: AppVm, st: UiState, embedded: Boolean = false) {
    LaunchedEffect(Unit) { vm.maybeRefreshTrend() }
    var showFilters by remember { mutableStateOf(false) }
    // 筛选是整页的下一级，返回键先关筛选
    androidx.activity.compose.BackHandler(enabled = showFilters) { showFilters = false }
    val active = Filters.activeCount(st.trendPlatform, st.trendCategory)
    val sinceList = listOf(
        "daily" to "今日", "weekly" to "本周", "monthly" to "本月", "yearly" to "全年",
        "new" to "新晋", "pushed" to "刚更新"
    )
    val trendList = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val favSet = remember(st.favs) { st.favs.map { it.lowercase() }.toSet() }

    // 换口径、换语言、换筛选后列表回到顶部：不然内容已经变了，视线还停在原来那条，
    // 看起来就像「点了没反应」
    LaunchedEffect(st.trendSince, st.trendLang, st.trendPlatform, st.trendCategory) {
        if (st.trending.isNotEmpty()) trendList.scrollToItem(0)
    }

    // 只看能装是客户端过滤：判据必须用过滤后的条数，否则一开这个开关就再也滑不到触发点
    val trendShown = if (!st.trendInstallOnly) st.trending
    else st.trending.filter { it.plats.isNotEmpty() || !it.platsChecked }
    // 混排说明要插在「官方 20 条之后」的第一条上；过滤后位置会变，所以按仓库名算
    val webNames = remember(st.trending, st.trendWebCount) {
        st.trending.take(st.trendWebCount).map { it.fullName.lowercase() }.toSet()
    }
    val mixDividerAt = if (st.trendMixed) trendShown.indexOfFirst { it.fullName.lowercase() !in webNames } else -1
    // 名次按原始榜单算：过滤掉几条后，原来的第 5 名不该变成第 3 名
    val trendRank = remember(st.trending) {
        st.trending.withIndex().associate { (i, r) -> r.fullName.lowercase() to i + 1 }
    }

    LaunchedEffect(trendList, trendShown.size, st.trendPage) {
        snapshotFlow { trendList.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last ->
                if (trendShown.isNotEmpty() && last >= trendShown.size - 3) vm.loadMoreTrend()
            }
    }

    Column(
        Modifier
            .fillMaxSize()
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.90f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            val spin = rememberInfiniteTransition(label = "refreshSpin")
            val angle by spin.animateFloat(
                0f, 360f,
                infiniteRepeatable(tween(900, easing = LinearEasing)),
                label = "refreshAngle"
            )
            if (!embedded) {
                TabHead(
                    "榜单",
                    if (st.trending.isEmpty()) "正在取 GitHub Trending"
                    else {
                        val need = st.trending.count { it.desc.isNotBlank() }
                        val got = st.trending.count { st.descZh.containsKey(it.key) }
                        val src = st.trendLabel.ifBlank {
                            if (st.trendFromWeb) "GitHub 官方 Trending" else "接口近似榜"
                        }
                        val when_ = if (st.trendAt > 0)
                            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                                .format(java.util.Date(st.trendAt)) else ""
                        "$src" + (if (when_.isNotBlank()) " · $when_ 更新" else "") +
                                " · ${st.trending.size} 个仓库" +
                                (if (st.platsTodo > 0) " · 正在识别安装包" else "")
                    },
                    Modifier.padding(top = 14.dp, bottom = 10.dp)
                ) {
                    IconButton(
                        onClick = { vm.refreshTrending() },
                        enabled = !st.trendLoading
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            "刷新榜单",
                            tint = if (st.trendLoading) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(19.dp)
                                .rotate(if (st.trendLoading) angle else 0f)
                        )
                    }
                }
            }
            if (embedded) {
                // 发现页把页头省了，来源和更新时间得留一行：否则用户没法判断这份榜单是刚取的还是旧的
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (st.trendLabel.ifBlank { if (st.trendFromWeb) "GitHub 官方 Trending" else "GitHub 搜索" }) +
                                (if (st.trendAt > 0) " · " + java.text.SimpleDateFormat(
                                    "MM-dd HH:mm", java.util.Locale.getDefault()
                                ).format(java.util.Date(st.trendAt)) + " 更新" else " · 还没取到") +
                                " · " + st.trending.size + " 个",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(8.dp))
            Segmented(
                items = sinceList,
                selected = st.trendSince,
                onSelect = { vm.setTrend(st.trendLang, it) }
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filterLabel = if (active <= 0) "筛选" else {
                    val d = com.fastgithub.app.data.Filters.describe(st.trendPlatform, st.trendCategory)
                    // 名字太长就退成「筛选 2 项」：小 chip 里塞一串中文只会被截成省略号
                    if (d.length <= 10) d else "筛选 $active 项"
                }
                Chip(
                    filterLabel,
                    selected = showFilters || active > 0,
                    onClick = { showFilters = !showFilters }
                )
                Chip(st.trendLang, st.trendLang != "全部语言", onClick = { showFilters = true })
                Chip("只看能装", selected = st.trendInstallOnly, onClick = { vm.toggleTrendInstallOnly() })
                Spacer(Modifier.weight(1f))
                // 「已过滤」原先只写个数字，没人知道是按什么过滤的
                if (st.trendHidden > 0) Text(
                    "屏蔽规则挡了 ${st.trendHidden} 条",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (st.trendLoading && st.trending.isNotEmpty()) {
                LinearProgressIndicator(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(2.dp)
                )
            }
        }

        Box(Modifier.weight(1f)) {
            if (st.trendLoading && st.trending.isEmpty()) {
                SkeletonList(5)
            } else if (st.trending.isEmpty() && st.offlineTrend.isNotEmpty()) {
                // 网络不通但本地有上一次的榜单：先让用户有东西可翻
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE0A32E).copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "连不上 GitHub，这是上次缓存的榜单（${st.offlineTrend.size} 条）",
                                fontSize = 13.sp,
                                color = Color(0xFFE0A32E),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { vm.loadTrending() },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) { Text("重试", fontSize = 13.sp) }
                        }
                    }
                    items(st.offlineTrend, key = { "off-" + it.fullName }) { repo ->
                        LaunchedEffect(repo.key) { vm.ensureTranslated(listOf(repo)) }
                        RepoRow(
                            repo = repo,
                            desc = st.descZh[repo.key],
                            fav = favSet.contains(repo.fullName.lowercase()),
                            installedTag = null,
                            onClick = { vm.openDetail(repo) },
                            onFav = { vm.toggleFav(repo) },
                            onTranslate = { vm.toggleDesc(repo) }
                        )
                    }
                }
            } else if (st.trending.isEmpty()) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(96.dp))
                    if (active > 0) {
                        EmptyState(
                            "这个筛选组合没有结果",
                            "「" + com.fastgithub.app.data.Filters.describe(st.trendPlatform, st.trendCategory) +
                                    "」筛下来是空的，换个分类或清掉筛选"
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { vm.clearTrendFilters() },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("清除筛选", fontSize = 14.5.sp) }
                    } else {
                        EmptyState("没抓到榜单", "让助手自动试一遍直连、镜像通道和 API 入口")
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { vm.startRescue() },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("网络检查一下", fontSize = 14.5.sp) }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { vm.loadTrending() }) { Text("先手动重试", fontSize = 14.sp) }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = trendList,
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 96.dp)
                ) {
                    // 「只看能装」：还没识别完的先留着，认出只有源码后自动淡出
                    itemsIndexed(trendShown, key = { _, r -> r.fullName }) { index, repo ->
                        LaunchedEffect(repo.key) { vm.ensureTranslated(listOf(repo)) }
                        // 官方 20 条之后接的是「按总星标」的搜索结果，插一条说明，别让人以为排序坏了
                        if (mixDividerAt >= 0 && index == mixDividerAt) {
                            Text(
                                "以上是官方涨幅榜 · 以下按总星标排序",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                            )
                        }
                        RepoRow(
                            repo,
                            st.descZh[repo.key],
                            fav = favSet.contains(repo.fullName.lowercase()),
                            installedTag = null,
                            onClick = { vm.openDetail(repo) },
                            onFav = { vm.toggleFav(repo) },
                            onTranslate = { vm.toggleDesc(repo) },
                            onLongClick = { vm.toggleCompare(repo) },
                            translating = st.transBusy.contains(repo.key),
                            compared = st.compare.any { it.fullName.equals(repo.fullName, true) },
                            rank = trendRank[repo.fullName.lowercase()] ?: (index + 1),
                            onAlts = { vm.altsOf(repo) }
                        )
                    }
                    item {
                        when {
                            st.trendLoadingMore -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp), contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) }

                            !st.trendFromWeb && st.trendPage < AppVm.TREND_MAX_PAGE &&
                                    (st.trendTotal == 0 || st.trending.size < st.trendTotal) -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                LoadMoreBar(
                                    "加载更多",
                                    loading = st.trendLoadingMore,
                                    onClick = { vm.loadMoreTrend() }
                                )
                            }

                            // 接口最多翻到 TREND_MAX_PAGE 页，到了就明说，别留一颗点不动的按钮
                            !st.trendFromWeb && st.trendTotal > st.trending.size -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "接口最多给到这里（${st.trending.size} 条）· 换「本周/本月」或加平台筛选能翻到更多",
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // 官方榜只有 20 条，走到这里改成「继续往下看」，用接口补齐
                            st.trendFromWeb -> Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "官方涨幅榜就 ${st.trending.size} 条，想多看可以接着往下翻",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                                )
                                LoadMoreBar(
                                    "继续看更多（按总星标）",
                                    loading = st.trendLoadingMore,
                                    onClick = { vm.loadMoreTrend() }
                                )
                            }

                            else -> Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp), contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "到底了 · 共 ${st.trending.size} 条",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = trendList.firstVisibleItemIndex > 6 && st.trending.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp),
                enter = androidx.compose.animation.fadeIn(tween(160)) + androidx.compose.animation.scaleIn(tween(180)),
                exit = androidx.compose.animation.fadeOut(tween(120)) + androidx.compose.animation.scaleOut(tween(140))
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                        .clickable { scope.launch { trendList.animateScrollToItem(0) } },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.KeyboardArrowUp,
                        "回到顶部",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showFilters,
                modifier = Modifier.fillMaxSize(),
                enter = androidx.compose.animation.slideInHorizontally(tween(240)) { it / 4 } +
                        fadeIn(tween(180)),
                exit = androidx.compose.animation.slideOutHorizontally(tween(200)) { it / 4 } +
                        fadeOut(tween(140))
            ) {
                FilterScreen(
                    platforms = Filters.PLATFORMS,
                    platform = st.trendPlatform,
                    onPlatform = { vm.setTrendPlatform(it) },
                    categories = Filters.CATEGORIES,
                    category = st.trendCategory,
                    onCategory = { vm.setTrendCategory(it) },
                    langOptions = LANGS,
                    lang = st.trendLang,
                    onLang = { vm.setTrend(it, st.trendSince) },
                    starOptions = null,
                    minStars = 0,
                    onStars = {},
                    activeCount = active,
                    onClear = { vm.clearTrendFilters() },
                    onClose = { showFilters = false }
                )
            }
        }
    }
}

// ================================================================ 体检 / 对比

@Composable
private fun HealthBlock(repo: Repo) {
    val rep = remember(repo) { com.fastgithub.app.data.Health.of(repo) }
    val color = when (rep.level) {
        com.fastgithub.app.data.Health.LEVEL_BAD -> MaterialTheme.colorScheme.error
        com.fastgithub.app.data.Health.LEVEL_WARN -> Color(0xFFE0A32E)
        else -> Color(0xFF2FBF71)
    }
    val label = when (rep.level) {
        com.fastgithub.app.data.Health.LEVEL_BAD -> "慎用"
        com.fastgithub.app.data.Health.LEVEL_WARN -> "留意"
        else -> "健康"
    }
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.09f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Box(
            Modifier
                .padding(top = 3.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("体检 · $label", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = color)
                Spacer(Modifier.width(6.dp))
                Text(
                    rep.verdict,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            for (f in rep.facts) {
                Text(
                    "· $f",
                    fontSize = 13.sp,
                    lineHeight = 16.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CompareScreen(vm: AppVm, st: UiState) {
    val a = st.compare.getOrNull(0) ?: return
    val b = st.compare.getOrNull(1) ?: return
    val ha = remember(a) { com.fastgithub.app.data.Health.of(a) }
    val hb = remember(b) { com.fastgithub.app.data.Health.of(b) }

    val rows = listOf(
        "Star" to (shortNum(a.stars) to shortNum(b.stars)),
        "Fork" to (shortNum(a.forks) to shortNum(b.forks)),
        "语言" to (a.lang.ifBlank { "-" } to b.lang.ifBlank { "-" }),
        "最后提交" to (a.updated.ifBlank { "-" } to b.updated.ifBlank { "-" }),
        "许可证" to (a.license.ifBlank { "无" } to b.license.ifBlank { "无" }),
        "未关 issue" to (shortNum(a.openIssues) to shortNum(b.openIssues)),
        "体积" to (
                sizeText(a.sizeKb) to sizeText(b.sizeKb)
                ),
        "停更风险" to (
                riskText(ha.daysRisk()) to riskText(hb.daysRisk())
                )
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("选型对比", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            TextButton(onClick = { vm.clearCompare() }) { Text("清空", fontSize = 14.sp) }
            IconButton(onClick = { vm.closeCompare() }) { Icon(Icons.Filled.Close, "关闭") }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(74.dp))
                for (r in listOf(a, b)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.fullName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (com.fastgithub.app.data.Health.of(r).level == com.fastgithub.app.data.Health.LEVEL_BAD) "慎用"
                            else if (com.fastgithub.app.data.Health.of(r).level == com.fastgithub.app.data.Health.LEVEL_WARN) "留意"
                            else "健康",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            for ((label, pair) in rows) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(74.dp))
                    Text(pair.first, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(pair.second, fontSize = 14.sp, modifier = Modifier.weight(1f))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "长按列表里的仓库或点详情页「加入对比」换掉其中一个",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
fun ApkInfoDialog(info: com.fastgithub.app.data.ApkInspect.Info, sigWarn: String?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("安装包体检", fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (info.err.isNotBlank()) {
                Text(info.err, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onClose, shape = RoundedCornerShape(10.dp)) { Text("知道了") }
                return@Column
            }
            InfoLine("包名", info.pkg)
            InfoLine("版本", "${info.versionName}（${info.versionCode}）")
            InfoLine("体积", humanSize(info.size))
            InfoLine("minSdk", info.minSdk.toString())
            InfoLine("targetSdk", info.targetSdk.toString())
            InfoLine("签名", if (info.signature.isBlank()) "未签名" else info.signature + "…")
            if (!sigWarn.isNullOrBlank()) {
                InfoLine("注意", sigWarn, color = Color(0xFFE5544B))
            }
            val m = info.shaMatch
            InfoLine(
                "SHA256",
                when (m) {
                    true -> "与 Release 公布的一致 ✓"
                    false -> "和 Release 公布的不一致，建议别装"
                    null -> "Release 没有公布，无法比对"
                },
                color = when (m) {
                    false -> MaterialTheme.colorScheme.error
                    true -> Color(0xFF2FBF71)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            if (info.components.isNotBlank()) {
                InfoLine("组件", info.components)
            }
            if (info.behaviors.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("它可能会做的事", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                for (b in info.behaviors) {
                    val c = when (b.risk) {
                        2 -> Color(0xFFE5544B)
                        1 -> Color(0xFFE0A32E)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Box(
                            Modifier
                                .padding(top = 5.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(c)
                        )
                        Spacer(Modifier.width(7.dp))
                        Column {
                            Text(b.title, fontSize = 14.sp, color = c, fontWeight = FontWeight.Medium)
                            Text(
                                b.detail,
                                fontSize = 13.sp,
                                lineHeight = 16.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "权限 ${info.perms.size} 项" + if (info.perms.any { com.fastgithub.app.data.ApkInspect.isSensitive(it) })
                    "，下面标红的需要你自己判断是否合理" else "",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            for (p in info.perms) {
                val hot = com.fastgithub.app.data.ApkInspect.isSensitive(p)
                Text(
                    "· " + com.fastgithub.app.data.ApkInspect.label(p),
                    fontSize = 13.sp,
                    lineHeight = 16.0.sp,
                    color = if (hot) Color(0xFFE5544B) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { openLocal(ctx, info.path) },
                    shape = RoundedCornerShape(10.dp)
                ) { Text("仍然安装") }
                OutlinedButton(onClick = onClose, shape = RoundedCornerShape(10.dp)) { Text("取消") }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, color: Color = Color.Unspecified) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp))
        Text(
            value,
            fontSize = 14.sp,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun sizeText(kb: Int): String = if (kb > 0) String.format("%.0f MB", kb / 1024.0) else "-"

private fun riskText(risky: Boolean): String = if (risky) "高" else "低"

private fun com.fastgithub.app.data.Health.Report.daysRisk(): Boolean = level >= com.fastgithub.app.data.Health.LEVEL_BAD

// ================================================================ 详情

/** 详情页的「版本与文件」：以前版本列表只藏在「更多 → 选版本」里，等于没有入口 */
@Composable
private fun VersionCard(st: UiState, vm: AppVm) {
    val rel = st.dReleases.firstOrNull { it.tag == st.dTag } ?: st.dReleases.firstOrNull()
    // 详情页也要能看见「这个文件正在下」：任务列表是服务里的单一事实来源
    val jobs by com.fastgithub.app.dl.DownloadService.jobs.collectAsState()
    CardBox(padding = 14) {
        val sum = st.dReleases.sumOf { it.downloads }
        SectionTitle("版本与文件", "共 ${st.dReleases.size} 个版本") {
            if (sum > 0) {
                Text(
                    "累计 " + shortNum(sum) + " 次",
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        ChipRow(st.dReleases.map { it.tag }, st.dTag) { vm.selectDetailTag(it) }
        if (rel != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val title = rel.name.ifBlank { rel.tag }
                    // 名字和 tag 一样的时候别显示两遍（"1.96.0" 上面已经有一颗 v1.96.0 了）
                    if (!title.equals(rel.tag, true) && !title.equals(rel.tag.removePrefix("v"), true)) {
                        Text(
                            title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (rel.published.isNotBlank()) {
                        Text(
                            "发布于 " + rel.published,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (rel.downloads > 0) {
                    Text(
                        "↓ " + shortNum(rel.downloads),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        if (st.dAssetsLoading) {
            Text(
                "正在取文件列表…",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else if (rel == null) {
            Text(
                "没查到这个仓库的版本（可能是接口被限流），可以稍后重试",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiniBtn("重试", { vm.retryDetail() }, filled = true)
                Spacer(Modifier.width(8.dp))
                MiniBtn("去 Release 页面", {
                    vm.currentDetailRepo()?.let { vm.openReleasePage(it.owner, it.name, "") }
                })
            }
        } else if (st.dAssets.isEmpty() && rel.assets.isNullOrEmpty()) {
            // 两种情况分开说：网络没抓到时重试有用；真没附件时重试是白点
            if (st.dAssetsNote.isNotBlank()) {
                Text(
                    "没拿到文件列表：" + st.dAssetsNote,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiniBtn("重试", { vm.retryDetail() }, filled = true)
                    Spacer(Modifier.width(8.dp))
                    MiniBtn("去 Release 页面", {
                        val repo = vm.currentDetailRepo()
                        if (repo != null) vm.openReleasePage(repo.owner, repo.name, rel?.tag.orEmpty())
                    })
                }
            } else {
            // 真·没有附件：GitHub 上这种仓库不少，release 只打个 tag，随版本附带的只有源码。
            // 以前只给一个「重试」，点了还是空，等于告诉用户「下不了，自己想办法」。
            Text(
                "这个 tag 只发了源码，没有打包好的安装包",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiniBtn("去 Release 页面", {
                    val repo = vm.currentDetailRepo()
                    if (repo != null) vm.openReleasePage(repo.owner, repo.name, rel?.tag.orEmpty())
                })
                Spacer(Modifier.width(8.dp))
                MiniBtn("下源码 ZIP", {
                    val repo = vm.currentDetailRepo()
                    if (repo != null) vm.downloadSourceZip(repo.owner, repo.name, rel?.tag.orEmpty())
                }, filled = true)
            }
            }
        } else {
            // 以接口随版本一起返回的 assets 为准，st.assets 是异步补的，慢一拍就会误判成「没有文件」
            val list = if (st.dAssets.isNotEmpty()) st.dAssets else rel!!.assets
            val best = com.fastgithub.app.data.ApkPick.best(list)
            // 只有 Win/Mac/Linux 包时先说明一句，别让人下完在手机上找不到安装入口
            val hasApk = list.any { com.fastgithub.app.data.ApkPick.isApk(it.name) }
            val hasDesktop = list.any { !com.fastgithub.app.data.ApkPick.isApk(it.name) }
            if (!hasApk && hasDesktop) {
                Text(
                    "这个版本没有安卓安装包，只有电脑端文件；手机装不上，可以下到电脑上用",
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            for (a in list) {
                AssetRow(
                    a = a,
                    recommended = best?.url == a.url,
                    isApk = com.fastgithub.app.data.ApkPick.isApk(a.name),
                    pending = st.installPending.contains(a.url),
                    job = jobs.lastOrNull { it.url == a.url },
                    onDownload = { vm.download(a) },
                    onInstall = { vm.download(a, install = true) },
                    onCancelPending = { vm.cancelAutoInstall(a.url) }
                )
            }
        }
    }
}

/** 详情页「屏蔽」要拦哪一层 */
private enum class BlockWhat { REPO, OWNER }

@Composable
fun DetailScreen(vm: AppVm, st: UiState, repoArg: Repo? = null, startMore: Boolean = false) {
    val repo = repoArg ?: st.detail ?: return
    val uri = LocalUriHandler.current
    var showZh by remember { mutableStateOf(false) }
    // 屏蔽确认弹窗要拦的是哪一层：仓库还是作者
    var confirmBlock by remember { mutableStateOf<BlockWhat?>(null) }
    val showMore = st.detailMore
    fun setShowMore(on: Boolean) = vm.setDetailMore(on)
    LaunchedEffect(startMore) { if (startMore) vm.setDetailMore(true) }

    // 更多页是详情页的下一级：返回键先退这一层，再退详情；弹窗开着时先关弹窗
    androidx.activity.compose.BackHandler(enabled = confirmBlock != null) { confirmBlock = null }
    androidx.activity.compose.BackHandler(enabled = showMore) { setShowMore(false) }

    val dScroll = rememberScrollState()
    // 底部操作条实测高度：固定 132dp 在系统字号放大时会少留一截，最后几行 README 被压住
    var barHeightDp by remember { mutableStateOf(132.dp) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val collapse by remember {
        androidx.compose.runtime.derivedStateOf { (dScroll.value / 260f).coerceIn(0f, 1f) }
    }

    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(dScroll)
        ) {
            DetailHero(repo, st, vm) { vm.closeDetail() }
            Column(Modifier.padding(horizontal = 16.dp)) {
            // 详情页的版本卡只看详情自己的数据：以前判断的是下载页的 releases，
            // 没在下载页解析过就永远不显示这张卡
            if (st.dReleases.isNotEmpty() || st.dAssetsLoading) {
                Spacer(Modifier.height(12.dp))
                VersionCard(st, vm)
            }
            Spacer(Modifier.height(14.dp))
            // README 也装进卡片：原来标题和正文裸排，跟上面几张卡完全两个世界
            CardBox(padding = 14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("README", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = { showZh = !showZh }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(if (showZh) "看原文" else "译成中文", fontSize = 14.sp)
                }
                Spacer(Modifier.weight(1f))
                if (st.translating) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            }
            Spacer(Modifier.height(6.dp))

            val shots = remember(st.readme) {
                com.fastgithub.app.data.ImgCache.imagesOf(st.readme ?: "", repo.owner, repo.name)
            }
            if (shots.isNotEmpty()) {
                var preview by remember { mutableStateOf<String?>(null) }
                Text(
                    "截图 · ${shots.size}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shots.size) { idx ->
                        ShotThumb(shots[idx]) { preview = shots[idx] }
                    }
                }
                Spacer(Modifier.height(10.dp))
                preview?.let { url ->
                    androidx.compose.ui.window.Dialog(onDismissRequest = { preview = null }) {
                        ShotBig(url) { preview = null }
                    }
                }
            }

            if (st.readmeLoading) {
                Text("正在读 README…", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (st.readme.isNullOrBlank()) {
                Text("这个仓库没有 README", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (showZh) {
                if (st.readmeZh != null) MarkdownText(st.readmeZh!!)
                else {
                    Text("还没翻译，点上面的「译成中文」", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { vm.translateReadme() }) { Text("立即翻译", fontSize = 14.sp) }
                }
            } else {
                MarkdownText(st.readme!!)
            }
            }
            // 同类项目就地展开：以前是另开一整页「找平替」，看完还得返回
            Spacer(Modifier.height(6.dp))
            CardBox {
                SectionTitle("同类项目", "同语言、star 不低于它的 1/5")
                val mine = st.altsFor.equals(repo.fullName, true)
                if (!mine || st.alts.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "想找能替代它的？按语言和 star 量级找同类开源项目。",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    MiniBtn(
                        if (mine && st.altsLoading) "正在找…" else "找同类",
                        onClick = { vm.findAlts(repo) },
                        filled = true,
                        enabled = !st.altsLoading
                    )
                } else {
                    Spacer(Modifier.height(4.dp))
                    for ((i, alt) in st.alts.take(5).withIndex()) {
                        if (i > 0) ThinLine()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { vm.openDetail(alt) }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(alt.fullName, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "★ " + shortNum(alt.stars) + (if (alt.lang.isNotBlank()) " · " + alt.lang else ""),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("查看", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // 底部常驻操作条会盖住最后几行，按实测高度留白
            Spacer(Modifier.height(barHeightDp))
        }
    }
        // 底部常驻操作条：主操作永远在手边，不用滚回去找
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 10.dp)
                .onGloballyPositioned { barHeightDp = with(density) { it.size.height.toDp() } }
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 纯桌面软件（只有 exe/dmg/AppImage）在手机上是装不上的，
                // 按钮还写「下最新版」会让人以为下完能装。识别到没有安卓包就换成中性说法
                val androidOk = !repo.platsChecked || repo.plats.contains(com.fastgithub.app.data.Plat.ANDROID)
                Button(
                    onClick = { vm.downloadLatest(repo.fullName) },
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 11.dp)
                ) {
                    Text(
                        if (androidOk) "下最新版" else "下载文件",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = { vm.toggleFav(repo) },
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                ) {
                    Text(
                        if (st.favs.any { it.equals(repo.fullName, true) }) "已收藏" else "收藏",
                        fontSize = 14.5.sp
                    )
                }
                OutlinedButton(
                    onClick = { setShowMore(true) },
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 11.dp)
                ) { Text("更多", fontSize = 14.5.sp) }
            }
        }

        // 「更多」是一层整页：从右侧滑进来，关掉就回到详情
        androidx.compose.animation.AnimatedVisibility(
            visible = showMore,
            modifier = Modifier.fillMaxSize(),
            enter = androidx.compose.animation.slideInHorizontally(tween(240)) { it / 4 } +
                    fadeIn(tween(180)),
            exit = androidx.compose.animation.slideOutHorizontally(tween(200)) { it / 4 } +
                    fadeOut(tween(140))
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 18.dp)
                    .padding(top = 26.dp)
            ) {
                PageHead("更多操作", repo.fullName) { setShowMore(false) }
                Spacer(Modifier.height(18.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                Spacer(Modifier.height(2.dp))
                PageGroupTitle("下载")
                CardBox(padding = 4) {
                    NavRow("选版本", "列出所有 Release，手动挑文件", divider = false) {
                        setShowMore(false)
                        // 详情是覆盖层：不关掉的话 tab 切过去了、页面还被盖着，用户以为点了没反应
                        vm.closeDetail()
                        // htmlUrl 偶尔是空的（本地收藏、旧缓存），那就用 fullName 拼一个，别让这一下点了没反应
                        val link = repo.htmlUrl.ifBlank { "https://github.com/" + repo.fullName }
                        vm.setUrlInput(link)
                        vm.setTab(1)
                        vm.parseUrl(link)
                    }
                }
                Spacer(Modifier.height(18.dp))
                PageGroupTitle("看看别的")
                CardBox(padding = 4) {
                    // 以前这里写着「移出对比」，点下去却是打开对比页，仓库还老老实实留在对比里。
                    // 现在按标签做：已在对比里就真移出，不在就加进去（加满两个会自动打开对比）。
                    val inCompare = st.compare.any { it.fullName.equals(repo.fullName, true) }
                    NavRow(
                        if (inCompare) "移出对比" else "加入对比",
                        "已选 ${st.compare.size} 个（最多 2）" +
                                if (st.compare.isEmpty()) "" else " · " + st.compare.joinToString(" vs ") { it.name },
                        right = if (inCompare && st.compare.size >= 2) "查看对比" else null,
                        divider = false,
                        // 这一行是开关，不是跳转，别画右箭头
                        chevron = false
                    ) {
                        if (inCompare) vm.toggleCompareByName(repo.fullName) else vm.toggleCompare(repo)
                        // 移出时不要关面板：用户可能想马上再加一个
                        if (!inCompare) setShowMore(false)
                    }
                    NavRow("发版时间线", "历次版本的体积变化，一眼看出有没有变胖") { vm.openTimeline(repo); setShowMore(false) }
                    NavRow("分享体检卡", "生成一张竖版健康图，发群里") { vm.shareHealth(repo); setShowMore(false) }
                    NavRow("在浏览器打开", repo.htmlUrl) {
                        uri.openUri(repo.htmlUrl)
                        setShowMore(false)
                    }
                }
                Spacer(Modifier.height(18.dp))
                PageGroupTitle("不想要它")
                CardBox(padding = 4) {
                    // 屏蔽是永久落本机的，误触很难找回（设置里只有「清空手动屏蔽」），所以要确认一次
                    NavRow("屏蔽这个仓库", "以后搜索结果和榜单里不再出现", danger = true, divider = false) {
                        confirmBlock = BlockWhat.REPO
                    }
                    NavRow("屏蔽这个作者", "该账号下的仓库全部隐藏", danger = true) {
                        confirmBlock = BlockWhat.OWNER
                    }
                }
                if (confirmBlock != null) {
                    val what = if (confirmBlock == BlockWhat.OWNER) "作者 ${repo.owner}" else "仓库 ${repo.fullName}"
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { confirmBlock = null },
                        title = { Text("屏蔽$what？") },
                        text = { Text("屏蔽后搜到也不会再显示，记录存在本机。想反悔可以去「设置 → 外观与翻译 → 清空手动屏蔽」。") },
                        confirmButton = {
                            TextButton(onClick = {
                                if (confirmBlock == BlockWhat.OWNER) vm.blockOwner(repo) else vm.blockRepo(repo)
                                confirmBlock = null
                                setShowMore(false)
                                vm.closeDetail()
                            }) { Text("屏蔽", color = MaterialTheme.colorScheme.error) }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmBlock = null }) { Text("算了") }
                        }
                    )
                }
                }
            }
        }

        DetailMiniBar(repo, collapse) { vm.closeDetail() }
    }
}

/** 顺手把 README 里混着的 HTML 清干净：img 丢掉、a 取文字、p/br 转换行、实体解码 */
private fun stripHtml(raw: String): String {
    var t = raw.replace("\r", "")
    t = Regex("<img[^>]*>", RegexOption.IGNORE_CASE).replace(t, "")
    t = Regex("<a[^>]*>(.*?)</a>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .replace(t) { m -> m.groupValues[1] }
    t = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE).replace(t, "\n")
    t = Regex("</(p|div|h[1-6]|li|tr)>", RegexOption.IGNORE_CASE).replace(t, "\n")
    t = Regex("<[^>]+>").replace(t, "")
    t = t.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
        .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
    t = Regex("!\\[[^\\]]*]\\([^)]*\\)").replace(t, "")
    t = Regex("\\[([^\\]]*)]\\([^)]*\\)").replace(t, "$1")
    t = Regex("<https?://[^>]+>").replace(t, "")
    return t
}

/** 极简 Markdown 渲染：标题、代码块、列表、粗体，够看 README 了 */
@Composable
fun MarkdownText(md: String) {
    val lines = remember(md) {
        val out = ArrayList<String>()
        for (l in stripHtml(md).split("\n")) {
            val t = l.trimEnd()
            // 连续空行压成一行，别把页面撑出大段空白
            if (t.isBlank() && out.isNotEmpty() && out.last().isBlank()) continue
            out.add(t)
        }
        out
    }
    var inCode = false
    Column(Modifier.fillMaxWidth()) {
        for (line in lines) {
            if (line.trimStart().startsWith("```")) {
                inCode = !inCode
                continue
            }
            if (inCode) {
                Text(
                    line,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
                continue
            }
            val t = line.trim()
            val plain = t
                .replace(Regex("\\*\\*"), "")
                .replace(Regex("__(.+?)__"), "$1")
                .replace(Regex("~~(.+?)~~"), "$1")
                .replace(Regex("`([^`]*)`"), "$1")
            when {
                t.isEmpty() -> Spacer(Modifier.height(6.dp))
                t.startsWith("|") -> Unit
                t.startsWith("#") -> {
                    val level = t.takeWhile { it == '#' }.length
                    Text(
                        plain.dropWhile { it == '#' }.trim(),
                        fontSize = when (level) { 1 -> 19.sp; 2 -> 16.5.sp; else -> 14.5.sp },
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = when (level) { 1 -> 25.0.sp; 2 -> 24.sp; else -> 22.sp },
                        modifier = Modifier.padding(top = 8.dp, bottom = 3.dp)
                    )
                }
                t.startsWith("- ") || t.startsWith("* ") || t.startsWith("+ ") ||
                        t.matches(Regex("^[-*+]\\s+.*")) ->
                    Text(
                        "· " + plain.substring(2),
                        fontSize = 14.sp,
                        lineHeight = 19.0.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                    )
                t.matches(Regex("^\\d+[.)]\\s+.*")) ->
                    Text(
                        plain,
                        fontSize = 14.sp,
                        lineHeight = 19.0.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                    )
                t.startsWith(">") ->
                    Text(
                        plain.trimStart('>', ' '),
                        fontSize = 14.sp,
                        lineHeight = 19.0.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                else -> Text(
                    plain,
                    fontSize = 14.sp,
                    lineHeight = 19.0.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ================================================================ 详情头部

/** 「更多」里的一行：标题 + 一行说明，点完整行收起菜单 */
@Composable
private fun MoreRow(title: String, sub: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        Text(
            sub,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val inter = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by inter.collectIsPressedAsState()
    val sc by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.9f else 1f, spring(), label = "heroIcon"
    )
    Box(
        Modifier
            .size(38.dp)
            .scale(sc)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .clickable(interactionSource = inter, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun DetailHero(repo: Repo, st: UiState, vm: AppVm, onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    val accent = MaterialTheme.colorScheme.primary
    val palette = remember {
        listOf(
            Color(0xFF4F9DFF), Color(0xFF35CBA4), Color(0xFFB07CFF),
            Color(0xFFFF8A5B), Color(0xFFF2C14E), Color(0xFF6ED0E8)
        )
    }
    val c1 = palette[(repo.fullName.hashCode() and 0x7FFFFFFF) % palette.size]

    Box(Modifier.fillMaxWidth()) {
        // 顶部氛围：主色 + 仓库色两层光，往下化开
        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            c1.copy(alpha = 0.13f),
                            c1.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                HeroIcon(Icons.Filled.ArrowBack, "返回", onBack)
                Spacer(Modifier.weight(1f))
                // 以前这里画的是分享图标，动作却是「在浏览器打开」——图标和功能对不上。
                // 现在真的走系统分享；浏览器入口在「更多」里本来就有
                HeroIcon(Icons.Filled.Share, "分享这个仓库") { vm.shareRepo(repo) }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(c1.copy(alpha = 0.36f), c1.copy(alpha = 0.12f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        repo.owner.take(1).uppercase(),
                        fontSize = 25.0.sp,
                        fontWeight = FontWeight.Bold,
                        color = c1
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        repo.name,
                        fontSize = 21.0.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        lineHeight = 28.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        repo.owner,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StatPill("★", shortNum(repo.stars))
                if (repo.forks > 0) StatPill("⑂", shortNum(repo.forks))
                if (st.detailDownloads > 0) StatPill("↓", shortNum(st.detailDownloads) + " 下载")
                if (repo.lang.isNotBlank()) StatPill("", repo.lang)
                if (repo.openIssues > 0) StatPill("!", "${repo.openIssues}")
            }
            if (repo.platsChecked) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (repo.plats.isNotEmpty()) {
                        Text(
                            "能装",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    com.fastgithub.app.ui.PlatTags(repo.plats, true)
                }
            }
            if (repo.desc.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    st.descZh[repo.key] ?: repo.desc,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                )
                if (st.descZh[repo.key] == null) {
                    Text(
                        "译成" + com.fastgithub.app.data.Trans.targetLabel(),
                        fontSize = 13.sp,
                        color = accent,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { vm.translateDesc(repo) }
                    )
                }
            }
            HealthBlock(repo)
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun DetailMiniBar(repo: Repo, alpha: Float, onBack: () -> Unit) {
    if (alpha <= 0.02f) return
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background.copy(alpha = 0.86f),
                        androidx.compose.ui.graphics.Color.Transparent
                    )
                )
            )
            .padding(top = 4.dp, bottom = 8.dp)
    ) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                RoundedCornerShape(18.dp)
            )
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.Filled.ArrowBack, "返回", tint = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            repo.fullName,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    }
}

// ================================================================ 下载

@Composable
fun DownloadScreen(vm: AppVm, st: UiState, jobs: List<JobState>) {
    val ctx = LocalContext.current
    val pageScroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    // 「文件」卡在整页里的位置：换版本后滚过去，不然选完还停在队列/已装那边，看不到新版本的文件
    val fileY = remember { mutableStateOf(0) }
    // 换版本后滚到「文件」卡：不然文件在页面下半截，选完还停在队列那一屏，看着像没反应
    var lastTag by remember { mutableStateOf(st.selectedTag) }
    LaunchedEffect(st.selectedTag) {
        if (st.selectedTag != lastTag) {
            lastTag = st.selectedTag
            val y = fileY.value
            if (y > 0) pageScroll.animateScrollTo(y.coerceAtMost(pageScroll.maxValue))
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(pageScroll)
            .padding(horizontal = 18.dp)
    ) {
        TabHead("下载", "粘仓库或 releases 地址，自动解析版本和文件", Modifier.padding(top = 20.dp, bottom = 12.dp))
        // 通知被拒：下载还在跑，但锁屏/通知栏看不到，用户会以为卡死了
        val notifyOk = android.os.Build.VERSION.SDK_INT < 33 ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    ctx, android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (jobs.isNotEmpty() && !notifyOk) {
            val askNotify = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { }
            Spacer(Modifier.height(10.dp))
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("通知没开", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "下载进度显示在通知栏；关掉通知后，锁屏或切到别的应用就看不到进度了",
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }) { Text("开启", fontSize = 14.sp) }
                    TextButton(onClick = {
                        runCatching {
                            ctx.startActivity(
                                Intent(
                                    android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS,
                                    android.net.Uri.EMPTY
                                ).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }) { Text("设置", fontSize = 14.sp) }
                }
            }
        }
        CardBox {
            Spacer(Modifier.height(8.dp))
            Field(
                value = st.urlInput,
                onValueChange = { vm.setUrlInput(it) },
                label = "GitHub 地址",
                placeholder = "https://github.com/owner/repo"
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.parseUrl() },
                    enabled = !st.parsing,
                    shape = RoundedCornerShape(10.dp)
                ) { Text(if (st.parsing) "解析中…" else "解析") }
                OutlinedButton(
                    onClick = {
                        val clip = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val text = clip.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                        vm.setUrlInput(text)
                        vm.parseUrl(text)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) { Text("粘剪贴板") }
            }
            if (st.parsedRepo.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(st.parsedRepo, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            }
            if (st.parsing) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "正在联网查它的版本和文件…",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (st.parseErr != null) {
                Spacer(Modifier.height(8.dp))
                Text(st.parseErr, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
            }
            if (st.releases.isNotEmpty()) {
                val totalDl = st.releases.sumOf { it.downloads }
                if (totalDl > 0) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "全部版本累计下载 " + shortNum(totalDl) + " 次",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                // 版本以前是一排横向 chips：版本一多，选中的那个会被滚出屏幕，
                // 用户既不知道现在是第几个，也滑不回去（外层整页也在竖着滚，手势老打架）。
                // 改成一行「当前版本 + 换版本」，点开是完整列表，带序号、日期、文件数。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "当前版本",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            (st.selectedTag.ifBlank { "未选" }) + "　·　共 " + st.releases.size + " 个版本",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MiniBtn("换版本", { vm.openVersions() })
                }
            }
        }

        if (st.noRelease) {
            Spacer(Modifier.height(10.dp))
            CardBox {
                SectionTitle("没有可下载的版本", st.parsedRepo)
                Text(
                    "这个仓库没有发布过 Release：没有版本号，也没有安装包，代码只在 " +
                            (if (st.repoBranch.isNotBlank()) st.repoBranch else "主干") +
                            " 分支上。想在这台手机上看它，只能拿源码包。",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiniBtn("下源码 ZIP", { vm.downloadRepoSourceZip() }, filled = true)
                    Spacer(Modifier.width(8.dp))
                    MiniBtn("在浏览器打开", { vm.openParsedRepoPage() })
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        CardBox {
            SectionTitle("下载队列", if (jobs.isEmpty()) "" else "${jobs.size} 个")
            if (jobs.isEmpty()) {
                Text(
                    "还没有任务。解析一个仓库地址就能开始。",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            val doing = jobs.filter { it.status == JobStatus.RUNNING }
            val queued = jobs.filter { it.status == JobStatus.QUEUED }
            val paused = jobs.filter { it.status == JobStatus.PAUSED }
            // 暂停的不算「已结束」：以前四类混一起，统计数字一直在骗人
            val ended = jobs.filter {
                it.status == JobStatus.DONE || it.status == JobStatus.FAILED || it.status == JobStatus.STOPPED
            }
            val qPaused by DownloadService.queuePausedState.collectAsState()

            if (jobs.isNotEmpty()) {
                // 统计和按钮永远分两行：一行塞不下时统计会被截成「暂停 1 …」，
                // 用户根本不知道后面还有「已结束」这一项
                val bigFont = true
                val statText = buildString {
                    append("进行中 ${doing.size} · 排队 ${queued.size}")
                    if (paused.isNotEmpty()) append(" · 暂停 ${paused.size}")
                    append(" · 已结束 ${ended.size}")
                }
                val hasClear = jobs.any { it.status == JobStatus.DONE || it.status == JobStatus.FAILED || j0Stopped(jobs) }
                val btns: @Composable () -> Unit = {
                    if (hasClear) {
                        MiniBtn("清掉已结束", onClick = { DownloadService.clearFinished(ctx) })
                    }
                    if (queued.isNotEmpty()) {
                        MiniBtn(
                            if (qPaused) "恢复排队" else "暂停排队",
                            onClick = { DownloadService.pauseQueue(ctx, !qPaused) },
                            filled = qPaused
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                if (bigFont) {
                    Text(
                        statText,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        btns()
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            statText,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        btns()
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            if (doing.isNotEmpty()) {
                QueueLabel("正在下载")
                for (j in doing) {
                    JobRow(
                        j = j,
                        ctx = ctx,
                        onStop = { DownloadService.stop(ctx, j.id) },
                        onPause = { DownloadService.pause(ctx, j.id) },
                        onResume = { vm.retryJob(j) },
                        onRetry = { vm.retryJob(j) },
                        onCancel = { vm.cancelJob(j) },
                        onInspect = { vm.inspectApk(j.path, j.sha) }
                    )
                }
            }

            if (queued.isNotEmpty()) {
                QueueLabel(if (qPaused) "排队中 · 已暂停" else "排队中 · 可换序")
                queued.forEachIndexed { qi, j ->
                    JobRow(
                        j = j,
                        ctx = ctx,
                        onStop = { DownloadService.stop(ctx, j.id) },
                        onPause = { DownloadService.pause(ctx, j.id) },
                        onResume = { vm.retryJob(j) },
                        onRetry = { vm.retryJob(j) },
                        onCancel = { vm.cancelJob(j) },
                        onInspect = { vm.inspectApk(j.path, j.sha) },
                        // 第一条没有「上移」可去、最后一条没有「下移」可去，按钮直接置灰，
                        // 不再给一个点了毫无反应的按钮
                        canUp = qi > 0,
                        canDown = qi < queued.lastIndex
                    )
                }
            }

            if (paused.isNotEmpty()) {
                QueueLabel("已暂停 · 点继续接着下")
                for (j in paused) {
                    JobRow(
                        j = j,
                        ctx = ctx,
                        onStop = { DownloadService.stop(ctx, j.id) },
                        onPause = { DownloadService.pause(ctx, j.id) },
                        onResume = { vm.retryJob(j) },
                        onRetry = { vm.retryJob(j) },
                        onCancel = { vm.cancelJob(j) },
                        onInspect = { vm.inspectApk(j.path, j.sha) }
                    )
                }
            }

            if (ended.isNotEmpty()) {
                QueueLabel("已结束")
                for (j in ended) {
                    JobRow(
                        j = j,
                        ctx = ctx,
                        onStop = { DownloadService.stop(ctx, j.id) },
                        onPause = { DownloadService.pause(ctx, j.id) },
                        onResume = { vm.retryJob(j) },
                        onRetry = { vm.retryJob(j) },
                        onCancel = { vm.cancelJob(j) },
                        onInspect = { vm.inspectApk(j.path, j.sha) }
                    )
                }
            }
        }

        // 已装：从「下最新版」装过的应用都在这里，新版提醒也直接在这一张卡里说，不再另开工具页
        Spacer(Modifier.height(12.dp))
        CardBox {
            SectionTitle("已装", "${st.installed.size} 个") {
                if (st.installed.isNotEmpty()) {
                    MiniBtn("导出台账", { vm.exportLedger() })
                    Spacer(Modifier.width(6.dp))
                    MiniBtn(if (st.checkingSubs) "检查中…" else "检查新版", {
                        vm.checkUpdates()
                    }, enabled = !st.checkingSubs)
                }
            }
            if (st.installed.isEmpty()) {
                Text(
                    "从这里装过的仓库会记在这：显示手机上真实的应用名和版本，能直接打开，也能盯新版。",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (st.updates.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("${st.updates.size} 个仓库有新版本", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                for ((full, oldTag, newTag) in st.updates) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { vm.openByName(full) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(full, fontSize = 13.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$oldTag → $newTag", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            for (i in st.installed) {
                val loc = st.apkLocs.firstOrNull { it.full.equals(i.fullName, true) }
                InstalledRow(vm, i, loc)
            }
        }
        val curRel = st.releases.firstOrNull { it.tag == st.selectedTag }
        if (st.releases.isNotEmpty() && st.assets.isEmpty() && curRel != null && curRel.assets.isEmpty()) {
            // 这个版本只打了 tag 没传文件：以前整块不渲染，用户看到的是一条版本都没有文件的页面
            Spacer(Modifier.height(10.dp))
            CardBox {
                SectionTitle("文件", "0 个")
                Spacer(Modifier.height(2.dp))
                val noAssetAnywhere = st.releases.isNotEmpty() && st.releases.all { it.assets.isEmpty() }
                Text(
                    if (noAssetAnywhere)
                        "这个仓库的所有版本都没传安装包，全部只有源码。这里能做的就是下源码 ZIP，或者去 Release 页面看项目方怎么说的。"
                    else
                        "这个版本只发了源码，GitHub 上没有打包好的安装包。换个版本，或者去 Release 页面看看项目方怎么提供。",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiniBtn("去 Release 页面", { vm.openParsedReleasePage() })
                    Spacer(Modifier.width(8.dp))
                    if (st.parsedRepo.contains("/")) {
                        MiniBtn("下源码 ZIP", { vm.downloadParsedSourceZip() }, filled = true)
                    }
                }
            }
        }

        if (st.assets.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            CardBox(
                Modifier.onGloballyPositioned { c ->
                    // positionInParent 是内容坐标，正好等于 scroll 的值域
                    fileY.value = c.positionInParent().y.toInt()
                }
            ) {
                // 一个 release 常挂二十几个文件：patch、json、tar.zst 全是更新器用的，
                // 真能装在手机上的只有那个 apk。默认只摊开 apk，其余折起来免得看花眼。
                val apks = st.assets.filter { ApkPick.isApk(it.name) }
                val rest = st.assets.filterNot { ApkPick.isApk(it.name) }
                var showRest by remember(st.selectedTag) { mutableStateOf(false) }
                // 按下载地址认任务：不同仓库可能有同名文件（app-release.apk 遍地都是），按名字会串台
                fun jobOf(a: Asset): JobState? = jobs.lastOrNull { it.url == a.url }

                SectionTitle(
                    "文件",
                    if (rest.isEmpty()) "${st.assets.size} 个" else "${apks.size} 个能装 · 共 ${st.assets.size} 个"
                )
                if (apks.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    val best = ApkPick.best(apks)
                    for (a in apks) {
                        AssetRow(
                            a = a,
                            recommended = best?.url == a.url,
                            isApk = true,
                            pending = st.installPending.contains(a.url),
                            job = jobOf(a),
                            onDownload = { vm.download(a) },
                            onInstall = { vm.download(a, install = true) },
                            onCancelPending = { vm.cancelAutoInstall(a.url) }
                        )
                    }
                }
                if (rest.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    val rot by androidx.compose.animation.core.animateFloatAsState(
                        if (showRest) 180f else 0f,
                        androidx.compose.animation.core.tween(180),
                        label = "restRot"
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .clickable { showRest = !showRest }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (showRest) "收起其他 ${rest.size} 个文件" else "其他 ${rest.size} 个文件",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Win / Mac / Linux / 更新包",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(rot)
                        )
                    }
                    if (showRest) {
                        for (a in rest) {
                            AssetRow(
                                a = a,
                                recommended = false,
                                isApk = false,
                                pending = st.installPending.contains(a.url),
                                job = jobOf(a),
                                onDownload = { vm.download(a) },
                                onInstall = { vm.download(a, install = true) },
                                onCancelPending = { vm.cancelAutoInstall(a.url) }
                            )
                        }
                    }
                }
            }
        }


        val rel = st.releases.firstOrNull { it.tag == st.selectedTag }
        if (rel != null && rel.body.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            CardBox {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "更新说明" + if (rel.published.isNotBlank()) " · ${rel.published}" else "",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (st.releaseZhLoading) {
                    CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        if (st.releaseZh != null) "看原文" else "译成中文",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                if (st.releaseZh != null) vm.clearReleaseZh() else vm.translateRelease()
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val text = st.releaseZh ?: rel.body
            var expanded by remember(rel.tag, st.releaseZh != null) { mutableStateOf(false) }
            Text(
                text,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (expanded) "收起" else "展开全文",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clickable { expanded = !expanded }
            )
            }
        }

        Spacer(Modifier.height(10.dp))
        CardBox(padding = 14) {
            SectionTitle("下载设置", "并发、通道、测速都在这里调")
            // 以前这三行（加速通道/并发分片/通道测速）都跳同一个二级页顶部，用户点「去测」
            // 进去还得自己往下滚。现在合并成一条「全在这一个页面调」，测速单独一行点了就开始测
            NavRow(
                "下载与网络",
                "加速通道、并发分片、限速、API 入口",
                right = "${st.concurrency} 路",
                divider = true
            ) { vm.openSetting("net") }
            NavRow(
                "通道测速",
                "实测每条通道通不通、谁最快，能把最快的排第一",
                right = if (st.testing) "测速中…" else "开始测速",
                divider = false,
                chevron = false
            ) {
                // 直接就地开测，并且把结果也铺在设置页里那个测速区
                vm.openSetting("net")
                if (!st.testing) vm.testMirrors()
            }
        }
        Spacer(Modifier.height(96.dp))
    }
}

private fun j0Stopped(jobs: List<JobState>): Boolean = jobs.any { it.status == JobStatus.STOPPED }

@Composable
private fun QueueLabel(text: String) {
    Text(
        text,
        fontSize = 12.5.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
    )
}

@Composable
private fun OrderArrow(symbol: String, enabled: Boolean, onTap: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 2.dp, vertical = 1.dp)
            .size(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.9f else 0.3f)
            )
            .clickable(enabled = enabled) { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            symbol,
            fontSize = 14.5.sp,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AssetRow(
    a: Asset,
    recommended: Boolean,
    isApk: Boolean,
    pending: Boolean,
    job: JobState? = null,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onCancelPending: () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    a.name,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (recommended) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "推荐",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            val state = when (job?.status) {
                JobStatus.RUNNING -> "下载中 " + (job.progress * 100).toInt() + "%"
                JobStatus.QUEUED -> "排队中"
                JobStatus.PAUSED -> "已暂停"
                JobStatus.DONE -> "已完成"
                JobStatus.FAILED -> "上次失败"
                JobStatus.STOPPED -> "已停止"
                null -> ""
            }
            val meta = buildList {
                add(humanSize(a.size))
                if (a.digest.isNotBlank()) add("SHA256")
                if (a.downloads > 0) add("已下载 " + shortNum(a.downloads))
            }.joinToString("  ·  ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    meta,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (state.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        state,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.contains("下载中") || state.contains("排队") ||
                            state.contains("已完成") || state.contains("已下载"))
                            MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        // 已经在队列里就别再给一个按钮：这里是个纯文字状态，不做成假按钮
        if (job != null && (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED)) {
            Text(
                if (job.status == JobStatus.QUEUED) "排队中" else "下载中…",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            if (isApk) {
                if (pending) {
                    // 已经点了直装、等下载完就装：给一个真能取消的按钮，别留个点不动的「等安装」
                    MiniBtn("取消等装", onClick = onCancelPending, danger = true)
                } else {
                    MiniBtn("直装", onClick = onInstall, filled = true)
                }
                Spacer(Modifier.width(6.dp))
            }
            MiniBtn(if (job?.status == JobStatus.DONE) "重下" else "下载", onClick = onDownload)
        }
    }
}

/**
 * 版本选择表：每个版本一行，序号 + tag + 日期 + 文件数 + 合计体积。
 * 以前是一排横向 chips，版本一多就不知道「现在是第几个」，也滑不回去。
 */
@Composable
fun VersionSheet(vm: AppVm, st: UiState) {
    androidx.activity.compose.BackHandler { vm.closeVersions() }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp)) {
            PageHead(
                "选择版本",
                "共 ${st.releases.size} 个版本 · 当前 " + st.selectedTag.ifBlank { "未选" },
                back = true
            ) { vm.closeVersions() }
        }
        // 打开就落在当前版本那一行附近：版本几十个时不用从第一个往下翻
        val curIdx = st.releases.indexOfFirst { it.tag == st.selectedTag }
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = (curIdx - 2).coerceAtLeast(0)
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)
        ) {
            itemsIndexed(st.releases, key = { _, r -> r.tag }) { i, r ->
                val on = r.tag == st.selectedTag
                val apkCount = r.assets.count { com.fastgithub.app.data.ApkPick.isApk(it.name) }
                val sizeSum = r.assets.sumOf { if (it.size > 0) it.size else 0L }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            1.dp,
                            if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { vm.selectTag(r.tag) }
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 序号：一眼知道自己在第几个版本，翻到哪都不迷路
                    Text(
                        "${i + 1}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (on) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(24.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.tag + if (on) "　当前" else "",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (on) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            r.published.ifBlank { "发布日期未知" } +
                                    " · " + if (r.assets.isEmpty()) "没有文件"
                            else (r.assets.size.toString() + " 个文件" +
                                    (if (apkCount > 0) "（$apkCount 个能装）" else "") +
                                    (if (sizeSum > 0) " · " + humanSize(sizeSum) else "")),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("${i + 1}/${st.releases.size}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Spacer(Modifier.height(18.dp)) }
        }
    }
}

@Composable
private fun JobRow(
    j: JobState,
    ctx: Context,
    onStop: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onInspect: () -> Unit,
    canUp: Boolean = true,
    canDown: Boolean = true
) {
    val dot = when (j.status) {
        JobStatus.RUNNING -> if (j.retrying) Color(0xFFE0A33E) else MaterialTheme.colorScheme.primary
        JobStatus.PAUSED -> Color(0xFFE0A33E)
        JobStatus.DONE -> Color(0xFF2FBF71)
        JobStatus.FAILED -> MaterialTheme.colorScheme.error
        JobStatus.STOPPED -> MaterialTheme.colorScheme.outline
        JobStatus.QUEUED -> MaterialTheme.colorScheme.outline
    }
    Column(Modifier.padding(vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .padding(end = 7.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Text(
                j.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when (j.status) {
                    JobStatus.QUEUED -> "排队"
                    JobStatus.RUNNING -> if (j.retrying) "重连中" else humanSpeed(j.bps)
                    JobStatus.PAUSED -> "已暂停"
                    JobStatus.DONE -> "已完成"
                    JobStatus.FAILED -> "失败"
                    JobStatus.STOPPED -> "已停止"
                },
                fontSize = 13.sp,
                // 等宽数字：速度/大小每秒刷新时宽度不跳动
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (j.status == JobStatus.FAILED) MaterialTheme.colorScheme.error
                else if (j.status == JobStatus.RUNNING && !j.retrying) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = j.progress,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (j.status == JobStatus.FAILED) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            humanSize(j.done) + " / " + humanSize(j.total) +
                if (j.channel.isNotBlank()) "　·　" + j.channel else "",
            fontSize = 12.5.sp,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (j.status) {
                JobStatus.RUNNING -> {
                    MiniBtn("暂停", onClick = onPause)
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("停止", onClick = onStop, danger = true)
                }
                JobStatus.PAUSED -> {
                    MiniBtn("继续", onClick = onResume, filled = true)
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("取消", onClick = onCancel, danger = true)
                }
                JobStatus.QUEUED -> {
                    MiniBtn("上移", onClick = { DownloadService.move(ctx, j.id, -1) }, enabled = canUp)
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("下移", onClick = { DownloadService.move(ctx, j.id, 1) }, enabled = canDown)
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("取消", onClick = onCancel, danger = true)
                }
                JobStatus.FAILED, JobStatus.STOPPED -> {
                    // 文件已经落盘但校验没过：给用户自己试的机会，别替他删掉
                    if (j.path.isNotBlank()) {
                        MiniBtn(
                            if (j.name.endsWith(".apk", true)) "强行安装" else "打开",
                            onClick = { openLocal(ctx, j.path) },
                            filled = true
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    // 失败/停止不是暂停，文案要写「重试」，别让人以为还在续传
                    MiniBtn("重试", onClick = onRetry, filled = j.path.isBlank())
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("取消", onClick = onCancel, danger = true)
                }
                JobStatus.DONE -> {
                    if (j.name.endsWith(".apk", true)) {
                        MiniBtn("体检", onClick = onInspect)
                        Spacer(Modifier.width(6.dp))
                    }
                    SaveToDownloadsBtn(j.path)
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("打开", onClick = { openLocal(ctx, j.path) }, filled = true)
                }
            }
        }
        // 完成但有提示（体积差一点 / SHA 对不上但文件可用）：黄色小字，不要红成「失败」
        if (j.err != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                j.err,
                fontSize = 12.sp,
                lineHeight = 14.5.sp,
                color = if (j.status == JobStatus.DONE) Color(0xFFE0A33E)
                else MaterialTheme.colorScheme.error
            )
        }
    }
}

fun openLocal(ctx: Context, path: String) {
    val f = File(path)
    if (!f.exists()) {
        android.widget.Toast.makeText(
            ctx, "文件不在了：可能被系统清理了，重新下一次", android.widget.Toast.LENGTH_SHORT
        ).show()
        return
    }
    try {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        val mime = when (f.extension.lowercase()) {
            "apk" -> "application/vnd.android.package-archive"
            "zip" -> "application/zip"
            "gz", "tgz" -> "application/gzip"
            else -> "*/*"
        }
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    } catch (e: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(
            ctx, "手机上没有能打开这种文件的应用", android.widget.Toast.LENGTH_SHORT
        ).show()
    } catch (e: Exception) {
        android.widget.Toast.makeText(
            ctx, "打开失败：" + (e.message ?: "未知原因"), android.widget.Toast.LENGTH_SHORT
        ).show()
    }
}

/** Android 9 及以下写公共下载目录要运行时权限；10 起走 MediaStore 不需要 */
@Composable
private fun SaveToDownloadsBtn(path: String) {
    val ctx = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) saveToDownloads(ctx, path)
        // 被拒之后别再让人反复点、反复弹：给一个直接去系统设置的出口
        else denied = true
    }
    if (denied) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { denied = false },
            title = { Text("需要文件写入权限") },
            text = { Text("存到系统「下载」目录要用到这个权限。你也可以在系统设置里允许本应用访问文件，然后再点一次「存到下载」。") },
            confirmButton = {
                TextButton(onClick = {
                    denied = false
                    runCatching {
                        ctx.startActivity(
                            Intent(
                                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.fromParts("package", ctx.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }) { Text("去设置") }
            },
            dismissButton = { TextButton(onClick = { denied = false }) { Text("算了") } }
        )
    }
    MiniBtn("存到下载", onClick = {
        val need = android.os.Build.VERSION.SDK_INT < 29 &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    ctx, android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        if (need) ask.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        else saveToDownloads(ctx, path)
    })
}

/** 存一份到系统「下载」目录，用户用自带文件管理就能找到 */
fun saveToDownloads(ctx: Context, path: String) {
    val f = File(path)
    if (!f.exists()) {
        android.widget.Toast.makeText(
            ctx, "文件不在了：可能被系统清理了，重新下一次", android.widget.Toast.LENGTH_SHORT
        ).show()
        return
    }
    val res = com.fastgithub.app.dl.Saver.exportToDownloads(ctx, f)
    android.widget.Toast.makeText(
        ctx,
        if (res.ok) "已存到「" + res.where + "」" else "存到下载目录失败：" + res.why,
        android.widget.Toast.LENGTH_LONG
    ).show()
}

// ================================================================ 我的

/** 概览用的小方块：数字 + 名称，点一下滚到对应区块 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MineStat(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "$count",
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (accent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ================================================================ 发现（榜单 + 搜索）

/**
 * 发现：榜单和搜索合成一页，顶部两个胶囊切换。
 *
 * 以前是「搜索」「榜单」两个平行 Tab，用户看完榜单想去搜同名的项目，得先切 Tab 再输一遍；
 * 反过来从搜索结果回去看榜单又要再切一次。合成一页之后，切换成本是零。
 */
@Composable
@OptIn(ExperimentalAnimationApi::class)
fun DiscoverScreen(vm: AppVm, st: UiState, initialMode: Int? = null) {
    var mode by remember { mutableStateOf(initialMode ?: if (st.query.isNotBlank()) 1 else 0) }
    // 专题进去以后，返回键先回专题目录，而不是整页退出
    androidx.activity.compose.BackHandler(enabled = mode == 2 && st.browseTopic.isNotBlank()) {
        vm.closeTopic()
    }
    // 页头 + 一级切换固定在顶上，内容区在下面单独做过渡：
    // 以前五个入口和子页自己的筛选用了同一种小胶囊，挤在同一条横滑行里，既没层次也没切换感
    val heads = listOf("0" to "榜单", "3" to "盲盒", "4" to "猜谜", "2" to "专题", "1" to "搜索")
    val subTitle = when (mode) {
        0 -> "按星标和真实活跃度排的仓库榜，可按语言、能不能装筛"
        2 -> "不知道装什么就从用途找，每个专题都是真搜出来的仓库"
        3 -> "先说要什么心态，再抽一个仓库，抽过的会避开"
        4 -> "给你一句真实简介，猜它是哪个仓库"
        else -> "直接搜仓库名、软件名或用途"
    }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "发现",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        subTitle,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (mode == 0) {
                    val spin = rememberInfiniteTransition(label = "refreshSpin2")
                    val angle by spin.animateFloat(
                        0f,
                        360f,
                        infiniteRepeatable(tween(900, easing = LinearEasing)),
                        label = "refreshAngle2"
                    )
                    IconButton(
                        onClick = { vm.refreshTrending() },
                        enabled = !st.trendLoading,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            "刷新榜单",
                            tint = if (st.trendLoading) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(if (st.trendLoading) angle else 0f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // 一级切换：整块一个控件，高亮块跟着滑，才看得出「这是换大板块」
            MainSwitch(
                heads,
                mode.toString(),
                onSelect = { k ->
                    mode = k.toInt()
                    // 每次点「专题」都重新拉推荐会让列表跳一下还多打一次 API，已经有就只切页签
                    if (k == "2" && st.forYou.isEmpty()) vm.loadForYou()
                }
            )
            Spacer(Modifier.height(4.dp))
        }
        // 内容区必须显式拿剩余高度：直接让子页 fillMaxSize 在个别机型上会被测成无限高，
        // 表现就是「页面能画出来但滑不动」
        // 切换做淡入 + 轻微横移：不再是硬切、也不再让上一页的滚动位置糊到新页面上
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val fwd = targetState > initialState
                (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { w -> if (fwd) w / 14 else -w / 14 })
                    .with(fadeOut(tween(130)))
            },
            label = "discoverMode"
        ) { m ->
            Box(Modifier.fillMaxSize()) {
                when (m) {
                    0 -> TrendScreen(vm, st, embedded = true)
                    2 -> TopicsScreen(vm, st, embedded = true)
                    3 -> BoxScreen(vm, st, embedded = true)
                    4 -> QuizScreen(vm, st, embedded = true)
                    else -> SearchScreen(vm, st, embedded = true)
                }
            }
        }
    }
    // 只有从列表行「像这个」进来的才弹层；详情页就地展开的不弹
    if (st.altsFor.isNotBlank() && st.altsPeek) AltsPeekDialog(vm, st)
}

// ================================================================ 专题

/**
 * 专题：用户说「不知道想装什么」时，唯一有用的入口。
 * 目录 → 某个专题的真实搜索结果，返回键一级一级退。
 */
@Composable
fun TopicsScreen(vm: AppVm, st: UiState, embedded: Boolean = false) {
    val cur = com.fastgithub.app.data.Topics.byId(st.browseTopic)
    if (cur == null) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
        ) {
            if (!embedded) {
                item {
                    TabHead(
                        "专题",
                        "不知道想装什么就从用途找 · 每个专题都是按星标排的真实仓库",
                        Modifier.padding(top = 14.dp, bottom = 12.dp)
                    )
                }
            }
            if (st.forYou.isNotEmpty() || st.forYouLoading) {
                item {
                    CardBox(Modifier.padding(bottom = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "你可能还想要",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    if (st.forYouLoading) "正在按你装过的仓库找同类…"
                                    else st.forYouNote.ifBlank { "按你装过和收藏过的仓库推的" },
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            MiniBtn("换一批", { vm.loadForYou(force = true) }, enabled = !st.forYouLoading)
                        }
                        if (st.forYou.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            st.forYou.take(3).forEach { repo ->
                                LaunchedEffect(repo.key) { vm.ensureTranslated(listOf(repo)) }
                                RepoRow(
                                    repo = repo,
                                    desc = st.descZh[repo.key],
                                    fav = st.favs.any { it.equals(repo.fullName, true) },
                                    installedTag = st.installed.firstOrNull { it.fullName.equals(repo.fullName, true) }?.tag,
                                    onClick = { vm.openDetail(repo) },
                                    onFav = { vm.toggleFav(repo) },
                                    onTranslate = { vm.toggleDesc(repo) },
                                    onAlts = { vm.altsOf(repo) }
                                )
                            }
                        }
                    }
                }
            }
            items(com.fastgithub.app.data.Topics.all, key = { "tp-" + it.id }) { topic ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { vm.openTopic(topic.id) }
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            topic.title.take(1),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            topic.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            topic.sub,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    // 「擂台」在专题行上直接开：想看同用途谁更能打，不用先进去再翻
                    Text(
                        "擂台",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .clickable { vm.openArena(topic.id, topic.title) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Filled.KeyboardArrowRight,
                        "进入",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            item {
                Text(
                    "专题按 GitHub 搜索语句取真实仓库（丢掉过大的基建项目），可一直「看更多」到 300 条",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 18.dp)
                )
            }
        }
        return
    }

    val favSet = remember(st.favs) { st.favs.map { it.lowercase() }.toSet() }
    val listState = rememberLazyListState()
    LaunchedEffect(listState, st.topicItems.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last ->
                if (st.topicItems.isNotEmpty() && last >= st.topicItems.size - 3) vm.loadMoreTopic()
            }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
    ) {
        item {
            PageHead(cur.title, cur.sub + (if (st.topicTotal > 0) " · 共 ${st.topicTotal} 个" else ""), back = true) {
                vm.closeTopic()
            }
            Spacer(Modifier.height(10.dp))
        }
        if (st.topicLoading && st.topicItems.isEmpty()) {
            item { SkeletonList(4) }
        } else if (st.topicErr != null && st.topicItems.isEmpty()) {
            item {
                EmptyState("没取到这个专题", (st.topicErr ?: "") + " · 换个时间再试")
            }
        }
        items(st.topicItems, key = { it.fullName }) { repo ->
            LaunchedEffect(repo.key) { vm.ensureTranslated(listOf(repo)) }
            RepoRow(
                repo = repo,
                desc = st.descZh[repo.key],
                fav = favSet.contains(repo.fullName.lowercase()),
                installedTag = st.installed.firstOrNull { it.fullName.equals(repo.fullName, true) }?.tag,
                onClick = { vm.openDetail(repo) },
                onFav = { vm.toggleFav(repo) },
                onTranslate = { vm.toggleDesc(repo) },
                onAlts = { vm.altsOf(repo) }
            )
        }
        item {
            if (st.topicLoadingMore) Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else if (st.topicItems.isNotEmpty() && (st.topicTotal == 0 || st.topicItems.size < st.topicTotal)) {
                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    if (st.topicPage >= AppVm.TOPIC_MAX_PAGE) {
                        // 翻到上限了：写清为什么停这儿，比留一个点了没反应的按钮强
                        Text(
                            "这个专题最多看 300 条（GitHub 搜索上限）· 这里已经到底了",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        MiniBtn("看更多", { vm.loadMoreTopic() })
                    }
                }
            } else if (st.topicItems.isNotEmpty()) {
                Text(
                    "这个专题就这些了，换个专题试试",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
        }
    }
}

/** 列表行「像这个」的弹出层：就地看同类，不用先进详情页 */
@Composable
private fun AltsPeekDialog(vm: AppVm, st: UiState) {
    val title = st.altsFor.substringAfter('/')
    androidx.compose.ui.window.Dialog(onDismissRequest = { vm.closeAlts() }) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "和 $title 像的",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                MiniBtn("关闭", { vm.closeAlts() })
            }
            Spacer(Modifier.height(8.dp))
            if (st.altsLoading) {
                Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            } else if (st.alts.isEmpty()) {
                Text(
                    "没找到同类仓库（同语言、星标接近的）",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    st.alts.forEach { repo ->
                        LaunchedEffect(repo.key) { vm.ensureTranslated(listOf(repo)) }
                        RepoRow(
                            repo = repo,
                            desc = st.descZh[repo.key],
                            fav = st.favs.any { it.equals(repo.fullName, true) },
                            installedTag = null,
                            onClick = { vm.closeAlts(); vm.openDetail(repo) },
                            onFav = { vm.toggleFav(repo) },
                            onTranslate = { vm.toggleDesc(repo) }
                        )
                    }
                }
            }
        }
    }
}

// ================================================================ 收藏

/** 收藏单独成页：它是「我保存的东西」里最常用的一块，不该埋在「我的」中间还要往下滚 */
@Composable
fun FavoritesScreen(vm: AppVm, st: UiState) {
    var groupTarget by remember { mutableStateOf<String?>(null) }
    var newGroup by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        TabHead(
            "收藏",
            if (st.favs.isEmpty()) "列表里点星标，就会出现在这里"
            else "${st.favs.size} 个 · 点一条直接看详情",
            Modifier.padding(top = 20.dp, bottom = 12.dp)
        )
        if (st.compare.isNotEmpty()) {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        // 以前写「已选 1/2 个」，读起来像进度条，其实是上限 2
                        "已选 ${st.compare.size} 个（最多 2）" +
                                if (st.compare.isEmpty()) "" else " · " + st.compare.joinToString(" vs ") { it.name },
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // 不满两个就不放按钮，只写一行提示：不给「点了没反应」的按钮留位置
                    if (st.compare.size >= 2) {
                        MiniBtn("对比", { vm.openCompare() }, filled = true)
                    } else {
                        Text(
                            "再选 ${2 - st.compare.size} 个",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("清空对比", { vm.clearCompare() })
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        CardBox {
            val groupNames = remember(st.favGroups) {
                listOf("全部", "未分组") + st.favGroups.values.filter { it.isNotBlank() }.distinct()
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScrollCompat(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (g in groupNames) {
                    Chip(g, st.groupFilter == g, { vm.setGroupFilter(g) }, dense = true)
                }
            }
            Spacer(Modifier.height(4.dp))
            if (st.favs.isEmpty()) {
                Text(
                    "还没有收藏。搜索结果或详情页里点「收藏」，就会存到这里。",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val shown = st.favs.filter { f ->
                when (st.groupFilter) {
                    "全部" -> true
                    "未分组" -> st.favGroups[f].isNullOrBlank()
                    else -> st.favGroups[f] == st.groupFilter
                }
            }
            for ((idx, f) in shown.withIndex()) {
                if (idx > 0) ThinLine()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { vm.openByName(f) }
                    ) {
                        Text(
                            f,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val g = st.favGroups[f]
                        Text(
                            if (g.isNullOrBlank()) "未分组" else g,
                            fontSize = 12.5.sp,
                            color = if (g.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                    // 以前进了对比的行，「分组」会被「移出对比」顶掉，等于选进对比就没法分组。
                    // 现在分组按钮一直在，对比状态用一个小标签表示，点标签移出
                    if (st.compare.any { it.fullName.equals(f, true) }) {
                        Text(
                            "对比中 ✕",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f))
                                .clickable { vm.toggleCompareByName(f) }
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    MiniBtn("分组", onClick = { groupTarget = f })
                    Spacer(Modifier.width(6.dp))
                    MiniBtn("移出收藏", onClick = { vm.toggleFavByName(f) }, danger = true)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        CardBox(padding = 4) {
            NavRow(
                "云同步",
                if (st.gistId.isBlank()) "把收藏备份到私有 Gist，换手机不丢"
                else "已配对 Gist，可上传 / 恢复",
                divider = false
            ) { vm.openTool("gist") }
        }
        Spacer(Modifier.height(96.dp))
    }

    val target = groupTarget
    if (target != null) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { groupTarget = null; newGroup = "" }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                Text("给「$target」分组", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text("分组只存在本机，用来把收藏按用途分开", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                val exist = st.favGroups.values.filter { it.isNotBlank() }.distinct()
                if (exist.isNotEmpty()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScrollCompat(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (g in exist) {
                            Chip(g, st.favGroups[target] == g, {
                                vm.setFavGroup(target, g)
                                groupTarget = null
                                newGroup = ""
                            }, dense = true)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Field(newGroup, { newGroup = it }, "新分组", "例如 工具 / 学习 / 待试")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (newGroup.isBlank()) vm.toast("先起个分组名") else {
                            vm.setFavGroup(target, newGroup.trim())
                            groupTarget = null
                            newGroup = ""
                        }
                    }, shape = RoundedCornerShape(10.dp)) { Text("建成这个分组") }
                    OutlinedButton(onClick = { vm.setFavGroup(target, ""); groupTarget = null; newGroup = "" },
                        shape = RoundedCornerShape(10.dp)) { Text("移出分组") }
                }
            }
        }
    }
}

@Composable
fun MineScreen(vm: AppVm, st: UiState) {
    var tokenInput by remember { mutableStateOf("") }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        TabHead(
            "我的",
            if (st.login.isBlank()) "账号、最近记录和设置" else "已登录 ${st.login}",
            Modifier.padding(top = 20.dp, bottom = 12.dp)
        )

        CardBox {
            SectionTitle("账号", if (st.login.isBlank()) "未登录 · 搜索限流 10 次/分钟" else "已登录：${st.login}")
            Spacer(Modifier.height(8.dp))
            Field(tokenInput, { tokenInput = it }, "GitHub Token", "粘贴 ghp_… 或 github_pat_…")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (tokenInput.isBlank()) vm.toast("先粘贴一个 Token；想退出登录点右边「退出」")
                    else { vm.saveAccount(tokenInput); tokenInput = "" }
                }, shape = RoundedCornerShape(10.dp)) {
                    Text("保存")
                }
                // 没登录时「退出」点了什么都不会变，直接置灰
                OutlinedButton(
                    onClick = { vm.saveAccount(""); tokenInput = "" },
                    enabled = st.login.isNotBlank(),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("退出") }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "只需要 gist 权限；Token 加密后只存在本机，用来提高搜索额度、同步收藏。",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))
        CardBox {
            SectionTitle("最近记录", "点一条可重搜") {
                TextButton(
                    onClick = { vm.clearHistory() },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) { Text("清空", fontSize = 13.sp) }
            }
            ChipRow(
                listOf("down" to "下载", "view" to "浏览", "search" to "搜索").map { it.second },
                when (st.histKind) { "view" -> "浏览"; "search" -> "搜索"; else -> "下载" }
            ) { label ->
                vm.setHistKind(when (label) { "浏览" -> "view"; "search" -> "search"; else -> "down" })
            }
            Spacer(Modifier.height(4.dp))
            if (st.history.isEmpty()) {
                Text("暂无记录", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            for (h in st.history.take(60)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { vm.setUrlInput(h.a); vm.openByName(h.a) }
                        .padding(vertical = 6.dp)
                ) {
                    Text(
                        when (h.kind) { "down" -> "下载"; "view" -> "浏览"; else -> "搜索" },
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(34.dp)
                    )
                    Text(h.a, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        CardBox(padding = 4) {
            NavRow("设置", "主题、下载与网络、清理与版本", divider = false) { vm.openSetting("home") }
            NavRow("关于与更新", "版本信息、检查更新、项目主页", right = "v" + com.fastgithub.app.BuildConfig.VERSION_NAME) {
                vm.openSetting("about")
            }
        }
        Spacer(Modifier.height(12.dp))
        PageFootnote("账号、收藏、记录都只存在本机，卸载会一起清掉；登录后收藏可备份到私有 Gist。")
        Spacer(Modifier.height(96.dp))
    }
}

// ================================================================ 设置

/** 设置首页：只放入口，逐项都在二级页里调，不再一屏堆九张卡 */
@Composable
fun SettingsScreen(vm: AppVm, st: UiState, version: String) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(26.dp))
        PageHead("设置", "v$version · 主题、下载与网络、版本信息") { vm.closeSetting() }
        Spacer(Modifier.height(16.dp))
        CardBox(padding = 4) {
            NavRow(
                "外观与翻译",
                "主题、强调色、字号、翻译引擎",
                right = when (st.theme) { "dark" -> "深色"; "light" -> "浅色"; else -> "跟随系统" },
                divider = false
            ) { vm.openSetting("look") }
        }
        Spacer(Modifier.height(14.dp))
        CardBox(padding = 4) {
            NavRow(
                "下载与网络",
                "加速通道、分片、限速、API 入口",
                right = "${st.concurrency} 分片",
                divider = false
            ) { vm.openSetting("net") }
        }
        Spacer(Modifier.height(14.dp))
        CardBox(padding = 4) {
            NavRow(
                "关于与更新",
                "版本信息、检查更新、崩溃日志",
                right = "v$version",
                divider = false
            ) { vm.openSetting("about") }
        }
        Spacer(Modifier.height(14.dp))
        // 以前这页只有三行，下面半屏空白；补一张真能用的维护卡：清缓存 + 清记录都有实际动作
        CardBox(padding = 4) {
            NavRow(
                "清缓存",
                "翻译缓存、README 图片、离线榜单",
                right = fmtSize(st.cacheBytes),
                divider = true,
                chevron = false
            ) { vm.clearCaches() }
            NavRow(
                "清空浏览与搜索记录",
                "只清记录，收藏和已装都保留",
                divider = true,
                chevron = false
            ) {
                vm.clearHistory(); vm.clearSearchHistory()
                vm.toast("记录已清空（收藏、已装、下载都没动）")
            }
            NavRow(
                "检查更新",
                "看应用本身有没有新版本",
                right = "v$version",
                divider = false,
                chevron = false
            ) { vm.checkUpdate(com.fastgithub.app.BuildConfig.VERSION_NAME) }
        }
        Spacer(Modifier.height(12.dp))
        PageFootnote("设置只存在本机，卸载会一起清掉。收藏、记录、已装都不上传服务器。")
        Spacer(Modifier.height(40.dp))
    }
}

/** 字节数转人话，0 就写「已清空」，别显示 0 B 让人以为坏了 */
private fun fmtSize(b: Long): String = when {
    b <= 0L -> "0 KB"
    b < 1024 * 1024 -> "${b / 1024} KB"
    else -> String.format("%.1f MB", b / 1024.0 / 1024.0)
}

private fun engineLabel(k: String) = when (k) {
    "deepl" -> "DeepL"
    "baidu" -> "百度"
    "free" -> "免费"
    "off" -> "关闭"
    else -> "自动"
}

/** 设置二级页：外观与翻译 / 下载与网络 / 关于与更新，统一 PageHead 骨架 */
@Composable
fun SettingDetail(vm: AppVm, st: UiState, version: String) {
    val key = st.setting ?: return
    // 旧入口名统一收敛，避免历史状态指向已删除的页
    val k = when (key) {
        "appearance", "translate", "look" -> "look"
        "download", "network", "net" -> "net"
        "home" -> "home"
        else -> "about"
    }
    if (k == "home") {
        SettingsScreen(vm, st, version)
        return
    }
    val head: Pair<String, String> = when (k) {
        "look" -> "外观与翻译" to "主题、强调色、字号；翻译引擎和密钥"
        "net" -> "下载与网络" to "加速通道、分片与限速、API 入口和诊断"
        else -> "关于与更新" to "版本、检查更新、项目主页"
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(26.dp))
        // 二级页的返回是「回设置」，不是「退出设置」
        PageHead(head.first, head.second, back = true) { vm.openSetting("home") }
        Spacer(Modifier.height(16.dp))
        when (k) {
            "look" -> {
                SetAppearance(vm, st)
                Spacer(Modifier.height(12.dp))
                SetTranslate(vm, st)
            }
            "net" -> {
                SetDownload(vm, st)
                Spacer(Modifier.height(12.dp))
                SetNetwork(vm, st)
            }
            else -> SetAbout(vm, st, version)
        }
        Spacer(Modifier.height(40.dp))
    }

    val upd = st.appUpdate
    if (upd != null) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { vm.closeAppUpdate() }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(18.dp)
            ) {
                Text("发现新版本 $upd", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "当前 v$version。去下载页会自动解析这个版本的文件，下完点安装就行。",
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.goUpdate(upd) },
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("去更新") }
                    OutlinedButton(
                        onClick = { vm.closeAppUpdate() },
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("稍后") }
                }
            }
        }
    }
}

@Composable
private fun SetAppearance(vm: AppVm, st: UiState) {
    CardBox {
        SectionTitle("主题")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            listOf("dark" to "深色", "light" to "浅色", "system" to "跟随系统").map { it.second },
            when (st.theme) { "dark" -> "深色"; "light" -> "浅色"; else -> "跟随系统" }
        ) { l ->
            vm.updateSettings(theme = when (l) { "深色" -> "dark"; "浅色" -> "light"; else -> "system" })
        }
        Spacer(Modifier.height(18.dp))
        SectionTitle("强调色")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            listOf("cyan" to "青绿", "blue" to "蓝", "purple" to "紫").map { it.second },
            when (st.accent) { "blue" -> "蓝"; "purple" -> "紫"; else -> "青绿" }
        ) { l ->
            vm.updateSettings(accent = when (l) { "蓝" -> "blue"; "紫" -> "purple"; else -> "cyan" })
        }
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle("字号", "只影响正文和列表，标题跟着一起缩放")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            listOf("小", "中", "大"),
            when { st.fontScale < 0.95f -> "小"; st.fontScale > 1.05f -> "大"; else -> "中" }
        ) { l ->
            vm.updateSettings(fontScale = when (l) { "小" -> 0.92f; "大" -> 1.25f; else -> 1f })
        }
    }
    Spacer(Modifier.height(12.dp))
    // 内容过滤以前只有代码没有开关，还默认开着：现在给它一个看得见、关得掉的入口
    var words by remember(st.safeWords) { mutableStateOf(st.safeWords) }
    CardBox {
        SectionTitle("内容过滤", if (st.safeOn) "已开启" else "已关闭")
        Spacer(Modifier.height(8.dp))
        ChipRow(listOf("关", "开"), if (st.safeOn) "开" else "关") { l ->
            vm.setSafeOn(l == "开")
        }
        Spacer(Modifier.height(10.dp))
        Field(words, { words = it }, "屏蔽词", "逗号或换行分隔，命中就不显示", singleLine = false, modifier = Modifier.height(74.dp))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { vm.setSafeWords(words) }, shape = RoundedCornerShape(10.dp)) { Text("保存屏蔽词") }
            OutlinedButton(onClick = { vm.clearBlocks(); words = st.safeWords }, shape = RoundedCornerShape(10.dp)) {
                Text("清空手动屏蔽")
            }
        }
    }
}

@Composable
private fun SetDownload(vm: AppVm, st: UiState) {
    var mirrors by remember { mutableStateOf(st.mirrorsText) }
    CardBox {
        SectionTitle("加速通道", "一行一个，DIRECT 表示直连")
        Spacer(Modifier.height(8.dp))
        Field(mirrors, { mirrors = it }, "通道列表", singleLine = false, modifier = Modifier.height(120.dp))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.updateSettings(mirrors = mirrors); vm.toast("通道已保存") },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) { Text("保存通道") }
            OutlinedButton(
                onClick = {
                    mirrors = com.fastgithub.app.data.Mirrors.defaultText
                    vm.updateSettings(mirrors = mirrors)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) { Text("恢复默认") }
        }
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle("并发分片", "单文件同时开几路拉，16 片是速度和流量的折中")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (n in listOf(4, 8, 12, 16, 24)) {
                Chip("$n", st.concurrency == n, { vm.updateSettings(concurrency = n) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "当前 ${st.concurrency} 路同时拉，越多越快也更吃流量",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle("下载限速", "别人抢网时压一下，单位 MB/s；不限就是跑满")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (mb in listOf(0L, 2L, 5L, 10L, 20L)) {
                Chip(
                    if (mb == 0L) "不限" else "${mb}M",
                    st.maxBps == mb * 1024 * 1024,
                    { vm.updateSettings(maxBps = mb * 1024 * 1024) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (st.maxBps <= 0) "当前不限速，按通道能给的最快速度跑"
            else "当前上限 ${st.maxBps / 1024 / 1024} MB/s，下一个任务开始生效",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle("通道测速", "并发探一遍每条通道，看谁能通、谁最快")
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (st.testing) {
                CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                if (st.testing) "正在测速，等一下…" else if (st.speedResults.isEmpty()) "还没测过" else "上次结果如下",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            MiniBtn(if (st.testing) "测速中" else "开始测速", onClick = { vm.testMirrors() }, filled = st.speedResults.isEmpty(), enabled = !st.testing)
        }
        if (st.speedResults.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val sorted = st.speedResults.sortedWith(compareBy({ if (it.ok) 0 else 1 }, { -it.kbps }))
            for ((i, r) in sorted.withIndex()) {
                if (i > 0) ThinLine()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${i + 1}",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(18.dp)
                    )
                    Text(
                        com.fastgithub.app.data.Mirrors.short(r.channel),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (!r.ok) (r.err.ifBlank { "不通" })
                        else String.format("%.0f KB/s · %d ms", r.kbps, r.ms),
                        fontSize = 12.5.sp,
                        color = if (r.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
            if (st.speedResults.any { it.ok }) {
                Spacer(Modifier.height(10.dp))
                MiniBtn("用最快的那条", onClick = { vm.useFastestMirror(); mirrors = st.mirrorsText }, filled = true)
            }
        }
    }
}

@Composable
private fun SetTranslate(vm: AppVm, st: UiState) {
    var deepl by remember { mutableStateOf(vm.prefs.deeplKey) }
    var baiduId by remember { mutableStateOf(vm.prefs.baiduId) }
    var baiduKey by remember { mutableStateOf(vm.prefs.baiduKey) }
    var showKeys by remember {
        mutableStateOf(vm.prefs.deeplKey.isNotBlank() || vm.prefs.baiduId.isNotBlank())
    }
    CardBox {
        SectionTitle("引擎", "自动会按可用通道降级")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            listOf("auto" to "自动", "deepl" to "DeepL", "baidu" to "百度", "free" to "免费", "off" to "关闭").map { it.second },
            engineLabel(st.engine)
        ) { l ->
            vm.updateSettings(engine = when (l) { "DeepL" -> "deepl"; "百度" -> "baidu"; "免费" -> "free"; "关闭" -> "off"; else -> "auto" })
        }
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle("目标语言")
        Spacer(Modifier.height(8.dp))
        ChipRow(
            listOf("ZH" to "简体", "ZH-HANT" to "繁體", "EN" to "英文").map { it.second },
            when (st.targetLang) { "EN" -> "英文"; "ZH-HANT" -> "繁體"; else -> "简体" }
        ) { l ->
            vm.updateSettings(targetLang = when (l) { "英文" -> "EN"; "繁體" -> "ZH-HANT"; else -> "ZH" })
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("列表自动译简介", fontSize = 14.sp)
                Text(
                    "打开后列表里的英文简介会直接显示译文",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = st.autoTransDesc, onCheckedChange = { vm.updateSettings(autoDesc = it) })
        }
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle(
            "翻译密钥",
            if (deepl.isNotBlank() || baiduId.isNotBlank()) "已填 Key；不填就用免费通道"
            else "不填也能用免费通道，填了质量更好"
        )
        Spacer(Modifier.height(8.dp))
        MiniBtn(if (showKeys) "收起" else "填写密钥", onClick = { showKeys = !showKeys })
        if (showKeys) {
            Spacer(Modifier.height(10.dp))
            Field(deepl, { deepl = it }, "DeepL 密钥", "xxxxxxxx-xxxx-…:fx")
            Spacer(Modifier.height(8.dp))
            Field(baiduId, { baiduId = it }, "百度 AppID")
            Spacer(Modifier.height(8.dp))
            Field(baiduKey, { baiduKey = it }, "百度密钥")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniBtn(
                    "保存密钥",
                    filled = true,
                    onClick = {
                        vm.updateSettings(deeplKey = deepl.trim(), baiduId = baiduId.trim(), baiduKey = baiduKey.trim())
                        vm.toast("翻译设置已保存")
                    }
                )
                MiniBtn("查额度", onClick = { vm.checkUsage() })
                MiniBtn("清缓存", onClick = { vm.clearTransCache() })
            }
        }
    }
}

@Composable
private fun SetNetwork(vm: AppVm, st: UiState) {
    var apiBase by remember { mutableStateOf(st.apiBase) }
    CardBox {
        SectionTitle("API 入口", "搜索和详情都走这个地址；改完点保存")
        Spacer(Modifier.height(8.dp))
        Field(apiBase, { apiBase = it }, "API 地址", "https://api.github.com")
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("官方", apiBase == "https://api.github.com", { apiBase = "https://api.github.com" })
            Chip("gh-proxy", apiBase.startsWith("https://gh-proxy.com"), { apiBase = "https://gh-proxy.com/https://api.github.com" })
            Chip("gh-proxy.net", apiBase.contains("gh-proxy.net"), { apiBase = "https://gh-proxy.net/https://api.github.com" })
        }
        // 保存按钮以前长在下面「通道连通性」那张卡里，输入框和按钮隔了一张卡，谁都找不到
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.applyNetwork(apiBase) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) { Text("保存") }
            OutlinedButton(
                onClick = { vm.applyNetwork(apiBase); vm.diagnose() },
                enabled = !st.diagRunning,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) { Text(if (st.diagRunning) "诊断中…" else "网络诊断") }
        }
    }
    Spacer(Modifier.height(12.dp))
    CardBox {
        SectionTitle("一键检查", "直连和通道各试一次，能通就自动换上")
        Spacer(Modifier.height(10.dp))
        MiniBtn("开始检查", onClick = { vm.startRescue() }, filled = true)
    }
    val diag = st.diag
    if (diag != null) {
        Spacer(Modifier.height(12.dp))
        CardBox {
            SectionTitle("诊断结果", "${diag.count { it.ok }} / ${diag.size} 条通")
            Spacer(Modifier.height(8.dp))
            for ((i, d) in diag.withIndex()) {
                if (i > 0) ThinLine()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (d.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            d.host,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            if (d.ok) "${d.ms} ms" else "不通",
                            fontSize = 12.5.sp,
                            color = if (d.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                        Text(
                            d.note,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            PageFootnote(
                if (diag.none { it.ok }) "全线不通：当前网络访问不了 GitHub，换个网络（Wi-Fi / 流量互换）再试。"
                else "接口不通时搜索不可用，可把 API 入口换成上面能通的中转；「一键检查」会自己试一遍。"
            )
        }
    }
}

@Composable
private fun SetAbout(vm: AppVm, st: UiState, version: String) {
    val ctx = LocalContext.current
    CardBox {
        SectionTitle("版本", "v$version")
        Spacer(Modifier.height(8.dp))
        Text(
            "Android 版：搜索 / 榜单 / 多通道分片下载 / 三引擎翻译 / 收藏 / Gist 同步。\n" +
                    "和桌面版共用同一份记录格式，Gist 里的收藏两边都能读。",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.checkUpdate(version) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) { Text("检查更新") }
            OutlinedButton(
                onClick = {
                    val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/syq0622/fast-github-android"))
                    ctx.startActivity(i)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) { Text("项目主页") }
        }
        // 崩过的话给一条出口：用户能自己把日志发出来，而不是只能截图
        val crash = java.io.File(ctx.filesDir, "crash.log")
        if (crash.exists() && crash.length() > 0) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        try {
                            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", crash)
                            val i = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_STREAM, uri)
                                .putExtra(Intent.EXTRA_SUBJECT, "FastGitHub 崩溃日志")
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            ctx.startActivity(Intent.createChooser(i, "导出崩溃日志"))
                        } catch (e: Exception) {
                            vm.toast("导出失败：" + (e.message ?: "未知原因"))
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("导出崩溃日志") }
                OutlinedButton(
                    onClick = { if (crash.delete()) vm.toast("已清掉崩溃日志") else vm.toast("删除失败") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("清掉") }
            }
        }
    }
}

// ================================================================ 网络检查

@Composable
fun RescueSheet(vm: AppVm, st: UiState) {
    val run = st.rescueRunning
    val done = st.rescueDone
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (done) Color(0xFF2FBF71) else MaterialTheme.colorScheme.primary
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text("网络检查", fontSize = 16.0.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (run) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text(
                    "关闭",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { vm.closeRescue() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (done) "下面是检查结果，能用的配置已经写回去了" else "先试直连，再逐条试加速通道，通了就写回配置",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            for ((idx, step) in st.rescueSteps.withIndex()) {
                Row {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val c = when (step.state) {
                            com.fastgithub.app.data.NetworkRescue.State.WAIT -> MaterialTheme.colorScheme.outline
                            com.fastgithub.app.data.NetworkRescue.State.RUN -> MaterialTheme.colorScheme.primary
                            com.fastgithub.app.data.NetworkRescue.State.OK -> Color(0xFF2FBF71)
                            com.fastgithub.app.data.NetworkRescue.State.FAIL -> Color(0xFFE5544B)
                        }
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(c.copy(alpha = 0.18f))
                                .border(1.5.dp, c, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                when (step.state) {
                                    com.fastgithub.app.data.NetworkRescue.State.OK -> "✓"
                                    com.fastgithub.app.data.NetworkRescue.State.FAIL -> "✕"
                                    com.fastgithub.app.data.NetworkRescue.State.RUN -> "•"
                                    else -> ""
                                },
                                fontSize = 9.0.sp,
                                color = c,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (idx != st.rescueSteps.lastIndex) {
                            Box(
                                Modifier
                                    .width(1.5.dp)
                                    .height(30.dp)
                                    .background(
                                        if (step.state == com.fastgithub.app.data.NetworkRescue.State.OK)
                                            Color(0xFF2FBF71).copy(alpha = 0.5f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.padding(bottom = if (idx != st.rescueSteps.lastIndex) 8.dp else 0.dp)) {
                        Text(step.title, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            step.detail,
                            fontSize = 13.sp,
                            lineHeight = 16.5.sp,
                            color = if (step.state == com.fastgithub.app.data.NetworkRescue.State.FAIL)
                                Color(0xFFE5544B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!run) {
                    Button(
                        onClick = { vm.startRescue() },
                        shape = RoundedCornerShape(11.dp)
                    ) { Text(if (done) "再检查一次" else "开始检查", fontSize = 14.5.sp) }
                }
                if (done) {
                    OutlinedButton(
                        onClick = {
                            vm.closeRescue()
                            vm.loadTrending()
                        },
                        shape = RoundedCornerShape(11.dp)
                    ) { Text("刷新榜单", fontSize = 14.5.sp) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "救不回来时：换一条镜像通道、或到「下载与网络」里换个 API 入口再点一次",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ================================================================ README 截图

/** 用 AndroidView 挂 ImageView 显示，绕开额外图片库 */
@Composable
private fun rememberShot(url: String): Pair<android.graphics.Bitmap?, Boolean> {
    val cached = remember(url) { com.fastgithub.app.data.ImgCache.get(url) }
    var bmp by remember(url) { mutableStateOf(cached) }
    // 抓完（成功或失败）都要给个结论，否则失败时永远显示「载入中」
    var done by remember(url) { mutableStateOf(cached != null) }
    LaunchedEffect(url) {
        if (bmp == null) {
            bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.fastgithub.app.data.ImgCache.load(url)
            }
        }
        done = true
    }
    return bmp to done
}

@Composable
private fun ShotThumb(url: String, onOpen: () -> Unit) {
    val (bmp, done) = rememberShot(url)
    Box(
        Modifier
            .size(width = 132.dp, height = 88.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable { onOpen() },
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { c ->
                    android.widget.ImageView(c).apply {
                        scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                        setImageBitmap(bmp)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                if (done) "图片打不开" else "载入中",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ShotBig(url: String, onClose: () -> Unit) {
    val (bmp, done) = rememberShot(url)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { c ->
                    android.widget.ImageView(c).apply {
                        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                        setImageBitmap(bmp)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
            )
        } else if (!done) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
        } else {
            Text("图片打不开，点任意处关闭", fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f))
        }
    }
}

// ================================================================ 发版时间线

@Composable
fun TimelineSheet(vm: AppVm, st: UiState) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp)
            .padding(top = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("发版时间线", fontSize = 16.0.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    st.timelineRepo + if (st.timeline.isEmpty()) "" else "　共 ${st.timeline.size} 版",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "×",
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { vm.closeTimeline() }
                    .padding(horizontal = 8.dp)
            )
        }
        Spacer(Modifier.height(10.dp))

        if (st.timelineLoading) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("正在拉取版本…", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (st.timeline.isEmpty()) {
            Text(
                "这个仓库还没发过 Release，或者接口被限流了。稍后重试，或去设置里换个通道。",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val sizes = st.timeline.map { r -> r.assets.sumOf { it.size } }
            val maxSize = sizes.maxOrNull() ?: 0L
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                for (i in st.timeline.indices) {
                    val r = st.timeline[i]
                    val size = sizes[i]
                    val prev = sizes.getOrNull(i + 1)
                    val newest = i == 0
                    Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
                        Box(Modifier.width(18.dp).fillMaxHeight()) {
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .align(Alignment.Center)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            )
                            Box(
                                Modifier
                                    .size(9.dp)
                                    .align(Alignment.TopCenter)
                                    .offset(y = 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (newest) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                            )
                        }
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(start = 12.dp, bottom = 16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    r.tag.ifBlank { r.name },
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (newest) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "最新",
                                        fontSize = 9.0.sp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    r.published.take(10),
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth(
                                        if (maxSize > 0) (size.toFloat() / maxSize).coerceIn(0.06f, 1f) else 0.06f
                                    )
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (newest) 0.9f else 0.45f)
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                humanSize(size) + "　${r.assets.size} 个文件" +
                                        if (prev != null && prev > 0) {
                                            val d = size - prev
                                            "　比上版 " + (if (d >= 0) "+" else "-") + humanSize(kotlin.math.abs(d))
                                        } else "",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

/** 「我的」页工具的二级页：每个工具一屏，各自有动作和列表，不再靠折叠糊在一起 */
@Composable
fun ToolSheet(vm: AppVm, st: UiState) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val head = when (st.tool) {
        "gist" -> "云同步" to "用私有 Gist 备份收藏和装机记录，换手机也不丢"
        else -> "工具" to ""
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 18.dp)
            .padding(top = 26.dp)
    ) {
        PageHead(head.first, head.second) { vm.closeTool() }
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            when (st.tool) {

                "gist" -> {
                    PageGroupTitle("备份", "收藏与记录")
                    CardBox(padding = 16) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Button(
                                onClick = { vm.gistPush() },
                                enabled = !st.busy,
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("上传备份", fontSize = 15.sp) }
                            OutlinedButton(
                                onClick = { vm.gistPull() },
                                enabled = !st.busy,
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("从云端恢复", fontSize = 15.sp) }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row {
                            StatCell("收藏", "${st.favs.size}", Modifier.weight(1f))
                            StatCell("已装", "${st.installed.size}", Modifier.weight(1f))
                            // 以前这里算的是「收藏去重后的数量」，跟分组一点关系没有；
                            // 真正的分组数是 favGroups 里不同分组名的个数
                            StatCell("分组", "${st.favGroups.values.filter { it.isNotBlank() }.distinct().size}", Modifier.weight(1f))
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    PageGroupTitle("配对信息", if (st.gistId.isBlank()) "未建立" else "已就绪")
                    CardBox(padding = 16) {
                        Text(
                            if (st.gistId.isBlank())
                                "还没建过同步。点「上传备份」会在你的 GitHub 账号下生成一份私有 Gist，之后换设备点「从云端恢复」就能拉回来。"
                            else
                                "这份备份可以和桌面版共用：把下面的配对信息粘到电脑版设置里即可。",
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (st.gistId.isNotBlank() || st.gistUrl.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "gistId=" + st.gistId + "\n" + st.gistUrl,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(
                                        android.content.ClipData.newPlainText("gist", "gistId=" + st.gistId + "\n" + st.gistUrl)
                                    )
                                    vm.toast("配对信息已复制")
                                },
                                shape = RoundedCornerShape(11.dp)
                            ) { Text("复制配对信息", fontSize = 14.sp) }
                        }
                    }
                    PageFootnote("只备份收藏、装机记录和历史，不碰你的代码仓库；Gist 是私有的，别人看不到。")
                }
            }

            Spacer(Modifier.height(90.dp))
        }
    }
}

/** 二级页里的三格数字 */
@Composable
private fun androidx.compose.foundation.layout.RowScope.StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            value,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 「已装」一条：左图标 + 应用名/仓库名 + 真实包名与版本 + 主操作。
 * 设计原则：这一行讲的是「手机上那个 App」，不是「那个仓库」，所以优先用 PackageManager 里的
 * 应用名和已装版本，仓库名只在拿不到应用信息时兜底。
 */
@Composable
private fun InstalledRow(
    vm: AppVm,
    item: com.fastgithub.app.data.Installed,
    loc: com.fastgithub.app.data.Store.ApkLoc?
) {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    val pkg = loc?.pkg.orEmpty()
    val appVer = remember(pkg) {
        if (pkg.isBlank()) null
        else try { pm.getPackageInfo(pkg, 0).versionName ?: "" } catch (e: Exception) { null }
    }
    val appLabel = remember(pkg) {
        if (pkg.isBlank()) null
        else try { pm.getApplicationInfo(pkg, 0).loadLabel(pm)?.toString() } catch (e: Exception) { null }
    }
    val apkSize = remember(loc?.path) {
        val p = loc?.path
        if (p.isNullOrBlank()) "" else java.io.File(p).let {
            if (it.exists() && it.length() > 0) humanSize(it.length()) else ""
        }
    }
    val canOpen = remember(pkg) { pkg.isNotBlank() && pm.getLaunchIntentForPackage(pkg) != null }
    val title = appLabel?.takeIf { it.isNotBlank() } ?: item.fullName.substringAfter('/')
    val palette = listOf(
        Color(0xFF4F9DFF), Color(0xFF35CBA4), Color(0xFFB07CFF),
        Color(0xFFFF8A5B), Color(0xFFF2C14E), Color(0xFF6ED0E8)
    )
    val tint = palette[(item.fullName.hashCode() and 0x7FFFFFFF) % palette.size]
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    var picking by remember { mutableStateOf(false) }
    val sub = when {
        appVer != null -> pkg + " · 已安装 " + appVer.ifBlank { "—" } +
                (if (apkSize.isNotBlank()) " · 安装包 $apkSize" else "")
        loc != null && apkSize.isNotBlank() -> "没装 · 安装包 $apkSize"
        loc != null -> "安装包不在了" + pkg.ifBlank { " · 包名未识别" }
        else -> item.fullName + " · 包名未识别"
    }

    Column(Modifier.padding(vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    title.take(1).uppercase(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tint
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Badge(item.tag)
                }
                Spacer(Modifier.height(2.dp))
                Text(sub, fontSize = 12.5.sp, color = dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            when {
                canOpen -> MiniBtn("打开", {
                    if (!vm.launchInstalled(pkg)) vm.toast("这个应用没有可启动的界面")
                }, filled = true)
                appVer != null -> MiniBtn("应用信息", { vm.openAppInfo(pkg) })
                loc != null && apkSize.isNotBlank() -> MiniBtn("安装", {
                    com.fastgithub.app.ui.openLocal(ctx, loc.path)
                }, filled = true)
                else -> MiniBtn("关联应用", { picking = true }, filled = true)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 51.dp, top = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                "网页",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        try {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/" + item.fullName))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) { vm.toast("没有可用的浏览器") }
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            if (loc == null) {
                Text(
                    "重下",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { vm.downloadLatest(item.fullName) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Text(
                "移除记录",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { vm.removeInstalled(item.fullName) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            if (loc != null && loc.path.isNotBlank()) {
                Text(
                    "删安装包",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { vm.deleteLocalApk(loc.path, pkg) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }

    if (picking) {
        PkgPickerDialog(
            item.fullName,
            onPick = {
                vm.relateInstalled(item.fullName, it)
                picking = false
            },
            onDismiss = { picking = false }
        )
    }
}

@Composable
private fun PkgPickerDialog(repoFull: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    var q by remember { mutableStateOf("") }
    val apps = remember {
        try {
            pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
            ).mapNotNull { it.activityInfo?.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != ctx.packageName }
                .map { it.loadLabel(pm).toString() to it.packageName }
                .sortedBy { it.first.lowercase() }
        } catch (e: Exception) {
            emptyList()
        }
    }
    val list = if (q.isBlank()) apps
    else apps.filter { it.first.contains(q, ignoreCase = true) || it.second.contains(q, ignoreCase = true) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp)
        ) {
            Text(
                "给「" + repoFull.substringAfter('/') + "」关联应用",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "从手机已装的应用里挑一个对上，之后就能直接打开、读版本、跳应用信息",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Field(q, { q = it }, label = "", placeholder = "搜应用名或包名")
            Spacer(Modifier.height(8.dp))
            if (list.isEmpty()) {
                Text("没找到可关联的应用", fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(Modifier.weight(1f)) {
                items(list) { a ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(a.second) }
                            .padding(horizontal = 4.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(a.first, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                a.second,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text("关联", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            TextButton(onClick = onDismiss, contentPadding = PaddingValues(0.dp)) { Text("取消", fontSize = 13.sp) }
        }
    }
}
