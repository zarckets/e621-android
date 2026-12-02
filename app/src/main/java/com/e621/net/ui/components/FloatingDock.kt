package com.e621.net.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.e621.net.ui.theme.Dock
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.currentHaptics

enum class DockVisibility { Visible, Hidden }

const val DOCK_DIRECTION_THRESHOLD_PX = 24f

fun resolveDockVisibility(
    current: DockVisibility,
    deltaY: Float,
    threshold: Float = DOCK_DIRECTION_THRESHOLD_PX
): DockVisibility = when {

    deltaY > threshold && current != DockVisibility.Hidden -> DockVisibility.Hidden

    deltaY < -(threshold / 2f) -> DockVisibility.Visible
    else -> current
}

@Immutable
class DockVisibilityState internal constructor(
    private val visibility: MutableState<DockVisibility>,
    private val pendingDelta: MutableFloatState
) {
    val value: DockVisibility get() = visibility.value

    fun onScrolled(deltaY: Float, threshold: Float = DOCK_DIRECTION_THRESHOLD_PX) {
        pendingDelta.floatValue += deltaY
        val accumulated = pendingDelta.floatValue
        if (kotlin.math.abs(accumulated) < threshold) return
        visibility.value = resolveDockVisibility(visibility.value, accumulated, threshold)
        pendingDelta.floatValue = 0f
    }

    fun reveal() {
        visibility.value = DockVisibility.Visible
        pendingDelta.floatValue = 0f
    }

    fun hide() {
        visibility.value = DockVisibility.Hidden
        pendingDelta.floatValue = 0f
    }
}

@Composable
fun rememberDockVisibility(initial: DockVisibility = DockVisibility.Visible): DockVisibilityState {
    val visibility = remember { mutableStateOf(initial) }
    val pendingDelta = remember { mutableFloatStateOf(0f) }
    return remember(visibility, pendingDelta) {
        DockVisibilityState(visibility, pendingDelta)
    }
}

@Immutable
data class DockItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean = false,
    val onClick: () -> Unit = {}
)

@Composable
fun FloatingDock(
    items: List<DockItem>,
    modifier: Modifier = Modifier,
    visibility: DockVisibility = DockVisibility.Visible
) {
    val navigationInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val motion = LocalE6Motion.current
    val bottomMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        (Dock.bottomMargin + navigationInset).roundToPx()
    }

    AnimatedVisibility(
        visible = visibility == DockVisibility.Visible,
        enter = slideInVertically(
            animationSpec = motion.spatial<IntOffset>(),
            initialOffsetY = { height -> height + bottomMarginPx }
        ) + fadeIn(motion.phaseFade),
        exit = slideOutVertically(
            animationSpec = motion.spatial<IntOffset>(),
            targetOffsetY = { height -> height + bottomMarginPx }
        ) + fadeOut(motion.phaseFadeOut),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Dock.bottomMargin + navigationInset),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items.forEach { item ->
                        DockTab(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTab(item: DockItem) {
    val haptics = currentHaptics
    val motion = LocalE6Motion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pop = remember { Animatable(1f) }
    val pressScale = remember { Animatable(1f) }

    LaunchedEffect(item.selected) {
        if (item.selected && !motion.reduced) {
            pop.snapTo(0.62f)
            pop.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else if (item.selected) {
            pop.snapTo(1f)
        }
    }

    LaunchedEffect(interactionSource, motion.reduced) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press ->
                    pressScale.animateTo(if (motion.reduced) 1f else 0.9f, motion.pressBouncy)

                is PressInteraction.Release, is PressInteraction.Cancel ->
                    pressScale.animateTo(1f, motion.pressBouncy)

                else -> Unit
            }
        }
    }

    Surface(
        shape = CircleShape,
        color = if (item.selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab
            ) {
                if (!item.selected) haptics.tick()
                item.onClick()
            }
            .clip(CircleShape)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (item.selected) 15.dp else 13.dp,
                vertical = 13.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                contentDescription = if (item.selected) null else item.label,
                tint = if (item.selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
            )
            AnimatedVisibility(
                visible = item.selected,
                enter = expandHorizontally(motion.spatial()) + fadeIn(motion.phaseFade),
                exit = shrinkHorizontally(motion.spatial()) + fadeOut(motion.phaseFadeOut)
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ActionRail(
    items: List<DockItem>,
    modifier: Modifier = Modifier
) {
    val haptics = currentHaptics
    val motion = LocalE6Motion.current

    Surface(
        shape = RoundedCornerShape(com.e621.net.ui.theme.RadiusExtraLargeIncreased),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 8.dp,
        modifier = modifier.wrapContentWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items.forEach { item ->
                val interactionSource = remember { MutableInteractionSource() }
                val pressScale = remember { Animatable(1f) }
                LaunchedEffect(interactionSource, motion.reduced) {
                    interactionSource.interactions.collect { interaction ->
                        when (interaction) {
                            is PressInteraction.Press -> pressScale.animateTo(
                                if (motion.reduced) 1f else 0.9f,
                                motion.pressBouncy
                            )

                            is PressInteraction.Release, is PressInteraction.Cancel ->
                                pressScale.animateTo(1f, motion.pressBouncy)

                            else -> Unit
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = pressScale.value
                            scaleY = pressScale.value
                        }
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button
                        ) {
                            haptics.tick()
                            item.onClick()
                        }
                        .padding(horizontal = Space.sm, vertical = Space.xs)
                ) {
                    Icon(
                        imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = if (item.selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
