package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.ui.components.VIEW_ONLY_BUTTON
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressProof
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDropdown
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospIrdaiInfoBox
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospStepScaffold
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospUploadBox
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospUploadedFileActions
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal

/** Step 4. Required by the website; not in Figma. Voter ID needs both sides. */
@Composable
fun PospAddressScreen(
    state: PospAddressState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.ADDRESS
    PospStepScaffold(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        primaryText = if (lockNotice != null) VIEW_ONLY_BUTTON else if (state.isSaved) "Continue" else "Submit",
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = { onAction(PospDocsAction.OnPreviousClick) }.takeIf { lockNotice == null },
        modifier = modifier,
        isPrimaryEnabled = state.isSaved || state.hasRequiredFiles,
        isLoading = state.isLoading,
        belowCard = (lockNotice ?: state.notice)?.let { { PospNoticeBanner(it) } }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AddressProofSection(state, onAction, isViewOnly = lockNotice != null)
            AddressLine("Address line 1", PospField.ADDRESS_1, state.line1, state, onAction)
            AddressLine("Address line 2 (optional)", PospField.ADDRESS_2, state.line2, state, onAction)
            AddressLine("Address line 3 (optional)", PospField.ADDRESS_3, state.line3, state, onAction)
            PospTextField(
                label = "Pincode",
                value = state.pincode,
                onValueChange = { input ->
                    onAction(PospDocsAction.OnTextChange(PospField.PINCODE, input.filter(Char::isDigit).take(6)))
                },
                placeholder = "6-digit pincode",
                keyboardType = KeyboardType.Number,
                readOnly = state.isSaved,
                error = state.errors[PospField.PINCODE]
            )
            if (state.isPincodeLoading) {
                Text(
                    text = "Finding your city",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextSecondary
                )
            }
            CityAndState(state, onAction)
        }
    }
}

@Composable
private fun AddressProofSection(state: PospAddressState, onAction: (PospDocsAction) -> Unit, isViewOnly: Boolean) {
    PospDropdown(
        label = "Address proof",
        options = PospAddressProof.entries,
        selected = state.proof,
        optionLabel = { it.label },
        onSelected = { onAction(PospDocsAction.OnAddressProofSelected(it)) },
        // Saved, but its value couldn't be loaded
        placeholder = if (state.isSaved) "Saved" else "Select address proof",
        enabled = !state.isSaved,
        error = state.errors[PospField.PROOF_TYPE],
        optionSupportingText = { it.note },
    )
    if (state.isSaved) {
        SavedAddressProof(state, onAction, isViewOnly)
        return
    }
    val proof = state.proof ?: return
    proof.note?.let { PospIrdaiInfoBox(title = it) }
    val pickFront = { onAction(PospDocsAction.OnPickFileClick(PospField.PROOF_FRONT)) }
    if (proof.needsBackSide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PospUploadBox(
                fileUri = state.frontUri,
                onPickClick = pickFront,
                emptyText = "Front side",
                height = 120.dp,
                error = state.errors[PospField.PROOF_FRONT],
                modifier = Modifier.weight(1f)
            )
            PospUploadBox(
                fileUri = state.backUri,
                onPickClick = { onAction(PospDocsAction.OnPickFileClick(PospField.PROOF_BACK)) },
                emptyText = "Back side",
                height = 120.dp,
                error = state.errors[PospField.PROOF_BACK],
                modifier = Modifier.weight(1f)
            )
        }
        if (state.frontUri != null && state.backUri == null && state.errors[PospField.PROOF_BACK] == null) {
            Text(
                text = "Please upload the back side of your Voter ID",
                style = MaterialTheme.typography.labelMedium,
                color = AppColors.GoldText
            )
        }
    } else {
        PospUploadBox(
            fileUri = state.frontUri,
            onPickClick = pickFront,
            emptyText = "Tap to upload a photo or PDF",
            description = proof.label,
            error = state.errors[PospField.PROOF_FRONT]
        )
    }
}

/** The proof on the server. It can't be replaced until it is removed. */
@Composable
private fun SavedAddressProof(state: PospAddressState, onAction: (PospDocsAction) -> Unit, isViewOnly: Boolean) {
    val title = state.proof?.label ?: "Address proof"
    if (state.backPreviewUrl.isNotBlank()) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Front side" to state.previewUrl, "Back side" to state.backPreviewUrl).forEach { (side, url) ->
                PospUploadBox(
                    fileUri = null,
                    onPickClick = {},
                    description = side,
                    height = 120.dp,
                    existingDocUrl = url,
                    isLocked = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        PospUploadBox(fileUri = null, onPickClick = {}, description = title, existingDocUrl = state.previewUrl, isLocked = true)
    }
    PospUploadedFileActions(
        fileName = title,
        onDownload = { onAction(PospDocsAction.OnDownloadDocClick) },
        onRemove = { onAction(PospDocsAction.OnRemoveDocClick) }.takeIf { !isViewOnly },
        enabled = !state.isLoading,
        removeTitle = "Remove address proof",
        removeMessage = "Only the proof will be removed. Your address will stay. " +
            "You'll need to upload a proof again before you can submit.",
    )
    if (!isViewOnly) Text(
        text = "To change this, remove it first.",
        style = MaterialTheme.typography.bodyMediumNormal,
        color = AppColors.TextSecondary
    )
}

@Composable
private fun AddressLine(
    label: String,
    field: PospField,
    value: String,
    state: PospAddressState,
    onAction: (PospDocsAction) -> Unit,
) {
    // A saved address leaves out the lines the user didn't fill in
    if (state.isSaved && value.isBlank()) return
    PospTextField(
        label = label,
        value = value,
        onValueChange = {
            onAction(PospDocsAction.OnTextChange(field, it.take(PospDocValidator.MAX_ADDRESS_LINE)))
        },
        capitalization = KeyboardCapitalization.Words,
        readOnly = state.isSaved,
        error = state.errors[field]
    )
}

/** Both come from the pincode. The user picks a city only when the pincode has several. */
@Composable
private fun CityAndState(state: PospAddressState, onAction: (PospDocsAction) -> Unit) {
    if (state.cityOptions.size > 1) {
        PospDropdown(
            label = "City",
            options = state.cityOptions,
            selected = state.city.takeIf { it.isNotBlank() },
            optionLabel = { it },
            onSelected = { onAction(PospDocsAction.OnCitySelected(it)) },
            placeholder = "Select city",
            error = state.errors[PospField.CITY]
        )
    } else {
        PospTextField(
            label = "City",
            value = state.city,
            onValueChange = {},
            placeholder = "Filled from your pincode",
            readOnly = true,
            error = state.errors[PospField.CITY]
        )
    }
    PospTextField(
        label = "State",
        value = state.state,
        onValueChange = {},
        placeholder = "Filled from your pincode",
        readOnly = true,
        error = state.errors[PospField.STATE]
    )
}

// Sample values below are for previews only.

private val previewVoterId = PospAddressState(
    proof = PospAddressProof.VOTER_ID,
    frontUri = "front.jpg",
    line1 = "1 Sample Street",
    pincode = "400001",
    cityOptions = listOf("Mumbai", "Mumbai City"),
    state = "Maharashtra"
)

@Preview(name = "Empty", widthDp = 375, heightDp = 1050)
@Composable
private fun PospAddressEmptyPreview() {
    PolicyBossTheme { PospAddressScreen(PospAddressState(), {}) }
}

@Preview(name = "Voter ID, back missing", widthDp = 375, heightDp = 1300)
@Composable
private fun PospAddressVoterIdPreview() {
    PolicyBossTheme { PospAddressScreen(previewVoterId, {}) }
}

@Preview(name = "Filled", widthDp = 375, heightDp = 1350)
@Composable
private fun PospAddressFilledPreview() {
    PolicyBossTheme { PospAddressScreen(previewVoterId.copy(proof = PospAddressProof.DRIVING_LICENCE, cityOptions = listOf("Mumbai"), city = "Mumbai"), {}) }
}

@Preview(name = "Saved", widthDp = 375, heightDp = 1200)
@Composable
private fun PospAddressSavedPreview() {
    PolicyBossTheme {
        val url = "https://example.com/preview.jpg"
        PospAddressScreen(
            PospAddressState(
                proof = PospAddressProof.UTILITY_BILL, line1 = "1 SAMPLE STREET", pincode = "400001",
                city = "MUMBAI", state = "MAHARASHTRA", docUrl = url, previewUrl = url, isSaved = true
            ),
            {}
        )
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 1350)
@Composable
private fun PospAddressLoadingPreview() {
    PolicyBossTheme { PospAddressScreen(previewVoterId.copy(backUri = "back.pdf", isLoading = true), {}) }
}

@Preview(name = "Errors", widthDp = 375, heightDp = 1300)
@Composable
private fun PospAddressErrorPreview() {
    PolicyBossTheme { 
        PospAddressState(proof = PospAddressProof.VOTER_ID, pincode = "012345").let {
            PospAddressScreen(it.copy(errors = PospDocValidator.address(it)), {})
        }
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 1200)
@Composable
private fun PospAddressViewOnlyPreview() {
    PolicyBossTheme {
        PospAddressScreen(
            PospAddressState(
                proof = PospAddressProof.UTILITY_BILL, line1 = "1 SAMPLE STREET", pincode = "400001",
                city = "MUMBAI", state = "MAHARASHTRA", docUrl = "https://example.com/preview.jpg", previewUrl = "https://example.com/preview.jpg", isSaved = true
            ),
            {},
            lockNotice = PospDocsLock.IN_REVIEW.notice
        )
    }
}
