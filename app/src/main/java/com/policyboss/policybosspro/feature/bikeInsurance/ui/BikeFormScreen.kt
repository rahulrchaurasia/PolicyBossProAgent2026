package com.policyboss.policybosspro.feature.bikeInsurance.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policyboss.policybosspro.R
import com.policyboss.policybosspro.feature.bikeInsurance.component.BikeDetailsBottomSheet
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeBottomSheet
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeInsuranceData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyType
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.carInsurance.component.ClaimAndNcbSection
import com.policyboss.policybosspro.feature.carInsurance.component.ConsentCheckboxSection
import com.policyboss.policybosspro.feature.carInsurance.component.ExistingPolicySection
import com.policyboss.policybosspro.feature.carInsurance.component.PolicyTypeChipsSection
import com.policyboss.policybosspro.feature.carInsurance.component.RegisteredOnRadioGroup
import com.policyboss.policybosspro.feature.carInsurance.component.TitledBorderCard
import com.policyboss.policybosspro.feature.carInsurance.component.VahanDataBanner
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.ui.components.bottomSheet.AppSearchableBottomSheet
import com.policyboss.policybosspro.ui.components.bottomSheet.ClickableSelectorField
import com.policyboss.policybosspro.ui.components.button.AppBackButton
import com.policyboss.policybosspro.ui.components.button.PrimaryCTAButton
import com.policyboss.policybosspro.ui.components.datePicker.AppDatePickerDialog
import com.policyboss.policybosspro.ui.components.datePicker.ClickableDateField
import com.policyboss.policybosspro.ui.components.dialog.AppWarningPopup
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import com.policyboss.policybosspro.ui.components.dropDown.GenericM3Dropdown
import com.policyboss.policybosspro.ui.components.radio.AppRadioButtonOption
import com.policyboss.policybosspro.ui.theme.AppColors
import com.policyboss.policybosspro.ui.theme.titleLargeBold

@Composable
fun BikeFormScreen(
    uiState: BikeUiState,
    onAction: (BikeAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var activeBottomSheet by remember { mutableStateOf(BikeBottomSheet.NONE) }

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
                                onAction(BikeAction.OnCancelEditFromResults)
                            }
                            onAction(BikeAction.OnCancelVehicleLookup)
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isEditingFromResults) "Policy Information" else uiState.headerTitle,
                        style = MaterialTheme.typography.titleLargeBold,
                        color = AppColors.TextPrimary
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
                    onClick = { onAction(BikeAction.OnGetQuotesClick) },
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
            if (uiState.showVahanBanner && uiState.vahanData.isNotBlank()) {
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
                val isEditable = !uiState.isContinueWithBikeNumber || uiState.customerName.isBlank()
                OutlinedTextField(
                    value = uiState.customerName,
                    onValueChange = { onAction(BikeAction.OnCustomerNameChange(it)) },
                    readOnly = !isEditable,
                    enabled = isEditable,
                    placeholder = {
                        Text(
                            text = if (uiState.isNewBike) "Enter Full Name" else "Enter full name",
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
                    Text(text = it, color = AppColors.ErrorRed, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp))
                }
            }

            // 1b. Conditional Enter Pincode (New Bike OD (1 Yr) + TP (5 Yr) only)
            AnimatedVisibility(
                visible = uiState.shouldShowPincode,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter Pincode",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                    OutlinedTextField(
                        value = uiState.pincode,
                        onValueChange = { onAction(BikeAction.OnPincodeChange(it)) },
                        placeholder = {
                            Text(
                                text = "Enter Pincode",
                                color = AppColors.TextPlaceholder,
                                fontSize = 14.sp
                            )
                        },
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = AppColors.TextPrimary
                        ),
                        singleLine = true,
                        isError = uiState.pincodeError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.PrimaryBlue,
                            unfocusedBorderColor = AppColors.BorderSecondary,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                    uiState.pincodeError?.let {
                        Text(
                            text = it,
                            color = AppColors.ErrorRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            // 2. Bike Details Selector
            BikeDetailsField(
                value = uiState.formattedBikeDetails,
                enabled = !uiState.isEditingFromResults,
                onClick = { onAction(BikeAction.OpenBikeDetailsSheet) }
            )

            // 3. Ownership (Bike is registered on: Individual | Company)
            RegisteredOnRadioGroup(
                selectedOwnership = uiState.ownershipType,
                onOwnershipSelected = { onAction(BikeAction.OnOwnershipSelected(it)) }
            )

            // 4. Preferred Policy Type
            if (uiState.isNewBike) {
                NewBikePolicyTypeRadioGroup(
                    selectedPolicyType = uiState.policyType,
                    onPolicyTypeSelected = { onAction(BikeAction.OnPolicyTypeSelected(it.displayName)) }
                )
            } else {
                PolicyTypeChipsSection(
                    options = uiState.policyTypeOptions,
                    selectedPolicyType = uiState.selectedPolicyType,
                    onPolicyTypeSelected = { onAction(BikeAction.OnPolicyTypeSelected(it)) }
                )
            }

            // 5. Conditional Policy / Expiry / Insurer / TP Insurer / Claim / NCB Section
            if (uiState.isNewBike) {
                AnimatedVisibility(
                    visible = uiState.shouldShowTpInsurer,
                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
                ) {
                    ClickableSelectorField(
                        label = "Policy TP Insurer",
                        value = uiState.selectedTpInsurer?.label ?: "",
                        placeholder = "Select Insurer",
                        onClick = {
                            onAction(BikeAction.OnInsurerSheetOpened)
                            activeBottomSheet = BikeBottomSheet.TP_INSURER
                        }
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = uiState.shouldShowExistingPolicyCard || uiState.shouldShowTpInsurer,
                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(180))
                ) {
                    ExistingPolicySection(
                        hasExistingPolicy = uiState.hasExistingPolicy,
                        onExistingPolicyToggle = { onAction(BikeAction.OnExistingPolicyToggle(it)) },
                        questionLabel = "Do You Have Existing Policy?",
                        shouldShowExpiryDate = uiState.shouldShowExpiryDate,
                        policyExpiryDate = uiState.policyExpiryDate,
                        onExpiryDateClick = { onAction(BikeAction.OnOpenDatePicker(DatePickerType.POLICY_EXPIRY)) },
                        shouldShowPreviousInsurer = uiState.shouldShowPreviousInsurer,
                        selectedInsurer = uiState.selectedInsurer,
                        insurerOptions = uiState.insurerOptions,
                        onInsurerSelected = { onAction(BikeAction.OnInsurerSelected(it)) },
                        onInsurerClick = {
                            onAction(BikeAction.OnInsurerSheetOpened)
                            activeBottomSheet = BikeBottomSheet.INSURER
                        },
                        shouldShowTpInsurer = uiState.shouldShowTpInsurer,
                        selectedTpInsurer = uiState.selectedTpInsurer,
                        tpInsurerOptions = uiState.tpInsurerOptions,
                        onTpInsurerSelected = { onAction(BikeAction.OnTpInsurerSelected(it)) },
                        onTpInsurerClick = {
                            onAction(BikeAction.OnInsurerSheetOpened)
                            activeBottomSheet = BikeBottomSheet.TP_INSURER
                        },
                        shouldShowCard = uiState.shouldShowExistingPolicyCard || uiState.shouldShowTpInsurer,
                        shouldShowClaimAndNcb = uiState.shouldShowClaimAndNcb,
                        claimAndNcbContent = {
                            ClaimAndNcbSection(
                                hasClaim = uiState.hasClaim,
                                onClaimToggle = { onAction(BikeAction.OnClaimToggle(it)) },
                                selectedNcb = uiState.selectedNcb,
                                ncbOptions = uiState.ncbOptions,
                                onNcbSelected = { onAction(BikeAction.OnNcbSelected(it)) },
                                onNcbClick = { activeBottomSheet = BikeBottomSheet.NCB }
                            )
                        }
                    )
                }
            }

            // 6. Bike Registration Card (RTO bottom sheet + Dates)
            TitledBorderCard(
                title = "Bike Registration",
                modifier = Modifier.fillMaxWidth()
            ) {
                ClickableSelectorField(
                    label = "Registered on",
                    value = uiState.selectedRtoItem?.displayText
                        ?: uiState.rtoSearchQuery.ifEmpty { uiState.selectedRto?.label.orEmpty() },
                    placeholder = if (uiState.isNewBike) "Place of Registration" else "Select registration details",
                    enabled = true,
                    isError = !uiState.rtoError.isNullOrBlank(),
                    errorMessage = uiState.rtoError,
                    onClick = {
                        onAction(BikeAction.OnRtoSheetOpened)
                        activeBottomSheet = BikeBottomSheet.RTO
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                ClickableDateField(
                    label = "Registration date",
                    value = uiState.registrationDate,
                    placeholder = "Select Date",
                    contentDescription = "Select Registration Date",
                    enabled = !uiState.isContinueWithBikeNumber,
                    onClick = {
                        if (!uiState.isContinueWithBikeNumber) {
                            onAction(BikeAction.OnOpenDatePicker(DatePickerType.REGISTRATION))
                        }
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Manufacturing date",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GenericM3Dropdown(
                            label = "",
                            items = uiState.manufacturingMonths.map { DropdownOption(it, it) },
                            selectedItem = DropdownOption(uiState.manufacturingMonth, uiState.manufacturingMonth),
                            onItemSelected = {
                                if (!uiState.isContinueWithBikeNumber) {
                                    onAction(BikeAction.UpdateManufacturingMonth(it.value))
                                }
                            },
                            enabled = !uiState.isContinueWithBikeNumber,
                            modifier = Modifier.weight(1f)
                        )
                        GenericM3Dropdown(
                            label = "",
                            items = uiState.manufacturingYears.map { DropdownOption(it, it) },
                            selectedItem = DropdownOption(uiState.manufacturingYear, uiState.manufacturingYear),
                            onItemSelected = {
                                if (!uiState.isContinueWithBikeNumber) {
                                    onAction(BikeAction.UpdateManufacturingYear(it.value))
                                }
                            },
                            enabled = !uiState.isContinueWithBikeNumber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7. Consent Checkbox
            ConsentCheckboxSection(
                consentGiven = uiState.consentGiven,
                onConsentChange = { onAction(BikeAction.OnConsentChange(it)) },
                onNoticeClick = { onAction(BikeAction.OnNoticeForConsentClick) }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Searchable Bottom Sheets
    when (activeBottomSheet) {
        BikeBottomSheet.NONE -> Unit

        BikeBottomSheet.RTO -> {
            val rtoSheetItems = remember(uiState.rtoList) {
                uiState.rtoList.map { DropdownOption(it.vehicleCityId.toString(), it.displayText) }
            }
            val prefill = if (uiState.selectedRtoItem == null && uiState.rtoSearchQuery.isNotBlank()) {
                uiState.rtoSearchQuery
            } else {
                ""
            }
            AppSearchableBottomSheet(
                title = "Registration details",
                searchPlaceholder = "Search RTO code or city...",
                items = rtoSheetItems,
                selectedItem = uiState.selectedRto,
                showSearch = true,
                initialSearchQuery = prefill,
                onItemSelected = { opt ->
                    val matched = uiState.rtoList.firstOrNull { it.vehicleCityId.toString() == opt.value }
                    if (matched != null) {
                        onAction(BikeAction.OnRtoItemSelected(matched))
                    } else {
                        onAction(BikeAction.OnRtoSelected(opt))
                    }
                },
                onDismiss = { activeBottomSheet = BikeBottomSheet.NONE }
            )
        }

        BikeBottomSheet.INSURER -> {
            AppSearchableBottomSheet(
                title = "Select insurer",
                searchPlaceholder = "Search insurer...",
                items = uiState.insurerOptions,
                selectedItem = uiState.selectedInsurer,
                showSearch = true,
                onItemSelected = { onAction(BikeAction.OnInsurerSelected(it)) },
                onDismiss = { activeBottomSheet = BikeBottomSheet.NONE }
            )
        }

        BikeBottomSheet.TP_INSURER -> {
            AppSearchableBottomSheet(
                title = "Select Policy TP Insurer",
                searchPlaceholder = "Search TP insurer...",
                items = uiState.tpInsurerOptions,
                selectedItem = uiState.selectedTpInsurer,
                showSearch = true,
                onItemSelected = { onAction(BikeAction.OnTpInsurerSelected(it)) },
                onDismiss = { activeBottomSheet = BikeBottomSheet.NONE }
            )
        }

        BikeBottomSheet.NCB -> {
            AppSearchableBottomSheet(
                title = "Select NCB",
                items = uiState.ncbOptions,
                selectedItem = uiState.selectedNcb,
                showSearch = false,
                onItemSelected = { onAction(BikeAction.OnNcbSelected(it)) },
                onDismiss = { activeBottomSheet = BikeBottomSheet.NONE }
            )
        }
    }

    if (uiState.isBikeDetailsSheetOpen) {
        BikeDetailsBottomSheet(uiState = uiState, onAction = onAction)
    }

    if (uiState.activeDatePicker != null) {
        AppDatePickerDialog(
            onDismiss = { onAction(BikeAction.OnDismissDatePicker) },
            onDateSelected = { onAction(BikeAction.OnDateSelected(it)) }
        )
    }

    if (uiState.showSaodAlertDialog) {
        AlertDialog(
            onDismissRequest = { onAction(BikeAction.OnDismissSaodAlert) },
            containerColor = Color.White,
            title = {
                Text(
                    text = BikeInsuranceData.SAOD_ALERT_TITLE,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = BikeInsuranceData.SAOD_ALERT_MESSAGE,
                    fontSize = 14.sp,
                    color = AppColors.TextSecondary,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { onAction(BikeAction.OnDismissSaodAlert) }) {
                    Text(text = "OK", color = AppColors.PrimaryBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    uiState.validationAlert?.let { alert ->
        key(alert) {
            AppWarningPopup(
                title = alert.title,
                message = alert.message,
                confirmLabel = "OK",
                onDismiss = { onAction(BikeAction.OnDismissValidationAlert) }
            )
        }
    }
}

@Composable
private fun NewBikePolicyTypeRadioGroup(
    selectedPolicyType: BikePolicyType,
    onPolicyTypeSelected: (BikePolicyType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Select your preferred policy",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextPrimary
        )

        // Single-row compact layout: TP (5 Yr) | OD (1 Yr) | OD (1 Yr) + TP (5 Yr)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                BikePolicyType.NEW_TP_5YR,
                BikePolicyType.NEW_OD_1YR,
                BikePolicyType.NEW_COMPREHENSIVE_1_5
            ).forEach { policyType ->
                AppRadioButtonOption(
                    selected = selectedPolicyType == policyType,
                    onClick = { onPolicyTypeSelected(policyType) },
                    size = 16.dp,
                    borderWidth = 1.5.dp,
                    spacing = 4.dp
                ) {
                    Text(
                        text = policyType.displayName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BikeDetailsField(
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Bike Details",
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
            border = BorderStroke(1.dp, if (enabled) AppColors.BorderSecondary else Color(0xFFE2E8F0))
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
                            contentDescription = "Edit bike details",
                            tint = AppColors.PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_down),
                            contentDescription = "Select bike details",
                            tint = AppColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
