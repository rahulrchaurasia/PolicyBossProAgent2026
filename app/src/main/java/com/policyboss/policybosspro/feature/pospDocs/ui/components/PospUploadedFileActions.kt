package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

/**
 * Download / Remove for a document that is already on the server, shown on its step screen.
 * Remove asks to confirm first, because it deletes the upload and the step has to be done again.
 */
@Composable
fun PospUploadedFileActions(
    fileName: String,
    onDownload: () -> Unit,
    /** Null when the document can only be viewed and downloaded. */
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    removeTitle: String = "Remove document",
    removeMessage: String = "You'll need to upload it again before you can submit.",
) {
    var confirmRemove by remember { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = fileName,
            style = MaterialTheme.typography.labelMediumSemiBold,
            color = AppColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            DocAction(
                label = "Download",
                icon = Icons.Outlined.Download,
                tint = AppColors.PrimaryBlue,
                enabled = enabled,
                onClick = onDownload,
            )
            if (onRemove != null) DocAction(
                label = "Remove",
                icon = Icons.Outlined.DeleteOutline,
                tint = AppColors.ErrorRed,
                enabled = enabled,
                onClick = { confirmRemove = true },
            )
        }
    }

    if (confirmRemove && onRemove != null) {
        PospConfirmDialog(
            title = removeTitle,
            message = removeMessage,
            confirmText = "Remove",
            onConfirm = {
                confirmRemove = false
                onRemove()
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun DocAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick, enabled = enabled, contentPadding = PaddingValuesSmall) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelMediumSemiBold, color = tint)
    }
}

private val PaddingValuesSmall = androidx.compose.foundation.layout.PaddingValues(end = 8.dp, top = 6.dp, bottom = 6.dp)

@Preview(widthDp = 375)
@Composable
private fun PospUploadedFileActionsPreview() {
    PolicyBossTheme {
        PospUploadedFileActions(
            fileName = "Address_Proof_12345.jpg",
            onDownload = {},
            onRemove = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
