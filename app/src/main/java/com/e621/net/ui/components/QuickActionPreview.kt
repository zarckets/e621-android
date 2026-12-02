package com.e621.net.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.e621.net.ui.PostUi
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes

@Stable
class QuickActionPreviewController {

    var post by mutableStateOf<PostUi?>(null)
        private set

    var hint by mutableStateOf<QuickAction?>(null)
        private set

    private var travel = Offset.Zero

    val visible: Boolean get() = post != null

    fun begin(post: PostUi) {
        this.post = post
        travel = Offset.Zero
        hint = null
    }

    fun move(delta: Offset) {
        travel += delta
        hint = resolveQuickAction(travel.x, travel.y)
    }

    fun end(): QuickAction? {
        val armed = hint
        post = null
        hint = null
        travel = Offset.Zero
        return armed
    }

    fun cancel() {
        post = null
        hint = null
        travel = Offset.Zero
    }
}

val LocalQuickActionPreview = staticCompositionLocalOf { QuickActionPreviewController() }

@Composable
fun QuickActionPreviewHost(
    controller: QuickActionPreviewController,
    modifier: Modifier = Modifier
) {
    val post = controller.post

    var lastPost by remember { mutableStateOf<PostUi?>(null) }
    if (post != null) lastPost = post

    val context = LocalPlatformContext.current
    val shapes = LocalE6Shapes.current
    val motion = LocalE6Motion.current

    val scrim by animateFloatAsState(
        targetValue = when {
            post == null -> 0f
            controller.hint != null -> 0.82f
            else -> 0.62f
        },
        animationSpec = motion.effects(),
        label = "previewScrim"
    )

    AnimatedVisibility(
        visible = post != null,
        enter = fadeIn(motion.phaseFade) +
            scaleIn(motion.spatial(), initialScale = 0.72f),
        exit = fadeOut(motion.phaseFadeOut) +
            scaleOut(motion.spatial(), targetScale = 0.86f),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrim)),
            contentAlignment = Alignment.Center
        ) {

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .fillMaxHeight(0.62f)
                        .clip(shapes.heroFull)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(lastPost?.sampleUrl ?: lastPost?.previewUrl)
                            .build(),
                        contentDescription = lastPost?.let { "Post #${it.id}" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                QuickActionBubble(
                    action = QuickAction.Share,
                    icon = Icons.Filled.Share,
                    active = controller.hint,
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = -(BubbleSize + BubbleGap))
                )
                QuickActionBubble(
                    action = QuickAction.Open,
                    icon = Icons.Filled.OpenInBrowser,
                    active = controller.hint,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = BubbleSize + BubbleGap)
                )
                QuickActionBubble(
                    action = QuickAction.Like,
                    icon = Icons.Filled.Favorite,
                    active = controller.hint,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = -(BubbleSize + BubbleGap))
                )
                QuickActionBubble(
                    action = QuickAction.Download,
                    icon = Icons.Filled.Download,
                    active = controller.hint,
                    modifier = Modifier.align(Alignment.CenterEnd).offset(x = BubbleSize + BubbleGap)
                )
            }

            AnimatedVisibility(
                visible = controller.hint != null,
                enter = fadeIn(motion.phaseFade) + scaleIn(motion.press(), initialScale = 0.8f),
                exit = fadeOut(motion.phaseFadeOut),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
            ) {
                Text(
                    text = controller.hint?.label.orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private val BubbleSize = 52.dp
private val BubbleGap = 10.dp

@Composable
private fun QuickActionBubble(
    action: QuickAction,
    icon: ImageVector,
    active: QuickAction?,
    modifier: Modifier = Modifier
) {
    val isActive = active == action
    val emphasis by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = LocalE6Motion.current.press(),
        label = "bubbleEmphasis"
    )
    Box(
        modifier = modifier
            .size(BubbleSize)
            .graphicsLayer {
                val scale = 1f + 0.24f * emphasis
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = action.label,
            tint = if (isActive) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(24.dp)
        )
    }
}
