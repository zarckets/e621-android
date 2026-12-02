package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.PostUi
import com.e621.net.ui.TagCategory
import com.e621.net.ui.TagUi
import kotlinx.coroutines.flow.drop
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.ui.components.AnimatedCount
import com.e621.net.ui.components.CategoryPillChip
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MetricPill
import com.e621.net.ui.components.VideoPlayer
import com.e621.net.ui.components.ZoomableImage
import com.e621.net.ui.components.downloadFile
import com.e621.net.ui.components.formatCount
import com.e621.net.ui.components.glassSurface
import com.e621.net.ui.isVideoPost
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.viewmodel.FeedViewModel
import kotlinx.coroutines.flow.collectLatest

internal const val SCROLL_MODE_TAGS = "order:new"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrollModeScreen(
    onBackClick: () -> Unit,
    onCommentsClick: (Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onOpenInBrowser: ((Int) -> Unit)? = null,
    viewModel: FeedViewModel = hiltViewModel()
) {
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val openInBrowser: (Int) -> Unit = onOpenInBrowser ?: { postId ->
        openExternally(context, "https://e621.net/posts/$postId", "No app can open this link")
    }

    LaunchedEffect(Unit) { viewModel.loadPosts(SCROLL_MODE_TAGS) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when {
            error != null && posts.isEmpty() -> Box(modifier = Modifier.fillMaxSize()) {
                ErrorState(
                    message = error.orEmpty(),
                    onRetry = { viewModel.loadPosts(SCROLL_MODE_TAGS) }
                )
                ScrollModeBackButton(onBackClick = onBackClick)
            }

            posts.isEmpty() && loading -> LoadingIndicator(message = "Loading feed…")

            else -> ScrollModePager(
                posts = posts,
                onBackClick = onBackClick,
                onCommentsClick = onCommentsClick,
                onAuthorClick = onAuthorClick,
                onOpenInBrowser = openInBrowser,
                onVote = viewModel::toggleVote,
                onFavorite = { post -> viewModel.toggleFavorite(post.id) },
                onLoadMore = viewModel::loadNextPage,
                hasMore = viewModel.hasMore.collectAsStateWithLifecycle().value
            )
        }
    }
}

@Composable
private fun ScrollModeBackButton(onBackClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        GlassActionButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
                .padding(Space.lg)
        )
    }
}

@Composable
private fun ScrollModePager(
    posts: List<PostUi>,
    onBackClick: () -> Unit,
    onCommentsClick: (Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onOpenInBrowser: (Int) -> Unit,
    onVote: (Int, Int) -> Unit,
    onFavorite: (PostUi) -> Unit,
    onLoadMore: () -> Unit,
    hasMore: Boolean
) {
    val pagerState = rememberPagerState(pageCount = { posts.size })
    val haptics = currentHaptics
    val context = LocalContext.current

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect { haptics.detent() }
    }

    LaunchedEffect(pagerState, posts.size) {
        snapshotFlow {
            val index = pagerState.currentPage
            Triple(index, pagerState.currentPageOffsetFraction, index + 1)
        }.collectLatest { (index, _, lookahead) ->
            if (hasMore && lookahead >= posts.size - 2 && index > 0) onLoadMore()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { page ->
            val post = posts.getOrNull(page) ?: return@VerticalPager
            ScrollModePage(
                post = post,
                isActive = page == pagerState.currentPage,
                onVote = { direction -> onVote(post.id, direction) },
                onFavorite = { onFavorite(post) },
                onComments = { onCommentsClick(post.id) },
                onAuthorClick = { onAuthorClick(post.artist.orEmpty()) },
                onOpenInBrowser = { onOpenInBrowser(post.id) },
                onDownload = { url -> url?.let { downloadFile(context, it) } }
            )
        }

        GlassActionButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.statusBars)
                .padding(Space.lg)
        )

    }
}

@Composable
private fun ScrollModePage(
    post: PostUi,
    isActive: Boolean,
    onVote: (Int) -> Unit,
    onFavorite: () -> Unit,
    onComments: () -> Unit,
    onAuthorClick: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDownload: (String?) -> Unit
) {
    val shapes = LocalE6Shapes.current
    val haptics = currentHaptics
    var paused by remember(post.id) { mutableStateOf(false) }
    val videoUrl = post.fileUrl ?: post.sampleUrl

    Box(modifier = Modifier.fillMaxSize()) {

        if (post.isVideoPost && videoUrl != null) {
            VideoPlayer(
                videoUrl = videoUrl,
                modifier = Modifier.fillMaxSize(),
                autoPlay = true,
                shouldPlay = isActive && !paused
            )
        } else {
            ZoomableImage(
                model = post.sampleUrl ?: post.previewUrl,
                hiResModel = post.fileUrl ?: post.sampleUrl,
                contentDescription = "Post ${post.id}",
                modifier = Modifier.fillMaxSize()
            )
        }

        if (post.isVideoPost) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(post.id) {
                        detectTapGestures(
                            onTap = {
                                haptics.tick()
                                paused = !paused
                            },
                            onDoubleTap = {
                                haptics.thump()
                                onFavorite()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = paused,
                    enter = fadeIn(LocalE6Motion.current.phaseFade),
                    exit = fadeOut(LocalE6Motion.current.phaseFadeOut)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Paused",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.82f)
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = Space.lg,
                        end = 88.dp,
                        bottom = Space.xxl
                    )
            ) {
                post.artist?.takeIf(String::isNotBlank)?.let { artist ->
                    CategoryPillChip(
                        tag = TagUi(
                            name = artist,
                            category = TagCategory.ARTIST
                        ),
                        onClick = {
                            haptics.tick()
                            onAuthorClick()
                        }
                    )
                }
                Text(
                    text = post.description.ifBlank { "Post #${post.id}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Space.sm)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = Space.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.lg)
        ) {
            ScrollModeRailVote(
                direction = 1,
                active = post.userVote == 1,
                count = post.score,
                onClick = {
                    haptics.thump()
                    onVote(1)
                }
            )
            ScrollModeRailVote(
                direction = -1,
                active = post.userVote == -1,
                onClick = {
                    haptics.thump()
                    onVote(-1)
                }
            )
            ScrollModeRailButton(
                icon = if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (post.isFavorited) "Remove from favorites" else "Add to favorites",
                tint = if (post.isFavorited) LocalE6Colors.current.favorite else Color.White,
                onClick = {
                    haptics.thump()
                    onFavorite()
                }
            )
            ScrollModeRailButton(
                icon = Icons.AutoMirrored.Outlined.Comment,
                contentDescription = "Comments",
                onClick = {
                    haptics.tick()
                    onComments()
                }
            )
            ScrollModeRailButton(
                icon = Icons.Filled.OpenInBrowser,
                contentDescription = "Open in browser",
                onClick = {
                    haptics.tick()
                    onOpenInBrowser()
                }
            )
            if (post.fileUrl != null) {
                ScrollModeRailButton(
                    icon = Icons.Filled.Download,
                    contentDescription = "Download",
                    onClick = {
                        haptics.tick()
                        onDownload(post.fileUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun ScrollModeRailVote(
    direction: Int,
    active: Boolean,
    onClick: () -> Unit,
    count: Int? = null
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.86f)
    val colors = LocalE6Colors.current

    Column(
        modifier = Modifier
            .clip(shapesLocal())
            .glassSurface(shape = shapesLocal(), tint = Color.Black.copy(alpha = 0.45f))
            .expressiveClickable(pressState) {
                haptics.thump()
                onClick()
            }
            .padding(horizontal = Space.md, vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (direction > 0) {
                Icons.Filled.KeyboardArrowUp
            } else {
                Icons.Filled.KeyboardArrowDown
            },
            contentDescription = if (direction > 0) "Upvote" else "Downvote",
            tint = when {
                active && direction > 0 -> colors.upvote
                active -> colors.downvote
                else -> Color.White
            },
            modifier = Modifier.size(24.dp)
        )
        if (count != null) {
            AnimatedCount(
                value = count,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                formatter = ::formatCount
            )
        }
    }
}

@Composable
private fun ScrollModeRailButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.86f)
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(shapesLocal())
            .glassSurface(shape = shapesLocal(), tint = Color.Black.copy(alpha = 0.45f))
            .expressiveClickable(pressState) {
                haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun shapesLocal(): Shape = RoundedCornerShape(percent = 50)
