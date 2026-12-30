package com.buraqstudios.lifeos.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.AppPalette
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens

@Composable
fun LifeOsLogo(
    palette: AppPalette,
    blackHat: Boolean,
    iconSize: Dp = 32.dp,
    fontSize: TextUnit = 19.sp,
    showWordmark: Boolean = true
) {
    val tokens = LocalLifeOsTokens.current
    val (badgeBg, accentStart, accentEnd) = when {
        blackHat -> Triple(Color(0xFF141418), Color(0xFFFFFFFF), Color(0xFFD4D4D8))
        palette == AppPalette.BLUE -> Triple(Color(0xFF071318), Color(0xFF3BF5E6), Color(0xFF0AD4C4))
        palette == AppPalette.PEACH -> Triple(Color(0xFF1F1210), Color(0xFFFCA58D), Color(0xFFF97066))
        palette == AppPalette.BROWN -> Triple(Color(0xFF1C140D), Color(0xFFE5B386), Color(0xFFC68642))
        else -> Triple(Color(0xFF071318), Color(0xFF3BF5E6), Color(0xFF0AD4C4))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(RoundedCornerShape(iconSize * 0.26f))
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
                val w = size.width
                val h = size.height
                val brush = Brush.linearGradient(listOf(accentStart, accentEnd))

                val lPath = Path().apply {
                    moveTo(w * 0.24f, h * 0.14f)
                    cubicTo(w * 0.12f, h * 0.22f, w * 0.10f, h * 0.34f, w * 0.10f, h * 0.48f)
                    lineTo(w * 0.10f, h * 0.68f)
                    cubicTo(w * 0.10f, h * 0.84f, w * 0.22f, h * 0.92f, w * 0.40f, h * 0.92f)
                    lineTo(w * 0.62f, h * 0.92f)
                    cubicTo(w * 0.72f, h * 0.92f, w * 0.80f, h * 0.86f, w * 0.86f, h * 0.78f)
                    lineTo(w * 0.66f, h * 0.78f)
                    cubicTo(w * 0.52f, h * 0.78f, w * 0.44f, h * 0.70f, w * 0.44f, h * 0.56f)
                    lineTo(w * 0.44f, h * 0.18f)
                    close()
                }
                drawPath(lPath, brush = brush)

                val checkPath = Path().apply {
                    moveTo(w * 0.45f, h * 0.50f)
                    lineTo(w * 0.58f, h * 0.64f)
                    lineTo(w * 0.92f, h * 0.28f)
                    lineTo(w * 0.80f, h * 0.22f)
                    lineTo(w * 0.58f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.38f)
                    close()
                }
                drawPath(checkPath, brush = brush)
            }
        }

        if (showWordmark) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = tokens.textPrimary, fontWeight = FontWeight.Bold)) {
                        append("Life")
                    }
                    withStyle(SpanStyle(color = accentEnd, fontWeight = FontWeight.ExtraBold)) {
                        append("OS")
                    }
                },
                fontFamily = FontFamily.SansSerif,
                fontSize = fontSize,
                letterSpacing = (-0.5).sp
            )
        }
    }
}
