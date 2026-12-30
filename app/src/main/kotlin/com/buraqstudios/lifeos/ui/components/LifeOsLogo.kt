package com.buraqstudios.lifeos.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.R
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
    val osColor = if (blackHat) tokens.textPrimary else Color(0xFFE88D4F)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.lifeos_brand_icon_tight),
            contentDescription = "LifeOS Logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(iconSize)
                .clip(RoundedCornerShape(iconSize * 0.22f))
        )

        if (showWordmark) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = tokens.textPrimary, fontWeight = FontWeight.Bold)) {
                        append("Life")
                    }
                    withStyle(SpanStyle(color = osColor, fontWeight = FontWeight.Bold)) {
                        append("OS")
                    }
                },
                fontFamily = FontFamily.SansSerif,
                fontSize = fontSize,
                letterSpacing = (-0.4).sp
            )
        }
    }
}
