package com.christmasplus.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import com.christmasplus.tv.R

/** Inter: a clean grotesque close to Netflix Sans (which isn't licensed for other apps). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

/** Bebas Neue: tall condensed display face for titles and the wordmark. */
val Bebas = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))

object Holiday {
    // Base: near-black like Netflix, with a hint of pine.
    val Ink = Color(0xFF09090B)
    val Night = Color(0xFF111114)
    val Surface = Color(0xFF1B1B20)
    val SurfaceHigh = Color(0xFF26262D)

    // Accents
    val Crimson = Color(0xFFE21A3A)
    val CrimsonDark = Color(0xFF9E0F27)
    val Gold = Color(0xFFF4C25B)
    val Pine = Color(0xFF1F6B4A)

    // Text
    val Snow = Color(0xFFF5F5F7)
    val Frost = Color(0xFFB4B4BC)
    val Mist = Color(0xFF7C7C86)

    val background = Brush.verticalGradient(listOf(Color(0xFF0E0F12), Ink))

    /** Base colors for the generated artwork used when a title has no image. */
    val cardPalettes = listOf(
        listOf(Color(0xFF8E1428), Color(0xFF2A040B)),   // cranberry
        listOf(Color(0xFF15583A), Color(0xFF04140D)),   // pine
        listOf(Color(0xFF1D3F73), Color(0xFF060E1E)),   // winter night
        listOf(Color(0xFF8A6018), Color(0xFF221603)),   // gold foil
        listOf(Color(0xFF5C1F63), Color(0xFF16061A)),   // sugar plum
        listOf(Color(0xFF285F6E), Color(0xFF07171C)),   // frost
        listOf(Color(0xFF8C3B1C), Color(0xFF240C04)),   // gingerbread
    )
}

private val ColorScheme = darkColorScheme(
    primary = Holiday.Snow,
    onPrimary = Holiday.Ink,
    secondary = Holiday.Crimson,
    onSecondary = Holiday.Snow,
    background = Holiday.Ink,
    onBackground = Holiday.Snow,
    surface = Holiday.Surface,
    onSurface = Holiday.Snow,
    surfaceVariant = Holiday.SurfaceHigh,
    onSurfaceVariant = Holiday.Frost,
    border = Holiday.Snow,
)

private fun inter(size: Int, weight: FontWeight, line: Int = (size * 1.35).toInt(), spacing: Float = 0f) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

private fun bebas(size: Int) =
    TextStyle(fontFamily = Bebas, fontWeight = FontWeight.Normal, fontSize = size.sp, lineHeight = (size * 0.95).toInt().sp, letterSpacing = 0.5.sp)

private val AppTypography = Typography(
    displayLarge = bebas(72),
    displayMedium = bebas(60),
    displaySmall = bebas(48),
    headlineLarge = inter(30, FontWeight.Bold),
    headlineMedium = inter(26, FontWeight.Bold),
    headlineSmall = inter(22, FontWeight.Bold),
    titleLarge = inter(20, FontWeight.SemiBold),
    titleMedium = inter(17, FontWeight.SemiBold),
    titleSmall = inter(15, FontWeight.SemiBold),
    bodyLarge = inter(17, FontWeight.Normal),
    bodyMedium = inter(15, FontWeight.Normal),
    bodySmall = inter(13, FontWeight.Normal),
    labelLarge = inter(15, FontWeight.SemiBold, spacing = 0.2f),
    labelMedium = inter(13, FontWeight.Medium, spacing = 0.3f),
    labelSmall = inter(11, FontWeight.SemiBold, spacing = 1.2f),
)

@Composable
fun ChristmasPlusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = AppTypography, content = content)
}
