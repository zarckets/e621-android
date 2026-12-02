package com.e621.net.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.e621.net.ui.theme.Bento
import com.e621.net.ui.theme.E6Shapes
import com.e621.net.ui.theme.E6ShapesDefaults
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics

enum class BentoCellPosition {

    Solo,

    Leading,

    Trailing,

    RowStart,

    RowEnd,

    RowMiddle
}

enum class BentoOrder { First, Middle, Last }

fun bentoShapeFor(
    position: BentoCellPosition = BentoCellPosition.Solo,
    order: BentoOrder = BentoOrder.First,
    shapes: E6Shapes = E6ShapesDefaults
): CornerBasedShape = when (position) {
    BentoCellPosition.Solo -> when (order) {
        BentoOrder.First -> shapes.bentoPrimary
        BentoOrder.Last -> shapes.bentoSecondary
        BentoOrder.Middle -> shapes.bentoCell
    }

    BentoCellPosition.Leading -> when (order) {
        BentoOrder.Last -> shapes.bentoCell
        else -> shapes.bentoPrimary
    }

    BentoCellPosition.Trailing -> when (order) {
        BentoOrder.First -> shapes.bentoCell
        else -> shapes.bentoSecondary
    }

    BentoCellPosition.RowStart -> shapes.bentoPrimary
    BentoCellPosition.RowEnd -> shapes.bentoSecondary
    BentoCellPosition.RowMiddle -> shapes.bentoCellCompact
}

@Composable
fun BentoCell(
    modifier: Modifier = Modifier,
    level: SurfaceLevel = SurfaceLevel.Base,
    position: BentoCellPosition = BentoCellPosition.Solo,
    order: BentoOrder = BentoOrder.First,
    onClick: (() -> Unit)? = null,
    hapticsOnPress: Boolean = true,
    contentPadding: Dp = Bento.cellPadding,
    border: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = level.colors(MaterialTheme.colorScheme)
    val shape = bentoShapeFor(position, order, LocalE6Shapes.current)
    val pressState = rememberPressScaleState(pressedScale = 0.96f, enabled = onClick != null)
    val haptics = currentHaptics

    val surface = modifier
        .clip(shape)
        .background(colors.container)
        .then(
            if (border) {
                Modifier.border(
                    width = 1.dp,
                    color = colors.outline.copy(alpha = 0.55f),
                    shape = shape
                )
            } else {
                Modifier
            }
        )

    if (onClick != null) {
        Column(
            modifier = surface
                .expressiveClickable(pressState) {
                    if (hapticsOnPress) haptics.tick()
                    onClick()
                }
                .padding(contentPadding),
            content = content
        )
    } else {
        Column(
            modifier = surface.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun BentoStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    level: SurfaceLevel = SurfaceLevel.Base,
    position: BentoCellPosition = BentoCellPosition.Solo,
    order: BentoOrder = BentoOrder.First,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null
) {
    BentoCell(
        modifier = modifier,
        level = level,
        position = position,
        order = order,
        onClick = onClick
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun BentoInfoCell(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrow: String? = null,
    level: SurfaceLevel = SurfaceLevel.Base,
    position: BentoCellPosition = BentoCellPosition.Solo,
    order: BentoOrder = BentoOrder.First,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    BentoCell(
        modifier = modifier,
        level = level,
        position = position,
        order = order,
        onClick = onClick
    ) {
        eyebrow?.let { label ->
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accent ?: MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(Space.xs))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = Space.xxs)
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun BentoPair(
    modifier: Modifier = Modifier,
    leadingLevel: SurfaceLevel = SurfaceLevel.Base,
    trailingLevel: SurfaceLevel = SurfaceLevel.Base,
    gap: Dp = Bento.cellGap,
    leading: @Composable ColumnScope.() -> Unit,
    trailing: @Composable ColumnScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        BentoCell(
            modifier = Modifier.weight(1f),
            level = leadingLevel,
            position = BentoCellPosition.Leading,
            order = BentoOrder.First,
            content = leading
        )
        BentoCell(
            modifier = Modifier.weight(1f),
            level = trailingLevel,
            position = BentoCellPosition.Trailing,
            order = BentoOrder.Last,
            content = trailing
        )
    }
}

@Immutable
class BentoRowCell(
    val weight: Float = 1f,
    val level: SurfaceLevel? = null,
    val onClick: (() -> Unit)? = null,
    val content: @Composable ColumnScope.() -> Unit
)

@Composable
fun BentoRow(
    modifier: Modifier = Modifier,
    level: SurfaceLevel = SurfaceLevel.Base,
    gap: Dp = Bento.cellGap,
    cells: List<BentoRowCell>
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        cells.forEachIndexed { index, cell ->
            BentoCell(
                modifier = Modifier.weight(cell.weight),
                level = cell.level ?: level,
                position = if (index == 0) BentoCellPosition.RowStart else BentoCellPosition.RowEnd,
                order = when (index) {
                    0 -> BentoOrder.First
                    cells.lastIndex -> BentoOrder.Last
                    else -> BentoOrder.Middle
                },
                onClick = cell.onClick,
                content = cell.content
            )
        }
    }
}

@Composable
fun BentoMetaPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = modifier.padding(horizontal = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xxs)
    ) {
        if (icon != null) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BentoMessageCell(
    headline: String,
    supporting: String? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    level: SurfaceLevel = SurfaceLevel.Low,
    position: BentoCellPosition = BentoCellPosition.Solo,
    order: BentoOrder = BentoOrder.First
) {
    BentoCell(
        modifier = modifier,
        level = level,
        position = position,
        order = order
    ) {
        if (icon != null) {
            androidx.compose.material3.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(Space.sm))
        }
        Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (supporting != null) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.xs)
            )
        }
    }
}

@Composable
fun BentoSpacer(height: Dp = Space.sm) {
    Box(modifier = Modifier.height(height))
}
