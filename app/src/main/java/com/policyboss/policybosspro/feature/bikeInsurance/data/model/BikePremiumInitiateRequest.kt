package com.policyboss.policybosspro.feature.bikeInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.feature.bikeInsurance.data.api.BikeInsuranceApi
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Request body for Two-Wheeler `POST quote/premium_initiate` (`product_id = 10`).
 *
 * Matches the exact keys and JSON types captured from the live Bike web flow in
 * `docs/bike_insurance_spec.md`:
 * - `vehicle_insurance_type`: `"new"` or `"renew"`
 * - `vehicle_insurance_subtype`: `1CH_4TP` / `0CH_5TP` / `1OD_0TP` (new); `1CH_0TP` / `0CH_1TP` / `1OD_0TP` (renew)
 * - Bike occupant covers (`is_ll_occupants`, `is_pa_occupants`, `pa_unnamed_passenger_si`)
 * - Helmet cover (`is_helmet_cover`, `helmet_cover_si`)
 * - `tp_insurer_id`: JSON int (e.g. `1`) in `1OD_0TP` when selected, omitted otherwise
 * - `vehicle_expected_idv`: JSON int `0` by default, JSON string `"90000"` when custom IDV is applied
 * - `permanent_pincode`: JSON string (e.g. `"400001"`) on New Bike `1CH_4TP`; omitted on `0CH_5TP` / `1OD_0TP`
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BikePremiumInitiateRequest(
    @SerialName("product_id") val productId: Int = BikeInsuranceApi.BIKE_PRODUCT_ID,
    @SerialName("vehicle_id") val vehicleId: Int,
    @SerialName("rto_id") val rtoId: Int,
    @SerialName("vehicle_insurance_type") val vehicleInsuranceType: String = "renew",
    @SerialName("vehicle_registration_date") val vehicleRegistrationDate: String,
    @SerialName("vehicle_manf_date") val vehicleManfDate: String,
    @SerialName("policy_expiry_date") val policyExpiryDate: String,
    @SerialName("prev_insurer_id") val prevInsurerId: JsonElement = JsonPrimitive("0"),
    @SerialName("vehicle_registration_type") val vehicleRegistrationType: String,
    @SerialName("vehicle_ncb_current") val vehicleNcbCurrent: String = "0",
    @SerialName("is_claim_exists") val isClaimExists: String = NO,
    @SerialName("is_ownership_transfer") val isOwnershipTransfer: String = NO,
    @SerialName("method_type") val methodType: String = "Premium",
    @SerialName("execution_async") val executionAsync: String = YES,
    @SerialName("electrical_accessory") val electricalAccessory: Int = 0,
    @SerialName("non_electrical_accessory") val nonElectricalAccessory: Int = 0,
    @SerialName("is_fastlane_rto") val isFastlaneRto: String = NO,
    @SerialName("registration_no") val registrationNo: String = "",
    @SerialName("regno_rtocode") val regnoRtoCode: String = "",
    @SerialName("is_llpd") val isLlpd: String = NO,
    @SerialName("is_ll_emp") val isLlEmp: String = NO,
    @SerialName("is_antitheft_fit") val isAntitheftFit: String = NO,
    @SerialName("is_garage_benefit") val isGarageBenefit: String = NO,
    @SerialName("pay_as_you_drive") val payAsYouDrive: String = NO,
    @SerialName("odometer_red") val odometerRed: Int = 0,
    @SerialName("insured_no_of_kms") val insuredNoOfKms: String = "0",
    @SerialName("is_external_bifuel") val isExternalBifuel: String = NO,
    @SerialName("is_aai_member") val isAaiMember: String = NO,
    @SerialName("fuel_type") val fuelType: String = "PETROL",
    @SerialName("external_bifuel_type") val externalBifuelType: String = "",
    @SerialName("external_bifuel_value") val externalBifuelValue: String = "0",
    @SerialName("pa_owner_driver_si") val paOwnerDriverSi: Int = 1_500_000,
    @SerialName("is_pa_od") val isPaOd: String = NO,
    @SerialName("is_bundle_cpa_rsa") val isBundleCpaRsa: String = NO,
    @SerialName("is_zextra_payment_done") val isZextraPaymentDone: String = NO,
    @SerialName("is_zextra_plus") val isZextraPlus: String = NO,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("zextra_udid") val zextraUdid: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("od_policy_crn") val odPolicyCrn: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("od_policy_udid") val odPolicyUdid: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("od_policy_srn") val odPolicySrn: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("insurer_selected") val insurerSelected: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("quote_zextra_switch") val quoteZextraSwitch: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("quote_insurer_cpa") val quoteInsurerCpa: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("quote_no_cpa") val quoteNoCpa: String? = null,
    @SerialName("is_having_valid_dl") val isHavingValidDl: String = NO,
    @SerialName("is_opted_standalone_cpa") val isOptedStandaloneCpa: String = YES,
    @SerialName("pa_paid_driver_si") val paPaidDriverSi: String = "0",
    @SerialName("is_ll_occupants") val isLlOccupants: String = NO,
    @SerialName("is_pa_occupants") val isPaOccupants: String = NO,
    @SerialName("pa_unnamed_passenger_si") val paUnnamedPassengerSi: String = "0",
    @SerialName("first_name") val firstName: String = "NO",
    @SerialName("middle_name") val middleName: String = "",
    @SerialName("last_name") val lastName: String = "NAME",
    @SerialName("mobile") val mobile: String = "9999999999",
    @SerialName("email") val email: String = "abc@gmail.com",
    @SerialName("crn") val crn: Long = 0,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("prev_crn") val prevCrn: Long? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("search_reference_number") val searchReferenceNumber: String? = null,
    @SerialName("ss_id") val ssId: Int = 0,
    @SerialName("sub_fba_id") val subFbaId: Int = 0,
    @SerialName("client_id") val clientId: Int = 2,
    @SerialName("fba_id") val fbaId: Int = 0,
    @SerialName("geo_lat") val geoLat: Double = 0.0,
    @SerialName("geo_long") val geoLong: Double = 0.0,
    @SerialName("agent_source") val agentSource: String = "",
    @SerialName("app_version") val appVersion: String,
    @SerialName("vehicle_insurance_subtype") val vehicleInsuranceSubtype: String,
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY,
    @SerialName("is_breakin") val isBreakin: String = NO,
    @SerialName("is_inspection_done") val isInspectionDone: String = NO,
    @SerialName("is_policy_exist") val isPolicyExist: String = NO,
    @SerialName("is_tp_policy_exists") val isTpPolicyExists: String = NO,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_recommended_vehicle") val isRecommendedVehicle: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("posp_erp_id") val pospErpId: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("quote_od_discount") val quoteOdDiscount: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("od_disc_perc") val odDiscPerc: Int? = null,
    @SerialName("client_name") val clientName: String = "PolicyBoss",
    @SerialName("udid") val udid: String = "",
    @SerialName("ui_source") val uiSource: String = "UI24",
    @SerialName("is_financed") val isFinanced: String = NO,
    @SerialName("is_oslc") val isOslc: String = NO,
    @SerialName("oslc_si") val oslcSi: Int = 0,
    @SerialName("ip_address") val ipAddress: String = "",
    @SerialName("ip_city_state") val ipCityState: String = "",
    @SerialName("is_helmet_cover") val isHelmetCover: String = NO,
    @SerialName("helmet_cover_si") val helmetCoverSi: Int = 0,
    @SerialName("search_from") val searchFrom: String = "diy",
    @SerialName("is_quick_quote") val isQuickQuote: String = NO,
    @SerialName("chassis_number") val chassisNumber: String = "",
    @SerialName("engin_number") val enginNumber: String = "",
    @SerialName("is_fastlane_manufacture") val isFastlaneManufacture: String = NO,
    @SerialName("is_fastlane_registration") val isFastlaneRegistration: String = NO,
    @SerialName("visitor_id") val visitorId: String = "",
    @SerialName("addon_applied") val addonApplied: String = NO,
    @SerialName("vehicle_expected_idv") val vehicleExpectedIdv: JsonElement = JsonPrimitive(0),
    @SerialName("voluntary_deductible") val voluntaryDeductible: String = "0",
    @SerialName("is_tppd") val isTppd: String = NO,
    @SerialName("pucc_end_date") val puccEndDate: String = "",
    @SerialName("pucc_number") val puccNumber: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("tp_insurer_id") val tpInsurerId: JsonElement? = null,
    @SerialName("customer_name") val customerName: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("permanent_pincode") val permanentPincode: String? = null,
    @SerialName("previous_policy_number") val previousPolicyNumber: String = "",
    @SerialName("vahan_cc_min") val vahanCcMin: Int = 0,
    @SerialName("vahan_cc_max") val vahanCcMax: Int = 0,
    @SerialName("vahan_cc_normal") val vahanCcNormal: Int = 0,
    @SerialName("vahan_cc_slab") val vahanCcSlab: String = "",
    @SerialName("vahan_source") val vahanSource: String = "",
    @SerialName("vahan_full") val vahanFull: String = "",
    @SerialName("match_vehicle_full") val matchVehicleFull: String = ""
) {
    companion object {
        const val YES = "yes"
        const val NO = "no"
    }
}
