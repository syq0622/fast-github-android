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
        MaterialTheme(colorScheme = cs, content = content)
    }
}
