package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.R
import com.e621.net.ui.BlacklistPreset
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.BentoInfoCell
import com.e621.net.ui.components.BentoOrder
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.theme.eyebrow
import com.e621.net.ui.viewmodel.SetupViewModel

private const val SETUP_STEPS = 3

@Composable
fun SetupScreen(
    onDone: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel()
) {
    val ratingFilter by viewModel.ratingFilter.collectAsStateWithLifecycle()
    val safeMode by viewModel.safeMode.collectAsStateWithLifecycle()
    val preset by viewModel.preset.collectAsStateWithLifecycle()

    var step by rememberSaveable { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }
    val haptics = currentHaptics
    val motion = LocalE6Motion.current

    Surface(color = MaterialTheme.colorScheme.surface) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(horizontal = Space.xl, vertical = Space.lg)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(RadiusFullPercent))
                            .clickable(enabled = !finishing) { viewModel.skip(onDone) }
                            .padding(horizontal = Space.md, vertical = Space.sm)
                    )
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        fadeIn(motion.phaseFade) togetherWith fadeOut(motion.phaseFadeOut)
                    },
                    label = "setupStep",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { index ->
                    when (index) {
                        0 -> WelcomeStep()
                        1 -> ContentStep(
                            ratingFilter = ratingFilter,
                            safeMode = safeMode,
                            onRating = viewModel::setRatingFilter,
                            onSafeMode = viewModel::setSafeMode
                        )

                        else -> BlacklistStep(preset = preset, onSelect = viewModel::selectPreset)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Space.lg),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(SETUP_STEPS) { index ->
                        val active = index == step
                        Box(
                            modifier = Modifier
                                .padding(horizontal = Space.xxs)
                                .size(width = if (active) 22.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    }
                                )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    if (step > 0) {
                        ExpressiveFilterChip(
                            label = "Back",
                            selected = false,
                            onClick = { if (!finishing) step -= 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ExpressiveFilterChip(
                        label = if (step == SETUP_STEPS - 1) "Start browsing" else "Continue",
                        selected = true,
                        onClick = {
                            if (finishing) return@ExpressiveFilterChip
                            haptics.thump()
                            if (step == SETUP_STEPS - 1) finishing = true else step += 1
                        },
                        modifier = Modifier.weight(if (step > 0) 2f else 1f)
                    )
                }
            }

            if (finishing) {
                val ripple = remember { Animatable(0f) }
                val rippleColor = MaterialTheme.colorScheme.primary
                LaunchedEffect(Unit) {
                    ripple.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                    viewModel.finish(onDone)
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = rippleColor,
                        radius = ripple.value * size.maxDimension * 1.2f,
                        center = Offset(size.width / 2f, size.height - 96.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {

        Box(
            modifier = Modifier
                .size(136.dp)
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.launcher_logo),
                contentDescription = "E621",
                modifier = Modifier.size(104.dp)
            )
        }
        Text(
            text = "E621",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = Space.lg)
        )
        Text(
            text = "An unofficial client for e621.net. Browse, read comics and keep your favourites.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.sm)
        )

        BentoCell(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Space.xl),
            level = SurfaceLevel.Low
        ) {
            WelcomeLine("Browse without an account", "Sign in for favourites, votes and comments")
            WelcomeLine("Comics have a reader", "Open a pool from any post and read it in order")
            WelcomeLine("Everything is in Settings", "Ratings, blacklist, theme and cache")
        }
    }
}

@Composable
private fun WelcomeLine(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(vertical = Space.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ContentStep(
    ratingFilter: String,
    safeMode: Boolean,
    onRating: (String) -> Unit,
    onSafeMode: (Boolean) -> Unit
) {
    val options = listOf(
        "all" to "Everything",
        "safe_questionable" to "Safe + Questionable",
        "safe_only" to "Safe only"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = Space.lg)
    ) {
        Text(
            text = "What do you want to see?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Applies to every list in the app. Change it any time in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.xs)
        )

        options.forEach { (key, label) ->
            ExpressiveFilterChip(
                label = label,
                selected = ratingFilter == key,
                onClick = { onRating(key) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.sm)
            )
        }

        BentoInfoCell(
            title = "Safe mode",
            subtitle = "Force safe ratings everywhere, even with a looser filter",
            eyebrow = "Extra",
            level = SurfaceLevel.Low,
            order = BentoOrder.Middle,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Space.lg),
            trailing = {
                Switch(checked = safeMode, onCheckedChange = onSafeMode)
            }
        )
    }
}

@Composable
private fun BlacklistStep(
    preset: BlacklistPreset,
    onSelect: (BlacklistPreset) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = Space.lg)
    ) {
        Text(
            text = "Filters",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Pick a starting blacklist. You can add your own tags any time in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.xs)
        )

        BlacklistPreset.entries.forEach { option ->
            val selected = option == preset
            BentoInfoCell(
                title = option.label,
                subtitle = option.description,
                level = if (selected) SurfaceLevel.High else SurfaceLevel.Low,
                order = BentoOrder.Middle,
                onClick = { onSelect(option) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.sm),
                trailing = {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }

        if (preset.tags.isNotEmpty()) {
            Text(
                text = "Hides: ${preset.tagSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.md)
            )
        }
    }
}
