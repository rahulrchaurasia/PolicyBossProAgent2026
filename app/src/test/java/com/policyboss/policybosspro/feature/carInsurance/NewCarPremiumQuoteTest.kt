package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.data.mapper.NEW_CAR_INSURANCE_TYPE
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.buildNewCarPremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.formatNewCarRtoCode
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteResponse
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarPolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarPremiumInput
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarVehicle
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * New car (no registration number) is priced through the same three quote APIs as a registered
 * car, with its own premium_initiate body (`vehicle_insurance_type` = new). Renewal is untouched.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NewCarPremiumQuoteTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ---------------------------------------------------------------- Request body

    private fun input(
        policyType: NewCarPolicyType = NewCarPolicyType.OD_1_YEAR_TP_3_YEAR,
        ownershipType: OwnershipType = OwnershipType.INDIVIDUAL,
        rtoCode: String = "MH01"
    ) = NewCarPremiumInput(
        vehicle = NewCarVehicle(
            variantId = 1197,
            rtoId = 579,
            rtoCode = rtoCode,
            fuelType = "PETROL",
            registrationDate = "15-Dec-2026",
            manufacturingMonth = "Dec",
            manufacturingYear = "2026"
        ),
        customerName = "Test User",
        ownershipType = ownershipType,
        policyType = policyType,
        isBundleCpaRsa = true,
        isOptedStandaloneCpa = true
    )

    private fun build(input: NewCarPremiumInput = input()) =
        buildNewCarPremiumInitiateRequest(input, ssId = "150252", appVersion = "policyboss-test")

    @Test
    fun `new car request is type new with no previous policy, as the website sends it`() {
        val request = build()
        assertEquals("new", request.vehicleInsuranceType)
        assertEquals(NEW_CAR_INSURANCE_TYPE, request.vehicleInsuranceType)
        assertEquals("1CH_2TP", request.vehicleInsuranceSubtype)
        assertEquals(1197, request.vehicleId)
        assertEquals(579, request.rtoId)
        assertEquals("MH-01-AA-1234", request.registrationNo)
        assertEquals("MH-01", request.regnoRtoCode)
        assertEquals("2026-12-15", request.vehicleRegistrationDate)
        assertEquals("2026-12-01", request.vehicleManfDate)
        assertEquals("", request.policyExpiryDate)
        assertEquals(0, request.prevInsurerId)
        assertEquals("no", request.isPolicyExist)
        assertEquals("no", request.isBreakin)
        assertEquals("no", request.isClaimExists)
        assertEquals("0", request.vehicleNcbCurrent)
        assertEquals("no", request.isFastlaneRto)
        assertEquals("", request.chassisNumber)
        assertEquals("individual", request.vehicleRegistrationType)
        assertEquals("Test", request.firstName)
        assertEquals("User", request.lastName)
        assertEquals(150252, request.ssId)
        assertEquals(1_500_000, request.paOwnerDriverSi)
        assertEquals("yes", request.isBundleCpaRsa)

        val json = testJson.encodeToJsonElement(
            com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest.serializer(),
            request
        ) as kotlinx.serialization.json.JsonObject
        listOf(
            "is_tp_policy_exists",
            "is_external_bifuel",
            "vahan_cc_min",
            "vahan_cc_max",
            "vahan_cc_normal",
            "vahan_cc_slab",
            "vahan_source",
            "vahan_full",
            "match_vehicle_full"
        ).forEach { key ->
            assertTrue("expected $key to be omitted on new car", !json.containsKey(key))
        }
    }

    @Test
    fun `TP 3 year sends 0CH_3TP and OD 1 year plus TP 3 year sends 1CH_2TP`() {
        assertEquals("0CH_3TP", build(input(NewCarPolicyType.TP_3_YEAR)).vehicleInsuranceSubtype)
        assertEquals("1CH_2TP", build(input(NewCarPolicyType.OD_1_YEAR_TP_3_YEAR)).vehicleInsuranceSubtype)
    }

    @Test
    fun `company owner is corporate without owner CPA or the Zextra bundle`() {
        val request = build(input(ownershipType = OwnershipType.COMPANY))
        assertEquals("corporate", request.vehicleRegistrationType)
        assertEquals("no", request.isPaOd)
        assertEquals("no", request.isBundleCpaRsa)
    }

    @Test
    fun `new car policy labels map to their own type`() {
        assertEquals(NewCarPolicyType.TP_3_YEAR, NewCarPolicyType.from("TP (3 Yr)", PolicyType.TP_ONLY))
        assertEquals(
            NewCarPolicyType.OD_1_YEAR_TP_3_YEAR,
            NewCarPolicyType.from("OD (1 Yr) + TP (3 Yr)", PolicyType.COMPREHENSIVE)
        )
        // Results-screen labels still resolve by the filter type
        assertEquals(NewCarPolicyType.TP_3_YEAR, NewCarPolicyType.from("TP Only", PolicyType.TP_ONLY))
        assertEquals(NewCarPolicyType.OD_1_YEAR_TP_3_YEAR, NewCarPolicyType.from("Comprehensive", PolicyType.COMPREHENSIVE))
    }

    @Test
    fun `RTO codes are formatted as state dash district`() {
        assertEquals("MH-01", formatNewCarRtoCode("MH01"))
        assertEquals("MH-01", formatNewCarRtoCode("MH-01"))
        assertEquals("MH-05", formatNewCarRtoCode("mh 5"))
        assertEquals("DL-10", formatNewCarRtoCode("DL10"))
        assertEquals("", build(input(rtoCode = "")).registrationNo)
    }

    // ---------------------------------------------------------------- ViewModel

    private val mumbai = RtoItem(579, "MH01", "Mumbai-Tardeo", "A")

    private fun repository(): FakeCarInsuranceRepository =
        object : FakeCarInsuranceRepository(rtos = { Resource.Success(listOf(mumbai)) }) {
            override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
                error("New car must not use the old car-insurance/quote call")
        }

    private fun newCarForm(
        repo: FakeCarInsuranceRepository,
        variantId: String = "1197",
        policyLabel: String? = null
    ): NewCarViewModel {
        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.NEW_CAR)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onAction(NewCarAction.OnCustomerNameChange("Test User"))
        vm.onAction(
            NewCarAction.OnDraftVariantSelected(
                CarVariantItem(variantId, "LXI", "PETROL", modelId = "134", fuelId = "1", cubicCapacity = "1197")
            )
        )
        vm.onAction(NewCarAction.OnRtoItemSelected(mumbai))
        policyLabel?.let { vm.onAction(NewCarAction.OnPolicyTypeSelected(it)) }
        vm.onAction(NewCarAction.OnConsentChange(true))
        return vm
    }

    @Test
    fun `new car Get Quotes runs initiate, summary and list through the new-car request only`() {
        val repo = repository()
        val vm = newCarForm(repo)

        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("initiate", "summary", "list"), repo.quoteApiCalls)
        assertTrue("renewal premium_initiate must not run", repo.premiumInitiateInputs.isEmpty())
        val sent = repo.newCarPremiumInputs.single()
        assertEquals(1197, sent.vehicle.variantId)
        assertEquals(579, sent.vehicle.rtoId)
        assertEquals(NewCarPolicyType.OD_1_YEAR_TP_3_YEAR, sent.policyType)
        assertEquals(2, vm.uiState.value.quotes.size)
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
    }

    @Test
    fun `new car TP 3 year is sent as TP 3 year`() {
        val repo = repository()
        val vm = newCarForm(repo, policyLabel = "TP (3 Yr)")

        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(NewCarPolicyType.TP_3_YEAR, repo.newCarPremiumInputs.single().policyType)
    }

    @Test
    fun `results-screen re-quote for a new car stays on the new-car request`() {
        val repo = repository()
        val vm = newCarForm(repo)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()
        vm.onAction(NewCarAction.OnQuoteNavigationHandled)

        vm.onAction(NewCarAction.ApplyFilter)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(2, repo.newCarPremiumInputs.size)
        assertTrue(repo.premiumInitiateInputs.isEmpty())
        // The second call carries the CRN / search reference of the first answer
        val requote = repo.newCarPremiumInputs.last()
        assertEquals(11380001L, requote.crn)
        assertEquals("SRN-11380001", requote.searchReferenceNumber)
    }

    @Test
    fun `new car cannot switch to standalone OD`() {
        val repo = repository()
        val vm = newCarForm(repo)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onAction(NewCarAction.SelectPolicyType(PolicyType.OD_ONLY))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(PolicyType.COMPREHENSIVE, vm.uiState.value.policyType)
        assertEquals(1, repo.newCarPremiumInputs.size)
    }

    @Test
    fun `new car without a numeric variant id shows an error and calls no quote API`() {
        val repo = repository()
        val vm = newCarForm(repo, variantId = "LXI")

        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(repo.quoteApiCalls.isEmpty())
        val error = vm.uiState.value.quoteState as QuoteFetchState.Error
        assertEquals(MotorQuoteMessages.NEW_CAR_DETAILS_MISSING, error.message)
    }

    @Test
    fun `registered car still uses the renewal request`() {
        val repo = FakeCarInsuranceRepository()
        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, repo.premiumInitiateInputs.size)
        assertTrue("new-car premium_initiate must not run", repo.newCarPremiumInputs.isEmpty())
    }
}
