package com.pulkit.last.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.sp
import com.pulkit.last.R

@OptIn(ExperimentalTextApi::class)
private val doto = FontFamily(
    Font(
        R.font.doto,
        weight = FontWeight.Black,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(900),
            FontVariation.Setting("ROND", 100f)
        )
    )
)

private val dots = TextStyle(fontFamily = doto, fontWeight = FontWeight.Black)

val Typography = Typography(
    displayMedium = dots.copy(fontSize = 42.sp, lineHeight = 46.sp),
    headlineLarge = dots.copy(fontSize = 32.sp, lineHeight = 38.sp),
    titleLarge = dots.copy(fontSize = 22.sp, lineHeight = 26.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.5.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.6.sp)
)
