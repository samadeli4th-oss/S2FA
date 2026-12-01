package com.s2fa.shared.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.s2fa.shared.R
import kotlin.math.absoluteValue

object S2faThemeTokens {
    val BrandRed = Color(0xFFED1C24)
    val TimerGreen = Color(0xFF22C55E)

    val AccountPalette = listOf(
        0xFF4285F4L,
        0xFF374151L,
        0xFFF38020L,
        0xFFD99B00L,
        0xFF5865F2L,
        0xFF10A37FL,
        0xFFE11D48L,
        0xFF7C3AEDL,
        0xFF0D9488L,
        0xFF0284C7L,
        0xFFDB2777L,
        0xFFED1C24L
    )

    val UbuntuCondensedFontFamily = FontFamily(
        Font(R.font.ubuntu_condensed, FontWeight.Normal),
        Font(R.font.ubuntu_condensed, FontWeight.Medium),
        Font(R.font.ubuntu_condensed, FontWeight.SemiBold),
        Font(R.font.ubuntu_condensed, FontWeight.Bold)
    )

    fun pickAccountColor(seed: String): Long {
        if (seed.isBlank()) return AccountPalette.first()
        val index = seed.lowercase().hashCode().absoluteValue % AccountPalette.size
        return AccountPalette[index]
    }
}
