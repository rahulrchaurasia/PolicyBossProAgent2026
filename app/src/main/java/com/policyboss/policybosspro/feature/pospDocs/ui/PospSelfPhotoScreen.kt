package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospSelfPhotoState
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospSingleDocumentUploadScreen
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal

/** Step 1. Images only: the website doesn't accept a PDF here. */
@Composable
fun PospSelfPhotoScreen(
    state: PospSelfPhotoState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.SELF_PHOTO
    val pickPhoto = { onAction(PospDocsAction.OnPickFileClick(PospField.PHOTO)) }
    PospSingleDocumentUploadScreen(
        stepLabel = step.label,
        title = "${step.title}*",
        subtitle = step.subtitle,
        fileUri = state.photoUri,
        primaryText = when {
            state.photoUri != null -> "Submit"
            // Unchanged photo already on the server: the button just moves on.
            state.docUrl.isNotBlank() -> "Continue"
            else -> "Take selfie"
        },
        onPickClick = pickPhoto,
        onPrimaryClick = {
            // No photo yet and none on the server: open the camera. Otherwise submit / move on.
            if (state.photoUri == null && state.docUrl.isBlank()) pickPhoto() else onAction(PospDocsAction.OnPrimaryClick)
        },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        modifier = modifier,
        infoTitle = "Required as per IRDAI guidelines",
        infoItems = listOf(
            "Helps us verify your profile instantly",
            "Keeps your account safe from unauthorized access",
            "Speeds up your approval process"
        ),
        iconRes = R.drawable.ic_camera,
        emptyText = "JPG or PNG",
        isPortrait = true,
        fileError = state.errors[PospField.PHOTO],
        notice = state.notice,
        isLoading = state.isLoading,
        docUrl = state.previewUrl,
        lockNotice = lockNotice,
        onDownloadDoc = { onAction(PospDocsAction.OnDownloadDocClick) },
        onRemoveDoc = { onAction(PospDocsAction.OnRemoveDocClick) },
    ) {
        if (state.photoUri != null) {
            Text(
                text = "Is your face clear in this photo?\nThen submit it to continue.",
                style = MaterialTheme.typography.bodyMediumNormal,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
}

// Sample values below are for previews only.

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospSelfPhotoEmptyPreview() {
    PolicyBossTheme { PospSelfPhotoScreen(PospSelfPhotoState(), {}) }
}

@Preview(name = "Photo taken", widthDp = 375, heightDp = 812)
@Composable
private fun PospSelfPhotoFilledPreview() {
    PolicyBossTheme { PospSelfPhotoScreen(PospSelfPhotoState(photoUri = "preview.jpg"), {}) }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 812)
@Composable
private fun PospSelfPhotoLoadingPreview() {
    PolicyBossTheme { PospSelfPhotoScreen(PospSelfPhotoState(photoUri = "preview.jpg", isLoading = true), {}) }
}

@Preview(name = "Error", widthDp = 375, heightDp = 900)
@Composable
private fun PospSelfPhotoErrorPreview() {
    PolicyBossTheme { 
        PospSelfPhotoScreen(
            PospSelfPhotoState(
                photoUri = "preview.jpg",
                notice = PospNotice("Photo not accepted", "We couldn't see your face clearly. Take another photo.")
            ),
            {}
        )
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 1000)
@Composable
private fun PospSelfPhotoViewOnlyPreview() {
    PolicyBossTheme {
        PospSelfPhotoScreen(PospSelfPhotoState(docUrl = "https://example.com/preview.jpg", previewUrl = "https://example.com/preview.jpg"), {}, lockNotice = PospDocsLock.IN_REVIEW.notice)
    }
}
