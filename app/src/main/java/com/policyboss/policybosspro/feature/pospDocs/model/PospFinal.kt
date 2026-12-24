package com.policyboss.policybosspro.feature.pospDocs.model

import androidx.compose.runtime.Immutable

/** The last step after KYC: read the agreement, then confirm with an OTP, then submit. */
enum class PospFinalPhase { TERMS, OTP, DONE }

@Immutable
data class PospFinalState(
    val phase: PospFinalPhase = PospFinalPhase.TERMS,
    /** Ticked the "I have read and agree" box on the agreement. */
    val consent: Boolean = false,
    /** Shown on the OTP screen; the code goes to this number. */
    val mobile: String = "",
    val otp: String = "",
    val otpError: String? = null,
    val resendMessage: String? = null,
    val resendSeconds: Int = 0,
    val isLoading: Boolean = false,
    val isResending: Boolean = false,
    val notice: PospNotice? = null,
)
