package com.example.claw3d.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.claw3d.data.Rarity
import com.example.ui.theme.BeVietnamPro
import com.example.ui.theme.JetBrainsMono

object ArcadeColors {
    val BgDeep = Color(0xFF0E0922)
    val BgCard = Color(0xFF1A1238)
    val BgCardElevated = Color(0xFF251A4C)
    val BorderGlow = Color(0xFF3E2D7A)
    val NeonPink = Color(0xFFFF4D94)
    val NeonPinkDark = Color(0xFFC81D66)
    val ArcadeGold = Color(0xFFFFCA3A)
    val ArcadeGoldDark = Color(0xFFD9820B)
    val CyanGlow = Color(0xFF36E2F6)
    val MintGlow = Color(0xFF56F0A8)
    val TextPrimary = Color(0xFFFAF8FF)
    val TextSecondary = Color(0xFFC4B9EC)
}

private val ClawDarkScheme = darkColorScheme(
    primary = ArcadeColors.NeonPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4F1739),
    onPrimaryContainer = Color(0xFFFFD8E9),
    secondary = ArcadeColors.CyanGlow,
    onSecondary = Color(0xFF05242A),
    secondaryContainer = Color(0xFF0E3A4A),
    onSecondaryContainer = Color(0xFFBDF8FF),
    tertiary = ArcadeColors.ArcadeGold,
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = Color(0xFF4C3300),
    onTertiaryContainer = Color(0xFFFFE599),
    background = ArcadeColors.BgDeep,
    onBackground = ArcadeColors.TextPrimary,
    surface = ArcadeColors.BgCard,
    onSurface = ArcadeColors.TextPrimary,
    surfaceVariant = ArcadeColors.BgCardElevated,
    onSurfaceVariant = ArcadeColors.TextSecondary,
    outline = ArcadeColors.BorderGlow,
)

private val ClawTypography = Typography(
    headlineLarge = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyMedium = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = BeVietnamPro, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp),
)

val ArcadeMono = JetBrainsMono

fun Rarity.composeColor(): Color = Color(this.colorInt)
fun Rarity.composeGlow(): Color = Color(this.glowColorInt)

@Composable
fun ClawArcadeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClawDarkScheme,
        typography = ClawTypography,
        content = content
    )
}
