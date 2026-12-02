package com.e621.net.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.LoadMoreEffect
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.PostCard
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.dockContentPadding
import kotlinx.coroutines.flow.collectLatest
import com.e621.net.ui.viewmodel.FavoritesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onPostClick: (Int) -> Unit,
    onDockScrollDelta: ((Float) -> Unit)? = null,
    onDockReveal: (() -> Unit)? = null,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadingMore by viewModel.loadingMore.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val loadMoreError by viewModel.loadMoreError.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val gridState = rememberLazyStaggeredGridState()

    LaunchedEffect(Unit) { viewModel.loadFavorites() }

    LaunchedEffect(gridState, posts.size) {
        var previousIndex = gridState.firstVisibleItemIndex
        var previousOffset = gridState.firstVisibleItemScrollOffset
        androidx.compose.runtime.snapshotFlow {
            val index = gridState.firstVisibleItemIndex
            val offset = gridState.firstVisibleItemScrollOffset
            val delta = (index - previousIndex) * 600f + (offset - previousOffset)
            previousIndex = index
            previousOffset = offset
            Triple(index, offset, delta)
        }.collectLatest { (index, offset, delta) ->
            if (index == 0 && offset == 0) onDockReveal?.invoke() else if (delta != 0f) onDockScrollDelta?.invoke(delta)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Favorites",
            subtitle = when {
                posts.isEmpty() -> null
                else -> "${posts.size} saved"
            }
        )

        val phase = when {
            loading && posts.isEmpty() -> "loading"
            error != null && posts.isEmpty() -> "error"
            loadMoreError != null && posts.isEmpty() -> "error"
            posts.isEmpty() && hasMore -> "filtered"
            posts.isEmpty() && !loading -> "empty"
            else -> "content"
        }
        androidx.compose.animation.Crossfade(
            targetState = phase,
            animationSpec = androidx.compose.animation.core.tween(220),
            label = "favoritesPhase"
        ) { currentPhase ->
            when (currentPhase) {
                "loading" -> LoadingIndicator()
                "error" -> ErrorState(
                    message = error ?: loadMoreError ?: "",
                    onRetry = {
                        if (posts.isEmpty()) viewModel.loadFavorites() else viewModel.loadNextPage()
                    }
                )
                "filtered" -> ErrorState(
                    message = "The favorites checked so far are hidden by your content filters.",
                    onRetry = viewModel::loadNextPage
                )
                "empty" -> EmptyState(message = "No favorites yet\nTap the heart icon to save posts")
                else -> {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { viewModel.refresh() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(2),
                            state = gridState,

                            contentPadding = dockContentPadding(),
                            horizontalArrangement = Arrangement.spacedBy(com.e621.net.ui.theme.Space.sm),
                            verticalItemSpacing = com.e621.net.ui.theme.Space.sm,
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
                                item(span = StaggeredGridItemSpan.FullLine, key = "fav_loading_more") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MorphingLoader()
                                    }
                                }
                            } else if (loadMoreError != null) {
                                item(span = StaggeredGridItemSpan.FullLine, key = "fav_load_more_error") {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = loadMoreError ?: "Couldn't load more favorites",
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        FilledTonalButton(
                                            onClick = viewModel::loadNextPage,
                                            modifier = Modifier.padding(top = 8.dp)
                                        ) {
                                            Text("Try again")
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
                            onLoadMore = viewModel::loadNextPage
                        )
                    }
                }
            }
        }
    }
}
