package com.christmasplus.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object Holiday {
    val Evergreen = Color(0xFF07160F)
    val Pine = Color(0xFF0E2E20)
    val PineLight = Color(0xFF1C4A34)
    val Cranberry = Color(0xFFC21F3A)
    val CranberryDark = Color(0xFF7D1023)
    val Gold = Color(0xFFF2C14E)
    val Snow = Color(0xFFF7F4EC)
    val Frost = Color(0xFFB9C8C0)
    val Midnight = Color(0xFF0A1420)

    val background = Brush.verticalGradient(listOf(Color(0xFF0B2419), Evergreen, Color(0xFF050D0A)))

    /** Palette used to give each title card its own festive gradient. */
    val cardPalettes = listOf(
        listOf(Color(0xFF8E1428), Color(0xFF3A0610)),   // cranberry
        listOf(Color(0xFF155A3A), Color(0xFF062016)),   // pine
        listOf(Color(0xFF1C3D6E), Color(0xFF0A1428)),   // winter night
        listOf(Color(0xFF7A5414), Color(0xFF2A1A04)),   // gold foil
        listOf(Color(0xFF5A1E5E), Color(0xFF1E0820)),   // sugar plum
        listOf(Color(0xFF2E5F6E), Color(0xFF0B1F26)),   // frost
        listOf(Color(0xFF8A3A1C), Color(0xFF2E1006)),   // gingerbread
    )
}

private val ColorScheme = darkColorScheme(
    primary = Holiday.Gold,
    onPrimary = Color(0xFF241A00),
    secondary = Holiday.Cranberry,
    onSecondary = Holiday.Snow,
    background = Holiday.Evergreen,
    onBackground = Holiday.Snow,
    surface = Holiday.Pine,
    onSurface = Holiday.Snow,
    surfaceVariant = Holiday.PineLight,
    onSurfaceVariant = Holiday.Frost,
    border = Holiday.Gold,
)

@Composable
fun ChristmasPlusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, content = content)
}
