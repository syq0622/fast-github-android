package com.fastgithub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.launch

@Composable
fun CardBox(
    modifier: Modifier = Modifier,
    padding: Int = 13,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            // 卡片底色 + 极细描边：纯黑屏 / 亮度低的机器上也能看出边界
            .background(MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                RoundedCornerShape(20.dp)
            )
            .padding(padding.dp),
        content = content
    )
}

/** 可折叠卡片：平时只占一行标题，点开才铺开内容 */
@Composable
fun FoldCard(
    title: String,
    sub: String? = null,
    initiallyExpanded: Boolean = false,
    padding: Int = 13,
    content: @Composable ColumnScope.() -> Unit
) {
    var open by remember { mutableStateOf(initiallyExpanded) }
    val rot by androidx.compose.animation.core.animateFloatAsState(
        if (open) 180f else 0f,
        androidx.compose.animation.core.spring(
            dampingRatio = 0.85f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "foldRot"
    )
    CardBox(padding = padding) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { open = !open }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                title,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    sub,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Filled.KeyboardArrowDown,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rot)
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(220)) + fadeIn(tween(170)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(110))
        ) {
            Column(Modifier.padding(top = 10.dp)) { content() }
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    sub: String? = null,
    trailing: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null
) {
    // 短副标（"共 12 个版本"）跟在标题后面；长说明另起一行，
    // 原来长说明和标题挤在同一行，会被压成两行还带着奇怪的缩进
    val inlineSub = sub != null && sub.length <= 14
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .padding(end = 9.dp)
                    .size(width = 2.5.dp, height = 14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
            )
            Text(
                text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (inlineSub) {
                Spacer(Modifier.width(8.dp))
                Text(
                    sub!!,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(Modifier.weight(1f))
            if (trailing != null) trailing()
        }
        if (sub != null && !inlineSub) {
            Spacer(Modifier.height(4.dp))
            Text(
                sub,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 11.5.dp)
            )
        }
    }
}

/** 选项胶囊：无描边，靠底色与字色区分状态 */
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
        if (selected) accent.copy(alpha = 0.15f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        tween(160), label = "chipBg"
    )
    val fg by animateColorAsState(
        if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(160), label = "chipFg"
    )
    val inter = remember { MutableInteractionSource() }
    val pressed by inter.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.95f else 1f, spring(), label = "chipScale")
    Box(
        modifier
            .scale(sc)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(interactionSource = inter, indication = null) { onClick() }
            .padding(
                horizontal = if (dense) 9.dp else 12.dp,
                vertical = if (dense) 4.dp else 7.dp
            )
    ) {
        Text(
            text,
            fontSize = if (dense) 13.sp else 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1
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
    Column(modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        androidx.compose.material3.TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, fontSize = 14.5.sp) },
            singleLine = singleLine,
            minLines = minLines,
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(14.dp),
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
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
fun Badge(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 12.5.sp, color = color)
    }
}

@Composable
fun KV(k: String, v: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(k, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(76.dp))
        Text(v, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 36.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Text(title, fontSize = 14.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (hint.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(hint, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 仓库卡片：整卡可点、按下回弹、收藏按钮带动画；长按加进对比 */
/** 绝对日期换成"今天 / 3 天前"，扫一眼就知道新不新 */
private fun relDate(raw: String): String {
    return try {
        val f = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        f.isLenient = true
        val d = f.parse(raw.trim()) ?: return raw
        val diff = ((System.currentTimeMillis() - d.time) / 86400000L).toInt()
        when {
            diff <= 0 -> "今天"
            diff == 1 -> "昨天"
            diff < 7 -> "$diff 天前"
            diff < 31 -> "${diff / 7} 周前"
            else -> java.text.SimpleDateFormat("MM-dd", java.util.Locale.US).format(d)
        }
    } catch (e: Exception) {
        raw
    }
}

/** 平台小标：来自 release 里真实存在的安装包，不是猜的 */
@Composable
fun PlatTags(plats: Set<com.fastgithub.app.data.Plat>, checked: Boolean) {
    if (!checked) return
    if (plats.isEmpty()) {
        Text(
            "仅源码",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        )
        return
    }
    for (p in plats) {
        val col = when (p) {
            com.fastgithub.app.data.Plat.ANDROID -> Color(0xFF35C77A)
            com.fastgithub.app.data.Plat.WINDOWS -> Color(0xFF4F9DFF)
            com.fastgithub.app.data.Plat.MACOS -> Color(0xFF9AA4B2)
            com.fastgithub.app.data.Plat.LINUX -> Color(0xFFF2A34E)
        }
        Text(
            p.short,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = col,
            modifier = Modifier
                .padding(start = 4.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(col.copy(alpha = 0.15f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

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
    compared: Boolean = false,
    rank: Int = 0,
    translating: Boolean = false,
    /** 列表行上的「像这个」：给了就显示，点了就地弹同类，不用先进详情页 */
    onAlts: (() -> Unit)? = null
) {
    val inter = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val pressed by inter.collectIsPressedAsState()
    val bg by animateColorAsState(
        if (pressed) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.surface,
        tween(120), label = "rowBg"
    )
    val accent = MaterialTheme.colorScheme.primary
    val palette = remember {
        listOf(
            Color(0xFF4F9DFF), Color(0xFF35CBA4), Color(0xFFB07CFF),
            Color(0xFFFF8A5B), Color(0xFFF2C14E), Color(0xFF6ED0E8)
        )
    }
    val c1 = palette[(repo.fullName.hashCode() and 0x7FFFFFFF) % palette.size]
    val text = desc ?: repo.desc

    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .combinedClickable(
                interactionSource = inter,
                indication = null,
                onClick = { onClick() },
                onLongClick = onLongClick?.let {
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        it()
                    }
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (rank > 0) {
            Text(
                if (rank < 10) "0$rank" else "$rank",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = if (rank <= 3) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .width(38.dp)
                    .padding(top = 2.dp)
            )
        } else {
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c1.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    repo.owner.take(1).uppercase(),
                    fontSize = 16.0.sp,
                    fontWeight = FontWeight.Bold,
                    color = c1
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    repo.fullName,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (installedTag != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "已装",
                        fontSize = 12.sp,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                // 以前译完这颗 chip 直接消失，没法看回原文、也没法对照译文对不对。
                // 现在一直在：没有译文显示「译」，有译文显示「原文」，点一下切回去
                if (repo.desc.isNotBlank()) {
                    Text(
                        when {
                            translating -> "译…"
                            desc != null -> "原文"
                            else -> "译"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (translating) accent.copy(alpha = 0.65f) else accent,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = if (translating) 0.07f else 0.13f))
                            .clickable(enabled = !translating) { onTranslate() }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            if (text.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text,
                    fontSize = 14.5.sp,
                    lineHeight = 19.0.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // 这一行以前只有识别完才渲染，同一屏里有的卡片有、有的没有，行高忽高忽低。
            // 现在固定占位：没识别完写「识别安装包…」，识别完没找到可装文件就明说
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    !repo.platsChecked -> Text(
                        "识别安装包…",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    )
                    repo.plats.isEmpty() -> Text(
                        "没有可装文件（源码库）",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    else -> {
                        Text(
                            "能装",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.padding(end = 1.dp)
                        )
                        PlatTags(repo.plats, true)
                    }
                }
                Spacer(Modifier.weight(1f))
                if (repo.updated.isNotBlank()) {
                    Text(
                        relDate(repo.updated),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildString {
                        append("★ ").append(shortNum(repo.stars))
                        if (repo.forks > 0) append("　⑂ ").append(shortNum(repo.forks))
                        if (repo.lang.isNotBlank()) append("　").append(repo.lang)
                    },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // 这里以前还给「没识别完」的行再补一次更新时间：上面那行固定占位已经显示过时间了，
                // 于是同一张卡里时间出现两次，第二次还压在「像这个」上面
                if (onAlts != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "像这个",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .clickable { onAlts() }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(2.dp))
        FavIcon(fav, onFav)
    }
}

/** 分段选择：两三个互斥选项，指示块跟着滑动 */
@Composable
fun Segmented(
    items: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val idx = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    // 项多的时候等分会把最后一个字挤掉（"刚更新"只剩"刚更"），
    // 改成横向滚动、每项按文字宽度自适应，滚到哪项都完整
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScrollCompat(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { (key, label) ->
            val on = key == items[idx].first
            Box(
                Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (on) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                    .clickable { onSelect(key) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    softWrap = false,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(6.dp))
    }
}

/**
 * 主切换：页面级的「一级切换」用这个，不要用 Chip。
 * Chip 是细筛（今日/本周、语言、只看能装），两者长得一样就没有层级，首页看着就是一锅粥。
 * 这里是一个整体容器 + 会滑动的高亮块，一眼能看出「这是切换大板块」。
 */
@Composable
fun MainSwitch(
    items: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val idx = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .padding(3.dp)
    ) {
        val itemW = (maxWidth - 6.dp) / items.size
        val x by animateDpAsState(itemW * idx, animationSpec = tween(220), label = "mainSwitchX")
        // 高亮块：选中项才有实体，没选中的只是字，层次靠这个块撑起来
        Box(
            Modifier
                .offset(x = x)
                .width(itemW)
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
        )
        Row(Modifier.fillMaxWidth()) {
            items.forEach { (key, label) ->
                val on = key == items[idx].first
                Box(
                    Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(key) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 13.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** 设置项：一行一项，左标题右值 */
@Composable
fun SetRow(
    title: String,
    value: String = "",
    onClick: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 2.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 15.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (value.isNotBlank()) {
            Text(
                value,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                "›",
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatPill(icon: String, value: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 9.0.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(3.dp))
        Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Meta(icon: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(3.dp))
        Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        tint = if (fav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
    dragging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val darkBase = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val base = MaterialTheme.colorScheme.surface
    val glassTop = if (darkBase) base.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.94f)
    val glassBottom = if (darkBase) base.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.88f)
    val hairline = if (darkBase) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.95f)
    val sheen = if (darkBase) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.5f)

    // 外层必须显式撑满：放在 AnimatedVisibility 里时，wrap-content 的测量会让
    // fillMaxWidth 失效，整条导航缩成一小截，高光框把「发现」的图标裁掉半边
    Box(
        modifier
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
            // 高光块左右各留 4dp，不再顶到相邻格子/外壳圆角
            val hlW = itemW - 8.dp
            val offset = 9.dp + itemW * shown
            // 液态高光块
            Box(
                Modifier
                    .offset(x = offset, y = 6.dp)
                    .width(hlW)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.12f))
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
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
                            fontSize = 12.sp,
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
            Text("筛选", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (activeCount > 0) {
                Text(
                    "清空",
                    fontSize = 13.sp,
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
                Text("星标", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(30.dp))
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
            fontSize = 13.sp,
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

// ================================================================ 行式入口 / 弹层头 / 小按钮
// 二级、三级功能统一用这三个：入口一行说清楚「是什么、现在什么状态」，点进去才是详情页。

@Composable
fun ThinLine(alpha: Float = 0.5f) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.28f * alpha))
    )
}

/**
 * 通用入口行：左边标题 + 一行说明，右边是当前状态值 + 箭头。
 * 用它替代「一个孤零零的文字链接」——功能存在但用户看不见入口，就是因为以前到处是裸 TextButton。
 */
@Composable
fun NavRow(
    title: String,
    sub: String? = null,
    right: String? = null,
    rightColor: Color? = null,
    danger: Boolean = false,
    divider: Boolean = true,
    enabled: Boolean = true,
    /** 这一行是不是「跳到下一页」。开关类的行动作（加入对比、清缓存）不该画箭头，
     *  画了就等于告诉用户「点进去还有一页」，结果只是在原地切状态 */
    chevron: Boolean = true,
    onClick: () -> Unit
) {
    if (divider) ThinLine()
    val tint = when {
        danger -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 12.dp)
    ) {
        // 第一行：标题 + 右侧当前值 + 箭头；说明独占下面一行，
        // 不再和右侧值抢同一行的宽度（原来会被挤成「…会被自 / 动跳过」）
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.weight(1f)
            )
            if (!right.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    right,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    color = rightColor
                        ?: MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.4f)
                )
            }
            if (chevron) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Filled.KeyboardArrowRight,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        if (!sub.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                sub,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.4f)
            )
        }
    }
}

/** 列表底部的「加载更多」：整宽一条，比中间一颗小胶囊更像成品软件 */
@Composable
fun LoadMoreBar(
    text: String = "加载更多",
    loading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val inter = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .clickable(
                enabled = enabled && !loading,
                interactionSource = inter,
                indication = androidx.compose.material.ripple.rememberRipple(
                    color = MaterialTheme.colorScheme.primary
                )
            ) { onClick() }
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                androidx.compose.material3.CircularProgressIndicator(
                    Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                if (loading) "正在加载…" else text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.5f)
            )
        }
    }
}

/** 弹层统一头部：拖柄 + 标题 + 说明 + 关闭，替代每个弹层各写一套 */
@Composable
fun SheetHead(title: String, sub: String? = null, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 10.dp)
                .size(width = 34.dp, height = 4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                if (!sub.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Close, "关闭",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** 小按钮：行内操作用，别再用 TextButton 裸字 */
@Composable
fun MiniBtn(
    text: String,
    onClick: () -> Unit,
    filled: Boolean = false,
    danger: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val accent = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val usable = enabled && !loading
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        filled -> accent
        else -> accent.copy(alpha = 0.13f)
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        filled -> MaterialTheme.colorScheme.onPrimary
        else -> accent
    }
    val inter = remember { MutableInteractionSource() }
    val pressed by inter.collectIsPressedAsState()
    val sc by animateFloatAsState(
        if (pressed && usable) 0.96f else 1f,
        androidx.compose.animation.core.spring(
            dampingRatio = 0.9f,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "miniBtnScale"
    )
    Box(
        Modifier
            .heightIn(min = 38.dp)
            .scale(sc)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(
                enabled = usable,
                interactionSource = inter,
                indication = androidx.compose.material.ripple.rememberRipple(color = accent)
            ) { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                androidx.compose.material3.CircularProgressIndicator(
                    Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = fg
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ---------------------------------------------------------------- 筛选整页

/** 筛选做成整页：从左滑进来的下一级页面，而不是盖在列表上的一块浮层 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FilterScreen(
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
    onClose: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 18.dp)
            .padding(top = 26.dp)
    ) {
        PageHead(
            "筛选",
            if (activeCount == 0) "选中即时生效，返回就能看到结果" else "已选 $activeCount 项，返回看结果"
        ) { onClose() }
        Spacer(Modifier.height(18.dp))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            FilterCard("平台") {
                for (o in platforms) Chip(o, o == platform, { onPlatform(o) })
            }
            Spacer(Modifier.height(16.dp))
            FilterCard("分类") {
                for (o in categories) Chip(o, o == category, { onCategory(o) })
            }
            Spacer(Modifier.height(16.dp))
            FilterCard("语言") {
                for (o in langOptions) Chip(o, o == lang, { onLang(o) })
            }
            if (starOptions != null) {
                Spacer(Modifier.height(16.dp))
                FilterCard("星标") {
                    for ((v, label) in starOptions) Chip(label, v == minStars, { onStars(v) })
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        Row(
            Modifier.padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onClear() },
                enabled = activeCount > 0,
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.weight(1f)
            ) { Text("清空条件", fontSize = 15.sp) }
            Button(
                onClick = { onClose() },
                shape = RoundedCornerShape(11.dp),
                modifier = Modifier.weight(1.4f)
            ) { Text("完成", fontSize = 15.sp) }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FilterCard(label: String, content: @Composable () -> Unit) {
    PageGroupTitle(label)
    CardBox(padding = 14) {
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) { content() }
    }
}


// ---------------------------------------------------------------- 二级页统一骨架

/**
 * 二级页统一头：大标题 + 一句说明 + 右上圆形关闭。
 * 尺寸、留白都固定在这里，所有下一级页面长得一样，不再每页各写一套。
 */
@Composable
fun PageHead(title: String, sub: String? = null, back: Boolean = false, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.height(5.dp))
                Text(
                    sub,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            // 二级页给返回箭头，顶层页给 ×：以前全是 ×，用户点进去以为要整页退出
            Icon(
                if (back) Icons.Filled.ArrowBack else Icons.Filled.Close,
                if (back) "上一级" else "关闭",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(if (back) 19.dp else 17.dp)
            )
        }
    }
}

/** 分组小标题：二级页里把内容分段的唯一方式 */
@Composable
fun PageGroupTitle(text: String, trailing: String? = null) {
    Row(
        Modifier.padding(start = 2.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!trailing.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                trailing,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

/** 底部提示：二级页里说明「这页不影响什么」之类的一句话 */
@Composable
fun PageFootnote(text: String) {
    Text(
        text,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = 3.dp, top = 14.dp)
    )
}

/** 主页面页头：五个 Tab 共用，和二级页 PageHead 同源，只是不带关闭 */
@Composable
fun TabHead(
    title: String,
    sub: String? = null,
    modifier: Modifier = Modifier.padding(bottom = 10.dp),
    trailing: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    sub,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** 启动页：冷启动到首帧之间给一块品牌画面，别让眼睛接白屏 */
@Composable
fun SplashView(settled: Boolean = false) {
    val appear = remember { Animatable(if (settled) 1f else 0f) }
    val lift = remember { Animatable(if (settled) 1f else 0.88f) }
    val bar = remember { Animatable(if (settled) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (settled) return@LaunchedEffect
        // 三条动画在 620ms 内全部收敛，和 MainActivity 里 780ms 关闭启动页对齐
        launch { appear.animateTo(1f, tween(300)) }
        launch { bar.animateTo(1f, tween(620, easing = androidx.compose.animation.core.LinearEasing)) }
        lift.animateTo(1f, tween(480, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        // 图标后面一层很淡的径向光，别让整屏死黑
        Box(
            Modifier
                .size(300.dp)
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.13f), Color.Transparent)
                    )
                )
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .graphicsLayer(
                        alpha = appear.value,
                        scaleX = lift.value,
                        scaleY = lift.value
                    )
                    .size(86.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent, accent.copy(alpha = 0.55f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "极速 GitHub",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = appear.value)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "搜索 · 榜单 · 多通道下载",
                fontSize = 13.sp,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = appear.value * 0.9f)
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp)
                .width(72.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(bar.value)
                    .background(accent)
            )
        }
    }
}
