package com.policyboss.policybosspro.feature.carInsurance.data.model

import com.policyboss.policybosspro.core.network.NetworkConstants
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for `POST quote/premium_initiate`.
 *
 * Vehicle values come from the `quote/vehicle_info_user` lookup, user choices from the form;
 * everything else is a fixed default. JSON types (string vs number) match the backend contract.
 * Built by `buildPremiumInitiateRequest` in `PremiumInitiateRequestMapper.kt`.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class PremiumInitiateRequest(
    @SerialName("product_id") val productId: Int = VehicleInfoRequest.CAR_PRODUCT_ID,
    @SerialName("vehicle_id") val vehicleId: Int,
    @SerialName("rto_id") val rtoId: Int,
    @SerialName("vehicle_insurance_type") val vehicleInsuranceType: String = "renew",
    @SerialName("vehicle_registration_date") val vehicleRegistrationDate: String,
    @SerialName("vehicle_manf_date") val vehicleManfDate: String,
    @SerialName("policy_expiry_date") val policyExpiryDate: String,
    @SerialName("prev_insurer_id") val prevInsurerId: Int,
    @SerialName("vehicle_registration_type") val vehicleRegistrationType: String,
    @SerialName("vehicle_ncb_current") val vehicleNcbCurrent: String,
    @SerialName("is_claim_exists") val isClaimExists: String,
    @SerialName("is_ownership_transfer") val isOwnershipTransfer: String = NO,
    @SerialName("method_type") val methodType: String = "Premium",
    @SerialName("execution_async") val executionAsync: String = YES,
    @SerialName("electrical_accessory") val electricalAccessory: Int = 0,
    @SerialName("non_electrical_accessory") val nonElectricalAccessory: Int = 0,
    @SerialName("is_fastlane_rto") val isFastlaneRto: String,
    @SerialName("registration_no") val registrationNo: String,
    @SerialName("regno_rtocode") val regnoRtoCode: String,
    @SerialName("is_llpd") val isLlpd: String = NO,
    @SerialName("is_ll_occupants") val isLlOccupants: String = NO,
    @SerialName("is_pa_occupants") val isPaOccupants: String = NO,
    @SerialName("is_antitheft_fit") val isAntitheftFit: String = NO,
    @SerialName("is_garage_benefit") val isGarageBenefit: String = NO,
    @SerialName("pay_as_you_drive") val payAsYouDrive: String = NO,
    @SerialName("odometer_red") val odometerRed: Int = 0,
    @SerialName("insured_no_of_kms") val insuredNoOfKms: String = "0",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_external_bifuel") val isExternalBifuel: String? = null,
    @SerialName("is_aai_member") val isAaiMember: String = NO,
    @SerialName("fuel_type") val fuelType: String,
    @SerialName("external_bifuel_type") val externalBifuelType: String = "",
    @SerialName("external_bifuel_value") val externalBifuelValue: String = "0",
    @SerialName("pa_owner_driver_si") val paOwnerDriverSi: Int = 1_500_000,
    @SerialName("is_pa_od") val isPaOd: String = NO,
    @SerialName("is_having_valid_dl") val isHavingValidDl: String = NO,
    @SerialName("is_opted_standalone_cpa") val isOptedStandaloneCpa: String = YES,
    @SerialName("is_bundle_cpa_rsa") val isBundleCpaRsa: String = NO,
    @SerialName("is_zextra_payment_done") val isZextraPaymentDone: String = NO,
    @SerialName("pa_paid_driver_si") val paPaidDriverSi: String = "0",
    @SerialName("first_name") val firstName: String,
    @SerialName("middle_name") val middleName: String,
    @SerialName("mobile") val mobile: String = "9999999999",
    @SerialName("email") val email: String = "abc@gmail.com",
    @SerialName("crn") val crn: Long = 0,
    /**
     * Same value as [crn] once a CRN exists; 0 for a variant change. Null is LEFT OUT of the
     * JSON (first quote, new search).
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("prev_crn") val prevCrn: Long? = null,
    /**
     * Previous response's `Summary.Request_Unique_Id`. Null is LEFT OUT of the JSON (new search,
     * variant change); the app Json sends nulls explicitly, hence [EncodeDefault.Mode.NEVER].
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("search_reference_number") val searchReferenceNumber: String? = null,
    @SerialName("ss_id") val ssId: Int,
    @SerialName("sub_fba_id") val subFbaId: Int = 0,
    @SerialName("client_id") val clientId: Int = 2,
    @SerialName("fba_id") val fbaId: Int = 0,
    @SerialName("geo_lat") val geoLat: Int = 0,
    @SerialName("geo_long") val geoLong: Int = 0,
    @SerialName("agent_source") val agentSource: String = "",
    @SerialName("app_version") val appVersion: String,
    @SerialName("vehicle_insurance_subtype") val vehicleInsuranceSubtype: String,
    @SerialName("secret_key") val secretKey: String = NetworkConstants.SECRET_KEY,
    @SerialName("client_key") val clientKey: String = NetworkConstants.CLIENT_KEY,
    @SerialName("is_breakin") val isBreakin: String,
    @SerialName("is_inspection_done") val isInspectionDone: String = NO,
    @SerialName("is_policy_exist") val isPolicyExist: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_tp_policy_exists") val isTpPolicyExists: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_ll_emp") val isLlEmp: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("is_recommended_vehicle") val isRecommendedVehicle: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("posp_erp_id") val pospErpId: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("quote_od_discount") val quoteOdDiscount: String? = null,
    @SerialName("client_name") val clientName: String = "PolicyBoss",
    @SerialName("udid") val udid: String = "",
    @SerialName("last_name") val lastName: String,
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
    @SerialName("chassis_number") val chassisNumber: String,
    @SerialName("engin_number") val enginNumber: String,
    @SerialName("is_fastlane_manufacture") val isFastlaneManufacture: String,
    @SerialName("is_fastlane_registration") val isFastlaneRegistration: String,
    @SerialName("visitor_id") val visitorId: String = "",
    @SerialName("addon_applied") val addonApplied: String = NO,
    @SerialName("zd_no_of_claim") val zdNoOfClaim: String = "0",
    @SerialName("vehicle_expected_idv") val vehicleExpectedIdv: Int = 0,
    @SerialName("pa_unnamed_passenger_si") val paUnnamedPassengerSi: String = "0",
    @SerialName("voluntary_deductible") val voluntaryDeductible: String = "0",
    @SerialName("is_tppd") val isTppd: String = NO,
    @SerialName("pucc_end_date") val puccEndDate: String = "",
    @SerialName("pucc_number") val puccNumber: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("tp_insurer_id") val tpInsurerId: Int? = null,
    @SerialName("customer_name") val customerName: String,
    @SerialName("permanent_pincode") val permanentPincode: String,
    @SerialName("previous_policy_number") val previousPolicyNumber: String,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("vahan_cc_min") val vahanCcMin: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("vahan_cc_max") val vahanCcMax: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("vahan_cc_normal") val vahanCcNormal: Int? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("vahan_cc_slab") val vahanCcSlab: String? = null,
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
