package com.primecut.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PrimeColors {
    val Bg = Color(0xFF0A0B0F)
    val Surface = Color(0xFF13151C)
    val SurfaceAlt = Color(0xFF1D202B)
    val Border = Color(0xFF2B3040)
    val Text = Color(0xFFF8FAFC)
    val Muted = Color(0xFF94A3B8)
    val Amber = Color(0xFFF59E0B)
    val AmberDark = Color(0xFF291802)
    val Cyan = Color(0xFF22D3EE)
    val CyanDark = Color(0xFF04262E)
    val Emerald = Color(0xFF34D399)
    val Rose = Color(0xFFFB7185)
}

private val DarkScheme = darkColorScheme(
    primary = PrimeColors.Amber,
    onPrimary = PrimeColors.AmberDark,
    secondary = PrimeColors.Cyan,
    onSecondary = PrimeColors.CyanDark,
    background = PrimeColors.Bg,
    onBackground = PrimeColors.Text,
    surface = PrimeColors.Surface,
    onSurface = PrimeColors.Text,
    surfaceVariant = PrimeColors.SurfaceAlt,
    onSurfaceVariant = PrimeColors.Muted,
    outline = PrimeColors.Border,
    error = PrimeColors.Rose
)

private val PrimeTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp
    )
)

@Composable
fun PrimeCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = PrimeTypography,
        content = content
    )
}
