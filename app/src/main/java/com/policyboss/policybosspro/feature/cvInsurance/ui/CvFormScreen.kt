package com.policyboss.policybosspro.feature.cvInsurance.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.carInsurance.component.ClaimAndNcbSection
import com.policyboss.policybosspro.feature.carInsurance.component.ConsentCheckboxSection
import com.policyboss.policybosspro.feature.carInsurance.component.ExistingPolicySection
import com.policyboss.policybosspro.feature.carInsurance.component.PolicyTypeChipsSection
import com.policyboss.policybosspro.feature.carInsurance.component.RegisteredOnRadioGroup
import com.policyboss.policybosspro.feature.carInsurance.component.TitledBorderCard
import com.policyboss.policybosspro.feature.carInsurance.component.VahanDataBanner
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.cvInsurance.component.CvDetailsBottomSheet
import com.policyboss.policybosspro.feature.carInsurance.ui.ExternalKitValueField
import com.policyboss.policybosspro.feature.carInsurance.ui.MotorFormDatePicker
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvBottomSheet
import com.policyboss.policybosspro.feature.cvInsurance.model.CvPolicyType
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.ui.components.bottomSheet.AppSearchableBottomSheet
import com.policyboss.policybosspro.ui.components.bottomSheet.ClickableSelectorField
import com.policyboss.policybosspro.ui.components.button.AppBackButton
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.datePicker.ClickableDateField
import com.policyboss.policybosspro.ui.components.dialog.AppWarningPopup
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import com.policyboss.policybosspro.ui.components.dropDown.GenericM3Dropdown
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.titleLargeBold

/**
 * Exact 1:1 visual & interaction mirror of `BikeFormScreen.kt` for Commercial Vehicle (CV):
 * - Customer name (`Enter Full Name`)
 * - Vehicle Class (`ClickableSelectorField` -> 11 CV classes from `list_make_model_class`)
 * - Registration Details (`Place of Registration` -> searchable `getrto/` bottom sheet)
 * - CV Details (`CvDetailsField` clickable `Surface` -> 3-step `CvDetailsBottomSheet` with `CC, GVW, SC` & edit icon)
 * - CV is registered on (`Individual` / `Company`)
 * - Select your preferred policy (`TP Only` / `Comprehensive`)
 * - Conditional Existing Policy / Expiry / Prev Insurer / Claim / NCB (Renew CV)
 * - CV Registration & Manufacturing Date (`ClickableDateField` + `AppDatePickerDialog` + `GenericM3Dropdown`)
 * - Consent checkbox (`Notice for Consent`)
 */
@Composable
fun CvFormScreen(
    uiState: CvUiState,
    onAction: (CvAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var activeBottomSheet by remember { mutableStateOf(CvBottomSheet.NONE) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AppColors.Background,
        topBar = {
            Surface(color = AppColors.Surface, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusBarPadding + 8.dp, bottom = 12.dp, start = 12.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppBackButton(
                        onClick = {
                            if (uiState.isEditingFromResults) {
                                onAction(CvAction.OnCancelEditFromResults)
                            }
                            onAction(CvAction.CancelVehicleLookup)
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isEditingFromResults) "Policy Information" else uiState.headerTitle,
                        style = MaterialTheme.typography.titleLargeBold,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                PrimaryCTAButton(
                    text = if (uiState.isEditingFromResults) "Confirm" else "View Quote",
                    onClick = { onAction(CvAction.SubmitForm) },
                    containerColor = AppColors.PrimaryBlue,
                    contentColor = Color.White,
                    arrowBackgroundColor = Color.White,
                    arrowTint = AppColors.PrimaryBlue,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (uiState.showVahanBanner) {
                VahanDataBanner(vahanDetails = uiState.vahanData)
            }

            // 1. Customer Name
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Customer name",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppColors.TextPrimary
                )
                val isEditable = !uiState.isContinueWithCvNumber || uiState.customerName.isBlank()
                OutlinedTextField(
                    value = uiState.customerName,
                    onValueChange = { onAction(CvAction.CustomerNameChanged(it)) },
                    readOnly = !isEditable,
                    enabled = isEditable,
                    placeholder = {
                        Text(
                            text = "Enter Full Name",
                            color = AppColors.TextPlaceholder,
                            fontSize = 14.sp
                        )
                    },
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = if (isEditable) AppColors.TextPrimary else Color(0xFF64748B)
                    ),
                    singleLine = true,
                    isError = uiState.customerNameError != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.PrimaryBlue,
                        unfocusedBorderColor = AppColors.BorderSecondary,
                        disabledBorderColor = Color(0xFFE2E8F0),
                        disabledContainerColor = Color(0xFFF1F5F9),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                )
                uiState.customerNameError?.let {
                    Text(
                        text = it,
                        color = AppColors.ErrorRed,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }

            // 2. Vehicle Class (11 GCV/PCV classes from live `list_make_model_class`)
            ClickableSelectorField(
                label = "Vehicle Class",
                value = uiState.selectedVehicleClass,
                placeholder = "Select Vehicle Class",
                enabled = !uiState.isEditingFromResults,
                isError = !uiState.vehicleClassError.isNullOrBlank(),
                errorMessage = uiState.vehicleClassError,
                onClick = { activeBottomSheet = CvBottomSheet.VEHICLE_CLASS },
                modifier = Modifier.fillMaxWidth()
            )

            // 3. CV Details Selector (Make, Model, Fuel and Variant — cascaded by Vehicle Class)
            CvDetailsField(
                value = uiState.vehicleDisplayName,
                enabled = !uiState.isEditingFromResults,
                errorMessage = uiState.cvDetailsError,
                onClick = { onAction(CvAction.OpenCvDetailsSheet) }
            )

            if (uiState.showExternalKitField) {
                ExternalKitValueField(
                    value = uiState.externalKitValue,
                    error = uiState.externalKitError,
                    onValueChange = { onAction(CvAction.OnExternalKitValueChange(it)) }
                )
            }

            // 4. Registration Details (Place of Registration — searchable RTO sheet)
            ClickableSelectorField(
                label = "Registration Details",
                value = uiState.rtoDisplay,
                placeholder = "Place of Registration",
                enabled = !uiState.isContinueWithCvNumber || uiState.selectedRto == null,
                isError = !uiState.rtoError.isNullOrBlank(),
                errorMessage = uiState.rtoError,
                onClick = {
                    onAction(CvAction.OnRtoSheetOpened)
                    activeBottomSheet = CvBottomSheet.RTO
                },
                modifier = Modifier.fillMaxWidth()
            )

            // 5. CV is registered on (Individual | Company)
            RegisteredOnRadioGroup(
                selectedOwnership = uiState.ownershipType,
                onOwnershipSelected = { onAction(CvAction.OwnershipChanged(it)) }
            )

            // 6. Select your preferred policy (TP Only | Comprehensive)
            PolicyTypeChipsSection(
                options = uiState.policyTypeOptions,
                selectedPolicyType = uiState.policyType.displayName,
                onPolicyTypeSelected = { label ->
                    onAction(CvAction.PolicyTypeChanged(CvPolicyType.fromDisplayName(label)))
                }
            )

            // 7. Conditional Existing Policy / Expiry / Insurer / Claim / NCB (Renew CV only)
            if (!uiState.isNewCv) {
                AnimatedVisibility(
                    visible = true,
                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(180))
                ) {
                    ExistingPolicySection(
                        hasExistingPolicy = uiState.hasExistingPolicy,
                        onExistingPolicyToggle = { onAction(CvAction.HasExistingPolicyChanged(it)) },
                        questionLabel = if (uiState.policyType.isTpOnly) {
                            "Do You Have Existing Policy?"
                        } else {
                            "Do You Have Existing Comprehensive Policy?"
                        },
                        shouldShowExpiryDate = uiState.hasExistingPolicy,
                        policyExpiryDate = uiState.policyExpiryDate,
                        onExpiryDateClick = { onAction(CvAction.OnOpenDatePicker(DatePickerType.POLICY_EXPIRY)) },
                        shouldShowPreviousInsurer = uiState.hasExistingPolicy,
                        selectedInsurer = uiState.selectedInsurerOption,
                        insurerOptions = uiState.previousInsurers,
                        onInsurerSelected = { onAction(CvAction.PreviousInsurerSelected(it)) },
                        onInsurerClick = {
                            onAction(CvAction.OnInsurerSheetOpened)
                            activeBottomSheet = CvBottomSheet.INSURER
                        },
                        shouldShowTpInsurer = false,
                        selectedTpInsurer = null,
                        tpInsurerOptions = emptyList(),
                        onTpInsurerSelected = {},
                        onTpInsurerClick = {},
                        shouldShowCard = true,
                        shouldShowClaimAndNcb = uiState.shouldShowClaimAndNcb,
                        claimAndNcbContent = {
                            ClaimAndNcbSection(
                                hasClaim = uiState.hasClaim,
                                onClaimToggle = { onAction(CvAction.ClaimStatusChanged(it)) },
                                selectedNcb = uiState.selectedNcbOption,
                                ncbOptions = uiState.ncbOptions,
                                onNcbSelected = { onAction(CvAction.NcbSelected(it)) },
                                onNcbClick = { activeBottomSheet = CvBottomSheet.NCB }
                            )
                        }
                    )
                }
            }

            // 8. CV Registration & Manufacturing Date Card
            TitledBorderCard(
                title = "CV Registration & Manufacturing Date",
                modifier = Modifier.fillMaxWidth()
            ) {
                val datesLocked = uiState.areDatesLocked
                ClickableDateField(
                    label = "Registration",
                    value = uiState.registrationDate,
                    placeholder = "Select Date",
                    contentDescription = "Select Registration Date",
                    enabled = !datesLocked,
                    onClick = {
                        if (!datesLocked) {
                            onAction(CvAction.OnOpenDatePicker(DatePickerType.REGISTRATION))
                        }
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Manufacturing",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GenericM3Dropdown(
                            label = "Month",
                            items = uiState.selectableManufacturingMonths.map { DropdownOption(it, it) },
                            selectedItem = uiState.manufacturingMonth.takeIf(String::isNotBlank)?.let { DropdownOption(it, it) },
                            onItemSelected = {
                                if (!datesLocked) onAction(CvAction.ManufacturingMonthChanged(it.value))
                            },
                            enabled = !datesLocked,
                            modifier = Modifier.weight(1f)
                        )
                        GenericM3Dropdown(
                            label = "Year",
                            items = uiState.manufacturingYears.map { DropdownOption(it, it) },
                            selectedItem = uiState.manufacturingYear.takeIf(String::isNotBlank)?.let { DropdownOption(it, it) },
                            onItemSelected = {
                                if (!datesLocked) onAction(CvAction.ManufacturingYearChanged(it.value))
                            },
                            enabled = !datesLocked,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 9. Consent Checkbox
            ConsentCheckboxSection(
                consentGiven = uiState.consentAccepted,
                onConsentChange = { onAction(CvAction.ConsentChanged(it)) },
                onNoticeClick = { onAction(CvAction.OnNoticeForConsentClick) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Bottom Sheets
    when (activeBottomSheet) {
        CvBottomSheet.NONE -> Unit

        CvBottomSheet.VEHICLE_CLASS -> {
            val classItems = remember(uiState.vehicleClasses) {
                uiState.vehicleClasses.map { DropdownOption(it, it) }
            }
            AppSearchableBottomSheet(
                title = "Select Vehicle Class",
                searchPlaceholder = "Search vehicle class...",
                items = classItems,
                selectedItem = uiState.selectedVehicleClass.takeIf(String::isNotBlank)?.let { DropdownOption(it, it) },
                showSearch = true,
                onItemSelected = { onAction(CvAction.VehicleClassSelected(it.value)) },
                onDismiss = { activeBottomSheet = CvBottomSheet.NONE }
            )
        }

        CvBottomSheet.RTO -> {
            val rtoSheetItems = remember(uiState.rtoList) {
                uiState.rtoList.map { DropdownOption(it.vehicleCityId.toString(), it.displayText) }
            }
            val selectedOpt = uiState.selectedRto?.let { DropdownOption(it.vehicleCityId.toString(), it.displayText) }
            AppSearchableBottomSheet(
                title = "Registration Details",
                searchPlaceholder = "Search RTO code or city...",
                items = rtoSheetItems,
                selectedItem = selectedOpt,
                showSearch = true,
                onItemSelected = { opt ->
                    uiState.rtoList.firstOrNull { it.vehicleCityId.toString() == opt.value }?.let {
                        onAction(CvAction.RtoSelected(it))
                    }
                },
                onDismiss = { activeBottomSheet = CvBottomSheet.NONE }
            )
        }

        CvBottomSheet.INSURER -> {
            AppSearchableBottomSheet(
                title = "Select insurer",
                searchPlaceholder = "Search insurer...",
                items = uiState.previousInsurers,
                selectedItem = uiState.selectedInsurerOption,
                showSearch = true,
                onItemSelected = { onAction(CvAction.PreviousInsurerSelected(it)) },
                onDismiss = { activeBottomSheet = CvBottomSheet.NONE }
            )
        }

        CvBottomSheet.NCB -> {
            AppSearchableBottomSheet(
                title = "Select NCB",
                items = uiState.ncbOptions,
                selectedItem = uiState.selectedNcbOption,
                showSearch = false,
                onItemSelected = { onAction(CvAction.NcbSelected(it)) },
                onDismiss = { activeBottomSheet = CvBottomSheet.NONE }
            )
        }
    }

    if (uiState.isCvDetailsSheetOpen) {
        CvDetailsBottomSheet(uiState = uiState, onAction = onAction)
    }

    uiState.activeDatePicker?.let { type ->
        MotorFormDatePicker(
            type = type,
            isNewVehicle = uiState.isNewCv,
            currentValue = if (type == DatePickerType.POLICY_EXPIRY) uiState.policyExpiryDate else uiState.registrationDate,
            onDismiss = { onAction(CvAction.OnDismissDatePicker) },
            onDateSelected = { onAction(CvAction.OnDateSelected(it)) }
        )
    }

    uiState.validationAlert?.let { alert ->
        key(alert) {
            AppWarningPopup(
                title = alert.title,
                message = alert.message,
                confirmLabel = "OK",
                onDismiss = { onAction(CvAction.OnDismissValidationAlert) }
            )
        }
    }
}

@Composable
private fun CvDetailsField(
    value: String,
    enabled: Boolean,
    errorMessage: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "CV Details",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextPrimary
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled, onClick = onClick),
            shape = RoundedCornerShape(12.dp),
            color = if (enabled) Color.White else Color(0xFFF1F5F9),
            border = BorderStroke(
                1.dp,
                when {
                    !errorMessage.isNullOrBlank() -> AppColors.ErrorRed
                    enabled -> AppColors.BorderSecondary
                    else -> Color(0xFFE2E8F0)
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value.ifBlank { "Make, Model, Fuel and Variant" },
                    fontSize = 14.sp,
                    color = when {
                        !enabled -> Color(0xFF64748B)
                        value.isNotBlank() -> AppColors.TextPrimary
                        else -> AppColors.TextPlaceholder
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (enabled) {
                    if (value.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit CV details",
                            tint = AppColors.PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_down),
                            contentDescription = "Select CV details",
                            tint = AppColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = AppColors.ErrorRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}
