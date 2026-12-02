package com.e621.net.ui.screen

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.diagnostics.DiagnosticLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import com.e621.net.ui.RatingFilter
import com.e621.net.ui.TagCategory
import com.e621.net.ui.TagUi
import com.e621.net.ui.ThemeMode
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.BentoInfoCell
import com.e621.net.ui.components.BentoOrder
import com.e621.net.ui.components.CategoryPillChip
import com.e621.net.ui.components.ExpressiveBottomSheet
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.SegmentedPillSwitch
import com.e621.net.ui.components.SheetActionRow
import com.e621.net.ui.components.SheetSection
import com.e621.net.ui.components.accentColor
import com.e621.net.ui.components.detailContentPadding
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.RadiusSmall
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.viewmodel.SettingsViewModel

private enum class SettingsSheet { Theme, Rating, Blacklist, None }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onSubscriptionsClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()
    val reducedMotion by viewModel.reducedMotion.collectAsStateWithLifecycle()
    val ratingFilter by viewModel.ratingFilter.collectAsStateWithLifecycle()
    val showImages by viewModel.showImages.collectAsStateWithLifecycle()
    val showVideos by viewModel.showVideos.collectAsStateWithLifecycle()
    val showGifs by viewModel.showGifs.collectAsStateWithLifecycle()
    val safeMode by viewModel.safeMode.collectAsStateWithLifecycle()
    val blacklist by viewModel.blacklist.collectAsStateWithLifecycle()
    val totalSent by viewModel.totalSent.collectAsStateWithLifecycle()
    val totalReceived by viewModel.totalReceived.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheBytes.collectAsStateWithLifecycle()
    val clearing by viewModel.clearing.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptics = currentHaptics
    val scope = rememberCoroutineScope()
    var sheet by rememberSaveable { mutableStateOf(SettingsSheet.None) }

    LaunchedEffect(Unit) { viewModel.refreshCacheSize() }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Settings",
            navigationIcon = {
                GlassActionButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBackClick
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = detailContentPadding(),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item(key = "appearance") {
                BentoCell(
                    modifier = Modifier.fillMaxWidth(),
                    level = SurfaceLevel.Base
                ) {
                    Text(
                        text = "APPEARANCE",
                        style = MaterialTheme.typography.badge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SegmentedPillSwitch(
                        options = ThemeMode.entries.map { it.label },
                        selectedIndex = ThemeMode.entries.indexOfFirst { it.name.equals(themeMode, true) }
                            .coerceAtLeast(0),
                        onSelect = { index ->
                            viewModel.setThemeMode(ThemeMode.entries[index].name.lowercase())
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic color",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Use the wallpaper palette (Android 12+)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = dynamicColors,
                            onCheckedChange = viewModel::setDynamicColors,
                            colors = SwitchDefaults.colors()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Less motion",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Settle springs and drop decorative animation. " +
                                    "The system animation scale is honoured either way.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reducedMotion,
                            onCheckedChange = viewModel::setReducedMotion,
                            colors = SwitchDefaults.colors()
                        )
                }
                    }
            }

            item(key = "content") {
                BentoCell(
                    modifier = Modifier.fillMaxWidth(),
                    level = SurfaceLevel.Low
                ) {
                    Text(
                        text = "CONTENT",
                        style = MaterialTheme.typography.badge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BentoInfoCell(
                                title = "Rating filter",
                                subtitle = RatingFilter.entries
                                    .firstOrNull { it.name.lowercase().contains(ratingFilter) }
                                    ?.label
                                    ?: "All",
                                eyebrow = "Show",
                                level = SurfaceLevel.High,
                                order = BentoOrder.First,
                                onClick = { sheet = SettingsSheet.Rating }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            BentoInfoCell(
                                title = "Blacklist",
                                subtitle = if (blacklist.isEmpty()) {
                                    "No hidden tags"
                                } else {
                                    "${blacklist.size} hidden"
                                },
                                eyebrow = "Filter",
                                level = SurfaceLevel.High,
                                order = BentoOrder.Last,
                                onClick = { sheet = SettingsSheet.Blacklist }
                            )
                        }
                    }
                    BentoInfoCell(
                        title = "Images",
                        subtitle = "Show still images in feeds",
                        level = SurfaceLevel.High,
                        order = BentoOrder.Middle,
                        trailing = {
                            Switch(
                                checked = showImages,
                                onCheckedChange = viewModel::setShowImages,
                                colors = SwitchDefaults.colors()
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm)
                    )
                    BentoInfoCell(
                        title = "Videos",
                        subtitle = "Show video posts in feeds",
                        level = SurfaceLevel.High,
                        order = BentoOrder.Middle,
                        trailing = {
                            Switch(
                                checked = showVideos,
                                onCheckedChange = viewModel::setShowVideos,
                                colors = SwitchDefaults.colors()
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm)
                    )
                    BentoInfoCell(
                        title = "GIFs",
                        subtitle = "Show animated images in feeds",
                        level = SurfaceLevel.High,
                        order = BentoOrder.Middle,
                        trailing = {
                            Switch(
                                checked = showGifs,
                                onCheckedChange = viewModel::setShowGifs,
                                colors = SwitchDefaults.colors()
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm)
                    )
                    BentoInfoCell(
                        title = "Safe mode",
                        subtitle = "Hide anything above Questionable",
                        level = SurfaceLevel.High,
                        order = BentoOrder.Middle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm),
                        trailing = {
                            Switch(
                                checked = safeMode,
                                onCheckedChange = viewModel::setSafeMode,
                                colors = SwitchDefaults.colors()
                            )
                        }
                    )
                }
            }

            item(key = "subscriptions") {
                BentoInfoCell(
                    title = "Artist & tag alerts",
                    eyebrow = "Following",
                    level = SurfaceLevel.Base,
                    order = BentoOrder.First,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onSubscriptionsClick,
                    trailing = {
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            item(key = "network") {
                BentoCell(
                    modifier = Modifier.fillMaxWidth(),
                    level = SurfaceLevel.Low
                ) {
                    Text(
                        text = "NETWORK & DIAGNOSTICS",
                        style = MaterialTheme.typography.badge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        TrafficCounter(
                            label = "Sent",
                            bytes = viewModel.formatTraffic(totalSent),
                            modifier = Modifier.weight(1f)
                        )
                        TrafficCounter(
                            label = "Received",
                            bytes = viewModel.formatTraffic(totalReceived),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    BentoInfoCell(
                        title = "Image cache",
                        subtitle = viewModel.formatCacheSize(cacheBytes),
                        level = SurfaceLevel.High,
                        order = BentoOrder.First,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm),
                        trailing = {
                            ExpressiveFilterChip(
                                label = if (clearing) "Clearing…" else "Clear",
                                selected = false,
                                accent = MaterialTheme.colorScheme.error,
                                onClick = viewModel::clearCache
                            )
                        }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.md),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        ExpressiveFilterChip(
                            label = "Share log",
                            selected = false,
                            icon = Icons.Filled.Share,
                            onClick = {
                                haptics.tick()
                                shareDiagnosticLog(context, scope)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveFilterChip(
                            label = "Recheck cache",
                            selected = false,
                            onClick = viewModel::refreshCacheSize,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "about") {
                BentoCell(
                    modifier = Modifier.fillMaxWidth(),
                    level = SurfaceLevel.Base
                ) {
                    Text(
                        text = "ABOUT",
                        style = MaterialTheme.typography.badge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "E621 for Android",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Not affiliated with e621.net.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Space.xs)
                    )

                    Text(
                        text = "Version ${com.e621.net.BuildConfig.VERSION_NAME} " +
                            "(${com.e621.net.BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Space.xs)
                    )
                }
            }
        }
    }

    when (sheet) {
        SettingsSheet.Theme -> ExpressiveBottomSheet(
            title = "Theme",
            onDismissRequest = { sheet = SettingsSheet.None }
        ) {
            ThemeMode.entries.forEach { mode ->
                Box(modifier = Modifier.padding(bottom = Space.sm)) {
                    ExpressiveFilterChip(
                        label = mode.label,
                        selected = mode.name.equals(themeMode, true),
                        onClick = {
                            viewModel.setThemeMode(mode.name.lowercase())
                            sheet = SettingsSheet.None
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        SettingsSheet.Rating -> ExpressiveBottomSheet(
            title = "Rating filter",
            subtitle = "Controls which ratings appear in every list",
            onDismissRequest = { sheet = SettingsSheet.None }
        ) {
            RatingFilter.entries.forEach { filter ->
                Box(modifier = Modifier.padding(bottom = Space.sm)) {
                    ExpressiveFilterChip(
                        label = filter.label,
                        selected = ratingFilter.contains(filter.name.lowercase()) ||
                            (filter == RatingFilter.ALL && ratingFilter == "all"),
                        onClick = {
                            viewModel.setRatingFilter(filter.name.lowercase())
                            sheet = SettingsSheet.None
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        SettingsSheet.Blacklist -> BlacklistSheet(
            blacklist = blacklist,
            onAdd = viewModel::addBlacklistTag,
            onRemove = viewModel::removeBlacklistTag,
            onDismiss = { sheet = SettingsSheet.None }
        )

        SettingsSheet.None -> Unit
    }
}

@Composable
private fun TrafficCounter(
    label: String,
    bytes: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .padding(vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = bytes,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BlacklistSheet(
    blacklist: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val haptics = currentHaptics

    ExpressiveBottomSheet(
        title = "Blacklist",
        subtitle = "${blacklist.size} tag${if (blacklist.size == 1) "" else "s"} hidden from results",
        onDismissRequest = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(RadiusFullPercent),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            ) {
                TextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "tag to hide",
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
            }
            Box(
                modifier = Modifier
                    .padding(start = Space.sm)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (draft.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    )
                    .expressiveClickable(
                        rememberPressScaleState(pressedScale = 0.86f),
                        enabled = draft.isNotBlank()
                    ) {
                        haptics.thump()
                        onAdd(draft.trim())
                        draft = ""
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add tag",
                    tint = if (draft.isNotBlank()) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (blacklist.isEmpty()) {
            Text(
                text = "Nothing hidden yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.lg)
            )
        } else {
            Column(modifier = Modifier.padding(top = Space.md)) {
                blacklist.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Space.xs)
                            .clip(RoundedCornerShape(RadiusSmall))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(start = Space.md, end = Space.xs, top = Space.xs, bottom = Space.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .expressiveClickable(rememberPressScaleState(pressedScale = 0.86f)) {
                                    haptics.hold()
                                    onRemove(tag)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Stop hiding $tag",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Wildcards work: scat* hides every tag that starts with it.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Space.md)
        )
    }
}

private fun shareDiagnosticLog(context: android.content.Context, scope: CoroutineScope) {
    scope.launch {
        val logUri = DiagnosticLogger.createShareUri()
        if (logUri == null) {
            Toast.makeText(context, "The diagnostic log is not available yet", Toast.LENGTH_SHORT).show()
            return@launch
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, logUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(shareIntent, "Share diagnostic log")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            Toast.makeText(
                context,
                "Could not open the diagnostic log share sheet",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
