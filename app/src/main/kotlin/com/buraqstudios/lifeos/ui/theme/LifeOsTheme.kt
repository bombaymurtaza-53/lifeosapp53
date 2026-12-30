package com.buraqstudios.lifeos.ui.theme

import android.app.Activity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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
    val cardElevated: Color,
    val cardBorder: Color,
    val specularTop: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val pillFill: Color,
    val danger: Color = Color(0xFFDC2626),
    val success: Color = Color(0xFF10B981),
    val isDark: Boolean = false
)

val LocalLifeOsTokens = staticCompositionLocalOf {
    LifeOsTokens(
        accent = Color(0xFF0D9488),
        accentDeep = Color(0xFF115E59),
        accentLight = Color(0xFF5EEAD4),
        bgTop = Color(0xFFF6F5F2),
        bgBottom = Color(0xFFEBE8E0),
        orbPrimary = Color(0x1A0D9488),
        orbSecondary = Color(0x14E87A64),
        cardFill = Color(0xEBFFFFFF),
        cardElevated = Color(0xFFFFFFFF),
        cardBorder = Color(0xFFE2E0D8),
        specularTop = Color(0xF2FFFFFF),
        textPrimary = Color(0xFF141517),
        textMuted = Color(0xFF63666E),
        pillFill = Color(0xFFEFEDE8),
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
            bgBottom = Color(0xFF121216),
            orbPrimary = Color(0x1AFFFFFF),
            orbSecondary = Color(0x12A1A1AA),
            cardFill = Color(0xDE16161B),
            cardElevated = Color(0xFF1E1E24),
            cardBorder = Color(0x4071717A),
            specularTop = Color(0x3DFFFFFF),
            textPrimary = Color(0xFFFAFAFA),
            textMuted = Color(0xFFA1A1AA),
            pillFill = Color(0xFF24242B),
            isDark = true
        )
    }

    return when (palette) {
        AppPalette.BLUE -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFF2DD4BF),
                accentDeep = Color(0xFF0F766E),
                accentLight = Color(0xFF5EEAD4),
                bgTop = Color(0xFF0B0D10),
                bgBottom = Color(0xFF13171E),
                orbPrimary = Color(0x222DD4BF),
                orbSecondary = Color(0x1A38BDF8),
                cardFill = Color(0xDB171B22),
                cardElevated = Color(0xFF1E232C),
                cardBorder = Color(0x402DD4BF),
                specularTop = Color(0x38FFFFFF),
                textPrimary = Color(0xFFF8FAFC),
                textMuted = Color(0xFF94A3B8),
                pillFill = Color(0xFF1F2630),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF0D9488),
                accentDeep = Color(0xFF115E59),
                accentLight = Color(0xFF5EEAD4),
                bgTop = Color(0xFFF6F5F2),
                bgBottom = Color(0xFFE9ECEF),
                orbPrimary = Color(0x1A0D9488),
                orbSecondary = Color(0x1438BDF8),
                cardFill = Color(0xEEFFFFFF),
                cardElevated = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFDDE2E8),
                specularTop = Color(0xF5FFFFFF),
                textPrimary = Color(0xFF111827),
                textMuted = Color(0xFF6B7280),
                pillFill = Color(0xFFEDF2F7),
                isDark = false
            )
        }

        AppPalette.BROWN -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFE09F67),
                accentDeep = Color(0xFF9C5B25),
                accentLight = Color(0xFFF0C29A),
                bgTop = Color(0xFF120E0B),
                bgBottom = Color(0xFF1C1611),
                orbPrimary = Color(0x22E09F67),
                orbSecondary = Color(0x14C68642),
                cardFill = Color(0xDB211A14),
                cardElevated = Color(0xFF2B221A),
                cardBorder = Color(0x40E09F67),
                specularTop = Color(0x33FFFFFF),
                textPrimary = Color(0xFFFAF5F0),
                textMuted = Color(0xFFCBB8A8),
                pillFill = Color(0xFF33281F),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF9C5B25),
                accentDeep = Color(0xFF783F12),
                accentLight = Color(0xFFD98A4E),
                bgTop = Color(0xFFF8F5F0),
                bgBottom = Color(0xFFEDE4D8),
                orbPrimary = Color(0x1AD98A4E),
                orbSecondary = Color(0x129C5B25),
                cardFill = Color(0xEEFFFFFF),
                cardElevated = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFE5DACD),
                specularTop = Color(0xF5FFFFFF),
                textPrimary = Color(0xFF231912),
                textMuted = Color(0xFF6E5C4E),
                pillFill = Color(0xFFF2EAE0),
                isDark = false
            )
        }

        AppPalette.PEACH -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFF58A76),
                accentDeep = Color(0xFFC24D3A),
                accentLight = Color(0xFFFBB3A5),
                bgTop = Color(0xFF140D0E),
                bgBottom = Color(0xFF211517),
                orbPrimary = Color(0x24F58A76),
                orbSecondary = Color(0x14FB9A92),
                cardFill = Color(0xDB24181A),
                cardElevated = Color(0xFF2F2023),
                cardBorder = Color(0x40F58A76),
                specularTop = Color(0x33FFFFFF),
                textPrimary = Color(0xFFFFF5F5),
                textMuted = Color(0xFFE0B8B8),
                pillFill = Color(0xFF382427),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFFD45B47),
                accentDeep = Color(0xFFA63B2A),
                accentLight = Color(0xFFF58A76),
                bgTop = Color(0xFFFAF6F4),
                bgBottom = Color(0xFFF3E4DF),
                orbPrimary = Color(0x1EF58A76),
                orbSecondary = Color(0x14FBB3A5),
                cardFill = Color(0xEEFFFFFF),
                cardElevated = Color(0xFFFFFFFF),
                cardBorder = Color(0xFFEED9D4),
                specularTop = Color(0xF5FFFFFF),
                textPrimary = Color(0xFF241412),
                textMuted = Color(0xFF735652),
                pillFill = Color(0xFFF8EAE6),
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
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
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
        letterSpacing = 1.3.sp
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
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !tokens.isDark
                controller.isAppearanceLightNavigationBars = !tokens.isDark
            }
        }
    }
    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = Color.Black,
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
            .background(Brush.verticalGradient(colors = listOf(tokens.bgTop, tokens.bgBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbPrimary, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.14f, size.height * 0.10f)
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
        brush = Brush.verticalGradient(colors = listOf(tokens.specularTop, tokens.cardBorder))
    )

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.982f else 1f,
            animationSpec = spring(stiffness = 650f),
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
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp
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

@Composable
fun EditorialStatRing(
    progress: Float,
    centerText: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    strokeWidth: Dp = 5.dp
) {
    val tokens = LocalLifeOsTokens.current
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            drawArc(
                color = tokens.pillFill,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = tokens.accent,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = centerText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
