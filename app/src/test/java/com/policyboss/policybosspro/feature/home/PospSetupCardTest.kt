package com.policyboss.policybosspro.feature.home

import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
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

    private fun createViewModel(appDataManager: AppDataManager) = HomeViewModel(
        appDataManager = appDataManager,
        homeRepository = fakeHomeRepository,
        pospStatusRepository = LocalPospStatusRepository(appDataManager, documents),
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
    fun `just registered shows 20 percent and the exam note`() {
        val ui = PospSetupUi.from(PospStage.JUST_REGISTERED.status)!!
        assertEquals(20, ui.progressPercent)
        assertEquals(
            listOf(PospSetupStepType.TRAINING_EXAM, PospSetupStepType.DOCS_KYC, PospSetupStepType.PAYMENT),
            ui.steps.map { it.type }
        )
        assertEquals("Training comes first", PospSetupStepType.TRAINING_EXAM, ui.steps.first().type)
        assertEquals(
            "Exam unlocks in 3 days",
            ui.steps.first { it.type == PospSetupStepType.TRAINING_EXAM }.note
        )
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

    // ---- Home ViewModel ----

    @Test
    fun `documents step opens the app's own screens in debug builds`() = runTest(testDispatcher) {
        val viewModel = createViewModel(createAppDataManager())
        advanceUntilIdle()

        viewModel.onAction(HomeAction.OnPospSetupStepClick(PospSetupStepType.DOCS_KYC))

        assertEquals(HomeUiEvent.NavigateToPospDocs, viewModel.uiEvent.first())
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
    fun `home hides the card for a different user`() = runTest(testDispatcher) {
        val data = createAppDataManager()
        data.savePendingPospSetupMobile("9876543210")
        data.saveUserMobile("9123456780")

        val viewModel = createViewModel(data)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pospSetup)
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
        assertEquals(PospSetupStepStatus.IN_PROGRESS to "KYC pending", docsChip(steps(*sent)))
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
