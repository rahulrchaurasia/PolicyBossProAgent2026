package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.headlineMediumBold

@Composable
fun FilterTopBar(
    onCloseClick: () -> Unit,
    title: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = if (title != null) 16.dp else 8.dp,
                    end = 8.dp,
                    top = if (title != null) 8.dp else 4.dp,
                    bottom = if (title != null) 8.dp else 4.dp
                ),
            horizontalArrangement = if (title != null) Arrangement.SpaceBetween else Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMediumBold,
                    color = AppColors.TextPrimary
                )
            }
            IconButton(
                onClick = onCloseClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Filters",
                    tint = AppColors.Slate800,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (title != null) {
            HorizontalDivider(
                color = AppColors.BorderSecondary,
                thickness = 1.dp
            )
        }
    }
}

@Preview(name = "Filter Top Bar", showBackground = true)
@Composable
private fun FilterTopBarPreview() {
    FilterTopBar(
        onCloseClick = {}
    )
}

@Preview(name = "Filter Top Bar With Title", showBackground = true)
@Composable
private fun FilterTopBarWithTitlePreview() {
    FilterTopBar(
        title = "Additional Cover",
        onCloseClick = {}
    )
}
