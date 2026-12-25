package com.policyboss.policybosspro.feature.bikeInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.isOutsideVahanCcSlab
import java.time.LocalDate

/** Bike rules of the PolicyBoss website (motor-adv2.js, Product_id 10). */
object BikeFormRules {

    const val OD_ONLY_NOTE =
        "Note : You Can Buy OD Only Policy, If You Have Active TP Policy With A Coverage Upto Next Year."

    /** New bikes are sold with a 5-year third-party cover, so until then only own damage is due. */
    private const val TP_COVER_YEARS = 5L

    /** Policy type a renewal opens with; Comprehensive when the registration date is unknown. */
    fun defaultRenewPolicy(registrationDate: LocalDate?, today: LocalDate): BikePolicyType =
        if (registrationDate != null && registrationDate.isAfter(today.minusYears(TP_COVER_YEARS))) {
            BikePolicyType.OD_ONLY
        } else {
            BikePolicyType.COMPREHENSIVE
        }

    /** A bike found by its number may only be changed to one in the same CC slab. */
    fun isVariantBlocked(vehicle: VehicleInfoDomain?, pickedCc: String): Boolean =
        vehicle?.isOutsideVahanCcSlab(pickedCc, ::bikeCcSlab) == true

    private fun bikeCcSlab(cc: Double): Int = when {
        cc < 75 -> 0
        cc < 150 -> 1
        cc < 350 -> 2
        else -> 3
    }
}
