package com.example.gestionbudget.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Big, heavy, tightly spaced numbers + tiny wide-spaced uppercase labels = the "edgy" contrast.
val Typography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 46.sp,
        lineHeight = 50.sp,
        letterSpacing = (-2).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    // Readability pass: secondary text was too small to read comfortably on a moving bus.
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.5.sp
    ),
)

/**
 * Arabic letters are joined to each other, so extra space between letters would break the words
 * apart. Same styles, with letter spacing removed and a little more room between lines.
 */
val ArabicTypography: Typography = Typography.run {
    fun TextStyle.arabic() = copy(letterSpacing = 0.sp, lineHeight = lineHeight * 1.15f)
    copy(
        displayLarge = displayLarge.arabic(),
        headlineMedium = headlineMedium.arabic(),
        titleMedium = titleMedium.arabic(),
        bodyLarge = bodyLarge.arabic(),
        bodySmall = bodySmall.arabic(),
        labelSmall = labelSmall.arabic(),
    )
}
