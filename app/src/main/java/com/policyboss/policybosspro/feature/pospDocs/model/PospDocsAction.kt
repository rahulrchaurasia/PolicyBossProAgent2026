package com.policyboss.policybosspro.feature.pospDocs.model

/** What the user can do on the POSP document screens. */
sealed interface PospDocsAction {
    data object OnBackClick : PospDocsAction
    data object OnPreviousClick : PospDocsAction

    /** The blue button; what it does depends on the step (take photo, fetch, submit). */
    data object OnPrimaryClick : PospDocsAction

    data class OnStepClick(val step: PospDocStep) : PospDocsAction
    data object OnRetryClick : PospDocsAction

    /** Opens the file picker for one upload box. */
    data class OnPickFileClick(val field: PospField) : PospDocsAction

    data class OnTextChange(val field: PospField, val value: String) : PospDocsAction
    data class OnDateSelected(val field: PospField, val value: String) : PospDocsAction

    /** PAN manual-entry sheet (shown when the card can't be read or verified). */
    data object OnManualPanSubmit : PospDocsAction
    data object OnDismissPanFailure : PospDocsAction

    /** OK on the "PAN already exists" popup. */
    data object OnDismissDuplicatePan : PospDocsAction

    /** Manage an already-uploaded document on its step screen. Each step handler knows its own step. */
    data object OnDownloadDocClick : PospDocsAction
    data object OnRemoveDocClick : PospDocsAction

    data class OnQualificationSelected(val value: PospQualification) : PospDocsAction
    data class OnAddressProofSelected(val value: PospAddressProof) : PospDocsAction
    data class OnCitySelected(val value: String) : PospDocsAction
    data class OnNomineeRelationSelected(val value: PospNomineeRelation) : PospDocsAction
    data class OnMaritalStatusSelected(val value: PospMaritalStatus) : PospDocsAction
    data class OnSalesExperienceSelected(val value: Boolean) : PospDocsAction
    data class OnGstSelected(val value: Boolean) : PospDocsAction
    data class OnConsentChange(val value: Boolean) : PospDocsAction

    data class OnOtpChange(val otp: String) : PospDocsAction
    data object OnResendOtpClick : PospDocsAction

    data object OnProceedToKycClick : PospDocsAction
}
