package com.policyboss.policybosspro.feature.cvInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumInitiateResult
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFeedback
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehiclePremiumData
import com.policyboss.policybosspro.feature.carInsurance.sampleKiaVehicle
import com.policyboss.policybosspro.feature.carInsurance.testAppDataManager
import com.policyboss.policybosspro.feature.carInsurance.testJson
import com.policyboss.policybosspro.feature.cvInsurance.data.api.CvInsuranceApi
import com.policyboss.policybosspro.feature.cvInsurance.data.mapper.buildCvRenewPremiumInitiateRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.model.CvPremiumInitiateRequest
import com.policyboss.policybosspro.feature.cvInsurance.data.repository.CvInsuranceRepository
import com.policyboss.policybosspro.feature.cvInsurance.model.CvAction
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCoverVisibility
import com.policyboss.policybosspro.feature.cvInsurance.model.CvCpaOption
import com.policyboss.policybosspro.feature.cvInsurance.model.CvEntryMode
import com.policyboss.policybosspro.feature.cvInsurance.model.CvFilterCategory
import com.policyboss.policybosspro.feature.cvInsurance.model.CvFormRules
import com.policyboss.policybosspro.feature.cvInsurance.model.CvMakeModelItem
import com.policyboss.policybosspro.feature.cvInsurance.model.CvPolicyType
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuote
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterData
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteFilterState
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuoteList
import com.policyboss.policybosspro.feature.cvInsurance.model.CvQuotePollEvent
import com.policyboss.policybosspro.feature.cvInsurance.model.CvRenewPremiumInput
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVariant
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVariantCatalog
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVehicleClassDefaults
import com.policyboss.policybosspro.feature.cvInsurance.model.CvVehicleInfoLookupResult
import com.policyboss.policybosspro.feature.cvInsurance.model.NewCvPremiumInput
import com.policyboss.policybosspro.feature.cvInsurance.model.onlyOffered
import com.policyboss.policybosspro.feature.cvInsurance.viewmodel.CvViewModel
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import java.lang.reflect.Proxy
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Commercial Vehicle items of docs/bike_cv_insurance_audit_report.html. */
@OptIn(ExperimentalCoroutinesApi::class)
class CvInsuranceTest {

    private val dispatcher = StandardTestDispatcher()
    private val now = LocalDate.now()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun variant(id: Int = 501, fuel: String = "DIESEL", gvw: Int = 3000) = CvVariant(
        vehicleId = id, modelId = "7", makeName = "TATA", modelName = "ACE", variantName = "GOLD", fuelName = fuel,
        grossVehicleWeight = gvw, productType = "GCV", subCategoryCode = 24, subCategoryClassName = "A1 Public Other than 3W"
    )

    private class Repo : CvInsuranceRepository(
        cvInsuranceApi = Proxy.newProxyInstance(
            CvInsuranceApi::class.java.classLoader, arrayOf(CvInsuranceApi::class.java)
        ) { _, method, _ -> error("${method.name} must not be called") } as CvInsuranceApi,
        appDataManager = testAppDataManager(),
        json = testJson,
        vehicleInfoSessionProvider = VehicleInfoSessionProvider()
    ) {
        val renewCalls = mutableListOf<CvRenewPremiumInput>()
        val newCalls = mutableListOf<NewCvPremiumInput>()
        val savedAddons = mutableListOf<Set<String>>()
        val feedbacks = mutableListOf<QuoteFeedback>()
        var initiateError: Resource.Error? = null
        var saveAddonError: Resource.Error? = null
        var feedbackWorks = true
        var insurerId = 18
        var lookups = 0

        private fun initiated(): Resource<PremiumInitiateResult> =
            initiateError ?: Resource.Success(PremiumInitiateResult(crn = "9001", requestUniqueId = "SRN-CV_77"))

        override suspend fun getMakeModelClassMap(forceRefresh: Boolean): Resource<Map<String, List<CvMakeModelItem>>> =
            Resource.Error("down")
        override suspend fun getPreviousInsurers(): Resource<List<DropdownOption<String>>> = Resource.Error("down")
        override suspend fun getRtoList(forceRefresh: Boolean): Resource<List<RtoItem>> = Resource.Error("down")
        override suspend fun getFuelVariantsAdv(modelName: String, makeName: String): Resource<CvVariantCatalog> = Resource.Error("down")
        override suspend fun getVehicleInfo(registrationNumber: String): Resource<CvVehicleInfoLookupResult> =
            Resource.Error("Session Expired").also { lookups++ }
        override suspend fun premiumInitiateRenew(input: CvRenewPremiumInput): Resource<PremiumInitiateResult> {
            renewCalls += input
            return initiated()
        }
        override suspend fun premiumInitiateNewCv(input: NewCvPremiumInput): Resource<PremiumInitiateResult> {
            newCalls += input
            return initiated()
        }
        override suspend fun premiumSummary(searchReferenceNumber: String): Resource<PremiumProgress> =
            Resource.Success(PremiumProgress(status = "complete", total = 1, success = 1))
        override suspend fun saveAddonFilter(searchReferenceNumber: String, selectedAddOnIds: Set<String>): Resource<Long> {
            savedAddons += selectedAddOnIds
            return saveAddonError ?: Resource.Success(1L)
        }
        override suspend fun saveQuoteFeedback(feedback: QuoteFeedback): Resource<String> {
            feedbacks += feedback
            return if (feedbackWorks) Resource.Success("id") else Resource.Error("down")
        }
        override suspend fun updateQuoteFeedback(feedbackId: String, remarks: String): Resource<String> = Resource.Success("id")
        override fun pollPremiumQuotes(
            searchReferenceNumber: String,
            maxDuration: kotlin.time.Duration,
            maxConsecutiveFailures: Int
        ): Flow<CvQuotePollEvent> = flowOf(
            CvQuotePollEvent.Update(
                CvQuoteList(
                    searchReferenceNumber = searchReferenceNumber,
                    crn = "9001",
                    progress = PremiumProgress(status = "complete", total = 1, success = 1),
                    quotes = listOf(CvQuote(id = "q1", insurerName = "Test Insurer", insurerId = insurerId, netPremium = 1000)),
                    declinedInsurers = emptyList(),
                    minIdv = 1000,
                    maxIdv = 2000
                ),
                PremiumPollStatus.COMPLETE
            )
        )
    }

    private fun CvViewModel.act(vararg actions: CvAction) {
        actions.forEach(::onAction)
        dispatcher.scheduler.advanceUntilIdle()
    }

    /** A complete "without number" renew form for a small goods vehicle. */
    private fun filledForm(repo: Repo, variant: CvVariant = variant(), expiry: LocalDate = now.plusDays(10)): CvViewModel =
        CvViewModel(repo, testAppDataManager()).apply {
            act(CvAction.Initialize(CvEntryMode.WITHOUT_CV_NUMBER, null))
            act(
                CvAction.CustomerNameChanged("Test User"),
                CvAction.VehicleClassSelected("Pick Up Van"),
                CvAction.OnDraftVariantSelected(variant),
                CvAction.RtoSelected(RtoItem(579, "MH01", "Mumbai", "A")),
                CvAction.OnOpenDatePicker(DatePickerType.REGISTRATION),
                CvAction.OnDateSelected("15/03/2022"),
                CvAction.OnOpenDatePicker(DatePickerType.POLICY_EXPIRY),
                CvAction.OnDateSelected(expiry.format(PICKER_DATE)),
                CvAction.PreviousInsurerSelected(DropdownOption("45", "Acko"))
            )
        }

    private fun renewInput() = CvRenewPremiumInput(
        lookup = null, variantId = 501, rtoId = 579, rtoCode = "MH01", fuelType = "DIESEL",
        registrationDate = "15-Mar-2022", manufacturingMonth = "Feb", manufacturingYear = "2022",
        customerName = "Test User", ownershipType = OwnershipType.INDIVIDUAL, policyType = CvPolicyType.COMPREHENSIVE,
        ncbPercent = "20", policyExpiryDate = "31-Dec-2026", previousInsurerId = "45"
    )

    private fun request(input: CvRenewPremiumInput) =
        buildCvRenewPremiumInitiateRequest(input, ssId = "0", appVersion = "test", today = LocalDate.of(2026, 12, 25))

    @Test
    fun `class names give the website codes`() {
        mapOf(
            "A1 Public Other than 3W" to "gcv_public_otthw", "A3 Public 3W" to "gcv_public_thwpc",
            "C1A 4W" to "pcv_fw_lt6pass", "C1B 3W" to "pcv_thw_lt6pass", "C2 4W" to "pcv_fw_gt6pass",
            "C3 3W" to "pcv_thw_between6to17pass", "C4 2W" to "pcv_tw", "Z9 Unknown" to ""
        ).forEach { (name, slug) ->
            assertEquals(name, slug, CvVehicleClassDefaults.resolveSubClassSlug("", name, 0))
        }
    }

    @Test
    fun `renew request without a number uses the values on screen`() {
        val request = request(renewInput())
        assertEquals("renew", request.vehicleInsuranceType)
        assertEquals("MH-01-AA-1234", request.registrationNo)
        assertEquals(501, request.vehicleId)
        assertEquals(579, request.rtoId)
        assertEquals("2022-03-15", request.vehicleRegistrationDate)
        assertEquals("2022-02-01", request.vehicleManfDate)
        assertEquals("no", request.isBreakin)
        assertEquals("no", request.isLlEmp)
        assertEquals("yes", request(renewInput().copy(ownershipType = OwnershipType.COMPANY)).isLlEmp)
    }

    @Test
    fun `an edited vehicle replaces the looked up one`() {
        val lookup = sampleKiaVehicle("MH01AB1234").copy(
            variantId = "1",
            premiumData = VehiclePremiumData(registrationDateApi = "2021-02-01", manufactureDateApi = "2022-02-17")
        )
        val request = request(renewInput().copy(lookup = lookup))
        assertEquals("MH-01-AB-1234", request.registrationNo)
        assertEquals(501, request.vehicleId)
        assertEquals("2022-03-15", request.vehicleRegistrationDate)
        assertEquals("same month keeps the exact day", "2022-02-17", request.vehicleManfDate)
        assertEquals("2022-01-01", request(renewInput().copy(lookup = lookup, manufacturingMonth = "Jan")).vehicleManfDate)
    }

    @Test
    fun `external kit and covers are sent, mudguard only once Royal Sundaram quoted`() {
        val request = request(
            renewInput().copy(externalBifuelType = "cng", externalBifuelValue = "25000", fairPayingPassenger = true, mudguard = false)
        )
        assertEquals("yes", request.isExternalBifuel)
        assertEquals("cng", request.externalBifuelType)
        assertEquals("25000", request.externalBifuelValue)
        assertEquals("yes", request.fairingPayingPassenger)
        assertEquals("no", request.mudguard)
        val plain = testJson.encodeToString(CvPremiumInitiateRequest.serializer(), request(renewInput()))
        assertFalse(plain.contains("\"mudguard\""))
    }

    @Test
    fun `break-in is allowed only for light goods vehicles and small three wheelers`() {
        fun allowed(cls: String, sub: String = "", name: String = "", gvw: Int? = null) =
            CvFormRules.isBreakinAllowed(cls, sub, name, gvw)
        assertTrue(allowed("gcv", gvw = 3500))
        assertFalse(allowed("gcv", gvw = 3501))
        assertFalse(allowed("gcv", gvw = null))
        assertTrue(allowed("pcv", sub = "pcv_thw_lt6pass"))
        assertFalse(allowed("pcv", sub = "pcv_fw_gt6pass"))
        assertTrue(allowed("pcv", name = "Passenger Carrying Rickshaw"))
    }

    @Test
    fun `fuel cannot cross diesel after a lookup, and kits need a petrol engine`() {
        val petrol = sampleKiaVehicle().copy(
            premiumData = VehiclePremiumData(vahanFull = "TATA|ACE|PETROL|700CC", isFastlaneRegistration = true)
        )
        assertTrue(CvFormRules.isFuelChangeBlocked(petrol, "DIESEL"))
        assertFalse(CvFormRules.isFuelChangeBlocked(petrol, "EXTERNAL FITTED CNG"))
        assertFalse(CvFormRules.isFuelChangeBlocked(null, "DIESEL"))
        assertEquals(
            listOf("PETROL", "EXTERNAL FITTED CNG", "EXTERNAL FITTED LPG"),
            CvFormRules.selectableFuels(listOf("PETROL"), "gcv_public_otthw")
        )
        assertEquals(listOf("DIESEL"), CvFormRules.selectableFuels(listOf("DIESEL"), "gcv_public_otthw"))
        assertEquals(listOf("PETROL"), CvFormRules.selectableFuels(listOf("PETROL"), "pcv_tw"))
    }

    @Test
    fun `hidden covers are dropped`() {
        val all = CvQuoteFilterState(
            selectedLiabilityCoverIds = setOf(CvQuoteFilterData.COVER_MUDGUARD),
            cleanerLl = true, empPa = true, coolieLl = true, otherUse = true, conductorLl = true,
            fairPayingPassenger = true, nonFairPayingPassenger = true, imt23 = true
        )
        val goods = all.onlyOffered(CvCoverVisibility.of("gcv", isTpOnly = false, hasRoyalSundaram = true))
        assertTrue(goods.empPa && goods.coolieLl && goods.otherUse && goods.cleanerLl && goods.isMudguardSelected)
        assertFalse(goods.conductorLl || goods.fairPayingPassenger || goods.nonFairPayingPassenger)
        val passengerTp = all.onlyOffered(CvCoverVisibility.of("pcv", isTpOnly = true, hasRoyalSundaram = false))
        assertTrue(passengerTp.fairPayingPassenger && passengerTp.imt23)
        assertFalse(passengerTp.nonFairPayingPassenger || passengerTp.conductorLl || passengerTp.empPa || passengerTp.isMudguardSelected)
    }

    @Test
    fun `without number is quoted as renew`() {
        val repo = Repo()
        val vm = filledForm(repo)
        assertEquals("Mar" to "2022", vm.uiState.value.manufacturingMonth to vm.uiState.value.manufacturingYear)
        vm.act(CvAction.SubmitForm)
        assertTrue(repo.newCalls.isEmpty())
        val call = repo.renewCalls.single()
        assertNull(call.lookup)
        assertEquals(501, call.variantId)
        assertEquals("gcv_public_otthw", call.vehicleSubClass)
        assertNull(call.mudguard)
    }

    @Test
    fun `after a failed lookup the agent can continue without a number`() {
        val repo = Repo()
        val vm = CvViewModel(repo, testAppDataManager())
        vm.act(CvAction.Initialize(CvEntryMode.WITH_CV_NUMBER, "MH01AB1234"))
        assertTrue(vm.uiState.value.isVehicleLookupInProgress)
        vm.act(CvAction.ContinueWithoutVehicleInfo)
        assertFalse(vm.uiState.value.isVehicleLookupInProgress)
        assertEquals(CvEntryMode.WITHOUT_CV_NUMBER, vm.uiState.value.entryMode)
        assertEquals("", vm.uiState.value.cvNumber)
        // Coming back to the form must not look the number up again
        vm.act(CvAction.Initialize(CvEntryMode.WITH_CV_NUMBER, "MH01AB1234"))
        assertEquals(1, repo.lookups)
        assertEquals(CvEntryMode.WITHOUT_CV_NUMBER, vm.uiState.value.entryMode)
    }

    @Test
    fun `an incomplete form is not sent`() {
        val repo = Repo()
        val vm = CvViewModel(repo, testAppDataManager())
        vm.act(CvAction.Initialize(CvEntryMode.WITHOUT_CV_NUMBER, null))
        assertEquals("a renewal gets no made-up date", "", vm.uiState.value.registrationDate)
        vm.act(CvAction.CustomerNameChanged("Test User"), CvAction.SubmitForm)
        assertTrue(repo.renewCalls.isEmpty())
    }

    @Test
    fun `break-in popup stops a heavy vehicle, TP Only is let through`() {
        val repo = Repo()
        val vm = filledForm(repo, variant(gvw = 16_000), expiry = now.minusDays(5))
        vm.act(CvAction.SubmitForm)
        assertEquals(CvFormRules.BREAKIN_NOT_ALLOWED, vm.uiState.value.validationAlert?.message)
        assertTrue(repo.renewCalls.isEmpty())
        vm.act(CvAction.OnDismissValidationAlert, CvAction.PolicyTypeChanged(CvPolicyType.TP_ONLY), CvAction.SubmitForm)
        assertEquals(1, repo.renewCalls.size)
    }

    @Test
    fun `external kit value is required between 10000 and 60000`() {
        val repo = Repo()
        val vm = filledForm(repo, variant(fuel = "PETROL"))
        vm.act(CvAction.OnDraftFuelSelected("EXTERNAL FITTED CNG"), CvAction.OnDraftVariantSelected(variant(fuel = "PETROL")))
        assertTrue(vm.uiState.value.showExternalKitField)
        vm.act(CvAction.OnExternalKitValueChange("9999"), CvAction.SubmitForm)
        assertEquals(MotorQuoteMessages.EXTERNAL_KIT_VALUE_RANGE, vm.uiState.value.externalKitError)
        assertTrue(repo.renewCalls.isEmpty())
        vm.act(CvAction.OnExternalKitValueChange("25,000"), CvAction.SubmitForm)
        assertEquals("cng" to "25000", repo.renewCalls.single().let { it.externalBifuelType to it.externalBifuelValue })
    }

    @Test
    fun `a changed vehicle starts a new CRN, an unchanged one keeps it`() {
        val repo = Repo()
        val vm = filledForm(repo)
        vm.act(CvAction.SubmitForm)
        vm.act(CvAction.OnOpenEditFromResults, CvAction.SubmitForm)
        assertEquals(9001L to null, repo.renewCalls[1].let { it.crn to it.prevCrn })
        vm.act(CvAction.OnOpenEditFromResults, CvAction.OnDraftVariantSelected(variant(id = 502)), CvAction.SubmitForm)
        val changed = repo.renewCalls[2]
        assertEquals(0L to 9001L, changed.crn to changed.prevCrn)
        assertEquals("", changed.searchReferenceNumber)
    }

    @Test
    fun `Cancel on Edit restores the form and keeps the quotes`() {
        val vm = filledForm(Repo())
        vm.act(CvAction.SubmitForm)
        val before = vm.uiState.value
        vm.act(
            CvAction.OnOpenEditFromResults, CvAction.CustomerNameChanged("Other"), CvAction.OnOpenEditFromResults,
            CvAction.OnDraftVariantSelected(variant(id = 502)), CvAction.OwnershipChanged(OwnershipType.COMPANY),
            CvAction.OnCancelEditFromResults
        )
        val after = vm.uiState.value
        assertEquals("Test User", after.customerName)
        assertEquals(501, after.selectedVariant?.vehicleId)
        assertEquals(OwnershipType.INDIVIDUAL, after.ownershipType)
        assertEquals(before.selectedCpaOption, after.selectedCpaOption)
        assertEquals(before.quotes, after.quotes)
        assertFalse(after.isEditingFromResults)
    }

    @Test
    fun `server validation is shown as a popup`() {
        val repo = Repo().apply { initiateError = Resource.Error("Hey Test, not allowed", isValidation = true) }
        val vm = filledForm(repo)
        vm.act(CvAction.SubmitForm)
        assertEquals("Hey Test, not allowed", vm.uiState.value.validationAlert?.message)
        assertEquals(MotorQuoteMessages.TITLE_VALIDATION, vm.uiState.value.validationAlert?.title)
        assertEquals(QuoteFetchState.Idle, vm.uiState.value.quoteFetchState)
    }

    @Test
    fun `mudguard is offered and sent once Royal Sundaram has quoted`() {
        val repo = Repo().apply { insurerId = CvFormRules.ROYAL_SUNDARAM_ID }
        val vm = filledForm(repo)
        assertFalse(vm.uiState.value.coverVisibility.mudguard)
        vm.act(CvAction.SubmitForm)
        assertTrue(vm.uiState.value.coverVisibility.mudguard)
        vm.act(CvAction.RetryQuoteInitiation)
        assertNotNull(repo.renewCalls.last().mudguard)
    }

    @Test
    fun `clearing the add-ons is saved, and a failed save keeps the old filter`() {
        val repo = Repo()
        val vm = filledForm(repo)
        vm.act(CvAction.SubmitForm)
        val addOn = CvQuoteFilterData.addOnItems.first().id
        fun apply(ids: Set<String>) = vm.act(
            CvAction.DraftFilterUpdated(vm.uiState.value.appliedQuoteFilter.copy(selectedAddOnIds = ids)),
            CvAction.ApplyDraftFilter
        )
        apply(setOf(addOn))
        repo.saveAddonError = Resource.Error("down")
        val calls = repo.renewCalls.size
        apply(emptySet())
        assertEquals(setOf(addOn), vm.uiState.value.appliedQuoteFilter.selectedAddOnIds)
        assertEquals(calls, repo.renewCalls.size)
        repo.saveAddonError = null
        apply(emptySet())
        assertEquals(listOf(setOf(addOn), emptySet(), emptySet()), repo.savedAddons)
        assertTrue(vm.uiState.value.appliedQuoteFilter.selectedAddOnIds.isEmpty())
    }

    @Test
    fun `Reset on Additional Cover keeps the owner PA of Insurer CPA`() {
        val vm = filledForm(Repo())
        vm.act(CvAction.SubmitForm)
        assertEquals(CvCpaOption.INSURER_CPA, vm.uiState.value.selectedCpaOption)
        vm.act(CvAction.FilterCategorySelected(CvFilterCategory.ADDITIONAL_COVER), CvAction.ResetCurrentFilterCategory)
        assertEquals(setOf(CvQuoteFilterData.COVER_OWNER_DRIVER_PA), vm.uiState.value.draftQuoteFilter.selectedLiabilityCoverIds)
    }

    @Test
    fun `failed feedback reopens the dialog with the text, a saved one clears it`() {
        val repo = Repo().apply { feedbackWorks = false }
        val vm = filledForm(repo)
        vm.act(CvAction.SubmitForm)
        vm.act(CvAction.OnFeedbackRatingChange(4), CvAction.OnFeedbackTextChange("nice"), CvAction.OnSubmitFeedback)
        assertTrue(vm.uiState.value.showFeedbackDialog)
        assertEquals("nice", vm.uiState.value.feedbackText)
        repo.feedbackWorks = true
        vm.act(CvAction.OnSubmitFeedback)
        assertFalse(vm.uiState.value.showFeedbackDialog)
        assertEquals("", vm.uiState.value.feedbackText)
        assertTrue(repo.feedbacks.all { it.isPositive && it.crn == 9001L && it.searchReferenceNumber == "SRN-CV_77" })
    }

    private companion object {
        /** What the app's date picker returns. */
        val PICKER_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }
}
