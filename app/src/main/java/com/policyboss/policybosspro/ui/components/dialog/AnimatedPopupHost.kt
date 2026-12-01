package com.policyboss.policybosspro.ui.components.dialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Shared animated shell for the app's popups: the scrim fades in while the card springs from
 * 85% to full size. Back, an outside tap, or a [content] call to `close { … }` plays the exit
 * animation first and only then runs the callback ([onDismiss] for back/outside).
 *
 * [content] receives `close(then)`; buttons inside the card use it so their action also waits
 * for the exit animation.
 */
@Composable
internal fun AnimatedPopupHost(
    onDismiss: () -> Unit,
    content: @Composable (close: (then: () -> Unit) -> Unit) -> Unit
) {
    // Target set once, inside remember: re-applying it on recomposition would undo a close
    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    var isClosing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    /**
     * Plays the exit animation, then calls [then]. Capped at [EXIT_TIMEOUT_MS] so the popup can
     * never get stuck open (e.g. animations disabled in developer options).
     */
    val close: (() -> Unit) -> Unit = { then ->
        if (!isClosing) { // ignore double taps
            isClosing = true
            visibility.targetState = false
            scope.launch {
                withTimeoutOrNull(EXIT_TIMEOUT_MS) {
                    snapshotFlow { visibility.isIdle && !visibility.currentState }.first { it }
                }
                then()
            }
        }
    }
    val dismiss = { close { currentOnDismiss() } }

    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        // The scrim is drawn (and animated) here, so drop the window's own dim
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { dialogWindow?.setDimAmount(0f) }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AnimatedVisibility(
                visibleState = visibility,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(160))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { dismiss() }
                )
            }

            AnimatedVisibility(
                visibleState = visibility,
                enter = scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180)),
                exit = scaleOut(targetScale = 0.9f, animationSpec = tween(160)) + fadeOut(tween(160))
            ) {
                content(close)
            }
        }
    }
}

/** Longest wait for the exit animation before the callback runs anyway. */
private const val EXIT_TIMEOUT_MS = 400L
