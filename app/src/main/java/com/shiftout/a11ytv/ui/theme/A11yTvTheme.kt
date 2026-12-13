package com.shiftout.a11ytv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.shiftout.a11ytv.data.LauncherSettings

val LocalLauncherSettings = staticCompositionLocalOf { LauncherSettings() }

@Composable
fun A11yTvTheme(settings: LauncherSettings, content: @Composable () -> Unit) {
    val p = settings.palette
    val colorScheme = if (p.isDark) {
        darkColorScheme(
            primary = p.focusRing,
            background = p.background,
            onBackground = p.onTile,
            surface = p.tile,
            onSurface = p.onTile,
        )
    } else {
        lightColorScheme(
            primary = p.focusRing,
            background = p.background,
            onBackground = p.onTile,
            surface = p.tile,
            onSurface = p.onTile,
        )
    }
    CompositionLocalProvider(LocalLauncherSettings provides settings) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
