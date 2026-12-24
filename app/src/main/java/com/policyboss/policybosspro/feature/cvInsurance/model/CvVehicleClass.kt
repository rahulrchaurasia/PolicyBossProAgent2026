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

    fun resolveSubClassSlug(
        productType: String,
        subCategoryClassName: String,
        subCategoryCode: Int
    ): String {
        val typeUpper = productType.trim().uppercase()
        val classUpper = subCategoryClassName.trim().uppercase()
        val isOtherThan3W = classUpper.contains("OTHER THAN 3W") ||
            classUpper.contains("OTHER THAN THREE") ||
            classUpper.contains("OTTHW")
        val is3W = !isOtherThan3W && (
            classUpper.contains("3W") ||
                classUpper.contains("THREE WHEELER") ||
                classUpper.contains("3 WHEELER") ||
                classUpper.contains("RICKSHAW")
            )
        return when {
            typeUpper == "GCV" && classUpper.contains("PRIVATE") && is3W -> "gcv_private_3w"
            typeUpper == "GCV" && classUpper.contains("PRIVATE") -> "gcv_private_otthw"
            typeUpper == "GCV" && is3W -> "gcv_public_3w"
            typeUpper == "GCV" -> "gcv_public_otthw"
            typeUpper == "PCV" && is3W -> "pcv_3w"
            typeUpper == "PCV" && (classUpper.contains("BUS") || classUpper.contains("C4")) -> "pcv_bus"
            typeUpper == "PCV" -> "pcv_taxi"
            subCategoryCode == 24 -> "gcv_public_otthw"
            subCategoryCode == 41 -> "pcv_taxi"
            else -> ""
        }
    }
}
