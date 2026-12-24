package com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.MotorQuoteFilterData
import com.policyboss.policybosspro.ui.components.radio.AppRadioButton
import com.policyboss.policybosspro.ui.components.radio.AppRadioButtonOption
import com.policyboss.policybosspro.ui.theme.AppColors

@Composable
fun DiscountsFilterSection(
    antiTheftDevice: Boolean,
    garageBenefit: Boolean,
    payAsYouDrive: Boolean,
    odometerReading: String,
    insuredNoOfKms: String,
    voluntaryExcess: String,
    onUpdateAntiTheft: (Boolean) -> Unit,
    onUpdateGarageBenefit: (Boolean) -> Unit,
    onUpdatePayAsYouDrive: (Boolean) -> Unit,
    onUpdateOdometerReading: (String) -> Unit,
    onSelectInsuredKms: (String) -> Unit,
    onSelectVoluntaryExcess: (String) -> Unit,
    modifier: Modifier = Modifier,
    isAaiMember: Boolean = false,
    onUpdateAaiMember: (Boolean) -> Unit = {},
    kmsOptions: List<String> = MotorQuoteFilterData.insuredKmsOptions,
    excessOptions: List<String> = MotorQuoteFilterData.voluntaryExcessOptions
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Discounts",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = AppColors.Slate900
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 1. Anti Theft Device
        YesNoRadioRow(
            label = "Anti Theft Device:",
            selected = antiTheftDevice,
            onSelect = onUpdateAntiTheft
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Garage Benefit
        YesNoRadioRow(
            label = "Garage Benefit:",
            selected = garageBenefit,
            onSelect = onUpdateGarageBenefit
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Pay As You Drive
        YesNoRadioRow(
            label = "Pay As You Drive:",
            selected = payAsYouDrive,
            onSelect = onUpdatePayAsYouDrive
        )

        // Conditional PAYD Sub-fields
        AnimatedVisibility(
            visible = payAsYouDrive,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            PayAsYouDriveSubSection(
                odometerReading = odometerReading,
                insuredNoOfKms = insuredNoOfKms,
                kmsOptions = kmsOptions,
                onUpdateOdometerReading = onUpdateOdometerReading,
                onSelectInsuredKms = onSelectInsuredKms,
                modifier = Modifier.padding(top = 14.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 4. Member of Auto Mobile Association
        YesNoRadioRow(
            label = "Member of Auto Mobile Association:",
            selected = isAaiMember,
            onSelect = onUpdateAaiMember
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 5. Voluntary Excess
        VoluntaryExcessRadioGroup(
            voluntaryExcess = voluntaryExcess,
            excessOptions = excessOptions,
            onSelectVoluntaryExcess = onSelectVoluntaryExcess
        )
    }
}

@Composable
fun YesNoRadioRow(
    label: String,
    selected: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = AppColors.Slate900
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppRadioButtonOption(
                selected = selected,
                label = "Yes",
                onClick = { onSelect(true) },
                selectedColor = AppColors.PrimaryBlue
            )

            AppRadioButtonOption(
                selected = !selected,
                label = "No",
                onClick = { onSelect(false) },
                selectedColor = AppColors.PrimaryBlue
            )
        }
    }
}

@Composable
fun PayAsYouDriveSubSection(
    odometerReading: String,
    insuredNoOfKms: String,
    kmsOptions: List<String>,
    onUpdateOdometerReading: (String) -> Unit,
    onSelectInsuredKms: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Current Odometer Reading:",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = AppColors.Slate900
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .border(
                    width = 1.dp,
                    color = AppColors.PrimaryBlue,
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = odometerReading,
                onValueChange = { input ->
                    val digitsOnly = input.filter { it.isDigit() }
                    if (digitsOnly.length <= 7) {
                        onUpdateOdometerReading(digitsOnly)
                    }
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    color = AppColors.TextPrimary
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                singleLine = true,
                cursorBrush = SolidColor(AppColors.PrimaryBlue),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Insured No Of Kms:",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = AppColors.Slate900
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 2x2 Grid for Insured No Of Kms
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            kmsOptions.chunked(2).forEach { rowOptions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowOptions.forEach { option ->
                        Box(modifier = Modifier.weight(1f)) {
                            AppRadioButtonOption(
                                selected = insuredNoOfKms == option,
                                label = option,
                                onClick = { onSelectInsuredKms(option) },
                                selectedColor = AppColors.PrimaryBlue
                            )
                        }
                    }
                    if (rowOptions.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun VoluntaryExcessRadioGroup(
    voluntaryExcess: String,
    excessOptions: List<String>,
    onSelectVoluntaryExcess: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Voluntary Excess:",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = AppColors.Slate900
        )

        Spacer(modifier = Modifier.height(10.dp))

        excessOptions.forEach { option ->
            val isSelected = voluntaryExcess == option
            val displayText = if (option == "No") "No" else "₹$option"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFAFAFA))
                    .border(
                        1.dp,
                        if (isSelected) Color(0xFFBFDBFE) else Color(0xFFF1F5F9),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectVoluntaryExcess(option) }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = AppColors.Slate900
                    )

                    AppRadioButton(
                        selected = isSelected,
                        onClick = null,
                        selectedColor = AppColors.PrimaryBlue,
                        selectedBorderColor = AppColors.PrimaryDark
                    )
                }
            }
        }
    }
}

@Preview(name = "Discounts - Default (PAYD No)", showBackground = true, widthDp = 260)
@Composable
private fun DiscountsFilterSectionDefaultPreview() {
    DiscountsFilterSection(
        antiTheftDevice = false,
        garageBenefit = false,
        payAsYouDrive = false,
        odometerReading = "",
        insuredNoOfKms = "Upto 5000",
        voluntaryExcess = "No",
        onUpdateAntiTheft = {},
        onUpdateGarageBenefit = {},
        onUpdatePayAsYouDrive = {},
        onUpdateOdometerReading = {},
        onSelectInsuredKms = {},
        onSelectVoluntaryExcess = {}
    )
}

@Preview(name = "Discounts - PAYD Yes (Expanded)", showBackground = true, widthDp = 260)
@Composable
private fun DiscountsFilterSectionPaydExpandedPreview() {
    DiscountsFilterSection(
        antiTheftDevice = true,
        garageBenefit = false,
        payAsYouDrive = true,
        odometerReading = "9999999",
        insuredNoOfKms = "Upto 5000",
        voluntaryExcess = "No",
        onUpdateAntiTheft = {},
        onUpdateGarageBenefit = {},
        onUpdatePayAsYouDrive = {},
        onUpdateOdometerReading = {},
        onSelectInsuredKms = {},
        onSelectVoluntaryExcess = {}
    )
}
