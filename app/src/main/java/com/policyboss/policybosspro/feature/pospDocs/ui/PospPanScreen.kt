package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospPanState
import com.policyboss.policybosspro.feature.pospDocs.model.PospVerifyStage
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDateField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospPanField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospSingleDocumentUploadScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.datePicker.DateConstraint
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.titleMediumBold

/**
 * Step 3: one tap reads the card and checks the number, then Continue submits. "Valid" shows only after the number is verified.
 */
@Composable
fun PospPanScreen(
    state: PospPanState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.PAN
    val isVerified = state.stage == PospVerifyStage.VERIFIED && !state.isSaved
    // A saved number that couldn't be loaded is left out
    val showNumber = if (state.isSaved) state.pan.isNotEmpty() else state.stage != PospVerifyStage.NOT_READ
    PospSingleDocumentUploadScreen(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        fileUri = state.fileUri,
        primaryText = when {
            state.isSaved || isVerified -> "Continue"
            else -> "Fetch PAN details"
        },
        onPickClick = { onAction(PospDocsAction.OnPickFileClick(PospField.PAN_FILE)) },
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = if (isVerified || state.isSaved) ({ onAction(PospDocsAction.OnPreviousClick) }) else null,
        modifier = modifier,
        infoTitle = "Required as per IRDAI guidelines",
        infoItems = listOf(
            "To confirm legal identity",
            "To avoid impersonation",
            "To match with government databases"
        ),
        fileError = state.errors[PospField.PAN_FILE],
        notice = state.notice,
        isPrimaryEnabled = state.fileUri != null || state.isSaved,
        isLoading = state.isLoading,
        docUrl = state.previewUrl,
        lockNotice = lockNotice,
        isLocked = state.isSaved,
        onDownloadDoc = { onAction(PospDocsAction.OnDownloadDocClick) },
        onRemoveDoc = { onAction(PospDocsAction.OnRemoveDocClick) },
    ) {
        if (showNumber) {
            Spacer(modifier = Modifier.height(8.dp))
            PospPanField(
                value = state.pan,
                onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, it)) },
                isValid = state.stage == PospVerifyStage.VERIFIED,
                readOnly = state.isSaved,
                error = state.errors[PospField.PAN_NUMBER]
            )
        }
        // Name and date of birth come from the check, so they are confirmed only once the PAN is verified.
        // When verification fails, PAN + DOB are collected in the manual-entry sheet instead (see below).
        if (isVerified) {
            Spacer(modifier = Modifier.height(16.dp))
            PospTextField(
                label = "Full name",
                value = state.name,
                onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.PAN_NAME, it)) },
                placeholder = "Name as on your PAN",
                readOnly = state.isNameFromApi,
                capitalization = KeyboardCapitalization.Words,
                error = state.errors[PospField.PAN_NAME]
            )
            Spacer(modifier = Modifier.height(16.dp))
            PospDateField(
                label = "Date of birth",
                value = state.dob,
                onDateSelected = { onAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, it)) },
                constraint = DateConstraint.AtLeastAge(PospDocValidator.MIN_AGE_YEARS.toInt()),
                enabled = !state.isDobFromApi,
                error = state.errors[PospField.PAN_DOB]
            )
        }
    }
    // The card couldn't be read or verified: collect PAN + DOB manually, then check them again.
    if (state.showManualEntry) {
        PospPanFailureSheet(state = state, onAction = onAction)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PospPanFailureSheet(
    state: PospPanState,
    onAction: (PospDocsAction) -> Unit,
) {
    val isLoading by rememberUpdatedState(state.isLoading)
    // Stays open while submitting: the answer shows here
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !isLoading },
    )
    ModalBottomSheet(
        onDismissRequest = { onAction(PospDocsAction.OnDismissPanFailure) },
        sheetState = sheetState,
        containerColor = AppColors.Surface,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !state.isLoading),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = state.manualTitle,
                style = MaterialTheme.typography.titleMediumBold,
                color = AppColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enter your PAN number and date of birth to continue.",
                style = MaterialTheme.typography.bodyMediumNormal,
                color = AppColors.TextSecondary,
            )
            if (state.manualNotice != null) {
                Spacer(modifier = Modifier.height(16.dp))
                PospNoticeBanner(state.manualNotice)
            }
            Spacer(modifier = Modifier.height(20.dp))
            PospPanField(
                value = state.pan,
                onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, it)) },
                error = state.errors[PospField.PAN_NUMBER],
            )
            Spacer(modifier = Modifier.height(16.dp))
            PospDateField(
                label = "Date of birth",
                value = state.dob,
                onDateSelected = { onAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, it)) },
                constraint = DateConstraint.AtLeastAge(PospDocValidator.MIN_AGE_YEARS.toInt()),
                enabled = !state.isDobFromApi,
                error = state.errors[PospField.PAN_DOB],
            )
            Spacer(modifier = Modifier.height(24.dp))
            PrimaryCTAButton(
                text = if (state.isLoading) "Please wait" else "Submit",
                onClick = { onAction(PospDocsAction.OnManualPanSubmit) },
                enabled = !state.isLoading,
                showArrow = false,
                textStyle = MaterialTheme.typography.labelMediumSemiBold,
                containerColor = AppColors.PrimaryBlue,
                contentColor = AppColors.White,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// Sample values below are for previews only.

private val previewRead = PospPanState("preview.jpg", pan = "ABCPX1234Z", stage = PospVerifyStage.READ)
private val previewVerified = previewRead.copy(
    name = "Sample Name", dob = "01/01/1990", isNameFromApi = true, isDobFromApi = true, stage = PospVerifyStage.VERIFIED
)

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospPanEmptyPreview() {
    PolicyBossTheme { PospPanScreen(PospPanState(), {}) }
}

@Preview(name = "Card added", widthDp = 375, heightDp = 812)
@Composable
private fun PospPanCardPreview() {
    PolicyBossTheme { PospPanScreen(PospPanState("preview.jpg"), {}) }
}

@Preview(name = "Number read", widthDp = 375, heightDp = 812)
@Composable
private fun PospPanReadPreview() {
    PolicyBossTheme { PospPanScreen(previewRead, {}) }
}

@Preview(name = "Verified", widthDp = 375, heightDp = 900)
@Composable
private fun PospPanVerifiedPreview() {
    PolicyBossTheme { PospPanScreen(previewVerified, {}) }
}

@Preview(name = "Saved", widthDp = 375, heightDp = 812)
@Composable
private fun PospPanSavedPreview() {
    PolicyBossTheme {
        val url = "https://example.com/preview.jpg"
        PospPanScreen(previewVerified.copy(fileUri = null, docUrl = url, previewUrl = url, isSaved = true), {})
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 812)
@Composable
private fun PospPanLoadingPreview() {
    PolicyBossTheme { PospPanScreen(previewRead.copy(isLoading = true), {}) }
}

@Preview(name = "Failed", widthDp = 375, heightDp = 900)
@Composable
private fun PospPanFailedPreview() {
    PolicyBossTheme { 
        PospPanScreen(
            previewRead.copy(
                notice = PospNotice(
                    "PAN not verified",
                    "We couldn't verify this PAN. Check the number and try again."
                )
            ),
            {}
        )
    }
}

@Preview(name = "Manual entry", widthDp = 375, heightDp = 900)
@Composable
private fun PospPanManualPreview() {
    PolicyBossTheme {
        PospPanScreen(previewRead.copy(showManualEntry = true, manualTitle = PospDocsMessages.PAN_NOT_READ.title), {})
    }
}

@Preview(name = "PAN already exists", widthDp = 375, heightDp = 900)
@Composable
private fun PospPanDuplicatePreview() {
    PolicyBossTheme { 
        val errors = mapOf(PospField.PAN_NUMBER to PospDocsMessages.PAN_ALREADY_REGISTERED)
        PospPanScreen(previewRead.copy(showManualEntry = true, manualTitle = PospDocsMessages.PAN_NOT_READ.title, errors = errors), {})
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 1000)
@Composable
private fun PospPanViewOnlyPreview() {
    PolicyBossTheme {
        PospPanScreen(PospPanState(pan = "ABCPX1234Z", docUrl = "https://example.com/preview.jpg", previewUrl = "https://example.com/preview.jpg", isSaved = true), {}, lockNotice = PospDocsLock.IN_REVIEW.notice)
    }
}
