package com.e621.net.ui.components

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun isNearEnd(
    totalItems: Int,
    lastVisibleIndex: Int,
    prefetchDistance: Int = 8
): Boolean {
    if (totalItems <= 0 || lastVisibleIndex < 0) return false
    return lastVisibleIndex >= (totalItems - prefetchDistance.coerceAtLeast(1)).coerceAtLeast(0)
}

@Composable
fun LoadMoreEffect(
    gridState: LazyStaggeredGridState,
    itemCount: Int,
    isLoading: Boolean,
    hasMore: Boolean = true,
    prefetchDistance: Int = 8,
    onLoadMore: () -> Unit
) {
    val currentItemCount by rememberUpdatedState(itemCount)
    val currentLoading by rememberUpdatedState(isLoading)
    val currentHasMore by rememberUpdatedState(hasMore)
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)

    LaunchedEffect(gridState, prefetchDistance) {
        snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: -1
        }
            .distinctUntilChanged()
            .collect { lastVisible ->
                if (
                    currentHasMore &&
                    !currentLoading &&
                    isNearEnd(currentItemCount, lastVisible, prefetchDistance)
                ) {
                    currentOnLoadMore()
                }
            }
    }
}
