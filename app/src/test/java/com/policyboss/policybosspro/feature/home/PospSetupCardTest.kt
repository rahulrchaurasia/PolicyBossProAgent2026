package com.policyboss.policybosspro.feature.home

import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospMaritalStatus
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedDetails
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentRecord
import com.policyboss.policybosspro.feature.pospDocs.FakePospDocumentsRepository
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.network.ErrorKind
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import com.policyboss.policybosspro.core.repository.home.HomeRepository
import com.policyboss.policybosspro.core.repository.posp.LocalPospStatusRepository
import com.policyboss.policybosspro.core.repository.posp.PospJourney
import com.policyboss.policybosspro.core.repository.posp.PospManualStatus
import com.policyboss.policybosspro.core.repository.posp.PospStage
import com.policyboss.policybosspro.core.repository.posp.PospStatus
import com.policyboss.policybosspro.feature.dummyData.AppDummyData
import com.policyboss.policybosspro.feature.home.model.homeState.HomeAction
import com.policyboss.policybosspro.feature.home.model.homeState.HomeUiEvent
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupLinks
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepStatus
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupStepType
import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupUi
import com.policyboss.policybosspro.feature.home.util.PospSetupVisibility
import com.policyboss.policybosspro.feature.home.viemodel.HomeViewModel
import com.policyboss.policybosspro.feature.login.data.model.UserConstantResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PospSetupCardTest {

    private val testDispatcher = StandardTestDispatcher()
    private val documents = FakePospDocumentsRepository()

    private val fakeConnectivityObserver = object : ConnectivityObserver {
        override val isConnected: Flow<Boolean> = flowOf(true)
        override fun isCurrentlyConnected(): Boolean = true
    }

    private val fakeHomeRepository = object : HomeRepository {
        override fun getEarningsSummary() = flowOf(Result.success(AppDummyData.earningsSummary))
        override fun getQuoteTabs() = flowOf(Result.success(AppDummyData.quoteVehicleTabs))
        override fun getPromoBanners() = flowOf(Result.success(AppDummyData.promoBanners))
        override fun getHomeMetrics() = flowOf(Result.success(AppDummyData.homeMetrics))
        override fun getTopLeads() = flowOf(Result.success(AppDummyData.topLeads))
        override fun getRenewalLeads() = flowOf(Result.success(AppDummyData.renewalLeads))
        override fun getQuickLinks() = flowOf(Result.success(AppDummyData.quickLinks))
        override fun getTrustBullets() = flowOf(Result.success(AppDummyData.trustBullets))
        override fun getPartnerLogos() = flowOf(Result.success(AppDummyData.partnerLogos))
        override suspend fun fetchAndSaveUserConstants(): Result<UserConstantResponse?> = Result.success(null)
        override suspend fun fetchAndSaveUserConstants(body: Map<String, String>) = null
    }

    @Before
    fun setUp() = Dispatchers.setMain(testDispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun createAppDataManager(): AppDataManager {
        val file = File.createTempFile("test_datastore_posp_setup", ".preferences_pb")
        file.delete()
        file.deleteOnExit()
        val store = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(testDispatcher + Job()),
            produceFile = { file }
        )
        return AppDataManager(store)
    }

    private var pastExam: PospResult<Boolean?> = PospResult.Success(null)
    private var pastExamCalls = 0

    private fun createViewModel(appDataManager: AppDataManager) = HomeViewModel(
        appDataManager = appDataManager,
        homeRepository = fakeHomeRepository,
        pospStatusRepository = LocalPospStatusRepository(appDataManager, documents) { pastExamCalls++; pastExam },
        connectivityObserver = fakeConnectivityObserver
    )

    // ---- Visibility rule ----

    @Test
    fun `same mobile shows the card`() {
        assertTrue(PospSetupVisibility.shouldShow("9876543210", "9876543210"))
    }

    @Test
    fun `country code and spaces still match`() {
        assertTrue(PospSetupVisibility.shouldShow("+91 98765 43210", "9876543210"))
    }

    @Test
    fun `other mobile hides the card`() {
        assertFalse(PospSetupVisibility.shouldShow("9123456780", "9876543210"))
    }

    @Test
    fun `nothing registered hides the card`() {
        assertFalse(PospSetupVisibility.shouldShow("9876543210", ""))
        assertFalse(PospSetupVisibility.shouldShow("", ""))
    }

    // ---- Hand-set status -> card ----

    @Test
    fun `completed journey shows no card`() {
        assertNull(PospSetupUi.from(PospStatus.Completed))
        assertNull(PospSetupUi.from(PospStage.COMPLETED.status))
    }

    @Test
    fun `just registered shows 20 percent and no made-up exam note`() {
        val ui = PospSetupUi.from(PospStage.JUST_REGISTERED.status)!!
        assertEquals(20, ui.progressPercent)
        assertEquals(
            listOf(PospSetupStepType.TRAINING_EXAM, PospSetupStepType.DOCS_KYC, PospSetupStepType.PAYMENT),
            ui.steps.map { it.type }
        )
        assertEquals("Training comes first", PospSetupStepType.TRAINING_EXAM, ui.steps.first().type)
        assertNull(ui.steps.first { it.type == PospSetupStepType.TRAINING_EXAM }.note)
        assertEquals(1000, ui.bossCoins)
    }

    @Test
    fun `progress grows through training then kyc`() {
        val stages = listOf(PospStage.JUST_REGISTERED, PospStage.TRAINING_DONE, PospStage.KYC_DONE)
        val percents = stages.map { it.status.progressPercent!! }
        assertEquals(percents.sorted(), percents)
        val kyc = PospSetupUi.from(PospStage.KYC_DONE.status)!!
        assertEquals(
            listOf(PospSetupStepStatus.DONE, PospSetupStepStatus.DONE, PospSetupStepStatus.NOT_STARTED),
            kyc.steps.map { it.status }
        )
    }

    @Test
    fun `other users see the usual home when the stage is only for app-registered users`() {
        val other = LocalPospStatusRepository.resolve(PospStage.JUST_REGISTERED, true, isAppRegisteredUser = false)
        assertEquals(PospJourney.COMPLETED, other.journey)
        val registered = LocalPospStatusRepository.resolve(PospStage.JUST_REGISTERED, true, isAppRegisteredUser = true)
        assertEquals(PospJourney.PENDING, registered.journey)
        val everyone = LocalPospStatusRepository.resolve(PospStage.JUST_REGISTERED, false, isAppRegisteredUser = false)
        assertEquals(PospJourney.PENDING, everyone.journey)
    }

    @Test
    fun `training, docs and benefits have links, payment waits for one`() {
        assertNotNull(PospSetupLinks.urlFor(PospSetupStepType.TRAINING_EXAM))
        assertNotNull(PospSetupLinks.urlFor(PospSetupStepType.DOCS_KYC))
        assertNull(PospSetupLinks.urlFor(PospSetupStepType.PAYMENT))
        assertEquals("https://www.policyboss.com/posp", PospSetupLinks.benefitsUrl())
    }

    @Test
    fun `docs link carries the login details`() {
        assertEquals(
            "https://www.policyboss.com/posp-form?app_version=policyboss-1.0&ssid=123",
            PospSetupLinks.docsKycUrl("policyboss-1.0", "123")
        )
    }

    @Test
    fun `docs link stays plain without a valid ssid`() {
        listOf("", " ", "0").forEach {
            assertEquals("https://www.policyboss.com/posp-form", PospSetupLinks.docsKycUrl("policyboss-1.0", it))
        }
    }

    @Test
    fun `the video id is read from any usual YouTube link`() {
        listOf(
            "https://www.youtube.com/watch?v=abcDEF_12-3", "https://youtu.be/abcDEF_12-3?si=x", "https://m.youtube.com/watch?app=m&v=abcDEF_12-3&t=5",
            "https://youtube.com/shorts/abcDEF_12-3", " https://www.youtube.com/embed/abcDEF_12-3 ",
        ).forEach { assertEquals(it, "abcDEF_12-3", PospSetupLinks.benefitsVideoId(it)) }
        listOf(null, "", "https://www.youtube.com/user/policyboss", "https://evil.example/watch?v=abcDEF_12-3", "https://youtu.be/abcDEF_12-3extra")
            .forEach { assertNull(it, PospSetupLinks.benefitsVideoId(it)) }
    }

    // ---- Home ViewModel ----

    @Test
    fun `view benefits shows the video card, which opens and closes`() = runTest(testDispatcher) {
        val viewModel = createViewModel(createAppDataManager())
        advanceUntilIdle()

        viewModel.openBenefits("abcDEF_12-3")
        assertEquals("abcDEF_12-3", viewModel.uiState.value.benefitsVideoId)
        viewModel.onAction(HomeAction.OnBenefitsVideoClick)
        assertEquals(HomeUiEvent.NavigateToBenefitsVideo("abcDEF_12-3"), viewModel.uiEvent.first())
        assertEquals("the card is still there after the video", "abcDEF_12-3", viewModel.uiState.value.benefitsVideoId)
        viewModel.onAction(HomeAction.OnBenefitsVideoCloseClick)
        assertNull(viewModel.uiState.value.benefitsVideoId)
    }

    @Test
    fun `view benefits opens the page while there is no video`() = runTest(testDispatcher) {
        val viewModel = createViewModel(createAppDataManager())
        advanceUntilIdle()

        viewModel.openBenefits(null)

        assertNull(viewModel.uiState.value.benefitsVideoId)
        assertEquals(HomeUiEvent.NavigateToWebView("https://www.policyboss.com/posp", "POSP Benefits"), viewModel.uiEvent.first())
    }

    @Test
    fun `documents step opens the app's own screens in debug builds`() = runTest(testDispatcher) {
        val viewModel = createViewModel(createAppDataManager())
        advanceUntilIdle()

        viewModel.onAction(HomeAction.OnPospSetupStepClick(PospSetupStepType.DOCS_KYC))

        assertEquals(HomeUiEvent.NavigateToPospDocs, viewModel.uiEvent.first())
    }

    @Test
    fun `training step opens the app's own screens in debug builds`() = runTest(testDispatcher) {
        val viewModel = createViewModel(createAppDataManager())
        advanceUntilIdle()

        viewModel.onAction(HomeAction.OnPospSetupStepClick(PospSetupStepType.TRAINING_EXAM))

        assertEquals(HomeUiEvent.NavigateToPospTraining, viewModel.uiEvent.first())
    }

    @Test
    fun `pay step opens the app's own screen in debug builds`() = runTest(testDispatcher) {
        val viewModel = createViewModel(createAppDataManager())
        advanceUntilIdle()

        viewModel.onAction(HomeAction.OnPospSetupStepClick(PospSetupStepType.PAYMENT))

        assertEquals(HomeUiEvent.NavigateToPospPayment, viewModel.uiEvent.first())
    }

    @Test
    fun `home shows the card when the registered mobile logs in`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.savePendingPospSetupMobile("9876543210")
        data.saveUserMobile("9876543210")

        val viewModel = createViewModel(data)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.pospSetup)
    }

    @Test
    fun `for a different user home follows the who-sees-the-card setting`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.savePendingPospSetupMobile("9876543210")
        data.saveUserMobile("9123456780")

        val viewModel = createViewModel(data)
        advanceUntilIdle()

        assertEquals(PospManualStatus.ONLY_FOR_APP_REGISTERED_USER, viewModel.uiState.value.pospSetup == null)
    }

    @Test
    fun `registered mobile survives logout`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.savePendingPospSetupMobile("9876543210")
        data.clearUserSession()
        advanceUntilIdle()

        data.saveUserMobile("9876543210")
        val viewModel = createViewModel(data)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.pospSetup)
    }

    // ---- Real documents status on the card ----

    private fun steps(vararg statuses: PospDocStatus) =
        PospDocStep.entries.mapIndexed { i, step -> PospDocListItem(step, statuses.getOrElse(i) { PospDocStatus.NOT_STARTED }) }

    private fun docsChip(items: List<PospDocListItem>) =
        PospStage.JUST_REGISTERED.status.withDocuments(items).let { it.docsKyc.status to it.docsKyc.note }

    @Test
    fun `docs chip follows the documents`() {
        val sent = Array(7) { PospDocStatus.VERIFICATION_PENDING }
        assertEquals(PospSetupStepStatus.NOT_STARTED to null, docsChip(steps()))
        assertEquals(PospSetupStepStatus.IN_PROGRESS to "2 of 7 sent", docsChip(steps(PospDocStatus.VERIFIED, PospDocStatus.INVALID)))
        assertEquals(PospSetupStepStatus.IN_PROGRESS to "Requested re-upload", docsChip(steps(PospDocStatus.VERIFIED, PospDocStatus.REJECTED)))
        assertEquals(PospSetupStepStatus.IN_PROGRESS to "Documents sent", docsChip(steps(*sent)))
    }

    @Test
    fun `payment row follows the server, and unknown changes nothing`() {
        fun row(real: PospPaymentStatus) =
            PospStage.JUST_REGISTERED.status.withPayment(real).let { Triple(it.payment.status, it.payment.note, it.progressPercent) }
        assertEquals(Triple(PospSetupStepStatus.NOT_STARTED, null, 20), row(PospPaymentStatus.UNKNOWN))
        assertEquals(Triple(PospSetupStepStatus.NOT_STARTED, null, 20), row(PospPaymentStatus.DUE))
        assertEquals(Triple(PospSetupStepStatus.NOT_STARTED, "Choose a plan", 20), row(PospPaymentStatus.PLAN_NEEDED))
        assertEquals(Triple(PospSetupStepStatus.DONE, null, 40), row(PospPaymentStatus.PAID))
        assertEquals(Triple(PospSetupStepStatus.DONE, "Waived", 40), row(PospPaymentStatus.WAIVED))
        assertEquals(100, PospStage.KYC_DONE.status.withPayment(PospPaymentStatus.PAID).progressPercent)
        assertEquals(PospStatus.Completed, PospStatus.Completed.withPayment(PospPaymentStatus.PAID))
    }

    @Test
    fun `percentage grows with the documents but leaves room for kyc`() {
        val sent = Array(7) { PospDocStatus.VERIFIED }
        assertEquals(20, PospStage.JUST_REGISTERED.status.withDocuments(steps()).progressPercent)
        assertEquals(46, PospStage.JUST_REGISTERED.status.withDocuments(steps(*sent)).progressPercent)
        assertEquals(PospStage.KYC_DONE.status, PospStage.KYC_DONE.status.withDocuments(steps(*sent)))
        assertEquals(PospStatus.Completed, PospStatus.Completed.withDocuments(steps(*sent)))
    }

    @Test
    fun `kyc result shows once all documents are sent, and only the letter completes the row`() {
        val sent = steps(*Array(7) { PospDocStatus.VERIFIED })
        fun card(items: List<PospDocListItem>, kyc: PospKycStatus, letter: Boolean = false) =
            PospStage.JUST_REGISTERED.status.withDocuments(items, kyc, letter).let { Triple(it.docsKyc.status, it.docsKyc.note, it.progressPercent) }
        val inProgress = PospSetupStepStatus.IN_PROGRESS
        assertEquals(Triple(inProgress, "KYC pending", 46), card(sent, PospKycStatus.NOT_DONE))
        assertEquals(Triple(inProgress, "KYC failed, try again", 46), card(sent, PospKycStatus.FAILED))
        assertEquals(Triple(inProgress, "KYC rejected, do it again", 46), card(sent, PospKycStatus.REJECTED))
        assertEquals(Triple(inProgress, "KYC in review", 46), card(sent, PospKycStatus.IN_REVIEW))
        assertEquals(Triple(inProgress, "KYC completed", 50), card(sent, PospKycStatus.DONE))
        assertEquals(Triple(PospSetupStepStatus.DONE, null, 50), card(sent, PospKycStatus.DONE, letter = true))
        val rejected = steps(PospDocStatus.REJECTED, *Array(6) { PospDocStatus.VERIFIED })
        assertEquals("A rejected document comes first", "Requested re-upload", card(rejected, PospKycStatus.DONE, letter = true).second)
    }

    @Test
    fun `home asks for kyc only after the documents, and keeps the answer when offline`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.saveUserMobile("9876543210")
        val viewModel = createViewModel(data)
        fun note() = viewModel.uiState.value.pospSetup!!.steps.first { it.type == PospSetupStepType.DOCS_KYC }.note
        documents.kyc = PospResult.Success(PospKycStatus.FAILED)
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertFalse("kyc" in documents.calls)

        documents.statuses = PospResult.Success(
            listOf("PROFILE", "QUALIFICATION", "PAN", "ADDRESS_PROOF", "POSP_ACC_DOC")
                .map { PospDocumentRecord(it, "Pending", "Yes", "", "https://files.example/$it.jpg") }
        )
        documents.saved = PospResult.Success(PospSavedDetails("", true, PospMaritalStatus.entries.first(), false, null, "", false, "", "", "", ""))
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertEquals("KYC failed, try again", note())

        documents.kyc = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT))
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertEquals("KYC failed, try again", note())
    }

    @Test
    fun `training chip and percentage follow the server`() {
        val sent = steps(*Array(7) { PospDocStatus.VERIFIED })
        fun check(training: PospTraining?, items: List<PospDocListItem>, status: PospSetupStepStatus, note: String?, percent: Int, kyc: PospKycStatus? = PospKycStatus.DONE) {
            val result = PospStage.JUST_REGISTERED.status.withTraining(training, items, kyc)
            assertEquals(Triple(status, note, percent), Triple(result.training.status, result.training.note, result.progressPercent))
        }
        check(null, sent, PospSetupStepStatus.NOT_STARTED, null, 20)
        check(PospTraining(), sent, PospSetupStepStatus.NOT_STARTED, null, 20)
        check(PospTraining(true, completedSeconds = 12 * 3600), sent, PospSetupStepStatus.IN_PROGRESS, "12h of 30h done", 32)
        check(PospTraining(true, completedSeconds = 21 * 60 + 5), sent, PospSetupStepStatus.IN_PROGRESS, "21m of 30h done", 20)
        check(PospTraining(true, completedSeconds = 12 * 3600 + 5 * 60), sent, PospSetupStepStatus.IN_PROGRESS, "12h 5m of 30h done", 32)
        check(PospTraining(true), sent, PospSetupStepStatus.IN_PROGRESS, "0m of 30h done", 20)
        check(PospTraining(true, true, 30 * 3600), steps(), PospSetupStepStatus.IN_PROGRESS, "Upload documents to unlock exam", 50)
        check(PospTraining(true, true, 30 * 3600), sent, PospSetupStepStatus.IN_PROGRESS, "Exam pending approval", 50)
        check(PospTraining(true, true, 30 * 3600, isPanAtIib = true), sent, PospSetupStepStatus.IN_PROGRESS, "Start exam", 50)
        check(PospTraining(true, true, 30 * 3600, true, isExamPassed = true), sent, PospSetupStepStatus.DONE, null, 50)
        assertEquals(PospStatus.Completed, PospStatus.Completed.withTraining(PospTraining(), sent, null))
        val ready = PospTraining(true, true, 30 * 3600, isPanAtIib = true)
        val rejected = steps(*Array(7) { if (it == 1) PospDocStatus.REJECTED else PospDocStatus.VERIFIED })
        check(ready, rejected, PospSetupStepStatus.IN_PROGRESS, "Re-upload document to unlock exam", 50)
        listOf(PospKycStatus.NOT_DONE, PospKycStatus.FAILED, PospKycStatus.REJECTED).forEach {
            check(ready, sent, PospSetupStepStatus.IN_PROGRESS, "Complete KYC to unlock exam", 50, it)
        }
        check(ready, sent, PospSetupStepStatus.IN_PROGRESS, "KYC in review", 50, PospKycStatus.IN_REVIEW)
        check(ready, sent, PospSetupStepStatus.IN_PROGRESS, null, 50, kyc = null)
    }

    @Test
    fun `the app's exam opens when it is open, passed, or needs the user to fix something`() {
        val sent = steps(*Array(7) { PospDocStatus.VERIFIED })
        fun opens(training: PospTraining, items: List<PospDocListItem> = sent, kyc: PospKycStatus? = PospKycStatus.DONE) =
            PospSetupUi.from(PospStage.JUST_REGISTERED.status.withTraining(training, items, kyc))!!
                .steps.first { it.type == PospSetupStepType.TRAINING_EXAM }.opensExam
        assertFalse(opens(PospTraining(true, completedSeconds = 12 * 3600)))
        assertFalse(opens(PospTraining(true, true, 30 * 3600, isPanAtIib = true), steps()))
        assertFalse(opens(PospTraining(true, true, 30 * 3600)))
        assertTrue(opens(PospTraining(true, true, 30 * 3600, isPanAtIib = true)))
        assertTrue(opens(PospTraining(true, true, 30 * 3600), kyc = PospKycStatus.REJECTED))
        assertTrue("the exam screen asks again", opens(PospTraining(true, true, 30 * 3600), kyc = null))
        assertTrue(opens(PospTraining(true, true, 30 * 3600, true, isExamPassed = true)))
    }

    @Test
    fun `home keeps the known training when only the details call fails`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.saveUserMobile("9876543210")
        documents.saved = PospResult.Success(PospSavedDetails("", false, null, null, null, "", false, "", "", "", "", training = PospTraining(true, completedSeconds = 12 * 3600)))
        val viewModel = createViewModel(data)
        fun note() = viewModel.uiState.value.pospSetup!!.steps.first().note
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertEquals("12h of 30h done", note())
        documents.saved = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT))
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertEquals("12h of 30h done", note())
        data.saveUserMobile("9123456780"); advanceUntilIdle()
        assertNull(note())
    }

    @Test
    fun `home says when the exam was not passed`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.saveUserMobile("9876543210")
        documents.statuses = PospResult.Success(
            listOf("PROFILE", "QUALIFICATION", "PAN", "POSP_ACC_DOC").map { PospDocumentRecord(it, "Approved", "Yes", "", "https://files.example/$it.jpg") }
        )
        documents.kyc = PospResult.Success(PospKycStatus.DONE)
        fun training(isPanAtIib: Boolean) {
            documents.saved = PospResult.Success(
                PospSavedDetails("", false, null, null, null, "", false, "", "", "", "", training = PospTraining(true, true, 30 * 3600, isPanAtIib = isPanAtIib))
            )
        }
        val viewModel = createViewModel(data)
        fun note() = viewModel.uiState.value.pospSetup!!.steps.first().note
        fun refresh() { viewModel.refreshPospStatus(); advanceUntilIdle() }

        training(isPanAtIib = false); refresh()
        assertEquals("Exam pending approval", note()); assertEquals("a closed exam has no result", 0, pastExamCalls)
        training(isPanAtIib = true); refresh()
        assertEquals("Start exam", note())
        pastExam = PospResult.Success(false); refresh()
        assertEquals("Exam not passed, try again", note())
        assertTrue(viewModel.uiState.value.pospSetup!!.steps.first().opensExam)
        pastExam = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT)); refresh()
        assertEquals("offline keeps it", "Exam not passed, try again", note())
    }

    @Test
    fun `home shows the server's documents, keeps them when offline, and never for another user`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.saveUserMobile("9876543210")
        documents.statuses = PospResult.Success(listOf(PospDocumentRecord("PROFILE", "Pending", "Yes", "", "https://files.example/PROFILE.jpg")))
        val viewModel = createViewModel(data)
        fun note() = viewModel.uiState.value.pospSetup!!.steps.first { it.type == PospSetupStepType.DOCS_KYC }.note
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertEquals("1 of 7 sent", note())

        documents.statuses = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT))
        viewModel.refreshPospStatus(); advanceUntilIdle()
        assertEquals("1 of 7 sent", note())

        data.saveUserMobile("9123456780"); advanceUntilIdle()
        assertNull(note())
    }
}
