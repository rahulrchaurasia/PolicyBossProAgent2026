package com.policyboss.policybosspro.feature.cvInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.feature.cvInsurance.data.api.CvInsuranceApi
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Request body for Commercial Vehicle `POST quote/premium_initiate` (`product_id = 12`).
 *
 * Matches exact JSON keys & types captured in `docs/cv_insurance_spec.md`:
 * - `vehicle_insurance_type`: `"new"` or `"renew"`
 * - `vehicle_insurance_subtype`: `"1CH_0TP"` (Comprehensive) or `"0CH_1TP"` (TP Only)
 * - `pa_owner_driver_si`: JSON `JsonElement` (`"100000"` string on initial New CV, `1500000` int on quote re-init)
 * - `prev_insurer_id`: JSON `JsonElement` (`"0"` on New CV, int e.g. `18` on Renew CV)
 * - `vehicle_expected_idv`: JSON int `0` by default, string `"<idv>"` when custom IDV applied
 * - CV-specific cover flags: `imt23`, `cleaner_ll`, `coolie_ll`, `conductor_ll`, `emp_pa`,
 *   `own_premises`, `other_use`, `geographicalareaext`, `additionaltowing`, `fibreglasstankfitted`,
 *   `fairing_paying_passenger`, `non_fairing_paying_passenger`
 * - CV classification: `vehicle_class`, `vehicle_sub_class`, `vehicle_class_code`, `vehicle_sub_class_type`
 * - No Zextra Switch / Zextra Plus on CV.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CvPremiumInitiateRequest(
    @SerialName("product_id") val productId: Int = CvInsuranceApi.CV_PRODUCT_ID,
    @SerialName("vehicle_id") val vehicleId: Int,
    @SerialName("rto_id") val rtoId: Int,
    @SerialName("vehicle_insurance_type") val vehicleInsuranceType: String = "renew",
    @SerialName("vehicle_registration_date") val vehicleRegistrationDate: String,
    @SerialName("vehicle_manf_date") val vehicleManfDate: String,
    @SerialName("policy_expiry_date") val policyExpiryDate: String = "",
    @SerialName("prev_insurer_id") val prevInsurerId: JsonElement = JsonPrimitive("0"),
    @SerialName("vehicle_registration_type") val vehicleRegistrationType: String = "individual",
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
    @SerialName("is_external_bifuel") val isExternalBifuel: String = NO,
    @SerialName("is_aai_member") val isAaiMember: String = NO,
    @SerialName("fuel_type") val fuelType: String = "DIESEL",
    @SerialName("external_bifuel_type") val externalBifuelType: String = "",
    @SerialName("external_bifuel_value") val externalBifuelValue: String = "0",
    @SerialName("pa_owner_driver_si") val paOwnerDriverSi: JsonElement = JsonPrimitive("100000"),
    @SerialName("is_pa_od") val isPaOd: String = NO,
    @SerialName("is_having_valid_dl") val isHavingValidDl: String = NO,
    @SerialName("is_opted_standalone_cpa") val isOptedStandaloneCpa: String = YES,
    @SerialName("pa_paid_driver_si") val paPaidDriverSi: String = "0",
    @SerialName("pa_unnamed_passenger_si") val paUnnamedPassengerSi: String = "0",
    @SerialName("is_ll_occupants") val isLlOccupants: String = NO,
    @SerialName("is_pa_occupants") val isPaOccupants: String = NO,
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
    @SerialName("pay_as_you_drive") val payAsYouDrive: String = NO,
    @SerialName("is_garage_benefit") val isGarageBenefit: String = NO,
    @SerialName("insured_no_of_kms") val insuredNoOfKms: String = "0",
    @SerialName("odometer_red") val odometerRed: Int = 0,
    @SerialName("pucc_end_date") val puccEndDate: String = "",
    @SerialName("pucc_number") val puccNumber: String = "",
    @SerialName("customer_name") val customerName: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("permanent_pincode") val permanentPincode: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("previous_policy_number") val previousPolicyNumber: String? = null,
    // --- CV-specific covers & classification ---
    @SerialName("imt23") val imt23: String = NO,
    @SerialName("non_fairing_paying_passenger") val nonFairingPayingPassenger: String = NO,
    @SerialName("fairing_paying_passenger") val fairingPayingPassenger: String = NO,
    @SerialName("other_use") val otherUse: String = NO,
    @SerialName("own_premises") val ownPremises: String = NO,
    @SerialName("emp_pa") val empPa: String = NO,
    @SerialName("conductor_ll") val conductorLl: String = NO,
    @SerialName("coolie_ll") val coolieLl: String = NO,
    @SerialName("cleaner_ll") val cleanerLl: String = NO,
    @SerialName("geographicalareaext") val geographicalareaext: String = NO,
    @SerialName("additionaltowing") val additionaltowing: String = NO,
    @SerialName("fibreglasstankfitted") val fibreglasstankfitted: String = NO,
    /** Sent only once Royal Sundaram has quoted, as on the website. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("mudguard") val mudguard: String? = null,
    @SerialName("vehicle_sub_class") val vehicleSubClass: String = "",
    @SerialName("vehicle_class") val vehicleClass: String = "",
    @SerialName("vehicle_class_code") val vehicleClassCode: Int? = null,
    @SerialName("vehicle_sub_class_type") val vehicleSubClassType: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("selected_addons") val selectedAddons: List<String>? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("vahan_source") val vahanSource: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("vahan_full") val vahanFull: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("match_vehicle_full") val matchVehicleFull: String? = null
) {
    companion object {
        const val YES = "yes"
        const val NO = "no"
    }
}
