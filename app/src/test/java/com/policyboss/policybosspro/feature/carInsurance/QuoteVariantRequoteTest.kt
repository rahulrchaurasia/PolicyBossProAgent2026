package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteResponse
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.PolicyType
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantState
import com.policyboss.policybosspro.feature.carInsurance.model.QuotePopup
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.buildPremiumInitiateRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateRequest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toPremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.data.model.PremiumInitiateResponseDto
import java.time.LocalDate
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateInput
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteLoadingUiEvent
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Assert.assertNull
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.MIN_REFRESH_LOADER_MS
import org.junit.Test

/** Results-screen "Select Variant" sheet: beta_GetFuelVariant list, and re-quote on change. */
@OptIn(ExperimentalCoroutinesApi::class)
class QuoteVariantRequoteTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Catalogue for the sample Kia (model SELTOS, DIESEL) with real numeric Vehicle_IDs. */
    private val seltosCatalog = FuelVariantCatalog(
        modelId = "SELTOS",
        fuels = listOf("PETROL", "DIESEL"),
        variants = listOf(
            CarVariantItem("6917", "HTK PLUS 1.5 MT", "DIESEL", modelId = "SELTOS", fuelId = "2", cubicCapacity = "1493", seatingCapacity = "5"),
            CarVariantItem("6918", "GTX PLUS 1.5 AT", "DIESEL", modelId = "SELTOS", fuelId = "2", cubicCapacity = "1493"),
            CarVariantItem("7001", "HTE 1.5 MT", "PETROL", modelId = "SELTOS", fuelId = "1", cubicCapacity = "1497")
        )
    )

    private fun repository(
        premium: suspend (PremiumInitiateInput) -> Resource<PremiumInitiateResult> = {
            Resource.Success(samplePremiumInitiateResult())
        }
    ) = object : FakeCarInsuranceRepository(
        fuelVariants = { _, _ -> Resource.Success(seltosCatalog) },
        premium = premium
    ) {
        override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
            error("car-number journey must not call getCarQuotes")
    }

    /** Vahan lookup + Get Quotes + results opened. */
    private suspend fun kotlinx.coroutines.test.TestScope.openResults(vm: NewCarViewModel) {
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnQuoteNavigationHandled)
    }

    /** Fake whose beta_GetFuelVariant answers come from [answers] in order; the last repeats. */
    private fun variantRepository(vararg answers: Resource<FuelVariantCatalog>): FakeCarInsuranceRepository {
        var call = 0
        return object : FakeCarInsuranceRepository(
            fuelVariants = { _, _ -> answers[(call++).coerceAtMost(answers.lastIndex)] }
        ) {
            override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
                error("car-number journey must not call getCarQuotes")
        }
    }

    @Test
    fun `Get Quotes refetches variants when the post-vahan prefetch failed`() = runTest {
        val repo = variantRepository(Resource.Error("Network down"), Resource.Success(seltosCatalog))
        val vm = NewCarViewModel(repo)

        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
        advanceUntilIdle()
        assertEquals(1, repo.fuelVariantCalls.size)
        assertTrue(vm.uiState.value.quoteVariantLoadState is FuelVariantState.Error)

        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertEquals(2, repo.fuelVariantCalls.size)
        assertEquals(FuelVariantState.Success, vm.uiState.value.quoteVariantLoadState)
        assertEquals(listOf("SELTOS_PLUS_1.5_GTX_AT", "6917", "6918"), vm.uiState.value.quoteVariantOptions.map { it.value })
    }

    @Test
    fun `Get Quotes does not refetch variants already loaded after vahan`() = runTest {
        val repo = variantRepository(Resource.Success(seltosCatalog))
        val vm = NewCarViewModel(repo)

        openResults(vm)

        assertEquals(1, repo.fuelVariantCalls.size)
        assertEquals(FuelVariantState.Success, vm.uiState.value.quoteVariantLoadState)
    }

    @Test
    fun `variant sheet keeps the committed variant on error and retries for the committed model`() = runTest {
        val repo = variantRepository(Resource.Error("Network down"))
        val vm = NewCarViewModel(repo)
        openResults(vm)

        val failed = vm.uiState.value
        assertEquals(FuelVariantState.Error("Network down"), failed.quoteVariantLoadState)
        assertEquals(listOf("SELTOS_PLUS_1.5_GTX_AT"), failed.quoteVariantOptions.map { it.value })

        val callsBefore = repo.fuelVariantCalls.size
        vm.onAction(NewCarAction.OnRetryQuoteVariants)
        advanceUntilIdle()

        assertEquals(callsBefore + 1, repo.fuelVariantCalls.size)
        assertEquals(failed.modelId, repo.fuelVariantCalls.last().first)
    }

    @Test
    fun `sheet lists the fuel-variant catalogue for the committed fuel with the vahan variant selected`() = runTest {
        val vm = NewCarViewModel(repository())
        openResults(vm)

        vm.onAction(NewCarAction.OnShowVariantSheet(true))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.showVariantSheet)
        // vahan variant (not in the catalogue) first, then the DIESEL catalogue variants only
        assertEquals(
            listOf("SELTOS_PLUS_1.5_GTX_AT", "6917", "6918"),
            state.quoteVariantOptions.map { it.value }
        )
        assertEquals("HTK PLUS 1.5 MT (1493CC)", state.quoteVariantOptions[1].label)
        assertEquals("SELTOS_PLUS_1.5_GTX_AT", state.selectedQuoteVariantOption?.value)
    }

    @Test
    fun `picking another variant commits it and re-quotes in place without navigating`() = runTest {
        val repo = repository()
        val vm = NewCarViewModel(repo)
        val loadingEvents = mutableListOf<QuoteLoadingUiEvent>()
        val loadingJob = launch { vm.quoteLoadingEvent.collect { loadingEvents.add(it) } }
        openResults(vm)
        assertEquals(1, loadingEvents.count { it is QuoteLoadingUiEvent.NavigateToQuotes })

        vm.onAction(NewCarAction.OnShowVariantSheet(true))
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        advanceUntilIdle()

        // Pick only: sheet closed, Re-calculate popup up, nothing committed or fetched yet
        val pending = vm.uiState.value
        assertFalse(pending.showVariantSheet)
        assertEquals(QuotePopup.RecalculateVariant, pending.activeQuotePopup)
        assertEquals("6917", pending.pendingQuoteVariant?.variantId)
        assertEquals("SELTOS_PLUS_1.5_GTX_AT", pending.variantId)
        assertEquals(1, repo.premiumInitiateInputs.size)
        assertEquals(2, pending.quotes.size)

        vm.onAction(NewCarAction.OnConfirmQuotePopup)

        // Immediately: list cleared, results-screen loaders on, popup closed
        val refreshing = vm.uiState.value
        assertEquals(null, refreshing.activeQuotePopup)
        assertEquals(null, refreshing.pendingQuoteVariant)
        assertEquals("HTK PLUS 1.5 MT", refreshing.variant)
        assertEquals("6917", refreshing.variantId)
        assertEquals("5", refreshing.seatingCapacity)
        assertTrue(refreshing.quotes.isEmpty())
        assertTrue(refreshing.isQuoteSummaryLoading)

        advanceUntilIdle()

        // premium_initiate ran again with the new Vehicle_ID and the new quotes are bound
        assertEquals(2, repo.premiumInitiateInputs.size)
        assertEquals("6917", repo.premiumInitiateInputs.last().vehicle.variantId)
        assertEquals(2, repo.premiumQuoteSearches.size)
        val done = vm.uiState.value
        assertEquals(listOf("ARN-IFFCO", "ARN-BAJAJ"), done.quotes.map { it.id })
        assertTrue(done.quoteState is QuoteFetchState.Success)
        // Still on the results screen: no second navigation
        assertEquals(1, loadingEvents.count { it is QuoteLoadingUiEvent.NavigateToQuotes })
        loadingJob.cancel()
    }

    @Test
    fun `variant pill shows the full name with capacity, first time and after a pick`() = runTest {
        // vehicle_info_user: Variant_Name + Cubic_Capacity
        val first = com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState(
            variant = "1.0 VXI AMT BS-VI",
            cubicCapacity = "998"
        )
        assertEquals("1.0 VXI AMT BS-VI (998CC)", first.quoteVariantDisplayText)
        // Name that already carries the capacity is not doubled
        assertEquals(
            "Plus 1.5 GTX AT (1493CC)",
            first.copy(variant = "Plus 1.5 GTX AT (1493CC)", cubicCapacity = "1493").quoteVariantDisplayText
        )
        assertEquals("VXI+", first.copy(variant = "VXI+", cubicCapacity = "").quoteVariantDisplayText)
        assertEquals("", first.copy(variant = "").quoteVariantDisplayText)

        // After a pick from the sheet: same label as the sheet row
        val vm = NewCarViewModel(repository())
        openResults(vm)
        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        assertEquals("HTK PLUS 1.5 MT (1493CC)", vm.uiState.value.quoteVariantDisplayText)
        assertEquals(vm.uiState.value.selectedQuoteVariantOption?.label, vm.uiState.value.quoteVariantDisplayText)
    }

    @Test
    fun `dismissing the Re-calculate popup keeps the old variant and quotes without any API call`() = runTest {
        val repo = repository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val before = vm.uiState.value
        val apiCallsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        advanceUntilIdle()
        assertEquals(QuotePopup.RecalculateVariant, vm.uiState.value.activeQuotePopup)

        vm.onAction(NewCarAction.OnDismissQuotePopup)
        advanceUntilIdle()

        val after = vm.uiState.value
        assertEquals(null, after.activeQuotePopup)
        assertEquals(null, after.pendingQuoteVariant)
        assertEquals(before.variantId, after.variantId)
        assertEquals(before.variant, after.variant)
        assertEquals(before.quotes, after.quotes)
        assertEquals(apiCallsBefore, repo.quoteApiCalls)
    }

    @Test
    fun `confirming runs the bundle once in order initiate, summary, list`() = runTest {
        val repo = repository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        assertEquals(listOf("initiate", "summary", "list"), repo.quoteApiCalls)

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        assertEquals(listOf("initiate", "summary", "list", "initiate", "summary", "list"), repo.quoteApiCalls)
        assertEquals(listOf("SRN-11380001", "SRN-11380001"), repo.premiumSummarySearches)
    }

    // =====================================================================
    // crn in premium_initiate
    // =====================================================================

    /** Each premium_initiate answers with the next CRN from [crns]. */
    private fun crnRepository(vararg crns: String): FakeCarInsuranceRepository {
        var call = 0
        return repository(premium = { Resource.Success(samplePremiumInitiateResult(crns[minOf(call++, crns.lastIndex)])) })
    }

    /** The `crn` JSON value of every premium_initiate request sent so far. */
    private fun FakeCarInsuranceRepository.sentCrns(): List<JsonPrimitive> = premiumInitiateInputs.map { input ->
        val request = buildPremiumInitiateRequest(input, ssId = "150253", appVersion = "test", today = LocalDate.of(2026, 11, 27))
        testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), request).jsonObject["crn"] as JsonPrimitive
    }

    private fun NewCarViewModel.requoteWithNoCpa() {
        onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.NO_CPA))
        onAction(NewCarAction.OnConfirmQuotePopup)
    }

    @Test
    fun `first quote sends crn 0 and a results-screen re-quote reuses the returned CRN`() = runTest {
        val repo = crnRepository("12738599", "12738600")
        val vm = NewCarViewModel(repo)
        openResults(vm)
        assertEquals("12738599", vm.uiState.value.crnNumber)

        vm.requoteWithNoCpa()
        advanceUntilIdle()

        assertEquals(listOf(JsonPrimitive(0), JsonPrimitive(12738599)), repo.sentCrns())
    }

    @Test
    fun `variant change sends crn 0 and the next re-quote uses the new CRN`() = runTest {
        val repo = crnRepository("12738599", "12740001")
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        assertEquals("12740001", vm.uiState.value.crnNumber)

        vm.requoteWithNoCpa()
        advanceUntilIdle()

        assertEquals(listOf(JsonPrimitive(0), JsonPrimitive(0), JsonPrimitive(12740001)), repo.sentCrns())
    }

    @Test
    fun `Edit keeps the CRN for Get Quotes and locks Car Details`() = runTest {
        val repo = crnRepository("12738599")
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnEditVehicleClick)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isEditingFromResults)

        // Car Details sheet stays closed while locked
        vm.onAction(NewCarAction.OpenCarDetailsSheet)
        assertFalse(vm.uiState.value.isCarDetailsSheetOpen)

        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertEquals(listOf(JsonPrimitive(0), JsonPrimitive(12738599)), repo.sentCrns())
    }

    @Test
    fun `a new car-number search after Edit sends crn 0 and unlocks Car Details`() = runTest {
        val repo = crnRepository("12738599", "12750000")
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnEditVehicleClick)
        advanceUntilIdle()

        // A different car number is a new search (the same one is a no-op re-init)
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH01-0197")
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isEditingFromResults)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertEquals(listOf(JsonPrimitive(0), JsonPrimitive(0)), repo.sentCrns())
        assertEquals("12750000", vm.uiState.value.crnNumber)
    }

    // =====================================================================
    // search_reference_number in premium_initiate
    // =====================================================================

    /** Same CRN on every call, but a new SRN each time (as the backend does): SRN-A, SRN-B, ... */
    private fun srnRepository(): FakeCarInsuranceRepository {
        var call = 0
        return repository(premium = {
            Resource.Success(PremiumInitiateResult(crn = "12738599", requestUniqueId = "SRN-${'A' + call++}"))
        })
    }

    /** The `search_reference_number` of every premium_initiate request; null = key left out. */
    private fun FakeCarInsuranceRepository.sentSrns(): List<String?> = premiumInitiateInputs.map { input ->
        val request = buildPremiumInitiateRequest(input, ssId = "150253", appVersion = "test", today = LocalDate.of(2026, 11, 27))
        val json = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), request).jsonObject
        (json["search_reference_number"] as JsonPrimitive?)?.content
    }

    @Test
    fun `first quote leaves out search_reference_number and each re-quote sends the latest SRN`() = runTest {
        val repo = srnRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.requoteWithNoCpa()
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        // Latest, not first: the third call sends what the second call returned
        assertEquals(listOf(null, "SRN-A", "SRN-B"), repo.sentSrns())
        // premium_summary still polls with the SRN of its own response
        assertEquals(listOf("SRN-A", "SRN-B", "SRN-C"), repo.premiumSummarySearches.distinct())
    }

    @Test
    fun `variant change leaves out search_reference_number and the next re-quote sends the new SRN`() = runTest {
        val repo = srnRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        vm.requoteWithNoCpa()
        advanceUntilIdle()

        assertEquals(listOf(null, null, "SRN-B"), repo.sentSrns())
    }

    @Test
    fun `Edit keeps the latest SRN and a new car number leaves it out`() = runTest {
        val repo = srnRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnEditVehicleClick)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH01-0197")
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertEquals(listOf(null, "SRN-A", null), repo.sentSrns())
    }

    /** The `prev_crn` of every premium_initiate request; null = key left out. */
    private fun FakeCarInsuranceRepository.sentPrevCrns(): List<JsonPrimitive?> = premiumInitiateInputs.map { input ->
        val request = buildPremiumInitiateRequest(input, ssId = "150253", appVersion = "test", today = LocalDate.of(2026, 11, 27))
        val json = testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), request).jsonObject
        json["prev_crn"] as JsonPrimitive?
    }

    @Test
    fun `prev_crn is left out until a CRN exists, then sent on re-quotes and Edit`() = runTest {
        val repo = crnRepository("12738599", "12738599", "12738599", "12750000")
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.requoteWithNoCpa()
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnEditVehicleClick)
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        // New car number = new customer: crn 0, so no prev_crn
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH01-0197")
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()

        assertEquals(
            listOf(null, JsonPrimitive(12738599), JsonPrimitive(12738599), null),
            repo.sentPrevCrns()
        )
    }

    @Test
    fun `variant change sends prev_crn 0 and the next re-quote sends the new CRN`() = runTest {
        val repo = crnRepository("12738599", "12740001")
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6917", "HTK PLUS 1.5 MT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        vm.requoteWithNoCpa()
        advanceUntilIdle()

        assertEquals(listOf(JsonPrimitive(0), JsonPrimitive(0), JsonPrimitive(12740001)), repo.sentCrns())
        // First quote: left out; variant change: 0 (sent); then the new CRN
        assertEquals(listOf(null, JsonPrimitive(0), JsonPrimitive(12740001)), repo.sentPrevCrns())
    }

    @Test
    fun `real premium_initiate Summary feeds crn and search_reference_number into the next request`() = runTest {
        // Summary exactly as the live API returns it
        val raw = """
            {"Summary":{
              "Request_Unique_Id":"SRN-AOJX0YKN-DWLM-XXB2-KTEL-5A2GOGC075PD_21135900",
              "customer_reference_number":"CRN-TZOLAHZ6-0FHM-SYMW-IQEK-OUK7RPWUQCI1_12738599",
              "Crn_Unique_Id":"CRN-TZOLAHZ6-0FHM-SYMW-IQEK-OUK7RPWUQCI1",
              "crn":12738599,
              "quote_url":"/car-insurance-UI22/quotes?SID=CRN-TZOLAHZ6-0FHM-SYMW-IQEK-OUK7RPWUQCI1_12738599&ClientID=2"
            }}
        """.trimIndent()
        val parsed = testJson.decodeFromString(PremiumInitiateResponseDto.serializer(), raw).toPremiumInitiateResult()!!
        val repo = repository(premium = { Resource.Success(parsed) })
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.requoteWithNoCpa()
        advanceUntilIdle()

        val bodies = repo.premiumInitiateInputs.map { input ->
            val request = buildPremiumInitiateRequest(input, ssId = "150253", appVersion = "test", today = LocalDate.of(2026, 11, 27))
            testJson.encodeToJsonElement(PremiumInitiateRequest.serializer(), request).jsonObject
        }
        // First hit: crn 0, no search_reference_number key at all
        assertEquals(JsonPrimitive(0), bodies[0]["crn"])
        assertFalse(bodies[0].containsKey("search_reference_number"))
        assertFalse(bodies[0].containsKey("prev_crn"))
        // Next hit: both copied from Summary; crn stays a JSON number
        assertEquals(JsonPrimitive(12738599), bodies[1]["crn"])
        assertFalse(bodies[1].getValue("crn").jsonPrimitive.isString)
        assertEquals(JsonPrimitive(12738599), bodies[1]["prev_crn"])
        assertEquals(
            JsonPrimitive("SRN-AOJX0YKN-DWLM-XXB2-KTEL-5A2GOGC075PD_21135900"),
            bodies[1]["search_reference_number"]
        )
    }

    /** Repository whose premium_list_db answer carries an IDV range of 3 to 5 lakh. */
    private fun idvRepository() = object : FakeCarInsuranceRepository(
        fuelVariants = { _, _ -> Resource.Success(seltosCatalog) },
        premiumQuotes = { srn -> Resource.Success(samplePremiumQuoteList(srn).copy(minIdv = 300_000, maxIdv = 500_000)) }
    ) {
        override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
            error("car-number journey must not call getCarQuotes")
    }

    @Test
    fun `applying a new IDV re-quotes in place through the bundle with that IDV`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        val loadingEvents = mutableListOf<QuoteLoadingUiEvent>()
        val loadingJob = launch { vm.quoteLoadingEvent.collect { loadingEvents.add(it) } }
        openResults(vm)
        assertEquals(listOf("initiate", "summary", "list"), repo.quoteApiCalls)

        vm.onAction(NewCarAction.OnUpdateDraftIdv(400_000f))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(listOf("initiate", "summary", "list", "initiate", "summary", "list"), repo.quoteApiCalls)
        assertEquals(400_000, repo.premiumInitiateInputs.last().vehicleExpectedIdv)
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
        // Still on the results screen: no second navigation
        assertEquals(1, loadingEvents.count { it is QuoteLoadingUiEvent.NavigateToQuotes })
        loadingJob.cancel()
    }

    @Test
    fun `applying the filter with the IDV unchanged still re-quotes in place through the bundle`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(callsBefore + listOf("initiate", "summary", "list"), repo.quoteApiCalls)
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
        assertEquals("Quotes updated", vm.uiState.value.quotesUpdatedNotice?.message)
    }

    @Test
    fun `switching to Insurer CPA re-quotes in place with is_paod on`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertFalse(repo.premiumInitiateInputs.last().isPaOd)

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()

        assertEquals(listOf("initiate", "summary", "list", "initiate", "summary", "list"), repo.quoteApiCalls)
        assertTrue(repo.premiumInitiateInputs.last().isPaOd)
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
    }

    @Test
    fun `leaving Insurer CPA re-quotes in place with is_paod off`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()
        val callsBefore = repo.quoteApiCalls.size

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.NO_CPA))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        assertEquals(listOf("initiate", "summary", "list"), repo.quoteApiCalls.drop(callsBefore))
        assertFalse(repo.premiumInitiateInputs.last().isPaOd)
    }

    @Test
    fun `Zextra to No CPA and back keeps is_paod off and re-quotes through the bundle each time`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.NO_CPA))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)
        assertFalse(repo.premiumInitiateInputs.last().isPaOd)
        assertEquals(callsBefore + listOf("initiate", "summary", "list"), repo.quoteApiCalls)
        assertEquals("Quotes updated", vm.uiState.value.quotesUpdatedNotice?.message)

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertFalse(repo.premiumInitiateInputs.last().isPaOd)
        assertEquals(
            callsBefore + listOf("initiate", "summary", "list", "initiate", "summary", "list"),
            repo.quoteApiCalls
        )
        assertEquals("Quotes updated", vm.uiState.value.quotesUpdatedNotice?.message)
    }

    @Test
    fun `switching to No CPA waits for consent and dismiss keeps Insurer CPA without API calls`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.NO_CPA))
        advanceUntilIdle()
        assertEquals(QuotePopup.NoCpaConsent, vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertEquals(callsBefore, repo.quoteApiCalls)

        vm.onAction(NewCarAction.OnDismissQuotePopup)
        advanceUntilIdle()
        assertNull(vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertTrue(vm.uiState.value.appliedQuoteFilter.selectedLiabilityCoverIds.contains("owner_driver_pa"))
        assertEquals(callsBefore, repo.quoteApiCalls)
    }

    @Test
    fun `re-tapping the active No CPA shows no popup`() = runTest {
        val vm = NewCarViewModel(idvRepository())
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.NO_CPA))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.NO_CPA))
        assertNull(vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)
    }

    @Test
    fun `in-place re-quote keeps the loader up for the minimum time then shows updated notice`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceTimeBy(MIN_REFRESH_LOADER_MS - 100)
        runCurrent()
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Loading)
        assertNull(vm.uiState.value.quotesUpdatedNotice)

        advanceUntilIdle()
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
        assertEquals("Quotes updated", vm.uiState.value.quotesUpdatedNotice?.message)

        vm.onAction(NewCarAction.OnQuotesUpdatedNoticeShown)
        assertNull(vm.uiState.value.quotesUpdatedNotice)
    }

    @Test
    fun `changing quote sort order updates state locally without calling quote APIs`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(
            NewCarAction.OnSortOptionSelected(
                com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteSortOption.LOWEST_PREMIUM
            )
        )
        advanceUntilIdle()

        assertEquals(
            com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteSortOption.LOWEST_PREMIUM,
            vm.uiState.value.selectedSortOption
        )
        assertEquals(callsBefore, repo.quoteApiCalls)
    }

    @Test
    fun `default Zextra on entry shows no bundle consent popup`() = runTest {
        val vm = NewCarViewModel(idvRepository())
        openResults(vm)

        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertNull(vm.uiState.value.activeQuotePopup)

        // Re-tapping the already-active Zextra toggle: still no popup
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        assertNull(vm.uiState.value.activeQuotePopup)
    }

    @Test
    fun `switching to Zextra waits for bundle consent and dismiss keeps the old option`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        advanceUntilIdle()
        assertEquals(QuotePopup.ZextraBundleConsent, vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)

        vm.onAction(NewCarAction.OnDismissQuotePopup)
        advanceUntilIdle()
        assertNull(vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertEquals(callsBefore, repo.quoteApiCalls)
    }

    @Test
    fun `confirming bundle consent from Insurer CPA applies Zextra and re-quotes with is_paod off`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()
        val callsBefore = repo.quoteApiCalls.size

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        assertNull(vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertEquals(listOf("initiate", "summary", "list"), repo.quoteApiCalls.drop(callsBefore))
        assertFalse(repo.premiumInitiateInputs.last().isPaOd)
    }

    @Test
    fun `picking the same variant just closes the sheet`() = runTest {
        val repo = repository()
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnShowVariantSheet(true))
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnVariantSelected(vm.uiState.value.selectedQuoteVariantOption!!))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showVariantSheet)
        assertEquals(1, repo.premiumInitiateInputs.size)
        assertEquals(2, vm.uiState.value.quotes.size)
    }

    @Test
    fun `premium_initiate failure on re-quote stops the loaders and shows a message`() = runTest {
        var calls = 0
        val repo = repository(premium = {
            calls++
            if (calls == 1) Resource.Success(samplePremiumInitiateResult()) else Resource.Error("Server busy")
        })
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val formEvents = mutableListOf<NewCarUiEvent>()
        val formJob = launch { vm.uiEvent.collect { formEvents.add(it) } }

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6918", "GTX PLUS 1.5 AT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(PremiumPollStatus.STOPPED_ON_ERROR, state.premiumPollStatus)
        assertFalse(state.isQuoteSummaryLoading)
        assertFalse(state.isFetchingMoreQuotes)
        // The list is empty, so the error card shows the message; no duplicate toast
        assertTrue(state.isQuoteRefreshFailed)
        assertEquals("Server busy", (state.quoteState as QuoteFetchState.Error).message)
        assertFalse(formEvents.any { it is NewCarUiEvent.ShowSnackbar })
        formJob.cancel()
    }

    @Test
    fun `leaving results during a re-quote cancels it and Get Quotes still works`() = runTest {
        val hold = CompletableDeferred<Unit>()
        var calls = 0
        val repo = repository(premium = {
            calls++
            if (calls == 2) hold.await()
            Resource.Success(samplePremiumInitiateResult())
        })
        val vm = NewCarViewModel(repo)
        openResults(vm)

        vm.onAction(NewCarAction.OnVariantSelected(DropdownOption("6918", "GTX PLUS 1.5 AT (1493CC)")))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnLeaveQuoteResults)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isFetchingMoreQuotes)
        assertFalse(vm.uiState.value.quoteState is QuoteFetchState.Loading)

        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        assertEquals(3, repo.premiumInitiateInputs.size)
    }

    @Test
    fun `OD Only Insurer CPA sends is_pa_od yes once then the toggle shows No CPA`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
        advanceUntilIdle()
        vm.onAction(NewCarAction.SelectPolicyType(PolicyType.OD_ONLY))
        vm.onAction(NewCarAction.OnExistingPolicyToggle(false))
        vm.onAction(NewCarAction.OnTpInsurerSelected(DropdownOption("ACKO", "Acko General Insurance")))
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnQuoteNavigationHandled)
        assertTrue(vm.uiState.value.isOdOnlyFilter)
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        val zextraInput = repo.premiumInitiateInputs.last()
        assertTrue(zextraInput.isBundleCpaRsa)
        assertFalse(zextraInput.isPaOd)
        val callsBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()

        // Exactly one premium_initiate with Insurer CPA values
        assertEquals(callsBefore + 1, repo.premiumInitiateInputs.size)
        val insurerInput = repo.premiumInitiateInputs.last()
        assertFalse(insurerInput.isBundleCpaRsa)
        assertTrue(insurerInput.isPaOd)
        // ...then the toggle moves to No CPA without another call
        val after = vm.uiState.value
        assertEquals(CpaCoverageOption.NO_CPA, after.cpaCoverageOption)
        assertFalse(after.isZextraBundleEnabled)
        assertFalse(after.appliedQuoteFilter.selectedLiabilityCoverIds.contains("owner_driver_pa"))

        // Filter Apply keeps No CPA for OD
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)
        val noCpaInput = repo.premiumInitiateInputs.last()
        assertFalse(noCpaInput.isBundleCpaRsa)
        assertFalse(noCpaInput.isPaOd)
    }

    @Test
    fun `Comprehensive defaults to Zextra Switch with all filters unchecked and syncs bidirectionally`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)

        val initial = vm.uiState.value
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, initial.cpaCoverageOption)
        assertTrue(initial.isZextraBundleEnabled)
        assertTrue(initial.appliedQuoteFilter.selectedAddOnIds.isEmpty())
        assertTrue(initial.appliedQuoteFilter.selectedLiabilityCoverIds.isEmpty())
        assertFalse(initial.appliedQuoteFilter.antiTheftDevice)
        assertFalse(initial.appliedQuoteFilter.garageBenefit)
        assertFalse(initial.appliedQuoteFilter.payAsYouDrive)
        assertEquals("No", initial.appliedQuoteFilter.voluntaryExcess)

        val initialInput = repo.premiumInitiateInputs.first()
        assertTrue(initialInput.isBundleCpaRsa)
        assertFalse(initialInput.isPaOd)
        assertEquals(0, initialInput.paOwnerDriverSi)
        assertTrue(initialInput.isOptedStandaloneCpa)
        assertFalse(initialInput.isZextraPaymentDone)
        assertFalse(initialInput.addonApplied)
        assertEquals("0", initialInput.paPaidDriverSi)

        // Filter -> Toggle: checking owner_driver_pa switches Zextra Switch to Insurer CPA
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("owner_driver_pa"))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        val afterFilterApply = vm.uiState.value
        assertEquals(CpaCoverageOption.INSURER_CPA, afterFilterApply.cpaCoverageOption)
        assertFalse(afterFilterApply.isZextraBundleEnabled)
        assertTrue(afterFilterApply.appliedQuoteFilter.selectedLiabilityCoverIds.contains("owner_driver_pa"))
        assertEquals(1, afterFilterApply.appliedQuoteFilter.additionalCoverFilterCount(isCompany = false))

        val insurerInput = repo.premiumInitiateInputs.last()
        assertFalse(insurerInput.isBundleCpaRsa)
        assertTrue(insurerInput.isPaOd)
        assertEquals(1_500_000, insurerInput.paOwnerDriverSi)
        assertTrue(insurerInput.isOptedStandaloneCpa)
        assertFalse(insurerInput.isZextraPaymentDone)
    }

    @Test
    fun `stale premium_summary and premium_list_db responses preserve CPA toggle and all filter selections`() = runTest {
        val repo = object : FakeCarInsuranceRepository(
            fuelVariants = { _, _ -> Resource.Success(seltosCatalog) }
        ) {
            override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
                error("car-number journey must not call getCarQuotes")

            override suspend fun premiumSummary(searchReferenceNumber: String) =
                Resource.Success(
                    com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress(
                        status = com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress.STATUS_COMPLETE,
                        total = 2,
                        pending = 0,
                        success = 2,
                        fail = 0,
                        syncedCpaOption = CpaCoverageOption.ZEXTRA_SWITCH
                    )
                )
        }
        val vm = NewCarViewModel(repo)
        openResults(vm)

        // User selects Add-ons, Additional Cover, Discounts, and IDV, then switches to Insurer CPA
        vm.onAction(NewCarAction.OnUpdateDraftIdv(120_000f))
        vm.onAction(NewCarAction.OnToggleDraftAddOn("addon_zero_dep_cover"))
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("paid_driver_pa"))
        vm.onAction(NewCarAction.OnUpdateDraftAntiTheft(true))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(CpaCoverageOption.INSURER_CPA, state.cpaCoverageOption)
        assertFalse(state.isZextraBundleEnabled)
        assertTrue(state.appliedQuoteFilter.isIdvExplicitlyChanged)
        assertEquals(120_000f, state.appliedQuoteFilter.selectedIdv)
        assertEquals(setOf("addon_zero_dep_cover"), state.appliedQuoteFilter.selectedAddOnIds)
        assertEquals(setOf("paid_driver_pa", "owner_driver_pa"), state.appliedQuoteFilter.selectedLiabilityCoverIds)
        assertTrue(state.appliedQuoteFilter.antiTheftDevice)
    }

    @Test
    fun `CPA toggle rolls back to previous selection when PremiumQuoteBundle fails`() = runTest {
        var calls = 0
        val repo = repository(
            premium = {
                calls++
                if (calls == 1) Resource.Success(samplePremiumInitiateResult())
                else Resource.Error("Network error")
            }
        )
        val vm = NewCarViewModel(repo)
        openResults(vm)
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()

        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertTrue(vm.uiState.value.isZextraBundleEnabled)
        assertFalse(vm.uiState.value.appliedQuoteFilter.selectedLiabilityCoverIds.contains("owner_driver_pa"))
    }

    @Test
    fun `owner_driver_pa filter transitions strictly between Insurer CPA and No CPA while preserving Zextra on unrelated filters`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)

        // Rule: Unrelated filter change while Zextra Switch is active keeps Zextra Switch
        vm.onAction(NewCarAction.OnUpdateDraftAntiTheft(true))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertTrue(vm.uiState.value.appliedQuoteFilter.antiTheftDevice)
        val zextraInput = repo.premiumInitiateInputs.last()
        assertTrue(zextraInput.isBundleCpaRsa)
        assertFalse(zextraInput.isPaOd)
        assertEquals(0, zextraInput.paOwnerDriverSi)

        // Rule 1: Check Owner Driver PA Cover + Apply filters -> Insurer CPA
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("owner_driver_pa"))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertFalse(vm.uiState.value.isZextraBundleEnabled)
        val insurerInput = repo.premiumInitiateInputs.last()
        assertFalse(insurerInput.isBundleCpaRsa)
        assertTrue(insurerInput.isPaOd)
        assertEquals(1_500_000, insurerInput.paOwnerDriverSi)

        // Rule 2: Uncheck Owner Driver PA Cover + Apply filters -> No CPA (never Zextra Switch)
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("owner_driver_pa"))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)
        assertFalse(vm.uiState.value.isZextraBundleEnabled)
        assertFalse(vm.uiState.value.appliedQuoteFilter.selectedLiabilityCoverIds.contains("owner_driver_pa"))
        assertTrue(vm.uiState.value.appliedQuoteFilter.antiTheftDevice)
        val noCpaInput = repo.premiumInitiateInputs.last()
        assertFalse(noCpaInput.isBundleCpaRsa)
        assertFalse(noCpaInput.isPaOd)
        assertEquals(0, noCpaInput.paOwnerDriverSi)
    }

    @Test
    fun `cancelling Remove Zextra sheet keeps Zextra active with zero API calls`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnShowRemoveZextraSheet(true))
        assertTrue(vm.uiState.value.showRemoveZextraSheet)

        vm.onAction(NewCarAction.OnShowRemoveZextraSheet(false))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showRemoveZextraSheet)
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertTrue(vm.uiState.value.isZextraBundleEnabled)
        assertEquals(callsBefore, repo.quoteApiCalls)
    }

    @Test
    fun `confirming No CPA in Remove Zextra sheet applies directly without second popup and preserves API request flags`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnShowRemoveZextraSheet(true))
        vm.onAction(NewCarAction.OnConfirmRemoveZextraBundle(CpaCoverageOption.NO_CPA))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showRemoveZextraSheet)
        assertNull(vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)
        assertFalse(vm.uiState.value.isZextraBundleEnabled)
        val input = repo.premiumInitiateInputs.last()
        assertFalse(input.isBundleCpaRsa)
        assertFalse(input.isPaOd)
        assertEquals(0, input.paOwnerDriverSi)
        assertEquals(callsBefore + listOf("initiate", "summary", "list"), repo.quoteApiCalls)
    }

    @Test
    fun `confirming Insurer CPA in Remove Zextra sheet applies immediately with is_pa_od yes`() = runTest {
        val repo = idvRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val callsBefore = repo.quoteApiCalls.toList()

        vm.onAction(NewCarAction.OnShowRemoveZextraSheet(true))
        vm.onAction(NewCarAction.OnConfirmRemoveZextraBundle(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showRemoveZextraSheet)
        assertNull(vm.uiState.value.activeQuotePopup)
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertFalse(vm.uiState.value.isZextraBundleEnabled)
        val input = repo.premiumInitiateInputs.last()
        assertFalse(input.isBundleCpaRsa)
        assertTrue(input.isPaOd)
        assertEquals(1_500_000, input.paOwnerDriverSi)
        assertEquals(callsBefore + listOf("initiate", "summary", "list"), repo.quoteApiCalls)
    }

    // ==========================================
    // RoadSide Assistance <-> Zextra Switch (mutually exclusive)
    // ==========================================

    private val rsa = "addon_road_assist_cover"
    private val otherAddOns = listOf("addon_zero_dep_cover", "addon_engine_protector_cover", "addon_key_lock_cover")

    /** [idvRepository] that records save_user_data add-on saves and can fail the next save. */
    private inner class RsaRepository : FakeCarInsuranceRepository(
        fuelVariants = { _, _ -> Resource.Success(seltosCatalog) },
        premiumQuotes = { srn -> Resource.Success(samplePremiumQuoteList(srn).copy(minIdv = 300_000, maxIdv = 500_000)) }
    ) {
        val addOnSaves = mutableListOf<Set<String>>()
        var failNextSave = false

        override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
            error("car-number journey must not call getCarQuotes")

        override suspend fun saveAddonFilter(searchReferenceNumber: String, selectedAddOnIds: Set<String>): Resource<Long> {
            if (failNextSave) {
                failNextSave = false
                return Resource.Error("save failed")
            }
            addOnSaves += selectedAddOnIds
            return Resource.Success(1L)
        }
    }

    private suspend fun kotlinx.coroutines.test.TestScope.openOdOnlyResults(vm: NewCarViewModel) {
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
        advanceUntilIdle()
        vm.onAction(NewCarAction.SelectPolicyType(PolicyType.OD_ONLY))
        vm.onAction(NewCarAction.OnExistingPolicyToggle(false))
        vm.onAction(NewCarAction.OnTpInsurerSelected(DropdownOption("ACKO", "Acko General Insurance")))
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnQuoteNavigationHandled)
    }

    private fun applyRsaPlusThree(vm: NewCarViewModel) {
        (otherAddOns + rsa).forEach { vm.onAction(NewCarAction.OnToggleDraftAddOn(it)) }
        vm.onAction(NewCarAction.ApplyFilter)
    }

    private fun kotlinx.coroutines.test.TestScope.assertRsaTurnsZextraOff(vm: NewCarViewModel, repo: RsaRepository) {
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertTrue(repo.premiumInitiateInputs.last().isBundleCpaRsa)

        applyRsaPlusThree(vm)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(CpaCoverageOption.NO_CPA, state.cpaCoverageOption)
        assertFalse(state.isZextraBundleEnabled)
        assertNull(state.activeQuotePopup)
        assertEquals((otherAddOns + rsa).toSet(), state.appliedQuoteFilter.selectedAddOnIds)
        assertEquals((otherAddOns + rsa).toSet(), repo.addOnSaves.last())
        assertFalse(repo.premiumInitiateInputs.last().isBundleCpaRsa)
    }

    @Test
    fun `Comprehensive - applying RSA with 3 add-ons turns Zextra off to No CPA and keeps all 4`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        assertRsaTurnsZextraOff(vm, repo)
    }

    @Test
    fun `OD Only - applying RSA with 3 add-ons turns Zextra off to No CPA and keeps all 4`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openOdOnlyResults(vm)
        assertTrue(vm.uiState.value.isOdOnlyFilter)
        assertRsaTurnsZextraOff(vm, repo)
    }

    @Test
    fun `applying add-ons without RSA keeps Zextra on`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        otherAddOns.forEach { vm.onAction(NewCarAction.OnToggleDraftAddOn(it)) }
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertTrue(repo.premiumInitiateInputs.last().isBundleCpaRsa)
    }

    @Test
    fun `RSA with Owner Driver PA in one Apply resolves to Insurer CPA`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnToggleDraftAddOn(rsa))
        vm.onAction(NewCarAction.OnToggleDraftLiabilityCover("owner_driver_pa"))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertFalse(repo.premiumInitiateInputs.last().isBundleCpaRsa)
    }

    @Test
    fun `Insurer CPA - applying RSA keeps Insurer CPA`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()
        applyRsaPlusThree(vm)
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertTrue(vm.uiState.value.appliedQuoteFilter.selectedAddOnIds.contains(rsa))
    }

    @Test
    fun `turning Zextra on unticks only RSA, saves add-ons, then re-quotes with bundle yes`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()
        applyRsaPlusThree(vm)
        advanceUntilIdle()
        val savesBefore = repo.addOnSaves.size

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        assertEquals(QuotePopup.ZextraBundleConsent, vm.uiState.value.activeQuotePopup)
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, state.cpaCoverageOption)
        assertTrue(state.isZextraBundleEnabled)
        assertEquals(otherAddOns.toSet(), state.appliedQuoteFilter.selectedAddOnIds)
        assertEquals(otherAddOns.toSet(), state.draftQuoteFilter.selectedAddOnIds)
        assertEquals(savesBefore + 1, repo.addOnSaves.size)
        assertEquals(otherAddOns.toSet(), repo.addOnSaves.last())
        val input = repo.premiumInitiateInputs.last()
        assertTrue(input.isBundleCpaRsa)
        assertFalse(input.isPaOd)
    }

    @Test
    fun `No CPA with RSA - turning Zextra on unticks RSA and sends bundle yes`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        applyRsaPlusThree(vm) // Zextra -> No CPA
        advanceUntilIdle()
        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        assertEquals(CpaCoverageOption.ZEXTRA_SWITCH, vm.uiState.value.cpaCoverageOption)
        assertEquals(otherAddOns.toSet(), vm.uiState.value.appliedQuoteFilter.selectedAddOnIds)
        assertTrue(repo.premiumInitiateInputs.last().isBundleCpaRsa)
    }

    @Test
    fun `dismissing the Zextra consent keeps RSA and makes no API calls`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        applyRsaPlusThree(vm)
        advanceUntilIdle()
        val callsBefore = repo.quoteApiCalls.size
        val savesBefore = repo.addOnSaves.size

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        vm.onAction(NewCarAction.OnDismissQuotePopup)
        advanceUntilIdle()

        assertEquals(CpaCoverageOption.NO_CPA, vm.uiState.value.cpaCoverageOption)
        assertTrue(vm.uiState.value.appliedQuoteFilter.selectedAddOnIds.contains(rsa))
        assertEquals(callsBefore, repo.quoteApiCalls.size)
        assertEquals(savesBefore, repo.addOnSaves.size)
    }

    @Test
    fun `failed add-on save when turning Zextra on restores the toggle and re-ticks RSA`() = runTest {
        val repo = RsaRepository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        applyRsaPlusThree(vm)
        advanceUntilIdle()

        repo.failNextSave = true
        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.ZEXTRA_SWITCH))
        vm.onAction(NewCarAction.OnConfirmQuotePopup)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(CpaCoverageOption.NO_CPA, state.cpaCoverageOption)
        assertFalse(state.isZextraBundleEnabled)
        assertEquals((otherAddOns + rsa).toSet(), state.appliedQuoteFilter.selectedAddOnIds)
    }
}
