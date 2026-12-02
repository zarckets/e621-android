package com.e621.net.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.LoadMoreEffect
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.PostCard
import androidx.compose.ui.graphics.Color
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.dockContentPadding
import com.e621.net.ui.viewmodel.AuthorViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorScreen(
    authorName: String,
    onBackClick: () -> Unit,
    onPostClick: (Int) -> Unit,
    onDockScrollDelta: ((Float) -> Unit)? = null,
    onDockReveal: (() -> Unit)? = null,
    viewModel: AuthorViewModel = hiltViewModel()
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val authorUser by viewModel.user.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val loadingMore by viewModel.loadingMore.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMore.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val loadMoreError by viewModel.loadMoreError.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val gridState = rememberLazyStaggeredGridState()

    LaunchedEffect(authorName) {
        viewModel.loadAuthor(authorName)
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

    Scaffold(
        containerColor = Color.Transparent,

        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            GlassTopBar(
                title = authorName,
                subtitle = posts.isEmpty().let { if (it) null else "${posts.size} posts" },
                navigationIcon = {
                    GlassActionButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBackClick
                    )
                }
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sortOptions = listOf(
                    "id_desc" to "Newest",
                    "id_asc" to "Oldest",
                    "score" to "Top",
                    "favcount" to "Favorites",
                    "hot" to "Hot"
                )
                items(count = sortOptions.size, key = { sortOptions[it].first }) { i ->
                    val (key, label) = sortOptions[i]
                    ExpressiveFilterChip(
                        selected = sortOrder == key,
                        onClick = { viewModel.setSortOrder(key) },
                        label = label,
                    )
                }
            }

            HorizontalDivider()

            authorUser?.let { user ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.e621.net.ui.components.UserAvatar(
                            name = user.name,
                            url = user.avatarUrl,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = user.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "${user.level} · ${user.postCount} posts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = user.favoriteCount.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "favs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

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
                label = "authorPhase"
            ) { currentPhase ->
                when (currentPhase) {
                    "loading" -> LoadingIndicator(message = "Loading $authorName's posts...")
                    "error" -> ErrorState(
                        message = error ?: loadMoreError ?: "",
                        onRetry = {
                            if (posts.isEmpty()) viewModel.loadAuthor(authorName)
                            else viewModel.loadNextPage()
                        }
                    )
                    "filtered" -> ErrorState(
                        message = "The posts checked so far are hidden by your content filters.",
                        onRetry = viewModel::loadNextPage
                    )
                    "empty" -> EmptyState(message = "No posts found for \"$authorName\"")
                    else -> {
                        PullToRefreshBox(
                            isRefreshing = isRefreshing,
                            onRefresh = { viewModel.refresh() },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                LazyVerticalStaggeredGrid(
                                    columns = StaggeredGridCells.Fixed(2),
                                    state = gridState,
                                    contentPadding = dockContentPadding(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalItemSpacing = 6.dp,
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
                                        item(span = StaggeredGridItemSpan.FullLine, key = "au_loading_more") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                MorphingLoader()
                                            }
                                        }
                                    } else if (loadMoreError != null) {
                                        item(span = StaggeredGridItemSpan.FullLine, key = "au_load_more_error") {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(loadMoreError ?: "Couldn't load more posts", color = MaterialTheme.colorScheme.error)
                                                FilledTonalButton(
                                                    onClick = viewModel::loadNextPage,
                                                    modifier = Modifier.padding(top = 8.dp)
                                                ) { Text("Try again") }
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
}
