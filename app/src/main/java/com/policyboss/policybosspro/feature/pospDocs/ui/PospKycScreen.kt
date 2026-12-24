package com.policyboss.policybosspro.feature.pospDocs.ui

import android.content.pm.ActivityInfo
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.policyboss.policybosspro.feature.common.CommonWebViewScreen
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycPage
import com.policyboss.policybosspro.ui.components.dialog.AppConfirmPopup

/** The website's KYC page. It closes when KYC ends; the screen below then asks the server for the result. */
@Composable
fun PospKycScreen(url: String, onClose: () -> Unit) {
    var askToLeave by rememberSaveable { mutableStateOf(false) }

    // Turning the phone would reload the page and lose the KYC in progress
    val activity = LocalActivity.current
    DisposableEffect(activity) {
        val before = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { if (before != null) activity.requestedOrientation = before }
    }

    CommonWebViewScreen(
        url = url,
        title = "KYC",
        onNavigateBack = onClose,
        onBackClick = { askToLeave = true },
        onPageOpening = { next ->
            PospKycPage.isFinished(next).also { if (it) onClose() }
        },
        autoplayMedia = true
    )

    if (askToLeave) {
        AppConfirmPopup(
            title = "Leave KYC?",
            message = "This screen closes by itself when KYC is finished. If you leave now, you may need to start again.",
            confirmLabel = "Leave",
            onConfirm = {
                askToLeave = false
                onClose()
            },
            onDismiss = { askToLeave = false }
        )
    }
}
