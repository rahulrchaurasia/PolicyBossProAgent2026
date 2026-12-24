package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.buildPremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.formatRegistrationNumber
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.splitCustomerName
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toDomain
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toNewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.vahanCcRange
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.toPremiumInitiateInput
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.ZeroDepClaimLimit
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import kotlinx.serialization.json.int
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertFalse
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PremiumInitiateRequestMapperTest {

    /** Trimmed copy of the live `vehicle_info_user` response for MH01BB0197. */
    private val vahanJson = """
        {
          "Registration_Number": "MH01BB0197", "Product_Id": 1, "Variant_Id": 6917, "Model_ID": 138,
          "Fuel_ID": 1, "Make_Name": "MARUTI", "Model_Name": "WAGON R", "Fuel_Type": "PETROL",
          "Variant_Name": "VXI+", "Seating_Capacity": 5, "Cubic_Capacity": "998",
          "Manufacture_Year": 2011, "Manufacture_Month": "Sep",
          "Chassis_Number": "MA3EWDE1S00330077", "Engin_Number": "K10BN7092461",
          "Registration_Date": "18/10/2011", "RTO_Code": 579, "RTO_Name": "Mumbai-Tardeo",
          "Permanent_Pincode": "415408", "Owner_Name": "VIJAYKUMAR PAWAR",
          "Pyp_Policy_Expiry_Date": "09/06/2030", "Pyp_Insurer_Name": "SBI GENERAL INS CO LTD",
          "Pyp_Insurer_Id": 17, "Pyp_Policy_Number": "POPMCAR00100050920",
          "FastlaneResponse_Obj": {
            "owner_name": "VIJAYKUMAR PAWAR", "maker_description": "MARUTI SUZUKI INDIA LTD",
            "maker_model": "MARUTI WAGON R VXI BSIV", "fuel_type": "PETROL", "cubic_capacity": "998",
            "registration_date": "2011-10-18", "manufacturing_date": "9/2011",
            "manufacturing_date_formatted": "2011-09"
          },
          "Source": "Surepass", "Result": "Success",
          "Vahan_Make": "MARUTI SUZUKI INDIA LTD", "Vahan_Model": "MARUTI WAGON R VXI BSIV",
          "Vahan_Variant": "NA", "Vahan_Fuel": "PETROL", "Vahan_Cubic_Capacity": 998,
          "Vahan_CC_Slab": "0_TO_1000", "Vehicle_Detail_Id": 6426386, "status": "Success"
        }
    """.trimIndent()

    private val today: LocalDate = LocalDate.of(2026, 11, 26)

    private val vehicle = testJson.decodeFromString(VehicleInfoResponseDto.serializer(), vahanJson)
        .toDomain("MH01BB0197")

    private fun formState(transform: NewCarUiState.() -> NewCarUiState = { this }): NewCarUiState =
        vehicle.toNewCarUiState(NewCarUiState()).transform()

    private fun build(state: NewCarUiState = formState()): PremiumInitiateRequest =
        buildPremiumInitiateRequest(state.toPremiumInitiateInput(vehicle), ssId = "150253", appVersion = "policyboss-1.5.6.1", today = today)

    @Test
    fun `crn is 0 for a new customer and the stored CRN otherwise`() {
        assertEquals(0L, build().crn)
        assertEquals(12738599L, build(formState { copy(requestCrn = 12738599) }).crn)
    }

    @Test
    fun `search_reference_number is left out when blank and sent when set`() {
        val blank = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), build()).jsonObject
        assertFalse(blank.containsKey("search_reference_number"))

        val srn = "SRN-AOJX0YKN-DWLM-XXB2-KTEL-5A2GOGC075PD_21135900"
        val set = testJson.encodeToJsonElement(
            PremiumInitiateRequest.serializer(),
            build(formState { copy(requestSearchReference = srn) })
        ).jsonObject
        assertEquals(JsonPrimitive(srn), set["search_reference_number"])
    }

    @Test
    fun `sample vahan response maps to the documented request values`() {
        val request = build()

        assertEquals(1, request.productId)
        assertEquals(6917, request.vehicleId)
        assertEquals(579, request.rtoId)
        assertEquals("2011-10-18", request.vehicleRegistrationDate)
        assertEquals("2011-09-01", request.vehicleManfDate)
        assertEquals("2030-06-09", request.policyExpiryDate)
        assertEquals(17, request.prevInsurerId)
        assertEquals("individual", request.vehicleRegistrationType)
        assertEquals("0", request.vehicleNcbCurrent)
        assertEquals("yes", request.isFastlaneRto)
        assertEquals("MH-01-BB-0197", request.registrationNo)
        assertEquals("MH-01", request.regnoRtoCode)
        assertEquals("PETROL", request.fuelType)
        assertEquals("VIJAYKUMAR", request.firstName)
        assertEquals("", request.middleName)
        assertEquals("PAWAR", request.lastName)
        assertEquals("VIJAYKUMAR PAWAR", request.customerName)
        assertEquals(150253, request.ssId)
        assertEquals(0, request.subFbaId)
        assertEquals("no", request.isTpPolicyExists)
        assertEquals(1_500_000, request.paOwnerDriverSi)
        assertEquals("policyboss-1.5.6.1", request.appVersion)
        assertEquals("1CH_0TP", request.vehicleInsuranceSubtype)
        assertEquals("MA3EWDE1S00330077", request.chassisNumber)
        assertEquals("K10BN7092461", request.enginNumber)
        assertEquals("yes", request.isFastlaneManufacture)
        assertEquals("yes", request.isFastlaneRegistration)
        assertEquals(null, request.tpInsurerId)
        assertEquals("415408", request.permanentPincode)
        assertEquals("POPMCAR00100050920", request.previousPolicyNumber)
        assertEquals(600, request.vahanCcMin)
        assertEquals(1000, request.vahanCcMax)
        assertEquals(998, request.vahanCcNormal)
        assertEquals("0_TO_1000", request.vahanCcSlab)
        assertEquals("Surepass", request.vahanSource)
        assertEquals("MARUTI SUZUKI INDIA LTD|MARUTI WAGON R VXI BSIV|PETROL|998CC", request.vahanFull)
        assertEquals("MARUTI|WAGON R|VXI+|PETROL|998 CC", request.matchVehicleFull)
    }

    @Test
    fun `serialized body keeps backend key names and value types`() {
        val json = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), build()).jsonObject

        assertEquals(6917, json.getValue("vehicle_id").jsonPrimitive.int)
        assertEquals(true, json.getValue("vehicle_ncb_current").jsonPrimitive.isString)
        assertEquals(0, json.getValue("crn").jsonPrimitive.int)
        assertEquals(1_500_000, json.getValue("pa_owner_driver_si").jsonPrimitive.int)
        assertEquals(150253, json.getValue("ss_id").jsonPrimitive.int)
        assertEquals(false, json.getValue("ss_id").jsonPrimitive.isString)
        assertEquals(0, json.getValue("sub_fba_id").jsonPrimitive.int)
        assertEquals(false, json.getValue("sub_fba_id").jsonPrimitive.isString)
        assertEquals(0, json.getValue("fba_id").jsonPrimitive.int)
        assertEquals(false, json.getValue("fba_id").jsonPrimitive.isString)
        assertEquals("no", json.getValue("is_tp_policy_exists").jsonPrimitive.content)
        assertEquals("yes", json.getValue("is_bundle_cpa_rsa").jsonPrimitive.content)
        assertEquals("no", json.getValue("is_zextra_payment_done").jsonPrimitive.content)
        assertEquals("yes", json.getValue("is_opted_standalone_cpa").jsonPrimitive.content)
        assertEquals("0", json.getValue("pa_paid_driver_si").jsonPrimitive.content)
        assertEquals("no", json.getValue("addon_applied").jsonPrimitive.content)
        assertEquals("no", json.getValue("is_pa_od").jsonPrimitive.content)
        assertEquals("renew", json.getValue("vehicle_insurance_type").jsonPrimitive.content)
        assertEquals("diy", json.getValue("search_from").jsonPrimitive.content)
        assertEquals(true, json.containsKey("g-recaptcha-response").not())
        assertEquals(true, json.containsKey("engin_number"))
    }

    @Test
    fun `expiry date drives only the breakin flag`() {
        val future = build()
        assertEquals("no", future.isBreakin)

        val todayRequest = build(formState { copy(policyExpiryDate = "26-Nov-2026") })
        assertEquals("no", todayRequest.isBreakin)

        val past = build(formState { copy(policyExpiryDate = "25-Nov-2026") })
        assertEquals("yes", past.isBreakin)
        assertEquals("no", past.isClaimExists)
        assertEquals("yes", past.isPolicyExist)
        assertEquals("2026-11-25", past.policyExpiryDate)
    }

    @Test
    fun `claim and existing-policy radios drive their flags`() {
        val claim = build(formState { copy(hasClaim = true, selectedNcb = DropdownOption("50", "50%")) })
        assertEquals("yes", claim.isClaimExists)
        assertEquals("50", claim.vehicleNcbCurrent)

        val noClaim = build(formState { copy(hasClaim = false) })
        assertEquals("no", noClaim.isClaimExists)

        val existing = build(formState { copy(hasExistingPolicy = true) })
        assertEquals("yes", existing.isPolicyExist)

        // Existing Policy = No (web parity): expiry = today - 91 days, breakin = yes, claim = yes, NCB = 0, prev_insurer_id = 0
        val noPolicy = build(formState { copy(hasExistingPolicy = false, hasClaim = false, selectedNcb = DropdownOption("25", "25%"), policyExpiryDate = "25-Nov-2026") })
        assertEquals(listOf("no", "yes", "yes"), listOf(noPolicy.isPolicyExist, noPolicy.isClaimExists, noPolicy.isBreakin))
        assertEquals("2026-08-27", noPolicy.policyExpiryDate)
        assertEquals(0, noPolicy.prevInsurerId)
        assertEquals("0", noPolicy.vehicleNcbCurrent)

        // Expired > 90 days ago (today = 2026-11-26, 2026-08-27 is 91 days ago): claim = yes, breakin = yes, NCB = 0
        val expiredOver90 = build(formState { copy(hasClaim = false, selectedNcb = DropdownOption("35", "35%"), policyExpiryDate = "27-Aug-2026") })
        assertEquals(listOf("yes", "yes", "yes"), listOf(expiredOver90.isPolicyExist, expiredOver90.isClaimExists, expiredOver90.isBreakin))
        assertEquals("0", expiredOver90.vehicleNcbCurrent)

        // TP Only has no claim question and always sends "yes"
        val tp = build(formState { copy(policyType = PolicyType.TP_ONLY, hasClaim = false) })
        assertEquals("yes", tp.isClaimExists)

        // OD keeps the radio value
        val odNoClaim = build(formState { copy(policyType = PolicyType.OD_ONLY, hasClaim = false) })
        assertEquals("no", odNoClaim.isClaimExists)
    }

    @Test
    fun `form choices map to registration type, ncb, subtype and tp insurer`() {
        val corporate = build(formState { copy(ownershipType = OwnershipType.COMPANY) })
        assertEquals("corporate", corporate.vehicleRegistrationType)
        assertEquals("no", corporate.isPaOd)

        val ncb = build(formState { copy(selectedNcb = DropdownOption("25", "25%")) })
        assertEquals("25", ncb.vehicleNcbCurrent)

        val od = build(formState { copy(policyType = PolicyType.OD_ONLY, selectedTpInsurer = DropdownOption("12", "ICICI")) })
        assertEquals("1OD_0TP", od.vehicleInsuranceSubtype)
        assertEquals(12, od.tpInsurerId)

        val tp = build(formState { copy(policyType = PolicyType.TP_ONLY) })
        assertEquals("0CH_1TP", tp.vehicleInsuranceSubtype)
        assertEquals(null, tp.tpInsurerId)
    }

    @Test
    fun `name splitting handles one, two and many words`() {
        assertEquals(Triple("VIJAYKUMAR", "", ""), splitCustomerName(" VIJAYKUMAR ").let { Triple(it.first, it.middle, it.last) })
        assertEquals(Triple("A", "", "B"), splitCustomerName("A  B").let { Triple(it.first, it.middle, it.last) })
        assertEquals(Triple("A", "B C", "D"), splitCustomerName("A B C D").let { Triple(it.first, it.middle, it.last) })
    }

    @Test
    fun `registration number and cc slab helpers`() {
        assertEquals("MH-01-BB-0197", formatRegistrationNumber("mh 01 bb 0197"))
        assertEquals("DL-03-C-1234", formatRegistrationNumber("DL3C1234"))
        assertEquals(1000 to 1500, vahanCcRange("1000_TO_1500"))
        assertEquals(1500 to null, vahanCcRange("1500_ABOVE"))
        assertEquals(0 to 0, vahanCcRange(""))
    }

    @Test
    fun `response without a search reference is rejected`() {
        fun parse(json: String) =
            testJson.decodeFromString(PremiumInitiateResponseDto.serializer(), json).toPremiumInitiateResult()

        assertNull(parse("""{"Msg":"error"}"""))
        assertNull(parse("""{"Summary":{"Request_Unique_Id":"","crn":0}}"""))
        // CRN is optional; the search reference is what the follow-up APIs need
        assertEquals("", parse("""{"Summary":{"Request_Unique_Id":"SRN-1"}}""")?.crn)
    }

    @Test
    fun `additional cover and addon filter fields map to exact premium_initiate parameters`() {
        val filterState = com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState(
            selectedAddOnIds = setOf("addon_zero_dep_cover", "addon_road_assist_cover"),
            selectedZeroDepClaimLimit = com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.ZeroDepClaimLimit.TWO_CLAIMS,
            selectedLiabilityCoverIds = setOf(
                "owner_driver_pa",
                "paid_driver_liability",
                "paid_driver_pa",
                "limited_tp_damage"
            ),
            selectedUnNamedPassengerCover = "₹ 50,000",
            electricalAccessoriesAmount = "10000",
            nonElectricalAccessoriesAmount = "12000"
        )
        val request = build(
            formState {
                copy(
                    cpaCoverageOption = com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.INSURER_CPA,
                    appliedQuoteFilter = filterState
                )
            }
        )

        assertEquals("yes", request.addonApplied)
        assertEquals("2", request.zdNoOfClaim)
        assertEquals("yes", request.isPaOd)
        assertEquals("yes", request.isLlpd)
        assertEquals("yes", request.isOptedStandaloneCpa)
        assertEquals("yes", request.isTppd)
        assertEquals("50000", request.paUnnamedPassengerSi)
        assertEquals(10000, request.electricalAccessory)
        assertEquals(12000, request.nonElectricalAccessory)
    }

    @Test
    fun `OD Only policy forces liability and passenger fields to defaults and sends accessories`() {
        val filterState = com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState(
            selectedLiabilityCoverIds = setOf("owner_driver_pa", "paid_driver_liability", "paid_driver_pa", "limited_tp_damage"),
            selectedUnNamedPassengerCover = "₹ 50,000",
            electricalAccessoriesAmount = "15000",
            nonElectricalAccessoriesAmount = "25000"
        )
        val request = build(
            formState {
                copy(
                    policyType = PolicyType.OD_ONLY,
                    cpaCoverageOption = com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.INSURER_CPA,
                    appliedQuoteFilter = filterState
                )
            }
        )

        assertEquals("1OD_0TP", request.vehicleInsuranceSubtype)
        // OD Only sends the CPA toggle as-is (Insurer CPA here)
        assertEquals("yes", request.isPaOd)
        assertEquals("no", request.isBundleCpaRsa)
        assertEquals("yes", request.isOptedStandaloneCpa)
        assertEquals("no", request.isLlpd)
        assertEquals("no", request.isTppd)
        assertEquals("0", request.paUnnamedPassengerSi)
        assertEquals(15000, request.electricalAccessory)
        assertEquals(25000, request.nonElectricalAccessory)
    }

    @Test
    fun `OD Only sends the CPA toggle values for Zextra, Insurer CPA and No CPA`() {
        fun od(option: com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption) =
            build(formState { copy(policyType = PolicyType.OD_ONLY, cpaCoverageOption = option) })

        val zextra = od(com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.ZEXTRA_SWITCH)
        assertEquals("yes", zextra.isBundleCpaRsa)
        assertEquals("no", zextra.isPaOd)
        assertEquals(1_500_000, zextra.paOwnerDriverSi)
        assertEquals("yes", zextra.isOptedStandaloneCpa)

        val insurer = od(com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.INSURER_CPA)
        assertEquals("no", insurer.isBundleCpaRsa)
        assertEquals("yes", insurer.isPaOd)
        assertEquals(1_500_000, insurer.paOwnerDriverSi)
        assertEquals("yes", insurer.isOptedStandaloneCpa)

        val noCpa = od(com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.NO_CPA)
        assertEquals("no", noCpa.isBundleCpaRsa)
        assertEquals("no", noCpa.isPaOd)
        assertEquals(1_500_000, noCpa.paOwnerDriverSi)
        assertEquals("no", noCpa.isOptedStandaloneCpa)
    }

    @Test
    fun `Discounts filter fields map to exact premium_initiate parameters and TP forces defaults`() {
        val discountFilter = com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState(
            antiTheftDevice = true,
            garageBenefit = true,
            payAsYouDrive = true,
            odometerReading = "9999999",
            insuredNoOfKms = "Upto 7500",
            voluntaryExcess = "5,000"
        )
        val compRequest = build(
            formState {
                copy(
                    policyType = PolicyType.COMPREHENSIVE,
                    appliedQuoteFilter = discountFilter
                )
            }
        )
        assertEquals("yes", compRequest.isAntitheftFit)
        assertEquals("yes", compRequest.isGarageBenefit)
        assertEquals("yes", compRequest.payAsYouDrive)
        assertEquals(9999999, compRequest.odometerRed)
        assertEquals("7500", compRequest.insuredNoOfKms)
        assertEquals("5000", compRequest.voluntaryDeductible)

        // TP-only forces all discount fields to defaults
        val tpRequest = build(
            formState {
                copy(
                    policyType = PolicyType.TP_ONLY,
                    appliedQuoteFilter = discountFilter
                )
            }
        )
        assertEquals("no", tpRequest.isAntitheftFit)
        assertEquals("no", tpRequest.isGarageBenefit)
        assertEquals("no", tpRequest.payAsYouDrive)
        assertEquals(0, tpRequest.odometerRed)
        assertEquals("0", tpRequest.insuredNoOfKms)
        assertEquals("0", tpRequest.voluntaryDeductible)
    }

    @Test
    fun `policy type maps bi-directionally to vehicle_insurance_subtype`() {
        assertEquals("1CH_0TP", build(formState { copy(policyType = PolicyType.COMPREHENSIVE) }).vehicleInsuranceSubtype)
        assertEquals("0CH_1TP", build(formState { copy(policyType = PolicyType.TP_ONLY) }).vehicleInsuranceSubtype)
        assertEquals("1OD_0TP", build(formState { copy(policyType = PolicyType.OD_ONLY) }).vehicleInsuranceSubtype)

        assertEquals(PolicyType.COMPREHENSIVE, PolicyType.fromApiSubtype("1CH_0TP"))
        assertEquals(PolicyType.TP_ONLY, PolicyType.fromApiSubtype("0CH_1TP"))
        assertEquals(PolicyType.OD_ONLY, PolicyType.fromApiSubtype("1OD_0TP"))
        assertNull(PolicyType.fromApiSubtype(""))
        assertNull(PolicyType.fromApiSubtype(null))
    }

    @Test
    fun `Comprehensive Zextra Switch and Insurer CPA map exact CPA and Paid Driver PA parameters`() {
        // Default Zextra Switch with no add-ons or Paid Driver PA
        val defaultZextra = build(formState())
        assertEquals("yes", defaultZextra.isOptedStandaloneCpa)
        assertEquals("yes", defaultZextra.isBundleCpaRsa)
        assertEquals("no", defaultZextra.isZextraPaymentDone)
        assertEquals("no", defaultZextra.addonApplied)
        assertEquals("no", defaultZextra.isPaOd)
        assertEquals(1_500_000, defaultZextra.paOwnerDriverSi)
        assertEquals("0", defaultZextra.paPaidDriverSi)

        // Zextra Switch with Paid Driver PA + Add-ons (first hit crn == 0)
        val zextraWithPaidDriverAndAddon = build(
            formState {
                copy(
                    appliedQuoteFilter = com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState(
                        selectedAddOnIds = setOf("addon_zero_dep_cover"),
                        selectedLiabilityCoverIds = setOf("paid_driver_pa")
                    )
                )
            }
        )
        assertEquals("yes", zextraWithPaidDriverAndAddon.isBundleCpaRsa)
        assertEquals("no", zextraWithPaidDriverAndAddon.isPaOd)
        assertEquals(1_500_000, zextraWithPaidDriverAndAddon.paOwnerDriverSi)
        assertEquals("yes", zextraWithPaidDriverAndAddon.isOptedStandaloneCpa)
        assertEquals("no", zextraWithPaidDriverAndAddon.isZextraPaymentDone)
        assertEquals("100000", zextraWithPaidDriverAndAddon.paPaidDriverSi)
        assertEquals("yes", zextraWithPaidDriverAndAddon.addonApplied)

        // Insurer CPA with Paid Driver PA
        val insurerCpa = build(
            formState {
                copy(
                    cpaCoverageOption = com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption.INSURER_CPA,
                    appliedQuoteFilter = com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState(
                        selectedLiabilityCoverIds = setOf("owner_driver_pa", "paid_driver_pa")
                    )
                )
            }
        )
        assertEquals("no", insurerCpa.isBundleCpaRsa)
        assertEquals("yes", insurerCpa.isPaOd)
        assertEquals(1_500_000, insurerCpa.paOwnerDriverSi)
        assertEquals("yes", insurerCpa.isOptedStandaloneCpa)
        assertEquals("no", insurerCpa.isZextraPaymentDone)
        assertEquals("100000", insurerCpa.paPaidDriverSi)
    }

    @Test
    fun `TP requote with crn greater than 0 includes is_ll_emp, is_recommended_vehicle, posp_erp_id and quote_od_discount`() {
        val tpState = formState {
            copy(
                policyType = PolicyType.TP_ONLY,
                premiumInitiate = com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult(
                    crn = "12741652",
                    requestUniqueId = "SRN-12741652"
                )
            )
        }
        val tpRequote = buildPremiumInitiateRequest(
            input = tpState.toPremiumInitiateInput(vehicle).copy(crn = 12741652L),
            ssId = "150253",
            appVersion = "policyboss-1.5.6.1",
            today = today
        )
        val json = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), tpRequote).jsonObject
        assertEquals("0CH_1TP", json.getValue("vehicle_insurance_subtype").jsonPrimitive.content)
        assertEquals(12741652L, json.getValue("crn").jsonPrimitive.content.toLong())
        assertEquals("no", json.getValue("is_ll_emp").jsonPrimitive.content)
        assertEquals("no", json.getValue("is_recommended_vehicle").jsonPrimitive.content)
        assertEquals("", json.getValue("posp_erp_id").jsonPrimitive.content)
        assertEquals("0", json.getValue("quote_od_discount").jsonPrimitive.content)

        // First hit (crn == 0) omits those 4 keys
        val tpFirstHit = build(formState { copy(policyType = PolicyType.TP_ONLY) })
        val firstJson = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), tpFirstHit).jsonObject
        assertEquals(false, firstJson.containsKey("is_ll_emp"))
        assertEquals(false, firstJson.containsKey("is_recommended_vehicle"))
        assertEquals(false, firstJson.containsKey("posp_erp_id"))
        assertEquals(false, firstJson.containsKey("quote_od_discount"))
    }

    @Test
    fun `expired PUC is omitted while valid PUC is sent`() {
        val expiredVehicle = vehicle.copy(
            premiumData = vehicle.premiumData.copy(pucNumber = "PUC123", pucExpiryDateApi = "25-11-2026")
        )
        val expiredReq = buildPremiumInitiateRequest(
            formState().toPremiumInitiateInput(expiredVehicle),
            ssId = "150253", appVersion = "policyboss-1.5.6.1", today = today
        )
        assertEquals("", expiredReq.puccNumber)
        assertEquals("", expiredReq.puccEndDate)

        val validVehicle = vehicle.copy(
            premiumData = vehicle.premiumData.copy(pucNumber = "PUC123", pucExpiryDateApi = "26-11-2026")
        )
        val validReq = buildPremiumInitiateRequest(
            formState().toPremiumInitiateInput(validVehicle),
            ssId = "150253", appVersion = "policyboss-1.5.6.1", today = today
        )
        assertEquals("PUC123", validReq.puccNumber)
        assertEquals("26-11-2026", validReq.puccEndDate)
    }

    @Test
    fun `non-fastlane renew omits vahan metadata keys`() {
        val nonFastlane = vehicle.copy(premiumData = vehicle.premiumData.copy(isFastlaneRegistration = false))
        val req = buildPremiumInitiateRequest(
            formState().toPremiumInitiateInput(nonFastlane),
            ssId = "150253", appVersion = "policyboss-1.5.6.1", today = today
        )
        val obj = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), req).jsonObject
        listOf("vahan_cc_min", "vahan_cc_max", "vahan_cc_normal", "vahan_cc_slab", "vahan_source", "vahan_full", "match_vehicle_full")
            .forEach { key -> assertFalse("expected $key to be omitted", obj.containsKey(key)) }
    }

    @Test
    fun `zd_no_of_claim follows the Zero Dep claim limit and is 0 when Zero Dep is not selected`() {
        fun zdFor(addOns: Set<String>, limit: ZeroDepClaimLimit = ZeroDepClaimLimit.ONE_CLAIM): String {
            val request = build(
                formState {
                    copy(
                        appliedQuoteFilter = appliedQuoteFilter.copy(
                            selectedAddOnIds = addOns,
                            selectedZeroDepClaimLimit = limit
                        )
                    )
                }
            )
            return request.zdNoOfClaim
        }
        val zeroDep = setOf("addon_zero_dep_cover")

        assertEquals("1", zdFor(zeroDep, ZeroDepClaimLimit.ONE_CLAIM))
        assertEquals("2", zdFor(zeroDep, ZeroDepClaimLimit.TWO_CLAIMS))
        assertEquals("Unlimited", zdFor(zeroDep, ZeroDepClaimLimit.UNLIMITED_CLAIMS))
        // Zero Dep not ticked: "0", even if another add-on or a claim limit is set
        assertEquals("0", zdFor(emptySet()))
        assertEquals("0", zdFor(setOf("addon_road_assist_cover"), ZeroDepClaimLimit.UNLIMITED_CLAIMS))
        // Default form state (no filter touched)
        assertEquals("0", build().zdNoOfClaim)
    }
}
