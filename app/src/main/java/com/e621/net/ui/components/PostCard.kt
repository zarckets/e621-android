package com.e621.net.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size
import com.e621.net.ui.PostUi
import com.e621.net.ui.Rating
import com.e621.net.ui.TagUi
import com.e621.net.ui.screen.openExternally
import com.e621.net.ui.screen.sharePost
import com.e621.net.ui.effectiveFileExt
import com.e621.net.ui.isGifPost
import com.e621.net.ui.isVideoPost
import com.e621.net.ui.theme.Imagery
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.E6ShapesDefaults
import com.e621.net.ui.theme.RatingExplicit
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.RatingQuestionable
import com.e621.net.ui.theme.RatingSafe
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.currentHaptics
import kotlin.math.abs

@Composable
fun PostCard(
    post: PostUi,
    onClick: () -> Unit,
    onFavoriteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shapes = LocalE6Shapes.current
    val haptics = currentHaptics
    val context = LocalContext.current
    val pressState = rememberPressScaleState(pressedScale = 0.97f)
    val containerColor = SurfaceLevel.Base.colors(MaterialTheme.colorScheme).container
    val shape = shapes.thumbnail

    val preview = LocalQuickActionPreview.current
    val performQuickAction: (QuickAction) -> Unit = { action ->
        haptics.thump()
        when (action) {
            QuickAction.Like -> onFavoriteClick?.invoke()
            QuickAction.Download -> (post.fileUrl ?: post.sampleUrl)?.let { downloadFile(context, it) }
            QuickAction.Share -> sharePost(context, post.id)
            QuickAction.Open -> openExternally(
                context,
                "https://e621.net/posts/${post.id}",
                "No app can open this link"
            )
        }
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .expressiveClickable(pressState) {
                haptics.tick()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier.pointerInput(post.id) {

                detectDragGesturesAfterLongPress(
                    onDragStart = { preview.begin(post) },
                    onDrag = { change, delta ->
                        change.consume()
                        preview.move(delta)
                    },
                    onDragEnd = {
                        preview.end()?.let(performQuickAction)
                    },
                    onDragCancel = { preview.cancel() }
                )
            }
        ) {
            PostPreview(
                post = post,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(previewAspectRatio(post))
                    .clip(shape),
                contentDescription = "Post #${post.id}"
            )

            if (post.isVideoPost || post.isGifPost) {
                MediaKindBadge(
                    post = post,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(Space.sm)
                )
            }

            if (post.isVideoPost) {
                VideoPlayOverlay(modifier = Modifier.align(Alignment.Center))
            }

            MetricPill(
                text = formatCount(post.score),
                animatedValue = post.score,
                icon = Icons.Filled.KeyboardArrowUp,
                containerColor = Color.Black.copy(alpha = 0.42f),
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(Space.sm)
            )

            if (onFavoriteClick != null) {
                FavoriteButton(
                    isFavorited = post.isFavorited,
                    onClick = {
                        haptics.thump()
                        onFavoriteClick()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Space.sm)
                )
            }
        }

        if (post.artist != null || post.commentCount > 0) {
            PostMetaStrip(
                post = post,
                modifier = Modifier.padding(
                    start = Space.sm,
                    end = Space.sm,
                    top = Space.sm,
                    bottom = Space.md
                )
            )
        }
    }
}

fun previewAspectRatio(post: PostUi): Float =
    if (post.width > 0 && post.height > 0) {
        post.width.toFloat() / post.height.toFloat()
    } else {
        1f
    }

@Composable
private fun PostPreview(
    post: PostUi,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val shapes = LocalE6Shapes.current
    val context = LocalContext.current
    val request = remember(post.previewUrl, post.sampleUrl) {
        ImageRequest.Builder(context)
            .data(post.previewUrl ?: post.sampleUrl)
            .crossfade(true)
            .size(Size(512, 512))
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentScale = ContentScale.Crop,
        loading = {

            Box(modifier = Modifier.fillMaxSize()) {
                ShimmerBox(
                    modifier = Modifier.fillMaxSize(),
                    shape = shapes.thumbnail
                )
                if (post.isGifPost || post.isVideoPost) {
                    MorphingLoader(
                        size = 30.dp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.BrokenImage,
                    contentDescription = "Preview unavailable",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    )
}

@Composable
fun PostMetaStrip(
    post: PostUi,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        if (post.artist != null) {
            Text(
                text = post.artist,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        if (post.commentCount > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Comment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                AnimatedCount(
                    value = post.commentCount,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    formatter = ::formatCount
                )
            }
        }
    }
}

@Composable
fun RatingBadge(
    rating: Rating,
    modifier: Modifier = Modifier
) {
    val colors = LocalE6Colors.current
    val accent = when (rating) {
        Rating.SAFE -> RatingSafe
        Rating.QUESTIONABLE -> RatingQuestionable
        Rating.EXPLICIT -> RatingExplicit
    }
    val container = when (rating) {
        Rating.SAFE -> colors.ratingSafeContainer
        Rating.QUESTIONABLE -> colors.ratingQuestionableContainer
        Rating.EXPLICIT -> colors.ratingExplicitContainer
    }
    val content = when (rating) {
        Rating.SAFE -> colors.ratingSafeContent
        Rating.QUESTIONABLE -> colors.ratingQuestionableContent
        Rating.EXPLICIT -> colors.ratingExplicitContent
    }

    Row(
        modifier = modifier

            .clip(E6ShapesDefaults.ratingBadge)
            .background(container.copy(alpha = 0.94f))
            .padding(horizontal = Space.sm, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rating.label,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun MediaKindBadge(
    post: PostUi,
    modifier: Modifier = Modifier
) {
    val isGif = post.isGifPost
    val label = when {
        isGif -> "GIF"
        else -> post.effectiveFileExt?.uppercase()?.takeIf { it.isNotBlank() } ?: "VIDEO"
    }
    GlassPill(
        text = label,
        icon = if (isGif) Icons.Outlined.GifBox else Icons.Filled.PlayArrow,
        contentColor = Color.White,
        modifier = modifier
    )
}

@Composable
fun FavoriteButton(
    isFavorited: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val motion = LocalE6Motion.current
    val colors = LocalE6Colors.current

    val pulse = remember { Animatable(1f) }
    val pressState = rememberPressScaleState(pressedScale = 0.86f)

    LaunchedEffect(isFavorited) {
        if (motion.reduced) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        if (isFavorited) {
            pulse.snapTo(1.45f)
        }
        pulse.animateTo(1f, motion.pressBouncy)
    }

    Box(
        modifier = modifier
            .pressScale(pressState)
            .size(size)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .expressiveClickable(pressState) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (isFavorited) "Remove from favorites" else "Add to favorites",
            tint = if (isFavorited) colors.favorite else Color.White,
            modifier = Modifier
                .size(size * 0.55f)
                .graphicalScale(pulse.value)
        )
    }
}

@Composable
fun ScoreIndicator(
    score: Int,
    upVotes: Int = 0,
    downVotes: Int = 0,
    showDetails: Boolean = false,
    userVote: Int = 0
) {
    val colors = LocalE6Colors.current
    val upActive = userVote == 1
    val downActive = userVote == -1

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = "Upvote",
            modifier = Modifier.size(20.dp),
            tint = if (upActive) colors.upvote else MaterialTheme.colorScheme.onSurfaceVariant
        )
        AnimatedCount(
            value = score,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            formatter = ::formatCount,
            color = when {
                upActive -> colors.upvote
                downActive -> colors.downvote
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Downvote",
            modifier = Modifier.size(20.dp),
            tint = if (downActive) colors.downvote else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (showDetails && (upVotes > 0 || downVotes > 0)) {
            Text(
                text = "($upVotes / $downVotes)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = Space.xs)
            )
        }
    }
}

@Composable
fun TagChip(
    name: String,
    color: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = RadiusFullPercent))
            .background(color.copy(alpha = 0.16f))
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                }
            )
            .padding(horizontal = Space.sm, vertical = 2.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TagChipGroup(
    tags: List<TagUi>,
    onTagClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tags.take(8).forEach { tag ->
            CategoryPillChip(
                tag = tag,
                onClick = onTagClick?.let { callback -> { callback(tag.name) } }
            )
        }
    }
}

const val QUICK_ACTION_THRESHOLD_PX = 56f

enum class QuickAction(val label: String) {
    Like("Like"),
    Download("Download"),
    Share("Share"),
    Open("Open on e621")
}

fun resolveQuickAction(dragX: Float, dragY: Float, threshold: Float = QUICK_ACTION_THRESHOLD_PX): QuickAction? {
    if (abs(dragX) < threshold && abs(dragY) < threshold) return null
    return if (abs(dragX) >= abs(dragY)) {
        if (dragX > 0f) QuickAction.Download else QuickAction.Like
    } else {
        if (dragY > 0f) QuickAction.Open else QuickAction.Share
    }
}

private val avatarPalette = listOf(
    Color(0xFFE91E63),
    Color(0xFF9C27B0),
    Color(0xFF3F51B5),
    Color(0xFF2196F3),
    Color(0xFF009688),
    Color(0xFF4CAF50),
    Color(0xFFFF9800),
    Color(0xFF795548),
    Color(0xFF607D8B)
)

@Composable
fun UserAvatar(
    name: String,
    url: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = Imagery.avatarSm
) {
    val fallback = avatarPalette[Math.floorMod(name.hashCode(), avatarPalette.size)]
    val container = if (url != null) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        fallback
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = "Avatar of $name",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
                error = { AvatarInitials(name) }
            )
        } else {
            AvatarInitials(name)
        }
    }
}

@Composable
private fun AvatarInitials(name: String) {
    Text(
        text = name.take(2).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PostThumbnail(
    post: PostUi,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Post #${post.id}"
) {
    val context = LocalContext.current
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(post.previewUrl ?: post.sampleUrl)
            .crossfade(true)
            .size(Size(400, 400))
            .build(),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
fun PostThumbnailPlaceholder(modifier: Modifier = Modifier) {
    ShimmerBox(modifier = modifier, shape = RoundedCornerShape(percent = RadiusFullPercent))
}

val mediaImageIcon: ImageVector = Icons.Outlined.BrokenImage
