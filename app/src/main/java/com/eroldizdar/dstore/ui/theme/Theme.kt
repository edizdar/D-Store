package com.eroldizdar.dstore.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ObsidianBg = Color(0xFF070511)
val ObsidianMid = Color(0xFF0E0922)
val SurfaceDark = Color(0xFF151029)
val SurfaceElevated = Color(0xFF1E163B)
val CardDark = Color(0xFF181130)
val CardFocused = Color(0xFF261A4D)
val AccentCyan = Color(0xFF22D3EE)
val AccentCyanSoft = Color(0x2622D3EE)
val AccentViolet = Color(0xFFA855F7)
val AccentIndigo = Color(0xFF6366F1)
val AccentAmber = Color(0xFFFBBF24)
val AccentGreen = Color(0xFF10B981)
val AccentRed = Color(0xFFF43F5E)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFA5B4FC)
val TextMuted = Color(0xFF94A3B8)
val OutlineSubtle = Color(0x24FFFFFF)
val OutlineGlow = Color(0x55A855F7)

val BadgeGradients = listOf(
    listOf(Color(0xFF9333EA), Color(0xFF4F46E5)),
    listOf(Color(0xFF0891B2), Color(0xFF2563EB)),
    listOf(Color(0xFF7C3AED), Color(0xFFEC4899)),
    listOf(Color(0xFF059669), Color(0xFF0D9488)),
    listOf(Color(0xFFEA580C), Color(0xFFDB2777)),
    listOf(Color(0xFF4F46E5), Color(0xFF06B6D4))
)

private val DStoreColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = ObsidianBg,
    secondary = AccentViolet,
    onSecondary = TextPrimary,
    tertiary = AccentIndigo,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextMuted,
    error = AccentRed,
    onError = TextPrimary,
    outline = OutlineSubtle
)

private val DStoreTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 18.sp,
        color = TextMuted
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        color = TextPrimary
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
        color = TextMuted
    )
)

@Composable
fun DStoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DStoreColorScheme,
        typography = DStoreTypography,
        content = content
    )
}
