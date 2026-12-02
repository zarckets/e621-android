package com.e621.net.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.e621.net.ui.theme.E6Motion
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.RadiusSmall
import com.e621.net.ui.theme.RadiusMedium
import com.e621.net.ui.theme.Space
import kotlinx.coroutines.channels.Channel

@Immutable
class PressScaleState internal constructor(
    val interactionSource: MutableInteractionSource,
    private val scale: Animatable<Float, AnimationVector1D>,
    private val pressedScale: Float,
    private val liftedScale: Float,
    private val bounces: Channel<Unit>
) {

    fun scaleValue(): Float = scale.value

    internal fun pressTarget(): Float = pressedScale

    internal fun liftTarget(): Float = liftedScale

    fun playBounce() {
        bounces.trySend(Unit)
    }
}

@Composable
fun rememberPressScaleState(
    pressedScale: Float = 0.96f,
    liftedScale: Float = 1f,
    enabled: Boolean = true
): PressScaleState {
    val motion: E6Motion = LocalE6Motion.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    val bounces = remember { Channel<Unit>(Channel.UNLIMITED) }

    LaunchedEffect(interactionSource, enabled) {
        if (!enabled) {
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> scale.animateTo(pressedScale, motion.pressBouncy)

                is PressInteraction.Release -> scale.snapTo(liftedScale)
                is PressInteraction.Cancel -> scale.animateTo(liftedScale, motion.pressBouncy)
                else -> Unit
            }
        }
    }

    LaunchedEffect(bounces, enabled) {
        if (!enabled) return@LaunchedEffect
        for (ignored in bounces) {
            scale.animateTo(pressedScale, tween(durationMillis = 70, easing = FastOutSlowInEasing))
            scale.animateTo(liftedScale, motion.pressBouncy)
        }
    }

    return remember(interactionSource, scale, pressedScale, liftedScale, bounces) {
        PressScaleState(interactionSource, scale, pressedScale, liftedScale, bounces)
    }
}

fun Modifier.pressScale(state: PressScaleState): Modifier = graphicsLayer {
    val value = state.scaleValue()
    scaleX = value
    scaleY = value
}

fun Modifier.graphicalScale(fraction: Float): Modifier = graphicsLayer {
    scaleX = fraction
    scaleY = fraction
}

fun Modifier.expressiveClickable(
    state: PressScaleState,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = this
    .pressScale(state)
    .clickable(
        interactionSource = state.interactionSource,
        indication = null,
        enabled = enabled,
        onClick = {
            state.playBounce()
            onClick()
        }
    )

fun formatCount(value: Int): String = when {
    value < 0 -> "-" + formatCount(-value)
    value < 1_000 -> value.toString()

    value < 10_000 -> String.format(java.util.Locale.US, "%.1fk", value / 1_000f)
    value < 1_000_000 -> "${value / 1_000}k"
    else -> String.format(java.util.Locale.US, "%.1fm", value / 1_000_000f)
}

@Composable
fun AnimatedCount(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    formatter: (Int) -> String = ::formatCount
) {
    val motion = LocalE6Motion.current
    val pulse = remember { Animatable(1f) }

    LaunchedEffect(value) {
        if (motion.reduced) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        pulse.snapTo(1.18f)
        pulse.animateTo(1f, motion.counterBouncy)
    }

    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val rising = targetState >= initialState
            if (rising) {
                (slideInVertically(motion.spatial()) { height -> -height } + fadeIn(motion.phaseFade)) togetherWith
                    (slideOutVertically(motion.spatial()) { height -> height } + fadeOut(motion.phaseFadeOut))
            } else {
                (slideInVertically(motion.spatial()) { height -> height } + fadeIn(motion.phaseFade)) togetherWith
                    (slideOutVertically(motion.spatial()) { height -> -height } + fadeOut(motion.phaseFadeOut))
            }
        },
        label = "expressiveCount",
        modifier = modifier.graphicsLayer {
            val scale = pulse.value
            scaleX = scale
            scaleY = scale
        }
    ) { current ->
        Text(
            text = formatter(current),
            style = style,
            fontWeight = fontWeight,
            color = color
        )
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(RadiusMedium),
    animate: Boolean = true,
    transition: InfiniteTransition = rememberInfiniteTransition(label = "shimmer")
) {
    val colors = LocalE6Colors.current
    val reduced = LocalE6Motion.current.reduced
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerSweep"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.shimmerBase)
            .then(
                if (!animate || reduced) {
                    Modifier
                } else {
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                colors.shimmerHighlight.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            start = Offset(sweep * 1_600f - 600f, 0f),
                            end = Offset(sweep * 1_600f + 200f, 200f)
                        )
                    )
                }
            )
    )
}

@Composable
fun Modifier.glassSurface(
    shape: Shape = LocalE6Shapes.current.pill,
    tint: Color? = null
): Modifier {
    val fill = tint ?: MaterialTheme.colorScheme.surfaceContainer
    return this
        .clip(shape)
        .background(fill)
}

@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(

        modifier = modifier.glassSurface(shape = RoundedCornerShape(RadiusSmall)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .padding(start = Space.sm, end = Space.xs)
                    .size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(
                start = if (icon != null) Space.xs else Space.sm,
                end = Space.sm,
                top = Space.xxs,
                bottom = Space.xxs
            )
        )
    }
}

@Composable
fun tonalContainerColor(accent: Color, strength: Float = 0.18f): Color {
    val scheme = MaterialTheme.colorScheme
    val mixed = lerp(scheme.surfaceContainerHigh, accent, strength.coerceIn(0f, 1f))
    return lerp(scheme.surfaceContainerHigh, mixed, 0.85f)
}

@Composable
fun rememberTintedContainer(
    accent: Color,
    active: Boolean,
    strength: Float = 0.18f
): Color {
    val target = if (active) tonalContainerColor(accent, strength) else Color.Transparent
    val resolved by animateColorAsState(
        targetValue = target,
        animationSpec = LocalE6Motion.current.effects<Color>(),
        label = "tintedContainer"
    )
    return resolved
}

@Composable
fun BoxScope.Scrim(alpha: Float = 0.44f) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = alpha))
    )
}
