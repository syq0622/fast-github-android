package com.fastgithub.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(padding.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String, sub: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
    accent: Color = MaterialTheme.colorScheme.primary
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
    val pressed by inter.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.94f else 1f, tween(90), label = "chipScale")

    Box(
        modifier
            .scale(sc)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, line, RoundedCornerShape(10.dp))
            .clickable(interactionSource = inter, indication = LocalIndication.current) { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(text, fontSize = 12.sp, color = fg, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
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
    trailing: (@Composable () -> Unit)? = null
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
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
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

/** 仓库卡片：整卡可点、按下回弹、收藏按钮带动画 */
@Composable
fun RepoRow(
    repo: Repo,
    desc: String?,
    fav: Boolean,
    installedTag: String?,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onTranslate: () -> Unit
) {
    val inter = remember { MutableInteractionSource() }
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
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.38f), RoundedCornerShape(14.dp))
            .clickable(interactionSource = inter, indication = null) { onClick() }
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
