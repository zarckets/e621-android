package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.CategoryPillChip
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.ExpressiveSnackbarHost
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.rememberNotificationPermission
import com.e621.net.ui.components.detailContentPadding
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.data.local.WatchedTagEntity
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.theme.colors
import com.e621.net.ui.viewmodel.SubscriptionsViewModel
import com.e621.net.ui.TagCategory
import com.e621.net.ui.TagUi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    onBackClick: () -> Unit,
    viewModel: SubscriptionsViewModel = hiltViewModel()
) {
    val watchedTags by viewModel.watchedTags.collectAsStateWithLifecycle()
    val checking by viewModel.checking.collectAsStateWithLifecycle()
    val adding by viewModel.adding.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var draft by remember { mutableStateOf("") }
    val haptics = currentHaptics
    val permission = rememberNotificationPermission()

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Subscriptions",
            subtitle = when {
                watchedTags.isEmpty() -> "No subscriptions yet"
                else -> "${watchedTags.size} watched"
            },
            navigationIcon = {
                GlassActionButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBackClick
                )
            },
            actions = {
                GlassActionButton(
                    icon = Icons.Filled.Refresh,
                    contentDescription = "Check now",
                    onClick = {
                        haptics.tick()
                        viewModel.checkNow()
                    },
                    enabled = !checking
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = detailContentPadding(),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            item(key = "add") {
                SubscriptionAddBar(
                    value = draft,
                    busy = adding,
                    onValueChange = { draft = it },
                    onSubmit = {
                        if (draft.isNotBlank()) {
                            haptics.thump()
                            val tag = draft.trim()

                            permission.ensureGranted { granted ->
                                if (granted) {
                                    viewModel.addTag(tag)
                                    draft = ""
                                } else {
                                    viewModel.permissionDenied()
                                }
                            }
                        }
                    }
                )
            }

            item(key = "checking") {
                AnimatedVisibility(visible = checking) {
                    BentoCell(
                        modifier = Modifier.fillMaxWidth(),
                        level = SurfaceLevel.Base,
                        border = true
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MorphingLoader(size = 24.dp, strokeWidth = 3.dp)
                            Text(
                                text = "Checking for new posts…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = Space.md)
                            )
                        }
                    }
                }
            }

            if (watchedTags.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        message = "Subscribe to an artist or tag and the app will notify you when they post."
                    )
                }
            } else {
                items(items = watchedTags, key = { it.tag }) { entry ->
                    SubscriptionRow(
                        entry = entry,
                        onRemove = {
                            haptics.hold()
                            viewModel.remove(entry.tag)
                        }
                    )
                }
            }
        }
        }
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            ExpressiveSnackbarHost(
                hostState = snackbarHostState,
                dockAware = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SubscriptionAddBar(
    value: String,
    busy: Boolean,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RadiusFullPercent))
                .background(SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container)
                .padding(horizontal = Space.md, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                enabled = !busy,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Artist or tag",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (value.isNotBlank() && !busy) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    )
                    .expressiveClickable(
                        rememberPressScaleState(pressedScale = 0.86f),
                        enabled = value.isNotBlank() && !busy
                    ) { onSubmit() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Subscribe",
                    tint = if (value.isNotBlank() && !busy) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SubscriptionRow(
    entry: WatchedTagEntity,
    onRemove: () -> Unit
) {
    BentoCell(
        modifier = Modifier.fillMaxWidth(),
        level = SurfaceLevel.Low
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WATCHED",
                    style = MaterialTheme.typography.badge,
                    color = MaterialTheme.colorScheme.primary
                )
                Box(modifier = Modifier.padding(top = Space.xs)) {
                    CategoryPillChip(
                        tag = TagUi(name = entry.tag, category = TagCategory.ARTIST)
                    )
                }
                Text(

                    text = entry.lastPostId?.let { "Baseline post #$it" }
                        ?: "Baseline not established yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Space.xs)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .expressiveClickable(rememberPressScaleState(pressedScale = 0.86f)) {
                        onRemove()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Unsubscribe from ${entry.tag}",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
