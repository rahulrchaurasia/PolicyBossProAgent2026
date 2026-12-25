package com.policyboss.policybosspro.feature.carInsurance.model

import com.policyboss.policybosspro.ui.components.dialog.PopupContentAlign

/**
 * Every confirm popup on the car quote screens, with all of its texts, in one place.
 * Add new popups (IDV change, add-on change, CPA change ...) here only; the UI
 * (AppConfirmPopup) has no hard-coded strings, and NewCarViewModel.onConfirmQuotePopup
 * decides what each one does.
 */
sealed class QuotePopup(
    val title: String?,
    val message: String,
    val confirmLabel: String,
    /** Optional drawable shown above the title. */
    val iconRes: Int? = null,
    val contentAlign: PopupContentAlign = PopupContentAlign.Center
) {
    /** Results screen: a different variant was picked; quotes are re-fetched only on confirm. */
    data object RecalculateVariant : QuotePopup(
        title = "Variant changed",
        message = "You have changed the vehicle variant. Please confirm if you want to re-calculate quotes.",
        confirmLabel = "Re-calculate"
    )

    /**
     * Results screen: agent switched the CPA toggle to Zextra Switch from another option.
     * Zextra is applied (and quotes refreshed if needed) only on confirm; the default Zextra
     * selection on screen entry never shows this.
     */
    data object ZextraBundleConsent : QuotePopup(
        title = "Bundle Information",
        message = "I hereby confirm that I am voluntarily opting for the bundled product (CPA + RSA) and acknowledge that the Company is acting solely as a facilitator, offering this bundle as a value-added service for the benefit of its customers. I understand that all underlying services and benefits associated with this product will be provided directly by the respective product providers.",
        confirmLabel = "Confirm",
        contentAlign = PopupContentAlign.Start
    ), CpaConsent {
        override val option get() = CpaCoverageOption.ZEXTRA_SWITCH
    }

    /** Results screen: agent switched the CPA toggle to No CPA; applied only on confirm. */
    data object NoCpaConsent : QuotePopup(
        title = "Bundle Information",
        message = "By not choosing PA, you agree to either already having a PA cover of 15 Lakhs, or not a valid driving license.",
        confirmLabel = "Confirm",
        contentAlign = PopupContentAlign.Start
    ), CpaConsent {
        override val option get() = CpaCoverageOption.NO_CPA
    }

    /** Home: before the form for a car without its number opens; the form opens only on confirm. */
    data object WithoutCarNumberNotice : QuotePopup(
        title = "Please Note,",
        message = "Without vehicle number you will only allow to view quotes.",
        confirmLabel = "Continue"
    )

    /** A CPA toggle change that waits for the agent's consent; Confirm applies [option]. */
    sealed interface CpaConsent {
        val option: CpaCoverageOption
    }

    companion object {
        /** Consent popup to show before applying [option] from a toggle tap; null = apply directly. */
        fun cpaConsentFor(option: CpaCoverageOption): QuotePopup? = when (option) {
            CpaCoverageOption.ZEXTRA_SWITCH -> ZextraBundleConsent
            CpaCoverageOption.NO_CPA -> NoCpaConsent
            CpaCoverageOption.INSURER_CPA -> null
        }
    }
}
