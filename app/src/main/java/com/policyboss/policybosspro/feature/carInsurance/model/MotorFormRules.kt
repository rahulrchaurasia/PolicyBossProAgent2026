package com.policyboss.policybosspro.feature.carInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.isPolicyExpiredOver90Days
import java.time.LocalDate

/**
 * Date and existing-policy rules shared by the Bike and Commercial Vehicle forms, the same as the
 * PolicyBoss website (motor-adv2.js). Dates are the form's text (`15-Dec-2026`, `15/12/2026`);
 * `today` is passed in so the rules are testable.
 */
object MotorFormRules {

    const val RENEW_REGISTRATION_YEARS_BACK = 25
    const val RENEW_REGISTRATION_MONTHS_BACK = 6
    const val EXPIRY_DAYS_BACK = 120
    const val EXPIRY_MONTHS_AHEAD = 2

    /** Expiry date sent when the customer has no existing policy: this many days before today. */
    const val NO_POLICY_EXPIRY_DAYS_BACK = 91

    /** New vehicle: the last 6 months up to today. Renew: 25 years ago up to 6 months ago. */
    fun registrationRange(isNewVehicle: Boolean, today: LocalDate): ClosedRange<LocalDate> =
        if (isNewVehicle) {
            NewCarDateRules.earliestRegistration(today)..today
        } else {
            today.minusYears(RENEW_REGISTRATION_YEARS_BACK.toLong())..
                today.minusMonths(RENEW_REGISTRATION_MONTHS_BACK.toLong())
        }

    /** 120 days ago up to 2 months ahead. */
    fun expiryRange(today: LocalDate): ClosedRange<LocalDate> =
        today.minusDays(EXPIRY_DAYS_BACK.toLong())..today.plusMonths(EXPIRY_MONTHS_AHEAD.toLong())

    /** Expired for more than 90 days: claim and NCB are not asked, and no NCB is given. */
    fun isExpiredOver90Days(expiryDate: String, today: LocalDate): Boolean =
        isPolicyExpiredOver90Days(NewCarDateRules.parseFormDate(expiryDate)?.toString().orEmpty(), today)

    /** Break-in: no existing policy, or one that expired yesterday or earlier. */
    fun isBreakin(hasExistingPolicy: Boolean, expiryDate: String, today: LocalDate): Boolean =
        !hasExistingPolicy || NewCarDateRules.parseFormDate(expiryDate)?.isBefore(today) == true

    /** What the renew request says about the previous policy. */
    fun previousPolicy(
        hasExistingPolicy: Boolean,
        expiryDate: String,
        previousInsurerId: String,
        ncbPercent: String,
        hasClaim: Boolean,
        isTpOnly: Boolean,
        today: LocalDate
    ): PreviousPolicyFields {
        if (!hasExistingPolicy) {
            return PreviousPolicyFields(
                exists = false,
                expiryDateApi = today.minusDays(NO_POLICY_EXPIRY_DAYS_BACK.toLong()).toString(),
                insurerId = 0,
                ncb = "0",
                hasClaim = true,
                isBreakin = true
            )
        }
        val expiry = NewCarDateRules.parseFormDate(expiryDate)
        val isOldExpiry = isExpiredOver90Days(expiryDate, today)
        return PreviousPolicyFields(
            exists = expiry != null,
            expiryDateApi = expiry?.toString().orEmpty(),
            insurerId = previousInsurerId.trim().toIntOrNull()?.takeIf { it > 0 } ?: 0,
            ncb = if (isTpOnly || isOldExpiry) "0" else ncbPercent.filter { it.isDigit() }.ifBlank { "0" },
            hasClaim = isTpOnly || isOldExpiry || hasClaim,
            isBreakin = isBreakin(hasExistingPolicy = true, expiryDate = expiryDate, today = today)
        )
    }
}

data class PreviousPolicyFields(
    val exists: Boolean,
    /** `yyyy-MM-dd`; blank when the customer has a policy but no date was given. */
    val expiryDateApi: String,
    val insurerId: Int,
    val ncb: String,
    val hasClaim: Boolean,
    val isBreakin: Boolean
)
