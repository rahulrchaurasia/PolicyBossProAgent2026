package com.policyboss.policybosspro.feature.pospPayment

import androidx.lifecycle.SavedStateHandle
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospPayment.data.PospPaymentRepository
import com.policyboss.policybosspro.feature.pospPayment.model.PospPayment
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentAction
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentEvent
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentPage
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentPhase
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import com.policyboss.policybosspro.feature.pospPayment.viewmodel.PospPaymentViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PospPaymentViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val due = PospResult.Success(PospPayment(PospPaymentStatus.DUE, "Asha Test", "101"))
    private val paid = PospResult.Success(PospPayment(PospPaymentStatus.PAID, "Asha Test", "101", "pay_1"))
    private val offline = PospResult.Failed(ErrorMessages.of(ErrorKind.BAD_RESPONSE))

    /** Answers in order; the last one repeats. */
    private val answers = ArrayDeque<PospResult<PospPayment>>()
    private var calls = 0
    private val repository = object : PospPaymentRepository {
        override suspend fun getPayment(): PospResult<PospPayment> {
            calls++
            return if (answers.size > 1) answers.removeFirst() else answers.first()
        }
    }
    private val events = mutableListOf<PospPaymentEvent>()
    private val saved = SavedStateHandle()
    private val page = PospPaymentEvent.OpenPaymentPage(PospPaymentPage.url("101"))

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun flowTest(vararg first: PospResult<PospPayment>, block: suspend TestScope.(PospPaymentViewModel) -> Unit) = runTest(dispatcher) {
        answers += first
        val vm = PospPaymentViewModel(repository, saved)
        backgroundScope.launch { vm.events.collect { events += it } }
        vm.onAction(PospPaymentAction.OnScreenShown); runCurrent()
        block(vm)
    }

    private fun TestScope.goToPage(vm: PospPaymentViewModel) {
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(page, events.last())
        vm.onAction(PospPaymentAction.OnPaymentPageOpened); runCurrent()
    }

    private fun TestScope.comeBack(vm: PospPaymentViewModel, seconds: Long = 13) {
        vm.onAction(PospPaymentAction.OnScreenShown); runCurrent(); advanceTimeBy(seconds * 1000); runCurrent()
    }

    private fun phase(vm: PospPaymentViewModel) = vm.state.value.phase

    @Test fun `opening the screen asks once and opens nothing`() = flowTest(due) { vm ->
        assertEquals(PospPaymentPhase.READY, phase(vm)); assertEquals(1, calls); assertTrue(events.isEmpty())
    }

    @Test fun `paid already never opens the page`() = flowTest(due, paid) { vm ->
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(PospPaymentPhase.PAID, phase(vm)); assertTrue(events.isEmpty())
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf<PospPaymentEvent>(PospPaymentEvent.Close), events)
    }

    @Test fun `a double tap opens one page`() = flowTest(due) { vm ->
        vm.onAction(PospPaymentAction.OnPrimaryClick); vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf<PospPaymentEvent>(page), events)
    }

    @Test fun `the page stays closed when the server can't be asked`() = flowTest(due, offline) { vm ->
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertTrue(events.isEmpty()); assertNotNull(vm.state.value.notice)
        assertEquals(PospPaymentPhase.READY, phase(vm)); assertFalse(vm.state.value.isOpening)
    }

    @Test fun `coming back is checked until the server says paid`() = flowTest(due, due, due, offline, paid) { vm ->
        goToPage(vm)
        assertEquals("not paid just because the page opened", PospPaymentPhase.CHECKING, phase(vm))
        comeBack(vm, seconds = 5)
        assertEquals(PospPaymentPhase.CHECKING, phase(vm))
        advanceTimeBy(2_000); runCurrent()
        assertEquals(PospPaymentPhase.PAID, phase(vm)); assertEquals("pay_1", vm.state.value.payment?.paymentId)
        assertEquals(5, calls)
        vm.onAction(PospPaymentAction.OnScreenShown); runCurrent()
        assertEquals("paid is not asked again", 5, calls)
    }

    @Test fun `not paid stays not confirmed, and can be checked again`() = flowTest(due) { vm ->
        goToPage(vm); comeBack(vm)
        assertEquals(PospPaymentPhase.NOT_CONFIRMED, phase(vm)); assertEquals("1 + 1 + 5 checks", 7, calls)
        answers.clear(); answers += paid
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(PospPaymentPhase.PAID, phase(vm))
    }

    @Test fun `no internet on the way back is not confirmed either`() = flowTest(due, due, offline) { vm ->
        goToPage(vm); comeBack(vm)
        assertEquals(PospPaymentPhase.NOT_CONFIRMED, phase(vm)); assertNotNull(vm.state.value.notice)
    }

    @Test fun `paying again asks the user and the server first`() = flowTest(due) { vm ->
        goToPage(vm); comeBack(vm); events.clear()
        vm.onAction(PospPaymentAction.OnPayAgainClick); runCurrent()
        assertTrue(vm.state.value.isPayAgainDialogShown); assertTrue(events.isEmpty())
        vm.onAction(PospPaymentAction.OnPayAgainDismiss); runCurrent()
        assertFalse(vm.state.value.isPayAgainDialogShown); assertTrue(events.isEmpty())
        vm.onAction(PospPaymentAction.OnPayAgainClick); vm.onAction(PospPaymentAction.OnPayAgainConfirm); runCurrent()
        assertEquals(listOf<PospPaymentEvent>(page), events)
        events.clear(); answers.clear(); answers += paid
        vm.onAction(PospPaymentAction.OnPayAgainConfirm); runCurrent()
        assertTrue("already paid", events.isEmpty()); assertEquals(PospPaymentPhase.PAID, phase(vm))
    }

    @Test fun `the result is still checked when Android closed the app behind the browser`() {
        saved[PospPaymentViewModel.KEY_PAGE_OPENED] = true
        flowTest(paid) { vm -> assertEquals(PospPaymentPhase.PAID, phase(vm)); assertEquals(1, calls) }
    }

    @Test fun `without a browser nothing is waited for`() = flowTest(due) { vm ->
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        vm.onAction(PospPaymentAction.OnPageNotOpened); comeBack(vm)
        assertEquals(PospPaymentPhase.READY, phase(vm)); assertEquals(PospPaymentViewModel.NO_BROWSER, vm.state.value.notice)
    }

    @Test fun `a plan is chosen on the website, then asked again`() =
        flowTest(PospResult.Success(PospPayment(PospPaymentStatus.PLAN_NEEDED, ssId = "101")), due) { vm ->
            assertEquals(PospPaymentPhase.PLAN_NEEDED, phase(vm))
            vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
            assertEquals(listOf<PospPaymentEvent>(PospPaymentEvent.OpenPlanPage(PospPaymentPage.PLAN_URL)), events)
            comeBack(vm)
            assertEquals(PospPaymentPhase.READY, phase(vm))
        }

    @Test fun `waived has nothing to pay`() = flowTest(PospResult.Success(PospPayment(PospPaymentStatus.WAIVED))) { vm ->
        assertEquals(PospPaymentPhase.WAIVED, phase(vm))
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf<PospPaymentEvent>(PospPaymentEvent.Close), events)
    }

    @Test fun `no POSP record opens nothing, and can be tried again`() = flowTest(PospResult.Rejected(PospRejection.POSP_NOT_FOUND), due) { vm ->
        assertEquals(PospPaymentPhase.LOAD_FAILED, phase(vm)); assertNotNull(vm.state.value.notice)
        vm.onAction(PospPaymentAction.OnPrimaryClick); runCurrent()
        assertEquals(PospPaymentPhase.READY, phase(vm)); assertTrue(events.isEmpty())
    }
}
