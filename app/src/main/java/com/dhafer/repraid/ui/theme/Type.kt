package com.dhafer.repraid.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dhafer.repraid.R

val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_black_italic, FontWeight.Black, FontStyle.Italic),
    Font(R.font.barlow_condensed_extra_bold_italic, FontWeight.ExtraBold, FontStyle.Italic),
    Font(R.font.barlow_condensed_semi_bold, FontWeight.SemiBold),
)

/** Titles and big numbers. */
private fun title(size: Int) = TextStyle(
    fontFamily = BarlowCondensed,
    fontWeight = FontWeight.Black,
    fontStyle = FontStyle.Italic,
    fontSize = size.sp,
    lineHeight = size.sp,
)

/** Buttons, slabs and names. */
private fun label(size: Int) = TextStyle(
    fontFamily = BarlowCondensed,
    fontWeight = FontWeight.ExtraBold,
    fontStyle = FontStyle.Italic,
    fontSize = size.sp,
    lineHeight = (size * 1.15f).sp,
)

/** Everything you read as a sentence. */
private fun body(size: Int) = TextStyle(
    fontFamily = BarlowCondensed,
    fontWeight = FontWeight.SemiBold,
    fontSize = size.sp,
    lineHeight = (size * 1.3f).sp,
)

val Typography = Typography(
    displayLarge = title(96),
    displayMedium = title(64),
    displaySmall = title(48),
    headlineLarge = title(40),
    headlineMedium = title(34),
    headlineSmall = title(28),
    titleLarge = label(26),
    titleMedium = label(20),
    titleSmall = label(17),
    bodyLarge = body(20),
    bodyMedium = body(17),
    bodySmall = body(15),
    labelLarge = label(20),
    labelMedium = label(16),
    labelSmall = label(14),
)
