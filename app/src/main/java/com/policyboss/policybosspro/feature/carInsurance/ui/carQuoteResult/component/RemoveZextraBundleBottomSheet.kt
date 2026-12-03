package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.QuotePopup
import com.policyboss.policybosspro.ui.components.bottomSheet.policyProtectedBottomSheet.component.FloatingCloseButton
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors

private data class RemoveZextraRadioChoice(
    val option: CpaCoverageOption,
    val label: String,
    val tag: String
)

private val RemoveZextraChoices = listOf(
    RemoveZextraRadioChoice(
        option = CpaCoverageOption.INSURER_CPA,
        label = "Already have Personal Accident (CPA) cover",
        tag = "(Insurer CPA)"
    ),
    RemoveZextraRadioChoice(
        option = CpaCoverageOption.NO_CPA,
        label = "Don't have Personal Accident (CPA) cover",
        tag = "(No CPA)"
    )
)

/**
 * Confirmation bottom sheet shown when turning OFF Zextra Bundle.
 * Reuses [FloatingCloseButton] and [AppRadioButton], lets the user pick between
 * [CpaCoverageOption.INSURER_CPA] and [CpaCoverageOption.NO_CPA], and displays
 * an inline animated callout under the active option.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveZextraBundleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (CpaCoverageOption) -> Unit,
    modifier: Modifier = Modifier,
    initialOption: CpaCoverageOption = CpaCoverageOption.INSURER_CPA
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = AppColors.Transparent,
        scrimColor = AppColors.Black.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        RemoveZextraBundleSheetContent(
            initialOption = initialOption,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
private fun RemoveZextraBundleSheetContent(
    initialOption: CpaCoverageOption,
    onDismiss: () -> Unit,
    onConfirm: (CpaCoverageOption) -> Unit
) {
    val defaultChoice = if (initialOption == CpaCoverageOption.NO_CPA) {
        CpaCoverageOption.NO_CPA
    } else {
        CpaCoverageOption.INSURER_CPA
    }
    var selectedOption by remember(defaultChoice) { mutableStateOf(defaultChoice) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .padding(top = 24.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(AppColors.White)
                .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Remove Zextra Bundle?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Removing this bundle will also remove the bundled RSA and CPA cover.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 20.sp,
                color = AppColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Radio Options Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AppColors.BlueTintBackground)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RemoveZextraChoices.forEach { choice ->
                    val isSelected = selectedOption == choice.option
                    val cardBorderColor by animateColorAsState(
                        targetValue = if (isSelected) AppColors.PrimaryBlue else AppColors.RewardPillBorder,
                        animationSpec = tween(durationMillis = 200),
                        label = "removeZextraCardBorder"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { selectedOption = choice.option }
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.White,
                        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, cardBorderColor)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppRadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    selectedColor = AppColors.PrimaryBlue,
                                    selectedBorderColor = AppColors.PrimaryDark
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = buildAnnotatedString {
                                        append(choice.label)
                                        append(" ")
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = AppColors.Slate500
                                            )
                                        ) {
                                            append(choice.tag)
                                        }
                                    },
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 20.sp,
                                    color = AppColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(tween(200)) + expandVertically(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                                exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                            ) {
                                InlineOptionCallout(
                                    option = choice.option,
                                    modifier = Modifier.padding(
                                        start = 12.dp,
                                        end = 12.dp,
                                        bottom = 12.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AppColors.BorderPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AppColors.White,
                        contentColor = AppColors.TextPrimary
                    )
                ) {
                    Text(
                        text = "Cancel",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { onConfirm(selectedOption) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.PrimaryBlue,
                        contentColor = AppColors.White
                    )
                ) {
                    Text(
                        text = "Confirm",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        FloatingCloseButton(
            onDismiss = onDismiss,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .shadow(elevation = 6.dp, shape = CircleShape)
        )
    }
}

/**
 * Highlighted inline callout displayed directly inside the active radio card.
 * Highlights the IRDAI PA declaration for [CpaCoverageOption.NO_CPA] in soft amber,
 * and shows the standard insurer CPA note in ice-blue for [CpaCoverageOption.INSURER_CPA].
 */
@Composable
private fun InlineOptionCallout(
    option: CpaCoverageOption,
    modifier: Modifier = Modifier
) {
    val isNoCpa = option == CpaCoverageOption.NO_CPA
    val bgColor = if (isNoCpa) AppColors.WarningContainerLight else AppColors.FilterPanelBackground
    val borderColor = if (isNoCpa) AppColors.WarningBorderLight else AppColors.RewardPillBorder
    val iconTint = if (isNoCpa) AppColors.WarningAmber else AppColors.PrimaryBlue

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(17.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.infoMessage,
                fontSize = 12.sp,
                fontWeight = if (isNoCpa) FontWeight.SemiBold else FontWeight.Medium,
                lineHeight = 16.sp,
                color = if (isNoCpa) AppColors.WarmAmberText else AppColors.TextPrimary
            )

            if (isNoCpa) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = QuotePopup.NoCpaConsent.message,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 17.sp,
                    color = AppColors.TextPrimary
                )
            }
        }
    }
}

@Preview(name = "Remove Zextra Sheet - Insurer CPA", showBackground = true)
@Composable
private fun RemoveZextraBundleSheetInsurerPreview() {
    Box(modifier = Modifier.background(AppColors.Slate700)) {
        RemoveZextraBundleSheetContent(
            initialOption = CpaCoverageOption.INSURER_CPA,
            onDismiss = {},
            onConfirm = {}
        )
    }
}

@Preview(name = "Remove Zextra Sheet - No CPA", showBackground = true)
@Composable
private fun RemoveZextraBundleSheetNoCpaPreview() {
    Box(modifier = Modifier.background(AppColors.Slate700)) {
        RemoveZextraBundleSheetContent(
            initialOption = CpaCoverageOption.NO_CPA,
            onDismiss = {},
            onConfirm = {}
        )
    }
}
