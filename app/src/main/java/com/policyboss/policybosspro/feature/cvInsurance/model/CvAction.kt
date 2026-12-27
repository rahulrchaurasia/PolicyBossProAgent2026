package com.policyboss.policybosspro.feature.cvInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption

sealed interface CvAction {
    data class Initialize(val entryMode: CvEntryMode, val cvNumber: String?) : CvAction
    data object RetryVehicleLookup : CvAction
    data object CancelVehicleLookup : CvAction
    /** Lookup failed: open the empty "without number" renewal form. */
    data object ContinueWithoutVehicleInfo : CvAction

    // Form actions
    data class CustomerNameChanged(val value: String) : CvAction
    data class OwnershipChanged(val ownership: OwnershipType) : CvAction
    data class PolicyTypeChanged(val policyType: CvPolicyType) : CvAction
    data class VehicleClassSelected(val vehicleClass: String) : CvAction
    data object RetryMakeModelClass : CvAction
    data object OnRtoSheetOpened : CvAction
    data class RtoSelected(val rto: RtoItem) : CvAction
    data object OnInsurerSheetOpened : CvAction
    data class PreviousInsurerSelected(val option: DropdownOption<String>) : CvAction
    data class HasExistingPolicyChanged(val value: Boolean) : CvAction
    data class ClaimStatusChanged(val hasClaim: Boolean) : CvAction
    data class NcbSelected(val option: DropdownOption<String>) : CvAction
    data class ConsentChanged(val accepted: Boolean) : CvAction
    data object OnNoticeForConsentClick : CvAction
    data class OnOpenDatePicker(val type: DatePickerType) : CvAction
    data object OnDismissDatePicker : CvAction
    data class OnDateSelected(val dateString: String) : CvAction
    data class ManufacturingMonthChanged(val value: String) : CvAction
    data class ManufacturingYearChanged(val value: String) : CvAction
    /** Value of the externally fitted CNG / LPG kit. */
    data class OnExternalKitValueChange(val value: String) : CvAction
    data object SubmitForm : CvAction

    // 3-step CV Details bottom sheet
    data object OpenCvDetailsSheet : CvAction
    data object DismissCvDetailsSheet : CvAction
    data class OnSheetStepClick(val step: CvDetailsStep) : CvAction
    data object OnSheetBackClick : CvAction
    data class OnSheetSearchQueryChange(val query: String) : CvAction
    data class OnDraftMakeModelSelected(val item: CvMakeModelItem) : CvAction
    data class OnDraftFuelSelected(val fuel: String) : CvAction
    data class OnDraftVariantSelected(val variant: CvVariant) : CvAction
    data object RetryFuelVariants : CvAction

    // Navigation & Loading lifecycle
    data object OnOpenEditFromResults : CvAction
    data object OnCancelEditFromResults : CvAction
    data object OnCancelQuoteLoading : CvAction
    data object OnQuoteNavigationHandled : CvAction
    data object OnLeaveQuoteResults : CvAction
    data object RetryQuoteInitiation : CvAction
    data object RetryQuoteRefresh : CvAction

    // Quotes controls
    data class OnShowSortSheet(val show: Boolean) : CvAction
    data class SortOrderSelected(val order: CvQuoteSortOrder) : CvAction
    data class OnShowFeedbackDialog(val show: Boolean) : CvAction
    data class OnFeedbackRatingChange(val rating: Int) : CvAction
    data class OnFeedbackTextChange(val text: String) : CvAction
    data object OnSubmitFeedback : CvAction
    data class OnControlHeaderClick(val titleAndMessage: String) : CvAction
    data object OnDismissControlInfo : CvAction
    data object OnDismissValidationAlert : CvAction
    data object OnConsumeQuotesUpdatedNotice : CvAction

    // CPA controls (Insurer CPA / No CPA — NO Zextra on CV)
    data class CpaOptionSelected(val option: CvCpaOption) : CvAction
    data object OnConfirmNoCpaConsent : CvAction
    data object OnDismissNoCpaConsent : CvAction

    // Quotes variant picker
    data object OnOpenQuoteVariantSheet : CvAction
    data object OnRetryQuoteVariants : CvAction
    data class OnPickQuoteVariant(val variant: CvVariant) : CvAction
    data object OnConfirmQuoteVariantChange : CvAction
    data object OnDismissQuoteVariantConfirm : CvAction

    // Filter controls
    data class OpenFilterScreen(val category: CvFilterCategory) : CvAction
    data class FilterCategorySelected(val category: CvFilterCategory) : CvAction
    data class DraftFilterUpdated(val filter: CvQuoteFilterState) : CvAction
    data object ResetCurrentFilterCategory : CvAction
    data object DiscardDraftFilter : CvAction
    data object ApplyDraftFilter : CvAction

    // Compare, Buy Now & Policy Details
    data class ToggleCompareQuote(val quoteId: String) : CvAction
    data object ClearCompareSelection : CvAction
    data class SelectQuoteForDetail(val quote: CvQuote) : CvAction
    data class OnRequestBuyNow(val quote: CvQuote) : CvAction
    data object OnDismissBuyNow : CvAction
}
