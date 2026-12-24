package com.encox3.manager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AppPalette(
    val key: String,
    val label: String,
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val ink: Color,
    val onInk: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val border: Color,
    val amberTint: Color,
    val amberInk: Color,
    val green: Color = Color(0xFF2D8A56),
    val red: Color = Color(0xFFC84B31),
    val starGold: Color = Color(0xFFD9A353)
)

object AppThemes {
    val Ivory = AppPalette(
        key = "ivory",
        label = "Ivory",
        isDark = false,
        canvas = Color(0xFFF4F4F0),
        surface = Color(0xFFFFFFFF),
        surfaceSoft = Color(0xFFEEECE6),
        ink = Color(0xFF161616),
        onInk = Color(0xFFFFFFFF),
        inkMuted = Color(0xFF8A8983),
        inkSubtle = Color(0xFFB3B1AA),
        border = Color(0xFFE4E2DC),
        amberTint = Color(0xFFF5E9DA),
        amberInk = Color(0xFFB07D42)
    )

    val Alabaster = AppPalette(
        key = "alabaster",
        label = "Alabaster",
        isDark = false,
        canvas = Color(0xFFF8F5EE),
        surface = Color(0xFFFFFDF9),
        surfaceSoft = Color(0xFFEFEAE0),
        ink = Color(0xFF1E1A16),
        onInk = Color(0xFFFFFFFF),
        inkMuted = Color(0xFF8E8477),
        inkSubtle = Color(0xFFB8AFA2),
        border = Color(0xFFE5DDD0),
        amberTint = Color(0xFFF3E3CF),
        amberInk = Color(0xFF9E6A36)
    )

    val Mist = AppPalette(
        key = "mist",
        label = "Mist",
        isDark = false,
        canvas = Color(0xFFEEF2F5),
        surface = Color(0xFFFFFFFF),
        surfaceSoft = Color(0xFFE3E9EE),
        ink = Color(0xFF141A21),
        onInk = Color(0xFFFFFFFF),
        inkMuted = Color(0xFF72808E),
        inkSubtle = Color(0xFFA2AEB9),
        border = Color(0xFFD7E0E7),
        amberTint = Color(0xFFE1ECF6),
        amberInk = Color(0xFF3B658E)
    )

    val Sage = AppPalette(
        key = "sage",
        label = "Sage",
        isDark = false,
        canvas = Color(0xFFEEF3EE),
        surface = Color(0xFFFFFFFF),
        surfaceSoft = Color(0xFFE2EAE2),
        ink = Color(0xFF161E18),
        onInk = Color(0xFFFFFFFF),
        inkMuted = Color(0xFF738376),
        inkSubtle = Color(0xFFA2B0A5),
        border = Color(0xFFD6E0D6),
        amberTint = Color(0xFFE1EFE5),
        amberInk = Color(0xFF356B4E)
    )

    val Blush = AppPalette(
        key = "blush",
        label = "Blush",
        isDark = false,
        canvas = Color(0xFFF5EFEC),
        surface = Color(0xFFFFFFFF),
        surfaceSoft = Color(0xFFECE3DF),
        ink = Color(0xFF201817),
        onInk = Color(0xFFFFFFFF),
        inkMuted = Color(0xFF8E7E7B),
        inkSubtle = Color(0xFFB9ACA9),
        border = Color(0xFFE2D6D1),
        amberTint = Color(0xFFF5E4E0),
        amberInk = Color(0xFF9F5B54)
    )

    val Obsidian = AppPalette(
        key = "obsidian",
        label = "Obsidian",
        isDark = true,
        canvas = Color(0xFF151618),
        surface = Color(0xFF202226),
        surfaceSoft = Color(0xFF2A2D33),
        ink = Color(0xFFF3F2EE),
        onInk = Color(0xFF151618),
        inkMuted = Color(0xFF8E9198),
        inkSubtle = Color(0xFF5C6068),
        border = Color(0xFF30343B),
        amberTint = Color(0xFF2E271E),
        amberInk = Color(0xFFD6A66B)
    )

    val All: List<AppPalette> = listOf(Ivory, Alabaster, Mist, Sage, Blush, Obsidian)

    fun byKey(key: String): AppPalette = All.firstOrNull { it.key == key } ?: Ivory
}

val LocalAppPalette = staticCompositionLocalOf { AppThemes.Ivory }

@Composable
fun EncoX3Theme(
    palette: AppPalette = AppThemes.Ivory,
    content: @Composable () -> Unit
) {
    val scheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.ink,
            onPrimary = palette.onInk,
            secondary = palette.amberInk,
            background = palette.canvas,
            surface = palette.surface,
            onBackground = palette.ink,
            onSurface = palette.ink,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.ink,
            onPrimary = palette.onInk,
            secondary = palette.amberInk,
            background = palette.canvas,
            surface = palette.surface,
            onBackground = palette.ink,
            onSurface = palette.ink,
            outline = palette.border
        )
    }
    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
