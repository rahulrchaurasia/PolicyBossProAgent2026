package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable

/**
 * 3-step selector matching PolicyBoss CV Details bottom sheet (`Make Model` -> `Fuel` -> `Variant`).
 */
enum class CvDetailsStep(val stepNumber: Int, val title: String) {
    MAKE_MODEL(1, "Make Model"),
    FUEL(2, "Fuel"),
    VARIANT(3, "Variant")
}

enum class CvBottomSheet {
    NONE,
    VEHICLE_CLASS,
    RTO,
    INSURER,
    NCB
}

enum class CvQuoteSortOrder(val label: String) {
    LOW_TO_HIGH("Low to High"),
    HIGH_TO_LOW("High to Low")
}

/**
 * CV-specific make/model item returned under each Vehicle Class key in
 * `GET /vehicles_insurers_mappings/make_model_class/list_make_model_class`.
 */
@Immutable
data class CvMakeModelItem(
    val vehicleClass: String,
    val make: String,
    val model: String
) {
    val key: String
        get() = "${vehicleClass}_${make}_${model}".uppercase()

    val displayName: String
        get() = "$make, $model"
}

/**
 * CV-specific variant model holding `Gross_Vehicle_Weight`, `Cubic_Capacity`,
 * `Seating_Capacity`, `Product_Type` (`GCV`/`PCV`), `Product_Sub_Category_Code`
 * (`vehicle_class_code`), and `BODY_TYPE`.
 */
@Immutable
data class CvVariant(
    val vehicleId: Int,
    val modelId: String,
    val makeName: String,
    val modelName: String,
    val variantName: String,
    val fuelName: String,
    val cubicCapacity: Int = 0,
    val grossVehicleWeight: Int = 0,
    val seatingCapacity: Int = 0,
    val exShowroomPrice: Int = 0,
    val productType: String = "",
    val subCategoryCode: Int = 0,
    val subCategoryClassCode: Int = 0,
    val subCategoryClassName: String = "",
    val bodyType: String = "",
    val numberOfWheels: Int = 0
) {
    /**
     * Exact CV variant format from PolicyBoss web:
     * - With CC + GVW + SC: `2850MM WB BSVI (3839CC, 11200GVW, 3 SC)`
     * - With CC = 0 (e.g., Tanker): `CT TANKER (16200GVW, 2 SC)`
     */
    val displayLabel: String
        get() {
            val specs = buildList {
                if (cubicCapacity > 0) add("${cubicCapacity}CC")
                if (grossVehicleWeight > 0) add("${grossVehicleWeight}GVW")
                if (seatingCapacity > 0) add("$seatingCapacity SC")
            }.joinToString(", ")
            return if (specs.isNotBlank()) "$variantName ($specs)" else variantName
        }

    /** Exact CV Quotes top dropdown label: `CT TANKER (16200 GVW)` or `LE 8 SEATER (8 SC)`. */
    val quotesDropdownLabel: String
        get() = when {
            grossVehicleWeight > 0 -> "$variantName ($grossVehicleWeight GVW)"
            cubicCapacity > 0 -> "$variantName (${cubicCapacity} CC)"
            seatingCapacity > 0 -> "$variantName ($seatingCapacity SC)"
            else -> variantName
        }

    /** Combined parent display: `ASHOK LEYLAND, 1613, DIESEL, CT TANKER (16200GVW, 2 SC)`. */
    val combinedLabel: String
        get() = listOf(makeName, modelName, fuelName, displayLabel)
            .filter { it.isNotBlank() }
            .joinToString(", ")

    val resolvedVehicleClassSlug: String
        get() = when {
            productType.equals("GCV", ignoreCase = true) -> "gcv"
            productType.equals("PCV", ignoreCase = true) -> "pcv"
            else -> ""
        }

    val resolvedSubClassSlug: String
        get() = CvVehicleClassDefaults.resolveSubClassSlug(
            productType = productType,
            subCategoryClassName = subCategoryClassName,
            subCategoryCode = subCategoryCode
        )
}

@Immutable
data class CvVariantCatalog(
    val fuels: List<String> = emptyList(),
    val variants: List<CvVariant> = emptyList()
)

object CvVehicleClassDefaults {
    /** Exact 11 CV Vehicle Classes observed on PolicyBoss CV web flow (`list_make_model_class`). */
    val allClasses: List<String> = listOf(
        "Passenger Carrying Rickshaw",
        "Goods Carrying Rickshaw",
        "Pick Up Van",
        "Truck",
        "Tanker",
        "Dumper Tipper",
        "Trailer",
        "Goods Carrying Tractor",
        "School Bus",
        "Other Bus",
        "Taxi"
    )

    private val pcvClasses: Set<String> = setOf(
        "Passenger Carrying Rickshaw",
        "School Bus",
        "Other Bus",
        "Taxi"
    )

    fun isPcvClass(vehicleClass: String): Boolean =
        pcvClasses.any { it.equals(vehicleClass.trim(), ignoreCase = true) }

    fun expectedProductTypeFor(vehicleClass: String): String? = when {
        vehicleClass.isBlank() -> null
        isPcvClass(vehicleClass) -> "PCV"
        else -> "GCV"
    }

    const val GCV_OTHER_THAN_3W = "gcv_public_otthw"
    const val GCV_3W = "gcv_public_thwpc"
    const val PCV_4W_UP_TO_6 = "pcv_fw_lt6pass"
    const val PCV_4W_ABOVE_6 = "pcv_fw_gt6pass"
    const val PCV_3W_UP_TO_6 = "pcv_thw_lt6pass"
    const val PCV_3W_6_TO_17 = "pcv_thw_between6to17pass"
    const val PCV_2W = "pcv_tw"

    /**
     * Website code of the class name sent by the server (`A1 Public Other than 3W`, `C1B 3W`, ...).
     * Blank for a name the website does not know, so the previous code is kept; with no name at all
     * the most common class of the product type is used, as before.
     */
    fun resolveSubClassSlug(
        productType: String,
        subCategoryClassName: String,
        subCategoryCode: Int
    ): String {
        val name = subCategoryClassName.trim().uppercase()
        val code = name.substringBefore(' ')
        val isGoods = productType.trim().equals("GCV", ignoreCase = true) ||
            (productType.isBlank() && subCategoryCode == 24)
        val isPassenger = productType.trim().equals("PCV", ignoreCase = true) ||
            (productType.isBlank() && subCategoryCode == 41)
        return when {
            code == "A1" -> GCV_OTHER_THAN_3W
            code == "A3" -> GCV_3W
            code == "C1A" -> PCV_4W_UP_TO_6
            code == "C1B" -> PCV_3W_UP_TO_6
            code == "C2" -> PCV_4W_ABOVE_6
            code == "C3" -> PCV_3W_6_TO_17
            code == "C4" -> PCV_2W
            isGoods && name.isBlank() -> GCV_OTHER_THAN_3W
            isPassenger && name.isBlank() -> PCV_4W_UP_TO_6
            else -> ""
        }
    }
}
