package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.mapper.resolveLockedRtoCode
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiState
import com.policyboss.policybosspro.feature.carInsurance.model.RtoItem
import com.policyboss.policybosspro.feature.carInsurance.model.VehicleInfoDomain
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The "Registration details" sheet is locked to the vehicle lookup's RTO code in the renew flow. */
@OptIn(ExperimentalCoroutinesApi::class)
class RtoSheetLockTest {

    private val testDispatcher = StandardTestDispatcher()

    private val kalyan = RtoItem(583, "MH05", "Kalyan", "B")
    private val ulhasnagar = RtoItem(584, "MH05", "Ulhasnagar", "B")
    private val rtos = listOf(
        RtoItem(579, "MH01", "Mumbai-Tardeo", "A"),
        kalyan,
        ulhasnagar,
        RtoItem(585, "MH05", "Dombivli", "B"),
        RtoItem(701, "RJ14", "Jaipur", "B"),
        RtoItem(702, "RJ14", "Jaipur Rural", "B")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun vehicle(regNo: String, derivedCode: String, cityId: Int = 0): VehicleInfoDomain =
        sampleKiaVehicle(regNo).copy(
            pdVehicleCityId = cityId,
            rtoCode = "",
            rtoName = "",
            derivedRtoCode = derivedCode
        )

    private fun lookedUpViewModel(vararg vehicles: Pair<String, VehicleInfoDomain>): NewCarViewModel {
        val byRegNo = vehicles.toMap()
        val repo = FakeCarInsuranceRepository(
            vehicleInfo = { Resource.Success(byRegNo.getValue(it)) },
            rtos = { Resource.Success(rtos) }
        )
        return NewCarViewModel(repo)
    }

    // --- resolveLockedRtoCode -------------------------------------------------------------

    @Test
    fun `lock code is the RTO list spelling of the lookup code, whatever the input format`() {
        assertEquals("MH05", resolveLockedRtoCode(vehicle("X", "mh-05"), rtos))
        assertEquals("RJ14", resolveLockedRtoCode(vehicle("X", "RJ 14"), rtos))
    }

    @Test
    fun `no lock when the lookup has no code or the code is not in the RTO list`() {
        assertNull(resolveLockedRtoCode(vehicle("X", ""), rtos))
        assertNull(resolveLockedRtoCode(vehicle("X", "DL01"), rtos))
        assertNull(resolveLockedRtoCode(vehicle("X", "MH05"), emptyList()))
    }

    // --- NewCarUiState filtering ----------------------------------------------------------

    @Test
    fun `locked list shows only rows with the locked code`() {
        val state = NewCarUiState(rtoList = rtos, lockedRtoCode = "MH05")
        assertEquals(listOf(583, 584, 585), state.lockedRtoItems.map { it.vehicleCityId })
        assertEquals(listOf(583, 584, 585), state.filteredRtoItems.map { it.vehicleCityId })
    }

    @Test
    fun `typed text narrows the locked list and never reaches other codes`() {
        val locked = NewCarUiState(rtoList = rtos, lockedRtoCode = "MH05")
        assertEquals(listOf(kalyan), locked.copy(rtoSearchQuery = "kal").filteredRtoItems)
        assertTrue(locked.copy(rtoSearchQuery = "Jaipur").filteredRtoItems.isEmpty())
    }

    @Test
    fun `without a lock the full list and normal search are used`() {
        val state = NewCarUiState(rtoList = rtos)
        assertEquals(rtos, state.lockedRtoItems)
        assertEquals(2, state.copy(rtoSearchQuery = "Jaipur").filteredRtoItems.size)
    }

    // --- NewCarViewModel ------------------------------------------------------------------

    @Test
    fun `renew lookup with an RTO code locks the sheet and keeps auto-selection`() {
        val vm = lookedUpViewModel("MH05FV7909" to vehicle("MH05FV7909", "MH05", cityId = 583))
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05FV7909")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("MH05", state.lockedRtoCode)
        assertEquals(kalyan, state.selectedRtoItem)
        assertEquals(3, state.lockedRtoItems.size)
    }

    @Test
    fun `picking another city keeps the lock`() {
        val vm = lookedUpViewModel("MH05FV7909" to vehicle("MH05FV7909", "MH05", cityId = 583))
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05FV7909")
        testDispatcher.scheduler.advanceUntilIdle()

        vm.onAction(NewCarAction.OnRtoItemSelected(ulhasnagar))

        assertEquals("MH05", vm.uiState.value.lockedRtoCode)
        assertEquals(ulhasnagar, vm.uiState.value.selectedRtoItem)
    }

    @Test
    fun `renew lookup without an RTO code leaves the sheet unlocked`() {
        val vm = lookedUpViewModel("AB12" to vehicle("AB12", ""))
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "AB12")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(vm.uiState.value.lockedRtoCode)
        assertEquals(rtos, vm.uiState.value.lockedRtoItems)
    }

    @Test
    fun `a new lookup switches the lock to the new code`() {
        val vm = lookedUpViewModel(
            "MH05FV7909" to vehicle("MH05FV7909", "MH05", cityId = 583),
            "RJ14AB1234" to vehicle("RJ14AB1234", "RJ14", cityId = 701)
        )
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05FV7909")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("MH05", vm.uiState.value.lockedRtoCode)

        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14AB1234")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("RJ14", vm.uiState.value.lockedRtoCode)
    }

    @Test
    fun `continuing without vehicle info removes the lock`() {
        val vm = lookedUpViewModel("MH05FV7909" to vehicle("MH05FV7909", "MH05", cityId = 583))
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "MH05FV7909")
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals("MH05", vm.uiState.value.lockedRtoCode)

        vm.onAction(NewCarAction.OnContinueWithoutVehicleInfo)
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(vm.uiState.value.lockedRtoCode)
        assertEquals(rtos, vm.uiState.value.lockedRtoItems)
    }
}
