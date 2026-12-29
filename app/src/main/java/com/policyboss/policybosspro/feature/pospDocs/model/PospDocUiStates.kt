package com.policyboss.policybosspro.feature.pospDocs.model

import androidx.compose.runtime.Immutable

/** Every field that can show its own error. */
enum class PospField {
    EMAIL,
    PHOTO,
    QUALIFICATION, EDUCATION_FILE,
    PAN_FILE, PAN_NUMBER, PAN_NAME, PAN_DOB,
    PROOF_TYPE, PROOF_FRONT, PROOF_BACK, ADDRESS_1, ADDRESS_2, ADDRESS_3, PINCODE, CITY, STATE,
    CHEQUE, ACCOUNT_NUMBER, IFSC, BANK_NAME, BANK_BRANCH,
    NOMINEE_RELATION, NOMINEE_NAME, NOMINEE_DOB,
    MARITAL_STATUS, SALES_EXPERIENCE, GST, GST_NUMBER, GST_FILE, CONSENT,
}

typealias PospErrors = Map<PospField, String>

/** A failure or notice about the whole step, shown as a banner. */
@Immutable
data class PospNotice(val title: String, val message: String, val isError: Boolean = true)

/** How far a card or cheque has got. "Valid" shows only for [VERIFIED]. */
enum class PospVerifyStage { NOT_READ, READ, VERIFIED }

// File uris are Strings so the states stay plain Kotlin (testable, easy to save).
// Dates are dd/MM/yyyy, as shown to the user.

/** Shown only when no email is saved for the user. */
@Immutable
data class PospEmailState(
    val email: String = "",
    val mobile: String = "",
    /** True once the code was sent: the OTP part shows. */
    val isOtpSent: Boolean = false,
    /** True once the code was right but saving the email failed: only the save is repeated. */
    val isVerified: Boolean = false,
    val otp: String = "",
    val otpError: String? = null,
    val resendMessage: String? = null,
    val resendSeconds: Int = 0,
    val isLoading: Boolean = false,
    val isResending: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
)

@Immutable
data class PospSelfPhotoState(
    val photoUri: String? = null,
    val isLoading: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
    /** An already-uploaded file's URL (manage mode); "" when none. */
    val docUrl: String = "",
    /** [docUrl] as the screen shows it, always the latest upload. */
    val previewUrl: String = "",
)

@Immutable
data class PospEducationState(
    val fileUri: String? = null,
    val qualification: PospQualification? = null,
    val isLoading: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
    /** An already-uploaded file's URL (manage mode); "" when none. */
    val docUrl: String = "",
    /** [docUrl] as the screen shows it, always the latest upload. */
    val previewUrl: String = "",
    /** The document is on the server, so nothing here can change until it is removed. */
    val isSaved: Boolean = false,
)

@Immutable
data class PospPanState(
    val fileUri: String? = null,
    val pan: String = "",
    val name: String = "",
    val dob: String = "",
    /** True when the value came from verification, so it is not editable. */
    val isNameFromApi: Boolean = false,
    val isDobFromApi: Boolean = false,
    val stage: PospVerifyStage = PospVerifyStage.NOT_READ,
    val isLoading: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
    /** The card couldn't be read or verified; show the manual PAN + DOB sheet, as on the website. */
    val showManualEntry: Boolean = false,
    val manualTitle: String = "",
    /** Shown inside the sheet, which covers [notice]. */
    val manualNotice: PospNotice? = null,
    /** An already-uploaded file's URL (manage mode); "" when none. */
    val docUrl: String = "",
    /** [docUrl] as the screen shows it, always the latest upload. */
    val previewUrl: String = "",
    /** The document is on the server, so nothing here can change until it is removed. */
    val isSaved: Boolean = false,
) {
    /** A changed number is no longer verified, and the details fetched for the old one go. */
    fun withPan(value: String): PospPanState =
        if (value == pan) this
        else PospPanState(
            fileUri = fileUri,
            pan = value,
            stage = if (stage == PospVerifyStage.VERIFIED) PospVerifyStage.READ else stage,
        )

    /** A new or removed image starts the step again. */
    fun withFile(uri: String?): PospPanState = PospPanState(fileUri = uri)
}

@Immutable
data class PospAddressState(
    val proof: PospAddressProof? = null,
    val frontUri: String? = null,
    val backUri: String? = null,
    val line1: String = "",
    val line2: String = "",
    val line3: String = "",
    val pincode: String = "",
    /** Cities the pincode returned; the user picks when there are several. */
    val cityOptions: List<String> = emptyList(),
    val city: String = "",
    val state: String = "",
    val isPincodeLoading: Boolean = false,
    val isLoading: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
    /** An already-uploaded proof's URL (manage mode); "" when none. The back is only for a Voter ID. */
    val docUrl: String = "",
    val backDocUrl: String = "",
    /** The same files as the screen shows them, always the latest upload. */
    val previewUrl: String = "",
    val backPreviewUrl: String = "",
    /** The address and its proof are on the server, so nothing here can change until the proof is removed. */
    val isSaved: Boolean = false,
) {
    /** Only Voter ID has a back side, so any other proof drops it. */
    fun withProof(value: PospAddressProof): PospAddressState = copy(
        proof = value,
        backUri = if (value.needsBackSide) backUri else null,
        errors = errors - setOf(PospField.PROOF_TYPE, PospField.PROOF_BACK),
    )

    /** City and state belong to the pincode, so they go when it changes. */
    fun withPincode(value: String): PospAddressState =
        if (value == pincode) this
        else copy(
            pincode = value,
            cityOptions = emptyList(),
            city = "",
            state = "",
            errors = errors - setOf(PospField.PINCODE, PospField.CITY, PospField.STATE),
        )

    /** The proof is gone from the server; the address stays, to be corrected or sent again. */
    fun withoutProof(): PospAddressState = PospAddressState(
        line1 = line1, line2 = line2, line3 = line3, pincode = pincode, city = city, state = state,
    )

    /** Asked before the proof is removed: says exactly what goes, and whether the address stays. */
    val removeMessage: String
        get() {
            val files = if (backDocUrl.isNotBlank()) "Both sides of your ${proof?.label ?: "address proof"} will be removed."
            else "Your uploaded address proof will be removed."
            // The server didn't send the address, so there is nothing to keep
            val next = if (line1.isBlank()) "You'll need to enter your address and upload a proof again before you can submit."
            else "Your address will stay. You'll need to choose and upload a proof again before you can submit."
            return "$files $next"
        }

    /** Submit stays off until the files the chosen proof needs are there. */
    val hasRequiredFiles: Boolean
        get() = proof != null && frontUri != null && (!proof.needsBackSide || backUri != null)
}

@Immutable
data class PospBankState(
    val fileUri: String? = null,
    val accountNumber: String = "",
    val ifsc: String = "",
    val bankName: String = "",
    val branch: String = "",
    /** True when the IFSC lookup found the bank, so name and branch are not editable. */
    val isBankFromApi: Boolean = false,
    val stage: PospVerifyStage = PospVerifyStage.NOT_READ,
    val isLoading: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
    /** An already-uploaded file's URL (manage mode); "" when none. */
    val docUrl: String = "",
    /** [docUrl] as the screen shows it, always the latest upload. */
    val previewUrl: String = "",
    /** The document is on the server, so nothing here can change until it is removed. */
    val isSaved: Boolean = false,
) {
    fun withAccountNumber(value: String): PospBankState =
        if (value == accountNumber) this else unverified().copy(accountNumber = value)

    fun withIfsc(value: String): PospBankState =
        if (value == ifsc) this else unverified().copy(ifsc = value)

    fun withFile(uri: String?): PospBankState = PospBankState(fileUri = uri)

    private fun unverified() = copy(
        bankName = "",
        branch = "",
        isBankFromApi = false,
        stage = if (stage == PospVerifyStage.VERIFIED) PospVerifyStage.READ else stage,
        errors = emptyMap(),
        notice = null,
    )
}

@Immutable
data class PospNomineeState(
    val relation: PospNomineeRelation? = null,
    val name: String = "",
    val dob: String = "",
    /** The POSP's own date of birth, used only to bound the nominee's birthdate picker. */
    val userDob: String = "",
    val errors: PospErrors = emptyMap(),
) {
    val needsDetails: Boolean get() = relation != null && relation != PospNomineeRelation.SELF

    /** As on the website, another relation means another person: name and date are cleared. */
    fun withRelation(value: PospNomineeRelation): PospNomineeState =
        if (value == relation) this else PospNomineeState(relation = value, userDob = userDob)
}

@Immutable
data class PospOtherDetailsState(
    val maritalStatus: PospMaritalStatus? = null,
    val hasSalesExperience: Boolean? = null,
    /** False for PARTNERPOS users, who are not asked about GST. */
    val isGstAsked: Boolean = true,
    val isGstRegistered: Boolean? = null,
    val gstNumber: String = "",
    val gstFileUri: String? = null,
    val hasConsent: Boolean = false,
    val isLoading: Boolean = false,
    val errors: PospErrors = emptyMap(),
    val notice: PospNotice? = null,
    /** The GST certificate on the server, "" when none. */
    val docUrl: String = "",
    val previewUrl: String = "",
) {
    val needsGstDetails: Boolean get() = isGstAsked && isGstRegistered == true

    fun withGst(registered: Boolean): PospOtherDetailsState = copy(
        isGstRegistered = registered,
        gstNumber = if (registered) gstNumber else "",
        gstFileUri = if (registered) gstFileUri else null,
        errors = errors - setOf(PospField.GST, PospField.GST_NUMBER, PospField.GST_FILE),
    )
}
