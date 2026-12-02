package com.e621.net.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.e621.net.ui.UserUi
import com.e621.net.ui.components.BentoCell
import com.e621.net.ui.components.BentoInfoCell
import com.e621.net.ui.components.BentoOrder
import com.e621.net.ui.components.BentoStatCell
import com.e621.net.ui.components.EmptyState
import com.e621.net.ui.components.ErrorState
import com.e621.net.ui.components.ExpressiveBottomSheet
import com.e621.net.ui.components.ExpressiveFilterChip
import com.e621.net.ui.components.SheetActionRow
import com.e621.net.ui.components.GlassActionButton
import com.e621.net.ui.components.GlassTopBar
import com.e621.net.ui.components.LoadingIndicator
import com.e621.net.ui.components.SuccessPill
import com.e621.net.ui.components.UserAvatar
import com.e621.net.ui.components.detailContentPadding
import com.e621.net.ui.components.formatCount
import com.e621.net.ui.theme.Imagery
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.badge
import com.e621.net.ui.viewmodel.ProfileViewModel

private enum class ProfilePhase { Loading, Error, SignedOut, SignedIn }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onSettingsClick: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val motion = LocalE6Motion.current
    var showSignOutSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.loadProfile() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopBar(
                title = user?.name?.let { "@$it" } ?: "Profile",
                subtitle = user?.level,
                actions = {
                    GlassActionButton(
                        icon = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        onClick = onSettingsClick
                    )
                }
            )

            AnimatedContent(
                targetState = when {
                    loading && user == null -> ProfilePhase.Loading
                    error != null && user == null -> ProfilePhase.Error
                    isLoggedIn && user != null -> ProfilePhase.SignedIn
                    else -> ProfilePhase.SignedOut
                },
                transitionSpec = {
                    fadeIn(motion.phaseFade) togetherWith fadeOut(motion.phaseFadeOut)
                },
                label = "profilePhase",
                modifier = Modifier.fillMaxSize()
            ) { phase ->
                when (phase) {
                    ProfilePhase.Loading -> LoadingIndicator(message = "Loading profile…")

                    ProfilePhase.Error -> ErrorState(
                        message = error.orEmpty(),
                        onRetry = viewModel::loadProfile
                    )

                    ProfilePhase.SignedOut -> SignedOutOnboarding(
                        onLoginClick = onLoginClick
                    )

                    ProfilePhase.SignedIn -> user?.let {
                        ProfileContent(
                            user = it,
                            onSignOutClick = { showSignOutSheet = true }
                        )
                    }
                }
            }
        }
    }

    if (showSignOutSheet) {
        ExpressiveBottomSheet(
            title = "Sign out",
            subtitle = "Your saved API key and cached pages are removed from this device",
            onDismissRequest = { showSignOutSheet = false }
        ) {
            Text(
                text = "You can sign back in at any time from this screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SheetActionRow(
                confirmLabel = "Sign out",
                onConfirm = {
                    showSignOutSheet = false
                    viewModel.logout()
                },
                onDismiss = { showSignOutSheet = false }
            )
        }
    }
}

@Composable
private fun SignedOutOnboarding(onLoginClick: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = detailContentPadding(),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        item {
            BentoCell(
                modifier = Modifier.fillMaxWidth(),
                level = SurfaceLevel.Base
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Sign in to see your profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space.md)
                )
                Text(
                    text = "Track your uploads, comments, favorites and tag edits, and manage them from one place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space.sm)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space.lg),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveFilterChip(
                        label = "Sign in",
                        selected = true,
                        onClick = onLoginClick
                    )
                }
            }
        }

        item {
            BentoCell(
                modifier = Modifier.fillMaxWidth(),
                level = SurfaceLevel.Low
            ) {
                Text(
                    text = "WHAT YOU GET",
                    style = MaterialTheme.typography.badge,
                    color = MaterialTheme.colorScheme.primary
                )
                listOf(
                    "Vote and favorite while browsing",
                    "Private collections of your favorites",
                    "Background alerts for the artists you follow"
                ).forEach { line ->
                    Text(
                        text = "•  $line",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Space.xs)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileContent(user: UserUi, onSignOutClick: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = detailContentPadding(),
        verticalArrangement = Arrangement.spacedBy(Space.md)
    ) {
        item {
            BentoCell(
                modifier = Modifier.fillMaxWidth(),
                level = SurfaceLevel.Base
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(user = user)
                    Column(modifier = Modifier.padding(start = Space.md)) {
                        Text(
                            text = user.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Box(modifier = Modifier.padding(top = Space.xs)) {
                            SuccessPill(text = user.level)
                        }
                    }
                }
            }
        }

        item {
            ProfileStatsGrid(user = user)
        }

        item {
            BentoInfoCell(
                title = "Sign out",
                subtitle = "Removes your saved API key and cached pages from this device",
                eyebrow = "Account",
                level = SurfaceLevel.Low,
                order = BentoOrder.Last,
                accent = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
                onClick = onSignOutClick,
                trailing = {
                    Text(
                        text = "Sign out",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            )
        }
    }
}

@Composable
private fun ProfileStatsGrid(user: UserUi) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            BentoStatCell(
                label = "Uploads",
                value = formatCount(user.postCount),
                modifier = Modifier.weight(1f),
                order = BentoOrder.First
            )
            BentoStatCell(
                label = "Comments",
                value = formatCount(user.commentCount),
                modifier = Modifier.weight(1f),
                order = BentoOrder.Last,
                level = SurfaceLevel.Low
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            BentoStatCell(
                label = "Favorites",
                value = formatCount(user.favoriteCount),
                modifier = Modifier.weight(1f),
                order = BentoOrder.Middle,
                level = SurfaceLevel.Low
            )
            BentoStatCell(
                label = "Edits",
                value = formatCount(user.tagCount),
                modifier = Modifier.weight(1f),
                order = BentoOrder.Middle
            )
        }
    }
}

@Composable
private fun ProfileAvatar(user: UserUi) {
    val url = user.avatarUrl
    if (url.isNullOrBlank()) {

        Box(
            modifier = Modifier
                .size(Imagery.avatarLg)
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = user.name.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = "Avatar of ${user.name}",
            modifier = Modifier
                .size(Imagery.avatarLg)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            error = { UserAvatar(name = user.name, size = Imagery.avatarLg) }
        )
    }
}
