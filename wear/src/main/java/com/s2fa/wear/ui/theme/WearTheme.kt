package com.s2fa.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import com.s2fa.shared.theme.S2faThemeTokens

private val WearColorScheme = ColorScheme(
    primary = S2faThemeTokens.BrandRed,
    onPrimary = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surfaceContainer = Color(0xFF14161B),
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFF9CA3AF)
)

private val WearTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 42.sp
    ),
    titleMedium = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 18.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = S2faThemeTokens.UbuntuCondensedFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun S2faWearTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WearColorScheme,
        typography = WearTypography,
        content = content
    )
}
