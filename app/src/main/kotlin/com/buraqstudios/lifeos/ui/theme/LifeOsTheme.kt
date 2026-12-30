package com.buraqstudios.lifeos.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
    val orbPrimary: Color,
    val orbSecondary: Color,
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
        bgTop = Color(0xFFF2F6FC),
        bgBottom = Color(0xFFDCE8FA),
        orbPrimary = Color(0x334C8DFF),
        orbSecondary = Color(0x267FB2FF),
        cardFill = Color(0xEBFFFFFF),
        cardBorder = Color(0xB3CBD5E1),
        textPrimary = Color(0xFF0F172A),
        textMuted = Color(0xFF475569),
        pillFill = Color(0xFFE5EEFD),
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
            orbPrimary = Color(0x1FFFFFFF),
            orbSecondary = Color(0x14A1A1AA),
            cardFill = Color(0xDB18181D),
            cardBorder = Color(0x5571717A),
            textPrimary = Color(0xFFFAFAFA),
            textMuted = Color(0xFFA1A1AA),
            pillFill = Color(0xFF27272E),
            isDark = true
        )
    }

    return when (palette) {
        AppPalette.BLUE -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFF4C8DFF),
                accentDeep = Color(0xFF2451A6),
                accentLight = Color(0xFF7FB2FF),
                bgTop = Color(0xFF09101E),
                bgBottom = Color(0xFF121F3B),
                orbPrimary = Color(0x2E4C8DFF),
                orbSecondary = Color(0x1F7FB2FF),
                cardFill = Color(0xD915213B),
                cardBorder = Color(0x594C8DFF),
                textPrimary = Color(0xFFF8FAFC),
                textMuted = Color(0xFFA5B5D1),
                pillFill = Color(0xFF1D2D50),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF1D4ED8),
                accentDeep = Color(0xFF1E3A8A),
                accentLight = Color(0xFF60A5FA),
                bgTop = Color(0xFFF1F5FB),
                bgBottom = Color(0xFFE2ECFA),
                orbPrimary = Color(0x1F4C8DFF),
                orbSecondary = Color(0x187FB2FF),
                cardFill = Color(0xF7FFFFFF),
                cardBorder = Color(0xFFD6E2F5),
                textPrimary = Color(0xFF0F172A),
                textMuted = Color(0xFF475569),
                pillFill = Color(0xFFE8F0FE),
                isDark = false
            )
        }

        AppPalette.BROWN -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFD97736),
                accentDeep = Color(0xFF9C481A),
                accentLight = Color(0xFFE89A65),
                bgTop = Color(0xFF160E09),
                bgBottom = Color(0xFF2B1C12),
                orbPrimary = Color(0x2ED97736),
                orbSecondary = Color(0x1FE89A65),
                cardFill = Color(0xE6271A12),
                cardBorder = Color(0x59D97736),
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
                bgTop = Color(0xFFFCF7F2),
                bgBottom = Color(0xFFF4E6D8),
                orbPrimary = Color(0x1FD97736),
                orbSecondary = Color(0x18E89A65),
                cardFill = Color(0xF7FFFFFF),
                cardBorder = Color(0xFFEAD5C3),
                textPrimary = Color(0xFF27170E),
                textMuted = Color(0xFF6E5343),
                pillFill = Color(0xFFF6EBE0),
                isDark = false
            )
        }

        AppPalette.PEACH -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFF97066),
                accentDeep = Color(0xFFC53E3E),
                accentLight = Color(0xFFFB9A92),
                bgTop = Color(0xFF1A0B0E),
                bgBottom = Color(0xFF33171D),
                orbPrimary = Color(0x2EF97066),
                orbSecondary = Color(0x1FFB9A92),
                cardFill = Color(0xE62B1419),
                cardBorder = Color(0x59F97066),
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
                bgTop = Color(0xFFFFF5F5),
                bgBottom = Color(0xFFFBE1DF),
                orbPrimary = Color(0x1FF97066),
                orbSecondary = Color(0x18FB9A92),
                cardFill = Color(0xF7FFFFFF),
                cardBorder = Color(0xFFF4CECB),
                textPrimary = Color(0xFF2B1111),
                textMuted = Color(0xFF734B4B),
                pillFill = Color(0xFFFDE8E6),
                isDark = false
            )
        }
    }
}

private val LifeOsTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.2.sp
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
    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !tokens.isDark
                controller.isAppearanceLightNavigationBars = !tokens.isDark
            }
        }
    }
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
            )
    ) {
        // Subtle ambient atmospheric orbs matching the web cinema-wallpaper
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbPrimary, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.12f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.15f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbSecondary, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.72f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.88f, size.height * 0.72f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val elevation = if (tokens.isDark) 0.dp else 6.dp
    val specularBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                if (tokens.isDark) Color(0x4DFFFFFF) else Color(0xE6FFFFFF),
                tokens.cardBorder
            )
        )
    )

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.985f else 1f,
            animationSpec = spring(stiffness = 600f),
            label = "card_press"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            shape = RoundedCornerShape(cornerRadius),
            color = tokens.cardFill,
            border = specularBorder,
            shadowElevation = elevation,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = tokens.cardFill,
            border = specularBorder,
            shadowElevation = elevation,
            content = content
        )
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    tint: Color = LocalLifeOsTokens.current.accent,
    containerColor: Color = LocalLifeOsTokens.current.pillFill,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
        }
    }
}
