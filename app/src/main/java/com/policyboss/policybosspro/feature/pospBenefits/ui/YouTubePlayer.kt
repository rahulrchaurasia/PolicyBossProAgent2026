package com.policyboss.policybosspro.feature.pospBenefits.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.ui.theme.AppColors
import kotlinx.coroutines.delay

/** What the page reported: YouTube's player state, times in seconds, and its error code (0 = none). */
internal data class YouTubeSnapshot(val state: Int, val position: Float, val duration: Float, val error: Int) {
    companion object {
        /** Reads "state|position|duration|error"; null when the page isn't ready to answer. */
        fun parse(value: String?): YouTubeSnapshot? {
            val parts = value?.trim('"')?.split('|')?.takeIf { it.size == 4 } ?: return null
            return YouTubeSnapshot(
                state = parts[0].toIntOrNull() ?: return null,
                position = parts[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f,
                duration = parts[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f,
                error = parts[3].toIntOrNull() ?: 0,
            )
        }
    }
}

/** Controls one YouTube video. The screen reads it; [YouTubePlayer] keeps it up to date. */
@Stable
class YouTubePlayerState internal constructor(startSeconds: Float = 0f) {
    var isReady by mutableStateOf(false)
        internal set
    var isPlaying by mutableStateOf(false)
        internal set
    var hasFailed by mutableStateOf(false)
        internal set
    var positionSeconds by mutableStateOf(startSeconds)
        internal set
    var durationSeconds by mutableStateOf(0f)
        internal set
    internal var attempt by mutableIntStateOf(0)
    internal var webView: WebView? = null
    private var unansweredChecks = 0

    fun togglePlay() = run(if (isPlaying) "player.pauseVideo()" else "player.playVideo()")

    fun seekTo(seconds: Float) {
        positionSeconds = seconds
        run("player.seekTo(${seconds.toInt()}, true)")
    }

    fun retry() {
        hasFailed = false
        isReady = false
        isPlaying = false
        unansweredChecks = 0
        attempt++
    }

    internal fun pause() = run("player.pauseVideo()")

    internal fun onSnapshot(snapshot: YouTubeSnapshot?) {
        when {
            hasFailed -> Unit
            snapshot != null && snapshot.error != 0 -> fail()
            snapshot == null || snapshot.state == NOT_READY -> {
                if (!isReady && ++unansweredChecks >= MAX_UNANSWERED_CHECKS) fail()
            }
            else -> {
                isReady = true
                isPlaying = snapshot.state == PLAYING || snapshot.state == BUFFERING
                // A new page says 0 until it reaches the saved position
                if (snapshot.state != UNSTARTED) positionSeconds = snapshot.position
                durationSeconds = snapshot.duration
            }
        }
    }

    internal fun fail() {
        hasFailed = true
        isPlaying = false
    }

    private fun run(command: String) {
        if (isReady) webView?.evaluateJavascript("if (ready) $command", null)
    }

    companion object {
        internal const val NOT_READY = -9
        private const val UNSTARTED = -1
        private const val PLAYING = 1
        private const val BUFFERING = 3
        internal const val CHECK_EVERY_MS = 500L
        /** 20 seconds */
        internal const val MAX_UNANSWERED_CHECKS = 40

        internal val Saver = Saver<YouTubePlayerState, Float>({ it.positionSeconds }, { YouTubePlayerState(it) })
    }
}

/** Keeps the position when the phone is turned. */
@Composable
fun rememberYouTubePlayerState(videoId: String): YouTubePlayerState =
    rememberSaveable(videoId, saver = YouTubePlayerState.Saver) { YouTubePlayerState() }

/**
 * YouTube's own player (IFrame API) in a WebView, without its controls: the screen draws them.
 * The page is asked for its state, so no app code is exposed to it.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayer(videoId: String, state: YouTubePlayerState, modifier: Modifier = Modifier) {
    LifecycleResumeEffect(state) {
        state.webView?.onResume()
        onPauseOrDispose {
            state.pause()
            state.webView?.onPause()
        }
    }
    LaunchedEffect(state, state.attempt) {
        while (!state.hasFailed) {
            state.webView?.evaluateJavascript("typeof snapshot === 'function' ? snapshot() : ''") {
                state.onSnapshot(YouTubeSnapshot.parse(it))
            }
            delay(YouTubePlayerState.CHECK_EVERY_MS)
        }
    }
    key(state.attempt) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    // Without a fixed size the page is 0 high: sound but no picture
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(AppColors.Black.toArgb())
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    // The user already tapped play on the card
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = PlayerClient(state)
                    state.webView = this
                    // YouTube refuses an app that doesn't say who it is (error 153)
                    loadDataWithBaseURL(APP_ORIGIN, playerPage(videoId, state.positionSeconds.toInt()), "text/html", "utf-8", null)
                }
            },
            update = { it.keepScreenOn = state.isPlaying },
            onRelease = {
                if (state.webView === it) state.webView = null
                it.destroy()
            },
            modifier = modifier
        )
    }
}

private class PlayerClient(private val state: YouTubePlayerState) : WebViewClient() {
    /** Tapping the video's title or logo opens YouTube; nothing else may replace the player. */
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        val host = request.url.host.orEmpty()
        val isYouTube = host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com")
        if (request.url.scheme == "https" && isYouTube && request.hasGesture()) {
            runCatching { view.context.startActivity(Intent(Intent.ACTION_VIEW, request.url)) }
        }
        return true
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        state.fail()
        return true
    }
}

private val APP_ORIGIN = "https://${BuildConfig.APPLICATION_ID.lowercase()}"

internal fun playerPage(videoId: String, startSeconds: Int): String = """
<!DOCTYPE html><html><head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="strict-origin-when-cross-origin">
<style>html,body,#player{margin:0;width:100%;height:100%;background:#000;overflow:hidden;border:0}</style>
</head><body><div id="player"></div><script>
var player, ready = false, error = 0;
function snapshot() {
  return (ready ? player.getPlayerState() : ${YouTubePlayerState.NOT_READY}) + '|' +
    (ready ? player.getCurrentTime() : 0) + '|' + (ready ? player.getDuration() : 0) + '|' + error;
}
function onYouTubeIframeAPIReady() {
  player = new YT.Player('player', {
    width: '100%', height: '100%', videoId: '$videoId',
    playerVars: { autoplay: 1, controls: 0, playsinline: 1, rel: 0, fs: 0, start: $startSeconds,
      origin: '$APP_ORIGIN', widget_referrer: '$APP_ORIGIN' },
    events: { onReady: function() { ready = true; player.playVideo(); }, onError: function(e) { error = e.data || -1; } }
  });
}
</script><script src="https://www.youtube.com/iframe_api" onerror="error = -1"></script></body></html>
""".trim()
