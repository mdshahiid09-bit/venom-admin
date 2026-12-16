package com.venomai.admin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.venomai.admin.data.AdminAccentTheme

object VenomAdminDimens {
    val ScreenPadding = 18.dp
    val CardRadius = 28.dp
    val MiniCardRadius = 20.dp
    val PillRadius = 28.dp
}

data class VenomCommandColors(
    val bgTop: Color = Color(0xFF060A17),
    val bgObsidian: Color = Color(0xFF0B1020),
    val bgBottom: Color = Color(0xFF10182E),
    val cardSurface: Color = Color(0xFF141C30),
    val glassFill: Color = Color(0xFF18223A),
    val miniCardSurface: Color = Color(0xFF1E2A45),
    val borderSubtle: Color = Color(0x553B4D75),
    val glassBorder: Color = Color(0x667B93FF),
    val textPrimary: Color = Color(0xFFF1F5FF),
    val textSecondary: Color = Color(0xFFA7B7DA),
    val accent: Color = Color(0xFF38BDF8),
    val accentSecondary: Color = Color(0xFF7B93FF),
    val accentSoft: Color = Color(0x2838BDF8),
    val danger: Color = Color(0xFFFB7185),
    val success: Color = Color(0xFF34D399),
    val warning: Color = Color(0xFFFBBF24)
) {
    val bgGradient: Brush
        get() = Brush.verticalGradient(listOf(bgTop, bgObsidian, bgBottom))

    val neonBorderGradient: Brush
        get() = Brush.linearGradient(listOf(accent.copy(alpha = 0.72f), accentSecondary.copy(alpha = 0.55f)))

    val ctaGradient: Brush
        get() = Brush.horizontalGradient(listOf(accentSecondary, accent))

    fun onAccent(bg: Color = accent): Color {
        val lum = 0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue
        return if (lum > 0.50f) Color(0xFF0A0F1E) else Color.White
    }
}

val LocalVcColors = staticCompositionLocalOf { VenomCommandColors() }

fun accentsForTheme(theme: AdminAccentTheme): Triple<Color, Color, Color> = when (theme) {
    AdminAccentTheme.OBSIDIAN_CYAN -> Triple(Color(0xFF38BDF8), Color(0xFF7B93FF), Color(0x2638BDF8))
    AdminAccentTheme.CYBER_PURPLE -> Triple(Color(0xFFA855F7), Color(0xFF38BDF8), Color(0x26A855F7))
    AdminAccentTheme.EMERALD_MATRIX -> Triple(Color(0xFF34D399), Color(0xFF38BDF8), Color(0x2634D399))
    AdminAccentTheme.STEALTH_GOLD -> Triple(Color(0xFFFBBF24), Color(0xFFFB923C), Color(0x26FBBF24))
}

private val VenomAdminTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 15.sp)
)

@Composable
fun VenomCommandTheme(
    accentTheme: AdminAccentTheme,
    content: @Composable () -> Unit
) {
    val (primaryAccent, secondaryAccent, softAccent) = accentsForTheme(accentTheme)
    val vcColors = VenomCommandColors(
        accent = primaryAccent,
        accentSecondary = secondaryAccent,
        accentSoft = softAccent,
        glassBorder = primaryAccent.copy(alpha = 0.42f)
    )
    val scheme = darkColorScheme(
        primary = primaryAccent,
        onPrimary = vcColors.onAccent(primaryAccent),
        secondary = secondaryAccent,
        onSecondary = vcColors.onAccent(secondaryAccent),
        background = vcColors.bgObsidian,
        onBackground = vcColors.textPrimary,
        surface = vcColors.cardSurface,
        onSurface = vcColors.textPrimary,
        surfaceVariant = vcColors.miniCardSurface,
        onSurfaceVariant = vcColors.textSecondary,
        error = vcColors.danger
    )
    CompositionLocalProvider(LocalVcColors provides vcColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VenomAdminTypography,
            content = content
        )
    }
}
