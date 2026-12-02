package com.e621.net.ui.screen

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.e621.net.ui.CommentUi
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.DTextBody
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.ExpressiveSnackbarHost
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.MorphingLoader
import com.e621.net.ui.components.MetricPill
import com.e621.net.ui.components.UserAvatar
import com.e621.net.ui.components.detailContentPadding
import com.e621.net.ui.components.expressiveClickable
import com.e621.net.ui.components.rememberPressScaleState
import com.e621.net.ui.theme.Imagery
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.viewmodel.CommentPostEvent
import com.e621.net.ui.viewmodel.CommentsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsScreen(
    postId: Int,
    onBackClick: () -> Unit,
    onTagClick: (String) -> Unit,
    viewModel: CommentsViewModel = hiltViewModel()
) {
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val avatars by viewModel.avatars.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val posting by viewModel.posting.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var draft by remember { mutableStateOf("") }

    LaunchedEffect(postId) { viewModel.loadComments() }

    LaunchedEffect(Unit) {
        viewModel.postEvents.collect { event ->
            when (event) {
                is CommentPostEvent.Success -> {
                    draft = ""
                    snackbarHostState.showSnackbar("Comment posted")
                }

                is CommentPostEvent.Failure -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = "Comments",
                subtitle = when {
                    comments.isNotEmpty() -> "${comments.size} on post #$postId"
                    else -> "Post #$postId"
                },
                navigationIcon = {
                    GlassActionButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBackClick
                    )
                }
            )

            when {
                error != null && comments.isEmpty() -> ErrorState(
                    message = error.orEmpty(),
                    onRetry = viewModel::loadComments
                )

                loading && comments.isEmpty() -> LoadingIndicator(message = "Loading comments…")

                comments.isEmpty() -> EmptyState(message = "No comments yet. Be the first.")

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),

                    contentPadding = PaddingValues(
                        start = Space.lg,
                        end = Space.lg,
                        top = Space.sm,
                        bottom = Space.giant * 2
                    ),
                    verticalArrangement = Arrangement.spacedBy(Space.sm)
                ) {
                    items(items = comments, key = { it.id }) { comment ->
                        CommentCard(
                            comment = comment,
                            avatarUrl = avatars[comment.creatorId],
                            onTagClick = onTagClick
                        )
                    }
                }
            }
        }

        CommentComposer(
            value = draft,
            posting = posting,
            onValueChange = { draft = it },
            onSubmit = {
                if (draft.isNotBlank()) viewModel.postComment(draft)
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        ExpressiveSnackbarHost(
            hostState = snackbarHostState,
            dockAware = false,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun CommentCard(
    comment: CommentUi,
    avatarUrl: String?,
    onTagClick: (String) -> Unit
) {
    BentoCell(
        modifier = Modifier.fillMaxWidth(),
        level = if (comment.isHidden) SurfaceLevel.Lowest else SurfaceLevel.Low,
        border = comment.isHidden
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(name = comment.creatorName, url = avatarUrl, size = Imagery.avatarSm)
            Column(modifier = Modifier.padding(start = Space.sm)) {
                Text(
                    text = comment.creatorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = formatCommentTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(modifier = Modifier.padding(start = Space.sm)) {
                MetricPill(
                    text = comment.score.toString(),
                    containerColor = if (comment.score >= 0) {
                        SurfaceLevel.High.colors(MaterialTheme.colorScheme).container
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                )
            }
        }

        if (comment.isHidden) {
            Text(
                text = "Hidden by the uploader",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.sm)
            )
        } else {
            Box(modifier = Modifier.padding(top = Space.sm)) {
                DTextBody(text = comment.body, onTagClick = onTagClick)
            }
        }
    }
}

@Composable
private fun CommentComposer(
    value: String,
    posting: Boolean,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = currentHaptics
    val canSend = value.isNotBlank() && !posting

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.lg)
            .padding(bottom = Space.lg)
    ) {
        Surface(
            shape = RoundedCornerShape(RadiusFullPercent),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f),
                    enabled = !posting,
                    singleLine = false,
                    maxLines = 4,
                    placeholder = {
                        Text(
                            text = "Add a comment…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(RadiusFullPercent))
                        .background(
                            if (canSend) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        )
                        .expressiveClickable(
                            rememberPressScaleState(pressedScale = 0.86f),
                            enabled = canSend
                        ) {
                            haptics.thump()
                            onSubmit()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (posting) {
                        MorphingLoader(
                            size = 20.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Post comment",
                            tint = if (canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatCommentTime(isoDate: String): String {
    if (isoDate.isBlank()) return ""
    return runCatching {
        val instant = java.time.OffsetDateTime.parse(isoDate).toInstant()
        val now = java.time.Instant.now()
        val seconds = (now.epochSecond - instant.epochSecond).coerceAtLeast(0)
        when {
            seconds < 60 -> "just now"
            seconds < 3_600 -> "${seconds / 60} min ago"
            seconds < 86_400 -> "${seconds / 3_600} hr ago"
            seconds < 2_592_000 -> "${seconds / 86_400} d ago"
            seconds < 31_536_000 -> "${seconds / 2_592_000} mo ago"
            else -> "${seconds / 31_536_000} yr ago"
        }
    }.getOrElse { isoDate }
}
