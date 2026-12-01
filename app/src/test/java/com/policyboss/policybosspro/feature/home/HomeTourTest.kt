package com.policyboss.policybosspro.feature.home

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.root.RootViewModel
import com.policyboss.policybosspro.ui.components.coachmark.HomeTourSteps
import com.policyboss.policybosspro.ui.components.coachmark.HomeTourTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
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
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class HomeTourTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createAppDataManager(): AppDataManager {
        val testFile = File.createTempFile("test_datastore_hometour", ".preferences_pb")
        testFile.deleteOnExit()
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(testDispatcher + Job()),
            produceFile = { testFile }
        )
        return AppDataManager(dataStore)
    }

    @Test
    fun `home tour covers Car TW CV quote tabs then Home Leads Dashboard Sales Grow bottom tabs`() {
        val targets = HomeTourSteps.all.map { it.target }
        assertEquals(
            listOf(
                HomeTourTarget.QUOTE_TAB_CAR,
                HomeTourTarget.QUOTE_TAB_TW,
                HomeTourTarget.QUOTE_TAB_CV,
                HomeTourTarget.BOTTOM_TAB_HOME,
                HomeTourTarget.BOTTOM_TAB_LEADS,
                HomeTourTarget.BOTTOM_TAB_DASHBOARD,
                HomeTourTarget.BOTTOM_TAB_SALES,
                HomeTourTarget.BOTTOM_TAB_GROW
            ),
            targets
        )
    }

    @Test
    fun `login sets pendingHomeTour and skip or finish clears it across subsequent launches`() = runTest {
        val appDataManager = createAppDataManager()
        assertFalse(appDataManager.pendingHomeTour.first())

        // Fresh login enables the post-login Home spotlight tour
        appDataManager.saveLoginState(true)
        assertTrue(appDataManager.pendingHomeTour.first())

        val vm = RootViewModel(appDataManager)
        val collectJob = launch { vm.pendingHomeTour.collect { } }
        advanceUntilIdle()
        assertTrue(vm.pendingHomeTour.value)

        // Skip or Finish dismisses the tour permanently for subsequent launches
        vm.dismissHomeTour()
        advanceUntilIdle()
        assertFalse(vm.pendingHomeTour.value)
        assertFalse(appDataManager.pendingHomeTour.first())
        collectJob.cancel()

        // Reopening the app without a fresh login keeps the tour hidden
        val coldRestartVm = RootViewModel(appDataManager)
        val restartCollectJob = launch { coldRestartVm.pendingHomeTour.collect { } }
        advanceUntilIdle()
        assertFalse(coldRestartVm.pendingHomeTour.value)
        restartCollectJob.cancel()
    }

    @Test
    fun `logout and re-login on same install does not replay completed tour, only fresh install does`() = runTest {
        val appDataManager = createAppDataManager()

        // 1. First install -> login -> dismissed
        appDataManager.saveLoginState(true)
        assertTrue(appDataManager.pendingHomeTour.first())
        appDataManager.markHomeTourCompleted()
        assertFalse(appDataManager.pendingHomeTour.first())

        // 2. Logout and re-login on the same install -> stays hidden
        appDataManager.clearUserSession()
        appDataManager.saveLoginState(true)
        assertFalse(appDataManager.pendingHomeTour.first())

        // 3. Full clearSession (simulating reinstall / clear storage) -> login shows tour once again
        appDataManager.clearSession()
        appDataManager.saveLoginState(true)
        assertTrue(appDataManager.pendingHomeTour.first())
    }
}
