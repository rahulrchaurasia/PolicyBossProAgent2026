package com.policyboss.policybosspro.feature.bikeInsurance.model

import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import java.time.LocalDate

/**
 * Master constants, and labels for Bike Insurance (New Bike & Renew Bike)
 * matching `docs/bike_insurance_spec.md`.
 */
object BikeInsuranceData {

    val newBikePolicyTypes = listOf(
        "TP (5 Yr)",
        "OD (1 Yr)",
        "OD (1 Yr) + TP (5 Yr)"
    )

    val renewBikePolicyTypes = listOf(
        "TP Only",
        "OD Only",
        "Comprehensive"
    )

    val ncbOptions = listOf(
        DropdownOption("0", "0%"),
        DropdownOption("20", "20%"),
        DropdownOption("25", "25%"),
        DropdownOption("35", "35%"),
        DropdownOption("45", "45%"),
        DropdownOption("50", "50%")
    )

    val months = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun newBikeYears(today: LocalDate = LocalDate.now()): List<String> =
        (today.year downTo (today.year - 2)).map { it.toString() }

    fun renewBikeYears(today: LocalDate = LocalDate.now()): List<String> =
        (today.year downTo 2005).map { it.toString() }

    const val PA_DISCLAIMER_NOTE =
        "NOTE - CPA Owner Driver PA Cover is mandatory unless the customer already holds a valid PA cover of INR 15 lakhs (or such other amount as may be specified from time to time by IRDAI) or does not hold a valid driving license"
}
