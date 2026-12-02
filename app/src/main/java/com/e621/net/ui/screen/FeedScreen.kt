package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.ExpressiveBottomSheet
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.ExpressiveSnackbarHost
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.LoadMoreEffect
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.PostCard
import com.e621.net.ui.components.ScrollToTopButton
import com.e621.net.ui.components.SheetActionRow
import com.e621.net.ui.components.SheetSection
import com.e621.net.ui.components.dockContentPadding
import com.e621.net.ui.theme.Dock
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.viewmodel.FeedViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal fun buildFeedTags(
    sortOrder: String,
    timeRange: String?,
    initialTags: String
): String = buildList {
    add("order:$sortOrder")
    timeRange?.takeIf(String::isNotBlank)?.let { add("date:$it") }
    initialTags.trim().takeIf(String::isNotEmpty)?.let(::add)
}.joinToString(" ")

internal val feedSortOptions = listOf(
    "hot" to "Hot",
    "score" to "Top",
    "id_desc" to "Newest",
    "id_asc" to "Oldest",
    "favcount" to "Favs",
    "random" to "Random"
)

internal val feedTimeOptions = listOf(
    "day" to "Day",
    "week" to "Week",
    "month" to "Month",
    "year" to "Year"
)

internal fun sortLabel(sortOrder: String): String =
    feedSortOptions.firstOrNull { it.first == sortOrder }?.second ?: "Hot"

internal fun timeRangeLabel(timeRange: String): String? =
    timeRange.takeIf(String::isNotBlank)?.let { key ->
        feedTimeOptions.firstOrNull { it.first == key }?.second
    }

private enum class FeedPhase { Loading, Error, Empty, Content }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    initialTags: String = "",
    onPostClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onScrollModeClick: () -> Unit = {},
    onDockScrollDelta: ((Float) -> Unit)? = null,
    onDockReveal: (() -> Unit)? = null,
    viewModel: FeedViewModel = hiltViewModel()
) {
    var sortOrder by rememberSaveable { mutableStateOf("hot") }
    var timeRange by rememberSaveable { mutableStateOf("") }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }

    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadingMore by viewModel.loadingMore.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val loadMoreError by viewModel.loadMoreError.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val blacklist by viewModel.blacklist.collectAsStateWithLifecycle()

    val gridState = rememberLazyStaggeredGridState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val motion = LocalE6Motion.current

    LaunchedEffect(error, posts.size) {
        val message = error ?: return@LaunchedEffect
        if (posts.isNotEmpty()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearError()
        }
    }

    LaunchedEffect(initialTags, sortOrder, timeRange) {
        viewModel.loadPosts(buildFeedTags(sortOrder, timeRange.ifBlank { null }, initialTags))
    }

    LaunchedEffect(gridState, posts.size) {
        var previousIndex = gridState.firstVisibleItemIndex
        var previousOffset = gridState.firstVisibleItemScrollOffset
        snapshotFlow {
            val index = gridState.firstVisibleItemIndex
            val offset = gridState.firstVisibleItemScrollOffset
            val delta = (index - previousIndex) * 600f + (offset - previousOffset)
            previousIndex = index
            previousOffset = offset
            Triple(index, offset, delta)
        }.collectLatest { (index, offset, delta) ->
            if (index == 0 && offset == 0) {
                onDockReveal?.invoke()
            } else if (delta != 0f) {
                onDockScrollDelta?.invoke(delta)
            }
        }
    }

    val title = if (initialTags.isNotBlank()) initialTags.replace("_", " ") else "E621"

    val showBackToTop by remember(gridState) {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 600
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = title,
                subtitle = buildString {
                    append(sortLabel(sortOrder))
                    timeRangeLabel(timeRange)?.let {
                        append(" · ")
                        append(it)
                    }
                    if (blacklist.isNotEmpty()) {
                        append(" · ")
                        append("${blacklist.size} hidden")
                    }
                },
                accentColor = if (blacklist.isNotEmpty()) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                actions = {
                    GlassActionButton(
                        icon = Icons.Filled.Tune,
                        contentDescription = "Sort and filters",
                        onClick = { sheetOpen = true },
                        active = sortOrder != "hot" || timeRange.isNotBlank()
                    )
                    GlassActionButton(
                        icon = Icons.Filled.SwapVert,
                        contentDescription = "Scroll mode",
                        onClick = onScrollModeClick
                    )
                    GlassActionButton(
                        icon = Icons.Filled.Search,
                        contentDescription = "Search",
                        onClick = onSearchClick
                    )
                }
            )

            AnimatedVisibility(
                visible = (loading || isRefreshing) && posts.isNotEmpty(),
                enter = fadeIn(motion.phaseFade),
                exit = fadeOut(motion.phaseFadeOut)
            ) {
                LinearWavyProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.lg)
                )
            }

            AnimatedContent(
                targetState = when {
                    loading && posts.isEmpty() -> FeedPhase.Loading
                    error != null && posts.isEmpty() -> FeedPhase.Error
                    posts.isEmpty() && !loading -> FeedPhase.Empty
                    else -> FeedPhase.Content
                },
                transitionSpec = {
                    fadeIn(motion.phaseFade) togetherWith fadeOut(motion.phaseFadeOut)
                },
                label = "feedPhase",
                modifier = Modifier.fillMaxSize()
            ) { phase ->
                when (phase) {
                    FeedPhase.Loading -> LoadingIndicator(message = "Loading posts…")

                    FeedPhase.Error -> ErrorState(
                        message = error.orEmpty(),
                        onRetry = {
                            viewModel.loadPosts(
                                buildFeedTags(sortOrder, timeRange.ifBlank { null }, initialTags),
                                force = true
                            )
                        }
                    )

                    FeedPhase.Empty -> EmptyState(
                        message = if (initialTags.isNotBlank()) {
                            "No posts found for \"${initialTags.replace("_", " ")}\""
                        } else {
                            "No posts found"
                        }
                    )

                    FeedPhase.Content -> PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { viewModel.refresh() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            state = gridState,

                            contentPadding = dockContentPadding(),
                            horizontalArrangement = Arrangement.spacedBy(Space.sm),
                            verticalItemSpacing = Space.sm,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items = posts, key = { it.id }) { post ->
                                PostCard(
                                    post = post,
                                    onClick = { onPostClick(post.id) },
                                    onFavoriteClick = { viewModel.toggleFavorite(post.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                )
                            }

                            if (loadingMore) {
                                item(span = StaggeredGridItemSpan.FullLine, key = "feed_loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Space.xl),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MorphingLoader()
                                    }
                                }
                            } else if (loadMoreError != null) {
                                item(span = StaggeredGridItemSpan.FullLine, key = "feed_load_more_error") {
                                    BentoCell(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = Space.sm),
                                        level = SurfaceLevel.Low,
                                        border = true
                                    ) {
                                        Text(
                                            text = loadMoreError.orEmpty(),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Box(modifier = Modifier.padding(top = Space.sm)) {
                                            ExpressiveFilterChip(
                                                label = "Try again",
                                                selected = false,
                                                accent = MaterialTheme.colorScheme.error,
                                                onClick = viewModel::loadNextPage
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        LoadMoreEffect(
                            gridState = gridState,
                            itemCount = posts.size,
                            isLoading = loading || loadingMore || isRefreshing,
                            hasMore = hasMore && loadMoreError == null,

                            prefetchDistance = 12,
                            onLoadMore = viewModel::loadNextPage
                        )
                    }
                }
            }
        }

        ExpressiveSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        ScrollToTopButton(
            visible = showBackToTop && posts.isNotEmpty(),
            onClick = { scope.launch { gridState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = Space.lg,
                    bottom = Dock.height + Dock.bottomMargin + Space.xl
                )
        )
    }

    if (sheetOpen) {
        SortFilterSheet(
            sortOrder = sortOrder,
            timeRange = timeRange,
            blacklist = blacklist,
            onSortSelected = { key -> sortOrder = key },
            onTimeSelected = { key ->
                timeRange = if (key == timeRange) "" else key
            },
            onDismiss = { sheetOpen = false }
        )
    }
}

@Composable
private fun SortFilterSheet(
    sortOrder: String,
    timeRange: String,
    blacklist: List<String>,
    onSortSelected: (String) -> Unit,
    onTimeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ExpressiveBottomSheet(
        title = "Sort and filter",
        subtitle = buildString {
            append(sortLabel(sortOrder))
            timeRangeLabel(timeRange)?.let {
                append(" · ")
                append(it)
            }
        },
        onDismissRequest = onDismiss
    ) {
        SheetSection(title = "Order")
        ChipGrid(options = feedSortOptions, isSelected = { it == sortOrder }, onSelect = onSortSelected)

        SheetSection(
            title = "Time window",
            supporting = "Tap the active window again to search all time"
        )
        ChipGrid(
            options = feedTimeOptions,
            isSelected = { it == timeRange },
            onSelect = onTimeSelected
        )

        if (blacklist.isNotEmpty()) {
            SheetSection(
                title = "Blacklist",
                supporting = "${blacklist.size} tag${if (blacklist.size == 1) "" else "s"} hidden from results"
            )
            Text(

                text = blacklist.joinToString(" "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SheetActionRow(
            confirmLabel = "Show results",
            onConfirm = onDismiss
        )
    }
}

@Composable
private fun ChipGrid(
    options: List<Pair<String, String>>,
    isSelected: (String) -> Boolean,
    onSelect: (String) -> Unit
) {
    options.chunked(2).forEach { row ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Space.sm),
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            row.forEach { (key, label) ->
                ExpressiveFilterChip(
                    label = label,
                    selected = isSelected(key),
                    onClick = { onSelect(key) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (row.size == 1) {
                Box(modifier = Modifier.weight(1f))
            }
        }
    }
}
