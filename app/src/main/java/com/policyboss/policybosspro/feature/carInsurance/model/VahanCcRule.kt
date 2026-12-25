package com.policyboss.policybosspro.feature.carInsurance.model

/**
 * Web parity (motor-adv2.js getVehicleCC / checkCCRange, Product_id 1): a car found through its
 * number may only be changed to one in the same third-party CC slab as the vahan record. True
 * when [pickedCc] is in another slab ([slabOf]; car slabs unless given). Not checked for electric cars or when either CC is unknown.
 */
fun VehicleInfoDomain.isOutsideVahanCcSlab(
    pickedCc: String,
    slabOf: (Double) -> Int = ::carCcSlab
): Boolean {
    if (!premiumData.isFastlaneRegistration) return false
    val vahan = premiumData.vahanCubicCapacity.toDoubleOrNull()?.takeIf { it > 0 } ?: return false
    val picked = pickedCc.trim().toDoubleOrNull()?.takeIf { it > 0 } ?: return false
    val vahanFuel = premiumData.vahanFull.split("|").getOrNull(2).orEmpty().uppercase()
    if (vahanFuel.contains("ELECTRIC") || vahanFuel.contains("BATTERY")) return false
    return slabOf(picked) != slabOf(vahan)
}

/** 600 to 999 -> 1, 1000 to 1499 -> 2, 1500 and above -> 3; below 600 -> 0. */
private fun carCcSlab(cc: Double): Int = when {
    cc < 600 -> 0
    cc < 1000 -> 1
    cc < 1500 -> 2
    else -> 3
}
