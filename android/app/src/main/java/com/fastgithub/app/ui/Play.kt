package com.fastgithub.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fastgithub.app.AppVm
import com.fastgithub.app.UiState
import com.fastgithub.app.data.Blind
import com.fastgithub.app.data.Repo
import com.fastgithub.app.data.Topics

// ================================================================ 盲盒发现

/**
 * 盲盒：三档心态 + 可锁用途 + 一句许愿。
 *
 * 抽到的不是「随机仓库」，而是「用途下的真实搜索结果里随机取一条」，
 * 所以卡片下面那句 why 说的是可验证的事实（星标 / 最近推送 / 有没有安装包），
 * 而不是「为你精选」这种空话。
 */
@Composable
fun BoxScreen(vm: AppVm, st: UiState, embedded: Boolean = false) {
    val shown = st.boxRepo
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
    ) {
        if (!embedded) {
            item {
                TabHead(
                    "盲盒发现",
                    "摇之前先说想要什么心态 · 抽中过的会避开，池子空了才允许重复",
                    Modifier.padding(top = 14.dp, bottom = 10.dp)
                )
            }
        }

        // ---- 档位
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Blind.tiers.forEach { t ->
                    Chip(t.title, st.boxTier == t.id, { vm.setBoxTier(t.id) })
                }
            }
            val cur = Blind.tiers.firstOrNull { it.id == st.boxTier }
            if (cur != null) {
                Text(
                    cur.sub,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // ---- 锁用途（体检式：再点一次解锁）
        item {
            Text(
                "锁个用途",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Chip("全部用途", st.boxCat.isBlank(), { vm.setBoxCat("") }, dense = true)
                Topics.all.forEach { tp ->
                    Chip(tp.title, st.boxCat == tp.id, { vm.setBoxCat(tp.id) }, dense = true)
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // ---- 许愿
        item {
            CardBox(Modifier.padding(bottom = 12.dp)) {
                Field(
                    value = st.boxWish,
                    onValueChange = { vm.setBoxWish(it) },
                    label = "许愿（可以不填）",
                    placeholder = "一句人话，比如 录屏 / 电子书 / 离线地图",
                    imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                    onImeAction = { vm.drawBox() }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (st.boxWish.isBlank())
                        "空着就按用途抽；填了就把这句拼进真实搜索语句，抽到的仍然是能查来源的仓库"
                    else {
                        val kw = Blind.wishKeywords(st.boxWish)
                        if (kw != null) "会按「$kw」去 GitHub 搜真实仓库"
                        else "这句话没进词表，直接原样当关键词搜"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ---- 摇一摇
        item {
            val shake by animateFloatAsState(
                if (st.boxLoading) 0.97f else 1f, tween(180), label = "boxScale"
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .scale(shake)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (st.boxLoading) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.primary
                    )
                    .clickable(enabled = !st.boxLoading) { vm.drawBox() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    when {
                        st.boxLoading -> "正在摇…"
                        st.boxDrawn == 0 -> "摇一摇"
                        else -> "再摇一次"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        // ---- 结果
        item {
            when {
                st.boxLoading -> CardBox {
                    Text(
                        "正在这个档位的真实搜索结果里挑一个…",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }

                st.boxErr != null -> CardBox {
                    Text(
                        "这一抽没成",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        st.boxErr ?: "",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                shown != null -> CardBox {
                    Text(
                        "第 " + st.boxDrawn + " 次开箱",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    RepoRow(
                        repo = shown,
                        desc = st.descZh[shown.key],
                        fav = st.favs.any { it.equals(shown.fullName, true) },
                        installedTag = st.installed
                            .firstOrNull { it.fullName.equals(shown.fullName, true) }?.tag,
                        onClick = { vm.openDetail(shown) },
                        onFav = { vm.toggleFav(shown) },
                        onTranslate = { vm.toggleDesc(shown) },
                        onAlts = { vm.altsOf(shown) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f))
                            .padding(horizontal = 11.dp, vertical = 9.dp)
                    ) {
                        Text(
                            st.boxWhy,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniBtn("看详情", { vm.openDetail(shown) }, filled = true)
                        MiniBtn("同用途擂台", { vm.openArena(st.boxCat, "") })
                        MiniBtn("下载最新版", { vm.downloadLatest(shown.fullName) })
                    }
                }

                else -> CardBox {
                    Text(
                        "先选个档位，再摇一次",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "稳妥 = 星标高还活着；猎奇 = 星标一般但 README 用心；冷门 = 不到 500 星但还在维护",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        item {
            Text(
                "抽到的每一个都能在 GitHub 上查到来源：查询语句就是「用途 + 星标区间 + 最近推送」，不掺人工编的数据",
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 18.dp)
            )
        }
    }
}

// ================================================================ 仓库猜谜

/**
 * 猜谜：给一段真实仓库简介，从三个真实仓库里选它。
 * 题库就是当前榜单/搜索结果；没有就现拉一页热门。答错不掉星，只清连击。
 */
@Composable
fun QuizScreen(vm: AppVm, st: UiState, embedded: Boolean = false) {
    val ans = st.quizRepo

    // 没题：只给一块「开一题」，答题区不铺垫空卡片
    if (ans == null) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
        ) {
            if (!embedded) {
                item {
                    TabHead(
                        "仓库猜谜",
                        "按真实仓库的简介猜它是谁 · 连击是这轮记住的最长记录",
                        Modifier.padding(top = 14.dp, bottom = 10.dp)
                    )
                }
            }
            item { StreakBar(st) }
            item {
                CardBox {
                    Text(
                        if (st.quizLoading) "正在出题…" else "还没出题",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        st.quizErr ?: "题面来自真实仓库的简介，三个选项也都是真实仓库，乱猜也能学到东西",
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    MiniBtn("开一题", { vm.startQuiz() }, filled = true, loading = st.quizLoading)
                }
                Spacer(Modifier.height(18.dp))
            }
        }
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
    ) {
        if (!embedded) {
            item {
                TabHead(
                    "仓库猜谜",
                    "按真实仓库的简介猜它是谁 · 连击是这轮记住的最长记录",
                    Modifier.padding(top = 14.dp, bottom = 10.dp)
                )
            }
        }
        item { StreakBar(st) }
        item {
            CardBox {
                Text("这段简介说的是谁？", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text(
                    ans.desc.ifBlank { "（这个仓库没写简介，看语言和星标猜猜）" },
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tag(ans.lang.ifBlank { "—" })
                    Tag("★" + starsText(ans.stars))
                    Tag(ans.updated.take(10).ifBlank { "更新未知" })
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        items(st.quizOpts.size) { i ->
            val r = st.quizOpts[i]
            val picked = st.quizPicked.equals(r.fullName, true)
            val isAnswer = r.fullName.equals(ans.fullName, true)
            val answered = st.quizRight != null
            val bg = when {
                !answered -> MaterialTheme.colorScheme.surface
                isAnswer -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                picked -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                else -> MaterialTheme.colorScheme.surface
            }
            val fg = when {
                !answered -> MaterialTheme.colorScheme.onSurface
                isAnswer -> MaterialTheme.colorScheme.primary
                picked -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(
                        1.dp,
                        if (answered && (isAnswer || picked)) fg.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = !answered) { vm.answerQuiz(r.fullName) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    r.owner + " / " + r.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "★" + starsText(r.stars) + " · " + r.lang.ifBlank { "—" },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            if (st.quizRight != null) {
                CardBox(Modifier.padding(top = 2.dp)) {
                    Text(
                        if (st.quizRight == true) "对了，连击 " + st.quizStreak
                        else "答错了 · 连击清零",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (st.quizRight == true) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        ans.fullName + " · ★" + starsText(ans.stars) +
                                (if (ans.desc.isNotBlank()) "\n" + ans.desc else ""),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniBtn("看这个仓库", { vm.openDetail(ans) })
                        MiniBtn("下一题", { vm.startQuiz() }, filled = true)
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniBtn("跳过这题", { vm.startQuiz() })
                    MiniBtn("看它是谁", { vm.answerQuiz("") })
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun StreakBar(st: UiState) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "连击 " + st.quizStreak,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "最长 " + st.quizBest,
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(1f))
        if (st.quizStreak > 0 && st.quizStreak >= st.quizBest) {
            Text("正在刷新记录", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Tag(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun starsText(n: Int): String = when {
    n >= 10000 -> String.format("%.1fk", n / 1000f)
    n >= 1000 -> String.format("%.1fk", n / 1000f)
    else -> n.toString()
}

// ================================================================ 同用途擂台

/**
 * 擂台：同一用途下抓 6 个真实仓库摆一张表，重点是「同用途」而不是「同星标」，
 * 所以能直接看出谁还在维护、谁能装、谁已经死了。
 */
@Composable
fun ArenaSheet(vm: AppVm, st: UiState) {
    androidx.activity.compose.BackHandler { vm.closeArena() }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 18.dp, top = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { vm.closeArena() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.ArrowBack,
                    "返回",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "同用途擂台",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    st.arenaTitle + " · 按星标排，同一用途下的真实仓库",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp)
        ) {
            if (st.arenaLoading) {
                item {
                    CardBox {
                        Text("正在把这个用途下的仓库拉出来…", fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                }
            }
            if (st.arenaErr != null) {
                item {
                    CardBox(Modifier.padding(top = 10.dp)) {
                        Text(st.arenaErr, fontSize = 12.5.sp, lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (st.arena.isNotEmpty()) {
                item {
                    CardBox(Modifier.padding(bottom = 12.dp)) {
                        Text(
                            "怎么读这张表",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "星标 = 有多少人认；更新 = 最后一次推送；安装包 = 这个仓库自己带的可装文件。\n" +
                                    "星标高但更新停在两年前的，通常是「老牌但没人管了」，别当首选。",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(st.arena.size) { i ->
                    val r = st.arena[i]
                    ArenaRow(vm, r, i + 1)
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { vm.downloadArenaAll() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "一键把 " + st.arena.size + " 个的最新版排队下载",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ArenaRow(vm: AppVm, r: Repo, rank: Int) {
    val plats = r.plats
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 9.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (rank == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    rank.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (rank == 1) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    r.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    r.owner + " · " + r.lang.ifBlank { "—" },
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "★" + starsText(r.stars),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    r.updated.take(10).ifBlank { "未知" },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    plats.isNotEmpty() -> plats.joinToString(" / ") { it.full } + " 可装"
                    r.platsChecked -> "没有安装包"
                    else -> "还没认安装包"
                },
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            MiniBtn("详情", { vm.openDetail(r) })
            Spacer(Modifier.width(6.dp))
            MiniBtn("下最新版", { vm.downloadLatest(r.fullName) }, filled = true)
        }
    }
}
