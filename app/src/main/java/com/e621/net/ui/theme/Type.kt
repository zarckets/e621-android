package com.e621.net.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private val E6FontFamily: FontFamily = FontFamily.SansSerif
private val E6Monospace: FontFamily = FontFamily.Monospace

private val E6LineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun e6Style(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight,
    tracking: TextUnit = 0.sp,
    family: FontFamily = E6FontFamily,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size,
    lineHeight = lineHeight,
    letterSpacing = tracking,
    lineHeightStyle = E6LineHeightStyle,
)

val E6Typography = Typography(
    displayLarge = e6Style(57.sp, 64.sp, FontWeight.Bold, (-1.0).sp),
    displayMedium = e6Style(45.sp, 52.sp, FontWeight.Bold, (-0.5).sp),
    displaySmall = e6Style(36.sp, 44.sp, FontWeight.Bold, (-0.25).sp),

    headlineLarge = e6Style(32.sp, 40.sp, FontWeight.Bold, (-0.5).sp),
    headlineMedium = e6Style(28.sp, 36.sp, FontWeight.Bold, (-0.25).sp),
    headlineSmall = e6Style(24.sp, 32.sp, FontWeight.SemiBold, 0.sp),

    titleLarge = e6Style(22.sp, 28.sp, FontWeight.SemiBold, 0.sp),
    titleMedium = e6Style(17.sp, 24.sp, FontWeight.SemiBold, 0.1.sp),
    titleSmall = e6Style(15.sp, 20.sp, FontWeight.SemiBold, 0.1.sp),

    bodyLarge = e6Style(16.sp, 24.sp, FontWeight.Normal, 0.15.sp),
    bodyMedium = e6Style(14.sp, 21.sp, FontWeight.Normal, 0.2.sp),
    bodySmall = e6Style(12.sp, 17.sp, FontWeight.Normal, 0.3.sp),

    labelLarge = e6Style(15.sp, 20.sp, FontWeight.SemiBold, 0.1.sp),
    labelMedium = e6Style(13.sp, 17.sp, FontWeight.SemiBold, 0.4.sp),
    labelSmall = e6Style(11.sp, 15.sp, FontWeight.SemiBold, 0.5.sp),
)

@Immutable
data class E6TextStyles(
    val monoCode: TextStyle = e6Style(13.sp, 20.sp, FontWeight.Normal, 0.sp, E6Monospace),
    val monoCodeSmall: TextStyle = e6Style(11.sp, 17.sp, FontWeight.Normal, 0.sp, E6Monospace),
    val score: TextStyle = e6Style(20.sp, 24.sp, FontWeight.Bold, (-0.2).sp),
    val scoreSmall: TextStyle = e6Style(13.sp, 16.sp, FontWeight.Bold, 0.sp),
    val eyebrow: TextStyle = e6Style(11.sp, 14.sp, FontWeight.Bold, 1.1.sp),
    val badge: TextStyle = e6Style(10.sp, 13.sp, FontWeight.Bold, 0.7.sp),
    val numericEmphasis: TextStyle = e6Style(32.sp, 36.sp, FontWeight.Bold, (-0.5).sp),
)

val E6TextStylesDefaults = E6TextStyles()

val LocalE6TextStyles = staticCompositionLocalOf { E6TextStylesDefaults }

val Typography.monoCode: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.monoCode

val Typography.monoCodeSmall: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.monoCodeSmall

val Typography.score: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.score

val Typography.scoreSmall: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.scoreSmall

val Typography.eyebrow: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.eyebrow

val Typography.badge: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.badge

val Typography.numericEmphasis: TextStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current.numericEmphasis
