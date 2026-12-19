package com.policyboss.policybosspro.feature.bikeInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.model.CarBrandModelItem
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import java.time.LocalDate

/**
 * Master constants, labels, and fallback options for Bike Insurance (New Bike & Renew Bike)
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

    val fallbackBrandModels: List<CarBrandModelItem> = listOf(
        CarBrandModelItem("HONDA MOTORS", "HONDA MOTORS", "1034", "ACTIVA", isPopular = true, vehicleName = "HONDA MOTORS, ACTIVA"),
        CarBrandModelItem("HERO MOTOCORP", "HERO MOTOCORP", "1001", "SPLENDOR", isPopular = true, vehicleName = "HERO MOTOCORP, SPLENDOR"),
        CarBrandModelItem("BAJAJ", "BAJAJ", "943", "PULSAR", isPopular = true, vehicleName = "BAJAJ, PULSAR"),
        CarBrandModelItem("HONDA MOTORS", "HONDA MOTORS", "1035", "SHINE", isPopular = true, vehicleName = "HONDA MOTORS, SHINE"),
        CarBrandModelItem("TVS", "TVS", "1050", "JUPITER", isPopular = true, vehicleName = "TVS, JUPITER"),
        CarBrandModelItem("HERO MOTOCORP", "HERO MOTOCORP", "1002", "PASSION", isPopular = true, vehicleName = "HERO MOTOCORP, PASSION")
    )

    val fallbackVariants: List<CarVariantItem> = listOf(
        CarVariantItem("52687", "125 BSVI (DISC)", "PETROL", modelId = "1034", fuelId = "1", cubicCapacity = "125", seatingCapacity = "2"),
        CarVariantItem("50034", "RS 200", "PETROL", modelId = "943", fuelId = "1", cubicCapacity = "199", seatingCapacity = "2")
    )

    const val SAOD_ALERT_TITLE = "Standalone OD Note"
    const val SAOD_ALERT_MESSAGE =
        "Note : For taking/renewing SAOD Motor Insurance, please check your vehicle has a valid Liability Only Motor Insurance Policy and also ensure that proposed vehicle is covered under a valid Liability only policy during proposed insurance period."

    const val PA_DISCLAIMER_NOTE =
        "NOTE - CPA Owner Driver PA Cover is mandatory unless the customer already holds a valid PA cover of INR 15 lakhs (or such other amount as may be specified from time to time by IRDAI) or does not hold a valid driving license"
}
