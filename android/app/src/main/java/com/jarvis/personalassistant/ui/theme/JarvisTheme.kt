package com.jarvis.personalassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object JarvisPalette {
    val Obsidian = Color(0xFF070B14)
    val Surface = Color(0xFF0E1525)
    val SurfaceElevated = Color(0xFF151E31)
    val Hairline = Color(0xFF1E293B)
    val Platinum = Color(0xFFF1F5F9)
    val SlateMuted = Color(0xFF94A3B8)
    val Sapphire = Color(0xFF38BDF8)
    val Cobalt = Color(0xFF2563EB)
    val Indigo = Color(0xFF6366F1)
    val Amber = Color(0xFFF59E0B)
    val Rose = Color(0xFFF43F5E)
    val Emerald = Color(0xFF10B981)
}

private val JarvisColorScheme = darkColorScheme(
    primary = JarvisPalette.Sapphire,
    onPrimary = JarvisPalette.Obsidian,
    secondary = JarvisPalette.Cobalt,
    onSecondary = JarvisPalette.Platinum,
    background = JarvisPalette.Obsidian,
    onBackground = JarvisPalette.Platinum,
    surface = JarvisPalette.Surface,
    onSurface = JarvisPalette.Platinum,
    surfaceVariant = JarvisPalette.SurfaceElevated,
    onSurfaceVariant = JarvisPalette.SlateMuted,
    outline = JarvisPalette.Hairline,
    error = JarvisPalette.Rose,
    onError = JarvisPalette.Obsidian
)

private val JarvisTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = JarvisTypography,
        content = content
    )
}
