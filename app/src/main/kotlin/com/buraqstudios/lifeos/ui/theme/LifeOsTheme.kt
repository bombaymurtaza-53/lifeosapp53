package com.buraqstudios.lifeos.ui.theme

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
) {
    val accentGradient: Brush
        get() = Brush.linearGradient(colors = listOf(accent, accentLight))

    val deepGradient: Brush
        get() = Brush.linearGradient(colors = listOf(accentDeep, accent))
}

val LocalLifeOsTokens = staticCompositionLocalOf {
    LifeOsTokens(
        accent = Color(0xFF0D9488),
        accentDeep = Color(0xFF115E59),
        accentLight = Color(0xFF5EEAD4),
        bgTop = Color(0xFFF6F5F2),
        bgBottom = Color(0xFFEBE8E0),
        orbPrimary = Color(0x240D9488),
        orbSecondary = Color(0x1AE87A64),
        cardFill = Color(0xD9FFFFFF),
        cardElevated = Color(0xFFFFFFFF),
        cardBorder = Color(0x99DDE2E8),
        specularTop = Color(0xFAFFFFFF),
        textPrimary = Color(0xFF141517),
        textMuted = Color(0xFF63666E),
        pillFill = Color(0xCCEFEDE8),
        isDark = false
    )
}

fun resolveTokens(palette: AppPalette, isDark: Boolean, blackHat: Boolean): LifeOsTokens {
    if (blackHat) {
        return LifeOsTokens(
            accent = Color(0xFFF4F4F5),
            accentDeep = Color(0xFF3F3F46),
            accentLight = Color(0xFFD4D4D8),
            bgTop = Color(0xFF070709),
            bgBottom = Color(0xFF141418),
            orbPrimary = Color(0x24FFFFFF),
            orbSecondary = Color(0x16A1A1AA),
            cardFill = Color(0xCC16161B),
            cardElevated = Color(0xFF1E1E24),
            cardBorder = Color(0x4D71717A),
            specularTop = Color(0x52FFFFFF),
            textPrimary = Color(0xFFFAFAFA),
            textMuted = Color(0xFFA1A1AA),
            pillFill = Color(0xCC24242B),
            isDark = true
        )
    }

    return when (palette) {
        AppPalette.BLUE -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFF2DD4BF),
                accentDeep = Color(0xFF0F766E),
                accentLight = Color(0xFF38BDF8),
                bgTop = Color(0xFF090D12),
                bgBottom = Color(0xFF131B26),
                orbPrimary = Color(0x2E2DD4BF),
                orbSecondary = Color(0x2438BDF8),
                cardFill = Color(0xC9151B24),
                cardElevated = Color(0xFF1E2530),
                cardBorder = Color(0x4D2DD4BF),
                specularTop = Color(0x4DFFFFFF),
                textPrimary = Color(0xFFF8FAFC),
                textMuted = Color(0xFF94A3B8),
                pillFill = Color(0xCC1E2632),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF0D9488),
                accentDeep = Color(0xFF115E59),
                accentLight = Color(0xFF0284C7),
                bgTop = Color(0xFFF4F7F9),
                bgBottom = Color(0xFFE5ECF2),
                orbPrimary = Color(0x260D9488),
                orbSecondary = Color(0x1F38BDF8),
                cardFill = Color(0xCCFFFFFF),
                cardElevated = Color(0xFFFFFFFF),
                cardBorder = Color(0xB3D8E2EC),
                specularTop = Color(0xFAFFFFFF),
                textPrimary = Color(0xFF0F172A),
                textMuted = Color(0xFF64748B),
                pillFill = Color(0xD9EDF2F7),
                isDark = false
            )
        }

        AppPalette.BROWN -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFE09F67),
                accentDeep = Color(0xFF9C5B25),
                accentLight = Color(0xFFF3C69F),
                bgTop = Color(0xFF110D0A),
                bgBottom = Color(0xFF1E1610),
                orbPrimary = Color(0x2EE09F67),
                orbSecondary = Color(0x1FC68642),
                cardFill = Color(0xC9211A14),
                cardElevated = Color(0xFF2B221A),
                cardBorder = Color(0x4DE09F67),
                specularTop = Color(0x47FFFFFF),
                textPrimary = Color(0xFFFAF5F0),
                textMuted = Color(0xFFCBB8A8),
                pillFill = Color(0xCC33281F),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFF9C5B25),
                accentDeep = Color(0xFF783F12),
                accentLight = Color(0xFFD98A4E),
                bgTop = Color(0xFFF8F4EE),
                bgBottom = Color(0xFFEBE0D1),
                orbPrimary = Color(0x26D98A4E),
                orbSecondary = Color(0x1A9C5B25),
                cardFill = Color(0xCCFFFFFF),
                cardElevated = Color(0xFFFFFFFF),
                cardBorder = Color(0xB3E5DACD),
                specularTop = Color(0xFAFFFFFF),
                textPrimary = Color(0xFF231912),
                textMuted = Color(0xFF6E5C4E),
                pillFill = Color(0xD9F2EAE0),
                isDark = false
            )
        }

        AppPalette.PEACH -> if (isDark) {
            LifeOsTokens(
                accent = Color(0xFFF58A76),
                accentDeep = Color(0xFFC24D3A),
                accentLight = Color(0xFFFBB3A5),
                bgTop = Color(0xFF140D0E),
                bgBottom = Color(0xFF241518),
                orbPrimary = Color(0x2EF58A76),
                orbSecondary = Color(0x1FFB9A92),
                cardFill = Color(0xC924181A),
                cardElevated = Color(0xFF2F2023),
                cardBorder = Color(0x4DF58A76),
                specularTop = Color(0x47FFFFFF),
                textPrimary = Color(0xFFFFF5F5),
                textMuted = Color(0xFFE0B8B8),
                pillFill = Color(0xCC382427),
                isDark = true
            )
        } else {
            LifeOsTokens(
                accent = Color(0xFFD45B47),
                accentDeep = Color(0xFFA63B2A),
                accentLight = Color(0xFFF58A76),
                bgTop = Color(0xFFFAF5F3),
                bgBottom = Color(0xFFF2E0DA),
                orbPrimary = Color(0x29F58A76),
                orbSecondary = Color(0x1CFBB3A5),
                cardFill = Color(0xCCFFFFFF),
                cardElevated = Color(0xFFFFFFFF),
                cardBorder = Color(0xB3EED9D4),
                specularTop = Color(0xFAFFFFFF),
                textPrimary = Color(0xFF241412),
                textMuted = Color(0xFF735652),
                pillFill = Color(0xD9F8EAE6),
                isDark = false
            )
        }
    }
}

private val LifeOsTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp
    )
)

@Composable
fun LifeOsTheme(
    palette: AppPalette,
    isDark: Boolean,
    blackHat: Boolean,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val tokens = resolveTokens(palette, isDark, blackHat)
    val context = LocalContext.current
    val hapticEngine = remember(context) { LifeOsHapticEngine(context, hapticsEnabled) }
    SideEffect { hapticEngine.enabled = hapticsEnabled }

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

    CompositionLocalProvider(
        LocalLifeOsTokens provides tokens,
        LocalLifeOsHaptics provides hapticEngine
    ) {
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
    val transition = rememberInfiniteTransition(label = "liquid_bg")
    val driftX by transition.animateFloat(
        initialValue = -0.04f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_x"
    )
    val driftY by transition.animateFloat(
        initialValue = -0.03f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_drift_y"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = listOf(tokens.bgTop, tokens.bgBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c1 = Offset(size.width * (0.16f + driftX), size.height * (0.12f + driftY))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbPrimary, Color.Transparent),
                    center = c1,
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = c1
            )
            val c2 = Offset(size.width * (0.86f - driftX), size.height * (0.70f - driftY))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tokens.orbSecondary, Color.Transparent),
                    center = c2,
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = c2
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val baseElevation = if (tokens.isDark) 0.dp else 8.dp
    val specularBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(tokens.specularTop, tokens.cardBorder, tokens.specularTop.copy(alpha = 0.25f))
        )
    )

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val hovered by interactionSource.collectIsHoveredAsState()
        val scale by animateFloatAsState(
            targetValue = when {
                pressed -> 0.972f
                hovered -> 1.012f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "card_press"
        )
        Surface(
            onClick = {
                haptics?.perform(HapticStyle.LIGHT, view)
                onClick()
            },
            interactionSource = interactionSource,
            modifier = modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
            shape = RoundedCornerShape(cornerRadius),
            color = tokens.cardFill,
            border = specularBorder,
            shadowElevation = if (hovered) baseElevation + 4.dp else baseElevation,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = tokens.cardFill,
            border = specularBorder,
            shadowElevation = baseElevation,
            content = content
        )
    }
}

@Composable
fun LiquidGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    hapticStyle: HapticStyle = HapticStyle.MEDIUM,
    enabled: Boolean = true
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = 650f),
        label = "btn_scale"
    )
    val contentColor = if (tokens.isDark && tokens.accent == Color(0xFFF4F4F5)) Color.Black else Color.White

    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.5f
            }
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.accentGradient)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics?.perform(hapticStyle, view)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = contentColor
            )
        }
    }
}

@Composable
fun GradientProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    isDanger: Boolean = false
) {
    val tokens = LocalLifeOsTokens.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "grad_progress"
    )
    val fillBrush = if (isDanger) {
        Brush.linearGradient(listOf(tokens.danger, Color(0xFFF97316)))
    } else {
        tokens.accentGradient
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(tokens.pillFill)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(fillBrush)
        )
    }
}

@Composable
fun StaggeredEntrance(
    visible: Boolean = true,
    delayMillis: Int = 0,
    content: @Composable () -> Unit
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            if (delayMillis > 0) kotlinx.coroutines.delay(delayMillis.toLong())
            shown = true
        }
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(340)) + slideInVertically(tween(360)) { it / 10 }
    ) {
        content()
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
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ring_progress"
    )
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
                brush = Brush.linearGradient(listOf(tokens.accent, tokens.accentLight)),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = centerText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.textPrimary,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}
