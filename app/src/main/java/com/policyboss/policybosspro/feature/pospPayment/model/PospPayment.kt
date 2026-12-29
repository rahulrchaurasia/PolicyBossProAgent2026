package com.policyboss.policybosspro.feature.pospPayment.model

import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice

enum class PospPaymentStatus {
    DUE,
    PAID,

    /** This user has nothing to pay. */
    WAIVED,

    /** The user has to choose a plan on the website before paying. */
    PLAN_NEEDED,

    /** The server has not told. Never treated as due or paid. */
    UNKNOWN,
}

/** The onboarding payment, as the server knows it. [paymentId] is "" until it is paid. */
data class PospPayment(
    val status: PospPaymentStatus,
    val name: String = "",
    val ssId: String = "",
    val paymentId: String = "",
)

/** The website's pages for the payment. The app itself never handles card, UPI or bank details. */
object PospPaymentPage {
    fun url(ssId: String) = "https://www.policyboss.com/razorpay/?ss_id=$ssId&source=POSP_ONBOARD"

    const val PLAN_URL = "https://www.policyboss.com/posp-training-dashboard"
}

enum class PospPaymentPhase { LOADING, READY, CHECKING, PAID, NOT_CONFIRMED, WAIVED, PLAN_NEEDED, LOAD_FAILED }

data class PospPaymentState(
    val phase: PospPaymentPhase = PospPaymentPhase.LOADING,
    val payment: PospPayment? = null,
    /** The status is asked once more before the payment page opens. */
    val isOpening: Boolean = false,
    val notice: PospNotice? = null,
    val isPayAgainDialogShown: Boolean = false,
)

sealed interface PospPaymentAction {
    data object OnBackClick : PospPaymentAction
    data object OnPrimaryClick : PospPaymentAction
    data object OnPayAgainClick : PospPaymentAction
    data object OnPayAgainConfirm : PospPaymentAction
    data object OnPayAgainDismiss : PospPaymentAction

    /** The screen is in front: at first, and after coming back from the browser. */
    data object OnScreenShown : PospPaymentAction

    data object OnPaymentPageOpened : PospPaymentAction

    /** The phone has no browser. */
    data object OnPageNotOpened : PospPaymentAction
}

sealed interface PospPaymentEvent {
    data object Close : PospPaymentEvent
    data class OpenPaymentPage(val url: String) : PospPaymentEvent
    data class OpenPlanPage(val url: String) : PospPaymentEvent
}
