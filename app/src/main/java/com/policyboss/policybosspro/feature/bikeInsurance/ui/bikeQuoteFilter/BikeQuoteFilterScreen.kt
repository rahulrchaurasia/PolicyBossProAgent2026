package com.policyboss.policybosspro.feature.bikeInsurance.ui.bikeQuoteFilter

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeFilterCategory
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterState
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiEvent
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component.FilterBottomCtaBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component.FilterTopBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component.SetIdvFilterSection
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.checkbox.AppCheckboxOption
import com.policyboss.policybosspro.ui.components.radio.AppRadioButtonOption
import com.policyboss.policybosspro.ui.theme.AppColors

@Composable
fun BikeQuoteFilterRoute(
    viewModel: BikeViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.onAction(BikeAction.DiscardDraftFilter)
        onNavigateBack()
    }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        if (event is BikeUiEvent.ShowSnackbar) {
            Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
        }
    }

    BikeQuoteFilterScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onCloseClick = {
            viewModel.onAction(BikeAction.DiscardDraftFilter)
            onNavigateBack()
        },
        onApplyClick = {
            if (!uiState.draftQuoteFilter.isAccessoriesValid) {
                viewModel.onAction(BikeAction.ApplyFilter)
            } else {
                viewModel.onAction(BikeAction.ApplyFilter)
                onNavigateBack()
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BikeQuoteFilterScreen(
    uiState: BikeUiState,
    onAction: (BikeAction) -> Unit,
    onCloseClick: () -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCategory = uiState.coerceFilterCategory(uiState.selectedFilterCategory)
    val draft = uiState.draftQuoteFilter

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .imePadding()
    ) {
        FilterTopBar(title = "Filters", onCloseClick = onCloseClick)

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.showFilterCategoryRail) {
                BikeFilterCategoryRail(
                    selectedCategory = activeCategory,
                    categories = uiState.availableFilterCategories,
                    onCategorySelected = { onAction(BikeAction.OnSelectFilterCategory(it)) }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color.White)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (uiState.showFilterCategoryRail) 14.dp else 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeCategory) {
                    BikeFilterCategory.SET_IDV -> {
                        SetIdvFilterSection(
                            selectedIdv = draft.selectedIdv,
                            minIdv = draft.minIdv,
                            maxIdv = draft.maxIdv,
                            onIdvChange = { onAction(BikeAction.OnUpdateDraftIdv(it)) }
                        )
                    }

                    BikeFilterCategory.ADD_ONS -> {
                        BikeAddOnsFilterContent(
                            selectedAddOnIds = draft.selectedAddOnIds,
                            onToggleAddOn = { onAction(BikeAction.OnToggleDraftAddOn(it)) },
                            onToggleSelectAll = { onAction(BikeAction.OnToggleSelectAllAddOns(it)) }
                        )
                    }

                    BikeFilterCategory.ADDITIONAL_COVER -> {
                        BikeAdditionalCoverContent(
                            uiState = uiState,
                            draft = draft,
                            isSingleCategory = !uiState.showFilterCategoryRail,
                            onAction = onAction
                        )
                    }

                    BikeFilterCategory.DISCOUNTS -> {
                        BikeDiscountsContent(
                            draft = draft,
                            onAction = onAction
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

        val draftCount = draft.activeFilterCount(
            isTpOnly = uiState.isTpOnlyFilter,
            isOdOnly = uiState.isOdOnlyFilter,
            isCompany = uiState.isCompany
        )
        val isApplyEnabled = uiState.isTpOnlyFilter || draft.isAccessoriesValid
        FilterBottomCtaBar(
            activeFilterCount = draftCount,
            onApplyClick = { if (isApplyEnabled) onApplyClick() },
            onResetClick = { onAction(BikeAction.ResetCurrentFilterCategory) },
            isApplyEnabled = isApplyEnabled
        )
    }
}

@Composable
private fun BikeFilterCategoryRail(
    selectedCategory: BikeFilterCategory,
    categories: List<BikeFilterCategory>,
    onCategorySelected: (BikeFilterCategory) -> Unit
) {
    Column(
        modifier = Modifier
            .width(128.dp)
            .fillMaxHeight()
            .background(Color(0xFFF0F7FF))
    ) {
        categories.forEach { category ->
            val isSelected = category == selectedCategory
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .clickable { onCategorySelected(category) }
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = category.displayName,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) AppColors.TextPrimary else AppColors.TextSecondary,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun BikeAddOnsFilterContent(
    selectedAddOnIds: Set<String>,
    onToggleAddOn: (String) -> Unit,
    onToggleSelectAll: (Boolean) -> Unit
) {
    val allSelected = selectedAddOnIds.size == BikeQuoteFilterData.addOnItems.size
    Text(
        text = "Addons",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.Slate900
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
            .clickable { onToggleSelectAll(!allSelected) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = allSelected,
            onCheckedChange = { onToggleSelectAll(it) },
            colors = CheckboxDefaults.colors(checkedColor = AppColors.PrimaryBlue)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Select All Addons",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.TextPrimary
        )
    }

    BikeQuoteFilterData.addOnItems.forEach { addOn ->
        val checked = addOn.id in selectedAddOnIds
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggleAddOn(addOn.id) },
            shape = RoundedCornerShape(12.dp),
            color = if (checked) AppColors.PrimaryBlue.copy(alpha = 0.06f) else Color.White,
            border = BorderStroke(1.dp, if (checked) AppColors.PrimaryBlue else Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleAddOn(addOn.id) },
                    colors = CheckboxDefaults.colors(checkedColor = AppColors.PrimaryBlue)
                )
                Column(
                    modifier = Modifier.padding(start = 6.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = addOn.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = addOn.description,
                        fontSize = 12.sp,
                        color = AppColors.TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BikeAdditionalCoverContent(
    uiState: BikeUiState,
    draft: BikeQuoteFilterState,
    isSingleCategory: Boolean,
    onAction: (BikeAction) -> Unit
) {
    val focusManager = LocalFocusManager.current
    Text(
        text = "Additional Cover",
        fontSize = if (isSingleCategory) 18.sp else 16.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.Slate900
    )

    if (!uiState.isOdOnlyFilter) {
        Text(
            text = "Liability Covers",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )

        BikeQuoteFilterData.additionalCoverItems.forEach { cover ->
            val disabled = uiState.isCompany && cover.id == BikeQuoteFilterData.COVER_OWNER_DRIVER_PA
            val checked = !disabled && (cover.id in draft.selectedLiabilityCoverIds)
            AppCheckboxOption(
                checked = checked,
                label = cover.title,
                enabled = !disabled,
                onCheckedChange = { onAction(BikeAction.OnToggleDraftLiabilityCover(cover.id)) }
            )
            if (disabled) {
                Text(
                    text = "Not applicable for Company ownership",
                    fontSize = 11.5.sp,
                    color = AppColors.TextSecondary,
                    modifier = Modifier.padding(start = 34.dp)
                )
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0))

        Text(
            text = "PA Cover for Occupants",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BikeQuoteFilterData.occupantPaOptions.forEach { opt ->
                val selected = draft.selectedOccupantPaCover == opt
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onAction(BikeAction.OnSelectDraftOccupantPaCover(opt)) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) AppColors.PrimaryBlue.copy(alpha = 0.08f) else Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, if (selected) AppColors.PrimaryBlue else Color(0xFFE2E8F0))
                ) {
                    Text(
                        text = opt,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) AppColors.PrimaryBlue else AppColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (!uiState.isTpOnlyFilter) {
        if (!uiState.isOdOnlyFilter) HorizontalDivider(color = Color(0xFFE2E8F0))

        Text(
            text = "Accessories Cover",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.TextPrimary
        )

        BikeAccessoryAmountField(
            label = "Electrical Accessories Value (₹)",
            value = draft.electricalAccessoriesAmount,
            isError = !draft.isElectricalValid,
            errorText = "Enter 0 or an amount between ₹5,000 and ₹50,000",
            onValueChange = { onAction(BikeAction.OnUpdateDraftElectricalAccessories(it)) },
            onDone = { focusManager.clearFocus() }
        )

        BikeAccessoryAmountField(
            label = "Non Electrical Accessories Value (₹)",
            value = draft.nonElectricalAccessoriesAmount,
            isError = !draft.isNonElectricalValid,
            errorText = "Enter 0 or an amount between ₹5,000 and ₹50,000",
            onValueChange = { onAction(BikeAction.OnUpdateDraftNonElectricalAccessories(it)) },
            onDone = { focusManager.clearFocus() }
        )
    }
}

@Composable
private fun BikeDiscountsContent(
    draft: BikeQuoteFilterState,
    onAction: (BikeAction) -> Unit
) {
    Text(
        text = "Discounts",
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.Slate900
    )

    Text(
        text = "Is your bike fitted with ARAI approved anti-theft device?",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = AppColors.TextPrimary
    )
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        AppRadioButtonOption(
            selected = draft.antiTheftDevice,
            label = "Yes",
            onClick = { onAction(BikeAction.OnUpdateDraftAntiTheft(true)) }
        )
        AppRadioButtonOption(
            selected = !draft.antiTheftDevice,
            label = "No",
            onClick = { onAction(BikeAction.OnUpdateDraftAntiTheft(false)) }
        )
    }

    HorizontalDivider(color = Color(0xFFE2E8F0))

    Text(
        text = "Voluntary Excess",
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.TextPrimary
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BikeQuoteFilterData.voluntaryExcessOptions.forEach { option ->
            AppRadioButtonOption(
                selected = draft.voluntaryExcess == option,
                label = if (option == "No") "No Voluntary Excess" else "₹$option",
                onClick = { onAction(BikeAction.OnSelectDraftVoluntaryExcess(option)) }
            )
        }
    }
}

@Composable
private fun BikeAccessoryAmountField(
    label: String,
    value: String,
    isError: Boolean,
    errorText: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = AppColors.TextSecondary
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(AppColors.PrimaryBlue),
            textStyle = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, if (isError) AppColors.ErrorRed else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    innerTextField()
                }
            }
        )
        if (isError) {
            Text(
                text = errorText,
                fontSize = 11.5.sp,
                color = AppColors.ErrorRed
            )
        }
    }
}
