package com.murdoku.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MurdokuColors {
    val Parchment = Color(0xFFF6F1E5)
    val ParchmentDeep = Color(0xFFEBE3D0)
    val CardSurface = Color(0xFFFFFDF8)
    val Ink = Color(0xFF1E2630)
    val InkMuted = Color(0xFF5A6572)
    val Crimson = Color(0xFFA61C1C)
    val CrimsonSoft = Color(0xFFFBE7E7)
    val Brass = Color(0xFFB45309)
    val BrassSoft = Color(0xFFFEF3DC)
    val Forest = Color(0xFF256343)
    val ForestSoft = Color(0xFFE4F2EA)
    val WallInk = Color(0xFF1E2630)
    val GridLine = Color(0xFFD0C6B2)

    val RoomPastels = listOf(
        Color(0xFFF4EFE2), // Salon - warm cream
        Color(0xFFE7EFF3), // Bibliothèque - dusty slate blue
        Color(0xFFE9F2E8), // Cuisine - sage green
        Color(0xFFF5EAE3), // Bureau - soft terracotta mist
        Color(0xFFEEE9F4), // Chambre - pale lavender
        Color(0xFFF6F0DB), // Galerie - sunlit linen
        Color(0xFFE5F1EE), // Jardin d'hiver - seafoam mist
    )
}

private val LightColors = lightColorScheme(
    primary = MurdokuColors.Ink,
    onPrimary = Color(0xFFFFFDF8),
    primaryContainer = MurdokuColors.ParchmentDeep,
    onPrimaryContainer = MurdokuColors.Ink,
    secondary = MurdokuColors.Crimson,
    onSecondary = Color.White,
    secondaryContainer = MurdokuColors.CrimsonSoft,
    onSecondaryContainer = MurdokuColors.Crimson,
    tertiary = MurdokuColors.Brass,
    onTertiary = Color.White,
    tertiaryContainer = MurdokuColors.BrassSoft,
    onTertiaryContainer = MurdokuColors.Brass,
    background = MurdokuColors.Parchment,
    onBackground = MurdokuColors.Ink,
    surface = MurdokuColors.CardSurface,
    onSurface = MurdokuColors.Ink,
    surfaceVariant = MurdokuColors.ParchmentDeep,
    onSurfaceVariant = MurdokuColors.InkMuted,
    outline = MurdokuColors.GridLine,
)

private val MurdokuTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = 2.sp,
        color = MurdokuColors.Ink,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        color = MurdokuColors.Ink,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = MurdokuColors.Ink,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = MurdokuColors.Ink,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = MurdokuColors.InkMuted,
    ),
)

@Composable
fun MurdokuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = MurdokuTypography,
        content = content,
    )
}
