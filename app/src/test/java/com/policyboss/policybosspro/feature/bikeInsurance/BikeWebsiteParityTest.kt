package com.policyboss.policybosspro.feature.bikeInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.buildBikeRenewPremiumInitiateRequest
import com.policyboss.policybosspro.feature.bikeInsurance.data.mapper.toBikeQuoteList
import com.policyboss.policybosspro.feature.bikeInsurance.data.model.BikePremiumListResponseDto
import com.policyboss.policybosspro.feature.bikeInsurance.data.repository.BikeInsuranceRepository
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeAction
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCompareQuotesMapper
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeCpaOption
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeEntryMode
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeFormRules
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyBreakupDetails
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikePolicyType
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeRenewPremiumInput
import com.policyboss.policybosspro.feature.bikeInsurance.model.BikeUiState
import com.policyboss.policybosspro.feature.bikeInsurance.viewmodel.BikeViewModel
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.FuelVariantCatalog
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.feature.carInsurance.model.OwnershipType
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleModel
import com.policyboss.policybosspro.feature.carInsurance.model.VehiclePremiumData
import com.policyboss.policybosspro.feature.carInsurance.sampleKiaVehicle
import com.policyboss.policybosspro.feature.carInsurance.testAppDataManager
import com.policyboss.policybosspro.feature.carInsurance.testJson
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Bike items of docs/bike_cv_insurance_audit_report.html. */
@OptIn(ExperimentalCoroutinesApi::class)
class BikeWebsiteParityTest {

    private val dispatcher = StandardTestDispatcher()
    private val now = LocalDate.now()
    private fun form(date: LocalDate) = NewCarDateRules.formatFormDate(date)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun bike(registration: LocalDate, cc: String = "199") = sampleKiaVehicle("MH05FN6435").copy(
        modelId = "943",
        variantId = "50034",
        cubicCapacity = cc,
        rtoCode = "583",
        registrationDate = form(registration),
        manufacturingMonth = "Jan",
        manufacturingYear = registration.year.toString(),
        premiumData = VehiclePremiumData(
            vahanCubicCapacity = cc,
            vahanFull = "BAJAJ|PULSAR|PETROL|${cc}CC",
            isFastlaneRegistration = true
        )
    )

    private class Repo(private val vehicle: VehicleInfoDomain?) : BikeInsuranceRepository(
        bikeInsuranceApi = BikeInsuranceTest.ThrowingBikeApi(),
        appDataManager = testAppDataManager(),
        json = testJson,
        vehicleInfoSessionProvider = VehicleInfoSessionProvider()
    ) {
        override suspend fun getVehicleInfo(registrationNumber: String): Resource<VehicleInfoDomain> =
            vehicle?.let { Resource.Success(it) } ?: Resource.Error("Session Expired")
        override suspend fun getModelList(forceRefresh: Boolean): Resource<List<VehicleModel>> = Resource.Error("down")
        override suspend fun getPreferredMakeModels(): Resource<List<VehicleModel>> = Resource.Error("down")
        override suspend fun getFuelVariants(modelId: String, makeName: String, ccMin: Int?, ccMax: Int?): Resource<FuelVariantCatalog> =
            Resource.Error("down")
        override suspend fun getPreviousInsurers(): Resource<List<DropdownOption<String>>> = Resource.Error("down")
        override suspend fun getRtoList(forceRefresh: Boolean): Resource<List<RtoItem>> = Resource.Error("down")
    }

    private fun lookedUp(vehicle: VehicleInfoDomain): BikeViewModel =
        BikeViewModel(Repo(vehicle), testAppDataManager()).also {
            it.initForMode(BikeEntryMode.WITH_BIKE_NUMBER, "MH05FN6435")
            dispatcher.scheduler.advanceUntilIdle()
        }

    private fun renewInput(policyType: BikePolicyType = BikePolicyType.COMPREHENSIVE) = BikeRenewPremiumInput(
        vehicle = bike(LocalDate.of(2020, 1, 1)),
        customerName = "Test User",
        ownershipType = OwnershipType.INDIVIDUAL,
        policyType = policyType,
        ncbPercent = "20",
        policyExpiryDate = "31-Dec-2026",
        previousInsurerId = "45",
        tpInsurerId = ""
    )

    private fun request(input: BikeRenewPremiumInput) =
        buildBikeRenewPremiumInitiateRequest(input, ssId = "0", appVersion = "test", today = LocalDate.of(2026, 12, 25))

    @Test
    fun `renew request without an existing policy is a break-in`() {
        val request = request(renewInput().copy(hasExistingPolicy = false, policyExpiryDate = "", previousInsurerId = ""))
        assertEquals("yes", request.isBreakin)
        assertEquals("no", request.isPolicyExist)
        assertEquals("2026-09-25", request.policyExpiryDate)
        assertEquals("0", request.vehicleNcbCurrent)
        assertEquals("yes", request.isClaimExists)
    }

    @Test
    fun `company bikes cover employees except for OD Only`() {
        val company = renewInput().copy(ownershipType = OwnershipType.COMPANY)
        assertEquals("yes", request(company).isLlEmp)
        assertEquals("no", request(company.copy(policyType = BikePolicyType.OD_ONLY)).isLlEmp)
        assertEquals("no", request(renewInput()).isLlEmp)
    }

    @Test
    fun `a bike under 5 years opens on OD Only, an older one on Comprehensive`() {
        val young = lookedUp(bike(now.minusYears(5).plusDays(1))).uiState.value
        assertEquals(BikePolicyType.OD_ONLY, young.policyType)
        assertTrue(young.showOdOnlyNote)
        assertEquals("Do You Have Existing Comprehensive Policy?", young.existingPolicyQuestion)

        val old = lookedUp(bike(now.minusYears(5))).uiState.value
        assertEquals(BikePolicyType.COMPREHENSIVE, old.policyType)
        assertFalse(old.showOdOnlyNote)
        assertEquals("Do You Have Existing Policy?", old.copy(policyType = BikePolicyType.TP_ONLY).existingPolicyQuestion)
        assertEquals(BikePolicyType.COMPREHENSIVE, BikeFormRules.defaultRenewPolicy(null, now))
    }

    @Test
    fun `variant of another CC slab is refused after a lookup`() {
        val vm = lookedUp(bike(now.minusYears(6)))
        vm.onAction(BikeAction.OnDraftVariantSelected(CarVariantItem("1", "125", "PETROL", cubicCapacity = "125")))
        assertEquals("50034", vm.uiState.value.variantId)
        assertEquals(MotorQuoteMessages.VAHAN_CC_ALERT, vm.uiState.value.validationAlert?.message)
        assertEquals("Close", vm.uiState.value.validationAlert?.confirmLabel)

        vm.onAction(BikeAction.OnDismissValidationAlert)
        vm.onAction(BikeAction.OnPickQuoteVariant(CarVariantItem("2", "400", "PETROL", cubicCapacity = "400")))
        assertFalse(vm.uiState.value.showVariantConfirmDialog)
        assertEquals(MotorQuoteMessages.TITLE_VAHAN_CC_ALERT, vm.uiState.value.validationAlert?.title)

        vm.onAction(BikeAction.OnPickQuoteVariant(CarVariantItem("3", "160", "PETROL", cubicCapacity = "160")))
        assertTrue(vm.uiState.value.showVariantConfirmDialog)
    }

    @Test
    fun `after a failed lookup the agent can continue without a number`() {
        val vm = BikeViewModel(Repo(vehicle = null), testAppDataManager())
        vm.initForMode(BikeEntryMode.WITH_BIKE_NUMBER, "MH05FN6435")
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.isVehicleLookupInProgress)
        vm.onAction(BikeAction.OnContinueWithoutVehicleInfo)
        dispatcher.scheduler.advanceUntilIdle()
        // Coming back to the form must not look the number up again
        vm.initForMode(BikeEntryMode.WITH_BIKE_NUMBER, "MH05FN6435")
        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(vm.uiState.value.isVehicleLookupInProgress)
        assertEquals(BikeEntryMode.WITHOUT_BIKE_NUMBER, vm.uiState.value.entryMode)
    }

    @Test
    fun `summary shows the bike number, else the RTO`() {
        val state = BikeUiState(selectedRtoItem = RtoItem(583, "MH05", "Kalyan"))
        assertEquals("MH-05", state.registrationOrRto)
        assertEquals("MH-05-FN-6435", state.copy(registrationNumber = "MH-05-FN-6435").registrationOrRto)
    }

    @Test
    fun `CC slab edges`() {
        val vehicle = bike(now.minusYears(6), cc = "150")
        assertTrue(BikeFormRules.isVariantBlocked(vehicle, "149"))
        assertFalse(BikeFormRules.isVariantBlocked(vehicle, "349"))
        assertTrue(BikeFormRules.isVariantBlocked(vehicle, "350"))
        assertFalse("no lookup", BikeFormRules.isVariantBlocked(null, "350"))
    }

    @Test
    fun `nothing is made up when the lists fail or no vehicle is chosen`() {
        val vm = BikeViewModel(Repo(bike(now)), testAppDataManager())
        vm.initForMode(BikeEntryMode.WITHOUT_BIKE_NUMBER)
        dispatcher.scheduler.advanceUntilIdle()
        val state = vm.uiState.value
        assertTrue(state.brandModels.isEmpty())
        assertEquals("", state.registrationDate + state.manufacturingMonth + state.manufacturingYear)
        assertEquals(0f, state.draftQuoteFilter.maxIdv)
    }

    @Test
    fun `registration date fills the manufacturing month and year`() {
        val vm = BikeViewModel(Repo(bike(now)), testAppDataManager())
        vm.initForMode(BikeEntryMode.WITHOUT_BIKE_NUMBER)
        dispatcher.scheduler.advanceUntilIdle()
        vm.onAction(BikeAction.OnOpenDatePicker(DatePickerType.REGISTRATION))
        vm.onAction(BikeAction.OnDateSelected("15/03/2022"))
        val state = vm.uiState.value
        assertEquals("Mar" to "2022", state.manufacturingMonth to state.manufacturingYear)
        assertEquals(listOf("2022", "2021", "2020"), state.selectableManufacturingYears)
        assertEquals(listOf("Jan", "Feb", "Mar"), state.selectableManufacturingMonths)
    }

    @Test
    fun `claim and NCB are hidden once the policy expired over 90 days ago`() {
        val state = BikeUiState(entryMode = BikeEntryMode.WITHOUT_BIKE_NUMBER, policyExpiryDate = form(now.minusDays(90)))
        assertTrue(state.shouldShowClaimAndNcb)
        assertFalse(state.copy(policyExpiryDate = form(now.minusDays(91))).shouldShowClaimAndNcb)
    }

    @Test
    fun `paid driver and unnamed passenger covers and the CNG kit have their own rows`() {
        val dto = testJson.decodeFromString(
            BikePremiumListResponseDto.serializer(),
            """
            {"Summary":{"Request_Unique_Id":"SRN-1","PB_CRN":1,"Status":"complete","Total":1,"Pending":0,"Success":1,"Fail":0},
             "Response":[{"Service_Log_Id":1,"Insurer_Id":18,"Addon_Mode":"ALACARTE",
               "Insurer":{"Insurer_ID":18,"Insurer_Code":"SHRIRAM","Insurer_Name":"Shriram General"},
               "LM_Custom_Request":{"vehicle_expected_idv":80000},
               "Premium_Breakup":{
                 "own_damage":{"od_basic":1000,"od_cng_lpg":60,"od_final_premium":1060},
                 "liability":{"tp_basic":1300,"tp_cng_lpg":70,"tp_cover_occupants_ll":250,"tp_cover_paid_driver_ll":50,
                   "tp_cover_occupants_pa":280,"tp_cover_unnamed_passenger_pa":90,"tp_final_premium":2040},
                 "net_premium":3100,"service_tax":558,"final_premium":3658}}]}
            """.trimIndent()
        )
        val quote = dto.toBikeQuoteList("SRN-1").quotes.single()
        val state = BikeUiState(cpaOption = BikeCpaOption.NO_CPA)
        val breakup = BikePolicyBreakupDetails.fromQuote(quote, state)
        val amounts = (breakup.sectionI.rows + breakup.sectionII.rows + breakup.sectionIII.rows + breakup.sectionIV!!.rows)
            .associate { it.label to it.amount }
        assertEquals(60, amounts["Bi Fuel Kit"])
        assertEquals(70, amounts["Bi Fuel Kit Liability"])
        assertEquals(250, amounts["Legal Liability to Occupants / Pillion Rider"])
        assertEquals(50, amounts["Legal Liability To Paid Driver"])
        assertEquals(280, amounts["III (ii) PA Cover for Occupants / Pillion Rider"])
        assertEquals(90, amounts["III (iii) PA Cover for Unnamed Passenger"])
        assertEquals(300, breakup.sectionII.totalAmount)
        assertEquals(370, breakup.sectionIII.totalAmount)

        val compareRows = BikeCompareQuotesMapper.map(listOf(quote), state).tpSection.rows.associate { it.label to it.values.single() }
        assertEquals("₹50", compareRows["Legal Liability To Paid Driver"])
        assertEquals("₹90", compareRows["III (iii) PA Cover for Unnamed Passenger"])

        // The "no PA cover" note is only for an individual who chose No CPA
        assertTrue(breakup.showNoPaDisclaimer)
        listOf(
            state.copy(ownershipType = OwnershipType.COMPANY),
            state.copy(policyType = BikePolicyType.OD_ONLY),
            state.copy(cpaOption = BikeCpaOption.INSURER_CPA)
        ).forEach { assertFalse(BikePolicyBreakupDetails.fromQuote(quote, it).showNoPaDisclaimer) }
        assertNull(quote.buyNowUrl)
    }
}
