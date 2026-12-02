package com.e621.net.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.e621.net.ui.theme.Dock
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.RadiusMedium
import com.e621.net.ui.theme.RadiusSmall
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.theme.eyebrow

@Composable
fun statusBarPadding(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

@Composable
fun navigationBarPadding(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
fun dockContentPadding(extra: Dp = Space.xxl): PaddingValues {
    val navigationInset = navigationBarPadding()
    return PaddingValues(
        start = Space.lg,
        end = Space.lg,
        top = Space.sm,
        bottom = Dock.height + Dock.bottomMargin + navigationInset + extra
    )
}

@Composable
fun detailContentPadding(extra: Dp = Space.xxl): PaddingValues {
    val navigationInset = navigationBarPadding()
    return PaddingValues(
        start = Space.lg,
        end = Space.lg,
        top = Space.sm,
        bottom = navigationInset + extra
    )
}

@Composable
fun GlassTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScopeActions.() -> Unit = {}
) {
    val titleIndent = if (navigationIcon != null) 40.dp + Space.sm else 0.dp

    Column(
        modifier = modifier
            .fillMaxWidth()

            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Space.lg)
            .padding(vertical = Space.sm)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            navigationIcon?.invoke()

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (navigationIcon != null) Space.sm else 0.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.sm)
            ) {
                RowScopeActions.actions()
            }
        }

        subtitle?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = titleIndent, top = Space.xxs)
            )
        }
    }
}

object RowScopeActions

@Composable
fun GlassActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    size: Dp = 40.dp
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.86f, enabled = enabled)
    val containerColor by animateColorAsStateCompat(
        target = when {
            active -> activeColor.copy(alpha = 0.22f)

            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "glassActionContainer"
    )
    val tint by animateColorAsStateCompat(
        target = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            active -> activeColor
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "glassActionTint"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(RadiusFullPercent))
            .background(containerColor)
            .expressiveClickable(pressState, enabled = enabled) {
                haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun animateColorAsStateCompat(target: Color, label: String): State<Color> =
    animateColorAsState(
        targetValue = target,
        animationSpec = LocalE6Motion.current.effects<Color>(),
        label = label
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveBottomSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    skipPartiallyExpanded: Boolean = true,
    content: @Composable () -> Unit
) {
    val sheetState = rememberBottomSheetStateCompat(skipPartiallyExpanded)
    val shapes = LocalE6Shapes.current

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
        shape = shapes.sheet,
        containerColor = SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = Dock.scrimAlpha),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = Space.md, bottom = Space.sm)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(RadiusFullPercent))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.xl)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = Space.xxs)
                        )
                    }
                }

                val closePress = rememberPressScaleState(pressedScale = 0.86f)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(RadiusFullPercent))
                        .expressiveClickable(closePress) { onDismissRequest() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()

                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Space.xxl)
            ) {
                Spacer1(Space.sm)
                content()
            }
        }
    }
}

@Composable
private fun Spacer1(height: Dp) {
    Box(modifier = Modifier.height(height))
}

@Composable
fun SheetSection(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null
) {
    Column(modifier = modifier.padding(top = Space.lg, bottom = Space.sm)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.eyebrow,
            color = MaterialTheme.colorScheme.primary
        )
        supporting?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.xxs)
            )
        }
    }
}

@Composable
fun SheetActionRow(
    confirmLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    dismissLabel: String = "Cancel",
    enabled: Boolean = true
) {
    val haptics = currentHaptics
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Space.xl),
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        if (onDismiss == null) {

            ExpressiveFilterChip(
                label = confirmLabel,
                selected = true,
                enabled = enabled,
                onClick = {
                    haptics.thump()
                    onConfirm()
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Box(modifier = Modifier.weight(1f)) {
                ExpressiveFilterChip(
                    label = dismissLabel,
                    selected = false,
                    onClick = {
                        haptics.hold()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                ExpressiveFilterChip(
                    label = confirmLabel,
                    selected = true,
                    enabled = enabled,
                    onClick = {
                        haptics.thump()
                        onConfirm()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun SegmentedPillSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val motion = LocalE6Motion.current
    val haptics = currentHaptics
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusMedium))
            .background(SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == safeIndex
            val pressState = rememberPressScaleState(pressedScale = 0.94f)
            val scale by animateFloatAsState(
                targetValue = if (selected) 1f else 0.98f,
                animationSpec = motion.spatial<Float>(),
                label = "segmentScale"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(RadiusSmall))
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            Color.Transparent
                        }
                    )
                    .expressiveClickable(pressState) {
                        if (!selected) {
                            haptics.tick()
                            onSelect(index)
                        }
                    }
                    .padding(vertical = Space.sm, horizontal = Space.sm)
                    .graphicalScale(scale),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ExpressiveSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    dockAware: Boolean = true
) {
    val bottom = if (dockAware) {
        Dock.height + Dock.bottomMargin + navigationBarPadding()
    } else {

        Space.lg + navigationBarPadding()
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.lg, end = Space.lg, bottom = bottom)
    ) {
        SnackbarHost(hostState = hostState)
    }
}

@Composable
fun CountPill(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = SurfaceLevel.High.colors(MaterialTheme.colorScheme).container
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusFullPercent))
            .background(containerColor)
            .padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedCount(
                value = value,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                formatter = ::formatCount
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SuccessPill(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalE6Colors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusFullPercent))
            .background(colors.ratingSafeContainer)
            .padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = colors.ratingSafe,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.ratingSafe
        )
    }
}

@Composable
fun ScrollToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.86f)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(LocalE6Motion.current.phaseFade) +
            scaleIn(LocalE6Motion.current.pressBouncy, initialScale = 0.8f),
        exit = fadeOut(LocalE6Motion.current.phaseFadeOut) +
            scaleOut(LocalE6Motion.current.pressBouncy, targetScale = 0.8f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(RadiusMedium),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 8.dp
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .expressiveClickable(pressState) {
                        haptics.tick()
                        onClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Scroll to top",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun <T> rememberLatest(value: T): T = rememberUpdatedState(value).value

@Suppress("DEPRECATION")
@Composable
private fun rememberBottomSheetStateCompat(skipPartiallyExpanded: Boolean) =
    rememberModalBottomSheetState(
        skipPartiallyExpanded = skipPartiallyExpanded
    )
