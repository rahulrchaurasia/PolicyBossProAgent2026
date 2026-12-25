package com.policyboss.policybosspro.feature.bikeInsurance.model

import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain

/**
 * Input built from the Renew / With-Number Bike flow to initiate Two-Wheeler quotes.
 */
data class BikeRenewPremiumInput(
    val vehicle: VehicleInfoDomain,
    val customerName: String,
    val ownershipType: OwnershipType,
    val policyType: BikePolicyType,
    val ncbPercent: String,
    val policyExpiryDate: String,
    val previousInsurerId: String,
    val tpInsurerId: String,
    val hasExistingPolicy: Boolean = true,
    val hasClaim: Boolean = false,
    val crn: Long = 0,
    val prevCrn: Long? = null,
    val searchReferenceNumber: String = "",
    val isPaOd: Boolean = false,
    val paOwnerDriverSi: Int = 1_500_000,
    val isOptedStandaloneCpa: Boolean = true,
    val isBundleCpaRsa: Boolean = false,
    val isZextraPlus: Boolean = false,
    val isZextraPaymentDone: Boolean = false,
    val quoteZextraSwitch: Boolean = false,
    val quoteInsurerCpa: Boolean = false,
    val quoteNoCpa: Boolean = false,
    val isLlOccupants: Boolean = false,
    val isPaOccupants: Boolean = false,
    val paUnnamedPassengerSi: String = "0",
    val electricalAccessory: Int = 0,
    val nonElectricalAccessory: Int = 0,
    val vehicleExpectedIdv: Int = 0,
    val isIdvExplicitlyChanged: Boolean = false,
    val addonApplied: Boolean = false,
    val isAntitheftFit: Boolean = false,
    val voluntaryDeductible: String = "0"
)

data class NewBikeVehicle(
    val variantId: Int,
    val rtoId: Int,
    val rtoCode: String,
    val registrationDate: String,
    val manufacturingMonth: String,
    val manufacturingYear: String,
    val fuelType: String = "PETROL"
)

/**
 * Input built from the New Bike (`vehicle_insurance_type = "new"`) form.
 */
data class NewBikePremiumInput(
    val vehicle: NewBikeVehicle,
    val customerName: String,
    val permanentPincode: String = "",
    val ownershipType: OwnershipType,
    val policyType: BikePolicyType,
    val tpInsurerId: String = "",
    val crn: Long = 0,
    val prevCrn: Long? = null,
    val searchReferenceNumber: String = "",
    val isPaOd: Boolean = false,
    val paOwnerDriverSi: Int = 1_500_000,
    val isOptedStandaloneCpa: Boolean = true,
    val isBundleCpaRsa: Boolean = false,
    val isZextraPlus: Boolean = false,
    val isZextraPaymentDone: Boolean = false,
    val quoteZextraSwitch: Boolean = false,
    val quoteInsurerCpa: Boolean = false,
    val quoteNoCpa: Boolean = false,
    val isLlOccupants: Boolean = false,
    val isPaOccupants: Boolean = false,
    val paUnnamedPassengerSi: String = "0",
    val electricalAccessory: Int = 0,
    val nonElectricalAccessory: Int = 0,
    val vehicleExpectedIdv: Int = 0,
    val isIdvExplicitlyChanged: Boolean = false,
    val addonApplied: Boolean = false,
    val isAntitheftFit: Boolean = false,
    val voluntaryDeductible: String = "0"
)
