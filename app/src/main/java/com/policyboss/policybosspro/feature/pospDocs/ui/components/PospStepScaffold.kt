package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.labelMediumSemiBold

private val CardOverlap = 100.dp

/** The button of a step that can only be viewed: it leads back to the list. */
const val VIEW_ONLY_BUTTON = "Back to documents"

/**
 * The layout shared by every POSP document step: blue header, a white card over its curved edge,
 * a light page, and the buttons fixed at the bottom.
 *
 * While [isLoading] the content can't be changed and the buttons are off.
 */
@Composable
fun PospStepScaffold(
    title: String,
    subtitle: String,
    primaryText: String,
    onPrimaryClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    stepLabel: String? = null,
    isPrimaryEnabled: Boolean = true,
    isLoading: Boolean = false,
    /** Null on the first step and while there is nothing to submit yet: one wide button. */
    onPreviousClick: (() -> Unit)? = null,
    belowCard: (@Composable ColumnScope.() -> Unit)? = null,
    cardContent: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.LightGraySurface)
            .imePadding()
    ) {
        PospDocumentTopBar(onBackClick = onBackClick)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .blockTouches(isLoading)
        ) {
            PospDocumentHeader(
                title = title,
                subtitle = subtitle,
                stepLabel = stepLabel,
                overlap = CardOverlap
            )
            Column(
                modifier = Modifier
                    .overlapPrevious(CardOverlap)
                    .padding(horizontal = 24.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = AppColors.Surface
                ) {
                    Column(modifier = Modifier.padding(20.dp), content = cardContent)
                }
                if (belowCard != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    belowCard()
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Keeps its height when idle, so the buttons don't jump
        Box(modifier = Modifier.fillMaxWidth().height(3.dp)) {
            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = AppColors.PrimaryBlue,
                    trackColor = AppColors.BlueTintBackground
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onPreviousClick != null) {
                OutlinedButton(
                    onClick = onPreviousClick,
                    enabled = !isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AppColors.BorderSecondary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AppColors.Surface,
                        contentColor = AppColors.TextPrimary
                    )
                ) {
                    Text(text = "Previous", style = MaterialTheme.typography.labelMediumSemiBold)
                }
            }
            PrimaryCTAButton(
                text = if (isLoading) "Please wait" else primaryText,
                onClick = onPrimaryClick,
                enabled = isPrimaryEnabled && !isLoading,
                showArrow = onPreviousClick == null,
                textStyle = MaterialTheme.typography.labelMediumSemiBold,
                containerColor = AppColors.PrimaryBlue,
                contentColor = AppColors.White,
                arrowBackgroundColor = AppColors.White,
                arrowTint = AppColors.PrimaryBlue,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Moves this up over the element above it, and takes that much less height. */
internal fun Modifier.overlapPrevious(overlap: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = overlap.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) { placeable.place(0, -shift) }
}

/** Swallows touches so fields can't change during a call. */
private fun Modifier.blockTouches(blocked: Boolean): Modifier =
    if (!blocked) this
    else pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
