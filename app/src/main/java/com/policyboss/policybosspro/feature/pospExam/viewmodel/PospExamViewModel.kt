package com.policyboss.policybosspro.feature.pospExam.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.repository.posp.PospDocStepsLoader
import com.policyboss.policybosspro.core.repository.posp.PospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospExam.data.PospExamRepository
import com.policyboss.policybosspro.feature.pospExam.data.PospExamTestRun
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAction
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAnswer
import com.policyboss.policybosspro.feature.pospExam.model.PospExamEvent
import com.policyboss.policybosspro.feature.pospExam.model.PospExamGate
import com.policyboss.policybosspro.feature.pospExam.model.PospExamPhase
import com.policyboss.policybosspro.feature.pospExam.model.PospExamState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The POSP exam: check it is open → questions, section by section → OTP → result.
 * The calls and their order are the website's; the OTP before submitting comes from the app's design.
 */
@HiltViewModel
class PospExamViewModel @Inject constructor(
    private val realExam: PospExamRepository,
    private val documents: PospDocumentsRepository,
    private val appDataManager: AppDataManager,
) : ViewModel() {

    private val _state = MutableStateFlow(PospExamState())
    val state = _state.asStateFlow()

    private val _events = Channel<PospExamEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val stepsLoader = PospDocStepsLoader(documents, appDataManager)
    private var exam: PospExamRepository = realExam
    private var trainingId = 0
    private var workJob: Job? = null
    private var resendTimerJob: Job? = null

    init {
        check()
    }

    fun onAction(action: PospExamAction) {
        when (action) {
            PospExamAction.OnBackClick -> onBack()
            PospExamAction.OnPrimaryClick -> onPrimary()
            is PospExamAction.OnOptionClick -> chooseOption(action.option)
            is PospExamAction.OnQuestionNumberClick -> openQuestion(action.index)
            PospExamAction.OnLeaveConfirm -> close()
            PospExamAction.OnLeaveDismiss -> _state.update { it.copy(isLeaveDialogShown = false) }
            is PospExamAction.OnOtpChange -> onOtpChange(action.otp)
            PospExamAction.OnResendOtpClick -> resendOtp()
            PospExamAction.OnDownloadCertificateClick -> downloadCertificate()
        }
    }

    private fun onPrimary() {
        when (_state.value.phase) {
            // A closed exam is fixed elsewhere; a failed check can be tried again
            PospExamPhase.NOT_READY -> {
                val gate = _state.value.gate
                when {
                    gate == null -> check()
                    gate == PospExamGate.TRAINING_LEFT -> viewModelScope.launch { _events.send(PospExamEvent.OpenTraining) }
                    gate.isFixedInDocuments -> viewModelScope.launch { _events.send(PospExamEvent.OpenDocuments) }
                    else -> close()
                }
            }
            PospExamPhase.READY, PospExamPhase.FAILED -> startExam()
            PospExamPhase.QUESTIONS -> submitAnswer()
            PospExamPhase.SUBMITTING -> work { submitExam() }
            PospExamPhase.CLEARED -> close()
            PospExamPhase.CHECKING, PospExamPhase.OTP -> Unit
        }
    }

    private fun onBack() {
        when (_state.value.phase) {
            PospExamPhase.QUESTIONS, PospExamPhase.SUBMITTING -> if (!isWorking()) _state.update { it.copy(isLeaveDialogShown = true) }
            // Back to the last question; a new code is sent on the next submit
            PospExamPhase.OTP -> if (!isWorking()) {
                resendTimerJob?.cancel()
                _state.update { it.copy(phase = PospExamPhase.QUESTIONS, otp = "", otpError = null, resendMessage = null, resendSeconds = 0) }
            }
            else -> close()
        }
    }

    // ---- is the exam open? -------------------------------------------------------------------

    private fun check() = work {
        _state.value = PospExamState()
        if (PospExamTestRun.isFor(appDataManager.getUserSsId())) {
            exam = PospExamTestRun(realExam)
            _state.value = PospExamState(phase = PospExamPhase.READY, notice = PospExamTestRun.START_NOTICE)
            return@work
        }
        coroutineScope {
            val stepsCall = async { stepsLoader.load() }
            val trainingCall = async { documents.getTraining() }
            val kycCall = async { documents.getKycStatus() }
            val pastCall = async { exam.getPastResult() }
            val steps = stepsCall.await()
            val training = trainingCall.await()
            val kyc = kycCall.await()
            val past = pastCall.await()
            if (steps is PospResult.Success && training is PospResult.Success && kyc is PospResult.Success && past is PospResult.Success) {
                val realKyc = if (steps.data.isKycRejected) PospKycStatus.REJECTED else kyc.data
                showCheck(PospExamGate.of(training.data, steps.data.items, realKyc), past.data)
            } else {
                val failed = listOf(steps, training, kyc, past).first { it !is PospResult.Success }
                _state.update { it.copy(phase = PospExamPhase.NOT_READY, notice = PospDocsMessages.notice(failed)) }
            }
        }
    }

    /** [wasPassed] is null when the exam has not been taken. */
    private suspend fun showCheck(gate: PospExamGate, wasPassed: Boolean?) {
        when {
            gate == PospExamGate.PASSED -> _state.update { it.copy(phase = PospExamPhase.CLEARED) }
            wasPassed == true -> {
                // Passed earlier, but the last call never reached the server
                exam.markPassed()
                _state.update { it.copy(phase = PospExamPhase.CLEARED) }
            }
            gate != PospExamGate.OPEN -> _state.update { it.copy(phase = PospExamPhase.NOT_READY, gate = gate) }
            wasPassed == false -> _state.update { it.copy(phase = PospExamPhase.FAILED) }
            else -> _state.update { it.copy(phase = PospExamPhase.READY) }
        }
    }

    // ---- questions ---------------------------------------------------------------------------

    private fun startExam() = work {
        _state.update { it.copy(isLoading = true, notice = null) }
        val paper = exam.getPaper()
        if (paper !is PospResult.Success) return@work showNotice(paper)
        val started = exam.markStarted()
        if (started !is PospResult.Success) return@work showNotice(started)
        trainingId = paper.data.trainingId
        _state.value = PospExamState(phase = PospExamPhase.QUESTIONS, sections = paper.data.sections)
    }

    private fun chooseOption(option: String) {
        val question = _state.value.question ?: return
        if (isWorking() || _state.value.phase != PospExamPhase.QUESTIONS || option !in question.options) return
        _state.update { it.copy(answers = it.answers + (question.id to option), isAnswerMissing = false, notice = null) }
    }

    private fun openQuestion(index: Int) {
        if (isWorking() || index !in 0.._state.value.reachedIndex) return
        _state.update { it.copy(questionIndex = index, isAnswerMissing = false, notice = null) }
    }

    private fun submitAnswer() {
        val now = _state.value
        val section = now.section ?: return
        if (isWorking()) return
        if (now.selectedOption == null) {
            _state.update { it.copy(isAnswerMissing = true) }
            return
        }
        val next = now.questionIndex + 1
        when {
            next < section.questions.size ->
                _state.update { it.copy(questionIndex = next, reachedIndex = maxOf(it.reachedIndex, next), notice = null) }
            now.sectionIndex < now.sections.lastIndex -> finishSection()
            else -> sendOtp()
        }
    }

    /** Saves after each section, as on the website, so a break later doesn't lose it. */
    private fun finishSection() = work {
        _state.update { it.copy(isLoading = true, notice = null) }
        val saved = exam.saveAnswers(allAnswers())
        if (saved !is PospResult.Success) return@work showNotice(saved)
        val marked = exam.markInProgress()
        if (marked !is PospResult.Success) return@work showNotice(marked)
        _state.update { it.copy(isLoading = false, sectionIndex = it.sectionIndex + 1, questionIndex = 0, reachedIndex = 0) }
    }

    private fun allAnswers() = _state.value.let { now ->
        now.sections.flatMap { it.questions }.map { PospExamAnswer(it.sectionId, it.id, now.answers[it.id].orEmpty()) }
    }

    // ---- OTP ---------------------------------------------------------------------------------

    private fun sendOtp() = work {
        _state.update { it.copy(isLoading = true, notice = null) }
        val sent = exam.sendOtp(appDataManager.getUserEmail())
        if (sent !is PospResult.Success) return@work showNotice(sent)
        val mobile = appDataManager.getUserMobile()
        _state.update {
            it.copy(phase = PospExamPhase.OTP, isLoading = false, mobile = mobile, otp = "", otpError = null, resendMessage = null)
        }
        startResendTimer()
    }

    private fun onOtpChange(text: String) {
        if (isWorking() || _state.value.phase != PospExamPhase.OTP) return
        val otp = text.filter(Char::isDigit).take(OTP_LENGTH)
        _state.update { it.copy(otp = otp, otpError = null) }
        if (otp.length < OTP_LENGTH) return
        work {
            _state.update { it.copy(isLoading = true) }
            when (val result = exam.verifyOtp(otp, appDataManager.getUserEmail())) {
                is PospResult.Success -> {
                    resendTimerJob?.cancel()
                    _state.update { it.copy(phase = PospExamPhase.SUBMITTING, otp = "", resendMessage = null) }
                    submitExam()
                }
                is PospResult.Rejected -> _state.update { it.copy(isLoading = false, otpError = PospDocsMessages.rejection(result.reason)) }
                is PospResult.Failed -> _state.update { it.copy(isLoading = false, otpError = result.error.message) }
            }
        }
    }

    private fun resendOtp() {
        if (_state.value.resendSeconds > 0) return
        work {
            _state.update { it.copy(isResending = true, otp = "", otpError = null, resendMessage = null) }
            val sent = exam.sendOtp(appDataManager.getUserEmail())
            if (sent is PospResult.Success) {
                _state.update { it.copy(isResending = false, resendMessage = PospDocsMessages.CODE_SENT_AGAIN) }
                startResendTimer()
            } else {
                _state.update { it.copy(isResending = false) }
                _events.send(PospExamEvent.ShowMessage(PospDocsMessages.notice(sent).message))
            }
        }
    }

    private fun startResendTimer() {
        resendTimerJob?.cancel()
        resendTimerJob = viewModelScope.launch {
            for (seconds in RESEND_SECONDS downTo 0) {
                _state.update { it.copy(resendSeconds = seconds) }
                delay(1_000)
            }
        }
    }

    // ---- submit and result -------------------------------------------------------------------

    /** The code is already checked, so a retry starts here and never asks for a new one. */
    private suspend fun submitExam() {
        if (exam is PospExamTestRun) {
            _state.value = PospExamState(phase = PospExamPhase.CLEARED, notice = PospExamTestRun.END_NOTICE)
            return
        }
        _state.update { it.copy(isLoading = true, notice = null) }
        val saved = exam.saveAnswers(allAnswers())
        if (saved !is PospResult.Success) return showNotice(saved)
        val marked = exam.markAnswered()
        if (marked !is PospResult.Success) return showNotice(marked)
        val passed = exam.getResult(trainingId)
        if (passed !is PospResult.Success) return showNotice(passed)
        if (passed.data) {
            val completed = exam.markPassed()
            if (completed !is PospResult.Success) return showNotice(completed)
        }
        _state.value = PospExamState(phase = if (passed.data) PospExamPhase.CLEARED else PospExamPhase.FAILED)
    }

    private fun downloadCertificate() {
        if (_state.value.phase != PospExamPhase.CLEARED) return
        work {
            _state.update { it.copy(isLoading = true) }
            val result = exam.getCertificateUrl()
            _state.update { it.copy(isLoading = false) }
            _events.send(
                if (result is PospResult.Success) PospExamEvent.DownloadUrl(result.data, CERTIFICATE_FILE)
                else PospExamEvent.ShowMessage(PospDocsMessages.notice(result).message)
            )
        }
    }

    // ---- helpers -----------------------------------------------------------------------------

    private fun showNotice(result: PospResult<*>) =
        _state.update { it.copy(isLoading = false, notice = PospDocsMessages.notice(result)) }

    private fun close() {
        workJob?.cancel()
        viewModelScope.launch { _events.send(PospExamEvent.Close) }
    }

    private fun isWorking() = workJob?.isActive == true

    private fun work(block: suspend () -> Unit) {
        if (isWorking()) return
        workJob = viewModelScope.launch { block() }
    }

    private companion object {
        const val OTP_LENGTH = 4
        const val RESEND_SECONDS = 59
        const val CERTIFICATE_FILE = "POSP_Certificate.pdf"
    }
}
