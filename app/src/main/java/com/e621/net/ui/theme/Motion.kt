package com.e621.net.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Immutable
class E6Motion(
    private val scheme: MotionScheme,

    val reduced: Boolean = false
) {

    val spatialDefault: FiniteAnimationSpec<Float> get() = scheme.defaultSpatialSpec()
    val spatialFast: FiniteAnimationSpec<Float> get() = scheme.fastSpatialSpec()
    val spatialSlow: FiniteAnimationSpec<Float> get() = scheme.slowSpatialSpec()

    val effectsDefault: FiniteAnimationSpec<Float> get() = scheme.defaultEffectsSpec()
    val effectsFast: FiniteAnimationSpec<Float> get() = scheme.fastEffectsSpec()
    val effectsSlow: FiniteAnimationSpec<Float> get() = scheme.slowEffectsSpec()

    val pressBouncy: FiniteAnimationSpec<Float> = if (reduced) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val pressQuick: FiniteAnimationSpec<Float> = if (reduced) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        )
    }

    val expandBouncy: FiniteAnimationSpec<Float> = if (reduced) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val counterBouncy: FiniteAnimationSpec<Float> = if (reduced) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    val phaseFade: FiniteAnimationSpec<Float> get() = scheme.fastEffectsSpec()
    val phaseFadeOut: FiniteAnimationSpec<Float> get() = scheme.fastEffectsSpec()

    fun <T> spatial(): FiniteAnimationSpec<T> = scheme.defaultSpatialSpec()

    fun <T> effects(): FiniteAnimationSpec<T> = scheme.defaultEffectsSpec()

    fun <T> press(): FiniteAnimationSpec<T> = if (reduced) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    fun <T> timed(durationMillis: Int = 220): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMillis)
}

val E6MotionDefaults = E6Motion(MotionScheme.expressive(), reduced = false)

val E6MotionReduced = E6Motion(MotionScheme.standard(), reduced = true)

val LocalE6Motion = staticCompositionLocalOf { E6MotionDefaults }

val reducedMotion: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalE6Motion.current.reduced

@Composable
@ReadOnlyComposable
fun currentMotionScheme(): MotionScheme = MaterialTheme.motionScheme

@Composable
fun rememberE6Motion(reduced: Boolean = false): E6Motion {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reduced) { E6Motion(scheme, reduced) }
}

@Immutable
class E6Haptics(
    val enabled: Boolean = true,
    private val onSelect: () -> Unit = {},
    private val onImpact: () -> Unit = {},
    private val onLongPress: () -> Unit = {},
    private val onSnap: () -> Unit = {}
) {

    fun tick() { if (enabled) onSelect() }

    fun thump() { if (enabled) onImpact() }

    fun hold() { if (enabled) onLongPress() }

    fun detent() { if (enabled) onSnap() }
}

val LocalE6Haptics = staticCompositionLocalOf { E6Haptics(enabled = false) }

@Composable
fun rememberE6Haptics(enabled: Boolean = true): E6Haptics {
    val feedback: HapticFeedback = LocalHapticFeedback.current
    return remember(feedback, enabled) {
        E6Haptics(
            enabled = enabled,
            onSelect = { runCatching { feedback.performHapticFeedback(HapticFeedbackType.VirtualKey) } },
            onImpact = { runCatching { feedback.performHapticFeedback(HapticFeedbackType.LongPress) } },
            onLongPress = { runCatching { feedback.performHapticFeedback(HapticFeedbackType.LongPress) } },
            onSnap = { runCatching { feedback.performHapticFeedback(HapticFeedbackType.ContextClick) } }
        )
    }
}

@Composable
@ReadOnlyComposable
fun expressivePressSpec(): FiniteAnimationSpec<Float> = LocalE6Motion.current.pressBouncy
