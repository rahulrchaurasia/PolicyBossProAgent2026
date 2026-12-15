package com.policyboss.policybosspro.feature.carInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.VehicleDateFormatter
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * Registration and manufacturing date limits for a NEW CAR (CarEntryMode.NEW_CAR), the same as
 * the PolicyBoss website (motor-adv2.js):
 * - Registration date: from [REGISTRATION_MONTHS_BACK] months ago up to today.
 * - Manufacturing year: the registration year and the [MANUFACTURING_YEARS_BACK] years before it.
 * - Manufacturing month: in the registration year, only up to the registration month.
 *
 * The form only offers valid choices; [manufacturingError] is the safety net before quoting.
 * Pure: `today` / dates are passed in so the rules are testable. Other entry modes are untouched.
 */
object NewCarDateRules {

    const val REGISTRATION_MONTHS_BACK = 6
    const val MANUFACTURING_YEARS_BACK = 2

    const val ERROR_MANUFACTURED_AFTER_REGISTRATION =
        "Registration date must be after the manufacturing month and year."
    const val ERROR_MANUFACTURED_TOO_EARLY =
        "Manufacturing date can't be more than 2 years before the registration date."

    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val FORM_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)

    fun earliestRegistration(today: LocalDate): LocalDate = today.minusMonths(REGISTRATION_MONTHS_BACK.toLong())

    /** Form date (`15-Dec-2026`, `15/12/2026`, ...) -> date; null when blank or invalid. */
    fun parseFormDate(value: String): LocalDate? {
        val api = VehicleDateFormatter.toApiDate(value)
        if (api.isBlank()) return null
        return try {
            LocalDate.parse(api)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /** The form's display format: `15-Dec-2026`. */
    fun formatFormDate(date: LocalDate): String = date.format(FORM_DATE)

    /** Midnight UTC of [date], as the Material 3 date picker counts days. */
    fun toPickerMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Registration year first: `2026, 2025, 2024`. */
    fun manufacturingYears(registration: LocalDate): List<String> =
        (registration.year downTo registration.year - MANUFACTURING_YEARS_BACK).map { it.toString() }

    /** Jan..registration month in the registration year; all 12 months in earlier years. */
    fun manufacturingMonths(year: String, registration: LocalDate): List<String> =
        if (year.trim().toIntOrNull() == registration.year) {
            MONTHS.take(registration.monthValue)
        } else {
            MONTHS
        }

    /**
     * Keeps a valid choice and moves an invalid one to the nearest valid value: a year outside
     * the list becomes the registration year, a month after the registration month becomes the
     * registration month. Returns (month, year).
     */
    fun clampManufacturing(month: String, year: String, registration: LocalDate): Pair<String, String> {
        val years = manufacturingYears(registration)
        val validYear = year.trim().takeIf { it in years } ?: registration.year.toString()
        val months = manufacturingMonths(validYear, registration)
        val validMonth = MONTHS.firstOrNull { it.equals(month.trim(), ignoreCase = true) }
            ?.takeIf { it in months }
            ?: months.last()
        return validMonth to validYear
    }

    /** Null when the manufacturing month/year fits [registration]; otherwise the message to show. */
    fun manufacturingError(month: String, year: String, registration: LocalDate): String? {
        val monthIndex = MONTHS.indexOfFirst { it.equals(month.trim(), ignoreCase = true) }
        val yearValue = year.trim().toIntOrNull()
        if (monthIndex < 0 || yearValue == null) return null // blank fields are reported elsewhere
        val manufactured = LocalDate.of(yearValue, monthIndex + 1, 1)
        val registrationMonth = registration.withDayOfMonth(1)
        return when {
            manufactured.isAfter(registrationMonth) -> ERROR_MANUFACTURED_AFTER_REGISTRATION
            yearValue < registration.year - MANUFACTURING_YEARS_BACK -> ERROR_MANUFACTURED_TOO_EARLY
            else -> null
        }
    }
}
