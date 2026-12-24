package com.policyboss.policybosspro.feature.bikeInsurance.data.model

/**
 * PolicyBoss insurer CPA reference rates for Two-Wheeler (`product_id = 10`),
 * captured from `https://origin-cdnh.policyboss.com/website/UI22/json/car-insurance/motor_pb_rates.json`.
 * Used to compute the strikethrough original net premium (`net + insurerCpa`) when Zextra Switch
 * replaces Insurer CPA with a lower `rsa_cpa_bundle_breakup.bundle_net_premium`.
 */
object BikePbCpaRates {

    val defaultCpaByInsurerId: Map<Int, Int> = mapOf(
        1 to 331,   // Bajaj Allianz
        5 to 375,   // HDFC ERGO
        6 to 525,   // ICICI Lombard
        9 to 375,   // Reliance / IndusInd
        10 to 315,  // Royal Sundaram
        11 to 450,  // Tata AIG
        14 to 275,  // United India
        16 to 345,  // Raheja QBE
        17 to 375,  // SBI General
        33 to 375,  // Liberty
        35 to 500,  // Magma HDI
        44 to 375,  // Go Digit
        46 to 220   // Zuno
    )

    fun cpaRateFor(insurerId: Int?, liveRates: Map<Int, Int> = defaultCpaByInsurerId): Int =
        insurerId?.let { liveRates[it] ?: defaultCpaByInsurerId[it] } ?: 0
}
