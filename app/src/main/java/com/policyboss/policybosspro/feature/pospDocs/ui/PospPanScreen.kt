package com.policyboss.policybosspro.feature.pospDocs.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospPanState
import com.policyboss.policybosspro.feature.pospDocs.model.PospVerifyStage
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDateField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospPanField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospSingleDocumentUploadScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.components.datePicker.DateConstraint
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/**
 * Step 3: read the card, check the number, then submit. "Valid" shows only after the number is verified.
 */
@Composable
fun PospPanScreen(
    state: PospPanState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val step = PospDocStep.PAN
    val isVerified = state.stage == PospVerifyStage.VERIFIED
    PospSingleDocumentUploadScreen(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        fileUri = state.fileUri,
        primaryText = when (state.stage) {
            PospVerifyStage.NOT_READ -> "Fetch PAN number"
            PospVerifyStage.READ -> "Fetch PAN details"
            PospVerifyStage.VERIFIED -> "Submit"
        },
        onPickClick = { onAction(PospDocsAction.OnPickFileClick(PospField.PAN_FILE)) },
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = if (isVerified) ({ onAction(PospDocsAction.OnPreviousClick) }) else null,
        modifier = modifier,
        infoTitle = "Required as per IRDAI guidelines",
        infoItems = listOf(
            "To confirm legal identity",
            "To avoid impersonation",
            "To match with government databases"
        ),
        fileError = state.errors[PospField.PAN_FILE],
        notice = state.notice,
        isPrimaryEnabled = state.fileUri != null,
        isLoading = state.isLoading
    ) {
        if (state.stage != PospVerifyStage.NOT_READ) {
            Spacer(modifier = Modifier.height(8.dp))
            PospPanField(
                value = state.pan,
                onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, it)) },
                isValid = isVerified,
                error = state.errors[PospField.PAN_NUMBER]
            )
            // The name comes from the check, so it appears only once the PAN is verified.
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
            }
            // Date of birth is asked next to the PAN (as on the website), so a manually entered
            // card still captures it. A verified date from the check locks the field.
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
