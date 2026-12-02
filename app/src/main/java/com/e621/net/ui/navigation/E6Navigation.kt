package com.e621.net.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.e621.net.ui.components.DockItem
import com.e621.net.ui.components.DockVisibility
import com.e621.net.ui.components.FloatingDock
import com.e621.net.ui.components.rememberDockVisibility
import com.e621.net.ui.screen.AuthorScreen
import com.e621.net.ui.screen.CommentsScreen
import com.e621.net.ui.screen.FavoritesScreen
import com.e621.net.ui.screen.FeedScreen
import com.e621.net.ui.screen.LoginScreen
import com.e621.net.ui.screen.PoolScreen
import com.e621.net.ui.screen.PostDetailScreen
import com.e621.net.ui.screen.ProfileScreen
import com.e621.net.ui.screen.SearchScreen
import com.e621.net.ui.screen.ScrollModeScreen
import com.e621.net.ui.screen.SettingsScreen
import com.e621.net.ui.screen.SubscriptionsScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val EmphasisedDecelerate = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val EmphasisedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

private const val NavTransitionMillis = 340

@Composable
fun E6NavHost(
    deepLink: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()

    val dockVisibility = rememberDockVisibility()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route?.let { route ->
        val rootRoute = route.substringBefore('?').substringBefore('/')
        bottomNavItems.any { rootRoute == it.route }
    } == true

    val canGoBack = navController.previousBackStackEntry != null

    val backDrag = remember { Animatable(0f) }
    val backDragScope = rememberCoroutineScope()
    var hostWidth by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            val parts = deepLink.split("/")
            if (parts.size == 2 && parts[0] == "post") {
                val postId = parts[1].toIntOrNull()
                if (postId != null) {
                    navController.navigate(Route.PostDetail.createRoute(postId)) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }
            onDeepLinkConsumed()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { hostWidth = it.width.toFloat() }

            .graphicsLayer { translationX = backDrag.value }
    ) {
        NavHost(
            navController = navController,
            startDestination = Route.Feed.BASE,
            modifier = Modifier.fillMaxSize(),

            enterTransition = {
                slideInHorizontally(tween(NavTransitionMillis, easing = EmphasisedDecelerate)) { it / 8 } +
                    fadeIn(tween(NavTransitionMillis, easing = EmphasisedDecelerate))
            },
            exitTransition = {
                slideOutHorizontally(tween(NavTransitionMillis, easing = EmphasisedAccelerate)) { -it / 16 } +
                    fadeOut(tween(200))
            },
            popEnterTransition = {
                slideInHorizontally(tween(NavTransitionMillis, easing = EmphasisedDecelerate)) { -it / 16 } +
                    fadeIn(tween(NavTransitionMillis, easing = EmphasisedDecelerate))
            },
            popExitTransition = {
                slideOutHorizontally(tween(NavTransitionMillis, easing = EmphasisedAccelerate)) { it / 8 } +
                    fadeOut(tween(200))
            }
        ) {
            composable(
                route = Route.Feed.route,
                arguments = listOf(navArgument("tags") { type = NavType.StringType; defaultValue = "" })
            ) { backStackEntry ->
                val tags = backStackEntry.arguments?.getString("tags") ?: ""
                FeedScreen(
                    initialTags = tags,
                    onPostClick = { postId ->
                        navController.navigate(Route.PostDetail.createRoute(postId))
                    },
                    onSearchClick = {
                        navController.navigate(Route.Search.BASE)
                    },
                    onScrollModeClick = {
                        navController.navigate(Route.ScrollMode.route)
                    },
                    onDockScrollDelta = { delta -> dockVisibility.onScrolled(delta) },
                    onDockReveal = { dockVisibility.reveal() }
                )
            }

            composable(
                route = Route.Search.route,
                arguments = listOf(navArgument("query") {
                    type = NavType.StringType
                    defaultValue = ""
                })
            ) { backStackEntry ->
                val initialQuery = backStackEntry.arguments?.getString("query").orEmpty()
                SearchScreen(
                    initialQuery = initialQuery,
                    onPostClick = { postId ->
                        navController.navigate(Route.PostDetail.createRoute(postId))
                    },
                    onDockScrollDelta = { delta -> dockVisibility.onScrolled(delta) },
                    onDockReveal = { dockVisibility.reveal() }
                )
            }

            composable(Route.Favorites.route) {
                FavoritesScreen(
                    onPostClick = { postId ->
                        navController.navigate(Route.PostDetail.createRoute(postId))
                    },
                    onDockScrollDelta = { delta -> dockVisibility.onScrolled(delta) },
                    onDockReveal = { dockVisibility.reveal() }
                )
            }

            composable(Route.Profile.route) {
                ProfileScreen(
                    onSettingsClick = {
                        navController.navigate(Route.Settings.route)
                    },
                    onLoginClick = {
                        navController.navigate(Route.Login.route)
                    }
                )
            }

            composable(
                route = Route.PostDetail.route,
                arguments = listOf(navArgument("postId") { type = NavType.IntType })
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getInt("postId") ?: return@composable
                PostDetailScreen(
                    postId = postId,
                    onBackClick = { navController.popBackStack() },
                    onCommentsClick = {
                        navController.navigate(Route.Comments.createRoute(postId))
                    },
                    onAuthorClick = { author ->
                        navController.navigate(Route.Author.createRoute(author))
                    },
                    onPoolClick = { poolId ->
                        navController.navigate(Route.Pool.createRoute(poolId))
                    },
                    onTagClick = { tag ->
                        navController.navigate(Route.Search.createRoute(tag))
                    }
                )
            }

            composable(
                route = Route.Comments.route,
                arguments = listOf(navArgument("postId") { type = NavType.IntType })
            ) { backStackEntry ->
                val postId = backStackEntry.arguments?.getInt("postId") ?: return@composable
                CommentsScreen(
                    postId = postId,
                    onBackClick = { navController.popBackStack() },
                    onTagClick = { tag ->
                        navController.navigate(Route.Search.createRoute(tag))
                    }
                )
            }

            composable(
                route = Route.Author.route,
                arguments = listOf(navArgument("name") { type = NavType.StringType })
            ) { backStackEntry ->
                val name = backStackEntry.arguments?.getString("name") ?: return@composable
                AuthorScreen(
                    authorName = name,
                    onBackClick = { navController.popBackStack() },
                    onPostClick = { postId ->
                        navController.navigate(Route.PostDetail.createRoute(postId))
                    },
                    onDockScrollDelta = { delta -> dockVisibility.onScrolled(delta) },
                    onDockReveal = { dockVisibility.reveal() }
                )
            }

            composable(
                route = Route.Pool.route,
                arguments = listOf(navArgument("poolId") { type = NavType.IntType })
            ) { backStackEntry ->
                val poolId = backStackEntry.arguments?.getInt("poolId") ?: return@composable
                PoolScreen(
                    poolId = poolId,
                    onBackClick = { navController.popBackStack() },
                    onPostClick = { postId ->
                        navController.navigate(Route.PostDetail.createRoute(postId))
                    }
                )
            }

            composable(Route.Login.route) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Route.Feed.BASE) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    }
                )
            }

            composable(Route.Settings.route) {
                SettingsScreen(
                    onBackClick = { navController.popBackStack() },
                    onSubscriptionsClick = { navController.navigate(Route.Subscriptions.route) }
                )
            }

            composable(Route.Subscriptions.route) {
                SubscriptionsScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(Route.ScrollMode.route) {
                ScrollModeScreen(
                    onBackClick = { navController.popBackStack() },
                    onCommentsClick = { postId ->
                        navController.navigate(Route.Comments.createRoute(postId))
                    },
                    onAuthorClick = { author ->
                        if (author.isNotBlank()) navController.navigate(Route.Author.createRoute(author))
                    }
                )
            }
        }

        FloatingDock(
            visibility = if (showBottomBar) dockVisibility.value else DockVisibility.Hidden,
            items = bottomNavItems.map { item ->
                val selected = currentDestination?.hierarchy?.any { destination ->
                    destination.route
                        ?.substringBefore('?')
                        ?.substringBefore('/') == item.route
                } == true

                DockItem(
                    label = item.label,
                    selectedIcon = item.selectedIcon,
                    unselectedIcon = item.unselectedIcon,
                    selected = selected,
                    onClick = {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    PredictiveBackHandler(enabled = canGoBack) { progress ->
        try {
            progress.collect { event ->
                backDrag.snapTo(hostWidth / 8f * event.progress.coerceIn(0f, 1f))
            }

            navController.popBackStack()
            backDragScope.launch {
                backDrag.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(NavTransitionMillis, easing = EmphasisedAccelerate)
                )
            }
        } catch (cancelled: CancellationException) {

            backDragScope.launch {
                backDrag.animateTo(0f, tween(220, easing = EmphasisedDecelerate))
            }
        }
    }
}
