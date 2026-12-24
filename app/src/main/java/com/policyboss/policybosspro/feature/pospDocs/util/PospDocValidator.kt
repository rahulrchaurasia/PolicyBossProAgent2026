package com.policyboss.policybosspro.feature.pospDocs.util

import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressState
import com.policyboss.policybosspro.feature.pospDocs.model.PospBankState
import com.policyboss.policybosspro.feature.pospDocs.model.PospEducationState
import com.policyboss.policybosspro.feature.pospDocs.model.PospErrors
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeRelation
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeState
import com.policyboss.policybosspro.feature.pospDocs.model.PospOtherDetailsState
import com.policyboss.policybosspro.feature.pospDocs.model.PospPanState
import com.policyboss.policybosspro.ui.components.datePicker.DateConstraint
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** The website's rules for the POSP documents form. Each check returns the error, or null when fine. */
object PospDocValidator {

    const val MAX_FILE_BYTES = 2L * 1024 * 1024
    const val MIN_AGE_YEARS = 18L
    const val PARENT_CHILD_GAP_YEARS = 15L
    const val MAX_NOMINEE_NAME = 75
    const val MIN_ADDRESS_LINE = 3
    const val MAX_ADDRESS_LINE = 50
    // Indian bank account numbers run 9–18 digits across banks; adjust if the backend allows wider.
    const val MIN_ACCOUNT_DIGITS = 9
    const val MAX_ACCOUNT_DIGITS = 18

    // 4th letter P = an individual's PAN
    private val PAN = Regex("^[A-Z]{3}P[A-Z][0-9]{4}[A-Z]$")
    private val IFSC = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val ACCOUNT = Regex("^[0-9]{$MIN_ACCOUNT_DIGITS,$MAX_ACCOUNT_DIGITS}$")
    private val PINCODE = Regex("^[1-9][0-9]{5}$")
    private val GST = Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]$")
    // Letters, digits, space and the punctuation common in Indian addresses.
    private val ADDRESS = Regex("^[0-9A-Za-z .,:()/#&'-]+$")
    private val DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

    fun parseDate(value: String): LocalDate? = runCatching { LocalDate.parse(value.trim(), DATE) }.getOrNull()

    fun fileSize(bytes: Long): String? = when {
        bytes <= 0L -> "This file is empty. Choose another one."
        bytes > MAX_FILE_BYTES -> "This file is too large. Use one under 2 MB."
        else -> null
    }

    fun pan(value: String): String? =
        if (PAN.matches(value)) null else "Enter a valid personal PAN."

    fun adultDob(value: String, today: LocalDate = LocalDate.now()): String? {
        val date = parseDate(value) ?: return "Select your date of birth."
        return if (date.plusYears(MIN_AGE_YEARS).isAfter(today)) "You must be 18 or older." else null
    }

    /** Digits only, ignoring spaces/hyphens the user may type (e.g. "1234 5678 9012"). */
    fun accountNumber(value: String): String? {
        val digits = value.filterNot { it.isWhitespace() || it == '-' }
        return if (ACCOUNT.matches(digits) && digits.any { it != '0' }) null
        else "Enter a valid account number ($MIN_ACCOUNT_DIGITS–$MAX_ACCOUNT_DIGITS digits)."
    }

    fun ifsc(value: String): String? =
        if (IFSC.matches(value.trim().uppercase())) null else "Enter a valid 11-character IFSC."

    /** 6-digit Indian PIN; tolerates a space the user may type (e.g. "400 001"). */
    fun pincode(value: String): String? {
        val digits = value.filterNot { it.isWhitespace() }
        return if (PINCODE.matches(digits)) null else "Enter a valid 6-digit pincode."
    }

    fun gstNumber(value: String): String? =
        if (GST.matches(value.trim().uppercase())) null else "Enter a valid 15-character GST number."

    fun addressLine(value: String, required: Boolean): String? {
        // Trim the ends and collapse runs of inner whitespace to a single space.
        val text = value.trim().replace(Regex("\\s+"), " ")
        return when {
            text.isEmpty() -> if (required) "Enter your address." else null
            text.length !in MIN_ADDRESS_LINE..MAX_ADDRESS_LINE -> "Use $MIN_ADDRESS_LINE to $MAX_ADDRESS_LINE characters."
            text.contains("XXX", ignoreCase = true) -> "Enter your full address."
            !ADDRESS.matches(text) -> "Use only letters, numbers and . , : ( ) / - # & '"
            else -> null
        }
    }

    /** Every nominee must be an adult, so a user under 33 can't have a child (15 years younger) as nominee. */
    fun nomineeRelation(
        relation: PospNomineeRelation?,
        userDob: String,
        today: LocalDate = LocalDate.now(),
    ): String? {
        if (relation == null) return "Select your relation to the nominee."
        val user = parseDate(userDob) ?: return null
        val hasNoAdultChild = relation.isChild && user.plusYears(PARENT_CHILD_GAP_YEARS).isAfter(latestAdultDob(today))
        return "Your child must be at least 18 to be your nominee. Choose another relation.".takeIf { hasNoAdultChild }
    }

    fun nomineeDob(
        value: String,
        relation: PospNomineeRelation,
        userDob: String,
        today: LocalDate = LocalDate.now(),
    ): String? {
        val nominee = parseDate(value) ?: return "Select the nominee's date of birth."
        if (nominee.isAfter(today)) return "The date of birth can't be in the future."
        if (nominee.isAfter(latestAdultDob(today))) return "The nominee must be at least 18 years old."
        // Without the user's own date there is nothing more to compare with (same as the website)
        val user = parseDate(userDob) ?: return null
        val tooClose = when {
            relation.isParent -> nominee.plusYears(PARENT_CHILD_GAP_YEARS).isAfter(user)
            relation.isChild -> user.plusYears(PARENT_CHILD_GAP_YEARS).isAfter(nominee)
            else -> false
        }
        return if (tooClose) "Check this date. There must be at least 15 years between parent and child." else null
    }

    /**
     * Calendar limits for the nominee's birthdate, so an invalid date can't be picked in the
     * first place. Kept in step with [nomineeDob]: always 18 or older, and for a parent or child also
     * 15 years apart from the user, when the user's own date is known.
     */
    fun nomineeDobConstraint(
        relation: PospNomineeRelation?,
        userDob: String,
        today: LocalDate = LocalDate.now(),
    ): DateConstraint {
        val latestAdult = latestAdultDob(today)
        val user = parseDate(userDob)
        var earliest = (user ?: today).minusYears(100)
        var latest = latestAdult
        if (user != null && relation?.isParent == true) {
            latest = minOf(latestAdult, user.minusYears(PARENT_CHILD_GAP_YEARS))
        }
        if (user != null && relation?.isChild == true) {
            // No date fits a user under 33; nomineeRelation() says so
            user.plusYears(PARENT_CHILD_GAP_YEARS).takeIf { !it.isAfter(latestAdult) }?.let { earliest = it }
        }
        return DateConstraint.Between(earliest.utcMillis(), latest.utcMillis())
    }

    /** Someone born on this day turns 18 today. */
    private fun latestAdultDob(today: LocalDate): LocalDate = today.minusYears(MIN_AGE_YEARS)

    private fun LocalDate.utcMillis(): Long =
        atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    // ---- whole steps -------------------------------------------------------------------------

    fun education(state: PospEducationState): PospErrors = errorsOf(
        PospField.EDUCATION_FILE to requiredFile(state.fileUri, "Upload your education certificate."),
        PospField.QUALIFICATION to ("Select your qualification.".takeIf { state.qualification == null }),
    )

    fun panDetails(state: PospPanState): PospErrors = errorsOf(
        PospField.PAN_FILE to requiredFile(state.fileUri, "Upload your PAN card.", state.docUrl),
        PospField.PAN_NUMBER to pan(state.pan),
        PospField.PAN_NAME to ("Enter the name on your PAN.".takeIf { state.name.isBlank() }),
        PospField.PAN_DOB to adultDob(state.dob),
    )

    /** Manual submit after verification failed: PAN + DOB only, as the website asks (name is not collected). */
    fun panManual(state: PospPanState): PospErrors = errorsOf(
        PospField.PAN_FILE to requiredFile(state.fileUri, "Upload your PAN card.", state.docUrl),
        PospField.PAN_NUMBER to pan(state.pan),
        PospField.PAN_DOB to adultDob(state.dob),
    )

    fun address(state: PospAddressState): PospErrors = errorsOf(
        PospField.PROOF_TYPE to ("Select an address proof.".takeIf { state.proof == null }),
        PospField.PROOF_FRONT to requiredFile(state.frontUri, "Upload your address proof.")
            .takeIf { state.proof != null },
        PospField.PROOF_BACK to requiredFile(state.backUri, "Please upload the back side of your Voter ID.")
            .takeIf { state.proof?.needsBackSide == true },
        PospField.ADDRESS_1 to addressLine(state.line1, required = true),
        PospField.ADDRESS_2 to addressLine(state.line2, required = false),
        PospField.ADDRESS_3 to addressLine(state.line3, required = false),
        PospField.PINCODE to pincode(state.pincode),
        PospField.CITY to ("Select your city.".takeIf { state.city.isBlank() && pincode(state.pincode) == null }),
    )

    fun bankDetails(state: PospBankState): PospErrors = errorsOf(
        PospField.CHEQUE to requiredFile(state.fileUri, "Upload a cancelled cheque.", state.docUrl),
        PospField.ACCOUNT_NUMBER to accountNumber(state.accountNumber),
        PospField.IFSC to ifsc(state.ifsc),
        PospField.BANK_NAME to ("Enter the bank name.".takeIf { state.bankName.isBlank() }),
        PospField.BANK_BRANCH to ("Enter the branch.".takeIf { state.branch.isBlank() }),
    )

    fun nominee(state: PospNomineeState, userDob: String, today: LocalDate = LocalDate.now()): PospErrors {
        nomineeRelation(state.relation, userDob, today)?.let { return mapOf(PospField.NOMINEE_RELATION to it) }
        val relation = state.relation ?: return emptyMap()
        if (!state.needsDetails) return emptyMap()
        return errorsOf(
            PospField.NOMINEE_NAME to when {
                state.name.isBlank() -> "Enter the nominee's name."
                state.name.trim().length > MAX_NOMINEE_NAME -> "Use up to 75 characters."
                else -> null
            },
            PospField.NOMINEE_DOB to nomineeDob(state.dob, relation, userDob, today),
        )
    }

    fun otherDetails(state: PospOtherDetailsState): PospErrors = errorsOf(
        PospField.MARITAL_STATUS to ("Select your marital status.".takeIf { state.maritalStatus == null }),
        PospField.SALES_EXPERIENCE to ("Select Yes or No.".takeIf { state.hasSalesExperience == null }),
        PospField.GST to ("Select Yes or No.".takeIf { state.isGstAsked && state.isGstRegistered == null }),
        PospField.GST_NUMBER to gstNumber(state.gstNumber).takeIf { state.needsGstDetails },
        PospField.GST_FILE to requiredFile(state.gstFileUri, "Upload your GST certificate.")
            .takeIf { state.needsGstDetails },
        PospField.CONSENT to ("Please give your consent to continue.".takeIf { !state.hasConsent }),
    )

    // A file is required unless the user has a local one picked, or one is already on the server
    // (manage mode: [docUrl] is set and the step just needs to proceed, not re-upload).
    private fun requiredFile(uri: String?, message: String, docUrl: String = ""): String? =
        message.takeIf { uri.isNullOrBlank() && docUrl.isBlank() }

    private fun errorsOf(vararg checks: Pair<PospField, String?>): PospErrors =
        checks.mapNotNull { (field, error) -> error?.let { field to it } }.toMap()
}
