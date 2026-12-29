package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.model.PospBankState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospVerifyStage
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospSingleDocumentUploadScreen
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospTextField
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/**
 * Step 5: read the cheque, check the account, then submit.
 * The IFSC shows with the account number (Figma shows it later) because the lookup needs it.
 */
@Composable
fun PospBankScreen(
    state: PospBankState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
    lockNotice: PospNotice? = null,
) {
    val step = PospDocStep.BANK
    val isVerified = state.stage == PospVerifyStage.VERIFIED
    // Saved details that couldn't be loaded are left out
    val showAccount = if (state.isSaved) state.accountNumber.isNotEmpty() else state.stage != PospVerifyStage.NOT_READ
    val showBank = if (state.isSaved) state.bankName.isNotEmpty() else isVerified
    // Shown above the details it talks about; below the card it would need scrolling
    val readNotice = state.notice.takeIf { it == PospDocsMessages.CHEQUE_READ }
    PospSingleDocumentUploadScreen(
        stepLabel = step.label,
        title = step.title,
        subtitle = step.subtitle,
        fileUri = state.fileUri,
        primaryText = when {
            state.isSaved -> "Continue"
            state.stage == PospVerifyStage.NOT_READ -> "Fetch account number"
            state.stage == PospVerifyStage.READ -> "Fetch account details"
            else -> "Submit"
        },
        onPickClick = { onAction(PospDocsAction.OnPickFileClick(PospField.CHEQUE)) },
        onPrimaryClick = { onAction(PospDocsAction.OnPrimaryClick) },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        onPreviousClick = if (isVerified || state.isSaved) ({ onAction(PospDocsAction.OnPreviousClick) }) else null,
        modifier = modifier,
        infoTitle = "Your earnings will be credited to this bank account",
        emptyText = "Upload a cancelled cheque",
        fileError = state.errors[PospField.CHEQUE],
        notice = state.notice.takeIf { readNotice == null },
        isPrimaryEnabled = state.fileUri != null || state.isSaved,
        isLoading = state.isLoading,
        docUrl = state.previewUrl,
        lockNotice = lockNotice,
        isLocked = state.isSaved,
        onDownloadDoc = { onAction(PospDocsAction.OnDownloadDocClick) },
        onRemoveDoc = { onAction(PospDocsAction.OnRemoveDocClick) },
    ) {
        if (showAccount) {
            Spacer(modifier = Modifier.height(8.dp))
            if (readNotice != null) {
                PospNoticeBanner(readNotice)
                Spacer(modifier = Modifier.height(16.dp))
            }
            PospTextField(
                label = "Bank account number",
                value = state.accountNumber,
                onValueChange = { input ->
                    onAction(PospDocsAction.OnTextChange(PospField.ACCOUNT_NUMBER, input.filter(Char::isDigit).take(20)))
                },
                keyboardType = KeyboardType.Number,
                isValid = isVerified,
                readOnly = state.isSaved,
                error = state.errors[PospField.ACCOUNT_NUMBER]
            )
            Spacer(modifier = Modifier.height(16.dp))
            PospTextField(
                label = "IFSC code",
                value = state.ifsc,
                onValueChange = { input ->
                    val ifsc = input.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(11)
                    onAction(PospDocsAction.OnTextChange(PospField.IFSC, ifsc))
                },
                capitalization = KeyboardCapitalization.Characters,
                readOnly = state.isSaved,
                error = state.errors[PospField.IFSC]
            )
        }
        if (showBank) {
            Spacer(modifier = Modifier.height(16.dp))
            PospTextField(
                label = "Bank name",
                value = state.bankName,
                onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.BANK_NAME, it)) },
                readOnly = state.isBankFromApi || state.isSaved,
                error = state.errors[PospField.BANK_NAME]
            )
            Spacer(modifier = Modifier.height(16.dp))
            PospTextField(
                label = "Branch",
                value = state.branch,
                onValueChange = { onAction(PospDocsAction.OnTextChange(PospField.BANK_BRANCH, it)) },
                readOnly = state.isBankFromApi || state.isSaved,
                error = state.errors[PospField.BANK_BRANCH]
            )
        }
    }
}

// Sample values below are for previews only.

private val previewRead = PospBankState(
    "preview.jpg", accountNumber = "1234567890", ifsc = "ABCD0123456", stage = PospVerifyStage.READ,
    notice = PospDocsMessages.CHEQUE_READ
)
private val previewVerified = previewRead.copy(
    bankName = "Sample Bank", branch = "Sample Branch", isBankFromApi = true, stage = PospVerifyStage.VERIFIED, notice = null
)

@Preview(name = "Empty", widthDp = 375, heightDp = 812)
@Composable
private fun PospBankEmptyPreview() {
    PolicyBossTheme { PospBankScreen(PospBankState(), {}) }
}

@Preview(name = "Cheque added", widthDp = 375, heightDp = 812)
@Composable
private fun PospBankChequePreview() {
    PolicyBossTheme { PospBankScreen(PospBankState("preview.jpg"), {}) }
}

@Preview(name = "Number read", widthDp = 375, heightDp = 900)
@Composable
private fun PospBankReadPreview() {
    PolicyBossTheme { PospBankScreen(previewRead, {}) }
}

@Preview(name = "Verified", widthDp = 375, heightDp = 1050)
@Composable
private fun PospBankVerifiedPreview() {
    PolicyBossTheme { PospBankScreen(previewVerified, {}) }
}

@Preview(name = "Saved", widthDp = 375, heightDp = 1050)
@Composable
private fun PospBankSavedPreview() {
    PolicyBossTheme {
        val url = "https://example.com/preview.jpg"
        PospBankScreen(previewVerified.copy(fileUri = null, docUrl = url, previewUrl = url, isSaved = true), {})
    }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 900)
@Composable
private fun PospBankLoadingPreview() {
    PolicyBossTheme { PospBankScreen(previewRead.copy(isLoading = true), {}) }
}

@Preview(name = "Failed", widthDp = 375, heightDp = 950)
@Composable
private fun PospBankFailedPreview() {
    PolicyBossTheme { 
        PospBankScreen(
            previewRead.copy(
                notice = PospNotice(
                    "Account not verified",
                    "We couldn't verify this account. Check the details or use another account."
                )
            ),
            {}
        )
    }
}

@Preview(name = "View only", widthDp = 375, heightDp = 1000)
@Composable
private fun PospBankViewOnlyPreview() {
    PolicyBossTheme {
        PospBankScreen(PospBankState(accountNumber = "1234567890", ifsc = "ABCD0123456", bankName = "Sample Bank", branch = "Main Branch", docUrl = "https://example.com/preview.jpg", previewUrl = "https://example.com/preview.jpg", isSaved = true), {}, lockNotice = PospDocsLock.IN_REVIEW.notice)
    }
}
