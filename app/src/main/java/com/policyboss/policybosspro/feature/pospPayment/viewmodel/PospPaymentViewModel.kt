package com.policyboss.policybosspro.feature.pospPayment.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospPayment.data.PospPaymentRepository
import com.policyboss.policybosspro.feature.pospPayment.model.PospPayment
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentAction
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentEvent
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentPage
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentPhase
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentState
import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The onboarding payment. The money is paid on the website's Razorpay page, in the browser.
 * Coming back proves nothing: only the server's answer makes it paid.
 */
@HiltViewModel
class PospPaymentViewModel @Inject constructor(
    private val repository: PospPaymentRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(PospPaymentState())
    val state = _state.asStateFlow()

    private val _events = Channel<PospPaymentEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var workJob: Job? = null

    /** Kept when Android closes the app behind the browser, so the result is still checked. */
    private var isPaymentPageOpened: Boolean
        get() = savedState[KEY_PAGE_OPENED] ?: false
        set(value) { savedState[KEY_PAGE_OPENED] = value }

    init {
        if (isPaymentPageOpened) showChecking() else load()
    }

    fun onAction(action: PospPaymentAction) {
        when (action) {
            PospPaymentAction.OnBackClick -> send(PospPaymentEvent.Close)
            PospPaymentAction.OnPrimaryClick -> onPrimary()
            PospPaymentAction.OnPayAgainClick -> _state.update { it.copy(isPayAgainDialogShown = true) }
            PospPaymentAction.OnPayAgainDismiss -> _state.update { it.copy(isPayAgainDialogShown = false) }
            PospPaymentAction.OnPayAgainConfirm -> {
                _state.update { it.copy(isPayAgainDialogShown = false) }
                openPaymentPage()
            }
            PospPaymentAction.OnScreenShown -> when {
                isPaymentPageOpened -> check()
                // Back from choosing a plan
                _state.value.phase == PospPaymentPhase.PLAN_NEEDED -> load()
            }
            PospPaymentAction.OnPaymentPageOpened -> {
                isPaymentPageOpened = true
                showChecking()
            }
            PospPaymentAction.OnPageNotOpened -> _state.update { it.copy(notice = NO_BROWSER) }
        }
    }

    private fun onPrimary() {
        when (_state.value.phase) {
            PospPaymentPhase.READY -> openPaymentPage()
            PospPaymentPhase.NOT_CONFIRMED -> check()
            PospPaymentPhase.LOAD_FAILED -> load()
            PospPaymentPhase.PLAN_NEEDED -> send(PospPaymentEvent.OpenPlanPage(PospPaymentPage.PLAN_URL))
            PospPaymentPhase.PAID, PospPaymentPhase.WAIVED -> send(PospPaymentEvent.Close)
            PospPaymentPhase.LOADING, PospPaymentPhase.CHECKING -> Unit
        }
    }

    private fun load() = work {
        _state.update { it.copy(phase = PospPaymentPhase.LOADING, notice = null) }
        when (val result = repository.getPayment()) {
            is PospResult.Success -> show(result.data)
            else -> _state.update { it.copy(phase = PospPaymentPhase.LOAD_FAILED, notice = PospDocsMessages.notice(result)) }
        }
    }

    /** Asks the server first, so nobody pays twice. */
    private fun openPaymentPage() = work {
        _state.update { it.copy(isOpening = true, notice = null) }
        val result = repository.getPayment()
        _state.update { it.copy(isOpening = false) }
        when {
            result !is PospResult.Success -> _state.update { it.copy(notice = PospDocsMessages.notice(result)) }
            result.data.status == PospPaymentStatus.DUE ->
                _events.send(PospPaymentEvent.OpenPaymentPage(PospPaymentPage.url(result.data.ssId)))
            else -> show(result.data)
        }
    }

    /** The server hears of the payment a little later than the browser. */
    private fun check() = work {
        showChecking()
        var last: PospResult<PospPayment>? = null
        repeat(CHECKS) { index ->
            if (index > 0) delay(CHECK_EVERY_MS)
            val result = repository.getPayment()
            last = result
            if (result is PospResult.Success && result.data.status != PospPaymentStatus.DUE) {
                show(result.data)
                return@work
            }
        }
        val answer = last
        _state.update {
            it.copy(
                phase = PospPaymentPhase.NOT_CONFIRMED,
                payment = (answer as? PospResult.Success)?.data ?: it.payment,
                notice = if (answer == null || answer is PospResult.Success) null else PospDocsMessages.notice(answer),
            )
        }
    }

    private fun showChecking() =
        _state.update { it.copy(phase = PospPaymentPhase.CHECKING, notice = null, isPayAgainDialogShown = false) }

    private fun show(payment: PospPayment) {
        val phase = when (payment.status) {
            PospPaymentStatus.DUE -> PospPaymentPhase.READY
            PospPaymentStatus.PAID -> PospPaymentPhase.PAID
            PospPaymentStatus.WAIVED -> PospPaymentPhase.WAIVED
            PospPaymentStatus.PLAN_NEEDED -> PospPaymentPhase.PLAN_NEEDED
            PospPaymentStatus.UNKNOWN -> PospPaymentPhase.LOAD_FAILED
        }
        isPaymentPageOpened = false
        _state.update { it.copy(phase = phase, payment = payment, notice = null) }
    }

    /** One call at a time: a second tap does nothing. */
    private fun work(block: suspend () -> Unit) {
        if (workJob?.isActive == true) return
        workJob = viewModelScope.launch { block() }
    }

    private fun send(event: PospPaymentEvent) {
        _events.trySend(event)
    }

    companion object {
        internal const val KEY_PAGE_OPENED = "posp_payment_page_opened"
        internal const val CHECKS = 5
        internal const val CHECK_EVERY_MS = 3_000L
        internal val NO_BROWSER = PospNotice("We couldn't open the payment page", "Install or turn on a web browser, then try again.")
    }
}
