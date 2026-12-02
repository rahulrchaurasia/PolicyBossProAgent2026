package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteResult.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.ui.components.bottomSheet.policyProtectedBottomSheet.component.FloatingCloseButton
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.theme.AppColors

private data class RemoveZextraRadioChoice(
    val option: CpaCoverageOption,
    val label: String
)

private val RemoveZextraChoices = listOf(
    RemoveZextraRadioChoice(
        option = CpaCoverageOption.NO_CPA,
        label = "Already have Personal Accident (CPA) cover"
    ),
    RemoveZextraRadioChoice(
        option = CpaCoverageOption.INSURER_CPA,
        label = "Don't have Personal Accident (CPA) cover"
    )
)

/**
 * Confirmation bottom sheet shown when turning OFF Zextra Bundle.
 * Reuses [FloatingCloseButton] and [AppRadioButton], lets the user pick between
 * already having CPA ([CpaCoverageOption.NO_CPA]) or needing Insurer CPA
 * ([CpaCoverageOption.INSURER_CPA]), and displays the selected option's info message.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveZextraBundleBottomSheet(
    onDismiss: () -> Unit,
    onConfirm: (CpaCoverageOption) -> Unit,
    modifier: Modifier = Modifier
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
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
private fun RemoveZextraBundleSheetContent(
    onDismiss: () -> Unit,
    onConfirm: (CpaCoverageOption) -> Unit
) {
    var selectedOption by remember { mutableStateOf(CpaCoverageOption.NO_CPA) }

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
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { selectedOption = choice.option }
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.White,
                        border = if (isSelected) {
                            BorderStroke(1.dp, AppColors.PrimaryBlue.copy(alpha = 0.45f))
                        } else {
                            BorderStroke(1.dp, AppColors.BorderSecondary)
                        }
                    ) {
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
                                text = choice.label,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 20.sp,
                                color = AppColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Dynamic Info Message reflecting the currently selected CPA choice
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppColors.FilterPanelBackground)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = AppColors.Slate500,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = selectedOption.infoMessage,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = 17.sp,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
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

@Preview(name = "Remove Zextra Bundle Sheet", showBackground = true)
@Composable
private fun RemoveZextraBundleSheetPreview() {
    Box(modifier = Modifier.background(AppColors.Slate700)) {
        RemoveZextraBundleSheetContent(
            onDismiss = {},
            onConfirm = {}
        )
    }
}
