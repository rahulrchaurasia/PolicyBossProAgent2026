package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.dialog.AnimatedPopupHost
import com.policyboss.policybosspro.ui.theme.AppColors

@Composable
fun FeedbackDialog(
    rating: Int,
    feedbackText: String,
    onRatingChange: (Int) -> Unit,
    onFeedbackTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val currentOnSubmit by rememberUpdatedState(onSubmit)
    val currentOnDismiss by rememberUpdatedState(onDismissRequest)

    AnimatedPopupHost(onDismiss = onDismissRequest) { close ->
        FeedbackDialogCard(
            rating = rating,
            feedbackText = feedbackText,
            onRatingChange = onRatingChange,
            onFeedbackTextChange = onFeedbackTextChange,
            onSubmit = { close { currentOnSubmit() } },
            onClose = { close { currentOnDismiss() } }
        )
    }
}

@Composable
private fun FeedbackDialogCard(
    rating: Int,
    feedbackText: String,
    onRatingChange: (Int) -> Unit,
    onFeedbackTextChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AppColors.White,
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Box {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(36.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = "Close",
                    tint = AppColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, top = 28.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = AppColors.EarningsYellowBg,
                    border = BorderStroke(1.dp, AppColors.WarmAmberBorder),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = AppColors.StarAmber,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Share Your Feedback",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "How satisfied are you with the quotes curated for you?",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = AppColors.Slate600,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Interactive Star Rating Row with bouncy spring scale
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..5) {
                        val isSelected = i <= rating
                        val starScale by animateFloatAsState(
                            targetValue = if (i == rating) 1.15f else if (isSelected) 1.04f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "feedbackStarScale_$i"
                        )
                        Icon(
                            imageVector = if (isSelected) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Star $i",
                            tint = if (isSelected) AppColors.StarAmber else AppColors.Slate300,
                            modifier = Modifier
                                .size(38.dp)
                                .scale(starScale)
                                .clip(CircleShape)
                                .clickable { onRatingChange(i) }
                                .padding(3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = onFeedbackTextChange,
                    placeholder = {
                        Text(
                            text = "Tell us what could be improved...",
                            fontSize = 13.sp,
                            color = AppColors.Slate400
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.PrimaryBlue,
                        unfocusedBorderColor = AppColors.Slate200,
                        cursorColor = AppColors.PrimaryBlue
                    ),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onClose,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppColors.Slate600
                        )
                    }

                    PrimaryCTAButton(
                        text = "Submit",
                        onClick = onSubmit,
                        showArrow = false,
                        containerColor = AppColors.PrimaryBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(46.dp)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FeedbackDialogCardPreview() {
    FeedbackDialogCard(
        rating = 4,
        feedbackText = "",
        onRatingChange = {},
        onFeedbackTextChange = {},
        onSubmit = {},
        onClose = {}
    )
}
