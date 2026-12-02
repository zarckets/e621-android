package com.e621.net.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val RadiusNone: Shape = RectangleShape

val RadiusExtraSmall: Dp = 4.dp
val RadiusSmall: Dp = 8.dp
val RadiusMedium: Dp = 12.dp
val RadiusLarge: Dp = 16.dp
val RadiusLargeIncreased: Dp = 20.dp
val RadiusExtraLarge: Dp = 28.dp
val RadiusExtraLargeIncreased: Dp = 32.dp
val RadiusExtraExtraLarge: Dp = 48.dp

val RadiusFull: Shape = CircleShape

const val RadiusFullPercent: Int = 50

val PillHeight: Dp = 32.dp
val PillHeightMedium: Dp = 40.dp
val PillHeightLarge: Dp = 56.dp

@Immutable
data class E6Shapes(

    val extraSmall: CornerBasedShape = RoundedCornerShape(RadiusExtraSmall),
    val small: CornerBasedShape = RoundedCornerShape(RadiusSmall),
    val medium: CornerBasedShape = RoundedCornerShape(RadiusMedium),
    val large: CornerBasedShape = RoundedCornerShape(RadiusLarge),
    val extraLarge: CornerBasedShape = RoundedCornerShape(RadiusExtraLarge),

    val pill: Shape = RadiusFull,
    val circle: Shape = CircleShape,

    val sheet: CornerBasedShape = RoundedCornerShape(
        topStart = RadiusExtraLarge,
        topEnd = RadiusExtraLarge,
    ),

    val sheetExtraLarge: CornerBasedShape = RoundedCornerShape(
        topStart = RadiusExtraLargeIncreased,
        topEnd = RadiusExtraLargeIncreased,
    ),
    val dragHandle: Shape = CircleShape,

    val bentoPrimary: CornerBasedShape = RoundedCornerShape(
        topStart = RadiusExtraLarge,
        topEnd = RadiusLarge,
        bottomEnd = RadiusExtraLarge,
        bottomStart = RadiusLarge,
    ),

    val bentoSecondary: CornerBasedShape = RoundedCornerShape(
        topStart = RadiusLarge,
        topEnd = RadiusExtraLarge,
        bottomEnd = RadiusLarge,
        bottomStart = RadiusExtraLarge,
    ),
    val bentoCell: CornerBasedShape = RoundedCornerShape(RadiusLargeIncreased),
    val bentoCellCompact: CornerBasedShape = RoundedCornerShape(RadiusMedium),

    val hero: CornerBasedShape = RoundedCornerShape(
        topStart = RadiusExtraLargeIncreased,
        topEnd = RadiusLarge,
        bottomEnd = RadiusExtraExtraLarge,
        bottomStart = RadiusLarge,
    ),
    val heroFull: CornerBasedShape = RoundedCornerShape(RadiusExtraLargeIncreased),

    val edgeDocked: CornerBasedShape = RoundedCornerShape(
        topEnd = RadiusExtraExtraLarge,
        bottomEnd = RadiusExtraExtraLarge,
    ),

    val searchPill: CornerBasedShape = CircleShape,

    val scrimCard: CornerBasedShape = RoundedCornerShape(RadiusExtraLarge),

    val ratingBadge: CornerBasedShape = RoundedCornerShape(
        topEnd = RadiusSmall,
        bottomEnd = RadiusSmall,
    ),

    val metaStrip: CornerBasedShape = RoundedCornerShape(
        bottomStart = RadiusLargeIncreased,
        bottomEnd = RadiusLargeIncreased,
    ),

    val thumbnail: CornerBasedShape = RoundedCornerShape(
        topStart = RadiusExtraLarge,
        topEnd = RadiusExtraLarge,
        bottomStart = RadiusExtraSmall,
        bottomEnd = RadiusExtraSmall,
    ),
)

val E6ShapesDefaults = E6Shapes()

val E6MaterialShapes: Shapes = Shapes(
    extraSmall = E6ShapesDefaults.extraSmall,
    small = E6ShapesDefaults.small,
    medium = E6ShapesDefaults.medium,
    large = E6ShapesDefaults.large,
    extraLarge = E6ShapesDefaults.extraLarge,
    largeIncreased = RoundedCornerShape(RadiusLargeIncreased),
    extraLargeIncreased = RoundedCornerShape(RadiusExtraLargeIncreased),
    extraExtraLarge = RoundedCornerShape(RadiusExtraExtraLarge),
)

val LocalE6Shapes = staticCompositionLocalOf { E6ShapesDefaults }

fun asymmetricShape(
    topStart: Dp = RadiusExtraSmall,
    topEnd: Dp = RadiusExtraSmall,
    bottomEnd: Dp = RadiusExtraSmall,
    bottomStart: Dp = RadiusExtraSmall,
): CornerBasedShape = RoundedCornerShape(
    topStart = topStart,
    topEnd = topEnd,
    bottomEnd = bottomEnd,
    bottomStart = bottomStart,
)

fun pillShape(radius: Dp): CornerBasedShape = RoundedCornerShape(radius)

fun morphToPill(condition: Boolean, shape: Shape = CircleShape): Shape =
    if (condition) CircleShape else shape
