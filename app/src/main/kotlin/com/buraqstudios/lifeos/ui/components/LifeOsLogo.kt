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
    showWordmark: Boolean = true,
    showIcon: Boolean = false
) {
    val tokens = LocalLifeOsTokens.current
    val wordmarkRes = when {
        tokens.isDark || blackHat -> R.drawable.lifeos_wordmark_dark
        palette == AppPalette.BLUE -> R.drawable.lifeos_wordmark_blue
        palette == AppPalette.BROWN -> R.drawable.lifeos_wordmark_brown
        palette == AppPalette.PEACH -> R.drawable.lifeos_wordmark_peach
        else -> R.drawable.lifeos_wordmark_blue
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showIcon || !showWordmark) {
            Image(
                painter = painterResource(id = R.drawable.lifeos_brand_icon_tight),
                contentDescription = "LifeOS App Icon",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(iconSize * 0.22f))
            )
        }

        if (showWordmark) {
            val wordmarkHeight = if (fontSize.value >= 30f) 118.dp else 32.dp
            Image(
                painter = painterResource(id = wordmarkRes),
                contentDescription = "LIFE OS — Built to Keep You Ahead.",
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(wordmarkHeight)
            )
        }
    }
}
