package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.TagUi
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.CategoryPillChip
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.PostCard
import com.e621.net.ui.components.RecentSearchPill
import com.e621.net.ui.components.accentColor
import com.e621.net.ui.components.dockContentPadding
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.viewmodel.SearchViewModel

internal val searchSortOptions = listOf(

    "id_desc" to "Newest",
    "score" to "Top",
    "favcount" to "Favs"
)

private enum class SearchPhase { Discovery, Results, Loading, Error, Empty }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialQuery: String = "",
    onPostClick: (Int) -> Unit,
    onDockScrollDelta: ((Float) -> Unit)? = null,
    onDockReveal: (() -> Unit)? = null,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val inputQuery by viewModel.inputQuery.collectAsStateWithLifecycle()
    val submittedQuery by viewModel.submittedQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val popularTags by viewModel.popularTags.collectAsStateWithLifecycle()
    val recentQueries by viewModel.recentQueries.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val searchingPosts by viewModel.searchingPosts.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyStaggeredGridState()
    val motion = LocalE6Motion.current

    LaunchedEffect(initialQuery) {
        viewModel.initialize(initialQuery)
        viewModel.loadPopularTags()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Search",
                subtitle = submittedQuery.takeIf(String::isNotBlank)
            )

            SearchField(
                query = inputQuery,
                focusRequester = focusRequester,
                onQueryChange = viewModel::updateQuery,
                onClear = { viewModel.updateQuery("") },
                onSubmit = {
                    keyboard?.hide()
                    viewModel.submitSearch()
                },
                modifier = Modifier.padding(horizontal = Space.lg)
            )

            AnimatedContent(
                targetState = when {
                    error != null && results.isEmpty() -> SearchPhase.Error
                    searchingPosts -> SearchPhase.Loading
                    submittedQuery.isNotBlank() && results.isNotEmpty() -> SearchPhase.Results
                    submittedQuery.isNotBlank() && !loading -> SearchPhase.Empty
                    else -> SearchPhase.Discovery
                },
                transitionSpec = {
                    fadeIn(motion.phaseFade) togetherWith fadeOut(motion.phaseFadeOut)
                },
                label = "searchPhase",
                modifier = Modifier.fillMaxSize()
            ) { phase ->
                when (phase) {
                    SearchPhase.Error -> ErrorState(
                        message = error.orEmpty(),
                        onRetry = viewModel::retry
                    )

                    SearchPhase.Loading -> LoadingIndicator(message = "Searching…")

                    SearchPhase.Results -> Column(modifier = Modifier.fillMaxSize()) {
                        SortChipRow(
                            sortOrder = sortOrder,
                            onSort = viewModel::setSort
                        )
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            state = gridState,
                            contentPadding = dockContentPadding(),
                            horizontalArrangement = Arrangement.spacedBy(Space.sm),
                            verticalItemSpacing = Space.sm,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items = results, key = { it.id }) { post ->
                                PostCard(
                                    post = post,
                                    onClick = { onPostClick(post.id) },
                                    onFavoriteClick = { viewModel.toggleFavorite(post.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                )
                            }
                        }
                    }

                    SearchPhase.Empty -> EmptyState(
                        message = "No posts matched \"${submittedQuery.replace("_", " ")}\""
                    )

                    SearchPhase.Discovery -> DiscoverySurface(
                        recentQueries = recentQueries,
                        suggestions = suggestions,
                        popularTags = popularTags,
                        onTagClick = viewModel::selectSuggestion,
                        onAppendTag = viewModel::appendTag,
                        onRemoveRecent = viewModel::removeRecent,
                        onClearRecents = viewModel::clearRecentSearches
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = currentHaptics
    Box(
        modifier = modifier
            .padding(vertical = Space.sm)
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusFullPercent))
            .background(SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container)
            .padding(horizontal = Space.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            TextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search tags and posts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
            if (query.isNotEmpty()) {
                GlassActionButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Clear query",
                    onClick = {
                        haptics.tick()
                        onClear()
                    },
                    size = 32.dp
                )
            }
        }
    }
}

@Composable
private fun SortChipRow(
    sortOrder: String,
    onSort: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        items(searchSortOptions) { (key, label) ->
            ExpressiveFilterChip(
                label = label,
                selected = sortOrder == key,
                onClick = { onSort(key) }
            )
        }
    }
}

@Composable
private fun DiscoverySurface(
    recentQueries: List<String>,
    suggestions: List<TagUi>,
    popularTags: List<TagUi>,
    onTagClick: (String) -> Unit,
    onAppendTag: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecents: () -> Unit
) {
    val grouped = remember(popularTags) { popularTags.groupBy { it.category } }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(1),
        contentPadding = dockContentPadding(),
        verticalItemSpacing = Space.md,
        modifier = Modifier.fillMaxSize()
    ) {
        if (recentQueries.isNotEmpty()) {
            item(key = "recent", span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                BentoCell(level = SurfaceLevel.Low) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "RECENT",
                            style = MaterialTheme.typography.badge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Clear all",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .expressiveClickable(
                                    rememberPressScaleState(pressedScale = 0.94f)
                                ) { onClearRecents() }
                        )
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        items(recentQueries) { query ->
                            RecentSearchPill(
                                query = query,
                                onClick = { onTagClick(query) },
                                onRemove = { onRemoveRecent(query) }
                            )
                        }
                    }
                }
            }
        }

        if (suggestions.isNotEmpty()) {
            item(key = "suggestions", span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                BentoCell(level = SurfaceLevel.Base) {
                    Text(
                        text = "SUGGESTIONS",
                        style = MaterialTheme.typography.badge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Space.sm),
                        horizontalArrangement = Arrangement.spacedBy(Space.sm)
                    ) {
                        items(suggestions) { tag ->
                            CategoryPillChip(
                                tag = tag,
                                onClick = { onTagClick(tag.name) }
                            )
                        }
                    }
                }
            }
        }

        if (popularTags.isEmpty()) {
            item(key = "popular_empty", span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Space.xxl),
                    contentAlignment = Alignment.Center
                ) {
                    MorphingLoader()
                }
            }
        } else {
            grouped.forEach { (category, tags) ->
                item(
                    key = "group_${category.name}",
                    span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine
                ) {
                    BentoCell(level = SurfaceLevel.Low) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(RadiusFullPercent))
                                    .background(category.accentColor())
                            )
                            Text(
                                text = category.label.uppercase(),
                                style = MaterialTheme.typography.badge,
                                color = category.accentColor(),
                                modifier = Modifier.padding(start = Space.sm)
                            )
                            Box(modifier = Modifier.padding(start = Space.sm))
                            Text(
                                text = "${tags.size} tags",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = Space.sm),
                            horizontalArrangement = Arrangement.spacedBy(Space.sm)
                        ) {
                            items(tags) { tag ->
                                CategoryPillChip(
                                    tag = tag,

                                    onClick = { onAppendTag(tag.name) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
