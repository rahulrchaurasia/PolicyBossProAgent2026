package com.policyboss.policybosspro.feature.pospDocs

import com.policyboss.policybosspro.feature.home.model.pospSetup.PospSetupUi
import com.policyboss.policybosspro.feature.home.component.home.card.PospSetupCard
import com.policyboss.policybosspro.core.repository.posp.LocalPospStatusRepository
import com.policyboss.policybosspro.core.repository.posp.PospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.PospFileReader
import com.policyboss.policybosspro.feature.pospDocs.data.model.*
import com.policyboss.policybosspro.feature.pospDocs.model.*
import com.policyboss.policybosspro.feature.pospDocs.viewmodel.PospDocsViewModel
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.flowOf
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.policyboss.policybosspro.feature.pospDocs.data.AndroidPospFileReader
import com.policyboss.policybosspro.feature.pospDocs.ui.*
import com.policyboss.policybosspro.ui.components.snackBar.LocalAppSnackbar
import com.policyboss.policybosspro.ui.theme.PolicyBossTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** The real screens, ViewModel and file reading; only the server and the gallery app are fakes. */
@RunWith(AndroidJUnit4::class)
class PospDocsFlowTest {

    @get:Rule val rule = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** For looking at afterwards; a slow emulator may miss one, which must not fail the test. */
    private fun shot(name: String) {
        rule.waitForIdle()
        repeat(4) {
            val image = try { rule.onRoot().captureToImage() } catch (_: AssertionError) { return@repeat }
            File(context.getExternalFilesDir(null), "posp_$name.png").outputStream().use {
                image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 90, it)
            }
            return
        }
    }

    @Test fun allSevenSteps() {
        val picture = File(context.cacheDir, "posp_flow.jpg").apply {
            outputStream().use { out ->
                Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.LTGRAY) }.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", picture)
        val gallery = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    dispatchResult(requestCode, Activity.RESULT_OK, Intent().setData(uri))
                }
            }
        }
        val store = File(context.cacheDir, "posp_flow_${System.nanoTime()}.preferences_pb")
        val data = AppDataManager(PreferenceDataStoreFactory.create { store })
        runBlocking { data.saveUserEmail("a@b.com"); data.saveUserMobile("9000000000") }
        val repository = FakePospDocumentsRepository()
        val online = object : ConnectivityObserver {
            override val isConnected: Flow<Boolean> = flowOf(true)
            override fun isCurrentlyConnected() = true
        }
        val viewModel = PospDocsViewModel(repository, AndroidPospFileReader(context), data, online)

        rule.setContent {
            // As in MainActivity
            val activity = LocalActivity.current as ComponentActivity
            LaunchedEffect(Unit) { activity.enableEdgeToEdge() }
            PolicyBossTheme {
                val nav = rememberNavController()
                CompositionLocalProvider(LocalAppSnackbar provides SnackbarHostState(), LocalActivityResultRegistryOwner provides gallery) {
                    NavHost(nav, "list") {
                        composable("list") { PospDocumentListRoute(viewModel) { nav.go(it) } }
                        composable("SELF_PHOTO") { PospSelfPhotoRoute(viewModel) { nav.go(it) } }
                        composable("EDUCATION") { PospEducationRoute(viewModel) { nav.go(it) } }
                        composable("PAN") { PospPanRoute(viewModel) { nav.go(it) } }
                        composable("BANK") { PospBankRoute(viewModel) { nav.go(it) } }
                        composable("ADDRESS") { PospAddressRoute(viewModel) { nav.go(it) } }
                        composable("NOMINEE") { PospNomineeRoute(viewModel) { nav.go(it) } }
                        composable("OTHER_DETAILS") { PospOtherDetailsRoute(viewModel) { nav.go(it) } }
                        composable("uploaded") { PospDocumentsUploadedRoute(viewModel) { nav.go(it) } }
                    }
                }
            }
        }
        shot("1_list")
        rule.onNodeWithText("Start with face verification").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Take selfie").fetchSemanticsNodes().isNotEmpty() }
        shot("2_photo_empty")
        rule.onNodeWithText("Take selfie").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Choose from gallery").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Choose from gallery").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Submit").fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(800) // the picture loads off the main thread
        shot("3_photo_picked")
        // The real upload deletes this app's own photo, so keep a copy for the next step
        val copy = picture.readBytes()
        rule.onNodeWithText("Submit").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Education Certificate").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(false, picture.exists())
        picture.writeBytes(copy)
        rule.waitForIdle()
        rule.onNodeWithText("Submit").performClick()
        rule.onNodeWithText("Upload your education certificate.").assertExists()
        shot("4_education_errors")
        rule.onNodeWithText("Tap to upload a photo or PDF").performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Choose from files").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Choose from files").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Select qualification").onLast().performClick()
        rule.onNodeWithText("Graduate").performClick()
        Thread.sleep(800)
        shot("5_education_filled")
        tap("Submit")

        waitFor("PAN Verification")
        picture.writeBytes(copy)
        pick("Tap to upload a photo or PDF")
        // One tap reads the number and checks it, then the verified details wait for Continue
        tap("Fetch PAN details")
        waitFor("PAN NAME")
        shot("6_pan_verified")
        tap("Continue")

        waitFor("Address line 1")
        select("Select address proof", "Voter ID card")
        picture.writeBytes(copy)
        pick("Front side")
        tap("Back side")
        tap("Choose from files")
        rule.waitUntil(10_000) { viewModel.address.value.backUri != null }
        typeInto("Address line 1", "1 Sample Street")
        typeInto("Pincode", "400001")
        rule.waitUntil(10_000) { viewModel.address.value.city == "Mumbai" }
        shot("a_address")
        tap("Submit")

        waitFor("Upload a cancelled cheque")
        picture.writeBytes(copy)
        pick("Upload a cancelled cheque")
        tap("Fetch account number")
        // A verified account at a known bank uploads the cheque by itself
        tap("Fetch account details")

        waitFor("Relation to nominee")
        select("Select relation", "Self")
        shot("c_nominee")
        tap("Next")

        waitFor("Marital status")
        select("Select marital status", "Married")
        rule.onAllNodesWithText("No")[0].performScrollTo().performClick()
        rule.onAllNodesWithText("No")[1].performScrollTo().performClick()
        rule.onNodeWithText("I confirm that my details", substring = true).performScrollTo().performClick()
        shot("d_other")
        tap("Submit")

        waitFor("Documents uploaded!")
        shot("e_uploaded")
        assertEquals(
            listOf(
                "checkPhoto", "log PROFILE Yes", "upload PROFILE", "log QUALIFICATION NA", "upload QUALIFICATION",
                "readPan", "checkPan ABCPX1234Z", "verifyPan ABCPX1234Z", "log PAN Yes", "upload PAN",
                "findCities 400001", "saveAddress", "log ADDRESS_PROOF NA", "upload ADDRESS_PROOF",
                "readCheque", "findBank ABCD0123456", "verifyAccount 1234567890 ABCD0123456", "log POSP_ACC_DOC Yes",
                "upload POSP_ACC_DOC", "saveProfile",
            ),
            repository.calls.filterNot { it == "statuses" || it == "details" }
        )
        picture.delete(); store.delete()
    }

    private fun waitFor(text: String) =
        rule.waitUntil(10_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    /** Home card → list → the rejected document, with the reviewer's reason. */
    @Test fun rejectedDocument() {
        val store = File(context.cacheDir, "posp_rejected_${System.nanoTime()}.preferences_pb")
        val data = AppDataManager(PreferenceDataStoreFactory.create { store })
        runBlocking { data.saveUserEmail("a@b.com"); data.saveUserMobile("9000000000"); data.saveUserSsId("101"); data.markPospDetailsSaved() }
        val repository = FakePospDocumentsRepository()
        repository.statuses = PospResult.Success(
            listOf("PROFILE", "QUALIFICATION", "ADDRESS_PROOF", "POSP_ACC_DOC").map { PospDocumentRecord(it, "Pending", "Yes", "", "https://files.example/$it.jpg") } +
                PospDocumentRecord("PAN", "A-Reject", "Yes", "The photo is not clear", "https://files.example/PAN.jpg")
        )
        val online = object : ConnectivityObserver {
            override val isConnected: Flow<Boolean> = flowOf(true)
            override fun isCurrentlyConnected() = true
        }
        val home = LocalPospStatusRepository(data, repository) { PospResult.Success(null) }
        runBlocking { home.refresh() }
        val card = PospSetupUi.from(runBlocking { home.observeStatus().first() })!!
        val viewModel = PospDocsViewModel(repository, AndroidPospFileReader(context), data, online)
        rule.setContent {
            PolicyBossTheme {
                val nav = rememberNavController()
                CompositionLocalProvider(LocalAppSnackbar provides SnackbarHostState()) {
                    NavHost(nav, "home") {
                        composable("home") { PospSetupCard(card, onStepClick = { nav.navigate("list") }, onViewBenefitsClick = {}) }
                        composable("list") { PospDocumentListRoute(viewModel) { nav.go(it) } }
                        composable("PAN") { PospPanRoute(viewModel) { nav.go(it) } }
                    }
                }
            }
        }
        waitFor("Requested re-upload")
        shot("f_home_card")
        rule.onNodeWithText("Requested re-upload", useUnmergedTree = true).performClick()
        waitFor("The photo is not clear")
        shot("g_rejected_list")
        tap("Continue")
        waitFor("PAN Verification")
        waitFor("The photo is not clear")
        shot("h_rejected_pan")
        store.delete()
    }

    private fun tap(text: String) {
        waitFor(text)
        rule.onNodeWithText(text).performClick()
        rule.waitForIdle()
    }

    private fun select(dropdown: String, option: String) {
        rule.onAllNodesWithText(dropdown).onLast().performClick()
        tap(option)
    }

    private fun typeInto(label: String, value: String) {
        // The label sits above its field, so the field is the first editable node after it
        val labelTop = rule.onNodeWithText(label).performScrollTo().fetchSemanticsNode().positionInRoot.y
        val fields = rule.onAllNodes(hasSetTextAction())
        val index = fields.fetchSemanticsNodes().indexOfFirst { it.positionInRoot.y >= labelTop }
        fields[index].performTextInput(value)
        rule.waitForIdle()
    }

    private fun pick(uploadBox: String) {
        tap(uploadBox)
        tap("Choose from files")
        waitFor("Retake image")
    }

    private fun NavHostController.go(event: PospDocsEvent) {
        when (event) {
            is PospDocsEvent.OpenStep -> navigate(event.step.name) { popUpTo("list") }
            PospDocsEvent.OpenList -> popBackStack("list", false)
            PospDocsEvent.OpenUploaded -> navigate("uploaded") { popUpTo("list") }
            else -> error("unexpected $event")
        }
    }
}

/** Answers from memory and records the calls, in order. */
class FakePospDocumentsRepository : PospDocumentsRepository {
    val calls = mutableListOf<String>()
    var statuses: PospResult<List<PospDocumentRecord>> = PospResult.Success(emptyList())
    var photo: PospResult<Unit> = PospResult.Success(Unit)
    var log: PospResult<Unit> = PospResult.Success(Unit)
    var upload: PospResult<Unit> = PospResult.Success(Unit)
    var otp: PospResult<Unit> = PospResult.Success(Unit)
    var emailSave: PospResult<Unit> = PospResult.Success(Unit)
    var uploadDelay = 0L
    var panCard: PospResult<PospPanCard> = PospResult.Success(PospPanCard("ABCPX1234Z", "CARD NAME", "01/02/1990", "FATHER"))
    var panAvailable: PospResult<Unit> = PospResult.Success(Unit)
    var panDetails: PospResult<PospPanDetails> = PospResult.Success(PospPanDetails("PAN NAME", "01/02/1990", "M", "", ""))
    var cheque: PospResult<PospCheque> = PospResult.Success(PospCheque("1234567890", "ABCD0123456"))
    var bank: PospResult<PospBankBranch> = PospResult.Success(PospBankBranch("Test Bank", "Main Branch", "400"))
    var account: PospResult<String> = PospResult.Success("ACCOUNT NAME")
    var lastUpload: PospDocumentUpload? = null
    var cities: PospResult<List<PospCity>> = PospResult.Success(listOf(PospCity("Mumbai", "Maharashtra")))
    var addressSave: PospResult<Unit> = PospResult.Success(Unit)
    var profileSave: PospResult<Unit> = PospResult.Success(Unit)
    var lastAddress: PospAddressDetails? = null
    var lastProfile: PospProfileDetails? = null

    var saved: PospResult<PospSavedDetails?> = PospResult.Success(null)

    override suspend fun getSavedDetails() = saved.also { calls += "details" }
    override suspend fun getTraining() = PospResult.Success(PospTraining(isStarted = true)).also { calls += "training" }
    override suspend fun startTraining() = PospResult.Success(Unit).also { calls += "startTraining" }
    override suspend fun getDocumentStatuses() = statuses.also { calls += "statuses" }
    override suspend fun removeDocument(docType: PospDocType) = PospResult.Success(Unit).also { calls += "remove $docType" }
    override suspend fun sendOtp(email: String) = PospResult.Success(Unit).also { calls += "sendOtp $email" }
    override suspend fun resendOtp(email: String) = PospResult.Success(Unit).also { calls += "resendOtp" }
    override suspend fun verifyOtp(otp: String) = this.otp.also { calls += "verifyOtp $otp" }
    override suspend fun saveEmail(email: String) = emailSave.also { calls += "saveEmail $email" }
    override suspend fun checkPhoto(file: PospFile) = photo.also { calls += "checkPhoto" }
    override suspend fun logDocument(upload: PospDocumentUpload, verified: PospVerifiedByApi) =
        log.also { calls += "log ${upload.docType} ${verified.value}" }
    override suspend fun uploadDocument(upload: PospDocumentUpload): PospResult<Unit> {
        calls += "upload ${upload.docType}"
        lastUpload = upload
        delay(uploadDelay)
        return this.upload
    }
    override suspend fun readPan(file: PospFile) = panCard.also { calls += "readPan" }
    override suspend fun checkPanAvailable(pan: String) = panAvailable.also { calls += "checkPan $pan" }
    override suspend fun verifyPan(pan: String) = panDetails.also { calls += "verifyPan $pan" }
    override suspend fun readCheque(file: PospFile) = cheque.also { calls += "readCheque" }
    override suspend fun findBank(ifsc: String) = bank.also { calls += "findBank $ifsc" }
    override suspend fun verifyBankAccount(accountNumber: String, ifsc: String) =
        account.also { calls += "verifyAccount $accountNumber $ifsc" }
    override suspend fun findCities(pincode: String) = cities.also { calls += "findCities $pincode" }
    override suspend fun saveAddress(address: PospAddressDetails) = addressSave.also {
        calls += "saveAddress"
        lastAddress = address
    }
    override suspend fun saveProfileDetails(details: PospProfileDetails) = profileSave.also {
        calls += "saveProfile"
        lastProfile = details
    }
    override suspend fun getKycStatus() = PospResult.Success(PospKycStatus.NOT_DONE)
    override suspend fun logKycStarted() = PospResult.Success(Unit).also { calls += "logKyc" }
    override suspend fun sendFinalOtp(email: String) = PospResult.Success(Unit).also { calls += "sendFinalOtp $email" }
    override suspend fun verifyFinalOtp(otp: String, email: String) = PospResult.Success(Unit).also { calls += "verifyFinalOtp $otp" }
    override suspend fun submitRegistration(otp: String) = PospResult.Success(Unit).also { calls += "submitRegistration $otp" }
}
