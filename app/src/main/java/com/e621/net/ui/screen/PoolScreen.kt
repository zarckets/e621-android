package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.PostUi
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.ExpressiveSnackbarHost
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.PostCard
import com.e621.net.ui.components.SegmentedPillSwitch
import com.e621.net.ui.components.VideoPlayer
import com.e621.net.ui.components.ZoomableImage
import com.e621.net.ui.components.detailContentPadding
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.navigationBarPadding
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.ui.isVideoPost
import com.e621.net.ui.theme.Imagery
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.RadiusSmall
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.viewmodel.PoolViewModel
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal const val POOL_PREFETCH_DISTANCE = 2

private enum class PoolPhase { Loading, Error, Content }

internal fun poolProgressLabel(index: Int, total: Int): String =
    if (total > 0) "${(index + 1).coerceAtMost(total)} / $total" else "${index + 1}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoolScreen(
    poolId: Int,
    onBackClick: () -> Unit,
    onPostClick: (Int) -> Unit,
    viewModel: PoolViewModel = hiltViewModel()
) {
    val pool by viewModel.pool.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val startPage by viewModel.startPage.collectAsStateWithLifecycle()

    var readerMode by rememberSaveable { mutableStateOf(true) }
    var chromeVisible by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = currentHaptics
    val motion = LocalE6Motion.current
    val pagerState = rememberPagerState(pageCount = { posts.size })

    val reading = readerMode && posts.isNotEmpty()

    LaunchedEffect(poolId) { viewModel.loadPool(poolId) }

    var restored by remember { mutableStateOf(false) }
    LaunchedEffect(startPage, posts.size) {
        if (!restored && posts.isNotEmpty()) {
            restored = true
            val target = startPage.coerceIn(0, posts.lastIndex)
            if (target != pagerState.currentPage) pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect { page ->
                haptics.detent()
                viewModel.onPageChanged(page)
            }
    }

    LaunchedEffect(chromeVisible, pagerState.currentPage, pagerState.isScrollInProgress) {
        if (chromeVisible && !pagerState.isScrollInProgress) {
            kotlinx.coroutines.delay(3200)
            chromeVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (reading) Color.Black else MaterialTheme.colorScheme.surface)
    ) {
        if (reading) {
            HorizontalPager(
                state = pagerState,

                beyondViewportPageCount = POOL_PREFETCH_DISTANCE,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = Space.sm
            ) { page ->
                val post = posts.getOrNull(page) ?: return@HorizontalPager
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {

                    if (post.isVideoPost) {
                        val videoUrl = post.fileUrl ?: post.sampleUrl
                        if (videoUrl != null) {
                            VideoPlayer(
                                videoUrl = videoUrl,
                                modifier = Modifier.fillMaxSize(),
                                autoPlay = false,
                                shouldPlay = pagerState.currentPage == page
                            )
                        } else {
                            ZoomableImage(
                                model = post.sampleUrl ?: post.fileUrl ?: post.previewUrl,
                                hiResModel = post.fileUrl ?: post.sampleUrl,
                                contentDescription = "Page ${page + 1} of ${posts.size}",
                                onTap = { chromeVisible = !chromeVisible },
                                onDoubleTap = null,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        ZoomableImage(
                            model = post.sampleUrl ?: post.fileUrl ?: post.previewUrl,
                            hiResModel = post.fileUrl ?: post.sampleUrl,
                            contentDescription = "Page ${page + 1} of ${posts.size}",

                            onTap = { chromeVisible = !chromeVisible },
                            onDoubleTap = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(motion.phaseFade),
                exit = fadeOut(motion.phaseFadeOut),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                ReaderTopChrome(
                    title = pool?.name?.takeIf(String::isNotBlank) ?: "Pool #$poolId",
                    onBack = onBackClick,
                    onModeChange = { readerMode = it }
                )
            }

            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(motion.phaseFade),
                exit = fadeOut(motion.phaseFadeOut),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ReaderBottomBar(
                    index = pagerState.currentPage,
                    total = posts.size,
                    onPrevious = {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                (pagerState.currentPage - 1).coerceAtLeast(0)
                            )
                        }
                    },
                    onNext = {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                (pagerState.currentPage + 1).coerceAtMost(posts.lastIndex)
                            )
                        }
                    },
                    onSeek = { page -> scope.launch { pagerState.scrollToPage(page) } }
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                GlassTopBar(
                    title = pool?.name?.takeIf(String::isNotBlank) ?: "Pool #$poolId",
                    subtitle = if (progress.second > 0 && progress.first < progress.second) {
                        "Loading ${progress.first} of ${progress.second}…"
                    } else {
                        null
                    },
                    navigationIcon = {
                        GlassActionButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBackClick
                        )
                    },
                    actions = {
                        SegmentedPillSwitch(
                            options = listOf("Reader", "Grid"),
                            selectedIndex = if (readerMode) 0 else 1,
                            onSelect = { readerMode = it == 0 },
                            modifier = Modifier.width(IntrinsicWidths.medium)
                        )
                    }
                )

                if (progress.second > 1 && progress.first < progress.second) {
                    LinearWavyProgressIndicator(
                        progress = { progress.first.toFloat() / progress.second.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.lg, vertical = Space.xs)
                    )
                }

                when {
                    error != null && posts.isEmpty() -> ErrorState(
                        message = error.orEmpty(),
                        onRetry = { viewModel.loadPool(poolId) }
                    )

                    posts.isEmpty() && loading -> LoadingIndicator(message = "Loading pool…")

                    posts.isEmpty() -> BentoCell(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.lg),
                        level = SurfaceLevel.Low
                    ) {
                        Text(
                            text = "This pool has no readable pages yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> PoolOverviewGrid(
                        posts = posts,
                        onPostClick = onPostClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        ExpressiveSnackbarHost(
            hostState = snackbarHostState,
            dockAware = false,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

private object IntrinsicWidths {
    val medium = 148.dp
}

@Composable
private fun PageIndexBadge(
    index: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusSmall))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = Space.md, vertical = Space.xs)
    ) {
        Text(
            text = poolProgressLabel(index - 1, total),
            style = MaterialTheme.typography.badge,
            color = Color.White
        )
    }
}

internal fun poolPageForFraction(fraction: Float, total: Int): Int {
    if (total <= 1) return 0
    return (fraction.coerceIn(0f, 1f) * (total - 1)).roundToInt().coerceIn(0, total - 1)
}

private val ScrubberWidth = 208.dp

private val ScrubberTouchHeight = 26.dp

@Composable
private fun ReaderTopChrome(
    title: String,
    onBack: () -> Unit,
    onModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Space.sm, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassActionButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            onClick = onBack
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = Space.sm)
        )
        SegmentedPillSwitch(
            options = listOf("Reader", "Grid"),
            selectedIndex = 0,
            onSelect = { onModeChange(it == 0) },
            modifier = Modifier.width(IntrinsicWidths.medium)
        )
    }
}

@Composable
private fun ReaderBottomBar(
    index: Int,
    total: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                )
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Space.lg, vertical = Space.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReaderNavButton(
                icon = Icons.Filled.ChevronLeft,
                contentDescription = "Previous page",
                enabled = index > 0,
                tint = Color.White,
                onClick = onPrevious
            )
            Text(
                text = poolProgressLabel(index, total),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
            ReaderNavButton(
                icon = Icons.Filled.ChevronRight,
                contentDescription = "Next page",
                enabled = index < total - 1,
                tint = Color.White,
                onClick = onNext
            )
        }
        if (total > 1) {
            PageScrubber(
                index = index,
                total = total,
                onSeek = onSeek,
                trackColor = Color.White.copy(alpha = 0.24f),
                activeColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.xxs)
            )
        }
    }
}

@Composable
private fun PageScrubber(
    index: Int,
    total: Int,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
    activeColor: Color = MaterialTheme.colorScheme.primary
) {
    val haptics = currentHaptics
    var widthPx by remember { mutableIntStateOf(1) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val restingFraction = if (total <= 1) 0f else index.toFloat() / (total - 1)
    val fraction = dragFraction ?: restingFraction

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ScrubberTouchHeight)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(total) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction = (offset.x / size.width.toFloat().coerceAtLeast(1f))
                            .coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        val step = delta / size.width.toFloat().coerceAtLeast(1f)
                        dragFraction = ((dragFraction ?: 0f) + step).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragFraction?.let { position ->
                            haptics.tick()
                            onSeek(poolPageForFraction(position, total))
                        }
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null }
                )
            }
            .pointerInput(total) {
                detectTapGestures { offset ->
                    val position = (offset.x / size.width.toFloat().coerceAtLeast(1f))
                        .coerceIn(0f, 1f)
                    onSeek(poolPageForFraction(position, total))
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(trackColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(CircleShape)
                .background(activeColor)
        )
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(((fraction * widthPx) - 5.dp.toPx()).roundToInt(), 0)
                }
                .size(10.dp)
                .clip(CircleShape)
                .background(activeColor)
        )
    }
}

@Composable
private fun ReaderNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val pressState = rememberPressScaleState(pressedScale = 0.86f, enabled = enabled)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .expressiveClickable(pressState, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun PoolOverviewGrid(
    posts: List<PostUi>,
    onPostClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier,
        contentPadding = detailContentPadding(extra = Space.xxxl),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        itemsIndexed(items = posts, key = { index, post -> post.id }) { index, post ->
            Box {
                PostCard(
                    post = post,
                    onClick = { onPostClick(post.id) },
                    modifier = Modifier.fillMaxWidth()
                )
                PageIndexBadge(
                    index = index + 1,
                    total = posts.size,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(Space.xs)
                )
            }
        }
    }
}
