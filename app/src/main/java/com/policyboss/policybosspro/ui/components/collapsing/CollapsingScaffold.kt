package com.policyboss.policybosspro.ui.components.collapsing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Golden Rules for CollapsingScaffold:
 * 1. Always consume the dynamicPadding passed to bodyContent (e.g., LazyColumn contentPadding)
 *    so list items do not clip underneath the header.
 * 2. Use Modifier.graphicsLayer { ... } for alpha, scale, and translationY driven by
 *    collapseFraction to keep animations GPU-accelerated.
 */

/**
 * Reusable scaffold handling nested-scroll collapsing headers, optional pinned sub-headers,
 * and dynamic top padding for the scrollable body.
 */
@Composable
fun CollapsingScaffold(
    expandedHeaderHeight: Dp,
    collapsedHeaderHeight: Dp,
    pinnedContentHeight: Dp = 0.dp,
    bottomPadding: Dp = 24.dp,
    topInset: Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
    resetHeaderTrigger: Any? = null,
    modifier: Modifier = Modifier,
    collapsingContent: @Composable ColumnScope.(collapseFraction: Float, headerHeight: Dp) -> Unit,
    pinnedContent: @Composable ColumnScope.() -> Unit = {},
    bodyContent: @Composable (contentPadding: PaddingValues) -> Unit
) {
    val density = LocalDensity.current

    val actualExpandedHeight = expandedHeaderHeight + topInset
    val actualCollapsedHeight = collapsedHeaderHeight + topInset

    val maxHeaderHeightPx = with(density) { actualExpandedHeight.toPx() }
    val minHeaderHeightPx = with(density) { actualCollapsedHeight.toPx() }
    val collapseRangePx = (maxHeaderHeightPx - minHeaderHeightPx).coerceAtLeast(0f)

    var headerOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(resetHeaderTrigger) {
        if (resetHeaderTrigger != null) {
            headerOffsetPx = 0f
        }
    }

    val nestedScrollConnection = remember(collapseRangePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val deltaY = available.y
                if (deltaY >= 0f) return Offset.Zero

                val previousOffset = headerOffsetPx
                headerOffsetPx = (headerOffsetPx + deltaY).coerceIn(-collapseRangePx, 0f)
                return Offset(x = 0f, y = headerOffsetPx - previousOffset)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val deltaY = available.y
                if (deltaY <= 0f) return Offset.Zero

                val previousOffset = headerOffsetPx
                headerOffsetPx = (headerOffsetPx + deltaY).coerceIn(-collapseRangePx, 0f)
                return Offset(x = 0f, y = headerOffsetPx - previousOffset)
            }
        }
    }

    val headerHeightPx = (maxHeaderHeightPx + headerOffsetPx).coerceAtLeast(minHeaderHeightPx)
    val currentHeaderHeight = with(density) { headerHeightPx.toDp() }

    val collapseFraction by remember(collapseRangePx) {
        derivedStateOf {
            if (collapseRangePx <= 0f) 0f else (-headerOffsetPx / collapseRangePx).coerceIn(0f, 1f)
        }
    }

    val headerOffsetDp = with(density) { headerOffsetPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {
        // Layer 1: Scrollable body consuming dynamic top padding
        bodyContent(
            PaddingValues(
                top = (actualExpandedHeight + pinnedContentHeight + headerOffsetDp).coerceAtLeast(
                    actualCollapsedHeight + pinnedContentHeight
                ),
                bottom = bottomPadding
            )
        )

        // Layer 2: Collapsing header + optional pinned content
        Column(modifier = Modifier.fillMaxWidth()) {
            collapsingContent(collapseFraction, currentHeaderHeight)
            pinnedContent()
        }
    }
}
