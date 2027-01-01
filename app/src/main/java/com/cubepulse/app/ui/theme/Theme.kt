package com.cubepulse.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cubepulse.app.domain.VisualTheme

object CubePalette {
    // Shared
    val Ink = Color(0xFF05070B)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextMuted = Color(0xFF9AA8BC)

    /**
     * CUBE TIMER brand accent, sampled from the v0.1.3 launcher artwork.
     * Used for the "TIMER" half of the wordmark lockup.
     */
    val BrandCyan = Color(0xFF4ED9F0)

    // Spectrum Ring
    val SpectrumBackground = Color(0xFF05070B)
    val SpectrumBackgroundTop = Color(0xFF08111E)
    val SpectrumSurface = Color(0xFF0B111C)
    val SpectrumSurfaceHigh = Color(0xFF141D2D)
    val SpectrumBlue = Color(0xFF38BDF8)
    val SpectrumTeal = Color(0xFF2DD4BF)
    val SpectrumGreen = Color(0xFF4ADE80)
    val SpectrumAmber = Color(0xFFFBBF24)
    val SpectrumOrange = Color(0xFFFB923C)
    val SpectrumCoral = Color(0xFFFB7185)
    val SpectrumRed = Color(0xFFF87171)
    val SpectrumSegmentDim = Color(0xFF1A2638)
    val SpectrumTextMuted = Color(0xFF9AA8BC)

    // Minimal Amber
    val AmberBackground = Color(0xFF030303)
    val AmberBackgroundTop = Color(0xFF0B0906)
    val AmberSurface = Color(0xFF0B0A08)
    val AmberSurfaceHigh = Color(0xFF17130D)
    val Amber = Color(0xFFFFB020)
    val AmberDeep = Color(0xFFFF8A00)
    val AmberSoft = Color(0xFFFFD28A)
    val AmberTextPrimary = Color(0xFFFFF3E0)
    val AmberTextMuted = Color(0xFFB7A386)
    val AmberTickDim = Color(0xFF2B2218)
    val AmberTrack = Color(0xFF1E1710)
}

val SpectrumSegmentColors: List<Color> = listOf(
    CubePalette.SpectrumBlue,
    CubePalette.SpectrumTeal,
    CubePalette.SpectrumAmber,
    CubePalette.SpectrumOrange,
    CubePalette.SpectrumCoral
)

private val SpectrumColorScheme = darkColorScheme(
    primary = CubePalette.SpectrumBlue,
    onPrimary = Color(0xFF03131E),
    primaryContainer = Color(0xFF12384F),
    onPrimaryContainer = Color(0xFFCDEFFF),
    secondary = CubePalette.SpectrumTeal,
    onSecondary = Color(0xFF03201C),
    secondaryContainer = Color(0xFF0E3B36),
    onSecondaryContainer = Color(0xFFC9FFF7),
    tertiary = CubePalette.SpectrumAmber,
    onTertiary = Color(0xFF2A1A00),
    tertiaryContainer = Color(0xFF49330B),
    onTertiaryContainer = Color(0xFFFFE3B3),
    background = CubePalette.SpectrumBackground,
    onBackground = CubePalette.TextPrimary,
    surface = Color(0xFF070B12),
    onSurface = CubePalette.TextPrimary,
    surfaceVariant = Color(0xFF121B2A),
    onSurfaceVariant = CubePalette.SpectrumTextMuted,
    outline = Color(0xFF40536D),
    outlineVariant = Color(0xFF1F2C3F),
    error = Color(0xFFFF7B7B),
    onError = Color(0xFF2C0505),
    errorContainer = Color(0xFF5C1717),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainer = CubePalette.SpectrumSurface,
    surfaceContainerHigh = CubePalette.SpectrumSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1C2739),
    inverseSurface = Color(0xFFE5ECF5),
    inverseOnSurface = Color(0xFF121922),
    inversePrimary = Color(0xFF0B6E99),
    scrim = Color(0xFF000000)
)

private val AmberColorScheme = darkColorScheme(
    primary = CubePalette.Amber,
    onPrimary = Color(0xFF281800),
    primaryContainer = Color(0xFF412A05),
    onPrimaryContainer = Color(0xFFFFE0A8),
    secondary = Color(0xFFFF9A3D),
    onSecondary = Color(0xFF2B1500),
    secondaryContainer = Color(0xFF45280A),
    onSecondaryContainer = Color(0xFFFFDAB8),
    tertiary = Color(0xFFFFD48A),
    onTertiary = Color(0xFF2B1D00),
    tertiaryContainer = Color(0xFF4A360F),
    onTertiaryContainer = Color(0xFFFFE6BF),
    background = CubePalette.AmberBackground,
    onBackground = CubePalette.AmberTextPrimary,
    surface = Color(0xFF060504),
    onSurface = CubePalette.AmberTextPrimary,
    surfaceVariant = CubePalette.AmberSurfaceHigh,
    onSurfaceVariant = CubePalette.AmberTextMuted,
    outline = Color(0xFF6D5A42),
    outlineVariant = Color(0xFF2C2318),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0905),
    errorContainer = Color(0xFF5D1B15),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainer = CubePalette.AmberSurface,
    surfaceContainerHigh = CubePalette.AmberSurfaceHigh,
    surfaceContainerHighest = Color(0xFF201A12),
    inverseSurface = Color(0xFFF3E9D8),
    inverseOnSurface = Color(0xFF221B12),
    inversePrimary = Color(0xFF8A5A00),
    scrim = Color(0xFF000000)
)

private val DefaultTypography = Typography()

val CubeTypography: Typography = DefaultTypography.copy(
    headlineSmall = DefaultTypography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = DefaultTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = DefaultTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = DefaultTypography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = DefaultTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
)

@Composable
fun CubePulseTheme(
    theme: VisualTheme,
    content: @Composable () -> Unit
) {
    val colorScheme = if (theme == VisualTheme.AMBER) AmberColorScheme else SpectrumColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CubeTypography,
        content = content
    )
}
