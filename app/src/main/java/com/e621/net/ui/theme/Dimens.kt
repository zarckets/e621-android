package com.e621.net.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Space {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp
    val huge: Dp = 40.dp
    val giant: Dp = 56.dp
}

val ScreenHorizontalPadding: Dp = 16.dp
val ScreenTopPadding: Dp = 12.dp
val ScreenBottomPadding: Dp = 24.dp

val ContentMaxWidth: Dp = 840.dp

object Grid {
    val minCellWidth: Dp = 156.dp
    val horizontalGutter: Dp = 10.dp
    val verticalGutter: Dp = 10.dp
    val maxColumns: Int = 5
}

object Dock {
    val height: Dp = 64.dp
    val horizontalMargin: Dp = 12.dp
    val bottomMargin: Dp = 12.dp
    val indicatorHeight: Dp = 32.dp
    val indicatorWidth: Dp = 60.dp
    val indicatorCorner: Dp = RadiusLargeIncreased
    val scrimAlpha: Float = 0.44f
}

object Fab {
    val size: Dp = 56.dp
    val smallSize: Dp = 40.dp
    val miniSize: Dp = 32.dp
    val barHeight: Dp = 56.dp
    val barCorner: Dp = RadiusLargeIncreased
    val margin: Dp = 16.dp
}

object Chip {
    val height: Dp = 32.dp
    val compactHeight: Dp = 24.dp
    val horizontalPadding: Dp = 10.dp
    val iconSize: Dp = 16.dp
    val iconGap: Dp = 6.dp
    val corner: Shape = CircleShape
}

object Bento {
    val cellPadding: Dp = 14.dp
    val cellPaddingCompact: Dp = 10.dp
    val cellGap: Dp = 8.dp
    val containerPadding: Dp = 4.dp
}

object Media {
    val thumbnailCorner: Dp = RadiusExtraLarge
    val metaStripCorner: Dp = RadiusLargeIncreased
    val ratingBadgeCorner: Dp = RadiusSmall
    val actionRailWidth: Dp = 56.dp
    val actionRailButton: Dp = 44.dp
    val actionRailGap: Dp = 18.dp
    val playerControlCorner: Dp = PillHeightMedium
}

object Sheet {
    val maxWidth: Dp = 640.dp
    val handleWidth: Dp = 32.dp
    val handleHeight: Dp = 4.dp
    val handleTopGap: Dp = 20.dp
    val contentBottomInset: Dp = 28.dp
    val peekHeight: Dp = 320.dp
    val fullHeightFraction: Float = 0.92f
}

object Imagery {
    val iconSm: Dp = 16.dp
    val iconMd: Dp = 20.dp
    val iconLg: Dp = 24.dp
    val iconXl: Dp = 32.dp
    val avatarSm: Dp = 28.dp
    val avatarMd: Dp = 40.dp
    val avatarLg: Dp = 64.dp
}

@Immutable
data class E6Dimens(
    val space: SpaceTokens = SpaceTokens(),
    val screenHorizontalPadding: Dp = ScreenHorizontalPadding,
    val screenTopPadding: Dp = ScreenTopPadding,
    val screenBottomPadding: Dp = ScreenBottomPadding,
    val contentMaxWidth: Dp = ContentMaxWidth,
)

@Immutable
data class SpaceTokens(
    val xxs: Dp = Space.xxs,
    val xs: Dp = Space.xs,
    val sm: Dp = Space.sm,
    val md: Dp = Space.md,
    val lg: Dp = Space.lg,
    val xl: Dp = Space.xl,
    val xxl: Dp = Space.xxl,
    val xxxl: Dp = Space.xxxl,
    val huge: Dp = Space.huge,
    val giant: Dp = Space.giant,
)

val E6DimensDefaults = E6Dimens()

val LocalE6Dimens = staticCompositionLocalOf { E6DimensDefaults }
