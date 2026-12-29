package com.policyboss.policybosspro.feature.home.component.home.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.core.repository.posp.PospStage
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStep
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepStatus
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepType
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupUi
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.bodyMediumBold
import com.policyboss.policybosspro.ui.theme.labelSmallBold
import com.policyboss.policybosspro.ui.theme.labelSmallSemiBold
import com.policyboss.policybosspro.ui.theme.titleMediumBold
import java.text.NumberFormat
import java.util.Locale

/**
 * Home "Complete POSP set up" card (Figma Agent-App-Final, node 1172-47745).
 * Shows only what [state] knows: a null percent, note or coin amount is left out.
 */
@Composable
fun PospSetupCard(
    state: PospSetupUi,
    onStepClick: (PospSetupStepType) -> Unit,
    onViewBenefitsClick: () -> Unit,
    modifier: Modifier = Modifier,
    isStepEnabled: (PospSetupStepType) -> Boolean = { true },
    isViewBenefitsEnabled: Boolean = true,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        border = BorderStroke(1.dp, AppColors.BorderSecondary),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SetupHeader(progressPercent = state.progressPercent)

            Column {
                state.steps.forEachIndexed { index, step ->
                    SetupStepRow(
                        step = step,
                        isFirst = index == 0,
                        isLast = index == state.steps.lastIndex,
                        enabled = isStepEnabled(step.type),
                        onClick = { onStepClick(step.type) },
                        trailingAction = if (step.type == PospSetupStepType.PAYMENT) {
                            {
                                ViewBenefitsButton(
                                    enabled = isViewBenefitsEnabled,
                                    onClick = onViewBenefitsClick
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }

            // It asks for the payment, so not once that is done
            val isPaymentDone = state.steps.any { it.type == PospSetupStepType.PAYMENT && it.status == PospSetupStepStatus.DONE }
            if (!isPaymentDone) BossCoinsBanner(coins = state.bossCoins)
        }
    }
}

@Composable
private fun SetupHeader(progressPercent: Int?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.LightGraySurface, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProgressRing(percent = progressPercent)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "Complete POSP set up",
            style = MaterialTheme.typography.titleMediumBold.copy(
                fontSize = 17.sp,
                lineHeight = 22.sp
            ),
            color = AppColors.TextPrimary
        )
    }
}

@Composable
private fun ProgressRing(percent: Int?) {
    val description = percent?.let { "$it% complete" } ?: "Progress not available yet"
    Box(
        modifier = Modifier
            .size(56.dp)
            .background(AppColors.Surface, CircleShape)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(52.dp)) {
            val stroke = 3.dp.toPx()
            drawArc(
                color = AppColors.PospSetupRingTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke)
            )
            if (percent != null && percent > 0) {
                drawArc(
                    color = AppColors.PrimaryBlue,
                    startAngle = -90f,
                    sweepAngle = 360f * percent.coerceIn(0, 100) / 100f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        if (percent != null) {
            Text(
                text = "${percent.coerceIn(0, 100)}%",
                style = MaterialTheme.typography.labelSmallBold,
                color = AppColors.TextPrimary
            )
        }
    }
}

@Composable
private fun SetupStepRow(
    step: PospSetupStep,
    isFirst: Boolean,
    isLast: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    trailingAction: (@Composable () -> Unit)?,
) {
    val chipText = step.note ?: step.status.label
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${step.type.title}, $chipText" }
            .alpha(if (enabled) 1f else 0.6f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepTimeline(isFirst = isFirst, isLast = isLast, isDone = step.status == PospSetupStepStatus.DONE)

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = step.type.title,
                style = MaterialTheme.typography.bodyMediumBold,
                color = AppColors.TextPrimary
            )
            StatusChip(text = chipText, status = step.status, hasNote = step.note != null)
        }

        if (trailingAction != null) {
            trailingAction()
            Spacer(modifier = Modifier.width(8.dp))
        }

        Icon(
            painter = painterResource(id = R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = AppColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** Dashed dot for each step, joined by a dashed vertical line. */
@Composable
private fun StepTimeline(isFirst: Boolean, isLast: Boolean, isDone: Boolean) {
    val dash = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    Box(
        modifier = Modifier
            .width(28.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            val x = size.width / 2
            val dotRadius = 13.dp.toPx()
            val lineStroke = 1.5.dp.toPx()
            val centerY = size.height / 2
            if (!isFirst) {
                drawLine(
                    color = AppColors.PospSetupDotBorder,
                    start = Offset(x, 0f),
                    end = Offset(x, centerY - dotRadius),
                    strokeWidth = lineStroke
                )
            }
            if (!isLast) {
                drawLine(
                    color = AppColors.PospSetupDotBorder,
                    start = Offset(x, centerY + dotRadius),
                    end = Offset(x, size.height),
                    strokeWidth = lineStroke
                )
            }
            drawCircle(
                color = if (isDone) AppColors.SuccessGreen else AppColors.IceBlueTint,
                radius = dotRadius
            )
            if (!isDone) {
                drawCircle(
                    color = AppColors.PospSetupDotBorder,
                    radius = dotRadius,
                    style = Stroke(width = 1.dp.toPx(), pathEffect = dash)
                )
            }
        }
        if (isDone) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check),
                contentDescription = null,
                tint = AppColors.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun StatusChip(text: String, status: PospSetupStepStatus, hasNote: Boolean) {
    val (background, content) = when {
        status == PospSetupStepStatus.DONE ->
            AppColors.BadgeSuccessBackground to AppColors.BadgeSuccessText
        hasNote || status == PospSetupStepStatus.LOCKED || status == PospSetupStepStatus.IN_PROGRESS ->
            AppColors.WarmAmberBadge to AppColors.WarmAmberDark
        else -> AppColors.LightGraySurface to AppColors.TextSecondary
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmallSemiBold,
        color = content,
        modifier = Modifier
            .background(background, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun ViewBenefitsButton(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.PrimaryBlue),
        modifier = Modifier
            .heightIn(min = 32.dp)
            .alpha(if (enabled) 1f else 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "View Benefits",
                style = MaterialTheme.typography.labelSmallSemiBold,
                color = AppColors.PrimaryBlue
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = AppColors.PrimaryBlue,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun BossCoinsBanner(coins: Int?) {
    val gradient = remember {
        Brush.horizontalGradient(listOf(AppColors.PospSetupBannerStart, AppColors.PospSetupBannerEnd))
    }
    val headline = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            if (coins != null) {
                append(NumberFormat.getIntegerInstance(Locale("en", "IN")).format(coins))
                append(" ")
            }
            append("Boss Coins")
        }
        append(" are reserved for you.")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(gradient, RoundedCornerShape(16.dp))
            .border(1.dp, AppColors.PospSetupBannerBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_gold_coin),
            contentDescription = null,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                color = AppColors.TextPrimary
            )
            Text(
                text = "Complete the one-time onboarding payment to unlock them.",
                style = MaterialTheme.typography.bodySmall,
                color = AppColors.TextPrimary.copy(alpha = 0.85f)
            )
        }
    }
}

// Sample values below are for previews only; at runtime they come from the server.

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun PospSetupCardDesignPreview() {
    PospSetupCard(
        state = PospSetupUi(
            progressPercent = 20,
            steps = listOf(
                PospSetupStep(
                    PospSetupStepType.TRAINING_EXAM,
                    PospSetupStepStatus.IN_PROGRESS,
                    note = "Upload documents to unlock exam"
                ),
                PospSetupStep(PospSetupStepType.DOCS_KYC),
                PospSetupStep(PospSetupStepType.PAYMENT),
            ),
            bossCoins = 1000
        ),
        onStepClick = {},
        onViewBenefitsClick = {}
    )
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun PospSetupCardKycDonePreview() {
    PospSetupCard(
        state = PospSetupUi.from(PospStage.KYC_DONE.status) ?: PospSetupUi(),
        onStepClick = {},
        onViewBenefitsClick = {},
        isStepEnabled = { it != PospSetupStepType.PAYMENT },
        isViewBenefitsEnabled = false
    )
}
