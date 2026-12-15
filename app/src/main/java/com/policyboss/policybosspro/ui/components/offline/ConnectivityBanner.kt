package com.policyboss.policybosspro.ui.components.offline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.ui.theme.AppColors
import kotlinx.coroutines.delay

/**
 * True while the app-wide banner is showing: it already sits under the status bar, so screens
 * must not add the status-bar height again. Read it through [statusBarTopPadding].
 */
val LocalStatusBarCoveredByBanner = compositionLocalOf { false }

/**
 * Status-bar height to pad a screen's top by; 0 while the connectivity banner covers it.
 * Use this instead of `WindowInsets.statusBars.asPaddingValues()`, which ignores the banner.
 */
@Composable
fun statusBarTopPadding(): Dp =
    if (LocalStatusBarCoveredByBanner.current) 0.dp
    else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/** What the app-wide connectivity banner shows. */
enum class ConnectivityBannerState { HIDDEN, OFFLINE, BACK_ONLINE }

/**
 * Turns the online flag into banner states: OFFLINE while offline, BACK_ONLINE for
 * [backOnlineMillis] after the connection returns (only if it was lost first), then HIDDEN.
 */
@Composable
fun rememberConnectivityBannerState(
    isOnline: Boolean,
    backOnlineMillis: Long = 2_000L
): ConnectivityBannerState {
    var state by remember { mutableStateOf(if (isOnline) ConnectivityBannerState.HIDDEN else ConnectivityBannerState.OFFLINE) }
    LaunchedEffect(isOnline) {
        if (!isOnline) {
            state = ConnectivityBannerState.OFFLINE
        } else if (state == ConnectivityBannerState.OFFLINE) {
            state = ConnectivityBannerState.BACK_ONLINE
            delay(backOnlineMillis)
            state = ConnectivityBannerState.HIDDEN
        }
    }
    return state
}

/**
 * Slim app-wide strip shown above every screen (mounted once in AppRoot): red "No internet
 * connection" while offline, green "Back online" briefly when it returns. It is not a dialog, so
 * the agent can keep reading what is already on screen. Server errors are never shown here; each
 * screen handles those with its own Retry.
 *
 * Draws behind the status bar and pads its content below it, so it sits where the screen's own
 * top inset would be.
 */
@Composable
fun ConnectivityBanner(
    state: ConnectivityBannerState,
    modifier: Modifier = Modifier
) {
    // Keep the last visible text while the strip collapses
    var lastVisible by remember { mutableStateOf(ConnectivityBannerState.OFFLINE) }
    if (state != ConnectivityBannerState.HIDDEN) lastVisible = state
    val isOffline = lastVisible == ConnectivityBannerState.OFFLINE

    val background by animateColorAsState(
        targetValue = if (isOffline) AppColors.Slate800 else AppColors.SuccessGreen,
        label = "connectivityBannerColor"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isOffline) androidx.compose.ui.graphics.Color(0xFFFCA5A5) else AppColors.White,
        label = "connectivityBannerIconTint"
    )

    AnimatedVisibility(
        visible = state != ConnectivityBannerState.HIDDEN,
        enter = expandVertically(expandFrom = Alignment.Top),
        exit = shrinkVertically(shrinkTowards = Alignment.Top),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(background)
                .statusBarsPadding()
                .semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isOffline) Icons.Outlined.WifiOff else Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isOffline) OFFLINE_TEXT else BACK_ONLINE_TEXT,
                    color = AppColors.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private const val OFFLINE_TEXT = "No internet connection"
private const val BACK_ONLINE_TEXT = "Back online"

@Preview(name = "Offline banner", showBackground = true, widthDp = 360)
@Composable
private fun ConnectivityBannerOfflinePreview() {
    ConnectivityBanner(state = ConnectivityBannerState.OFFLINE)
}

@Preview(name = "Back online banner", showBackground = true, widthDp = 360)
@Composable
private fun ConnectivityBannerBackOnlinePreview() {
    ConnectivityBanner(state = ConnectivityBannerState.BACK_ONLINE)
}
