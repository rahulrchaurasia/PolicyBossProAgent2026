package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CarInsuranceData
import com.policyboss.policybosspro.feature.carInsurance.model.DatePickerType
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarDateRules
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** New car registration / manufacturing limits, matching the PolicyBoss website. */
@OptIn(ExperimentalCoroutinesApi::class)
class NewCarDateRulesTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val allMonths = CarInsuranceData.months

    // ---------------------------------------------------------------- Rules

    @Test
    fun `registration can go back 6 months`() {
        assertEquals(LocalDate.of(2026, 6, 15), NewCarDateRules.earliestRegistration(LocalDate.of(2026, 12, 15)))
        // Across a year boundary
        assertEquals(LocalDate.of(2026, 8, 10), NewCarDateRules.earliestRegistration(LocalDate.of(2027, 2, 10)))
    }

    @Test
    fun `manufacturing years are the registration year and the two before it`() {
        assertEquals(listOf("2026", "2025", "2024"), NewCarDateRules.manufacturingYears(LocalDate.of(2026, 12, 15)))
        assertEquals(listOf("2027", "2026", "2025"), NewCarDateRules.manufacturingYears(LocalDate.of(2027, 1, 5)))
    }

    @Test
    fun `months stop at the registration month in the registration year only`() {
        val registration = LocalDate.of(2026, 7, 20)
        assertEquals(listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul"), NewCarDateRules.manufacturingMonths("2026", registration))
        assertEquals(allMonths, NewCarDateRules.manufacturingMonths("2025", registration))
        // January registration: only Jan in that year
        assertEquals(listOf("Jan"), NewCarDateRules.manufacturingMonths("2027", LocalDate.of(2027, 1, 3)))
    }

    @Test
    fun `invalid manufacturing choices move to the nearest valid value`() {
        val registration = LocalDate.of(2026, 7, 20)
        // Month after registration month -> registration month
        assertEquals("Jul" to "2026", NewCarDateRules.clampManufacturing("Dec", "2026", registration))
        // Year outside the list -> registration year (month then clamped too)
        assertEquals("Jul" to "2026", NewCarDateRules.clampManufacturing("Dec", "2021", registration))
        // Valid stays as is
        assertEquals("Dec" to "2025", NewCarDateRules.clampManufacturing("Dec", "2025", registration))
        assertEquals("Mar" to "2026", NewCarDateRules.clampManufacturing("Mar", "2026", registration))
    }

    @Test
    fun `manufacturing after registration or over 2 years before is an error`() {
        val registration = LocalDate.of(2026, 7, 20)
        assertEquals(
            NewCarDateRules.ERROR_MANUFACTURED_AFTER_REGISTRATION,
            NewCarDateRules.manufacturingError("Aug", "2026", registration)
        )
        assertEquals(
            NewCarDateRules.ERROR_MANUFACTURED_TOO_EARLY,
            NewCarDateRules.manufacturingError("Dec", "2023", registration)
        )
        assertNull(NewCarDateRules.manufacturingError("Jul", "2026", registration))
        assertNull(NewCarDateRules.manufacturingError("Jan", "2024", registration))
    }

    @Test
    fun `form dates parse from both picker and display formats`() {
        assertEquals(LocalDate.of(2026, 12, 15), NewCarDateRules.parseFormDate("15-Dec-2026"))
        assertEquals(LocalDate.of(2026, 12, 15), NewCarDateRules.parseFormDate("15/12/2026"))
        assertNull(NewCarDateRules.parseFormDate(""))
        assertEquals("05-Jul-2026", NewCarDateRules.formatFormDate(LocalDate.of(2026, 7, 5)))
    }

    // ---------------------------------------------------------------- ViewModel

    private val pickerFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val monthFormat = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)

    private fun newCarViewModel(): NewCarViewModel {
        val vm = NewCarViewModel(FakeCarInsuranceRepository())
        vm.initForMode(entryMode = CarEntryMode.NEW_CAR)
        testDispatcher.scheduler.advanceUntilIdle()
        return vm
    }

    @Test
    fun `new car opens with today and only valid manufacturing choices`() {
        val today = LocalDate.now()
        val state = newCarViewModel().uiState.value

        assertEquals(NewCarDateRules.formatFormDate(today), state.registrationDate)
        assertEquals(NewCarDateRules.manufacturingYears(today), state.manufacturingYears)
        assertEquals(allMonths.take(today.monthValue), state.manufacturingMonths)
        assertEquals(today.format(monthFormat), state.manufacturingMonth)
        assertEquals(today.year.toString(), state.manufacturingYear)
        assertNull(state.newCarDateError)
    }

    @Test
    fun `picking an earlier registration date narrows and fits the manufacturing date`() {
        val vm = newCarViewModel()
        val registration = LocalDate.now().minusMonths(5)

        vm.onAction(NewCarAction.OnOpenDatePicker(DatePickerType.REGISTRATION))
        vm.onAction(NewCarAction.OnDateSelected(registration.format(pickerFormat)))

        val state = vm.uiState.value
        // Stored in the form's display format, not the picker's dd/MM/yyyy
        assertEquals(NewCarDateRules.formatFormDate(registration), state.registrationDate)
        assertEquals(NewCarDateRules.manufacturingYears(registration), state.manufacturingYears)
        // Manufacturing was today's month, which is after the new registration month
        assertEquals(registration.format(monthFormat), state.manufacturingMonth)
        assertEquals(registration.year.toString(), state.manufacturingYear)
        assertNull(state.newCarDateError)
    }

    @Test
    fun `changing the manufacturing year updates the month list`() {
        val vm = newCarViewModel()
        val today = LocalDate.now()

        vm.onAction(NewCarAction.UpdateManufacturingYear((today.year - 1).toString()))
        assertEquals(allMonths, vm.uiState.value.manufacturingMonths)

        vm.onAction(NewCarAction.UpdateManufacturingMonth("Dec"))
        vm.onAction(NewCarAction.UpdateManufacturingYear(today.year.toString()))
        val state = vm.uiState.value
        assertEquals(allMonths.take(today.monthValue), state.manufacturingMonths)
        // Dec this year is only valid in December
        assertEquals(allMonths[today.monthValue - 1], state.manufacturingMonth)
    }

    @Test
    fun `other entry modes keep the full manufacturing lists`() {
        val vm = newCarViewModel()
        vm.initForMode(entryMode = CarEntryMode.WITHOUT_CAR_NUMBER)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(CarInsuranceData.years, state.manufacturingYears)
        assertEquals(allMonths, state.manufacturingMonths)
        assertNull(state.newCarDateError)
    }
}
