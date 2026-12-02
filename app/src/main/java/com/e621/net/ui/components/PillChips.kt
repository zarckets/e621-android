package com.e621.net.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.e621.net.ui.Rating
import com.e621.net.ui.TagCategory
import com.e621.net.ui.TagUi
import com.e621.net.ui.theme.Chip
import com.e621.net.ui.theme.E6ExtendedColors
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.RadiusSmall
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.theme.badge

@Composable
fun TagCategory.accentColor(): Color {
    val colors = LocalE6Colors.current
    return when (this) {
        TagCategory.ARTIST -> colors.tagArtist
        TagCategory.CHARACTER -> colors.tagCharacter
        TagCategory.COPYRIGHT -> colors.tagCopyright
        TagCategory.SPECIES -> colors.tagSpecies
        TagCategory.GENERAL -> colors.tagGeneral
        TagCategory.META -> colors.tagMeta
        TagCategory.LORE -> colors.tagLore
        TagCategory.INVALID -> colors.tagInvalid
    }
}

@Composable
fun TagCategory.containerColor(): Color {
    val colors = LocalE6Colors.current
    return when (this) {
        TagCategory.ARTIST -> colors.tagArtistContainer
        TagCategory.CHARACTER -> colors.tagCharacterContainer
        TagCategory.COPYRIGHT -> colors.tagCopyrightContainer
        TagCategory.SPECIES -> colors.tagSpeciesContainer
        TagCategory.GENERAL -> colors.tagGeneralContainer
        TagCategory.META -> colors.tagMetaContainer
        TagCategory.LORE -> colors.tagLoreContainer
        TagCategory.INVALID -> colors.tagInvalidContainer
    }
}

val Rating.shorthand: String
    get() = when (this) {
        Rating.SAFE -> "S"
        Rating.QUESTIONABLE -> "Q"
        Rating.EXPLICIT -> "E"
    }

@Composable
fun CategoryPillChip(
    tag: TagUi,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null
) {
    val accent = tag.category.accentColor()
    val container = tag.category.containerColor()
    val shape = RoundedCornerShape(RadiusFullPercent)
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.94f, enabled = onClick != null)

    val chipModifier = modifier
        .pressScale(pressState)
        .clip(shape)
        .background(container)
        .padding(
            horizontal = Chip.horizontalPadding,
            vertical = Space.xs
        )
        .then(
            if (onClick == null) {
                Modifier
            } else {
                Modifier.clickable(
                    interactionSource = pressState.interactionSource,
                    indication = null
                ) {
                    haptics.tick()
                    onClick()
                }
            }
        )

    Row(
        modifier = chipModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Chip.iconGap)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(Chip.iconSize)
            )
        }
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ExpressiveFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true
) {
    val motion = LocalE6Motion.current
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.94f, enabled = enabled)
    val shape = RoundedCornerShape(RadiusFullPercent)

    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            tonalContainerColor(accent, 0.26f)
        } else {

            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = motion.effects<Color>(),
        label = "filterChipContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            selected -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motion.effects<Color>(),
        label = "filterChipContent"
    )

    Row(
        modifier = modifier
            .pressScale(pressState)
            .clip(shape)
            .background(containerColor)
            .clickable(
                interactionSource = pressState.interactionSource,
                indication = null,
                enabled = enabled
            ) {
                haptics.tick()
                onClick()
            }
            .padding(
                start = if (icon != null || selected) Chip.horizontalPadding else Space.md,
                end = Chip.horizontalPadding,
                top = Space.sm,
                bottom = Space.sm
            ),
        verticalAlignment = Alignment.CenterVertically,

        horizontalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterHorizontally)
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(motion.spatial()) + fadeIn(motion.phaseFade),
            exit = shrinkHorizontally(motion.spatial()) + fadeOut(motion.phaseFadeOut)
        ) {
            Icon(
                imageVector = icon ?: Icons.Filled.Check,
                contentDescription = null,
                tint = if (enabled) accent else accent.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TagFilterChip(
    tag: TagUi,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressiveFilterChip(
        label = tag.name,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        icon = Icons.Filled.Check,
        accent = tag.category.accentColor()
    )
}

@Composable
fun CategoryPillChipGroup(
    tags: List<TagUi>,
    modifier: Modifier = Modifier,
    maxChips: Int = 12,
    onTagClick: ((String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = Space.lg)
) {
    val visible = if (tags.size > maxChips) tags.subList(0, maxChips) else tags
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        items(
            count = visible.size,
            key = { index -> visible[index].name }
        ) { index ->
            val tag = visible[index]
            CategoryPillChip(
                tag = tag,
                onClick = onTagClick?.let { callback -> { callback(tag.name) } }
            )
        }
    }
}

@Composable
fun PillChipFlow(
    tags: List<TagUi>,
    modifier: Modifier = Modifier,
    maxChips: Int = 12,
    onTagClick: ((String) -> Unit)? = null
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        tags.take(maxChips).forEach { tag ->
            CategoryPillChip(
                tag = tag,
                onClick = onTagClick?.let { callback -> { callback(tag.name) } }
            )
        }
    }
}

@Composable
fun MetricPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.82f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    animatedValue: Int? = null
) {
    Row(
        modifier = modifier

            .clip(RoundedCornerShape(RadiusSmall))
            .background(containerColor)
            .padding(horizontal = Space.sm, vertical = Space.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xxs)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
        }
        if (animatedValue != null) {
            AnimatedCount(
                value = animatedValue,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                formatter = { it.toString() }
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RatingPill(
    rating: Rating,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors: E6ExtendedColors = LocalE6Colors.current
    val accent = when (rating) {
        Rating.SAFE -> colors.ratingSafe
        Rating.QUESTIONABLE -> colors.ratingQuestionable
        Rating.EXPLICIT -> colors.ratingExplicit
    }
    val container = when (rating) {
        Rating.SAFE -> colors.ratingSafeContainer
        Rating.QUESTIONABLE -> colors.ratingQuestionableContainer
        Rating.EXPLICIT -> colors.ratingExplicitContainer
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusSmall))
            .background(container)
            .padding(
                horizontal = if (compact) Space.sm else Chip.horizontalPadding,
                vertical = Space.xxs
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xxs)
    ) {
        Text(
            text = rating.shorthand,
            style = MaterialTheme.typography.badge,
            color = accent
        )
        if (!compact) {
            Text(
                text = rating.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ExpandPillChip(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalE6Motion.current
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.94f)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.spatial(),
        label = "expandPillRotation"
    )

    Row(
        modifier = modifier
            .pressScale(pressState)
            .clip(RoundedCornerShape(RadiusFullPercent))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(
                interactionSource = pressState.interactionSource,
                indication = null
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = Chip.horizontalPadding, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .rotate(rotation)
        )
    }
}

@Composable
fun RecentSearchPill(
    query: String,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.94f)
    Row(
        modifier = modifier
            .pressScale(pressState)
            .clip(RoundedCornerShape(RadiusFullPercent))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(
                interactionSource = pressState.interactionSource,
                indication = null
            ) {
                haptics.tick()
                onClick()
            }
            .padding(start = Space.md, end = if (onRemove != null) Space.xs else Space.md, top = Space.sm, bottom = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Text(
            text = query,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (onRemove != null) {
            val removeSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(RadiusFullPercent))
                    .clickable(
                        interactionSource = removeSource,
                        indication = null
                    ) {
                        haptics.hold()
                        onRemove()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove $query",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
