package com.policyboss.policybosspro.feature.bikeInsurance.model

/**
 * Strongly typed Policy Type representation for Two-Wheeler (Bike) Insurance.
 * Subtypes match `docs/bike_insurance_spec.md`:
 * - Renew Bike: `0CH_1TP` (TP Only), `1OD_0TP` (OD Only), `1CH_0TP` (Comprehensive)
 * - New Bike: `0CH_5TP` (TP (5 Yr)), `1OD_0TP` (OD (1 Yr)), `1CH_4TP` (OD (1 Yr) + TP (5 Yr))
 */
enum class BikePolicyType(
    val displayName: String,
    val apiSubtype: String
) {
    TP_ONLY("TP Only", "0CH_1TP"),
    OD_ONLY("OD Only", "1OD_0TP"),
    COMPREHENSIVE("Comprehensive", "1CH_0TP"),
    NEW_TP_5YR("TP (5 Yr)", "0CH_5TP"),
    NEW_OD_1YR("OD (1 Yr)", "1OD_0TP"),
    NEW_COMPREHENSIVE_1_5("OD (1 Yr) + TP (5 Yr)", "1CH_4TP");

    val isTpOnly: Boolean
        get() = this == TP_ONLY || this == NEW_TP_5YR

    val isOdOnly: Boolean
        get() = this == OD_ONLY || this == NEW_OD_1YR

    val isNewBikeSubtype: Boolean
        get() = this == NEW_TP_5YR || this == NEW_OD_1YR || this == NEW_COMPREHENSIVE_1_5

    companion object {
        fun forNewBike(displayName: String): BikePolicyType = when {
            displayName.equals("TP (5 Yr)", ignoreCase = true) ||
                displayName.equals("TP Only", ignoreCase = true) -> NEW_TP_5YR
            displayName.equals("OD (1 Yr)", ignoreCase = true) ||
                displayName.equals("OD Only", ignoreCase = true) -> NEW_OD_1YR
            else -> NEW_COMPREHENSIVE_1_5
        }

        fun forRenewBike(displayName: String): BikePolicyType = when {
            displayName.equals("TP Only", ignoreCase = true) ||
                displayName.equals("TP (5 Yr)", ignoreCase = true) -> TP_ONLY
            displayName.equals("OD Only", ignoreCase = true) ||
                displayName.equals("OD (1 Yr)", ignoreCase = true) -> OD_ONLY
            else -> COMPREHENSIVE
        }

        fun fromDisplayName(value: String?, isNewBike: Boolean): BikePolicyType =
            if (isNewBike) forNewBike(value.orEmpty()) else forRenewBike(value.orEmpty())
    }
}

/**
 * CPA / Zextra coverage options on Bike Quote Results (verified in POSP session & Angular bundle):
 * - [ZEXTRA_SWITCH]: Available across Renew Bike & New Bike for Individual ownership.
 * - [ZEXTRA_PLUS]: Available on New Bike `1CH_4TP` (`OD (1 Yr) + TP (5 Yr)`) for logged-in agent/POSP (`ssId > 0`).
 * - [INSURER_CPA]: Standard insurer CPA (`is_pa_od = "yes"`).
 * - [NO_CPA]: Declines CPA (`is_pa_od = "no"`, `is_bundle_cpa_rsa = "no"`).
 */
enum class BikeCpaOption(
    val label: String,
    val infoTitle: String,
    val infoMessage: String
) {
    ZEXTRA_SWITCH(
        label = "Zextra Switch",
        infoTitle = "Special Cover",
        infoMessage = "Replaces Insurer CPA with Zextra Switch combo offering CPA + RSA benefits along with special payout."
    ),
    ZEXTRA_PLUS(
        label = "Zextra Plus",
        infoTitle = "Special Combo",
        infoMessage = "OD (Digit/Indusind) + TP (Zuno) + Zextra Switch."
    ),
    INSURER_CPA(
        label = "Insurer CPA",
        infoTitle = "Comprehensive Cover With CPA",
        infoMessage = "Normal quote with default Insurer CPA."
    ),
    NO_CPA(
        label = "No CPA",
        infoTitle = "Regular Quote",
        infoMessage = "Normal quote without Insurer CPA"
    );

    val isZextraActive: Boolean
        get() = this == ZEXTRA_SWITCH || this == ZEXTRA_PLUS

    companion object {
        fun fromApiFlags(
            isBundleCpaRsa: String?,
            isPaOd: String?,
            isZextraPlus: String?
        ): BikeCpaOption = when {
            isZextraPlus.equals("yes", ignoreCase = true) -> ZEXTRA_PLUS
            isBundleCpaRsa.equals("yes", ignoreCase = true) -> ZEXTRA_SWITCH
            isPaOd.equals("yes", ignoreCase = true) -> INSURER_CPA
            else -> NO_CPA
        }
    }
}
