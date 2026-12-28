package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.titleMediumBold

/** A plain two-choice confirmation. [confirmText]'s action is destructive, so it is shown in red. */
@Composable
fun PospConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "Cancel",
    /** When the button does more than close the dialog; tapping outside always only closes it. */
    onDismissClick: () -> Unit = onDismiss,
    confirmColor: Color = AppColors.ErrorRed,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleMediumBold, color = AppColors.TextPrimary) },
        text = { Text(text = message, style = MaterialTheme.typography.bodyMediumNormal, color = AppColors.TextSecondary) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText, style = MaterialTheme.typography.titleMediumBold, color = confirmColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissClick) {
                Text(text = dismissText, style = MaterialTheme.typography.titleMediumBold, color = AppColors.TextSecondary)
            }
        },
        containerColor = AppColors.Surface,
    )
}
