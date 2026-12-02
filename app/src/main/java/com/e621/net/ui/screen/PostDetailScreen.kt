package com.e621.net.ui.screen

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import com.e621.net.ui.components.AnimatedCount
import com.e621.net.ui.PostUi
import com.e621.net.ui.TagUi
import com.e621.net.ui.effectiveFileExt
import com.e621.net.ui.components.BentoOrder
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.pressScale
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.BentoPair
import com.e621.net.ui.components.BentoRowCell
import com.e621.net.ui.components.BentoStatCell
import com.e621.net.ui.components.CategoryPillChip
import com.e621.net.ui.components.DTextBody
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.ExpressiveBottomSheet
import com.e621.net.ui.components.ExpressiveSnackbarHost
import com.e621.net.ui.components.ExpandPillChip
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.PillChipFlow
import com.e621.net.ui.components.RatingPill
import com.e621.net.ui.components.UserAvatar
import com.e621.net.ui.components.VideoPlayer
import com.e621.net.ui.components.ZoomableImage
import com.e621.net.ui.components.downloadFile
import com.e621.net.ui.components.formatCount
import com.e621.net.ui.components.detailContentPadding
import com.e621.net.ui.components.glassSurface
import com.e621.net.ui.components.graphicalScale
import com.e621.net.ui.components.rememberNotificationPermission
import com.e621.net.ui.isVideoPost
import com.e621.net.ui.isGifPost
import com.e621.net.ui.theme.Dock
import com.e621.net.ui.theme.Imagery
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.viewmodel.PostDetailViewModel

private enum class DetailPhase { Loading, Error, Content }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: Int,
    onBackClick: () -> Unit,
    onCommentsClick: (Int) -> Unit,
    onAuthorClick: (String) -> Unit,
    onPoolClick: (Int) -> Unit,
    onTagClick: (String) -> Unit,
    viewModel: PostDetailViewModel = hiltViewModel()
) {
    val post by viewModel.post.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val watchedArtists by viewModel.watchedArtists.collectAsStateWithLifecycle()
    val watchOperations by viewModel.watchOperations.collectAsStateWithLifecycle()
    val watchMessage by viewModel.watchMessage.collectAsStateWithLifecycle()
    val poolNames by viewModel.poolNames.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val motion = LocalE6Motion.current

    LaunchedEffect(watchMessage) {
        val message = watchMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearWatchMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = post?.artist?.takeIf(String::isNotBlank)?.let { "#$it" } ?: "Post #$postId",
                navigationIcon = {
                    GlassActionButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBackClick
                    )
                }
            )

            AnimatedContent(
                targetState = when {
                    post != null -> DetailPhase.Content
                    error != null -> DetailPhase.Error
                    loading -> DetailPhase.Loading
                    else -> DetailPhase.Loading
                },
                transitionSpec = {
                    fadeIn(motion.phaseFade) togetherWith fadeOut(motion.phaseFadeOut)
                },
                label = "postDetailPhase",
                modifier = Modifier.fillMaxSize()
            ) { phase ->
                when (phase) {
                    DetailPhase.Loading -> LoadingIndicator(message = "Loading post…")

                    DetailPhase.Error -> ErrorState(
                        message = error.orEmpty(),
                        onRetry = viewModel::loadPost
                    )

                    DetailPhase.Content -> post?.let { current ->
                        PostDetailBody(
                            post = current,
                            poolNames = poolNames,
                            watchedArtists = watchedArtists,
                            watchOperations = watchOperations,
                            onVote = viewModel::toggleVote,
                            onFavorite = viewModel::toggleFavorite,
                            onSubscribe = viewModel::subscribeArtist,
                            onUnsubscribe = viewModel::unsubscribeArtist,
                            onPermissionDenied = viewModel::notificationPermissionDenied,
                            onCommentsClick = { onCommentsClick(current.id) },
                            onAuthorClick = onAuthorClick,
                            onPoolClick = onPoolClick,
                            onTagClick = onTagClick,
                            onShare = {
                                sharePost(context, current.id)
                            },
                            onOpenInBrowser = {
                                openExternally(
                                    context,
                                    "https://e621.net/posts/${current.id}",
                                    "No app can open this link"
                                )
                            },
                            onDownload = { fileUrl ->
                                downloadFile(context, fileUrl)
                            }
                        )
                    }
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

internal fun fileSummary(width: Int, height: Int, extension: String?): String = buildString {
    if (width > 0 && height > 0) {
        append("$width×$height")
    }
    extension?.takeIf(String::isNotBlank)?.let {
        if (isNotEmpty()) append(" · ")
        append(it.uppercase())
    }
}.ifBlank { "Unknown file" }

internal fun sharePost(context: android.content.Context, postId: Int) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "https://e621.net/posts/$postId")
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Share post")) }
        .onFailure {
            Toast.makeText(context, "No app can share this link", Toast.LENGTH_SHORT).show()
        }
}

internal fun openExternally(context: android.content.Context, url: String, failureMessage: String) {
    val uri = runCatching { Uri.parse(url) }.getOrNull()
    if (uri == null) {
        Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        Toast.makeText(context, failureMessage, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun PostDetailBody(
    post: PostUi,
    poolNames: Map<Int, String>,
    watchedArtists: Set<String>,
    watchOperations: Set<String>,
    onVote: (Int) -> Unit,
    onFavorite: () -> Unit,
    onSubscribe: (String) -> Unit,
    onUnsubscribe: (String) -> Unit,
    onPermissionDenied: () -> Unit,
    onCommentsClick: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onPoolClick: (Int) -> Unit,
    onTagClick: (String) -> Unit,
    onShare: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDownload: (String) -> Unit
) {
    var tagsExpanded by rememberSaveable(post.id) { mutableStateOf(false) }
    val shapes = LocalE6Shapes.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = detailContentPadding(extra = Space.huge),
            verticalArrangement = Arrangement.spacedBy(Space.md)
        ) {
            item(key = "hero") {
                PostHero(post = post)
            }

            item(key = "metrics") {
                BentoRowOfMetrics(post = post, onCommentsClick = onCommentsClick)
            }

            item(key = "file") {
                BentoPair(
                    leading = {
                        Text(
                            text = "FILE",
                            style = MaterialTheme.typography.badge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = fileSummary(post.width, post.height, post.effectiveFileExt),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    },
                    trailing = {
                        Text(
                            text = "RATING",
                            style = MaterialTheme.typography.badge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Box(modifier = Modifier.padding(top = Space.xs)) {
                            RatingPill(rating = post.rating)
                        }
                    }
                )
            }

            item(key = "actions") {
                PostActionRail(
                    post = post,
                    onVote = onVote,
                    onFavorite = onFavorite,
                    onComments = onCommentsClick,
                    onShare = onShare,
                    onDownload = {
                        (post.fileUrl ?: post.sampleUrl)?.let(onDownload)
                    },
                    onOpenInBrowser = onOpenInBrowser
                )
            }

            post.artist?.takeIf(String::isNotBlank)?.let { artist ->
                item(key = "artist") {
                    ArtistCard(
                        artist = artist,
                        isWatched = artist in watchedArtists,
                        isBusy = artist in watchOperations,
                        onAuthorClick = { onAuthorClick(artist) },
                        onToggleWatch = {
                            if (artist in watchedArtists) onUnsubscribe(artist) else onSubscribe(artist)
                        },
                        onPermissionDenied = onPermissionDenied
                    )
                }
            }

            if (post.description.isNotBlank()) {
                item(key = "description") {
                    BentoCell(level = SurfaceLevel.Low) {
                        Text(
                            text = "DESCRIPTION",
                            style = MaterialTheme.typography.badge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Box(modifier = Modifier.padding(top = Space.sm)) {
                            DTextBody(
                                text = post.description,
                                onTagClick = onTagClick
                            )
                        }
                    }
                }
            }

            if (post.tags.isNotEmpty()) {
                item(key = "tags") {
                    TagCloudCard(
                        tags = post.tags,
                        expanded = tagsExpanded,
                        onToggleExpanded = { tagsExpanded = !tagsExpanded },
                        onTagClick = onTagClick
                    )
                }
            }

            if (post.poolIds.isNotEmpty()) {
                item(key = "pools") {
                    PoolBannerCard(
                        poolIds = post.poolIds,
                        poolNames = poolNames,
                        onPoolClick = onPoolClick
                    )
                }
            }

            item(key = "footer") {
                Text(
                    text = "Uploaded by ${post.uploader ?: "unknown"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space.sm),
                    textAlign = TextAlign.Center
                )
            }
        }

    }
}

@Composable
private fun PostHero(
    post: PostUi
) {
    val shapes = LocalE6Shapes.current
    val ratio = if (post.width > 0 && post.height > 0) {
        post.width.toFloat() / post.height.toFloat()
    } else {
        1f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio.coerceIn(0.6f, 1.9f))
            .clip(shapes.heroFull)
            .background(Color.Black)
    ) {
        if (post.isVideoPost) {
            val videoUrl = post.fileUrl ?: post.sampleUrl
            if (videoUrl != null) {
                VideoPlayer(
                    videoUrl = videoUrl,
                    modifier = Modifier.fillMaxSize(),
                    autoPlay = true
                )
            } else {
                MissingMediaNotice()
            }
        } else {
            ZoomableImage(

                model = if (post.isGifPost) post.fileUrl ?: post.sampleUrl else post.sampleUrl ?: post.previewUrl,
                hiResModel = if (post.isGifPost) null else post.fileUrl ?: post.sampleUrl,
                contentDescription = "Post ${post.id}",

                onDoubleTap = null,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.65f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.55f)
                    )
                )
        )
    }
}

@Composable
private fun MissingMediaNotice() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "No preview available",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
    }
}

@Composable
private fun BentoRowOfMetrics(
    post: PostUi,
    onCommentsClick: () -> Unit
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.sm)
    ) {
        BentoStatCell(
            label = "Score",
            value = formatCount(post.score),
            modifier = Modifier.weight(1f),
            order = BentoOrderLabels.First
        )
        BentoStatCell(
            label = "Favorites",
            value = formatCount(post.favCount),
            modifier = Modifier.weight(1f),
            order = BentoOrderLabels.Middle
        )
        BentoStatCell(
            label = "Comments",
            value = formatCount(post.commentCount),
            modifier = Modifier.weight(1f),
            order = BentoOrderLabels.Last,
            onClick = onCommentsClick
        )
    }
}

private object BentoOrderLabels {
    val First = BentoOrder.First
    val Middle = BentoOrder.Middle
    val Last = BentoOrder.Last
}

@Composable
private fun PostActionRail(
    post: PostUi,
    onVote: (Int) -> Unit,
    onFavorite: () -> Unit,
    onComments: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onOpenInBrowser: () -> Unit
) {
    val haptics = currentHaptics
    val colors = LocalE6Colors.current
    val shapes = LocalE6Shapes.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.scrimCard)
            .glassSurface(shape = shapes.scrimCard)
            .padding(horizontal = Space.sm, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        RailVoteButton(direction = 1, active = post.userVote == 1, count = post.score, onClick = { onVote(1) })
        RailVoteButton(direction = -1, active = post.userVote == -1, onClick = { onVote(-1) })
        RailIconButton(
            icon = if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (post.isFavorited) "Remove from favorites" else "Add to favorites",
            tint = if (post.isFavorited) colors.favorite else MaterialTheme.colorScheme.onSurface,
            onClick = {
                haptics.thump()
                onFavorite()
            }
        )
        RailIconButton(
            icon = Icons.AutoMirrored.Outlined.Comment,
            contentDescription = "Comments",
            onClick = {
                haptics.tick()
                onComments()
            }
        )
        RailIconButton(
            icon = Icons.Filled.Share,
            contentDescription = "Share",
            onClick = {
                haptics.tick()
                onShare()
            }
        )
        RailIconButton(
            icon = Icons.Filled.Download,
            contentDescription = "Download",
            onClick = {
                haptics.tick()
                onDownload()
            }
        )
        RailIconButton(
            icon = Icons.Filled.OpenInBrowser,
            contentDescription = "Open in browser",
            onClick = {
                haptics.tick()
                onOpenInBrowser()
            }
        )
    }
}

@Composable
private fun RailVoteButton(
    direction: Int,
    active: Boolean,
    onClick: () -> Unit,
    count: Int? = null
) {
    val haptics = currentHaptics
    val colors = LocalE6Colors.current
    val pressState = rememberPressScaleState(pressedScale = 0.84f)
    val tint = when {
        active && direction > 0 -> colors.upvote
        active -> colors.downvote
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .expressiveClickable(pressState) {
                haptics.thump()
                onClick()
            }
            .padding(horizontal = Space.md, vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (direction > 0) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = if (direction > 0) "Upvote" else "Downvote",
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        if (count != null) {
            AnimatedCount(
                value = count,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                formatter = ::formatCount
            )
        }
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.84f)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .expressiveClickable(pressState) {
                haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ArtistCard(
    artist: String,
    isWatched: Boolean,
    isBusy: Boolean,
    onAuthorClick: () -> Unit,
    onToggleWatch: () -> Unit,
    onPermissionDenied: () -> Unit
) {
    val haptics = currentHaptics
    val colors = LocalE6Colors.current
    val pressState = rememberPressScaleState(pressedScale = 0.97f)
    val permission = rememberNotificationPermission()

    BentoCell(
        modifier = Modifier.fillMaxWidth(),
        level = SurfaceLevel.Low,
        onClick = {
            haptics.tick()
            onAuthorClick()
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(name = artist, size = Imagery.avatarMd)
            Column(modifier = Modifier
                .weight(1f)
                .padding(start = Space.md)) {
                Text(
                    text = "ARTIST",
                    style = MaterialTheme.typography.badge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = artist,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isWatched) {
                            colors.favoriteContainer
                        } else {
                            SurfaceLevel.High.colors(MaterialTheme.colorScheme).container
                        }
                    )
                    .pressScale(pressState)
                    .expressiveClickable(pressState) {

                        haptics.thump()
                        if (isBusy) return@expressiveClickable
                        if (isWatched) {
                            onToggleWatch()
                        } else {

                            permission.ensureGranted { granted ->
                                if (granted) onToggleWatch() else onPermissionDenied()
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isWatched) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                    contentDescription = if (isWatched) "Unsubscribe from $artist" else "Subscribe to $artist",
                    tint = if (isWatched) colors.favorite else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicalScale(if (isBusy) 0.9f else 1f)
                )
            }
        }
        if (isBusy) {
            Text(
                text = "Updating subscription…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.xs)
            )
        }
    }
}

@Composable
private fun TagCloudCard(
    tags: List<TagUi>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onTagClick: (String) -> Unit
) {
    val grouped = remember(tags) { tags.groupBy { it.category } }
    val visible = remember(tags, expanded) { if (expanded) tags else tags.take(8) }

    BentoCell(
        modifier = Modifier.fillMaxWidth(),
        level = SurfaceLevel.Low
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "TAGS",
                style = MaterialTheme.typography.badge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${tags.size} in ${grouped.size} categories",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PillChipFlow(
            tags = visible,
            modifier = Modifier.padding(top = Space.sm),
            maxChips = visible.size,
            onTagClick = onTagClick
        )
        if (tags.size > 8) {
            Box(modifier = Modifier.padding(top = Space.sm)) {
                ExpandPillChip(
                    label = if (expanded) "Show fewer" else "Show ${tags.size - 8} more",
                    expanded = expanded,
                    onClick = onToggleExpanded
                )
            }
        }
    }
}

@Composable
private fun PoolBannerCard(
    poolIds: List<Int>,
    poolNames: Map<Int, String>,
    onPoolClick: (Int) -> Unit
) {
    val haptics = currentHaptics
    val single = poolIds.size == 1
    BentoCell(
        modifier = Modifier.fillMaxWidth(),
        level = SurfaceLevel.Base,
        border = true
    ) {
        Text(
            text = if (single) "COMIC" else "COMICS",
            style = MaterialTheme.typography.badge,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Space.sm),
            horizontalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            items(poolIds, key = { it }) { poolId ->
                val name = poolNames[poolId]?.replace('_', ' ')
                ExpressiveFilterChip(
                    label = name ?: if (single) "Read comic" else "Read comic #$poolId",
                    selected = false,
                    onClick = {
                        haptics.tick()
                        onPoolClick(poolId)
                    }
                )
            }
        }
    }
}
