package com.policyboss.policybosspro.feature.bikeInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.bikeInsurance.data.api.BikeInsuranceApi
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.buildBikeRenewPremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.buildNewBikePremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.resolveBikeCcRange
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.toBikeQuoteList
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePbCpaRates
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumListResponseDto
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikeSaveUserDataRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.repository.BikeInsuranceRepository
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeEntryMode
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyBreakupDetails
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyType
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuoteFilterData
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuotePopup
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeRenewPremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikePremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.NewBikeVehicle
import com.policyboss.policybosspro.feature.bikeInsurance.model.priceQuotes
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.ThrowingCarInsuranceApi
import com.policyboss.policybosspro.feature.carInsurance.data.model.FuelVariantResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PreferredMakeModelDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSearchRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumSummaryResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.SaveUserDataResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleModel
import com.policyboss.policybosspro.feature.carInsurance.sampleKiaVehicle
import com.policyboss.policybosspro.feature.carInsurance.testAppDataManager
import com.policyboss.policybosspro.feature.carInsurance.testJson
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class BikeInsuranceTest {

    private val testDispatcher = StandardTestDispatcher()

    internal class ThrowingBikeApi : BikeInsuranceApi {
        override suspend fun getVehicleInfo(request: VehicleInfoRequest): Response<VehicleInfoResponseDto> = error("unused")
        override suspend fun getModelList(productId: Int): Response<JsonElement> = error("unused")
        override suspend fun getPreferredMakeModels(ssId: Int, productId: Int): Response<List<PreferredMakeModelDto>> = error("unused")
        override suspend fun getFuelVariants(modelId: String, productId: Int, makeName: String): Response<FuelVariantResponseDto> = error("unused")
        override suspend fun getFuelVariantsWithCcRange(modelId: String, productId: Int, makeName: String, ccMin: Int, ccMax: Int): Response<FuelVariantResponseDto> = error("unused")
        override suspend fun getPreviousInsurers(productId: Int): Response<JsonElement> = error("unused")
        override suspend fun getRtoList(): Response<JsonElement> = error("unused")
        override suspend fun premiumInitiate(request: BikePremiumInitiateRequest): Response<PremiumInitiateResponseDto> = error("unused")
        override suspend fun premiumInitiateZextraPlus(request: BikePremiumInitiateRequest): Response<PremiumInitiateResponseDto> = error("unused")
        override suspend fun premiumSummary(request: PremiumSearchRequest): Response<PremiumSummaryResponseDto> = error("unused")
        override suspend fun premiumList(request: PremiumSearchRequest): Response<BikePremiumListResponseDto> = error("unused")
        override suspend fun saveUserData(request: BikeSaveUserDataRequest): Response<SaveUserDataResponseDto> = error("unused")
        override suspend fun getBundlePaymentDetails(crn: Long): Response<JsonElement> = error("unused")
        override suspend fun getMotorPbRates(): Response<JsonElement> = error("unused")
        override suspend fun saveQuoteFeedback(request: com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackSaveRequest): Response<com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackResponseDto> = error("unused")
        override suspend fun updateQuoteFeedback(request: com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackUpdateRequest): Response<com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackResponseDto> = error("unused")
    }

    private fun fakeRepository(): FakeBikeRepository = FakeBikeRepository()

    private open inner class FakeBikeRepository(
        private val vehicleInfoResult: Resource<VehicleInfoDomain> = Resource.Success(
            sampleKiaVehicle("MH05FN6435").copy(
                ownerName = "SHIRISH MAHAJAN",
                makeName = "BAJAJ",
                modelName = "PULSAR",
                variantName = "RS 200",
                fuelType = "PETROL",
                modelId = "943",
                variantId = "50034",
                cubicCapacity = "199.5",
                pdVehicleCityId = 583,
                rtoCode = "583",
                rtoName = "Kalyan"
            )
        ),
        private val rtoList: List<RtoItem> = listOf(
            RtoItem(579, "MH01", "Mumbai-Tardeo", "A"),
            RtoItem(583, "MH05", "Kalyan", "B"),
            RtoItem(584, "MH05", "Ulhasnagar", "B")
        )
    ) : BikeInsuranceRepository(
        bikeInsuranceApi = ThrowingBikeApi(),
        appDataManager = testAppDataManager(),
        json = testJson,
        vehicleInfoSessionProvider = VehicleInfoSessionProvider()
    ) {
        val initiateRenewCalls = mutableListOf<BikeRenewPremiumInput>()
        val initiateNewBikeCalls = mutableListOf<NewBikePremiumInput>()
        val savedAddons = mutableListOf<Set<String>>()
        val savedBundleCalls = mutableListOf<Pair<Boolean, Set<String>>>()
        val fuelVariantCcCalls = mutableListOf<Pair<Int?, Int?>>()

        override suspend fun getVehicleInfo(registrationNumber: String): Resource<VehicleInfoDomain> = vehicleInfoResult

        override suspend fun getModelList(forceRefresh: Boolean): Resource<List<VehicleModel>> =
            Resource.Success(listOf(VehicleModel("1034", "HONDA MOTORS", "ACTIVA", "HONDA MOTORS, ACTIVA")))

        override suspend fun getPreferredMakeModels(): Resource<List<VehicleModel>> =
            Resource.Success(listOf(VehicleModel("1034", "HONDA MOTORS", "ACTIVA", "HONDA MOTORS, ACTIVA")))

        override suspend fun getFuelVariants(
            modelId: String,
            makeName: String,
            ccMin: Int?,
            ccMax: Int?
        ): Resource<FuelVariantCatalog> {
            fuelVariantCcCalls += ccMin to ccMax
            return Resource.Success(
                FuelVariantCatalog(
                    modelId = modelId,
                    fuels = listOf("PETROL"),
                    variants = listOf(
                        CarVariantItem("52687", "125 BSVI (DISC)", "PETROL", modelId = modelId, fuelId = "1", cubicCapacity = "125"),
                        CarVariantItem("50034", "RS 200", "PETROL", modelId = modelId, fuelId = "1", cubicCapacity = "199")
                    )
                )
            )
        }

        override suspend fun getPreviousInsurers(): Resource<List<DropdownOption<String>>> =
            Resource.Success(listOf(DropdownOption("1", "Bajaj Allianz"), DropdownOption("45", "Acko")))

        override suspend fun getRtoList(forceRefresh: Boolean): Resource<List<RtoItem>> = Resource.Success(rtoList)

        override suspend fun premiumInitiateRenew(input: BikeRenewPremiumInput): Resource<PremiumInitiateResult> {
            initiateRenewCalls += input
            return Resource.Success(PremiumInitiateResult(crn = "12817979", requestUniqueId = "SRN-BIKE-RENEW-1"))
        }

        override suspend fun premiumInitiateNewBike(input: NewBikePremiumInput): Resource<PremiumInitiateResult> {
            initiateNewBikeCalls += input
            return Resource.Success(PremiumInitiateResult(crn = "12817691", requestUniqueId = "SRN-BIKE-NEW-1"))
        }

        override suspend fun premiumSummary(searchReferenceNumber: String): Resource<PremiumProgress> =
            Resource.Success(PremiumProgress(status = "complete", total = 1, pending = 0, success = 1, fail = 0))

        override suspend fun saveAddonFilter(searchReferenceNumber: String, selectedAddOnIds: Set<String>): Resource<Long> {
            savedAddons += selectedAddOnIds
            return Resource.Success(1L)
        }

        override suspend fun saveBundleCpaOption(
            searchReferenceNumber: String,
            isBundleCpaRsa: Boolean,
            isOptedStandaloneCpa: Boolean,
            paOwnerDriverSi: Int,
            selectedAddOnIds: Set<String>
        ): Resource<Long> {
            savedBundleCalls += isBundleCpaRsa to selectedAddOnIds
            return Resource.Success(1L)
        }

        override fun pollPremiumQuotes(
            searchReferenceNumber: String,
            maxDuration: kotlin.time.Duration,
            maxConsecutiveFailures: Int
        ) = kotlinx.coroutines.flow.flow {
            val dto = testJson.decodeFromString(
                BikePremiumListResponseDto.serializer(),
                """
                {
                  "Summary": {
                    "Request_Unique_Id": "$searchReferenceNumber",
                    "PB_CRN": 12817979,
                    "Status": "complete",
                    "Total": 1,
                    "Pending": 0,
                    "Success": 1,
                    "Fail": 0,
                    "Idv_Min": 66290,
                    "Idv_Max": 143652,
                    "Request_Product": {
                      "vehicle_ncb_next": "20"
                    }
                  },
                  "Response": [
                    {
                      "Service_Log_Id": 1001,
                      "Insurer_Id": 18,
                      "Addon_Mode": "ALACARTE",
                      "Insurer": {
                        "Insurer_ID": 18,
                        "Insurer_Code": "SHRIRAM",
                        "Insurer_Name": "Shriram General"
                      },
                      "Addon_List": {
                        "addon_zero_dep_cover": 667,
                        "addon_road_assist_cover": 105,
                        "addon_legal_assistance_cover": 450
                      },
                      "LM_Custom_Request": {
                        "vehicle_expected_idv": 83425,
                        "vehicle_min_idv": 83325,
                        "vehicle_max_idv": 108964
                      },
                      "Premium_Breakup": {
                        "own_damage": {
                          "od_basic": 1468,
                          "od_disc": 881,
                          "od_disc_ncb": 115,
                          "od_disc_anti_theft": 15,
                          "od_final_premium": 457
                        },
                        "liability": {
                          "tp_basic": 1366,
                          "tp_cover_owner_driver_pa": 360,
                          "tp_cover_occupants_ll": 250,
                          "tp_cover_occupants_pa": 280,
                          "tp_final_premium": 2256
                        },
                        "net_premium": 2713,
                        "service_tax": 488,
                        "final_premium": 3201
                      }
                    }
                  ]
                }
                """.trimIndent()
            )
            emit(
                com.policyboss.policybosspro.feature.bikeInsurance.model.BikeQuotePollEvent.Update(
                    dto.toBikeQuoteList(searchReferenceNumber),
                    com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus.COMPLETE
                )
            )
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `NewBike request mapper enforces product_id 10, subtypes, integer tp_insurer_id, and string custom IDV`() {
        val baseInput = NewBikePremiumInput(
            vehicle = NewBikeVehicle(
                variantId = 52687,
                rtoId = 579,
                rtoCode = "MH01",
                registrationDate = "18-Dec-2026",
                manufacturingMonth = "Dec",
                manufacturingYear = "2026"
            ),
            customerName = "Test User",
            ownershipType = OwnershipType.INDIVIDUAL,
            policyType = BikePolicyType.NEW_COMPREHENSIVE_1_5
        )
        val compReq = buildNewBikePremiumInitiateRequest(
            baseInput.copy(permanentPincode = "400001"),
            ssId = "0",
            appVersion = "PolicyBoss.com"
        )
        assertEquals(10, compReq.productId)
        assertEquals("new", compReq.vehicleInsuranceType)
        assertEquals("1CH_4TP", compReq.vehicleInsuranceSubtype)
        assertEquals("MH-01-AA-1234", compReq.registrationNo)
        assertEquals("no", compReq.isPaOd)
        assertEquals(0, (compReq.vehicleExpectedIdv as JsonPrimitive).intOrNull)
        assertEquals("400001", compReq.permanentPincode)

        val compJson = testJson.encodeToString(BikePremiumInitiateRequest.serializer(), compReq)
        assertTrue(compJson.contains("\"permanent_pincode\":\"400001\""))

        val tpReq = buildNewBikePremiumInitiateRequest(
            baseInput.copy(policyType = BikePolicyType.NEW_TP_5YR, permanentPincode = "400001"),
            ssId = "0",
            appVersion = "PolicyBoss.com"
        )
        assertEquals("0CH_5TP", tpReq.vehicleInsuranceSubtype)
        assertNull(tpReq.permanentPincode)
        val tpJson = testJson.encodeToString(BikePremiumInitiateRequest.serializer(), tpReq)
        assertFalse(tpJson.contains("permanent_pincode"))

        val odCustomIdvReq = buildNewBikePremiumInitiateRequest(
            baseInput.copy(
                policyType = BikePolicyType.NEW_OD_1YR,
                tpInsurerId = "1",
                permanentPincode = "400001",
                vehicleExpectedIdv = 90000,
                isIdvExplicitlyChanged = true
            ),
            ssId = "0",
            appVersion = "PolicyBoss.com"
        )
        assertEquals("1OD_0TP", odCustomIdvReq.vehicleInsuranceSubtype)
        assertNull(odCustomIdvReq.permanentPincode)
        val odJson = testJson.encodeToString(BikePremiumInitiateRequest.serializer(), odCustomIdvReq)
        assertFalse(odJson.contains("permanent_pincode"))
        assertEquals(1, (odCustomIdvReq.tpInsurerId as JsonPrimitive).intOrNull)
        val expectedIdvPrimitive = odCustomIdvReq.vehicleExpectedIdv as JsonPrimitive
        assertTrue(expectedIdvPrimitive.isString)
        assertEquals("90000", expectedIdvPrimitive.content)
    }

    @Test
    fun `RenewBike request mapper binds product_id 10, occupants covers, and discounts`() {
        val renewInput = BikeRenewPremiumInput(
            vehicle = sampleKiaVehicle("MH05FN6435").copy(
                variantId = "50034",
                rtoCode = "583",
                registrationDate = "10-Apr-2024",
                manufacturingMonth = "Jan",
                manufacturingYear = "2024"
            ),
            customerName = "SHIRISH SUDHAKAR MAHAJAN",
            ownershipType = OwnershipType.INDIVIDUAL,
            policyType = BikePolicyType.COMPREHENSIVE,
            ncbPercent = "20",
            policyExpiryDate = "31-Dec-2026",
            previousInsurerId = "45",
            tpInsurerId = "",
            isPaOd = true,
            isLlOccupants = true,
            isPaOccupants = true,
            paUnnamedPassengerSi = "200000",
            isAntitheftFit = true,
            voluntaryDeductible = "3000"
        )
        val req = buildBikeRenewPremiumInitiateRequest(
            renewInput,
            ssId = "0",
            appVersion = "PolicyBoss.com",
            today = LocalDate.of(2026, 12, 18)
        )
        assertEquals(10, req.productId)
        assertEquals("renew", req.vehicleInsuranceType)
        assertEquals("1CH_0TP", req.vehicleInsuranceSubtype)
        assertEquals("yes", req.isLlOccupants)
        assertEquals("yes", req.isPaOccupants)
        assertEquals("200000", req.paUnnamedPassengerSi)
        assertEquals("yes", req.isAntitheftFit)
        assertEquals("3000", req.voluntaryDeductible)
        assertEquals(45, (req.prevInsurerId as JsonPrimitive).intOrNull)
        assertEquals("no", req.isBreakin)
    }

    @Test
    fun `BikeViewModel handles NewBike defaults, OD SAOD alert, 5k accessories validation, and Compare limit`() {
        val repo = fakeRepository()
        val vm = BikeViewModel(repo, testAppDataManager())
        vm.initForMode(BikeEntryMode.NEW_BIKE)
        testDispatcher.scheduler.advanceUntilIdle()

        val initial = vm.uiState.value
        assertEquals("1CH_4TP", initial.policyType.apiSubtype)
        assertEquals(BikeCpaOption.ZEXTRA_SWITCH, initial.cpaOption)
        assertEquals(3, initial.manufacturingYears.size)
        assertFalse(initial.shouldShowExistingPolicyCard)
        assertTrue(initial.shouldShowPincode)

        // Switching to OD (1 Yr) selects directly (no SAOD popup) and hides pincode
        vm.onAction(BikeAction.OnPincodeChange("400001"))
        assertEquals("400001", vm.uiState.value.pincode)
        vm.onAction(BikeAction.OnPolicyTypeSelected("OD (1 Yr)"))
        assertEquals(BikePolicyType.NEW_OD_1YR, vm.uiState.value.policyType)
        assertFalse(vm.uiState.value.shouldShowPincode)
        assertEquals("", vm.uiState.value.pincode)

        // Switching to TP (5 Yr) also hides pincode
        vm.onAction(BikeAction.OnPolicyTypeSelected("TP (5 Yr)"))
        assertFalse(vm.uiState.value.shouldShowPincode)

        // Switch back to bundled 1+5, validate pincode, complete form and get quotes
        vm.onAction(BikeAction.OnPolicyTypeSelected("OD (1 Yr) + TP (5 Yr)"))
        assertTrue(vm.uiState.value.shouldShowPincode)
        vm.onAction(BikeAction.OnCustomerNameChange("Test User"))
        vm.onAction(BikeAction.OnRtoItemSelected(RtoItem(579, "MH01", "Mumbai-Tardeo", "A")))
        vm.onAction(BikeAction.OnDraftVariantSelected(CarVariantItem("52687", "125 BSVI (DISC)", "PETROL", cubicCapacity = "125")))
        assertFalse(vm.uiState.value.isFormValid)
        vm.onAction(BikeAction.OnGetQuotesClick)
        assertEquals("Please enter pincode", vm.uiState.value.pincodeError)
        vm.onAction(BikeAction.OnPincodeChange("40ab00199"))
        assertEquals("400019", vm.uiState.value.pincode)
        assertNull(vm.uiState.value.pincodeError)
        assertTrue(vm.uiState.value.isFormValid)
        vm.onAction(BikeAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
        assertEquals(1, repo.initiateNewBikeCalls.size)
        assertEquals("400019", repo.initiateNewBikeCalls.single().permanentPincode)
        assertEquals(1, vm.uiState.value.quotes.size)

        // Accessories min 5,000 validation
        vm.onAction(BikeAction.OnUpdateDraftElectricalAccessories("3000"))
        assertFalse(vm.uiState.value.draftQuoteFilter.isElectricalValid)
        vm.onAction(BikeAction.OnUpdateDraftElectricalAccessories("6000"))
        assertTrue(vm.uiState.value.draftQuoteFilter.isElectricalValid)

        // Policy breakup matches Sections I-IV + Taxes structure
        val quote = vm.uiState.value.quotes.single()
        val breakup = BikePolicyBreakupDetails.fromQuote(quote, vm.uiState.value)
        assertTrue(breakup.sectionII.rows.any { it.label == "Legal Liability to Occupants / Pillion Rider" && it.amount == 250 })
        assertTrue(breakup.sectionIII.rows.any { it.label == "III (ii) PA Cover for Occupants / Pillion Rider" && it.amount == 280 })
        assertTrue(breakup.sectionIII.rows.any { it.label == "III (i) Mandatory Personal Accident Cover For Owner-Insured" && it.amount == 360 })
        assertTrue(breakup.sectionIV?.rows?.any { it.label == "Zero Depreciation" && it.amount == 667 } == true)

        // Selecting Zero Dep add-on saves add-ons via save_user_data and updates card/breakup
        vm.onAction(BikeAction.OnToggleDraftAddOn(BikeQuoteFilterData.ZERO_DEP_ADDON_ID))
        vm.onAction(BikeAction.ApplyFilter)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(setOf(BikeQuoteFilterData.ZERO_DEP_ADDON_ID)), repo.savedAddons)

        // Compare toggle max 3 limit and reset
        vm.onAction(BikeAction.OnToggleCompareQuote("q1"))
        vm.onAction(BikeAction.OnToggleCompareQuote("q2"))
        vm.onAction(BikeAction.OnToggleCompareQuote("q3"))
        vm.onAction(BikeAction.OnToggleCompareQuote("q4"))
        assertEquals(3, vm.uiState.value.selectedCompareQuoteIds.size)
        vm.onAction(BikeAction.OnClearCompareSelection)
        assertTrue(vm.uiState.value.selectedCompareQuoteIds.isEmpty())
    }

    @Test
    fun `BikeViewModel Renew WITH_BIKE_NUMBER auto-binds RTO and filters CC range 150-350`() {
        val repo = fakeRepository()
        val vm = BikeViewModel(repo, testAppDataManager())
        vm.initForMode(BikeEntryMode.WITH_BIKE_NUMBER, "MH05FN6435")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(583, state.selectedRtoItem?.vehicleCityId)
        assertEquals("MH05 - Kalyan", state.rtoSearchQuery)
        assertEquals(150 to 350, repo.fuelVariantCcCalls.first())
        assertEquals(Pair(150, 350), resolveBikeCcRange("199.5"))
    }

    @Test
    fun `Zextra Switch parses bundle breakup, PB CPA strikethrough savings, and populates PolicyDetails and Compare`() {
        val dto = testJson.decodeFromString(
            BikePremiumListResponseDto.serializer(),
            """
            {
              "Summary": {
                "Request_Unique_Id": "SRN-ZEXTRA-1",
                "PB_CRN": 12817979,
                "Status": "complete",
                "Total": 1,
                "Pending": 0,
                "Success": 1,
                "Fail": 0,
                "Idv_Min": 50000,
                "Idv_Max": 90000,
                "Request_Core": {
                  "is_bundle_cpa_rsa": "yes"
                }
              },
              "Response": [
                {
                  "Service_Log_Id": 2001,
                  "Insurer_Id": 1,
                  "Addon_Mode": "ALACARTE",
                  "Insurer": {
                    "Insurer_ID": 1,
                    "Insurer_Code": "BAJAJ",
                    "Insurer_Name": "Bajaj Allianz"
                  },
                  "Premium_Breakup": {
                    "own_damage": { "od_basic": 800, "od_final_premium": 800 },
                    "liability": { "tp_basic": 714, "tp_final_premium": 714 },
                    "net_premium": 1514,
                    "service_tax": 273,
                    "final_premium": 1787,
                    "rsa_cpa_bundle_breakup": {
                      "bundle_net_premium": 200,
                      "bundle_service_tax": 36,
                      "bundle_final_premium": 236
                    }
                  }
                }
              ]
            }
            """.trimIndent()
        )
        val parsed = dto.toBikeQuoteList("SRN-ZEXTRA-1", BikePbCpaRates.defaultCpaByInsurerId)
        val quote = parsed.quotes.single()
        assertEquals(200, quote.zextraBundlePremium)
        // Bajaj Allianz Bike CPA rate = 331 -> original = 1514 + 331 = 1845; discount = 331 - 200 = 131
        assertEquals(1845, quote.originalPremium)
        assertEquals(131, quote.zextraDiscountAmount)
        assertEquals(1714, quote.effectivePremium(isZextraSwitchEnabled = true))

        val uiState = com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState(
            make = "HONDA",
            model = "ACTIVA",
            variant = "125 BSVI",
            crnNumber = "12817979",
            cpaOption = BikeCpaOption.ZEXTRA_SWITCH,
            quotes = listOf(quote),
            selectedCompareQuoteIds = setOf(quote.id)
        )
        val breakup = BikePolicyBreakupDetails.fromQuote(quote, uiState)
        assertEquals(200, breakup.bundleSection?.totalAmount)
        assertEquals(1714, breakup.netPremium)
        assertEquals(309, breakup.taxesSection.totalAmount)
        assertEquals(2023, breakup.finalPremium)

        val compare = BikeCompareQuotesMapper.map(listOf(quote), uiState)
        assertEquals("Bundle Details", compare.bundleSection?.title)
        assertEquals(2023, compare.columns.single().finalPremium)
    }

    /** Zero Dep 300 and Engine 200 are priced; only Zero Dep is chosen. */
    private fun bikeAddonQuote(mode: String, plans: String = "") = testJson.decodeFromString(
        BikePremiumListResponseDto.serializer(),
        """
        {
          "Summary": { "Request_Unique_Id": "SRN-ADDON", "Status": "complete", "Total": 1, "Pending": 0, "Success": 1, "Fail": 0 },
          "Response": [
            {
              "Service_Log_Id": 4001,
              "Insurer_Id": 1,
              "Addon_Mode": "$mode",
              "Insurer": { "Insurer_ID": 1, "Insurer_Code": "BAJAJ", "Insurer_Name": "Bajaj Allianz" },
              "Addon_List": { "addon_zero_dep_cover": 300, "addon_engine_protector_cover": 200 },
              "Premium_Breakup": {
                "own_damage": { "od_basic": 800, "od_final_premium": 800 },
                "liability": { "tp_basic": 700, "tp_final_premium": 700 },
                "net_premium": 1500, "service_tax": 270, "final_premium": 1770
              }$plans
            }
          ]
        }
        """.trimIndent()
    ).toBikeQuoteList("SRN-ADDON").quotes.single()

    private fun bikeStateWithAddons(vararg ids: String) =
        com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState(
            cpaOption = BikeCpaOption.NO_CPA,
            appliedQuoteFilter = com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState()
                .appliedQuoteFilter.copy(selectedAddOnIds = ids.toSet())
        )

    private fun assertSummaryAddsUp(breakup: BikePolicyBreakupDetails) = assertEquals(
        breakup.finalPremium,
        listOfNotNull(
            breakup.baseCoverGroup, breakup.thirdPartyGroup, breakup.addonGroup, breakup.bundleGroup, breakup.taxesGroup
        ).sumOf { it.totalAmount }
    )

    @Test
    fun `bike compare and summary keep add-ons out of own damage and count only the chosen ones`() {
        val state = bikeStateWithAddons(BikeQuoteFilterData.ZERO_DEP_ADDON_ID)
        val quote = state.priceQuotes(listOf(bikeAddonQuote("ALACARTE"))).single()
        val breakup = BikePolicyBreakupDetails.fromQuote(quote, state)

        assertEquals(800, breakup.baseCoverGroup!!.totalAmount)
        assertFalse(breakup.baseCoverGroup!!.items.any { it.label == "Zero Depreciation" })
        assertEquals(300, breakup.addonGroup!!.totalAmount)
        assertEquals(2124, breakup.finalPremium)
        assertSummaryAddsUp(breakup)

        val compare = BikeCompareQuotesMapper.map(listOf(quote), state)
        assertEquals(listOf("₹800"), compare.odSection.totals)
        assertEquals(listOf("₹300"), compare.addonSection!!.totals)
        assertEquals(listOf("Zero Depreciation"), compare.addonSection!!.rows.map { it.label })
    }

    @Test
    fun `bike summary lists no add-ons when none are chosen`() {
        val state = bikeStateWithAddons()
        val breakup = BikePolicyBreakupDetails.fromQuote(
            state.priceQuotes(listOf(bikeAddonQuote("ALACARTE"))).single(), state
        )
        assertEquals(800, breakup.baseCoverGroup!!.totalAmount)
        assertNull(breakup.addonGroup)
        assertSummaryAddsUp(breakup)
    }

    @Test
    fun `bike buffet summary uses the plan add-on premium`() {
        val state = bikeStateWithAddons(BikeQuoteFilterData.ZERO_DEP_ADDON_ID)
        val plans = """,
              "Plan_List": [
                {
                  "Plan_Name": "Gold",
                  "Plan_Addon_Breakup": { "addon_zero_dep_cover": 300, "addon_engine_protector_cover": 200 },
                  "Plan_Addon_Premium": 450
                }
              ]"""
        val quote = state.priceQuotes(listOf(bikeAddonQuote("BUFFET", plans))).single()
        assertEquals(450, quote.buffetSelection?.addonPremium)
        val breakup = BikePolicyBreakupDetails.fromQuote(quote, state)
        assertEquals(800, breakup.baseCoverGroup!!.totalAmount)
        assertEquals(450, breakup.addonGroup!!.totalAmount)
        assertEquals(listOf("Zero Depreciation", "Engine Protection"), breakup.addonGroup!!.items.map { it.label })
        assertSummaryAddsUp(breakup)
    }

    @Test
    fun `Zextra Plus maps premium_initiate_zextra_plus flags, resets crn on switch, and parses Plus_Insurer`() {
        val baseInput = NewBikePremiumInput(
            vehicle = NewBikeVehicle(
                variantId = 52687,
                rtoId = 579,
                rtoCode = "MH01",
                registrationDate = "18-Dec-2026",
                manufacturingMonth = "Dec",
                manufacturingYear = "2026"
            ),
            customerName = "Test User",
            ownershipType = OwnershipType.INDIVIDUAL,
            policyType = BikePolicyType.NEW_COMPREHENSIVE_1_5,
            crn = 12817691L,
            isZextraPlus = true
        )
        val plusReq = buildNewBikePremiumInitiateRequest(baseInput, ssId = "1234", appVersion = "PolicyBoss.com")
        assertEquals("yes", plusReq.isZextraPlus)
        assertEquals("no", plusReq.isBundleCpaRsa)
        assertEquals("no", plusReq.isPaOd)
        assertEquals(0L, plusReq.crn)
        assertEquals(0L, plusReq.odPolicyCrn)
        assertEquals(0, plusReq.paOwnerDriverSi)

        val backToSwitchReq = buildNewBikePremiumInitiateRequest(
            baseInput.copy(
                isZextraPlus = false,
                isBundleCpaRsa = true,
                quoteZextraSwitch = true,
                crn = 0L
            ),
            ssId = "1234",
            appVersion = "PolicyBoss.com"
        )
        assertEquals("no", backToSwitchReq.isZextraPlus)
        assertEquals("yes", backToSwitchReq.isBundleCpaRsa)
        assertEquals("yes", backToSwitchReq.quoteZextraSwitch)
        assertEquals("no", backToSwitchReq.quoteNoCpa)

        val plusResponse = testJson.decodeFromString(
            BikePremiumListResponseDto.serializer(),
            """
            {
              "Summary": {
                "Request_Unique_Id": "SRN-ZPLUS-1",
                "PB_CRN": 12817692,
                "Status": "complete",
                "Total": 1,
                "Pending": 0,
                "Success": 1,
                "Fail": 0
              },
              "Response": [
                {
                  "Service_Log_Id": 3001,
                  "Insurer_Id": 44,
                  "Plus_Insurer": {
                    "Insurer_ID": 46,
                    "Insurer_Code": "ZUNO",
                    "Insurer_Name": "Zuno General"
                  },
                  "Insurer": {
                    "Insurer_ID": 44,
                    "Insurer_Code": "DIGIT",
                    "Insurer_Name": "Go Digit"
                  },
                  "Premium_Breakup": {
                    "own_damage": { "od_basic": 1200, "od_final_premium": 1200 },
                    "liability": { "tp_basic": 3200, "tp_final_premium": 3200 },
                    "net_premium": 4400,
                    "service_tax": 792,
                    "final_premium": 5192
                  }
                }
              ]
            }
            """.trimIndent()
        ).toBikeQuoteList("SRN-ZPLUS-1")
        val plusQuote = plusResponse.quotes.single()
        assertTrue(plusQuote.isZextraPlusQuote)
        assertEquals("Zuno General", plusQuote.plusInsurerName)
    }

    @Test
    fun `No CPA selection shows NoCpaConsent popup before calling saveBundleCpaOption`() {
        val repo = fakeRepository()
        val vm = BikeViewModel(repo, testAppDataManager())
        vm.initForMode(BikeEntryMode.NEW_BIKE)
        testDispatcher.scheduler.advanceUntilIdle()

        // Without ssId (> 0), Zextra Plus stays hidden; with ssId > 0 on New Bike 1CH_4TP it is eligible
        assertFalse(vm.uiState.value.canShowZextraPlus)
        assertTrue(vm.uiState.value.copy(ssId = 999).canShowZextraPlus)
        vm.onAction(BikeAction.OnCustomerNameChange("Test User"))
        vm.onAction(BikeAction.OnPincodeChange("400001"))
        vm.onAction(BikeAction.OnRtoItemSelected(RtoItem(579, "MH01", "Mumbai-Tardeo", "A")))
        vm.onAction(BikeAction.OnDraftVariantSelected(CarVariantItem("52687", "125 BSVI", "PETROL", cubicCapacity = "125")))
        vm.onAction(BikeAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        // Selecting NO_CPA shows popup first, does not mutate option yet
        vm.onAction(BikeAction.OnSelectCpaOption(BikeCpaOption.NO_CPA))
        assertTrue(vm.uiState.value.activeQuotePopup is BikeQuotePopup.NoCpaConsent)
        assertEquals(BikeCpaOption.ZEXTRA_SWITCH, vm.uiState.value.cpaOption)

        // Confirming applies NO_CPA and calls save_user_data("addon_bundle")
        vm.onAction(BikeAction.OnConfirmQuotePopup)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(BikeCpaOption.NO_CPA, vm.uiState.value.cpaOption)
        assertEquals(1, repo.savedBundleCalls.size)
        assertFalse(repo.savedBundleCalls.single().first)
    }
}
