package com.policyboss.policybosspro.feature.pospPayment.data

import com.policyboss.policybosspro.core.repository.posp.text
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** The rules of the website's payment page (www.policyboss.com/razorpay), in its order. */
internal object PospPaymentMapper {

    /** [user] is `data` of get_posp_user_status, or `POSP_USER`. */
    fun status(user: JsonElement?): PospPaymentStatus {
        if (user !is JsonObject || "Payment_Status" !in user) return PospPaymentStatus.UNKNOWN
        val type = user.text("POSP_Sources")
        val source = user.text("Sources")
        val plan = user.text("Payment_Subscription_Mode")
        return when {
            user.text("Payment_Status") == "Success" -> PospPaymentStatus.PAID
            plan.isEmpty() && (type == "TESTUSER" || type == "TPOS" && source in CHOOSES_PLAN) -> PospPaymentStatus.PLAN_NEEDED
            // The training page waives 31; the payment page forgets it and would still ask for money
            plan == "Pay-As-You-Sell" || type == "NPOS" || source == "31" -> PospPaymentStatus.WAIVED
            // "Pending", "Cancel" and the page's own "Cancle": not paid
            else -> PospPaymentStatus.DUE
        }
    }

    private val CHOOSES_PLAN = setOf("40", "41", "44")
}
