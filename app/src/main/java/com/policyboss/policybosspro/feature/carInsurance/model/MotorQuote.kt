package com.policyboss.policybosspro.feature.carInsurance.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class MotorQuote(
    val id: String,
    val insurerName: String,
    val insurerLogoType: String = "acko", // "acko", "tata", "hdfc", "icici", "bajaj"
    /** Remote logo from the quote API; takes priority over [insurerLogoType]. */
    val insurerLogoUrl: String? = null,
    /** Loaded only when [insurerLogoUrl] fails. */
    val insurerLogoBackupUrl: String? = null,
    /** Insurer plan name from the quote API, e.g. `TP`, `Basic`. */
    val planName: String? = null,
    /** Insurer id from the quote API; one quote per insurer. */
    val insurerId: Int? = null,
    /**
     * RSA + CPA bundle price (`rsa_cpa_bundle_breakup.bundle_final_premium`) for API quotes.
     * When set, the Zextra Switch adds it to [finalPremium] instead of the demo discount logic.
     */
    val zextraBundlePremium: Int? = null,
    val isRecommended: Boolean = false,
    val finalPremium: Int,
    val originalPremium: Int? = null,
    val zextraDiscountAmount: Int? = null,
    val totalEarnings: Int = 1403,
    val earningsBreakdown: EarningsBreakdown = EarningsBreakdown(),
    val addOns: List<MotorAddOn> = emptyList(),
    /** Raw `Addon_List` map from `premium_list_db` keyed by `addon_standalone` key. */
    val addonPrices: Map<String, Int> = emptyMap(),
    /** Parsed Additional Cover premiums from `Premium_Breakup` (`liability` / `own_damage`). */
    val additionalCoverPrices: Map<String, Int> = emptyMap(),
    val benefits: List<String> = emptyList(),
    val idvValue: Int = 733600,
    val minIdv: Int = 71414,
    val maxIdv: Int = 234780,
    val zextraSwitchCoverPrice: Int = 675,
    val policyDetailsUrl: String? = null,
    val buyNowUrl: String? = null,
    val breakupSnapshot: PolicyBreakupSnapshot? = null,
    /** Set only for `Addon_Mode = ALACARTE` quotes; see [withAlacarteAddons]. */
    val alacarteBase: AlacartePriceBase? = null,
    /** Set only for `Addon_Mode = BUFFET` quotes; see [withBuffetPlan]. */
    val buffetPlans: List<BuffetPlan> = emptyList(),
    /** Set once this quote is priced from one of [buffetPlans]. */
    val buffetSelection: BuffetSelection? = null
) {
    val idvFormatted: String
        get() = formatIndianCurrency(idvValue)

    fun effectivePremium(isZextraEnabled: Boolean): Int {
        zextraBundlePremium?.let { bundle ->
            // API quote: Zextra Switch on = premium + RSA/CPA bundle
            return if (isZextraEnabled) finalPremium + bundle else finalPremium
        }
        return if (isZextraEnabled) {
            finalPremium
        } else {
            // When Zextra is off, price does not include Zextra discount
            (originalPremium ?: finalPremium).coerceAtLeast(finalPremium)
        }
    }

    fun effectiveEarnings(isZextraEnabled: Boolean): Int {
        return if (isZextraEnabled) {
            totalEarnings
        } else {
            (totalEarnings - earningsBreakdown.extraZextraEarnings).coerceAtLeast(0)
        }
    }

    companion object {
        fun formatIndianCurrency(amount: Int): String {
            val s = amount.toString()
            if (s.length <= 3) return s
            val lastThree = s.substring(s.length - 3)
            val rest = s.substring(0, s.length - 3)
            val formattedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            return "$formattedRest,$lastThree"
        }
    }
}

@Immutable
@Serializable
data class PolicyBreakupSnapshot(
    val odFinalPremium: Int = 0,
    val odBasic: Int = 0,
    val odDiscount: Int = 0,
    val odGarageDiscount: Int = 0,
    val odNcbDiscount: Int = 0,
    val odElectricalAccessories: Int = 0,
    val odNonElectricalAccessories: Int = 0,
    val odCngLpg: Int = 0,
    val odAntiTheftDiscount: Int = 0,
    val odVoluntaryDiscount: Int = 0,
    val odPaydDiscount: Int = 0,
    val odAaiDiscount: Int = 0,
    val tpFinalPremium: Int = 0,
    val tpBasic: Int = 0,
    val tpCngLpg: Int = 0,
    val tpOwnerDriverPa: Int = 0,
    val tpPaidDriverLl: Int = 0,
    val tpOccupantsLl: Int = 0,
    val tpOccupantsPa: Int = 0,
    val tpEmployeeLl: Int = 0,
    val tpPaidDriverPa: Int = 0,
    val tpUnnamedPassengerPa: Int = 0,
    val tpTppd: Int = 0,
    val bundleNetPremium: Int = 0,
    val addonItems: List<MotorAddOn> = emptyList(),
    val addonTotalPremium: Int = 0,
    val netPremium: Int = 0,
    val serviceTax: Int = 0,
    val finalPremium: Int = 0
)

@Immutable
@Serializable
data class MotorAddOn(
    val id: String,
    val name: String,
    val price: Int,
    val isSelected: Boolean = true
)

@Immutable
@Serializable
data class EarningsBreakdown(
    val standardBrokerage: Int = 1000,
    val specialDealTitle: String = "Special Deal By HDFC",
    val specialDealAmount: Int = 103,
    val extraSyncEarnings: Int = 200,
    val extraZextraEarnings: Int = 100
) {
    val total: Int
        get() = standardBrokerage + specialDealAmount + extraSyncEarnings + extraZextraEarnings
}

enum class MotorQuoteSortOption(val displayName: String) {
    RECOMMENDED("Recommended"),
    HIGHEST_PREMIUM("High to Low"),
    LOWEST_PREMIUM("Low to High"),
    HIGHEST_EARNINGS("Highest Earnings"),
    BEST_CLAIM_RATIO("Best Claim Settlement");

    companion object {
        /**
         * Options offered in the sort sheet. Earnings and claim ratio are left out: the quote
         * APIs send neither, so sorting by them changes nothing.
         */
        val visibleOptions = listOf(RECOMMENDED, HIGHEST_PREMIUM, LOWEST_PREMIUM)
    }
}

object MotorQuoteDefaults {

    fun generateDefaultQuotes(): List<MotorQuote> = listOf(
        MotorQuote(
            id = "ACKO-01",
            insurerName = "Acko General Insurance",
            insurerLogoType = "acko",
            isRecommended = true,
            finalPremium = 6700,
            originalPremium = 7300,
            zextraDiscountAmount = 606,
            totalEarnings = 1403,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 1000,
                specialDealTitle = "Special Deal By HDFC",
                specialDealAmount = 103,
                extraSyncEarnings = 200,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zextra Switch Cover", 375, isSelected = true),
                MotorAddOn("2", "Zero Depreciation", 5132, isSelected = true),
                MotorAddOn("3", "Consumables", 323, isSelected = true),
                MotorAddOn("4", "Key Cover", 100, isSelected = true),
                MotorAddOn("5", "Loss of Personal Belongings", 500, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 91%",
                "10+ cashless garages"
            ),
            idvValue = 733600,
            zextraSwitchCoverPrice = 675,
            policyDetailsUrl = "https://www.policyboss.com/motor/acko/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/acko/buy-now"
        ),
        MotorQuote(
            id = "ACKO-02",
            insurerName = "Acko General Insurance",
            insurerLogoType = "acko",
            isRecommended = false,
            finalPremium = 6700,
            originalPremium = 7300,
            zextraDiscountAmount = 606,
            totalEarnings = 1403,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 1000,
                specialDealTitle = "Special Deal By HDFC",
                specialDealAmount = 103,
                extraSyncEarnings = 200,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zextra Switch Cover", 375, isSelected = true),
                MotorAddOn("2", "Zero Depreciation", 5132, isSelected = true),
                MotorAddOn("3", "Consumables", 323, isSelected = true),
                MotorAddOn("4", "Key Cover", 100, isSelected = true),
                MotorAddOn("5", "Loss of Personal Belongings", 500, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 91%",
                "10+ cashless garages"
            ),
            idvValue = 733600,
            zextraSwitchCoverPrice = 675,
            policyDetailsUrl = "https://www.policyboss.com/motor/acko/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/acko/buy-now"
        ),
        MotorQuote(
            id = "TATA-01",
            insurerName = "Tata AIG General Insurance",
            insurerLogoType = "tata",
            isRecommended = false,
            finalPremium = 6403,
            originalPremium = 7050,
            zextraDiscountAmount = 647,
            totalEarnings = 1380,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 980,
                specialDealTitle = "Special Deal By Tata",
                specialDealAmount = 120,
                extraSyncEarnings = 180,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zextra Switch Cover", 375, isSelected = true),
                MotorAddOn("2", "Zero Depreciation", 4890, isSelected = true),
                MotorAddOn("3", "Consumables", 299, isSelected = true),
                MotorAddOn("4", "Roadside Assistance", 199, isSelected = true),
                MotorAddOn("5", "Engine Protection", 650, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 96%",
                "15+ cashless garages"
            ),
            idvValue = 733600,
            zextraSwitchCoverPrice = 650,
            policyDetailsUrl = "https://www.policyboss.com/motor/tata/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/tata/buy-now"
        ),
        MotorQuote(
            id = "HDFC-01",
            insurerName = "HDFC ERGO General Insurance",
            insurerLogoType = "hdfc",
            isRecommended = false,
            finalPremium = 6850,
            originalPremium = 7450,
            zextraDiscountAmount = 600,
            totalEarnings = 1420,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 1050,
                specialDealTitle = "Special Deal By HDFC",
                specialDealAmount = 120,
                extraSyncEarnings = 150,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zextra Switch Cover", 375, isSelected = true),
                MotorAddOn("2", "Zero Depreciation", 5200, isSelected = true),
                MotorAddOn("3", "Consumables", 350, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 98%",
                "25+ cashless garages"
            ),
            idvValue = 745000,
            zextraSwitchCoverPrice = 680,
            policyDetailsUrl = "https://www.policyboss.com/motor/hdfc/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/hdfc/buy-now"
        ),
        MotorQuote(
            id = "ICICI-01",
            insurerName = "ICICI Lombard General Insurance",
            insurerLogoType = "icici",
            isRecommended = false,
            finalPremium = 6920,
            originalPremium = 7520,
            zextraDiscountAmount = 600,
            totalEarnings = 1360,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 960,
                specialDealTitle = "Special Deal By ICICI",
                specialDealAmount = 100,
                extraSyncEarnings = 200,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zextra Switch Cover", 375, isSelected = true),
                MotorAddOn("2", "Zero Depreciation", 5100, isSelected = true),
                MotorAddOn("3", "Key Replacement", 150, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 94%",
                "18+ cashless garages"
            ),
            idvValue = 730000,
            zextraSwitchCoverPrice = 675,
            policyDetailsUrl = "https://www.policyboss.com/motor/icici/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/icici/buy-now"
        ),
        MotorQuote(
            id = "BAJAJ-01",
            insurerName = "Bajaj Allianz General Insurance",
            insurerLogoType = "bajaj",
            isRecommended = false,
            finalPremium = 7050,
            originalPremium = 7650,
            zextraDiscountAmount = 600,
            totalEarnings = 1340,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 950,
                specialDealTitle = "Special Deal By Bajaj",
                specialDealAmount = 90,
                extraSyncEarnings = 200,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zero Depreciation", 5300, isSelected = true),
                MotorAddOn("2", "Consumables", 340, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 95%",
                "12+ cashless garages"
            ),
            idvValue = 733600,
            zextraSwitchCoverPrice = 670,
            policyDetailsUrl = "https://www.policyboss.com/motor/bajaj/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/bajaj/buy-now"
        ),
        MotorQuote(
            id = "RELIANCE-01",
            insurerName = "Reliance General Insurance",
            insurerLogoType = "reliance",
            isRecommended = false,
            finalPremium = 7120,
            originalPremium = 7700,
            zextraDiscountAmount = 580,
            totalEarnings = 1320,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 940,
                specialDealTitle = "Special Deal By Reliance",
                specialDealAmount = 80,
                extraSyncEarnings = 200,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zero Depreciation", 5150, isSelected = true),
                MotorAddOn("2", "Roadside Assistance", 200, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 93%",
                "10+ cashless garages"
            ),
            idvValue = 733600,
            zextraSwitchCoverPrice = 660,
            policyDetailsUrl = "https://www.policyboss.com/motor/reliance/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/reliance/buy-now"
        ),
        MotorQuote(
            id = "SBI-01",
            insurerName = "SBI General Insurance",
            insurerLogoType = "sbi",
            isRecommended = false,
            finalPremium = 7200,
            originalPremium = 7800,
            zextraDiscountAmount = 600,
            totalEarnings = 1310,
            earningsBreakdown = EarningsBreakdown(
                standardBrokerage = 930,
                specialDealTitle = "Special Deal By SBI",
                specialDealAmount = 80,
                extraSyncEarnings = 200,
                extraZextraEarnings = 100
            ),
            addOns = listOf(
                MotorAddOn("1", "Zero Depreciation", 5250, isSelected = true),
                MotorAddOn("2", "Key Cover", 120, isSelected = true)
            ),
            benefits = listOf(
                "Claim settlement ratio: 92%",
                "14+ cashless garages"
            ),
            idvValue = 733600,
            zextraSwitchCoverPrice = 675,
            policyDetailsUrl = "https://www.policyboss.com/motor/sbi/policy-details",
            buyNowUrl = "https://www.policyboss.com/motor/sbi/buy-now"
        )
    )
}

