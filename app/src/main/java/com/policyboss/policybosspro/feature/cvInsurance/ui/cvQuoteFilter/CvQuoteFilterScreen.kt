package com.policyboss.policybosspro.feature.cvInsurance.ui.cvQuoteFilter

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
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component.FilterBottomCtaBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component.FilterTopBar
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.component.SetIdvFilterSection
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvFilterCategory
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterData
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvUiState
import com.policyboss.policybosspro.feature.cvInsurance.model.onlyOffered
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.ObserveAsEvents
import com.policyboss.policybosspro.ui.components.checkbox.AppCheckboxOption
import com.policyboss.policybosspro.ui.components.radio.AppRadioButtonOption
import com.policyboss.policybosspro.ui.theme.AppColors

/**
 * 1:1 visual mirror of `BikeQuoteFilterScreen.kt` with left category rail (`Set IDV` | `Add-ons` |
 * `Additional Cover` | `Discounts`), exact 7 CV add-ons (`Tyre Cover`), 15 CV additional covers,
 * and live CV Discounts (`Anti Theft Device`, `Other Use`, `Own Premises`, `Voluntary Excess`).
 */
@Composable
fun CvQuoteFilterRoute(
    viewModel: CvViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        viewModel.onAction(CvAction.DiscardDraftFilter)
        onBack()
    }

    ObserveAsEvents(flow = viewModel.uiEvent) { event ->
        when (event) {
            CvUiEvent.NavigateBackFromFilter -> onBack()
            is CvUiEvent.ShowSnackbar -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            else -> Unit
        }
    }

    CvQuoteFilterScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onCloseClick = {
            viewModel.onAction(CvAction.DiscardDraftFilter)
            onBack()
        },
        onApplyClick = { viewModel.onAction(CvAction.ApplyDraftFilter) }
    )
}

@Composable
fun CvQuoteFilterScreen(
    uiState: CvUiState,
    onAction: (CvAction) -> Unit,
    onCloseClick: () -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCategory = uiState.coerceFilterCategory(uiState.draftFilterCategory)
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
                CvFilterCategoryRail(
                    selectedCategory = activeCategory,
                    categories = uiState.availableFilterCategories,
                    onCategorySelected = { onAction(CvAction.FilterCategorySelected(it)) }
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
                    CvFilterCategory.SET_IDV -> {
                        SetIdvFilterSection(
                            selectedIdv = draft.selectedIdv,
                            minIdv = draft.minIdv,
                            maxIdv = draft.maxIdv,
                            onIdvChange = {
                                onAction(
                                    CvAction.DraftFilterUpdated(
                                        draft.copy(selectedIdv = it, isIdvExplicitlyChanged = true)
                                    )
                                )
                            }
                        )
                    }

                    CvFilterCategory.ADD_ONS -> {
                        CvAddOnsFilterContent(
                            selectedAddOnIds = draft.selectedAddOnIds,
                            onToggleAddOn = { id ->
                                val next = if (id in draft.selectedAddOnIds) draft.selectedAddOnIds - id else draft.selectedAddOnIds + id
                                onAction(CvAction.DraftFilterUpdated(draft.copy(selectedAddOnIds = next)))
                            },
                            onToggleSelectAll = { selectAll ->
                                val next = if (selectAll) CvQuoteFilterData.addOnItems.map { it.id }.toSet() else emptySet()
                                onAction(CvAction.DraftFilterUpdated(draft.copy(selectedAddOnIds = next)))
                            }
                        )
                    }

                    CvFilterCategory.ADDITIONAL_COVER -> {
                        CvAdditionalCoverContent(
                            uiState = uiState,
                            draft = draft,
                            isSingleCategory = !uiState.showFilterCategoryRail,
                            onAction = onAction
                        )
                    }

                    CvFilterCategory.DISCOUNTS -> {
                        CvDiscountsContent(
                            draft = draft,
                            showOtherUse = uiState.coverVisibility.otherUse,
                            onAction = onAction
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

        val draftCount = draft.onlyOffered(uiState.coverVisibility).activeFilterCount(isTpOnly = uiState.isTpOnlyFilter, isCompany = uiState.isCompany)
        val isApplyEnabled = uiState.isTpOnlyFilter || draft.isAccessoriesValid
        FilterBottomCtaBar(
            activeFilterCount = draftCount,
            onApplyClick = { if (isApplyEnabled) onApplyClick() },
            onResetClick = { onAction(CvAction.ResetCurrentFilterCategory) },
            isApplyEnabled = isApplyEnabled
        )
    }
}

@Composable
private fun CvFilterCategoryRail(
    selectedCategory: CvFilterCategory,
    categories: List<CvFilterCategory>,
    onCategorySelected: (CvFilterCategory) -> Unit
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
private fun CvAddOnsFilterContent(
    selectedAddOnIds: Set<String>,
    onToggleAddOn: (String) -> Unit,
    onToggleSelectAll: (Boolean) -> Unit
) {
    val allSelected = selectedAddOnIds.size == CvQuoteFilterData.addOnItems.size
    Text(text = "Addons", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppColors.Slate900)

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
        Text(text = "Select All Addons", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
    }

    CvQuoteFilterData.addOnItems.forEach { addOn ->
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
                Column(modifier = Modifier.padding(start = 6.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = addOn.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary)
                    Text(text = addOn.description, fontSize = 12.sp, color = AppColors.TextSecondary, lineHeight = 16.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CvAdditionalCoverContent(
    uiState: CvUiState,
    draft: CvQuoteFilterState,
    isSingleCategory: Boolean,
    onAction: (CvAction) -> Unit
) {
    val focusManager = LocalFocusManager.current
    Text(
        text = "Additional Covers",
        fontSize = if (isSingleCategory) 18.sp else 16.sp,
        fontWeight = FontWeight.Bold,
        color = AppColors.Slate900
    )

    val visible = uiState.coverVisibility
    CvQuoteFilterData.additionalCoverItems.filter {
        it.id != CvQuoteFilterData.COVER_MUDGUARD || visible.mudguard
    }.forEach { cover ->
        val disabled = uiState.isCompany && cover.id == CvQuoteFilterData.COVER_OWNER_DRIVER_PA
        val checked = !disabled && (cover.id in draft.selectedLiabilityCoverIds)
        AppCheckboxOption(
            checked = checked,
            label = cover.title,
            enabled = !disabled,
            onCheckedChange = {
                val next = if (cover.id in draft.selectedLiabilityCoverIds) {
                    draft.selectedLiabilityCoverIds - cover.id
                } else {
                    draft.selectedLiabilityCoverIds + cover.id
                }
                onAction(CvAction.DraftFilterUpdated(draft.copy(selectedLiabilityCoverIds = next)))
            }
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

    if (visible.cleanerLl) {
        CvYesNoRadioGroup("Legal Liability to Paid Cleaner:", draft.cleanerLl) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(cleanerLl = it)))
        }
    }
    if (visible.geographicalAreaExt) {
        CvYesNoRadioGroup("Geographical Area Extended:", draft.geographicalAreaExt) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(geographicalAreaExt = it)))
        }
    }
    if (visible.additionalTowing) {
        CvYesNoRadioGroup("Additional Towing:", draft.additionalTowing) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(additionalTowing = it)))
        }
    }
    if (visible.fibreGlassTankFitted) {
        CvYesNoRadioGroup("Fibre Glass Fuel Tank Fitted:", draft.fibreGlassTankFitted) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(fibreGlassTankFitted = it)))
        }
    }
    CvYesNoRadioGroup("IMT 23:", draft.imt23) {
        onAction(CvAction.DraftFilterUpdated(draft.copy(imt23 = it)))
    }
    if (visible.empPa) {
        CvYesNoRadioGroup("Personal Accident Cover For Employee:", draft.empPa) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(empPa = it)))
        }
    }
    if (visible.coolieLl) {
        CvYesNoRadioGroup("Legal Liability to Paid Coolie:", draft.coolieLl) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(coolieLl = it)))
        }
    }
    if (visible.conductorLl) {
        CvYesNoRadioGroup("Legal Liability to Conductor:", draft.conductorLl) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(conductorLl = it)))
        }
    }
    if (visible.fairPayingPassenger) {
        CvYesNoRadioGroup("Fare Paying Passenger:", draft.fairPayingPassenger) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(fairPayingPassenger = it)))
        }
    }
    if (visible.nonFairPayingPassenger) {
        CvYesNoRadioGroup("Non Fare Paying Passenger:", draft.nonFairPayingPassenger) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(nonFairPayingPassenger = it)))
        }
    }

    HorizontalDivider(color = Color(0xFFE2E8F0))

    Text(text = "Un-Named Passenger Cover :", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CvQuoteFilterData.unnamedPassengerPaOptions.forEach { opt ->
            val selected = draft.selectedUnnamedPassengerPa == opt
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onAction(CvAction.DraftFilterUpdated(draft.copy(selectedUnnamedPassengerPa = opt))) },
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

    if (!uiState.isTpOnlyFilter) {
        HorizontalDivider(color = Color(0xFFE2E8F0))
        Text(text = "Accessories Cover", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
        CvAccessoryAmountField(
            label = "Electrical Accessories (Min: 10,000 To Max: 50,000)",
            value = draft.electricalAccessoriesAmount,
            isError = !draft.isElectricalValid,
            errorText = "Enter 0 or an amount between ₹10,000 and ₹50,000",
            onValueChange = { onAction(CvAction.DraftFilterUpdated(draft.copy(electricalAccessoriesAmount = it.filter(Char::isDigit)))) },
            onDone = { focusManager.clearFocus() }
        )
        CvAccessoryAmountField(
            label = "Non-Electrical Accessories (Min: 10,000 To Max: 50,000)",
            value = draft.nonElectricalAccessoriesAmount,
            isError = !draft.isNonElectricalValid,
            errorText = "Enter 0 or an amount between ₹10,000 and ₹50,000",
            onValueChange = { onAction(CvAction.DraftFilterUpdated(draft.copy(nonElectricalAccessoriesAmount = it.filter(Char::isDigit)))) },
            onDone = { focusManager.clearFocus() }
        )
    }
}

@Composable
private fun CvDiscountsContent(
    draft: CvQuoteFilterState,
    showOtherUse: Boolean,
    onAction: (CvAction) -> Unit
) {
    Text(text = "Discounts", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppColors.Slate900)

    CvYesNoRadioGroup("Anti Theft Device:", draft.antiTheftDevice) {
        onAction(CvAction.DraftFilterUpdated(draft.copy(antiTheftDevice = it)))
    }
    if (showOtherUse) {
        CvYesNoRadioGroup("Other Use:", draft.otherUse) {
            onAction(CvAction.DraftFilterUpdated(draft.copy(otherUse = it)))
        }
    }
    CvYesNoRadioGroup("Own Premises:", draft.ownPremises) {
        onAction(CvAction.DraftFilterUpdated(draft.copy(ownPremises = it)))
    }

    HorizontalDivider(color = Color(0xFFE2E8F0))

    Text(text = "Voluntary Excess:", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CvQuoteFilterData.voluntaryExcessOptions.forEach { option ->
            AppRadioButtonOption(
                selected = draft.voluntaryExcess == option,
                label = if (option == "No") "No Voluntary Excess" else option,
                onClick = { onAction(CvAction.DraftFilterUpdated(draft.copy(voluntaryExcess = option))) }
            )
        }
    }
}

@Composable
private fun CvYesNoRadioGroup(
    label: String,
    value: Boolean,
    onValueChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = AppColors.TextPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            AppRadioButtonOption(selected = value, label = "Yes", onClick = { onValueChange(true) })
            AppRadioButtonOption(selected = !value, label = "No", onClick = { onValueChange(false) })
        }
    }
}

@Composable
private fun CvAccessoryAmountField(
    label: String,
    value: String,
    isError: Boolean,
    errorText: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = AppColors.TextSecondary)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(AppColors.PrimaryBlue),
            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppColors.TextPrimary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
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
            Text(text = errorText, fontSize = 11.5.sp, color = AppColors.ErrorRed)
        }
    }
}
