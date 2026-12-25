package com.policyboss.policybosspro.feature.cvInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain

/** Commercial Vehicle rules of the PolicyBoss website (motor-adv2.js, Product_id 12). */
object CvFormRules {

    const val TITLE_ALERT = "Alert!"
    const val BREAKIN_NOT_ALLOWED = "Breakin not Allowed"
    const val VAHAN_FUEL_ALERT = "You are not allowed to change vehicle fuel other than vahan provided fuel."

    const val ROYAL_SUNDARAM_ID = 10

    private const val BREAKIN_MAX_GVW = 3_500
    private const val PASSENGER_RICKSHAW = "Passenger Carrying Rickshaw"
    private const val PETROL_LPG = "PETROL+LPG"
    private const val DIESEL = "DIESEL"

    /**
     * Vehicles that may be insured after their policy lapsed (not checked for TP Only): goods
     * vehicles up to 3500 GVW, 3-wheelers for up to 6 passengers and passenger rickshaws.
     * [grossVehicleWeight] is null when unknown.
     */
    fun isBreakinAllowed(
        vehicleClassSlug: String,
        vehicleSubClassSlug: String,
        vehicleClassName: String,
        grossVehicleWeight: Int?
    ): Boolean = when {
        vehicleClassSlug.equals("gcv", ignoreCase = true) &&
            grossVehicleWeight != null && grossVehicleWeight <= BREAKIN_MAX_GVW -> true
        vehicleClassSlug.equals("pcv", ignoreCase = true) &&
            vehicleSubClassSlug.equals(CvVehicleClassDefaults.PCV_3W_UP_TO_6, ignoreCase = true) -> true
        else -> vehicleClassName.trim().equals(PASSENGER_RICKSHAW, ignoreCase = true)
    }

    /** A vehicle found by its number can't be changed from diesel to another fuel, or back. */
    fun isFuelChangeBlocked(vehicle: VehicleInfoDomain?, pickedFuel: String): Boolean {
        if (vehicle == null || !vehicle.premiumData.isFastlaneRegistration) return false
        val vahanFuel = vehicle.premiumData.vahanFull.split("|").getOrNull(2)?.trim().orEmpty()
        if (vahanFuel.isBlank() || pickedFuel.isBlank()) return false
        return vahanFuel.equals(DIESEL, ignoreCase = true) != pickedFuel.trim().equals(DIESEL, ignoreCase = true)
    }

    /** Adds the externally fitted CNG / LPG kits when the model has a petrol engine. */
    fun selectableFuels(fuels: List<String>, subClassSlug: String): List<String> {
        val hasPetrol = fuels.any {
            it.equals(FuelVariantCatalog.PETROL, ignoreCase = true) || it.equals(PETROL_LPG, ignoreCase = true)
        }
        if (!hasPetrol || subClassSlug.equals(CvVehicleClassDefaults.PCV_2W, ignoreCase = true)) return fuels
        return fuels + FuelVariantCatalog.EXTERNAL_FITTED_FUELS.filter { extra ->
            fuels.none { it.equals(extra, ignoreCase = true) }
        }
    }

    /** The kit variants are the petrol ones. */
    fun variantFuel(pickedFuel: String): String =
        if (FuelVariantCatalog.isExternalFitted(pickedFuel)) FuelVariantCatalog.PETROL else pickedFuel.trim()

    fun externalBifuelType(fuel: String): String = when {
        fuel.trim().equals(FuelVariantCatalog.EXTERNAL_FITTED_CNG, ignoreCase = true) -> "cng"
        fuel.trim().equals(FuelVariantCatalog.EXTERNAL_FITTED_LPG, ignoreCase = true) -> "lpg"
        else -> ""
    }
}

/** Which covers the filter offers; it depends on goods / passenger vehicle and the policy type. */
data class CvCoverVisibility(
    val cleanerLl: Boolean,
    val geographicalAreaExt: Boolean,
    val additionalTowing: Boolean,
    val fibreGlassTankFitted: Boolean,
    val empPa: Boolean,
    val coolieLl: Boolean,
    val otherUse: Boolean,
    val conductorLl: Boolean,
    val fairPayingPassenger: Boolean,
    val nonFairPayingPassenger: Boolean,
    /** Offered only once Royal Sundaram has quoted. */
    val mudguard: Boolean
) {
    companion object {
        fun of(vehicleClassSlug: String, isTpOnly: Boolean, hasRoyalSundaram: Boolean): CvCoverVisibility {
            val isGoods = vehicleClassSlug.equals("gcv", ignoreCase = true)
            val isPassenger = vehicleClassSlug.equals("pcv", ignoreCase = true)
            val isComprehensive = !isTpOnly
            return CvCoverVisibility(
                cleanerLl = isComprehensive,
                geographicalAreaExt = isComprehensive,
                additionalTowing = isComprehensive,
                fibreGlassTankFitted = isComprehensive,
                empPa = isGoods,
                coolieLl = isGoods && isComprehensive,
                otherUse = isGoods && isComprehensive,
                conductorLl = isPassenger && isComprehensive,
                fairPayingPassenger = isPassenger,
                nonFairPayingPassenger = isPassenger && isComprehensive,
                mudguard = hasRoyalSundaram
            )
        }
    }
}

/** Drops the covers that are not offered, so a hidden choice is never sent. */
fun CvQuoteFilterState.onlyOffered(visible: CvCoverVisibility): CvQuoteFilterState = copy(
    selectedLiabilityCoverIds = if (visible.mudguard) {
        selectedLiabilityCoverIds
    } else {
        selectedLiabilityCoverIds - CvQuoteFilterData.COVER_MUDGUARD
    },
    cleanerLl = cleanerLl && visible.cleanerLl,
    geographicalAreaExt = geographicalAreaExt && visible.geographicalAreaExt,
    additionalTowing = additionalTowing && visible.additionalTowing,
    fibreGlassTankFitted = fibreGlassTankFitted && visible.fibreGlassTankFitted,
    empPa = empPa && visible.empPa,
    coolieLl = coolieLl && visible.coolieLl,
    otherUse = otherUse && visible.otherUse,
    conductorLl = conductorLl && visible.conductorLl,
    fairPayingPassenger = fairPayingPassenger && visible.fairPayingPassenger,
    nonFairPayingPassenger = nonFairPayingPassenger && visible.nonFairPayingPassenger
)
