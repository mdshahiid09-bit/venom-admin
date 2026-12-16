package com.venomai.admin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.venomai.admin.data.AdminAccentTheme

data class VenomCommandColors(
    val bgObsidian: Color = Color(0xFF050814),
    val cardSurface: Color = Color(0xFF0C1224),
    val miniCardSurface: Color = Color(0xFF111A33),
    val borderSubtle: Color = Color(0xFF1F2D4D),
    val textPrimary: Color = Color(0xFFF3F6FF),
    val textSecondary: Color = Color(0xFF9EB0D1),
    val accent: Color = Color(0xFF00E5FF),
    val accentSoft: Color = Color(0x2600E5FF),
    val danger: Color = Color(0xFFFF4D6D),
    val success: Color = Color(0xFF00E676),
    val warning: Color = Color(0xFFFFB300)
)

val LocalVcColors = staticCompositionLocalOf { VenomCommandColors() }

fun accentForTheme(theme: AdminAccentTheme): Pair<Color, Color> = when (theme) {
    AdminAccentTheme.OBSIDIAN_CYAN -> Color(0xFF00E5FF) to Color(0x2400E5FF)
    AdminAccentTheme.CYBER_PURPLE -> Color(0xFFB366FF) to Color(0x24B366FF)
    AdminAccentTheme.EMERALD_MATRIX -> Color(0xFF00E676) to Color(0x2400E676)
    AdminAccentTheme.STEALTH_GOLD -> Color(0xFFFFC107) to Color(0x24FFC107)
}

@Composable
fun VenomCommandTheme(
    accentTheme: AdminAccentTheme,
    content: @Composable () -> Unit
) {
    val (accent, accentSoft) = accentForTheme(accentTheme)
    val vcColors = VenomCommandColors(accent = accent, accentSoft = accentSoft)
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF04101B),
        background = vcColors.bgObsidian,
        onBackground = vcColors.textPrimary,
        surface = vcColors.cardSurface,
        onSurface = vcColors.textPrimary,
        surfaceVariant = vcColors.miniCardSurface,
        onSurfaceVariant = vcColors.textSecondary,
        error = vcColors.danger
    )
    CompositionLocalProvider(LocalVcColors provides vcColors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
