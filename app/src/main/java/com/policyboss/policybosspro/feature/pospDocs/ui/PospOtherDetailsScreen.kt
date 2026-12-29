package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospUploadedFileActions
import com.policyboss.policybosspro.feature.pospDocs.ui.components.VIEW_ONLY_BUTTON
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospMaritalStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospOtherDetailsState
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDropdown
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospFieldError
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospStepScaffold
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospUploadBox
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospYesNoField
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.components.checkbox.AppCheckboxOption
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal

/** Step 7. Required by the website; not in Figma. Saves this with the address and nominee. */
@Composable
fun PospOtherDetailsScreen(
    state: PospOtherDetailsState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.OTHER_DETAILS
    val isEditable = lockNotice == null
    PospStepScaffold(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        primaryText = if (isEditable) "Submit" else VIEW_ONLY_BUTTON,
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = { onAction(PospDocsAction.OnPreviousClick) }.takeIf { isEditable },
        modifier = modifier,
        isLoading = state.isLoading,
        belowCard = (lockNotice ?: state.notice)?.let { { PospNoticeBanner(it) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            PospDropdown(
                label = "Marital status",
                options = PospMaritalStatus.entries,
                selected = state.maritalStatus,
                optionLabel = { it.label },
                onSelected = { onAction(PospDocsAction.OnMaritalStatusSelected(it)) },
                placeholder = "Select marital status",
                enabled = isEditable,
                error = state.errors[PospField.MARITAL_STATUS]
            )
            PospYesNoField(
                label = "Do you have sales experience?",
                value = state.hasSalesExperience,
                onSelected = { onAction(PospDocsAction.OnSalesExperienceSelected(it)) },
                enabled = isEditable,
                error = state.errors[PospField.SALES_EXPERIENCE]
            )
            if (state.isGstAsked) {
                PospYesNoField(
                    label = "Are you registered for GST?",
                    value = state.isGstRegistered,
                    onSelected = { onAction(PospDocsAction.OnGstSelected(it)) },
                    enabled = isEditable,
                    error = state.errors[PospField.GST]
                )
            }
            if (state.needsGstDetails) {
                PospTextField(
                    label = "GST number",
                    value = state.gstNumber,
                    onValueChange = { input ->
                        val gst = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(15)
                        onAction(PospDocsAction.OnTextChange(PospField.GST_NUMBER, gst))
                    },
                    placeholder = "15-character GST number",
                    capitalization = KeyboardCapitalization.Characters,
                    readOnly = !isEditable,
                    error = state.errors[PospField.GST_NUMBER]
                )
                if (isEditable) PospUploadBox(
                    fileUri = state.gstFileUri,
                    onPickClick = { onAction(PospDocsAction.OnPickFileClick(PospField.GST_FILE)) },
                    emptyText = "Upload your GST certificate",
                    description = "GST certificate",
                    height = 140.dp,
                    error = state.errors[PospField.GST_FILE]
                )
                else if (state.docUrl.isNotBlank()) Column {
                    PospUploadBox(
                        fileUri = null, onPickClick = {}, description = "GST certificate", height = 140.dp,
                        existingDocUrl = state.previewUrl, isLocked = true
                    )
                    PospUploadedFileActions(
                        fileName = "GST certificate",
                        onDownload = { onAction(PospDocsAction.OnDownloadDocClick) },
                        onRemove = null
                    )
                }
            }
            if (isEditable) Column {
                AppCheckboxOption(
                    checked = state.hasConsent,
                    label = TRAINING_CONSENT,
                    onCheckedChange = { onAction(PospDocsAction.OnConsentChange(it)) },
                    labelStyle = MaterialTheme.typography.bodyMediumNormal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                )
                PospFieldError(state.errors[PospField.CONSENT])
            }
        }
    }
}

/**
 * The website says "I hereby confirm that I have commenced the POSP training.", but in the app the
 * documents come before the training. The tick is only checked on the phone; no API receives it.
 * TODO(before release): business team to approve this wording.
 */
private const val TRAINING_CONSENT = "I confirm that my details are correct and I agree to complete the POSP training."

// Sample values below are for previews only.

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospOtherEmptyPreview() {
    PolicyBossTheme { PospOtherDetailsScreen(PospOtherDetailsState(), {}) }
}

@Preview(name = "Filled with GST", widthDp = 375, heightDp = 1150)
@Composable
private fun PospOtherFilledPreview() {
    PolicyBossTheme { 
        PospOtherDetailsScreen(
            PospOtherDetailsState(
                PospMaritalStatus.SINGLE, hasSalesExperience = false, isGstRegistered = true,
                gstNumber = "27ABCPX1234Z1Z5", gstFileUri = "preview.pdf", hasConsent = true
            ),
            {}
        )
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 812)
@Composable
private fun PospOtherLoadingPreview() {
    PolicyBossTheme { PospOtherDetailsScreen(PospOtherDetailsState(isGstAsked = false, isLoading = true), {}) }
}

@Preview(name = "Errors", widthDp = 375, heightDp = 1250)
@Composable
private fun PospOtherErrorPreview() {
    PolicyBossTheme { 
        PospOtherDetailsState(isGstRegistered = true).let {
            PospOtherDetailsScreen(it.copy(errors = PospDocValidator.otherDetails(it)), {})
        }
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 1150)
@Composable
private fun PospOtherViewOnlyPreview() {
    PolicyBossTheme {
        PospOtherDetailsScreen(
            PospOtherDetailsState(
                PospMaritalStatus.SINGLE, hasSalesExperience = false, isGstRegistered = true,
                gstNumber = "27ABCPX1234Z1Z5", docUrl = "https://example.com/preview.jpg", previewUrl = "https://example.com/preview.jpg"
            ),
            {},
            lockNotice = PospDocsLock.IN_REVIEW.notice
        )
    }
}
