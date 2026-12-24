package com.policyboss.policybosspro.feature.cvInsurance.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object CvInsuranceData {
    val months: List<String> = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    val manufacturingYears: List<String> = (LocalDate.now().year downTo 1995).map { it.toString() }

    val newCvManufacturingYears: List<String> = (LocalDate.now().year downTo (LocalDate.now().year - 2))
        .map { it.toString() }

    /** CV policy types: ONLY Comprehensive & TP Only (both New CV and Renew CV). */
    val policyTypes: List<String> = listOf(
        CvPolicyType.TP_ONLY.displayName,
        CvPolicyType.COMPREHENSIVE.displayName
    )

    val ncbPercentages: List<String> = listOf("0%", "20%", "25%", "35%", "45%", "50%")

    fun defaultRegistrationDate(): String =
        LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH))

    fun currentMonthShort(): String = months[LocalDate.now().monthValue - 1]

    fun currentYearString(): String = LocalDate.now().year.toString()
}
