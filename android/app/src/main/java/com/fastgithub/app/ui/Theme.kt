package com.fastgithub.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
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
    val DarkBg = Color(0xFF0E1316)
    val DarkSurface = Color(0xFF151C20)
    val DarkSurface2 = Color(0xFF1D272C)
    val DarkLine = Color(0xFF26333A)
    val DarkText = Color(0xFFE7EEF2)
    val DarkDim = Color(0xFF8C9BA5)

    val LightBg = Color(0xFFF5F8F9)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurface2 = Color(0xFFEDF2F4)
    val LightLine = Color(0xFFE1E8EB)
    val LightText = Color(0xFF0F181D)
    val LightDim = Color(0xFF5C6C76)

    fun accent(name: String): Color = when (name) {
        "blue" -> Color(0xFF3B82F6)
        "purple" -> Color(0xFFA855F7)
        else -> Color(0xFF18C4A6)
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
        headlineSmall = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, lineHeight = 27.sp),
        titleLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, lineHeight = 20.sp),
        bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp, lineHeight = 17.sp),
        labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp, lineHeight = 13.sp),
        labelMedium = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.sp, lineHeight = 15.sp)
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
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.10f),
                            accent.copy(alpha = 0.03f),
                            Color.Transparent
                        )
                    )
                )
        )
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
    val a = Pal.accent(accent)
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
            error = Pal.Bad
        )
    }

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * fontScale)
    ) {
        MaterialTheme(colorScheme = cs, typography = appTypography(), content = content)
    }
}
