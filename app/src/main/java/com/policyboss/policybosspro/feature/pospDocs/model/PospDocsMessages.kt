package com.policyboss.policybosspro.feature.pospDocs.model

import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult

/** Texts of the POSP documents flow that depend on what the server or the phone answered. */
object PospDocsMessages {

    const val CANNOT_OPEN_FILE = "We couldn't open this file. Choose another one."
    const val NOMINEE_FIRST = "Please add the nominee details first."
    const val CODE_SENT_AGAIN = "We've sent the code again."

    val PHOTO_NOT_VERIFIED = PospNotice(
        title = "We couldn't verify your photo",
        message = "It's uploaded, but your face may not be clear. Tap Self Photo to take another one.",
        isError = false,
    )

    val PAN_NOT_READ = PospNotice(
        title = "We couldn't read your PAN card",
        message = "Enter your PAN details, or retake the image.",
        isError = false,
    )

    /** Shown under the PAN. Never says whose account it is. */
    const val PAN_ALREADY_REGISTERED =
        "This PAN is already registered with another account. Check the number or contact support."

    val PAN_NOT_VERIFIED = PospNotice(
        title = "PAN verification failed",
        message = "We couldn't verify this PAN. Check the number and try again.",
    )

    val CHEQUE_NOT_READ = PospNotice(
        title = "We couldn't read your cheque",
        message = "Type your account number and IFSC below, or retake the image.",
        isError = false,
    )

    /** The account is not checked or saved yet, so this names the next button. */
    val CHEQUE_READ = PospNotice(
        title = "We've read your cheque",
        message = "Check these details with your cheque, then tap Fetch account details.",
        isError = false,
    )

    val ACCOUNT_NOT_VERIFIED = PospNotice(
        title = "Account verification failed",
        message = "We couldn't verify this account. Check the account number and IFSC, then try again.",
    )

    val BANK_NOT_FOUND = PospNotice(
        title = "Add your bank details",
        message = "Your account is verified, but we couldn't find the bank. Type its name and branch.",
        isError = false,
    )

    val EMAIL_NOT_SAVED = PospNotice(
        title = "We couldn't save your email",
        message = "Your code was correct, so you don't need a new one. Please try again.",
    )

    /** For a rejected document; [remark] is the reviewer's own reason. */
    fun sendAgain(remark: String?) = PospNotice(
        title = "Please upload this again",
        message = remark ?: "Our team couldn't approve the last one.",
    )

    /** For anything but [PospResult.Success]. */
    fun notice(result: PospResult<*>): PospNotice = when (result) {
        is PospResult.Failed -> notice(result.error)
        is PospResult.Rejected -> PospNotice("Something went wrong", rejection(result.reason))
        is PospResult.Success -> error("A success needs no notice")
    }

    private fun notice(error: AppError) = PospNotice(error.title ?: "Something went wrong", error.message)

    fun rejection(reason: PospRejection): String = when (reason) {
        PospRejection.FILE_EMPTY -> "This file is empty. Choose another one."
        PospRejection.FILE_TOO_LARGE -> "This file is too large. Use one under 2 MB."
        PospRejection.NOT_READABLE -> "We couldn't read this document. Use a clearer photo."
        PospRejection.PAN_ALREADY_REGISTERED -> "This PAN is already registered."
        PospRejection.NOT_VERIFIED -> "We couldn't verify these details. Check them and try again."
        PospRejection.NOT_REMOVED -> "We couldn't remove this document. Please try again."
        PospRejection.BANK_NOT_FOUND -> "We couldn't find this bank. Check the IFSC."
        PospRejection.PINCODE_NOT_FOUND -> "We couldn't find this pincode."
        PospRejection.OTP_NOT_SENT -> "We couldn't send the code. Please try again."
        PospRejection.OTP_INCORRECT -> "That code isn't right. Check it and try again."
        PospRejection.NOT_SAVED -> "We couldn't save this. Please try again."
        PospRejection.DOC_LOG_MISSING ->
            "This account isn't set up for POSP document upload yet. Please complete POSP registration, or contact support."
        PospRejection.TRAINING_NOT_STARTED -> "We couldn't start your training. Contact support."
        PospRejection.TRAINING_NOT_AVAILABLE -> "We couldn't load the training. Please try again, or contact support."
        PospRejection.EXAM_NOT_AVAILABLE -> "We couldn't load the exam questions. Please try again, or contact support."
        PospRejection.CERTIFICATE_NOT_READY -> "Your certificate isn't ready yet. Please try again later."
        PospRejection.POSP_NOT_FOUND -> "We couldn't find your POSP details. Please try again later, or contact support."
        PospRejection.NOT_SIGNED_IN -> "We couldn't find your account details. Log in again."
    }
}
