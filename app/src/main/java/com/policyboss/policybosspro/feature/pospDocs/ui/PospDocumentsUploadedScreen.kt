package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospConfirmDialog
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycState
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocumentTopBar
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/** All documents are sent: starts KYC and shows how it went. */
@Composable
fun PospDocumentsUploadedScreen(
    state: PospKycState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    /** False when the documents are locked already: then there is nothing to warn about. */
    canChangeDocuments: Boolean = true,
) {
    val content = contentFor(state)
    var showKycWarning by rememberSaveable { mutableStateOf(false) }
    if (showKycWarning) {
        KycWarningDialog(
            onStartKyc = {
                showKycWarning = false
                onAction(PospDocsAction.OnProceedToKycClick)
            },
            onCheckDocuments = {
                showKycWarning = false
                onAction(PospDocsAction.OnBackClick)
            },
            onDismiss = { showKycWarning = false }
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.PrimaryBlue)
    ) {
        PospDocumentTopBar(onBackClick = { onAction(PospDocsAction.OnBackClick) })
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                listOf(95, 135, 175, 215).forEach { radius ->
                    drawCircle(
                        color = AppColors.White.copy(alpha = 0.35f),
                        radius = radius.dp.toPx(),
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .background(AppColors.BlueTintBackground, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = AppColors.PrimaryBlue,
                    modifier = Modifier.size(52.dp)
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = AppColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 32.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = content.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = content.message,
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                if (content.canStart) {
                    Spacer(modifier = Modifier.height(20.dp))
                    KycTips()
                }
                if (state.notice != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    PospNoticeBanner(state.notice)
                }
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryCTAButton(
                    text = if (state.isLoading) "Please wait" else content.button,
                    onClick = { if (content.canStart && canChangeDocuments) showKycWarning = true else onAction(content.action) },
                    enabled = !state.isLoading,
                    textStyle = MaterialTheme.typography.labelMediumSemiBold,
                    containerColor = AppColors.PrimaryBlue,
                    contentColor = AppColors.White,
                    arrowBackgroundColor = AppColors.White,
                    arrowTint = AppColors.PrimaryBlue
                )
            }
        }
    }
}

/** The last chance to correct something: the documents lock when KYC is completed. */
@Composable
private fun KycWarningDialog(onStartKyc: () -> Unit, onCheckDocuments: () -> Unit, onDismiss: () -> Unit) {
    PospConfirmDialog(
        title = "Check your documents first",
        message = "After your KYC is completed, you can't change your documents, nominee or other details.",
        confirmText = "Start KYC",
        confirmColor = AppColors.PrimaryBlue,
        onConfirm = onStartKyc,
        dismissText = "Check documents",
        onDismissClick = onCheckDocuments,
        onDismiss = onDismiss,
    )
}

/** The reasons KYC fails most easily: the page's session ends after 5 minutes, and a photo of a screen is refused. */
private val KYC_TIPS = listOf(
    "Use your original card, not a photo on a screen.",
    "Keep the whole card inside the frame.",
    "Finish within 5 minutes.",
)

@Composable
private fun KycTips() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.BlueTintBackground, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KYC_TIPS.forEach { tip ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = AppColors.PrimaryBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextPrimary
                )
            }
        }
    }
}

private class KycContent(val title: String, val message: String, val button: String, val action: PospDocsAction) {
    val canStart get() = action == PospDocsAction.OnProceedToKycClick
}

private fun contentFor(state: PospKycState): KycContent = when (state.status) {
    PospKycStatus.DONE -> KycContent(
        "KYC completed!", "One last step: read and sign the POSP agreement.", "Continue", PospDocsAction.OnPrimaryClick
    )
    PospKycStatus.IN_REVIEW -> KycContent(
        "We're checking your KYC", "This can take some time. Come back later to see the result.",
        "Check again", PospDocsAction.OnRetryClick
    )
    PospKycStatus.FAILED -> KycContent(
        "KYC not completed", "Check these tips, sit in good light and try again.",
        "Try KYC again", PospDocsAction.OnProceedToKycClick
    )
    PospKycStatus.REJECTED -> KycContent(
        "Please do your KYC again", "Our team couldn't approve the last one.",
        "Start KYC again", PospDocsAction.OnProceedToKycClick
    )
    PospKycStatus.NOT_DONE -> KycContent(
        "Documents uploaded!",
        "KYC is the next step. Keep your PAN card or driving license ready. You'll need your camera and microphone.",
        "Proceed to KYC", PospDocsAction.OnProceedToKycClick
    )
    // Not known yet, or the server couldn't be reached
    null -> KycContent("Documents uploaded!", "KYC is the next step.", "Try again", PospDocsAction.OnRetryClick)
}

@Composable
private fun PreviewScreen(state: PospKycState) {
    PolicyBossTheme { PospDocumentsUploadedScreen(state, {}) }
}

@Preview(name = "Documents uploaded", widthDp = 375, heightDp = 812)
@Composable
private fun NotDonePreview() = PreviewScreen(PospKycState(PospKycStatus.NOT_DONE))

@Preview(name = "Checking", widthDp = 375, heightDp = 812)
@Composable
private fun LoadingPreview() = PreviewScreen(PospKycState(isLoading = true))

@Preview(name = "Failed", widthDp = 375, heightDp = 812)
@Composable
private fun FailedPreview() = PreviewScreen(PospKycState(PospKycStatus.FAILED))

@Preview(name = "Rejected", widthDp = 375, heightDp = 812)
@Composable
private fun RejectedPreview() = PreviewScreen(PospKycState(PospKycStatus.REJECTED))

@Preview(name = "In review", widthDp = 375, heightDp = 812)
@Composable
private fun InReviewPreview() = PreviewScreen(PospKycState(PospKycStatus.IN_REVIEW))

@Preview(name = "Done", widthDp = 375, heightDp = 812)
@Composable
private fun DonePreview() = PreviewScreen(PospKycState(PospKycStatus.DONE))

@Preview(name = "No connection", widthDp = 375, heightDp = 812)
@Composable
private fun NoConnectionPreview() =
    PreviewScreen(PospKycState(notice = PospNotice("No internet connection", "Check your connection and try again.")))

@Preview(name = "Warning before KYC", widthDp = 375, heightDp = 812)
@Composable
private fun KycWarningPreview() {
    PolicyBossTheme { KycWarningDialog({}, {}, {}) }
}
