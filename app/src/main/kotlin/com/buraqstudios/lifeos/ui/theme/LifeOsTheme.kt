package com.buraqstudios.lifeos.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.AppPalette

data class LifeOsTokens(
    val accent: Color,
    val accentDeep: Color,
    val accentLight: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val pillFill: Color,
    val danger: Color = Color(0xFFDC2626),
    val success: Color = Color(0xFF16A34A),
    val isDark: Boolean = false
)

val LocalLifeOsTokens = staticCompositionLocalOf {
    LifeOsTokens(
        accent = Color(0xFF2563EB),
        accentDeep = Color(0xFF1E3A8A),
        accentLight = Color(0xFF7FB2FF),
        bgTop = Color(0xFFEAF1FC),
        bgBottom = Color(0xFFD5E4FA),
        cardFill = Color(0xD9FFFFFF),
        cardBorder = Color(0x99CBD5E1),
        textPrimary = Color(0xFF0F172A),
        textMuted = Color(0xFF475569),
        pillFill = Color(0xFFE2ECFC),
        isDark = false
    )
}

fun resolveTokens(palette: AppPalette, isDark: Boolean, blackHat: Boolean): LifeOsTokens {
    if (blackHat) {
        return LifeOsTokens(
            accent = Color(0xFFF4F4F5),
            accentDeep = Color(0xFF27272A),
            accentLight = Color(0xFFD4D4D8),
            bgTop = Color(0xFF09090B),
            bgBottom = Color(0xFF141418),
            cardFill = Color(0xCC18181B),
            cardBorder = Color(0x6671717A),
            textPrimary = Color(0xFFFAFAFA),
            textMuted = Color(0xFFA1A1AA),
            pillFill = Color(0xFF27272A),
            isDark = true
        )
    }

    return when (palette) {
        AppPalette.BLUE -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFF4C8DFF),
                accentDeep = Color(0xFF2451A6),
                accentLight = Color(0xFF7FB2FF),
                bgTop = Color(0xFF0B1324),
                bgBottom = Color(0xFF121F3B),
                cardFill = Color(0xCC16223D),
                cardBorder = Color(0x663B5998),
                textPrimary = Color(0xFFF1F5F9),
                textMuted = Color(0xFFA5B5D1),
                pillFill = Color(0xFF1E2E52),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF1D4ED8),
                accentDeep = Color(0xFF1E3A8A),
                accentLight = Color(0xFF60A5FA),
                bgTop = Color(0xFFEEF4FC),
                bgBottom = Color(0xFFD8E6FA),
                cardFill = Color(0xD9F8FBFF),
                cardBorder = Color(0x99BFDBFE),
                textPrimary = Color(0xFF0F172A),
                textMuted = Color(0xFF475569),
                pillFill = Color(0xFFE0ECFD),
                isDark = false
            )
        }

        AppPalette.BROWN -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFD97736),
                accentDeep = Color(0xFF9C481A),
                accentLight = Color(0xFFE89A65),
                bgTop = Color(0xFF1A110B),
                bgBottom = Color(0xFF2B1C12),
                cardFill = Color(0xCC281B12),
                cardBorder = Color(0x668C583A),
                textPrimary = Color(0xFFFAF5F0),
                textMuted = Color(0xFFD6B9A5),
                pillFill = Color(0xFF3A271A),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF9C481A),
                accentDeep = Color(0xFF7C2D12),
                accentLight = Color(0xFFD97736),
                bgTop = Color(0xFFFBF5EF),
                bgBottom = Color(0xFFF2E2D2),
                cardFill = Color(0xD9FFFDFB),
                cardBorder = Color(0x99E6C9B0),
                textPrimary = Color(0xFF27170E),
                textMuted = Color(0xFF6E5343),
                pillFill = Color(0xFFF4E6D8),
                isDark = false
            )
        }

        AppPalette.PEACH -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFF97066),
                accentDeep = Color(0xFFC53E3E),
                accentLight = Color(0xFFFB9A92),
                bgTop = Color(0xFF1F0E12),
                bgBottom = Color(0xFF33171D),
                cardFill = Color(0xCC2D151A),
                cardBorder = Color(0x669E4B4B),
                textPrimary = Color(0xFFFFF5F5),
                textMuted = Color(0xFFE5B8B8),
                pillFill = Color(0xFF421E24),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFFB93838),
                accentDeep = Color(0xFF991B1B),
                accentLight = Color(0xFFF97066),
                bgTop = Color(0xFFFDF2F2),
                bgBottom = Color(0xFFF9D9D7),
                cardFill = Color(0xD9FFFBFB),
                cardBorder = Color(0x99F5C2BF),
                textPrimary = Color(0xFF2B1111),
                textMuted = Color(0xFF734B4B),
                pillFill = Color(0xFFFCE4E2),
                isDark = false
            )
        }
    }
}

private val LifeOsTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun LifeOsTheme(
    palette: AppPalette,
    isDark: Boolean,
    blackHat: Boolean,
    content: @Composable () -> Unit
) {
    val tokens = resolveTokens(palette, isDark, blackHat)
    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = if (blackHat) Color.Black else Color.White,
            background = tokens.bgTop,
            surface = tokens.cardFill,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            outline = tokens.cardBorder
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = Color.White,
            background = tokens.bgTop,
            surface = tokens.cardFill,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            outline = tokens.cardBorder
        )
    }

    CompositionLocalProvider(LocalLifeOsTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LifeOsTypography,
            content = content
        )
    }
}

@Composable
fun LifeOsBackground(content: @Composable BoxScope.() -> Unit) {
    val tokens = LocalLifeOsTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.bgTop, tokens.bgBottom)
                )
            ),
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = tokens.cardFill,
            border = BorderStroke(1.dp, tokens.cardBorder),
            shadowElevation = 0.dp,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = tokens.cardFill,
            border = BorderStroke(1.dp, tokens.cardBorder),
            shadowElevation = 0.dp,
            content = content
        )
    }
}
