package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.buildPremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.buildNewCarPremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackSaveRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.QuoteFeedbackUpdateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.CarInsuranceRepository
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteSortOption
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyBreakupSnapshot
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateInput
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.VehiclePremiumData
import com.policyboss.policybosspro.feature.carInsurance.model.isOutsideVahanCcSlab
import com.policyboss.policybosspro.feature.carInsurance.model.toNewCarPremiumInput
import com.policyboss.policybosspro.feature.carInsurance.ui.carPolicyDetail.model.PolicyBreakupDetails
import com.policyboss.policybosspro.feature.carInsurance.ui.carQuoteFilter.model.QuoteFilterState
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.time.LocalDate

/** Car quote behaviour brought in line with the PolicyBoss website (audit of 2026-12-24). */
@OptIn(ExperimentalCoroutinesApi::class)
class CarWebsiteParityFixesTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mumbai = RtoItem(579, "MH01", "Mumbai-Tardeo", "A")
    private val today = LocalDate.of(2026, 12, 24)

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** "Continue without car number", filled except where a test leaves something out. */
    private fun TestScope.manualForm(
        repo: FakeCarInsuranceRepository,
        fuel: String = "PETROL",
        variantId: String = "7834"
    ): NewCarViewModel {
        val vm = NewCarViewModel(repo)
        vm.initForMode(CarEntryMode.WITHOUT_CAR_NUMBER)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnCustomerNameChange("Test User"))
        vm.onAction(NewCarAction.OnDraftFuelSelected(fuel))
        vm.onAction(
            NewCarAction.OnDraftVariantSelected(
                CarVariantItem(variantId, "LXI", "PETROL", modelId = "138", fuelId = "1", cubicCapacity = "998")
            )
        )
        vm.onAction(NewCarAction.OnRtoItemSelected(mumbai))
        vm.onAction(
            NewCarAction.OnOpenDatePicker(
                com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType.REGISTRATION
            )
        )
        vm.onAction(NewCarAction.OnDateSelected("15/06/2024"))
        vm.onAction(NewCarAction.OnConsentChange(true))
        return vm
    }

    private fun body(input: PremiumInitiateInput): PremiumInitiateRequest =
        buildPremiumInitiateRequest(input, ssId = "1", appVersion = "test", today = today)

    /** The snackbar shown when View Quote is tapped. */
    private fun TestScope.messageOnViewQuote(vm: NewCarViewModel): String? {
        val events = mutableListOf<NewCarUiEvent>()
        val job = launch { vm.uiEvent.collect { events += it } }
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        job.cancel()
        return events.filterIsInstance<NewCarUiEvent.ShowSnackbar>().lastOrNull()?.message
    }

    // ------------------------------------------------ 1. Without car number -> premium_initiate

    @Test
    fun `without car number is priced through premium_initiate from the form`() = runTest {
        val repo = FakeCarInsuranceRepository()
        val vm = manualForm(repo)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertEquals(listOf("initiate", "summary", "list"), repo.quoteApiCalls)
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)

        val request = body(repo.premiumInitiateInputs.single())
        assertEquals("renew", request.vehicleInsuranceType)
        assertEquals(7834, request.vehicleId)
        assertEquals(579, request.rtoId)
        assertEquals("MH-01-AA-1234", request.registrationNo)
        assertEquals("MH-01", request.regnoRtoCode)
        assertEquals("2024-06-15", request.vehicleRegistrationDate)
        assertEquals("2024-06-01", request.vehicleManfDate)
        assertEquals("no", request.isFastlaneRto)
        assertEquals("no", request.isFastlaneRegistration)
        assertNull(request.vahanFull)
        assertEquals("no", request.isPolicyExist)
    }

    @Test
    fun `without car number re-quotes a changed filter`() = runTest {
        val repo = FakeCarInsuranceRepository()
        val vm = manualForm(repo)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnQuoteNavigationHandled)
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("ll_occupants"))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(2, repo.premiumInitiateInputs.size)
        assertTrue(repo.premiumInitiateInputs.last().isLlOccupants)
    }

    @Test
    fun `without car number and without a real variant id shows an error, never a guess`() = runTest {
        val repo = FakeCarInsuranceRepository()
        val vm = manualForm(repo, variantId = "SELTOS_PLUS")
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertTrue(repo.quoteApiCalls.isEmpty())
        val error = vm.uiState.value.quoteState as QuoteFetchState.Error
        assertEquals(MotorQuoteMessages.NEW_CAR_DETAILS_MISSING, error.message)
    }

    // ------------------------------------------------ 2. External CNG / LPG kit value

    @Test
    fun `external kit value is required, limited to 10000 to 60000 and sent`() = runTest {
        val repo = FakeCarInsuranceRepository()
        val vm = manualForm(repo, fuel = "EXTERNAL FITTED CNG")
        assertTrue(vm.uiState.value.showExternalKitField)

        for (bad in listOf("", "9999", "60001")) {
            vm.onAction(NewCarAction.OnExternalKitValueChange(bad))
            assertEquals(MotorQuoteMessages.EXTERNAL_KIT_VALUE_RANGE, messageOnViewQuote(vm))
            assertEquals(MotorQuoteMessages.EXTERNAL_KIT_VALUE_RANGE, vm.uiState.value.externalKitError)
        }
        assertTrue(repo.quoteApiCalls.isEmpty())

        vm.onAction(NewCarAction.OnExternalKitValueChange("25,000"))
        assertEquals("25000", vm.uiState.value.externalKitValue)
        assertNull(vm.uiState.value.externalKitError)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        val request = body(repo.premiumInitiateInputs.single())
        assertEquals("yes", request.isExternalBifuel)
        assertEquals("cng", request.externalBifuelType)
        assertEquals("25000", request.externalBifuelValue)
    }

    @Test
    fun `kit boundaries are accepted and changing the fuel clears the value`() = runTest {
        val vm = manualForm(FakeCarInsuranceRepository(), fuel = "EXTERNAL FITTED LPG")
        for (ok in listOf("10000", "60000")) {
            vm.onAction(NewCarAction.OnExternalKitValueChange(ok))
            assertTrue(vm.uiState.value.isFormValid)
        }
        vm.onAction(NewCarAction.OnDraftFuelSelected("PETROL"))
        vm.onAction(NewCarAction.OnDraftVariantSelected(CarVariantItem("7834", "LXI", "PETROL", cubicCapacity = "998")))
        assertFalse(vm.uiState.value.showExternalKitField)
        assertEquals("", vm.uiState.value.externalKitValue)
        assertTrue(vm.uiState.value.isFormValid)
    }

    @Test
    fun `new car sends the kit too, and nothing extra without one`() {
        val state = NewCarUiState(
            entryMode = CarEntryMode.NEW_CAR, variantId = "1197", selectedRtoItem = mumbai,
            fuel = "EXTERNAL FITTED LPG", externalKitValue = "12000"
        )
        fun build(s: NewCarUiState) = buildNewCarPremiumInitiateRequest(s.toNewCarPremiumInput()!!, "1", "test")
        assertEquals("yes", build(state).isExternalBifuel)
        assertEquals("lpg", build(state).externalBifuelType)
        assertEquals("12000", build(state).externalBifuelValue)
        val petrol = build(state.copy(fuel = "PETROL"))
        assertNull(petrol.isExternalBifuel)
        assertEquals("0", petrol.externalBifuelValue)
    }

    // ------------------------------------------------ 5. Number of another product

    private fun lookupRepository(response: String) = CarInsuranceRepository(
        object : ThrowingCarInsuranceApi() {
            override suspend fun getVehicleInfo(request: VehicleInfoRequest): Response<VehicleInfoResponseDto> =
                Response.success(testJson.decodeFromString(VehicleInfoResponseDto.serializer(), response))
        },
        testAppDataManager(), testJson, VehicleInfoSessionProvider()
    )

    @Test
    fun `a bike number on the car tab names the product and offers no retry`() = runTest {
        fun json(product: String) =
            """{"status":"Success","Result":"Success","Product_Id":$product,"Make_Name":"HONDA","Model_Name":"SHINE"}"""

        val bike = lookupRepository(json("10")).getVehicleInfo("MH01AB1234") as Resource.Error
        assertEquals("The vehicle number you have entered belongs to product Bike", bike.message)
        assertEquals(ErrorKind.VALIDATION, bike.kind)
        val cv = lookupRepository(json("\"12\"")).getVehicleInfo("MH01AB1234") as Resource.Error
        assertEquals("The vehicle number you have entered belongs to product Commercial Vehicle", cv.message)
        assertTrue(lookupRepository(json("1")).getVehicleInfo("MH01AB1234") is Resource.Success)
        assertTrue(lookupRepository(json("null")).getVehicleInfo("MH01AB1234") is Resource.Success)
    }

    // ------------------------------------------------ 7. View Quote messages

    @Test
    fun `View Quote message follows the website order`() = runTest {
        val vm = manualForm(FakeCarInsuranceRepository())
        vm.onAction(NewCarAction.OnConsentChange(false))
        assertEquals(MotorQuoteMessages.CONSENT_REQUIRED, messageOnViewQuote(vm))

        vm.onAction(NewCarAction.UpdateManufacturingMonth("Dec"))
        assertEquals(vm.uiState.value.formDateError, messageOnViewQuote(vm))

        vm.onAction(NewCarAction.OnCustomerNameChange(""))
        assertEquals("Please fill required data", messageOnViewQuote(vm))
    }

    // ------------------------------------------------ 17. Sort

    @Test
    fun `sort sheet offers the premium orders and high to low works`() {
        assertEquals(
            listOf("Recommended", "High to Low", "Low to High"),
            MotorQuoteSortOption.visibleOptions.map { it.displayName }
        )
        val state = NewCarUiState(
            quotes = listOf(2000, 5000, 3000).map { MotorQuote(id = "Q$it", insurerName = "I$it", finalPremium = it) },
            selectedSortOption = MotorQuoteSortOption.HIGHEST_PREMIUM
        )
        assertEquals(listOf("Q5000", "Q3000", "Q2000"), state.sortedQuotes.map { it.id })
    }

    // ------------------------------------------------ 18. Employee Legal Liability

    @Test
    fun `employee liability is offered, counted and sent for a company only`() = runTest {
        val repo = FakeCarInsuranceRepository()
        val vm = manualForm(repo)
        assertFalse(vm.uiState.value.visibleAdditionalCoverItems.any { it.id == "ll_employee" })
        vm.onAction(NewCarAction.OnOwnershipSelected(OwnershipType.COMPANY))
        assertTrue(vm.uiState.value.visibleAdditionalCoverItems.any { it.title == "Employee Legal Liability" })
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        assertNull(body(repo.premiumInitiateInputs.last()).isLlEmp)

        vm.onAction(NewCarAction.OnQuoteNavigationHandled)
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("ll_employee"))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()
        assertEquals("yes", body(repo.premiumInitiateInputs.last()).isLlEmp)
        assertEquals(1, vm.uiState.value.appliedFilterCount)
        assertTrue("ll_employee" in vm.uiState.value.selectedAdditionalCoverBreakdownKeys)

        vm.onAction(NewCarAction.OnOwnershipSelected(OwnershipType.INDIVIDUAL))
        assertFalse("ll_employee" in vm.uiState.value.appliedQuoteFilter.selectedLiabilityCoverIds)
    }

    // ------------------------------------------------ 21. Buy link

    @Test
    fun `Buy opens only this insurer's own link`() = runTest {
        val vm = NewCarViewModel(FakeCarInsuranceRepository())
        val events = mutableListOf<NewCarUiEvent>()
        val job = launch { vm.uiEvent.collect { events += it } }
        val quote = MotorQuote(id = "A", insurerName = "A", finalPremium = 1, buyNowUrl = null)
        vm.onAction(NewCarAction.OnConfirmBuyNow(quote))
        advanceUntilIdle()
        assertEquals(listOf<NewCarUiEvent>(NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.BUY_LINK_MISSING)), events)

        vm.onAction(NewCarAction.OnConfirmBuyNow(quote.copy(buyNowUrl = "https://example.test/a")))
        advanceUntilIdle()
        assertEquals(NewCarUiEvent.OpenUrl("https://example.test/a"), events.last())
        job.cancel()
    }

    // ------------------------------------------------ 23, 24, 26. Policy Details

    private val snapshot = PolicyBreakupSnapshot(
        odFinalPremium = 1300, odBasic = 1500, odDiscount = 100, odNcbDiscount = 50,
        odGarageDiscount = 30, odPaydDiscount = 20,
        tpFinalPremium = 2116, tpBasic = 2066, tpEmployeeLl = 50,
        bundleNetPremium = 300, netPremium = 3416, serviceTax = 615, finalPremium = 4031
    )
    private val detailQuote = MotorQuote(
        id = "A", insurerName = "A", finalPremium = 4031, breakupSnapshot = snapshot
    )

    @Test
    fun `net plus GST equals final and the Zextra bundle stays out of it`() {
        val details = PolicyBreakupDetails.fromQuote(detailQuote, NewCarUiState())
        assertEquals(3416, details.netInsurancePremium)
        assertEquals(details.finalPremium, details.netInsurancePremium!! + details.taxesGroup.totalAmount)
        assertEquals(300, details.bundleGroup!!.totalAmount)
        assertFalse(details.summaryRows.any { it.first == "Bundle Details" })
        // The four sections add up to Net
        assertEquals(
            3416,
            details.baseCoverGroup!!.totalAmount + details.thirdPartyGroup.totalAmount +
                details.sectionIIGroup!!.totalAmount + details.sectionIIIGroup!!.totalAmount
        )
    }

    @Test
    fun `section IV total is the sum of its visible rows`() {
        val group = PolicyBreakupDetails.fromQuote(detailQuote, NewCarUiState()).baseCoverGroup!!
        assertEquals(group.items.sumOf { if (it.isDeduction) -it.amount else it.amount }, group.totalAmount)
        assertEquals(1300, group.totalAmount)
        assertTrue(group.items.any { it.label == "Pay As You Drive Discount" })
        // Insurer sent only its own total
        val onlyTotal = detailQuote.copy(breakupSnapshot = PolicyBreakupSnapshot(odFinalPremium = 900))
        assertEquals(900, PolicyBreakupDetails.fromQuote(onlyTotal, NewCarUiState()).baseCoverGroup!!.totalAmount)
    }

    @Test
    fun `no-PA note only for an individual who chose No CPA`() {
        fun note(state: NewCarUiState) = PolicyBreakupDetails.fromQuote(detailQuote, state).showNoPaDisclaimer
        assertTrue(note(NewCarUiState(cpaCoverageOption = CpaCoverageOption.NO_CPA)))
        assertFalse(note(NewCarUiState(cpaCoverageOption = CpaCoverageOption.ZEXTRA_SWITCH)))
        assertFalse(note(NewCarUiState(cpaCoverageOption = CpaCoverageOption.INSURER_CPA)))
        assertFalse(note(NewCarUiState(ownershipType = OwnershipType.COMPANY)))
        assertFalse(
            note(NewCarUiState(policyType = PolicyType.OD_ONLY, cpaCoverageOption = CpaCoverageOption.NO_CPA))
        )
    }

    // ------------------------------------------------ 31. Vahan cubic capacity

    private fun vahanCar(cc: String, fuel: String = "PETROL"): VehicleInfoDomain = sampleKiaVehicle().copy(
        premiumData = VehiclePremiumData(
            vahanCubicCapacity = cc, vahanFull = "KIA|SELTOS|$fuel|${cc}CC", isFastlaneRegistration = true
        )
    )

    @Test
    fun `CC slabs follow the website`() {
        assertFalse(vahanCar("998").isOutsideVahanCcSlab("999"))
        assertTrue(vahanCar("998").isOutsideVahanCcSlab("1000"))
        assertFalse(vahanCar("1493").isOutsideVahanCcSlab("1000"))
        assertTrue(vahanCar("1493").isOutsideVahanCcSlab("1500"))
        assertFalse(vahanCar("1493", "ELECTRIC(BOV)").isOutsideVahanCcSlab("998"))
        assertFalse(vahanCar("").isOutsideVahanCcSlab("998"))
        assertFalse(vahanCar("1493").isOutsideVahanCcSlab(""))
        assertFalse(sampleKiaVehicle().isOutsideVahanCcSlab("998"))
    }

    @Test
    fun `picking a car in another CC slab shows the alert and keeps the looked-up car`() = runTest {
        val vm = NewCarViewModel(FakeCarInsuranceRepository(vehicleInfo = { Resource.Success(vahanCar("1493")) }))
        vm.initForMode(CarEntryMode.WITH_CAR_NUMBER, "RJ14-1234")
        advanceUntilIdle()
        val before = vm.uiState.value

        vm.onAction(NewCarAction.OnDraftFuelSelected("PETROL"))
        vm.onAction(NewCarAction.OnDraftVariantSelected(CarVariantItem("1", "Small", "PETROL", cubicCapacity = "998")))
        val after = vm.uiState.value
        assertEquals("Alert!", after.validationAlert?.title)
        assertEquals(MotorQuoteMessages.VAHAN_CC_ALERT, after.validationAlert?.message)
        assertEquals("Close", after.validationAlert?.confirmLabel)
        assertEquals(before.variantId, after.variantId)
        assertEquals(before.fuel, after.fuel)
        assertEquals(before.formattedCarDetails, after.formattedCarDetails)
        assertEquals(before.customerName, after.customerName)

        vm.onAction(NewCarAction.OnDismissValidationAlert)
        vm.onAction(NewCarAction.OnDraftVariantSelected(CarVariantItem("2", "Same slab", "DIESEL", cubicCapacity = "1396")))
        assertNull(vm.uiState.value.validationAlert)
        assertEquals("2", vm.uiState.value.variantId)
    }

    // ------------------------------------------------ 32. Feedback

    private class FeedbackRepository(var failSave: Boolean = false, var failUpdate: Boolean = false) :
        FakeCarInsuranceRepository() {
        val saves = mutableListOf<QuoteFeedback>()
        val updates = mutableListOf<Pair<String, String>>()

        override suspend fun saveQuoteFeedback(feedback: QuoteFeedback): Resource<String> {
            saves += feedback
            return if (failSave) Resource.Error("down") else Resource.Success("FB-1")
        }

        override suspend fun updateQuoteFeedback(feedbackId: String, remarks: String): Resource<String> {
            updates += feedbackId to remarks
            return if (failUpdate) Resource.Error("down") else Resource.Success("")
        }
    }

    private fun TestScope.sendFeedback(vm: NewCarViewModel): String? {
        val events = mutableListOf<NewCarUiEvent>()
        val job = launch { vm.uiEvent.collect { events += it } }
        vm.onAction(NewCarAction.OnSubmitFeedback)
        advanceUntilIdle()
        job.cancel()
        return events.filterIsInstance<NewCarUiEvent.ShowSnackbar>().lastOrNull()?.message
    }

    @Test
    fun `feedback is saved with its comment before thanking`() = runTest {
        val repo = FeedbackRepository()
        val vm = manualForm(repo)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnShowFeedbackDialog(true))
        vm.onAction(NewCarAction.OnFeedbackRatingChange(3))
        vm.onAction(NewCarAction.OnFeedbackTextChange(" Slow "))

        assertEquals(MotorQuoteMessages.FEEDBACK_THANKS, sendFeedback(vm))
        assertFalse(repo.saves.single().isPositive)
        assertEquals("SRN-11380001", repo.saves.single().searchReferenceNumber)
        assertEquals(listOf("FB-1" to "Slow"), repo.updates)
        assertFalse(vm.uiState.value.showFeedbackDialog)
        assertEquals("", vm.uiState.value.feedbackText)
    }

    @Test
    fun `failed feedback keeps the comment, and a retry does not save the rating twice`() = runTest {
        val repo = FeedbackRepository(failUpdate = true)
        val vm = manualForm(repo)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnFeedbackTextChange("Good"))

        assertEquals(MotorQuoteMessages.FEEDBACK_FAILED, sendFeedback(vm))
        assertTrue(vm.uiState.value.showFeedbackDialog)
        assertEquals("Good", vm.uiState.value.feedbackText)

        repo.failUpdate = false
        assertEquals(MotorQuoteMessages.FEEDBACK_THANKS, sendFeedback(vm))
        assertEquals(1, repo.saves.size)

        repo.failSave = true
        assertEquals(MotorQuoteMessages.FEEDBACK_FAILED, sendFeedback(vm))
    }

    @Test
    fun `feedback request carries the website's fields and needs a SUCCESS answer`() = runTest {
        var status = "SUCCESS"
        var sent: QuoteFeedbackSaveRequest? = null
        val api = object : ThrowingCarInsuranceApi() {
            override suspend fun saveQuoteFeedback(request: QuoteFeedbackSaveRequest): Response<QuoteFeedbackResponseDto> {
                sent = request
                return Response.success(
                    testJson.decodeFromString(QuoteFeedbackResponseDto.serializer(), """{"Status":"$status","Data":77}""")
                )
            }

            override suspend fun updateQuoteFeedback(request: QuoteFeedbackUpdateRequest): Response<QuoteFeedbackResponseDto> =
                Response.success(QuoteFeedbackResponseDto(status = "FAIL"))
        }
        val repo = CarInsuranceRepository(
            api, testAppDataManager().apply { saveUserSsId("150253") }, testJson, VehicleInfoSessionProvider()
        )
        val feedback = QuoteFeedback("Test User", 11380001, "SRN-ABC_21135900", isPositive = true)
        assertEquals("77", (repo.saveQuoteFeedback(feedback) as Resource.Success).data)
        assertEquals("21135900", sent?.udid)
        assertEquals("Positive", sent?.feedback)
        assertEquals(150253, sent?.ssId)
        assertEquals(11380001L, sent?.crn)

        status = "FAIL"
        assertTrue(repo.saveQuoteFeedback(feedback) is Resource.Error)
        assertTrue(repo.updateQuoteFeedback("77", "x") is Resource.Error)
    }
}
