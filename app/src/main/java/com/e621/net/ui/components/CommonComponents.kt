package com.e621.net.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.e621.net.R
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics

@Composable
fun LoadingIndicator(
    message: String = "Loading…",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            MorphingLoader()
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MorphingLoader(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    strokeWidth: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.primary
) {
    LoadingIndicator(
        modifier = modifier.size(size),
        color = color
    )

    @Suppress("UNUSED_EXPRESSION")
    strokeWidth
}
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier
) {
    val shape = LocalE6Shapes.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(Space.xxl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.md),
            modifier = Modifier
                .clip(shape.bentoPrimary)
                .background(SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container)
                .padding(Space.xxl)
        ) {
            Icon(
                imageVector = Icons.Filled.BrokenImage,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = currentHaptics
    val shape = LocalE6Shapes.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(Space.xxl),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.md),
            modifier = Modifier
                .clip(shape.bentoSecondary)
                .background(SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container)
                .padding(Space.xxl)
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                ExpressiveFilterChip(
                    label = "Retry",
                    selected = false,
                    accent = MaterialTheme.colorScheme.error,
                    onClick = {
                        haptics.thump()
                        onRetry()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailTopBar(
    title: String,
    onBackClick: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.88f)

    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
        },
        navigationIcon = {
            Box(
                modifier = Modifier
                    .padding(start = Space.md)
                    .size(40.dp)
                    .clip(CircleShape)
                    .expressiveClickable(pressState) {
                        haptics.tick()
                        onBackClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = SurfaceLevel.High.colors(MaterialTheme.colorScheme).container,
            scrolledContainerColor = SurfaceLevel.Highest.colors(MaterialTheme.colorScheme).container
        )
    )
}

@Composable
fun ActionButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean = false,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            activeColor.copy(alpha = 0.16f)
        } else {
            Color.Transparent
        },
        animationSpec = LocalE6Motion.current.effects<Color>(),
        label = "actionButtonContainer"
    )
    val tint by animateColorAsState(
        targetValue = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = LocalE6Motion.current.effects<Color>(),
        label = "actionButtonTint"
    )

    IconButton(
        onClick = onClick,
        modifier = modifier.clip(CircleShape).background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint
        )
    }
}

@Composable
fun PulsingFavoriteIcon(
    isFavorited: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = Dp.Unspecified,
    inactiveTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val motion = LocalE6Motion.current
    val colors = LocalE6Colors.current

    val pulse = remember { Animatable(1f) }

    LaunchedEffect(isFavorited) {
        if (motion.reduced) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        if (isFavorited) {
            pulse.snapTo(1.45f)
        }
        pulse.animateTo(1f, motion.pressBouncy)
    }

    val tint by animateColorAsState(
        targetValue = if (isFavorited) colors.favorite else inactiveTint,
        animationSpec = motion.effects<Color>(),
        label = "favoriteTint"
    )

    Icon(
        imageVector = if (isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        contentDescription = if (isFavorited) "Remove from favorites" else "Add to favorites",
        tint = tint,
        modifier = modifier
            .then(if (size != Dp.Unspecified) Modifier.size(size) else Modifier)
            .graphicalScale(pulse.value)
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null
) {
    Column(modifier = modifier) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        if (supporting != null) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.xxs)
            )
        }
        Spacer(modifier = Modifier.height(Space.sm))
    }
}
