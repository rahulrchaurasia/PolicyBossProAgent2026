package com.policyboss.policybosspro.feature.bikeInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.model.CarBrandModelItem
import com.policyboss.policybosspro.feature.carInsurance.model.CarDetailsStep
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption

sealed interface BikeAction {
    // Vehicle Lookup Recovery
    data object OnRetryVehicleLookup : BikeAction
    data object OnCancelVehicleLookup : BikeAction
    data object OnContinueWithoutVehicleInfo : BikeAction

    // Catalogue Retry
    data object OnRetryModelList : BikeAction
    data object OnRetryFuelVariants : BikeAction
    data object OnRetryQuoteVariants : BikeAction
    data object OnInsurerSheetOpened : BikeAction

    // Customer & RTO
    data class OnCustomerNameChange(val name: String) : BikeAction
    data class OnPincodeChange(val pincode: String) : BikeAction
    data class OnRtoSelected(val option: DropdownOption<String>) : BikeAction
    data class OnRtoItemSelected(val item: RtoItem) : BikeAction
    data object OnRtoSheetOpened : BikeAction

    // Ownership & Policy Type
    data class OnOwnershipSelected(val type: OwnershipType) : BikeAction
    data class OnPolicyTypeSelected(val displayName: String) : BikeAction

    // Existing Policy & Insurers
    data class OnExistingPolicyToggle(val hasExisting: Boolean) : BikeAction
    data class OnInsurerSelected(val option: DropdownOption<String>) : BikeAction
    data class OnTpInsurerSelected(val option: DropdownOption<String>) : BikeAction

    // Bike Details Bottom Sheet
    data object OpenBikeDetailsSheet : BikeAction
    data object DismissBikeDetailsSheet : BikeAction
    data class OnSheetStepClick(val step: CarDetailsStep) : BikeAction
    data object OnSheetBackClick : BikeAction
    data class OnDraftBrandModelSelected(val item: CarBrandModelItem) : BikeAction
    data class OnDraftFuelSelected(val fuel: String) : BikeAction
    data class OnDraftVariantSelected(val item: CarVariantItem) : BikeAction
    data class OnSheetSearchQueryChange(val query: String) : BikeAction

    // Dates, Claims & NCB
    data class OnOpenDatePicker(val type: DatePickerType) : BikeAction
    data class OnDateSelected(val dateString: String) : BikeAction
    data object OnDismissDatePicker : BikeAction
    data class UpdateManufacturingMonth(val month: String) : BikeAction
    data class UpdateManufacturingYear(val year: String) : BikeAction
    data class OnClaimToggle(val hasClaim: Boolean) : BikeAction
    data class OnNcbSelected(val option: DropdownOption<String>) : BikeAction

    // Consent & Submission
    data class OnConsentChange(val given: Boolean) : BikeAction
    data object OnNoticeForConsentClick : BikeAction
    data object OnGetQuotesClick : BikeAction
    data object OnRetryQuoteFetch : BikeAction
    data object OnCancelQuoteLoading : BikeAction
    data object OnQuoteNavigationHandled : BikeAction
    data object OnDismissValidationAlert : BikeAction
    data object OnLeaveQuoteResults : BikeAction
    data object OnEditFromResultsClick : BikeAction
    data object OnCancelEditFromResults : BikeAction

    // Results Screen Actions
    data class OnSelectCpaOption(val option: BikeCpaOption) : BikeAction
    data object OnOpenRemoveZextraSheet : BikeAction
    data object OnDismissRemoveZextraSheet : BikeAction
    data object OnConfirmZextraOptOut : BikeAction
    data class OnConfirmRemoveZextraBundle(val option: BikeCpaOption) : BikeAction
    data object OnConfirmQuotePopup : BikeAction
    data object OnDismissQuotePopup : BikeAction
    data class OnSelectSortOrder(val sortOrder: BikeQuoteSortOrder) : BikeAction
    data class OnShowSortSheet(val show: Boolean) : BikeAction
    data class OnRequestBuyNow(val quote: BikeQuote) : BikeAction
    data object OnDismissBuyNow : BikeAction
    data class OnShowFeedbackDialog(val show: Boolean) : BikeAction
    data class OnFeedbackRatingChange(val rating: Int) : BikeAction
    data class OnFeedbackTextChange(val text: String) : BikeAction
    data object OnSubmitFeedback : BikeAction
    data object OnConsumeQuotesUpdatedNotice : BikeAction
    data class OnToggleCompareQuote(val quoteId: String) : BikeAction
    data object OnClearCompareSelection : BikeAction
    data class OnOpenPolicyDetail(val quoteId: String) : BikeAction
    data object OnRetryQuoteRefresh : BikeAction
    data class OnControlHeaderClick(val title: String) : BikeAction
    data object OnDismissControlInfo : BikeAction

    // Variant Switching on Results Screen
    data class OnPickQuoteVariant(val item: CarVariantItem) : BikeAction
    data object OnConfirmQuoteVariantChange : BikeAction
    data object OnDismissQuoteVariantConfirm : BikeAction

    // Filter Screen Actions
    data class OpenFilterScreen(val category: BikeFilterCategory) : BikeAction
    data class OnSelectFilterCategory(val category: BikeFilterCategory) : BikeAction
    data class OnUpdateDraftIdv(val idv: Float) : BikeAction
    data class OnToggleDraftAddOn(val addOnId: String) : BikeAction
    data class OnToggleSelectAllAddOns(val selectAll: Boolean) : BikeAction
    data class OnToggleDraftLiabilityCover(val coverId: String) : BikeAction
    data class OnSelectDraftOccupantPaCover(val option: String) : BikeAction
    data class OnUpdateDraftElectricalAccessories(val amount: String) : BikeAction
    data class OnUpdateDraftNonElectricalAccessories(val amount: String) : BikeAction
    data class OnUpdateDraftAntiTheft(val enabled: Boolean) : BikeAction
    data class OnSelectDraftVoluntaryExcess(val option: String) : BikeAction
    data object DiscardDraftFilter : BikeAction
    data object ResetCurrentFilterCategory : BikeAction
    data object ApplyFilter : BikeAction
}
