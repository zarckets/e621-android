package com.e621.net.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.util.fastForEach
import coil3.compose.SubcomposeAsyncImage
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.currentHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot

const val MAX_ZOOM = 5f

const val DOUBLE_TAP_ZOOM = 2.5f

const val HI_RES_ENTER_THRESHOLD = 1.3f

const val HI_RES_EXIT_THRESHOLD = 1.05f

private const val FLING_START_PX_PER_S = 700f
private const val FLING_STOP_PX_PER_S = 60f
private const val FLING_DECAY_PER_SECOND = 4.5f

fun clampPan(offset: Offset, containerWidth: Int, containerHeight: Int, scale: Float): Offset {
    val maxX = ((containerWidth * (scale - 1f)) / 2f).coerceAtLeast(0f)
    val maxY = ((containerHeight * (scale - 1f)) / 2f).coerceAtLeast(0f)
    val x = offset.x.coerceIn(-maxX, maxX)
    val y = offset.y.coerceIn(-maxY, maxY)

    return if (x == 0f && y == 0f) Offset.Zero else Offset(x, y)
}

fun resolveHiResUsage(current: Boolean, scale: Float, hasHiRes: Boolean): Boolean {
    if (!hasHiRes) return false
    return when {
        current -> true
        scale >= HI_RES_ENTER_THRESHOLD -> true
        else -> false
    }
}

@Composable
fun ZoomableImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    hiResModel: Any? = null,
    onLongPress: () -> Unit = {},
    onTap: () -> Unit = {},
    onDoubleTap: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val motion = LocalE6Motion.current
    val haptics = currentHaptics

    var scaleValue by remember { mutableFloatStateOf(1f) }
    var offsetValue by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var usingHiRes by remember { mutableStateOf(false) }
    var animationJob by remember { mutableStateOf<Job?>(null) }
    var flingVelocityX by remember { mutableFloatStateOf(0f) }
    var flingVelocityY by remember { mutableFloatStateOf(0f) }
    var lastMoveTimeNanos by remember { mutableLongStateOf(0L) }

    fun clamp(x: Float, y: Float, scale: Float): Offset =
        clampPan(Offset(x, y), containerSize.width, containerSize.height, scale)

    fun updateHiRes(scale: Float) {
        usingHiRes = resolveHiResUsage(usingHiRes, scale, hiResModel != null && hiResModel != model)
    }

    fun startFling() {
        animationJob?.cancel()
        var x = offsetValue.x
        var y = offsetValue.y
        var vx = flingVelocityX
        var vy = flingVelocityY
        animationJob = scope.launch {
            var last = System.nanoTime()
            while (abs(vx) > FLING_STOP_PX_PER_S || abs(vy) > FLING_STOP_PX_PER_S) {
                withFrameNanos { now ->
                    val dt = ((now - last).coerceAtLeast(1_000_000L)) / 1_000_000_000f
                    last = now

                    val decay = exp(-FLING_DECAY_PER_SECOND * dt)
                    vx *= decay
                    vy *= decay
                    val clamped = clamp(x + vx * dt, y + vy * dt, scaleValue)
                    x = clamped.x
                    y = clamped.y
                    offsetValue = clamped
                }
            }
        }
    }

    fun animateZoom(target: Float) {
        animationJob?.cancel()
        animationJob = scope.launch {
            if (target <= 1f) {
                launch {
                    animate(scaleValue, 1f, animationSpec = motion.effects<Float>()) { value, _ ->
                        scaleValue = value
                    }
                }
                launch {
                    animate(offsetValue.x, 0f, animationSpec = motion.effects<Float>()) { value, _ ->
                        offsetValue = Offset(value, offsetValue.y)
                    }
                }
                launch {
                    animate(offsetValue.y, 0f, animationSpec = motion.effects<Float>()) { value, _ ->
                        offsetValue = Offset(offsetValue.x, value)
                    }
                }
            } else {

                animate(
                    initialValue = scaleValue,
                    targetValue = target.coerceIn(1f, MAX_ZOOM),
                    animationSpec = motion.spatial<Float>()
                ) { value, _ -> scaleValue = value }
                offsetValue = clamp(offsetValue.x, offsetValue.y, scaleValue)
            }
            updateHiRes(scaleValue)
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        haptics.tick()
                        if (onDoubleTap != null) {
                            onDoubleTap()
                        } else {
                            animateZoom(if (scaleValue > 1f) 0f else DOUBLE_TAP_ZOOM)
                        }
                    },
                    onLongPress = {
                        haptics.hold()
                        onLongPress()
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val pointers = event.changes
                        val isMultiTouch = pointers.size >= 2
                        if (!isMultiTouch && scaleValue <= 1f) {

                            continue
                        }
                        if (pointers.isEmpty()) continue

                        if (isMultiTouch) {
                            animationJob?.cancel()
                            flingVelocityX = 0f
                            flingVelocityY = 0f
                            val first = pointers[0]
                            val second = pointers[1]

                            val currentDistance = hypot(
                                first.position.x - second.position.x,
                                first.position.y - second.position.y
                            )
                            val previousDistance = hypot(
                                first.previousPosition.x - second.previousPosition.x,
                                first.previousPosition.y - second.previousPosition.y
                            )
                            if (previousDistance > 0f) {
                                val zoom = currentDistance / previousDistance
                                val newScale = (scaleValue * zoom).coerceIn(1f, MAX_ZOOM)
                                scaleValue = newScale
                                offsetValue = if (newScale <= 1f) {
                                    Offset.Zero
                                } else {
                                    clamp(offsetValue.x, offsetValue.y, newScale)
                                }
                                updateHiRes(newScale)
                            }
                            pointers.fastForEach { it.consume() }
                        } else if (scaleValue > 1f) {
                            animationJob?.cancel()
                            val pointer = pointers[0]
                            if (!pointer.pressed) {
                                if (
                                    abs(flingVelocityX) > FLING_START_PX_PER_S ||
                                    abs(flingVelocityY) > FLING_START_PX_PER_S
                                ) {
                                    startFling()
                                }
                                flingVelocityX = 0f
                                flingVelocityY = 0f
                            } else if (pointer.positionChanged()) {
                                val dx = pointer.position.x - pointer.previousPosition.x
                                val dy = pointer.position.y - pointer.previousPosition.y
                                val now = System.nanoTime()
                                if (lastMoveTimeNanos != 0L) {

                                    val dtSeconds =
                                        ((now - lastMoveTimeNanos).coerceAtLeast(8_000_000L)) / 1_000_000_000f

                                    flingVelocityX = flingVelocityX * 0.65f + (dx / dtSeconds) * 0.35f
                                    flingVelocityY = flingVelocityY * 0.65f + (dy / dtSeconds) * 0.35f
                                }
                                lastMoveTimeNanos = now
                                offsetValue = clamp(
                                    offsetValue.x + dx,
                                    offsetValue.y + dy,
                                    scaleValue
                                )
                                pointer.consume()
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = if (usingHiRes) hiResModel ?: model else model,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {

                    scaleX = scaleValue
                    scaleY = scaleValue
                    translationX = offsetValue.x
                    translationY = offsetValue.y
                },
            contentScale = contentScale,

            loading = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingLoader(size = 34.dp)
                }
            },
            error = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BrokenImage,
                        contentDescription = "Image unavailable",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        )
    }
}
