package com.fastgithub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import com.fastgithub.app.data.Repo
import com.fastgithub.app.data.shortNum

@Composable
fun CardBox(
    modifier: Modifier = Modifier,
    padding: Int = 14,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            // 极淡的竖向渐变代替纯色，卡片在深色底上才有“面”的感觉
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                    )
                ),
                RoundedCornerShape(16.dp)
            )
            .padding(padding.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String, sub: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // 小色条：标题有锚点，扫读时不需要逐字读
        Box(
            Modifier
                .padding(end = 8.dp)
                .size(width = 3.dp, height = 13.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
        )
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
        if (sub != null) {
            Spacer(Modifier.width(8.dp))
            Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 选项胶囊：选中态颜色渐变过渡，按下有缩放反馈 */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    dense: Boolean = false
) {
    val bg by animateColorAsState(
        if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
        tween(180), label = "chipBg"
    )
    val line by animateColorAsState(
        if (selected) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
        tween(180), label = "chipLine"
    )
    val fg by animateColorAsState(
        if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(180), label = "chipFg"
    )
    val inter = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressed by inter.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.94f else 1f, tween(90), label = "chipScale")

    Box(
        modifier
            .scale(sc)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, line, RoundedCornerShape(10.dp))
            .clickable(interactionSource = inter, indication = LocalIndication.current) { onClick() }
            .padding(
                horizontal = if (dense) 9.dp else 11.dp,
                vertical = if (dense) 4.dp else 6.dp
            )
    ) {
        Text(
            text,
            fontSize = if (dense) 11.sp else 12.sp,
            color = fg,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun ChipRow(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScrollCompat(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        for (i in items) Chip(i, i == selected, { onSelect(i) })
    }
}

/** 密排版，筛选浮层里用 */
@Composable
fun DenseChipRow(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScrollCompat(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        for (i in items) Chip(i, i == selected, { onSelect(i) }, dense = true)
    }
}

/** 横向滚动，避免每个页面都写一遍 rememberScrollState */
@Composable
fun Modifier.horizontalScrollCompat(): Modifier {
    val state = rememberScrollState()
    return this.horizontalScroll(state)
}

@Composable
fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    numeric: Boolean = false,
    minLines: Int = 1,
    trailing: (@Composable () -> Unit)? = null,
    imeAction: androidx.compose.ui.text.input.ImeAction = androidx.compose.ui.text.input.ImeAction.Done,
    onImeAction: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, fontSize = 13.sp) },
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
            imeAction = imeAction
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
            onSearch = { onImeAction?.invoke() },
            onDone = { onImeAction?.invoke() },
            onGo = { onImeAction?.invoke() }
        ),
        trailingIcon = trailing,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

@Composable
fun Badge(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 10.sp, color = color)
    }
}

@Composable
fun KV(k: String, v: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(k, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(76.dp))
        Text(v, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 空状态：图标圆底 + 主副文案，比一行灰字有交代 */
@Composable
fun EmptyState(title: String, hint: String = "") {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Search,
                null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(title, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (hint.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(hint, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
        }
    }
}

/** 仓库卡片：整卡可点、按下回弹、收藏按钮带动画；长按加进对比 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RepoRow(
    repo: Repo,
    desc: String?,
    fav: Boolean,
    installedTag: String?,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onTranslate: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    compared: Boolean = false
) {
    val inter = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressed by inter.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.985f else 1f, tween(110), label = "cardScale")
    val bg by animateColorAsState(
        if (pressed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surface,
        tween(110), label = "cardBg"
    )
    val accent = MaterialTheme.colorScheme.primary

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .scale(sc)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(
                if (compared) 1.5.dp else 1.dp,
                if (compared) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
                RoundedCornerShape(14.dp)
            )
            .combinedClickable(
                interactionSource = inter,
                indication = null,
                onClick = { onClick() },
                onLongClick = onLongClick?.let {
                    {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        it()
                    }
                }
            )
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 首字母头像，给列表一个视觉锚点
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.28f),
                                accent.copy(alpha = 0.10f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    repo.owner.take(1).uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    repo.fullName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (repo.lang.isNotBlank()) {
                    Text(repo.lang, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FavIcon(fav, onFav)
        }

        val text = desc ?: repo.desc
        if (text.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (desc == null && repo.desc.isNotBlank()) {
                Text(
                    "点这里译成中文",
                    fontSize = 11.sp,
                    color = accent.copy(alpha = 0.9f),
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onTranslate() }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Meta("★", shortNum(repo.stars))
            if (repo.forks > 0) {
                Spacer(Modifier.width(12.dp))
                Meta("⑂", shortNum(repo.forks))
            }
            Spacer(Modifier.weight(1f))
            if (installedTag != null) Badge("已装 $installedTag")
            else if (repo.updated.isNotBlank()) {
                Text(repo.updated, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun Meta(icon: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        Spacer(Modifier.width(3.dp))
        Text(value, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FavIcon(fav: Boolean, onFav: () -> Unit) {
    val inter = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressed by inter.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.8f else 1f, tween(90), label = "favScale")
    Icon(
        imageVector = if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        contentDescription = "收藏",
        tint = if (fav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier
            .size(24.dp)
            .scale(sc)
            .clickable(interactionSource = inter, indication = null) { onFav() }
            .padding(4.dp)
    )
}

/** 骨架屏：首屏搜索还没结果时铺几条呼吸占位，避免白屏跳动 */
@Composable
fun SkeletonList(count: Int = 6) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val a by t.animateFloat(
        0.22f, 0.55f,
        infiniteRepeatable(tween(820), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )
    val bar = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = a * 0.35f)
    Column(Modifier.padding(horizontal = 14.dp)) {
        repeat(count) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(bar)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .height(11.dp)
                            .fillMaxWidth(0.45f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(bar)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .height(9.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(bar.copy(alpha = bar.alpha * 0.7f))
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .height(9.dp)
                        .fillMaxWidth(0.7f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bar.copy(alpha = bar.alpha * 0.7f))
                )
            }
        }
    }
}

@Composable
fun VerticalScrollColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()), content = content
    )
}

// ---------------------------------------------------------------- 液态玻璃导航

data class NavItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

/** 浮动胶囊导航：半透明玻璃底 + 高光边，选中块用弹簧滑动，像一滴液体在管里走 */
@Composable
fun LiquidNavBar(
    items: List<NavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    position: Float = selected.toFloat(),
    dragging: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.primary
    val darkBase = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val base = MaterialTheme.colorScheme.surface
    val glassTop = if (darkBase) base.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.94f)
    val glassBottom = if (darkBase) base.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.88f)
    val hairline = if (darkBase) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.95f)
    val sheen = if (darkBase) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.5f)

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(60.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(30.dp),
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.32f)
            )
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
            .background(
                Brush.verticalGradient(
                    0f to sheen,
                    0.45f to Color.Transparent,
                    1f to Color.Transparent
                )
            )
            .border(1.dp, hairline, RoundedCornerShape(30.dp))
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val inner = maxWidth - 10.dp
            val itemW = inner / items.size
            val haptic = LocalHapticFeedback.current
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val padPx = with(density) { 5.dp.toPx() }
            val itemPx = (widthPx - padPx * 2) / items.size
            var dragValue by remember { mutableStateOf<Float?>(null) }
            var lastTick by remember { mutableStateOf(selected) }

            // 按住导航条拖动：高光跟着手指走，抬手吸附到最近的格子
            val dragMod = Modifier.pointerInput(items.size, widthPx) {
                fun posToValue(x: Float): Float =
                    ((x - padPx) / itemPx).coerceIn(0f, (items.size - 1).toFloat())

                detectDragGestures(
                    onDragStart = { o -> dragValue = posToValue(o.x) },
                    onDrag = { change, _ ->
                        change.consume()
                        val v = posToValue(change.position.x)
                        dragValue = v
                        val near = v.roundToInt()
                        if (near != lastTick) {
                            lastTick = near
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        val target = dragValue?.roundToInt()
                        dragValue = null
                        if (target != null && target != selected) onSelect(target)
                    },
                    onDragCancel = { dragValue = null }
                )
            }

            // 拖动时高光直接跟手，松手后用弹簧吸到最近的格子
            val anim = remember { Animatable(selected.toFloat()) }
            LaunchedEffect(dragging) {
                if (!dragging) {
                    anim.animateTo(
                        selected.toFloat(),
                        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
            LaunchedEffect(dragging, position) {
                if (dragging) anim.snapTo(position)
            }
            val shown = dragValue ?: anim.value
            val offset = 5.dp + itemW * shown
            // 液态高光块
            Box(
                Modifier
                    .offset(x = offset, y = 5.dp)
                    .width(itemW)
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.12f))
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(25.dp))
            )
            Row(Modifier.fillMaxSize().then(dragMod)) {
                items.forEachIndexed { i, item ->
                    val on = i == selected
                    val tint by animateColorAsState(
                        if (on) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        tween(200), label = "navTint"
                    )
                    val scale by animateFloatAsState(
                        if (on) 1.12f else 1f,
                        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
                        label = "navScale"
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            item.icon,
                            item.label,
                            tint = tint,
                            modifier = Modifier
                                .size(21.dp)
                                .scale(scale)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.label,
                            fontSize = 9.5.sp,
                            color = tint,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 筛选浮层

/** 紧凑筛选面板：叠在列表上方，不占列表高度；玻璃底、密排胶囊 */
@Composable
fun FilterPanel(
    platforms: List<String>,
    platform: String,
    onPlatform: (String) -> Unit,
    categories: List<String>,
    category: String,
    onCategory: (String) -> Unit,
    langOptions: List<String>,
    lang: String,
    onLang: (String) -> Unit,
    starOptions: List<Pair<Int, String>>?,
    minStars: Int,
    onStars: (Int) -> Unit,
    activeCount: Int,
    onClear: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkBase = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glass = if (darkBase) MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
    else Color.White.copy(alpha = 0.97f)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(18.dp))
            .background(glass)
            .border(
                1.dp,
                if (darkBase) Color.White.copy(alpha = 0.13f) else Color.White,
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("筛选", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (activeCount > 0) {
                Text(
                    "清空",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onClear() }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Icon(
                Icons.Filled.Close,
                "收起",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onClose() }
            )
        }
        Spacer(Modifier.height(7.dp))
        FilterLine("平台", platforms, platform, onPlatform)
        Spacer(Modifier.height(6.dp))
        FilterLine("分类", categories, category, onCategory)
        Spacer(Modifier.height(6.dp))
        FilterLine("语言", langOptions, lang, onLang)
        if (starOptions != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("星标", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(30.dp))
                Row(
                    Modifier
                        .weight(1f)
                        .horizontalScrollCompat(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    for ((v, label) in starOptions) {
                        Chip(label, v == minStars, { onStars(v) }, dense = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterLine(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(30.dp)
        )
        Row(
            Modifier
                .weight(1f)
                .horizontalScrollCompat(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (o in options) Chip(o, o == selected, { onSelect(o) }, dense = true)
        }
    }
}
