package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteResponse
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.CpaCoverageOption
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.QuoteFetchState
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * A failed in-place re-quote keeps the applied filter values; the agent can retry them
 * (Retry card, Apply unchanged, or a CPA change) instead of being stuck on an empty list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuoteRefreshRetryTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** premium_initiate fails on the calls listed in [failOn] (1-based); the list carries an IDV range of 3-5 lakh. */
    private fun repository(vararg failOn: Int): FakeCarInsuranceRepository {
        var calls = 0
        return object : FakeCarInsuranceRepository(
            premium = {
                calls++
                if (calls in failOn) {
                    ErrorMessages.forHttpCode(500).toResourceError()
                } else {
                    Resource.Success(samplePremiumInitiateResult())
                }
            },
            premiumQuotes = { srn ->
                Resource.Success(samplePremiumQuoteList(srn).copy(minIdv = 300_000, maxIdv = 500_000))
            }
        ) {
            override suspend fun getCarQuotes(request: CarQuoteRequest): Resource<CarQuoteResponse> =
                error("car-number journey must not call getCarQuotes")
        }
    }

    private suspend fun TestScope.openResults(vm: NewCarViewModel) {
        vm.initForMode(entryMode = CarEntryMode.WITH_CAR_NUMBER, carNumber = "RJ14-1234")
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnGetQuotesClick)
        advanceUntilIdle()
        vm.onAction(NewCarAction.OnQuoteNavigationHandled)
    }

    /** Results open, then an IDV of 4 lakh is applied and its premium_initiate fails. */
    private suspend fun TestScope.failIdvApply(vm: NewCarViewModel) {
        openResults(vm)
        vm.onAction(NewCarAction.OnUpdateDraftIdv(400_000f))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()
    }

    @Test
    fun `failed IDV re-quote keeps the applied IDV and shows the retry state`() = runTest {
        val vm = NewCarViewModel(repository(2))
        failIdvApply(vm)

        val state = vm.uiState.value
        assertEquals(400_000f, state.appliedQuoteFilter.selectedIdv)
        assertTrue(state.appliedQuoteFilter.isIdvExplicitlyChanged)
        assertEquals(PremiumPollStatus.STOPPED_ON_ERROR, state.premiumPollStatus)
        assertTrue(state.quoteState is QuoteFetchState.Error)
        assertTrue(state.isQuoteRefreshFailed)
    }

    @Test
    fun `Retry re-quotes the same IDV and clears the error`() = runTest {
        val repo = repository(2)
        val vm = NewCarViewModel(repo)
        failIdvApply(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OnRetryQuoteRefresh)
        advanceUntilIdle()

        assertEquals(initiatesBefore + 1, repo.premiumInitiateInputs.size)
        assertEquals(400_000, repo.premiumInitiateInputs.last().vehicleExpectedIdv)
        val state = vm.uiState.value
        assertFalse(state.isQuoteRefreshFailed)
        assertTrue(state.quotes.isNotEmpty())
    }

    @Test
    fun `Retry does nothing when the last re-quote did not fail`() = runTest {
        val repo = repository()
        val vm = NewCarViewModel(repo)
        openResults(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OnRetryQuoteRefresh)
        advanceUntilIdle()

        assertEquals(initiatesBefore, repo.premiumInitiateInputs.size)
    }

    @Test
    fun `Apply with unchanged values after a failure re-quotes instead of doing nothing`() = runTest {
        val repo = repository(2)
        val vm = NewCarViewModel(repo)
        failIdvApply(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OpenFilterScreen(vm.uiState.value.selectedFilterCategory))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(initiatesBefore + 1, repo.premiumInitiateInputs.size)
        assertEquals(400_000, repo.premiumInitiateInputs.last().vehicleExpectedIdv)
        assertFalse(vm.uiState.value.isQuoteRefreshFailed)
    }

    @Test
    fun `CPA change after a failure re-quotes instead of only moving the radio`() = runTest {
        val repo = repository(2)
        val vm = NewCarViewModel(repo)
        failIdvApply(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OnSelectCpaCoverageOption(CpaCoverageOption.INSURER_CPA))
        advanceUntilIdle()

        assertEquals(initiatesBefore + 1, repo.premiumInitiateInputs.size)
        assertEquals(CpaCoverageOption.INSURER_CPA, vm.uiState.value.cpaCoverageOption)
        assertTrue(repo.premiumInitiateInputs.last().isPaOd)
        assertFalse(vm.uiState.value.isQuoteRefreshFailed)
    }
}
