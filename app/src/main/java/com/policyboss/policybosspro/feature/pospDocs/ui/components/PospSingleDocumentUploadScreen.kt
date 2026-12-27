package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme

/**
 * A step with one document: self photo, education, PAN and cancelled cheque.
 * [extraContent] holds the step's own fields, below the upload box.
 */
@Composable
fun PospSingleDocumentUploadScreen(
    stepLabel: String?,
    title: String,
    subtitle: String,
    fileUri: String?,
    primaryText: String,
    onPickClick: () -> Unit,
    onPrimaryClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The yellow note; shown only while no file is picked. */
    infoTitle: String? = null,
    infoItems: List<String> = emptyList(),
    iconRes: Int = R.drawable.ic_upload,
    emptyText: String = "Tap to upload a photo or PDF",
    isPortrait: Boolean = false,
    fileError: String? = null,
    notice: PospNotice? = null,
    isPrimaryEnabled: Boolean = true,
    isLoading: Boolean = false,
    onPreviousClick: (() -> Unit)? = null,
    /** When set, the document is already on the server: show Download / Remove for it. */
    docUrl: String = "",
    /** The saved document can't be replaced or edited until it is removed. */
    isLocked: Boolean = false,
    /** Set after the final submit: why this can only be viewed and downloaded. */
    lockNotice: PospNotice? = null,
    /** A requirement that always stays on screen. */
    note: String? = null,
    onDownloadDoc: () -> Unit = {},
    onRemoveDoc: () -> Unit = {},
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    PospStepScaffold(
        title = title,
        subtitle = subtitle,
        stepLabel = stepLabel,
        primaryText = if (lockNotice != null) VIEW_ONLY_BUTTON else primaryText,
        onPrimaryClick = onPrimaryClick,
        onBackClick = onBackClick,
        modifier = modifier,
        isPrimaryEnabled = isPrimaryEnabled || lockNotice != null,
        isLoading = isLoading,
        onPreviousClick = onPreviousClick.takeIf { lockNotice == null },
        belowCard = (lockNotice ?: notice)?.let { { PospNoticeBanner(it) } }
    ) {
        if (note != null) {
            Text(
                text = "Note: $note",
                style = MaterialTheme.typography.bodyMediumNormal,
                color = AppColors.TextSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
        val hasPreview = fileUri != null || docUrl.isNotBlank()
        PospUploadBox(
            fileUri = fileUri,
            onPickClick = onPickClick,
            iconRes = iconRes,
            emptyText = emptyText,
            description = title,
            height = if (isPortrait && hasPreview) 230.dp else 190.dp,
            isPortrait = isPortrait,
            error = fileError,
            existingDocUrl = docUrl,
            isLocked = isLocked || lockNotice != null,
        )
        // Show Download / Remove only for the document already on the server, not a just-picked file.
        if (docUrl.isNotBlank() && fileUri == null) {
            Spacer(modifier = Modifier.height(8.dp))
            PospUploadedFileActions(
                fileName = title,
                onDownload = onDownloadDoc,
                onRemove = onRemoveDoc.takeIf { lockNotice == null },
                enabled = !isLoading,
            )
            if (isLocked && lockNotice == null) {
                Text(
                    text = "To change this, remove it first.",
                    style = MaterialTheme.typography.bodyMediumNormal,
                    color = AppColors.TextSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        extraContent?.invoke(this)
        if (!hasPreview && infoTitle != null) {
            Spacer(modifier = Modifier.height(16.dp))
            PospIrdaiInfoBox(title = infoTitle, items = infoItems)
        }
    }
}

@Preview(widthDp = 375, heightDp = 812)
@Composable
private fun PospSingleDocumentUploadPreview() {
    PolicyBossTheme {
        PospSingleDocumentUploadScreen(
            stepLabel = "2/7",
            title = "Document",
            subtitle = "Upload your document",
            fileUri = null,
            primaryText = "Submit",
            infoTitle = "Required as per IRDAI guidelines",
            infoItems = listOf("To confirm legal identity"),
            onPickClick = {},
            onPrimaryClick = {},
            onBackClick = {},
            onPreviousClick = {}
        )
    }
}
