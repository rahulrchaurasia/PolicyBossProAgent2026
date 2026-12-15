package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.RtoAutoBindResult
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.isVehicleFound
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.resolveRtoAutoBind
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.toDomain
import com.policyboss.policybosspro.feature.carInsurance.data.model.VehicleInfoResponseDto
import com.policyboss.policybosspro.feature.carInsurance.data.repository.CarInsuranceRepository
import com.policyboss.policybosspro.feature.carInsurance.data.repository.VehicleInfoSessionProvider
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import com.policyboss.policybosspro.ui.components.dropDown.DropdownOption
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class RtoLookupAndValidationTest {

    private val testDispatcher = StandardTestDispatcher()

    private val sampleRtos = listOf(
        RtoItem(579, "MH01", "Mumbai-Tardeo", "A"),
        RtoItem(583, "MH05", "Kalyan", "B"),
        RtoItem(584, "MH05", "Ulhasnagar", "B"),
        RtoItem(585, "MH05", "Dombivli", "B"),
        RtoItem(586, "MH05", "Ambernath", "B"),
        RtoItem(587, "MH05", "Badlapur", "B"),
        RtoItem(701, "RJ14", "Jaipur", "B")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun repositoryWithRealParser(): CarInsuranceRepository = CarInsuranceRepository(
        carInsuranceApi = ThrowingCarInsuranceApi(),
        appDataManager = testAppDataManager(),
        json = testJson,
        vehicleInfoSessionProvider = VehicleInfoSessionProvider()
    )

    @Test
    fun `parseRtoList flattens nested Rtolist entries across states and trims fields`() {
        val rawJson = """
            [
              {
                "_id": "s1",
                "VehicleCity_RTOCode": "MH05",
                "State_Name": "Maharashtra",
                "Rtolist": [
                  {
                    "RTO_City": " Kalyan \n",
                    "VehicleTariff_Zone": " B ",
                    "VehicleCity_RTOCode": " MH05 \n",
                    "VehicleCity_Id": 583
                  },
                  {
                    "RTO_City": "Ulhasnagar",
                    "VehicleTariff_Zone": "B",
                    "VehicleCity_RTOCode": "MH05",
                    "VehicleCity_Id": 584
                  }
                ]
              },
              {
                "_id": "s2",
                "VehicleCity_RTOCode": "RJ14",
                "State_Name": "Rajasthan",
                "Rtolist": [
                  {
                    "RTO_City": "Jaipur",
                    "VehicleTariff_Zone": "B",
                    "VehicleCity_RTOCode": "RJ14",
                    "VehicleCity_Id": 701
                  },
                  {
                    "RTO_City": "Invalid",
                    "VehicleTariff_Zone": "B",
                    "VehicleCity_RTOCode": "XX00",
                    "VehicleCity_Id": 0
                  }
                ]
              }
            ]
        """.trimIndent()

        val items = repositoryWithRealParser().parseRtoList(testJson.parseToJsonElement(rawJson))

        assertEquals(3, items.size)
        assertEquals(RtoItem(583, "MH05", "Kalyan", "B"), items[0])
        assertEquals("MH05 - Kalyan", items[0].displayText)
        assertEquals(RtoItem(584, "MH05", "Ulhasnagar", "B"), items[1])
        assertEquals(RtoItem(701, "RJ14", "Jaipur", "B"), items[2])
    }

    @Test
    fun `vehicle_info_user fixture auto-binds by PD_VehicleCity_Id`() {
        val raw = javaClass.classLoader!!
            .getResource("vehicle/vehicle_info_MH01BB0197.json")!!
            .readText()
        val dto = testJson.decodeFromString(VehicleInfoResponseDto.serializer(), raw)
        assertTrue(dto.isVehicleFound())

        val domain = dto.toDomain("MH01BB0197")
        assertEquals(579, domain.pdVehicleCityId)

        val matched = resolveRtoAutoBind(domain, sampleRtos)
        assertEquals(RtoAutoBindResult.Matched(RtoItem(579, "MH01", "Mumbai-Tardeo", "A")), matched)
    }

    @Test
    fun `fallback derives RTO code from fla_rto_geo or state_cd plus rto_cd when PD_VehicleCity_Id missing`() {
        val dtoWithRtoNameMatch = testJson.decodeFromString(
            VehicleInfoResponseDto.serializer(),
            """
            {
              "Status": "Success",
              "Make_Name": "MAHINDRA",
              "Model_Name": "SCORPIO",
              "Variant_Name": "Z8",
              "Fuel_Name": "DIESEL",
              "PD_VehicleCity_Id": 0,
              "VehicleCity_Id": 0,
              "RTO_Name": "KALYAN",
              "FastlaneResponse_Obj": {
                "owner_name": "DEEKSHA",
                "vehicle": {
                  "fla_rto_geo": "MH05",
                  "state_cd": "MH",
                  "rto_cd": "5"
                }
              }
            }
            """.trimIndent()
        )
        val matchedDomain = dtoWithRtoNameMatch.toDomain("MH05AB1234")
        assertEquals("MH05", matchedDomain.derivedRtoCode)
        assertEquals(
            RtoAutoBindResult.Matched(RtoItem(583, "MH05", "Kalyan", "B")),
            resolveRtoAutoBind(matchedDomain, sampleRtos)
        )

        val dtoWithoutCityMatch = testJson.decodeFromString(
            VehicleInfoResponseDto.serializer(),
            """
            {
              "Status": "Success",
              "Make_Name": "MAHINDRA",
              "Model_Name": "SCORPIO",
              "Variant_Name": "Z8",
              "Fuel_Name": "DIESEL",
              "FastlaneResponse_Obj": {
                "owner_name": "DEEKSHA",
                "vehicle": {
                  "state_cd": "MH",
                  "rto_cd": "5"
                }
              }
            }
            """.trimIndent()
        )
        val prefillDomain = dtoWithoutCityMatch.toDomain("MH05AB1234")
        assertEquals("MH05", prefillDomain.derivedRtoCode)
        assertEquals(RtoAutoBindResult.PrefillCode("MH05"), resolveRtoAutoBind(prefillDomain, sampleRtos))
    }

    @Test
    fun `NewCarViewModel auto-binds MH05 Kalyan even when getrto completes after vehicle_info_user`() = runTest {
        val deferredRtos = CompletableDeferred<Resource<List<RtoItem>>>()
        val vehicle = sampleKiaVehicle("MH05AB1234").copy(
            pdVehicleCityId = 583,
            rtoCode = "583",
            rtoName = "Kalyan"
        )
        val repo = FakeCarInsuranceRepository(
            vehicleInfo = { Resource.Success(vehicle) },
            rtos = { deferredRtos.await() }
        )

        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05AB1234")
        testDispatcher.scheduler.advanceUntilIdle()

        // vehicle_info_user finished before getrto: lookup done, waiting for rtos
        assertNull(vm.uiState.value.selectedRtoItem)

        deferredRtos.complete(Resource.Success(sampleRtos))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(RtoItem(583, "MH05", "Kalyan", "B"), state.selectedRtoItem)
        assertEquals("MH05 - Kalyan", state.rtoSearchQuery)
        assertEquals("583", state.selectedRto?.value)
        assertNull(state.rtoError)
    }

    @Test
    fun `NewCarViewModel prefills RTO code without selecting item when only fla_rto_geo matches multiple cities`() {
        val vehicle = sampleKiaVehicle("MH05AB1234").copy(
            pdVehicleCityId = 0,
            rtoCode = "",
            rtoName = "",
            derivedRtoCode = "MH05"
        )
        val repo = FakeCarInsuranceRepository(
            vehicleInfo = { Resource.Success(vehicle) },
            rtos = { Resource.Success(sampleRtos) }
        )

        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05AB1234")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertNull(state.selectedRtoItem)
        assertNull(state.selectedRto)
        assertEquals("MH05", state.rtoSearchQuery)
        assertEquals(5, state.filteredRtoItems.size)
        assertFalse(state.hasValidRtoSelection)
    }

    @Test
    fun `manual RTO edit clears selection and blocks submit until dropdown item is picked`() {
        val quoteRequests = mutableListOf<com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteRequest>()
        val repo = object : FakeCarInsuranceRepository(rtos = { Resource.Success(sampleRtos) }) {
            override suspend fun getCarQuotes(
                request: com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteRequest
            ): Resource<com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteResponse> {
                quoteRequests += request
                // At least one real plan: an empty response now shows "no quotes", never sample data
                return Resource.Success(
                    com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteResponse(
                        quotes = listOf(
                            com.policyboss.policybosspro.feature.carInsurance.data.model.MotorQuoteDto(id = "ACKO-01")
                        )
                    )
                )
            }
        }
        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.NEW_CAR)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onAction(NewCarAction.OnCustomerNameChange("Deeksha Singh"))
        vm.onAction(
            NewCarAction.OnDraftVariantSelected(
                com.policyboss.policybosspro.feature.carInsurance.model.CarVariantItem(
                    "7788", "Z8", "DIESEL", modelId = "SCORPIO_N", fuelId = "2", cubicCapacity = "2198"
                )
            )
        )
        vm.onAction(NewCarAction.OnDateSelected("05-Jul-2025"))
        vm.onAction(NewCarAction.UpdateManufacturingMonth("Apr"))
        vm.onAction(NewCarAction.UpdateManufacturingYear("2025"))
        vm.onAction(NewCarAction.OnConsentChange(true))

        // Typing MH05 without picking an option leaves selection null & filters to 5 cities
        vm.onAction(NewCarAction.OnRtoQueryChange("MH05"))
        assertNull(vm.uiState.value.selectedRtoItem)
        assertNull(vm.uiState.value.selectedRto)
        assertEquals(5, vm.uiState.value.filteredRtoItems.size)

        // Attempt submit -> blocked with exact inline error
        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Please select a valid RTO from the dropdown", vm.uiState.value.rtoError)
        assertTrue(quoteRequests.isEmpty())

        // Pick Kalyan (583) -> clears error and stores selected RtoItem
        val kalyan = RtoItem(583, "MH05", "Kalyan", "B")
        vm.onAction(NewCarAction.OnRtoItemSelected(kalyan))
        assertEquals("MH05 - Kalyan", vm.uiState.value.rtoSearchQuery)
        assertEquals(kalyan, vm.uiState.value.selectedRtoItem)
        assertNull(vm.uiState.value.rtoError)

        // Manually editing clears selection again
        vm.onAction(NewCarAction.OnRtoQueryChange("MH05 - Kal"))
        assertNull(vm.uiState.value.selectedRtoItem)
        assertNull(vm.uiState.value.selectedRto)

        // Pick Ulhasnagar (584) and submit -> quote request receives "584" / "MH05 - Ulhasnagar"
        val ulhasnagar = RtoItem(584, "MH05", "Ulhasnagar", "B")
        vm.onAction(NewCarAction.OnRtoItemSelected(ulhasnagar))
        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        // New car is priced through premium_initiate (vehicle_insurance_type new), not the old quote call
        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
        assertTrue(quoteRequests.isEmpty())
        val newCarVehicle = repo.newCarPremiumInputs.single().vehicle
        assertEquals(584, newCarVehicle.rtoId)
        assertEquals("MH05", newCarVehicle.rtoCode)
    }

    @Test
    fun `WITH_CAR_NUMBER passes chosen RtoItem VehicleCity_Id downstream to premium_initiate`() {
        val vehicle = sampleKiaVehicle("MH05AB1234").copy(
            pdVehicleCityId = 0,
            rtoCode = "",
            rtoName = "",
            derivedRtoCode = "MH05"
        )
        val repo = FakeCarInsuranceRepository(
            vehicleInfo = { Resource.Success(vehicle) },
            rtos = { Resource.Success(sampleRtos) }
        )
        val vm = NewCarViewModel(repo)
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05AB1234")
        testDispatcher.scheduler.advanceUntilIdle()

        // Prefilled with MH05, must select from dropdown before submitting
        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("Please select a valid RTO from the dropdown", vm.uiState.value.rtoError)
        assertTrue(repo.premiumInitiateInputs.isEmpty())

        // Pick Kalyan (583) -> passes 583 as rtoCode (mapped to rto_id) in premiumInitiate
        vm.onAction(NewCarAction.OnRtoItemSelected(RtoItem(583, "MH05", "Kalyan", "B")))
        vm.onAction(NewCarAction.OnGetQuotesClick)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.quoteState is QuoteFetchState.Success)
        assertEquals("583", repo.premiumInitiateInputs.single().vehicle.rtoCode)
    }

    @Test
    fun `DropdownOption fallback without rtoList remains supported when selectedRto set directly`() {
        val vm = NewCarViewModel(FakeCarInsuranceRepository())
        vm.initForMode(entryMode = CarEntryMode.WITHOUT_CAR_NUMBER)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onAction(NewCarAction.OnRtoSelected(DropdownOption("701", "RJ14 - Jaipur")))
        assertTrue(vm.uiState.value.hasValidRtoSelection)
    }
}
