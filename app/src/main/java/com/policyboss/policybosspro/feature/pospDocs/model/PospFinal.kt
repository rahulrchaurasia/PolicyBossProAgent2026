package com.policyboss.policybosspro.feature.pospDocs.model

import androidx.compose.runtime.Immutable

/**
 * The last steps after KYC: training started, then read the agreement, confirm with an OTP, submit.
 * TRAINING is skipped when it has already started. The agreement says when it did, so it comes first.
 */
enum class PospFinalPhase { CHECKING, TRAINING, TERMS, OTP, DONE }

@Immutable
data class PospFinalState(
    val phase: PospFinalPhase = PospFinalPhase.CHECKING,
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
