package com.policyboss.policybosspro.feature.cvInsurance.model

import androidx.compose.runtime.Immutable
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain

/**
 * CV-enriched result of `POST quote/vehicle_info_user`, preserving Car/Bike DTOs untouched while
 * extracting `Vehicle_Matches` CV metadata (GVW, SC, Product_Type, class code) plus Vahan GVW/PUCC.
 */
@Immutable
data class CvVehicleInfoLookupResult(
    val domain: VehicleInfoDomain,
    val matchedVariant: CvVariant? = null,
    val vahanGvw: Int = 0,
    val subProduct: String = "",
    val puccNumber: String = "",
    val puccEndDate: String = ""
)

/**
 * Input built from the Renew / With-Number CV flow to initiate Commercial Vehicle quotes.
 */
data class CvRenewPremiumInput(
    val vehicle: VehicleInfoDomain,
    val customerName: String,
    val ownershipType: OwnershipType,
    val policyType: CvPolicyType,
    val ncbPercent: String,
    val policyExpiryDate: String,
    val previousInsurerId: String,
    val hasClaim: Boolean = false,
    val hasExistingPolicy: Boolean = true,
    val crn: Long = 0,
    val prevCrn: Long? = null,
    val searchReferenceNumber: String = "",
    val vehicleClass: String = "",
    val vehicleSubClass: String = "",
    val vehicleClassCode: Int? = null,
    val vehicleSubClassType: String = "",
    val grossVehicleWeight: Int = 0,
    val vahanGvw: Int = 0,
    val puccNumber: String = "",
    val puccEndDate: String = "",
    val isPaOd: Boolean = true,
    val paOwnerDriverSi: Int = 1_500_000,
    val isOptedStandaloneCpa: Boolean = true,
    val isLlpd: Boolean = false,
    val paPaidDriverSi: String = "0",
    val isTppd: Boolean = false,
    val paUnnamedPassengerSi: String = "0",
    val electricalAccessory: Int = 0,
    val nonElectricalAccessory: Int = 0,
    val vehicleExpectedIdv: Int = 0,
    val isIdvExplicitlyChanged: Boolean = false,
    val addonApplied: Boolean = false,
    val selectedAddons: List<String> = emptyList(),
    val isAntitheftFit: Boolean = false,
    val otherUse: Boolean = false,
    val ownPremises: Boolean = false,
    val voluntaryDeductible: String = "0",
    val imt23: Boolean = false,
    val cleanerLl: Boolean = false,
    val coolieLl: Boolean = false,
    val conductorLl: Boolean = false,
    val empPa: Boolean = false,
    val geographicalAreaExt: Boolean = false,
    val additionalTowing: Boolean = false,
    val fibreGlassTankFitted: Boolean = false
)

data class NewCvVehicle(
    val variantId: Int,
    val rtoId: Int,
    val rtoCode: String,
    val registrationDate: String,
    val manufacturingMonth: String,
    val manufacturingYear: String,
    val fuelType: String = "DIESEL",
    val vehicleClass: String = "",
    val vehicleSubClass: String = "",
    val vehicleClassCode: Int? = null,
    val vehicleSubClassType: String = ""
)

/**
 * Input built from the New CV (`vehicle_insurance_type = "new"`) form.
 */
data class NewCvPremiumInput(
    val vehicle: NewCvVehicle,
    val customerName: String,
    val ownershipType: OwnershipType,
    val policyType: CvPolicyType,
    val crn: Long = 0,
    val prevCrn: Long? = null,
    val searchReferenceNumber: String = "",
    val isPaOd: Boolean = false,
    val isInitialLandingCall: Boolean = true,
    val paOwnerDriverSi: Int = 1_500_000,
    val isOptedStandaloneCpa: Boolean = true,
    val isLlpd: Boolean = false,
    val paPaidDriverSi: String = "0",
    val isTppd: Boolean = false,
    val paUnnamedPassengerSi: String = "0",
    val electricalAccessory: Int = 0,
    val nonElectricalAccessory: Int = 0,
    val vehicleExpectedIdv: Int = 0,
    val isIdvExplicitlyChanged: Boolean = false,
    val addonApplied: Boolean = false,
    val selectedAddons: List<String> = emptyList(),
    val isAntitheftFit: Boolean = false,
    val otherUse: Boolean = false,
    val ownPremises: Boolean = false,
    val voluntaryDeductible: String = "0",
    val imt23: Boolean = false,
    val cleanerLl: Boolean = false,
    val coolieLl: Boolean = false,
    val conductorLl: Boolean = false,
    val empPa: Boolean = false,
    val geographicalAreaExt: Boolean = false,
    val additionalTowing: Boolean = false,
    val fibreGlassTankFitted: Boolean = false
)
