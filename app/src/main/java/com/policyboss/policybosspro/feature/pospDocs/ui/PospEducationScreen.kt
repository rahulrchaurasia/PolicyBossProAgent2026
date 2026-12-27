package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospEducationState
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospQualification
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDropdown
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospSingleDocumentUploadScreen
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/** Step 2. */
@Composable
fun PospEducationScreen(
    state: PospEducationState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.EDUCATION
    PospSingleDocumentUploadScreen(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        fileUri = state.fileUri,
        primaryText = if (state.isSaved) "Continue" else "Submit",
        onPickClick = { onAction(PospDocsAction.OnPickFileClick(PospField.EDUCATION_FILE)) },
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = { onAction(PospDocsAction.OnPreviousClick) },
        modifier = modifier,
        infoTitle = "Required as per IRDAI guidelines",
        infoItems = listOf(
            "Mandatory to verify your eligibility",
            "Minimum qualification: 10th standard or above"
        ),
        fileError = state.errors[PospField.EDUCATION_FILE],
        notice = state.notice,
        isLoading = state.isLoading,
        docUrl = state.previewUrl,
        lockNotice = lockNotice,
        isLocked = state.isSaved,
        note = "POSP must be at least 10th pass.",
        onDownloadDoc = { onAction(PospDocsAction.OnDownloadDocClick) },
        onRemoveDoc = { onAction(PospDocsAction.OnRemoveDocClick) },
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        PospDropdown(
            label = "Select qualification",
            options = PospQualification.entries,
            selected = state.qualification,
            optionLabel = { it.label },
            onSelected = { onAction(PospDocsAction.OnQualificationSelected(it)) },
            // Saved, but its value couldn't be loaded
            placeholder = if (state.isSaved) "Saved" else "Select qualification",
            enabled = !state.isSaved,
            error = state.errors[PospField.QUALIFICATION]
        )
    }
}

// Sample values below are for previews only.

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospEducationEmptyPreview() {
    PolicyBossTheme { PospEducationScreen(PospEducationState(), {}) }
}

@Preview(name = "Filled", widthDp = 375, heightDp = 812)
@Composable
private fun PospEducationFilledPreview() {
    PolicyBossTheme { PospEducationScreen(PospEducationState("preview.jpg", PospQualification.GRADUATE), {}) }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 812)
@Composable
private fun PospEducationLoadingPreview() {
    PolicyBossTheme { PospEducationScreen(PospEducationState("preview.pdf", PospQualification.TENTH, isLoading = true), {}) }
}

@Preview(name = "Saved", widthDp = 375, heightDp = 812)
@Composable
private fun PospEducationSavedPreview() {
    PolicyBossTheme {
        val url = "https://example.com/preview.jpg"
        PospEducationScreen(
            PospEducationState(qualification = PospQualification.TENTH, docUrl = url, previewUrl = url, isSaved = true), {}
        )
    }
}

@Preview(name = "Errors", widthDp = 375, heightDp = 900)
@Composable
private fun PospEducationErrorPreview() {
    PolicyBossTheme { 
        PospEducationState().let { PospEducationScreen(it.copy(errors = PospDocValidator.education(it)), {}) }
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 1000)
@Composable
private fun PospEducationViewOnlyPreview() {
    PolicyBossTheme {
        PospEducationScreen(PospEducationState(qualification = PospQualification.TENTH, docUrl = "https://example.com/preview.jpg", previewUrl = "https://example.com/preview.jpg", isSaved = true), {}, lockNotice = PospDocsLock.IN_REVIEW.notice)
    }
}
