package com.fastgithub.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

object Pal {
    val DarkBg = Color(0xFF090E11)
    val DarkSurface = Color(0xFF1A2429)
    val DarkSurface2 = Color(0xFF28353B)
    val DarkLine = Color(0xFF3A4C55)
    val DarkText = Color(0xFFF2F7FA)
    val DarkDim = Color(0xFFCFDBE2)

    val LightBg = Color(0xFFF5F8F9)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurface2 = Color(0xFFEDF2F4)
    val LightLine = Color(0xFFE1E8EB)
    val LightText = Color(0xFF0F181D)
    val LightDim = Color(0xFF3C4C54)

    /**
     * 主色。浅色主题不能用同一个亮青绿：白底上 18C4A6 的对比度只有 2.1:1，
     * 按钮字、链接、选中的胶囊全都发虚。浅色换一档更深的同色相，白底 4.6:1 以上。
     */
    fun accent(name: String, dark: Boolean = true): Color = when (name) {
        "blue" -> if (dark) Color(0xFF3B82F6) else Color(0xFF1D4ED8)
        "purple" -> if (dark) Color(0xFFA855F7) else Color(0xFF6D28D9)
        else -> if (dark) Color(0xFF18C4A6) else Color(0xFF076A59)
    }

    val Warn = Color(0xFFE0A63A)
    val Bad = Color(0xFFE05B5B)
}

/**
 * 排版：字号、字重、字距统一在一处，避免每屏各写各的。
 * 大标题收紧字距、正文放宽行高——这是“像成品”和“像网页”的主要差别。
 */
private fun appTypography(): Typography {
    val base = Typography()
    return base.copy(
        displaySmall = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, lineHeight = 32.sp),
        headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, lineHeight = 28.sp),
        titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, lineHeight = 26.sp),
        titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, lineHeight = 23.sp),
        bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp, lineHeight = 21.sp),
        bodySmall = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp, lineHeight = 18.sp),
        labelSmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp, lineHeight = 15.sp),
        labelMedium = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp, lineHeight = 16.sp)
    )
}

/** 页面底色：极淡的竖向渐变 + 顶部一团主色光晕，替代纯平底色 */
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to bg,
                    0.35f to bg,
                    1f to bg
                )
            )
    ) {
        content()
    }
}

/** 动效节奏：统一用弹簧，别每处各写一个 tween 时长 */
object Motion {
    fun <T> soft() = spring<T>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
    fun <T> snappy() = spring<T>(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
}

@Composable
fun FastGitHubTheme(
    theme: String,
    accent: String,
    fontScale: Float,
    content: @Composable () -> Unit
) {
    val dark = when (theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val a = Pal.accent(accent, dark)
    val cs = if (dark) {
        darkColorScheme(
            primary = a,
            onPrimary = Color(0xFF04120F),
            secondary = a,
            background = Pal.DarkBg,
            onBackground = Pal.DarkText,
            surface = Pal.DarkSurface,
            onSurface = Pal.DarkText,
            surfaceVariant = Pal.DarkSurface2,
            onSurfaceVariant = Pal.DarkDim,
            outline = Pal.DarkLine,
            error = Pal.Bad
        )
    } else {
        lightColorScheme(
            primary = a,
            onPrimary = Color.White,
            secondary = a,
            background = Pal.LightBg,
            onBackground = Pal.LightText,
            surface = Pal.LightSurface,
            onSurface = Pal.LightText,
            surfaceVariant = Pal.LightSurface2,
            onSurfaceVariant = Pal.LightDim,
            outline = Pal.LightLine,
            // 浅色下 E05B5B 在白底只有 3.4:1，连带 danger 按钮的描边字都是虚的
            error = Color(0xFFB3261E)
        )
    }

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * fontScale)
    ) {
        MaterialTheme(colorScheme = cs, typography = appTypography()) {
            // 关键：不设 LocalContentColor 的话，所有没显式写 color 的 Text 都会是纯黑
            CompositionLocalProvider(
                LocalContentColor provides cs.onSurface,
                LocalTextStyle provides appTypography().bodyMedium
            ) {
                content()
            }
        }
    }
}
