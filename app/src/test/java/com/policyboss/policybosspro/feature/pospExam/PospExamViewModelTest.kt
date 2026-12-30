package com.policyboss.policybosspro.feature.pospExam

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.pospDocs.FakePospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentRecord
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining
import com.policyboss.policybosspro.feature.pospExam.data.PospExamTestRun
import com.policyboss.policybosspro.feature.pospExam.data.PospExamRepository
import com.policyboss.policybosspro.feature.pospExam.model.*
import com.policyboss.policybosspro.feature.pospExam.viewmodel.PospExamViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PospExamViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val failed = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT))
    private val done = PospResult.Success(Unit)
    private val documents = FakePospDocumentsRepository().apply {
        training = PospResult.Success(PospTraining(true, true, 30 * 3600, isPanAtIib = true))
        kyc = PospResult.Success(PospKycStatus.DONE)
        statuses = PospResult.Success(listOf("PROFILE", "QUALIFICATION", "PAN", "POSP_ACC_DOC").map {
            PospDocumentRecord(it, "Approved", "Yes", "", "https://files.example/$it.jpg")
        })
    }
    private val exam = FakeExam()
    private val storeJob = Job()
    private val storeFile = File.createTempFile("exam", ".preferences_pb").also { it.delete() }
    private val data = AppDataManager(PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatcher + storeJob)) { storeFile })
    private val events = mutableListOf<PospExamEvent>()

    private inner class FakeExam : PospExamRepository {
        val calls = mutableListOf<String>()
        var past: PospResult<Boolean?> = PospResult.Success(null)
        var save: PospResult<Unit> = done
        var otp: PospResult<Unit> = done
        var result: PospResult<Boolean> = PospResult.Success(true)
        var completed: PospResult<Unit> = done
        var certificate: PospResult<String> = PospResult.Success("https://x.example/c.pdf")
        var lastAnswers = emptyList<PospExamAnswer>()
        private fun question(id: Int, section: Int) = PospExamQuestion(id, section, "Q$id", listOf("yes", "no"))
        override suspend fun getPastResult() = past
        override suspend fun getPaper() = PospResult.Success(
            PospExamPaper(12, listOf(
                PospExamSection(3, "General Insurance", listOf(question(1, 3), question(2, 3))),
                PospExamSection(20, "Life Insurance", listOf(question(3, 20), question(4, 20))),
            ))
        ).also { calls += "paper" }
        override suspend fun markStarted() = done.also { calls += "started" }
        override suspend fun markInProgress() = done.also { calls += "inProgress" }
        override suspend fun markAnswered() = done.also { calls += "answered" }
        override suspend fun saveAnswers(answers: List<PospExamAnswer>) = save.also { calls += "save"; lastAnswers = answers }
        override suspend fun sendOtp(email: String) = done.also { calls += "sendOtp" }
        override suspend fun verifyOtp(otp: String, email: String) = this.otp.also { calls += "verify $otp" }
        override suspend fun getResult(trainingId: Int) = result.also { calls += "result $trainingId" }
        override suspend fun markPassed() = completed.also { calls += "passed" }
        override suspend fun getCertificateUrl() = certificate.also { calls += "certificate" }
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() { storeJob.cancel(); Dispatchers.resetMain(); storeFile.delete() }

    private fun examTest(body: suspend TestScope.(PospExamViewModel) -> Unit) = runTest(dispatcher) { examTest0(this, body) }

    private suspend fun examTest0(scope: TestScope, body: suspend TestScope.(PospExamViewModel) -> Unit) = with(scope) {
        data.saveUserMobile("9000000000"); data.saveUserEmail("a@b.com")
        val vm = PospExamViewModel(exam, documents, data)
        backgroundScope.launch { vm.events.collect { events += it } }
        runCurrent()
        body(vm)
    }

    private fun TestScope.tap(vm: PospExamViewModel) { vm.onAction(PospExamAction.OnPrimaryClick); runCurrent() }
    private fun TestScope.answer(vm: PospExamViewModel, option: String = "yes") {
        vm.onAction(PospExamAction.OnOptionClick(option)); tap(vm)
    }
    private fun TestScope.toOtp(vm: PospExamViewModel) { tap(vm); repeat(4) { answer(vm) } }
    private fun TestScope.otp(vm: PospExamViewModel, code: String = "1234") { vm.onAction(PospExamAction.OnOtpChange(code)); runCurrent() }
    private val PospExamViewModel.now get() = state.value

    @Test fun `start to pass, in the website's order`() = examTest { vm ->
        assertEquals(PospExamPhase.READY, vm.now.phase)
        tap(vm)
        assertEquals(listOf("paper", "started"), exam.calls)
        answer(vm); answer(vm, "no")
        assertEquals("the second section starts at its first question", listOf(1, 0, 0), vm.now.run { listOf(sectionIndex, questionIndex, reachedIndex) })
        assertEquals(listOf("yes", "no", "", ""), exam.lastAnswers.map { it.selected })
        answer(vm); answer(vm)
        assertEquals(PospExamPhase.OTP, vm.now.phase); assertEquals("9000000000", vm.now.mobile)
        otp(vm)
        assertEquals(PospExamPhase.CLEARED, vm.now.phase)
        assertEquals(listOf("yes", "no", "yes", "yes"), exam.lastAnswers.map { it.selected })
        assertEquals(
            listOf("paper", "started", "save", "inProgress", "sendOtp", "verify 1234", "save", "answered", "result 12", "passed"), exam.calls
        )
        vm.onAction(PospExamAction.OnDownloadCertificateClick); runCurrent()
        assertEquals(listOf<PospExamEvent>(PospExamEvent.DownloadUrl("https://x.example/c.pdf", "POSP_Certificate.pdf")), events)
        tap(vm)
        assertEquals(PospExamEvent.Close, events.last())
    }

    @Test fun `a fail shows try again, which loads a new paper with no old answers`() = examTest { vm ->
        exam.result = PospResult.Success(false)
        toOtp(vm); otp(vm)
        assertEquals(PospExamPhase.FAILED, vm.now.phase); assertFalse("passed" in exam.calls)
        exam.calls.clear(); tap(vm)
        assertEquals(listOf("paper", "started"), exam.calls)
        assertEquals(PospExamPhase.QUESTIONS, vm.now.phase); assertTrue(vm.now.answers.isEmpty())
    }

    @Test fun `no answer chosen does not move on`() = examTest { vm ->
        tap(vm); tap(vm)
        assertTrue(vm.now.isAnswerMissing); assertEquals(0, vm.now.questionIndex)
        vm.onAction(PospExamAction.OnOptionClick("yes"))
        assertFalse(vm.now.isAnswerMissing)
    }

    @Test fun `an earlier question opens again with its answer, a later one does not`() = examTest { vm ->
        tap(vm)
        vm.onAction(PospExamAction.OnQuestionNumberClick(1)); assertEquals(0, vm.now.questionIndex)
        answer(vm, "no")
        vm.onAction(PospExamAction.OnQuestionNumberClick(0))
        assertEquals("no", vm.now.selectedOption); assertEquals(1, vm.now.reachedIndex)
    }

    @Test fun `after a fail the user can go home`() {
        exam.past = PospResult.Success(false)
        examTest { vm -> vm.onAction(PospExamAction.OnBackClick); runCurrent(); assertEquals(listOf<PospExamEvent>(PospExamEvent.Close), events) }
    }

    @Test fun `previous keeps the answers and stays inside the section`() = examTest { vm ->
        tap(vm); assertFalse(vm.now.hasPreviousQuestion)
        answer(vm, "no"); assertTrue(vm.now.hasPreviousQuestion)
        vm.onAction(PospExamAction.OnQuestionNumberClick(vm.now.questionIndex - 1))
        assertEquals("no", vm.now.selectedOption); assertFalse(vm.now.hasPreviousQuestion)
        answer(vm, "yes"); assertEquals(1, vm.now.questionIndex)
        answer(vm)
        assertEquals("yes", exam.lastAnswers.first().selected)
        assertEquals(1, vm.now.sectionIndex); assertFalse("the saved section stays closed", vm.now.hasPreviousQuestion)
    }

    @Test fun `a section that is not saved stays open and can be sent again`() = examTest { vm ->
        exam.save = failed
        tap(vm); answer(vm); answer(vm)
        assertEquals(0, vm.now.sectionIndex); assertNotNull(vm.now.notice); assertFalse(vm.now.isLoading)
        exam.save = done; tap(vm)
        assertEquals(1, vm.now.sectionIndex)
    }

    @Test fun `a wrong code submits nothing`() = examTest { vm ->
        exam.otp = PospResult.Rejected(PospRejection.OTP_INCORRECT)
        toOtp(vm); exam.calls.clear(); otp(vm, "9999")
        assertEquals(listOf("verify 9999"), exam.calls)
        assertEquals(PospExamPhase.OTP, vm.now.phase); assertNotNull(vm.now.otpError)
    }

    @Test fun `a failure after the code is retried without a new code and is never shown as a fail`() = examTest { vm ->
        exam.result = failed
        toOtp(vm); otp(vm)
        assertEquals(PospExamPhase.SUBMITTING, vm.now.phase); assertNotNull(vm.now.notice)
        exam.result = PospResult.Success(true); exam.calls.clear(); tap(vm)
        assertEquals(listOf("save", "answered", "result 12", "passed"), exam.calls)
        assertEquals(PospExamPhase.CLEARED, vm.now.phase)
    }

    @Test fun `resend waits for the timer`() = examTest { vm ->
        toOtp(vm); exam.calls.clear()
        vm.onAction(PospExamAction.OnResendOtpClick); runCurrent()
        assertTrue(exam.calls.isEmpty())
        advanceTimeBy(61_000); runCurrent()
        vm.onAction(PospExamAction.OnResendOtpClick); runCurrent()
        assertEquals(listOf("sendOtp"), exam.calls)
    }

    @Test fun `back asks before leaving, and returns from the code to the questions`() = examTest { vm ->
        toOtp(vm)
        vm.onAction(PospExamAction.OnBackClick); runCurrent()
        assertEquals(PospExamPhase.QUESTIONS, vm.now.phase); assertEquals("yes", vm.now.selectedOption)
        vm.onAction(PospExamAction.OnBackClick); runCurrent()
        assertTrue(vm.now.isLeaveDialogShown); assertTrue(events.isEmpty())
        vm.onAction(PospExamAction.OnLeaveDismiss); assertFalse(vm.now.isLeaveDialogShown)
        vm.onAction(PospExamAction.OnLeaveConfirm); runCurrent()
        assertEquals(listOf<PospExamEvent>(PospExamEvent.Close), events)
    }

    private fun opens(phase: PospExamPhase, gate: PospExamGate? = null) = examTest { vm ->
        assertEquals(phase to gate, vm.now.phase to vm.now.gate); assertFalse("paper" in exam.calls)
    }

    @Test fun `closed while training is left`() { documents.training = PospResult.Success(PospTraining(true)); opens(PospExamPhase.NOT_READY, PospExamGate.TRAINING_LEFT) }
    @Test fun `training left leads to the training`() {
        documents.training = PospResult.Success(PospTraining(true))
        examTest { vm -> tap(vm); assertEquals(listOf<PospExamEvent>(PospExamEvent.OpenTraining), events) }
    }
    @Test fun `closed without documents`() { documents.statuses = PospResult.Success(emptyList()); opens(PospExamPhase.NOT_READY, PospExamGate.DOCUMENTS_LEFT) }
    @Test fun `the test user can try the closed exam, and nothing is saved`() {
        documents.training = PospResult.Success(PospTraining(true, true, 30 * 3600))
        runTest(dispatcher) {
            data.saveUserSsId("25674")
            examTest0(this) { vm ->
                assertEquals(PospExamPhase.READY, vm.now.phase)
                toOtp(vm); assertEquals(PospExamPhase.OTP, vm.now.phase)
                otp(vm)
                assertEquals(PospExamPhase.CLEARED to PospExamTestRun.END_NOTICE, vm.now.phase to vm.now.notice)
                vm.onAction(PospExamAction.OnDownloadCertificateClick); runCurrent()
                assertTrue("no real certificate", events.single() is PospExamEvent.ShowMessage)
                tap(vm); assertEquals(PospExamEvent.Close, events.last())
                assertEquals(listOf("paper", "sendOtp", "verify 1234"), exam.calls)
            }
        }
    }
    @Test fun `0000 passes for the test user only`() {
        exam.otp = PospResult.Rejected(PospRejection.OTP_INCORRECT)
        examTest { vm -> toOtp(vm); otp(vm, "0000"); assertEquals("a real user", PospExamPhase.OTP, vm.now.phase) }
        exam.calls.clear()
        runTest(dispatcher) {
            data.saveUserSsId("25674")
            examTest0(this) { vm ->
                toOtp(vm); otp(vm, "1111"); assertEquals(PospExamPhase.OTP, vm.now.phase)
                otp(vm, "0000"); assertEquals(PospExamTestRun.END_NOTICE, vm.now.notice)
                assertEquals(listOf("paper", "sendOtp", "verify 1111"), exam.calls)
            }
        }
    }
    @Test fun `closed before the pan is approved`() { documents.training = PospResult.Success(PospTraining(true, true, 30 * 3600)); opens(PospExamPhase.NOT_READY, PospExamGate.APPROVAL_PENDING) }
    private fun record(type: String, status: String) = PospDocumentRecord(type, status, "Yes", "", "https://files.example/$type.jpg")
    private fun addRecord(record: PospDocumentRecord) {
        documents.statuses = PospResult.Success((documents.statuses as PospResult.Success).data + record)
    }

    @Test fun `closed until kyc is successful`() {
        mapOf(
            PospKycStatus.NOT_DONE to PospExamGate.KYC_LEFT, PospKycStatus.FAILED to PospExamGate.KYC_FAILED,
            PospKycStatus.REJECTED to PospExamGate.KYC_REJECTED, PospKycStatus.IN_REVIEW to PospExamGate.KYC_IN_REVIEW,
        ).forEach { (kyc, gate) -> assertEquals(gate, PospExamGate.of(PospTraining(true, true, 30 * 3600, true), sentSteps, kyc)) }
        documents.kyc = PospResult.Success(PospKycStatus.FAILED)
        opens(PospExamPhase.NOT_READY, PospExamGate.KYC_FAILED)
    }

    private val sentSteps = PospDocStep.entries.map { PospDocListItem(it, PospDocStatus.VERIFIED) }

    @Test fun `kyc rejected in the document log closes the exam even when the status says success`() {
        addRecord(record("KYC", "A-Reject")); opens(PospExamPhase.NOT_READY, PospExamGate.KYC_REJECTED)
    }
    @Test fun `closed when any document is rejected`() { addRecord(record("ADDRESS_PROOF", "V-Reject")); opens(PospExamPhase.NOT_READY, PospExamGate.DOCUMENT_REJECTED) }

    @Test fun `what the user can fix leads to the documents, the rest back home`() {
        documents.kyc = PospResult.Success(PospKycStatus.REJECTED)
        examTest { vm -> tap(vm); assertEquals(listOf<PospExamEvent>(PospExamEvent.OpenDocuments), events) }
    }
    @Test fun `kyc in review only leads back home`() {
        documents.kyc = PospResult.Success(PospKycStatus.IN_REVIEW)
        examTest { vm -> tap(vm); assertEquals(listOf<PospExamEvent>(PospExamEvent.Close), events) }
    }
    @Test fun `an unknown kyc result is an error, not an open exam`() { documents.kyc = failed; opens(PospExamPhase.NOT_READY) }

    @Test fun `passed before opens the certificate`() { documents.training = PospResult.Success(PospTraining(true, true, 30 * 3600, true, isExamPassed = true)); opens(PospExamPhase.CLEARED) }
    @Test fun `failed before opens try again`() { exam.past = PospResult.Success(false); opens(PospExamPhase.FAILED) }

    @Test fun `a pass the server missed is reported once more`() {
        exam.past = PospResult.Success(true)
        examTest { vm -> assertEquals(PospExamPhase.CLEARED, vm.now.phase); assertEquals(listOf("passed"), exam.calls) }
    }

    @Test fun `offline check can be tried again`() {
        exam.past = failed
        examTest { vm ->
            assertEquals(PospExamPhase.NOT_READY, vm.now.phase); assertNotNull(vm.now.notice)
            exam.past = PospResult.Success(null); tap(vm)
            assertEquals(PospExamPhase.READY, vm.now.phase)
        }
    }
}
