package com.policyboss.policybosspro.feature.pospDocs.ui

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospDocThumbnail
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospNoticeBanner
import com.policyboss.policybosspro.feature.pospDocs.ui.components.PospStepScaffold
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold
import com.policyboss.policybosspro.ui.theme.labelSmallSemiBold

/** "Upload documents": every step with its real status. */
@Composable
fun PospDocumentListScreen(
    state: PospDocListState,
    onAction: (PospDocsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasError = state.errorMessage != null
    PospStepScaffold(
        title = "Upload documents",
        subtitle = "Just a few quick uploads to get you verified",
        primaryText = when {
            hasError -> "Try again"
            state.isWaitingForReview -> "Done"
            state.isStarted -> "Continue"
            else -> "Start with face verification"
        },
        onPrimaryClick = {
            onAction(if (hasError) PospDocsAction.OnRetryClick else PospDocsAction.OnPrimaryClick)
        },
        onBackClick = { onAction(PospDocsAction.OnBackClick) },
        modifier = modifier,
        isLoading = state.isLoading,
        belowCard = (state.errorMessage?.let { PospNotice("Couldn't load your documents", it) } ?: state.notice
            ?: state.lock.notice.takeIf { state.isWaitingForReview })
            ?.let { notice -> { PospNoticeBanner(notice) } }
    ) {
        state.items.forEachIndexed { index, item ->
            if (index > 0) HorizontalDivider(color = AppColors.BorderSecondary)
            PospDocumentRow(
                item = item,
                onClick = { onAction(PospDocsAction.OnStepClick(item.step)) },
                // Without a status from the server we can't tell which step to open
                enabled = !hasError && !state.isLoading
            )
        }
    }
}

@Composable
private fun PospDocumentRow(item: PospDocListItem, onClick: () -> Unit, enabled: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.docUrl.isNotBlank()) {
            // Show the uploaded document itself, so the user recognises what's attached.
            PospDocThumbnail(docUrl = item.previewUrl, modifier = Modifier.size(44.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AppColors.BlueTintBackground, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.step.icon,
                    contentDescription = null,
                    tint = AppColors.PrimaryBlue,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.step.listTitle,
                style = MaterialTheme.typography.labelMediumSemiBold,
                color = AppColors.TextPrimary
            )
            Text(
                text = item.remark?.takeIf { item.status == PospDocStatus.REJECTED } ?: item.step.listSubtitle,
                style = MaterialTheme.typography.labelMedium,
                color = if (item.status == PospDocStatus.REJECTED) AppColors.ErrorRed else AppColors.TextSecondary
            )
            item.status.label?.let { label ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmallSemiBold,
                    color = item.status.textColor,
                    modifier = Modifier
                        .background(item.status.chipColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (item.status.isDone) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = if (item.status == PospDocStatus.VERIFIED || item.status == PospDocStatus.SAVED) AppColors.ChipGreenDark else AppColors.TextPlaceholder,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = AppColors.TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private val PospDocStep.icon: ImageVector
    get() = when (this) {
        PospDocStep.SELF_PHOTO -> Icons.Outlined.PhotoCamera
        PospDocStep.EDUCATION -> Icons.Outlined.School
        PospDocStep.PAN -> Icons.Outlined.Badge
        PospDocStep.ADDRESS -> Icons.Outlined.Home
        PospDocStep.BANK -> Icons.Outlined.AccountBalance
        PospDocStep.NOMINEE -> Icons.Outlined.FamilyRestroom
        PospDocStep.OTHER_DETAILS -> Icons.Outlined.Assignment
    }

private val PospDocStatus.textColor: Color
    get() = when (this) {
        PospDocStatus.VERIFIED, PospDocStatus.SAVED -> AppColors.ChipGreenDark
        PospDocStatus.INVALID, PospDocStatus.REJECTED -> AppColors.ErrorRed
        else -> AppColors.GoldText
    }

private val PospDocStatus.chipColor: Color
    get() = when (this) {
        PospDocStatus.VERIFIED, PospDocStatus.SAVED -> AppColors.ChipGreenLight
        PospDocStatus.INVALID, PospDocStatus.REJECTED -> AppColors.AlertCardBackground
        else -> AppColors.HighlightCardBackground
    }

// Sample values below are for previews only.

private val previewProgress = PospDocListState(
    items = listOf(
        PospDocListItem(PospDocStep.SELF_PHOTO, PospDocStatus.VERIFIED),
        PospDocListItem(PospDocStep.EDUCATION, PospDocStatus.VERIFICATION_PENDING),
        PospDocListItem(PospDocStep.PAN, PospDocStatus.REJECTED, "The photo is not clear"),
        PospDocListItem(PospDocStep.ADDRESS),
        PospDocListItem(PospDocStep.BANK, PospDocStatus.INVALID),
        PospDocListItem(PospDocStep.NOMINEE),
        PospDocListItem(PospDocStep.OTHER_DETAILS),
    )
)

@Preview(name = "First visit", widthDp = 375, heightDp = 900)
@Composable
private fun PospListStartPreview() {
    PolicyBossTheme { PospDocumentListScreen(PospDocListState(), {}) }
}

@Preview(name = "In progress", widthDp = 375, heightDp = 1000)
@Composable
private fun PospListProgressPreview() {
    PolicyBossTheme { PospDocumentListScreen(previewProgress, {}) }
}

@Preview(name = "Loading", widthDp = 375, heightDp = 900)
@Composable
private fun PospListLoadingPreview() {
    PolicyBossTheme { PospDocumentListScreen(PospDocListState(isLoading = true), {}) }
}

@Preview(name = "Error", widthDp = 375, heightDp = 1000)
@Composable
private fun PospListErrorPreview() {
    PolicyBossTheme { PospDocumentListScreen(PospDocListState(errorMessage = "Check your connection and try again."), {}) }
}

@Preview(name = "Submitted", widthDp = 375, heightDp = 1100)
@Composable
private fun PospListSubmittedPreview() {
    PolicyBossTheme {
        val items = PospDocStep.entries.map { PospDocListItem(it, PospDocStatus.VERIFICATION_PENDING) }
        PospDocumentListScreen(PospDocListState(items, lock = PospDocsLock.IN_REVIEW), {})
    }
}
