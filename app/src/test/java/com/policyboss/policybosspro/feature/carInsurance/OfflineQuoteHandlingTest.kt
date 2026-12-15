package com.policyboss.policybosspro.feature.carInsurance

import com.policyboss.policybosspro.core.Resource
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.toResourceError
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteRequest
import com.policyboss.policybosspro.feature.carInsurance.data.model.CarQuoteResponse
import com.policyboss.policybosspro.feature.carInsurance.model.CarEntryMode
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuote
import com.policyboss.policybosspro.feature.carInsurance.model.MotorQuoteMessages
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarAction
import com.policyboss.policybosspro.feature.carInsurance.model.NewCarUiEvent
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumPollStatus
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumProgress
import com.policyboss.policybosspro.feature.carInsurance.model.PremiumQuotePollEvent
import com.policyboss.policybosspro.feature.carInsurance.viewmodel.NewCarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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

/**
 * No network / server down on the results screen: real plans are never replaced with sample data,
 * what the lost network broke is re-run when it returns, and Buy Now is blocked while offline.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OfflineQuoteHandlingTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeConnectivity(initial: Boolean = true) : ConnectivityObserver {
        val online = MutableStateFlow(initial)
        override val isConnected: Flow<Boolean> = online
        override fun isCurrentlyConnected(): Boolean = online.value
    }

    private val thirdPlan = MotorQuote(
        id = "ARN-ACKO", insurerId = 45, insurerName = "Acko", finalPremium = 3100, totalEarnings = 0
    )

    /**
     * premium_initiate fails on the calls in [failInitiateOn] with [failKind]; polling answers
     * from [pollAnswers] in order (the last one repeats).
     */
    private fun repository(
        failInitiateOn: Set<Int> = emptySet(),
        failKind: ErrorKind = ErrorKind.NO_INTERNET,
        pollAnswers: List<(String) -> PremiumQuotePollEvent> = listOf { srn ->
            PremiumQuotePollEvent.Update(samplePremiumQuoteList(srn), PremiumPollStatus.COMPLETE)
        }
    ): FakeCarInsuranceRepository {
        var initiates = 0
        var polls = 0
        return object : FakeCarInsuranceRepository(
            premium = {
                initiates++
                if (initiates in failInitiateOn) {
                    ErrorMessages.of(failKind).toResourceError()
                } else {
                    Resource.Success(samplePremiumInitiateResult())
                }
            },
            premiumPollEvents = { srn ->
                val answer = pollAnswers[minOf(polls, pollAnswers.lastIndex)]
                polls++
                flowOf(answer(srn))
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

    private suspend fun TestScope.failIdvApply(vm: NewCarViewModel) {
        openResults(vm)
        vm.onAction(NewCarAction.OnUpdateDraftIdv(400_000f))
        vm.onAction(NewCarAction.ApplyFilter)
        advanceUntilIdle()
    }

    /** First poll stops on errors with the two sample plans; later polls add a third plan. */
    private val stopThenComplete: List<(String) -> PremiumQuotePollEvent> = listOf(
        { srn ->
            PremiumQuotePollEvent.Update(
                samplePremiumQuoteList(srn).copy(
                    progress = PremiumProgress(status = "pending", total = 3, pending = 1, success = 2)
                ),
                PremiumPollStatus.STOPPED_ON_ERROR
            )
        },
        { srn ->
            val list = samplePremiumQuoteList(srn)
            PremiumQuotePollEvent.Update(list.copy(quotes = listOf(thirdPlan)), PremiumPollStatus.COMPLETE)
        }
    )

    @Test
    fun `polling stopped after plans keeps the real plans and resumes when back online`() = runTest {
        val connectivity = FakeConnectivity()
        val repo = repository(pollAnswers = stopThenComplete)
        val vm = NewCarViewModel(repo, connectivity)
        openResults(vm)

        assertTrue(vm.uiState.value.isQuotePollingStopped)
        assertEquals(2, vm.uiState.value.quotes.size)

        connectivity.online.value = false
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isOnline)
        assertEquals("plans stay on screen while offline", 2, vm.uiState.value.quotes.size)

        connectivity.online.value = true
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("only premium_list_db is called again, same search", 2, repo.premiumQuoteSearches.size)
        assertEquals(1, repo.premiumInitiateInputs.size)
        assertEquals(PremiumPollStatus.COMPLETE, state.premiumPollStatus)
        assertFalse(state.isQuotePollingStopped)
        assertEquals("new answers merge into the plans already shown", 3, state.quotes.size)
    }

    @Test
    fun `Retry on the stopped polling card resumes polling`() = runTest {
        val repo = repository(pollAnswers = stopThenComplete)
        val vm = NewCarViewModel(repo, FakeConnectivity())
        openResults(vm)

        vm.onAction(NewCarAction.OnRetryQuotePolling)
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.quotes.size)
        assertFalse(vm.uiState.value.isQuotePollingStopped)
    }

    @Test
    fun `re-quote that failed for no internet is priced again when back online`() = runTest {
        val connectivity = FakeConnectivity()
        val repo = repository(failInitiateOn = setOf(2), failKind = ErrorKind.NO_INTERNET)
        val vm = NewCarViewModel(repo, connectivity)
        failIdvApply(vm)
        assertTrue(vm.uiState.value.isQuoteRefreshFailed)
        assertTrue("no sample quotes behind the error", vm.uiState.value.sortedQuotes.isEmpty())
        val initiatesBefore = repo.premiumInitiateInputs.size

        connectivity.online.value = false
        advanceUntilIdle()
        connectivity.online.value = true
        advanceUntilIdle()

        assertEquals(initiatesBefore + 1, repo.premiumInitiateInputs.size)
        assertEquals(
            "the same applied IDV is priced again",
            repo.premiumInitiateInputs[initiatesBefore - 1].vehicleExpectedIdv,
            repo.premiumInitiateInputs.last().vehicleExpectedIdv
        )
        assertFalse(vm.uiState.value.isQuoteRefreshFailed)
        assertTrue(vm.uiState.value.quotes.isNotEmpty())
    }

    @Test
    fun `server failure is not retried on its own when the network returns`() = runTest {
        val connectivity = FakeConnectivity()
        val repo = repository(failInitiateOn = setOf(2), failKind = ErrorKind.SERVER_UNAVAILABLE)
        val vm = NewCarViewModel(repo, connectivity)
        failIdvApply(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size

        connectivity.online.value = false
        advanceUntilIdle()
        connectivity.online.value = true
        advanceUntilIdle()

        assertEquals(initiatesBefore, repo.premiumInitiateInputs.size)
        assertTrue(vm.uiState.value.isQuoteRefreshFailed)
        assertTrue(vm.uiState.value.sortedQuotes.isEmpty())
    }

    @Test
    fun `pull to refresh retries a failed re-quote`() = runTest {
        val repo = repository(failInitiateOn = setOf(2), failKind = ErrorKind.SERVER_UNAVAILABLE)
        val vm = NewCarViewModel(repo, FakeConnectivity())
        failIdvApply(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OnPullToRefreshQuotes)
        advanceUntilIdle()

        assertEquals(initiatesBefore + 1, repo.premiumInitiateInputs.size)
        assertFalse(vm.uiState.value.isQuoteRefreshFailed)
    }

    @Test
    fun `pull to refresh does nothing on a healthy list`() = runTest {
        val repo = repository()
        val vm = NewCarViewModel(repo, FakeConnectivity())
        openResults(vm)
        val initiatesBefore = repo.premiumInitiateInputs.size
        val pollsBefore = repo.premiumQuoteSearches.size

        vm.onAction(NewCarAction.OnPullToRefreshQuotes)
        advanceUntilIdle()

        assertEquals(initiatesBefore, repo.premiumInitiateInputs.size)
        assertEquals(pollsBefore, repo.premiumQuoteSearches.size)
    }

    @Test
    fun `Buy Now and Retry are blocked offline with a connect message`() = runTest {
        val connectivity = FakeConnectivity()
        val repo = repository(failInitiateOn = setOf(2), failKind = ErrorKind.SERVER_UNAVAILABLE)
        val vm = NewCarViewModel(repo, connectivity)
        failIdvApply(vm)
        val events = mutableListOf<NewCarUiEvent>()
        val job = launch { vm.uiEvent.collect { events += it } }
        connectivity.online.value = false
        advanceUntilIdle()
        val initiatesBefore = repo.premiumInitiateInputs.size

        vm.onAction(NewCarAction.OnRetryQuoteRefresh)
        vm.onAction(NewCarAction.OnBuyNowClick(thirdPlan))
        advanceUntilIdle()

        assertEquals(initiatesBefore, repo.premiumInitiateInputs.size)
        assertNull(vm.uiState.value.buyNowConfirmQuote)
        assertEquals(
            2,
            events.count { it == NewCarUiEvent.ShowSnackbar(MotorQuoteMessages.OFFLINE_ACTION_BLOCKED) }
        )
        job.cancel()
    }
}
