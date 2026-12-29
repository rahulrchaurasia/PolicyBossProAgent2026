package com.policyboss.policybosspro.feature.pospBenefits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.activity.compose.LocalActivity
import com.policyboss.policybosspro.ui.components.offline.statusBarTopPadding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.labelSmallNormal
import com.policyboss.policybosspro.ui.theme.titleMediumBold
import java.util.Locale

@Immutable
data class BenefitsVideoUi(
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val hasFailed: Boolean = false,
    val positionSeconds: Float = 0f,
    /** 0 until the player knows it. */
    val durationSeconds: Float = 0f,
)

@Composable
fun PospBenefitsVideoRoute(videoId: String, onClose: () -> Unit) {
    val player = rememberYouTubePlayerState(videoId)
    LightStatusBarIcons()
    PospBenefitsVideoScreen(
        state = BenefitsVideoUi(
            player.isReady, player.isPlaying, player.hasFailed, player.positionSeconds, player.durationSeconds
        ),
        onPlayPauseClick = player::togglePlay,
        onSeek = player::seekTo,
        onRetryClick = player::retry,
        onCloseClick = onClose,
        video = { YouTubePlayer(videoId, player, Modifier.fillMaxSize()) }
    )
}

@Composable
fun PospBenefitsVideoScreen(
    state: BenefitsVideoUi,
    onPlayPauseClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onRetryClick: () -> Unit,
    onCloseClick: () -> Unit,
    video: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.AuthDarkNavy)
            .padding(top = statusBarTopPadding())
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "POSP benefits",
                style = MaterialTheme.typography.titleMediumBold,
                color = AppColors.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            PlayPauseButton(state, onPlayPauseClick)
            WhiteIconButton(Icons.Filled.Close, "Close the video", onCloseClick)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (state.hasFailed) {
                VideoFailed(onRetryClick)
            } else {
                Box(modifier = Modifier.aspectRatio(16f / 9f).background(AppColors.Black), contentAlignment = Alignment.Center) {
                    video()
                    if (!state.isReady) CircularProgressIndicator(color = AppColors.White, modifier = Modifier.size(36.dp))
                }
            }
        }

        if (!state.hasFailed) VideoProgress(state, onPlayPauseClick, onSeek)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoProgress(state: BenefitsVideoUi, onPlayPauseClick: () -> Unit, onSeek: (Float) -> Unit) {
    // While dragging, the bar follows the finger; the video moves when it is let go
    var dragged by remember { mutableStateOf<Float?>(null) }
    val position = dragged ?: state.positionSeconds
    val time = "${videoTime(position)} / ${videoTime(state.durationSeconds)}"
    Column(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, bottom = 20.dp)) {
        if (state.durationSeconds > 0f) {
            Text(
                text = time,
                style = MaterialTheme.typography.labelSmallNormal,
                color = AppColors.White,
                modifier = Modifier.align(Alignment.End)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlayPauseButton(state, onPlayPauseClick)
            Slider(
                value = position.coerceIn(0f, state.durationSeconds.coerceAtLeast(1f)),
                onValueChange = { dragged = it },
                onValueChangeFinished = {
                    dragged?.let(onSeek)
                    dragged = null
                },
                valueRange = 0f..state.durationSeconds.coerceAtLeast(1f),
                enabled = state.isReady && state.durationSeconds > 0f,
                thumb = { Box(modifier = Modifier.size(14.dp).background(AppColors.White, CircleShape)) },
                track = { slider ->
                    val played = slider.value / slider.valueRange.endInclusive
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(AppColors.White.copy(alpha = 0.3f), CircleShape)) {
                        Box(modifier = Modifier.fillMaxWidth(played).height(4.dp).background(AppColors.White, CircleShape))
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = "Video position"
                        stateDescription = time
                    }
            )
        }
    }
}

@Composable
private fun VideoFailed(onRetryClick: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "The video couldn't be played. Check your internet and try again.",
            style = MaterialTheme.typography.bodyMediumNormal,
            color = AppColors.White,
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onRetryClick) {
            Text(text = "Try again", style = MaterialTheme.typography.labelMediumSemiBold, color = AppColors.PospExamButton)
        }
    }
}

@Composable
private fun PlayPauseButton(state: BenefitsVideoUi, onClick: () -> Unit) {
    WhiteIconButton(
        icon = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
        description = if (state.isPlaying) "Pause" else "Play",
        onClick = onClick,
        enabled = state.isReady && !state.hasFailed
    )
}

@Composable
private fun WhiteIconButton(icon: ImageVector, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = AppColors.White,
            disabledContentColor = AppColors.White.copy(alpha = 0.5f)
        ),
        modifier = Modifier.size(48.dp)
    ) {
        Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(24.dp))
    }
}

/** White clock and battery over the dark screen, put back when it closes. */
@Composable
private fun LightStatusBarIcons() {
    val view = LocalView.current
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(view, window) {
        val bars = WindowCompat.getInsetsController(window, view)
        val before = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = before }
    }
}

/** 0:07, 9:56, 1:02:03 */
internal fun videoTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val hours = total / 3600
    val rest = String.format(Locale.US, if (hours > 0) "%02d:%02d" else "%d:%02d", total % 3600 / 60, total % 60)
    return if (hours > 0) "$hours:$rest" else rest
}

@Composable
private fun PreviewScreen(state: BenefitsVideoUi) =
    PospBenefitsVideoScreen(state, {}, {}, {}, {}, video = {})

@Preview
@Composable
private fun PlayingPreview() = PreviewScreen(BenefitsVideoUi(isReady = true, isPlaying = true, positionSeconds = 72f, durationSeconds = 596f))

@Preview
@Composable
private fun LoadingPreview() = PreviewScreen(BenefitsVideoUi())

@Preview
@Composable
private fun FailedPreview() = PreviewScreen(BenefitsVideoUi(hasFailed = true))

@Preview(widthDp = 780, heightDp = 360)
@Composable
private fun LandscapePreview() = PreviewScreen(BenefitsVideoUi(isReady = true, positionSeconds = 72f, durationSeconds = 596f))
