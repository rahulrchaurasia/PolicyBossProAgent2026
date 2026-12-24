package com.policyboss.policybosspro.feature.cvInsurance.model

/**
 * Policy Type options for Commercial Vehicle (CV) Insurance (`product_id = 12`).
 * Per `docs/cv_insurance_spec.md`: BOTH New CV and Renew CV expose only:
 * - `Comprehensive` -> `1CH_0TP`
 * - `TP Only` -> `0CH_1TP`
 * (No `OD Only` / SAOD and no 5-year TP on CV.)
 */
enum class CvPolicyType(
    val displayName: String,
    val apiSubtype: String
) {
    COMPREHENSIVE("Comprehensive", "1CH_0TP"),
    TP_ONLY("TP Only", "0CH_1TP");

    val isTpOnly: Boolean
        get() = this == TP_ONLY

    companion object {
        fun fromDisplayName(value: String?): CvPolicyType = when {
            value.equals("TP Only", ignoreCase = true) ||
                value.equals("TP", ignoreCase = true) -> TP_ONLY
            else -> COMPREHENSIVE
        }

        fun fromApiSubtype(subtype: String?): CvPolicyType =
            if (subtype.equals("0CH_1TP", ignoreCase = true)) TP_ONLY else COMPREHENSIVE
    }
}

/**
 * CPA options on CV Quote Results (NO Zextra Switch / Zextra Plus on CV).
 */
enum class CvCpaOption(
    val label: String,
    val infoTitle: String,
    val infoMessage: String
) {
    INSURER_CPA(
        label = "Insurer CPA",
        infoTitle = "Comprehensive Cover With CPA",
        infoMessage = "Normal quote with default Insurer CPA."
    ),
    NO_CPA(
        label = "No CPA",
        infoTitle = "Regular Quote",
        infoMessage = "Normal quote without Insurer CPA."
    );

    companion object {
        fun fromApiFlag(isPaOd: String?): CvCpaOption =
            if (isPaOd.equals("yes", ignoreCase = true)) INSURER_CPA else NO_CPA
    }
}
