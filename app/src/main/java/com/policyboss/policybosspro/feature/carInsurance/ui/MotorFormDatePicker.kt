package com.policyboss.policybosspro.feature.carInsurance.ui

import androidx.compose.runtime.Composable
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.MotorFormRules
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.ui.components.datePicker.AppDatePickerDialog
import com.policyboss.policybosspro.ui.components.datePicker.DateConstraint
import java.time.LocalDate

/** Date picker of the Bike and Commercial Vehicle forms; offers only the days the website allows. */
@Composable
fun MotorFormDatePicker(
    type: DatePickerType,
    isNewVehicle: Boolean,
    currentValue: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = LocalDate.now()
    val range = if (type == DatePickerType.POLICY_EXPIRY) {
        MotorFormRules.expiryRange(today)
    } else {
        MotorFormRules.registrationRange(isNewVehicle, today)
    }
    AppDatePickerDialog(
        onDismiss = onDismiss,
        onDateSelected = onDateSelected,
        dateConstraint = DateConstraint.Between(
            startDateMillis = NewCarDateRules.toPickerMillis(range.start),
            endDateMillis = NewCarDateRules.toPickerMillis(range.endInclusive)
        ),
        initialSelectedDateMillis = NewCarDateRules.parseFormDate(currentValue)
            ?.takeIf { it in range }
            ?.let(NewCarDateRules::toPickerMillis)
    )
}
