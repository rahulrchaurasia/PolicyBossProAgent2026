package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.bodyMediumNormal
import com.policyboss.policybosspro.ui.theme.bodyMediumSemiBold
import com.policyboss.policybosspro.ui.theme.labelSmallNormal
import com.policyboss.policybosspro.ui.theme.titleMediumBold

/**
 * A single-select picker shown as a modal bottom sheet. Each option is a full-width row;
 * the chosen one is tinted and carries a trailing check. [optionSupportingText] adds a line
 * of helper text under an option (used for the address-proof hints), and long labels wrap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PospSingleSelectSheet(
    title: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    optionSupportingText: ((T) -> String?)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumBold,
                color = AppColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            options.forEachIndexed { index, option ->
                if (index > 0) HorizontalDivider(color = AppColors.BorderSecondary, thickness = 0.5.dp)
                SelectRow(
                    label = optionLabel(option),
                    supportingText = optionSupportingText?.invoke(option),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                )
            }
            Spacer(Modifier.padding(bottom = 12.dp))
        }
    }
}

@Composable
private fun SelectRow(
    label: String,
    supportingText: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.bodyMediumSemiBold
                else MaterialTheme.typography.bodyMediumNormal,
                color = if (selected) AppColors.PrimaryBlue else AppColors.TextPrimary,
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.labelSmallNormal,
                    color = AppColors.TextSecondary,
                )
            }
        }
        if (selected) {
            Spacer(Modifier.width(12.dp))
            Icon(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = "Selected",
                tint = AppColors.PrimaryBlue,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PospSingleSelectSheetPreview() {
    PolicyBossTheme {
        // Sheets don't render in @Preview; this keeps the row styling visible.
        Column {
            SelectRow("Passport", "Include the page with your name and the address page", selected = true, onClick = {})
            SelectRow("Driving licence", "It must show your address", selected = false, onClick = {})
        }
    }
}
