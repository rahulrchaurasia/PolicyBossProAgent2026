package com.policyboss.policybosspro.feature.pospDocs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.ui.components.datePicker.AppDatePickerDialog
import com.policyboss.policybosspro.ui.components.datePicker.ClickableDateField
import com.policyboss.policybosspro.ui.components.datePicker.DateConstraint
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.ui.components.radio.AppRadioButtonOption
import com.policyboss.policybosspro.ui.components.text.FormLabel
import com.policyboss.policybosspro.ui.components.textfield.AppOutlinedTextField
import com.policyboss.policybosspro.ui.components.textfield.PanTextField
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import com.policyboss.policybosspro.ui.theme.labelSmallSemiBold
import java.time.ZoneOffset

// The project's own fields in one size and style, each with its label and error.

private val FieldShape = RoundedCornerShape(12.dp)
private val FieldHeight = 56.dp

/** What is typed or picked, the same on every POSP form and as on Register: 16 sp Medium. */
private val fieldTextStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge

/** Green "Valid" chip. Show it only after the verification API succeeded. */
@Composable
fun PospValidChip(modifier: Modifier = Modifier) {
    Text(
        text = "Valid",
        style = MaterialTheme.typography.labelSmallSemiBold,
        color = AppColors.ChipGreenDark,
        modifier = modifier
            .padding(end = 12.dp)
            .background(AppColors.ChipGreenLight, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun PospFieldError(message: String?, modifier: Modifier = Modifier) {
    if (message.isNullOrBlank()) return
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = AppColors.ErrorRed,
        modifier = modifier.padding(start = 4.dp, top = 6.dp)
    )
}

@Composable
fun PospTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    readOnly: Boolean = false,
    isValid: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
) {
    Column(modifier = modifier) {
        FormLabel(label)
        AppOutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            readOnly = readOnly,
            isError = error != null,
            errorMessage = error,
            trailingContent = if (isValid) ({ PospValidChip() }) else null,
            containerColor = if (readOnly) AppColors.Gray50 else AppColors.Surface,
            shape = FieldShape,
            minHeight = FieldHeight,
            textStyle = fieldTextStyle,
            keyboardOptions = KeyboardOptions(
                capitalization = capitalization,
                keyboardType = keyboardType,
                imeAction = ImeAction.Next
            )
        )
    }
}

@Composable
fun PospPanField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    isValid: Boolean = false,
    readOnly: Boolean = false,
) {
    Column(modifier = modifier) {
        FormLabel("Permanent account number")
        PanTextField(
            readOnly = readOnly,
            containerColor = if (readOnly) AppColors.Gray50 else AppColors.Surface,
            value = value,
            onValueChange = onValueChange,
            isError = error != null,
            errorMessage = error,
            trailingContent = if (isValid) ({ PospValidChip() }) else null,
            shape = FieldShape,
            minHeight = FieldHeight,
            textStyle = fieldTextStyle
        )
    }
}

/**
 * A single-select field. The box matches the other form fields; tapping it opens a modal
 * bottom sheet ([PospSingleSelectSheet]) with the options, the current one checked.
 * [optionSupportingText] adds a hint line under each option (used for address-proof types).
 */
@Composable
fun <T> PospDropdown(
    label: String,
    options: List<T>,
    selected: T?,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Select",
    error: String? = null,
    optionSupportingText: ((T) -> String?)? = null,
    enabled: Boolean = true,
) {
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier) {
        FormLabel(label)
        ClickableDateField(
            value = selected?.let(optionLabel).orEmpty(),
            onClick = { sheetOpen = true },
            placeholder = placeholder,
            contentDescription = label,
            iconRes = R.drawable.ic_chevron_down,
            enabled = enabled,
            isError = error != null,
            textStyle = fieldTextStyle,
            placeholderStyle = fieldTextStyle,
            fieldHeight = FieldHeight,
        )
        PospFieldError(error)
    }
    if (sheetOpen && enabled) {
        PospSingleSelectSheet(
            title = label,
            options = options,
            selected = selected,
            optionLabel = optionLabel,
            optionSupportingText = optionSupportingText,
            onSelect = {
                onSelected(it)
                sheetOpen = false
            },
            onDismiss = { sheetOpen = false },
        )
    }
}

/** Date field that opens the project's date picker. [value] is dd/MM/yyyy. */
@Composable
fun PospDateField(
    label: String,
    value: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    constraint: DateConstraint = DateConstraint.PastOrToday,
    error: String? = null,
    enabled: Boolean = true,
) {
    var isPickerOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier) {
        FormLabel(label)
        ClickableDateField(
            value = value,
            onClick = { isPickerOpen = true },
            contentDescription = label,
            enabled = enabled,
            isError = error != null,
            textStyle = fieldTextStyle,
            placeholderStyle = fieldTextStyle,
            fieldHeight = FieldHeight,
        )
        PospFieldError(error)
    }
    if (isPickerOpen) {
        AppDatePickerDialog(
            onDateSelected = {
                isPickerOpen = false
                onDateSelected(it)
            },
            onDismiss = { isPickerOpen = false },
            dateConstraint = constraint,
            initialSelectedDateMillis = PospDocValidator.parseDate(value)
                ?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
    }
}

@Composable
fun PospYesNoField(
    label: String,
    value: Boolean?,
    onSelected: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
) {
    Column(modifier = modifier) {
        FormLabel(label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            listOf(true to "Yes", false to "No").forEach { (option, text) ->
                AppRadioButtonOption(
                    selected = value == option,
                    label = text,
                    onClick = { onSelected(option) },
                    enabled = enabled,
                    labelStyle = fieldTextStyle,
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        PospFieldError(error)
    }
}

@Preview(showBackground = true)
@Composable
private fun PospFormFieldsPreview() {
    PolicyBossTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PospPanField(value = "ABCPX1234Z", onValueChange = {}, isValid = true)
            PospTextField(label = "IFSC code", value = "ABC", onValueChange = {}, error = "Enter a valid 11-character IFSC.")
            PospDropdown("Qualification", listOf("10th", "12th"), null, { it }, {}, error = "Select your qualification.")
            PospDateField("Date of birth", "", {})
            PospYesNoField("Are you registered for GST?", true, {})
        }
    }
}
