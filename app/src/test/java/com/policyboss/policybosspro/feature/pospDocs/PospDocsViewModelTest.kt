package com.policyboss.policybosspro.feature.pospDocs

import com.policyboss.policybosspro.core.repository.posp.PospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.PospFileReader
import com.policyboss.policybosspro.feature.pospDocs.data.model.*
import com.policyboss.policybosspro.feature.pospDocs.model.*
import com.policyboss.policybosspro.feature.pospDocs.viewmodel.PospDocsViewModel
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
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
class PospDocsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakePospDocumentsRepository()
    private val online = MutableStateFlow(true)
    private val deleted = mutableListOf<String>()
    private var fileSize = 10L
    private val files = object : PospFileReader {
        override suspend fun read(uriText: String) =
            if (uriText == "gone") null else PospFile("a.jpg", "image/jpeg", fileSize) { ByteArray(1).inputStream() }
        override fun deleteIfCameraPhoto(uriText: String) { deleted += uriText }
    }
    private val connectivity = object : ConnectivityObserver {
        override val isConnected: Flow<Boolean> = online
        override fun isCurrentlyConnected() = online.value
    }
    private val storeJob = Job()
    private val storeFile = File.createTempFile("posp", ".preferences_pb").also { it.delete() }
    private val data = AppDataManager(
        PreferenceDataStoreFactory.create(scope = CoroutineScope(dispatcher + storeJob)) { storeFile }
    )
    private val events = mutableListOf<PospDocsEvent>()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() { storeJob.cancel(); Dispatchers.resetMain(); storeFile.delete() }

    private fun flowTest(email: String = "a@b.com", body: suspend TestScope.(PospDocsViewModel) -> Unit) = runTest(dispatcher) {
        data.saveUserMobile("9000000000"); data.saveUserEmail(email)
        val vm = PospDocsViewModel(repository, files, data, connectivity)
        backgroundScope.launch { vm.events.collect { events += it } }
        vm.loadStatuses(); runCurrent()
        repository.calls.clear()
        body(vm)
    }

    private val failed = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT))
    private fun record(type: String, verified: String, status: String = "Pending") =
        PospDocumentRecord(type, status, verified, "", "https://files.example/$type.jpg")

    @Test fun `photo is checked, logged, uploaded, then education opens`() = flowTest { vm ->
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("checkPhoto", "log PROFILE Yes", "upload PROFILE"), repository.calls)
        assertEquals(listOf(PospDocsEvent.OpenStep(PospDocStep.SELF_PHOTO), PospDocsEvent.OpenStep(PospDocStep.EDUCATION)), events)
        assertEquals(PospDocStatus.VERIFIED, vm.list.value.items.first().status)
        assertEquals(listOf("p"), deleted)
        assertEquals(PospSelfPhotoState(), vm.photo.value)
    }

    @Test fun `an unverified photo is uploaded as No and explained on the list`() = flowTest { vm ->
        repository.photo = PospResult.Rejected(PospRejection.NOT_VERIFIED)
        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("checkPhoto", "log PROFILE No", "upload PROFILE"), repository.calls)
        assertEquals(listOf<PospDocsEvent>(PospDocsEvent.OpenList), events)
        assertEquals(PospDocsMessages.PHOTO_NOT_VERIFIED, vm.list.value.notice)
        assertEquals("Continue goes on, not back to the photo", PospDocStep.EDUCATION, vm.list.value.nextStep)
    }

    @Test fun `a failed check sends nothing more and keeps the photo`() = flowTest { vm ->
        repository.photo = failed
        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("checkPhoto"), repository.calls)
        assertEquals("p", vm.photo.value.photoUri); assertNotNull(vm.photo.value.notice); assertFalse(vm.photo.value.isLoading)
        assertTrue(deleted.isEmpty())
    }

    @Test fun `retry after a failed upload does not log again`() = flowTest { vm ->
        vm.onEducationFilePicked("e"); vm.onEducationAction(PospDocsAction.OnQualificationSelected(PospQualification.TENTH))
        repository.upload = failed
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertNotNull(vm.education.value.notice); assertEquals(PospQualification.TENTH, vm.education.value.qualification)
        repository.upload = PospResult.Success(Unit)
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("log QUALIFICATION NA", "upload QUALIFICATION", "upload QUALIFICATION"), repository.calls)
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.PAN), events.last())
    }

    @Test fun `another file after a failed upload is logged again`() = flowTest { vm ->
        vm.onEducationFilePicked("e"); vm.onEducationAction(PospDocsAction.OnQualificationSelected(PospQualification.TENTH))
        repository.upload = failed
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        vm.onEducationFilePicked("e2"); vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(2, repository.calls.count { it.startsWith("log") })
    }

    @Test fun `missing, unreadable and large files send nothing`() = flowTest { vm ->
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(setOf(PospField.EDUCATION_FILE, PospField.QUALIFICATION), vm.education.value.errors.keys)
        vm.onEducationAction(PospDocsAction.OnQualificationSelected(PospQualification.TENTH))
        vm.onEducationFilePicked("gone"); vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsMessages.CANNOT_OPEN_FILE, vm.education.value.errors[PospField.EDUCATION_FILE])
        fileSize = 3L * 1024 * 1024
        vm.onEducationFilePicked("big"); vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(vm.education.value.errors[PospField.EDUCATION_FILE]!!.contains("2 MB"))
        assertTrue(repository.calls.isEmpty())
    }

    @Test fun `going back cancels the upload`() = flowTest { vm ->
        repository.uploadDelay = 5_000
        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(vm.photo.value.isLoading)
        vm.onPhotoAction(PospDocsAction.OnBackClick); advanceTimeBy(10_000); runCurrent()
        assertFalse(vm.photo.value.isLoading)
        assertEquals(listOf<PospDocsEvent>(PospDocsEvent.OpenList), events)
    }

    @Test fun `a sent document reopens so it can be viewed, downloaded or removed`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PROFILE", "Yes")))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.SELF_PHOTO), events.last())
        assertEquals("https://files.example/PROFILE.jpg", vm.photo.value.docUrl)
    }

    @Test fun `a replaced photo gets a new preview url, though the server keeps the same one`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PROFILE", "Yes")))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        val before = vm.photo.value.previewUrl
        assertTrue(before, before.startsWith("https://files.example/PROFILE.jpg?v="))

        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        val sent = vm.list.value.items.first { it.step == PospDocStep.SELF_PHOTO }
        assertNotEquals(before, sent.previewUrl)
        assertEquals("https://files.example/PROFILE.jpg", sent.docUrl)
        vm.loadStatuses(); runCurrent()
        assertNotEquals(sent.previewUrl, vm.list.value.items.first { it.step == PospDocStep.SELF_PHOTO }.previewUrl)
    }

    @Test fun `downloading a sent document saves it under a friendly name`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PROFILE", "Yes")))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        vm.onPhotoAction(PospDocsAction.OnDownloadDocClick); runCurrent()
        assertEquals(PospDocsEvent.DownloadUrl("https://files.example/PROFILE.jpg", "Self_Photo.jpg"), events.last())
    }

    @Test fun `reopening a sent document moves on without re-uploading`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PROFILE", "Yes"), record("QUALIFICATION", "Yes")))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        assertEquals("https://files.example/PROFILE.jpg", vm.photo.value.docUrl)
        repository.calls.clear()
        vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()   // "Continue" with no new photo
        assertTrue("nothing re-uploads", repository.calls.none { it.startsWith("upload") || it.startsWith("log") })
        assertTrue("it advances past the step", events.any { it is PospDocsEvent.OpenStep || it == PospDocsEvent.OpenUploaded || it == PospDocsEvent.OpenList })
    }

    /** Opens a step whose documents are all on the server. */
    private fun TestScope.reopen(
        vm: PospDocsViewModel, step: PospDocStep,
        records: List<PospDocumentRecord> = allSent, details: PospResult<PospSavedDetails?> = PospResult.Success(saved()),
    ) {
        repository.statuses = PospResult.Success(records); repository.saved = details
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(step)); runCurrent()
        repository.calls.clear(); events.clear()
    }

    @Test fun `saved education is shown, locked, and continues`() = flowTest { vm ->
        reopen(vm, PospDocStep.EDUCATION)
        assertTrue(vm.education.value.isSaved)
        vm.onEducationAction(PospDocsAction.OnQualificationSelected(PospQualification.GRADUATE)); vm.onEducationFilePicked("new")
        assertEquals(PospQualification.TENTH, vm.education.value.qualification); assertNull(vm.education.value.fileUri)
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(vm.education.value.errors.isEmpty()); assertTrue(repository.calls.isEmpty())
        assertEquals(1, events.size)
    }

    @Test fun `saved pan is shown, locked, and continues`() = flowTest { vm ->
        reopen(vm, PospDocStep.PAN)
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX9999Z")); vm.onPanFilePicked("new")
        assertEquals("ABCPX1234Z", vm.pan.value.pan); assertNull(vm.pan.value.fileUri)
        panTo(vm); runCurrent()
        assertTrue(repository.calls.isEmpty()); assertEquals(1, events.size)
    }

    @Test fun `only a verified pan is shown as valid`() = flowTest { vm ->
        val others = allSent.filter { it.docType != "PAN" }
        listOf("NA" to PospVerifyStage.NOT_READ, "Yes" to PospVerifyStage.VERIFIED).forEach { (verified, stage) ->
            reopen(vm, PospDocStep.PAN, others + record("PAN", verified))
            assertTrue(vm.pan.value.isSaved); assertEquals(verified, stage, vm.pan.value.stage)
        }
    }

    @Test fun `saved bank is shown, locked, and continues`() = flowTest { vm ->
        reopen(vm, PospDocStep.BANK)
        vm.onBankAction(PospDocsAction.OnTextChange(PospField.ACCOUNT_NUMBER, "999")); vm.onChequePicked("new")
        val bank = vm.bank.value
        assertEquals(listOf("12345", "ABCD0123456", "Saved Bank", "Saved Branch", null), listOf(bank.accountNumber, bank.ifsc, bank.bankName, bank.branch, bank.fileUri))
        bankTo(vm); runCurrent()
        assertTrue(repository.calls.isEmpty()); assertEquals(1, events.size)
    }

    @Test fun `saved address is shown, locked, and continues`() = flowTest { vm ->
        reopen(vm, PospDocStep.ADDRESS, details = PospResult.Success(saved(pincode = "400022")))
        vm.onAddressAction(text(PospField.ADDRESS_1, "x")); vm.onAddressAction(text(PospField.PINCODE, "400001"))
        vm.onAddressAction(PospDocsAction.OnAddressProofSelected(PospAddressProof.PASSPORT)); vm.onAddressFilePicked(PospField.PROOF_FRONT, "new")
        runCurrent()
        val a = vm.address.value
        assertTrue(a.isSaved); assertEquals("https://files.example/ADDRESS_PROOF.jpg", a.docUrl); assertNull(a.frontUri)
        assertEquals(listOf("1 OLD STREET", "400022", "MUMBAI", "MAHARASHTRA"), listOf(a.line1, a.pincode, a.city, a.state))
        assertEquals(PospAddressProof.UTILITY_BILL, a.proof)
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(repository.calls.isEmpty()); assertEquals(1, events.size)
    }

    @Test fun `removing the address proof keeps the address, to send it again`() = flowTest { vm ->
        reopen(vm, PospDocStep.ADDRESS, details = PospResult.Success(saved(pincode = "400022")))
        repository.statuses = PospResult.Success(allSent.filter { it.docType != "ADDRESS_PROOF" })
        vm.onAddressAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertTrue("remove ADDRESS_PROOF" in repository.calls); assertFalse("remove ADDRESS_PROOF_BACK" in repository.calls)
        val a = vm.address.value
        assertFalse(a.isSaved); assertFalse(a.isLoading); assertNull(a.proof)
        assertEquals(listOf("1 OLD STREET", "400022", "MUMBAI", ""), listOf(a.line1, a.pincode, a.city, a.docUrl))
        vm.onAddressAction(PospDocsAction.OnAddressProofSelected(PospAddressProof.PASSPORT)); vm.onAddressFilePicked(PospField.PROOF_FRONT, "f")
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals("upload ADDRESS_PROOF", repository.calls.last { it.startsWith("upload") })
    }

    @Test fun `the remove popup says what really goes`() = flowTest { vm ->
        reopen(vm, PospDocStep.ADDRESS, details = PospResult.Success(saved(pincode = "400022")))
        assertEquals(
            "Your uploaded address proof will be removed. Your address will stay. You'll need to choose and upload a proof again before you can submit.",
            vm.address.value.removeMessage
        )
        val both = allSent + record("ADDRESS_PROOF_BACK", "NA")
        reopen(vm, PospDocStep.ADDRESS, both, PospResult.Success(saved(proof = PospAddressProof.VOTER_ID)))
        assertTrue(vm.address.value.removeMessage.startsWith("Both sides of your ${PospAddressProof.VOTER_ID.label} will be removed."))
    }

    @Test fun `the remove popup promises no address when the server sent none`() = flowTest { vm ->
        reopen(vm, PospDocStep.ADDRESS, details = PospResult.Success(null))
        assertTrue(vm.address.value.isSaved)
        assertFalse("will stay" in vm.address.value.removeMessage)
        assertTrue("enter your address" in vm.address.value.removeMessage)
    }

    @Test fun `a saved voter id shows, downloads and removes both sides`() = flowTest { vm ->
        val records = allSent + record("ADDRESS_PROOF_BACK", "NA")
        reopen(vm, PospDocStep.ADDRESS, records, PospResult.Success(saved(proof = PospAddressProof.VOTER_ID)))
        assertEquals("https://files.example/ADDRESS_PROOF_BACK.jpg", vm.address.value.backDocUrl)
        vm.onAddressAction(PospDocsAction.OnDownloadDocClick); runCurrent()
        assertEquals(2, events.filterIsInstance<PospDocsEvent.DownloadUrl>().map { it.fileName }.distinct().size)
        vm.onAddressAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertEquals(listOf("remove ADDRESS_PROOF_BACK", "remove ADDRESS_PROOF"), repository.calls.filter { it.startsWith("remove") })
        // A back side left over from an earlier Voter ID is not shown with another proof
        reopen(vm, PospDocStep.ADDRESS, records); assertEquals("", vm.address.value.backDocUrl)
    }

    @Test fun `saved steps still continue when the details can't be loaded`() = flowTest { vm ->
        listOf(PospDocStep.EDUCATION, PospDocStep.PAN, PospDocStep.ADDRESS, PospDocStep.BANK).forEach { step ->
            reopen(vm, step, details = failed)
            when (step) {
                PospDocStep.EDUCATION -> vm.onEducationAction(PospDocsAction.OnPrimaryClick)
                PospDocStep.PAN -> panTo(vm)
                PospDocStep.ADDRESS -> vm.onAddressAction(PospDocsAction.OnPrimaryClick)
                else -> bankTo(vm)
            }
            runCurrent()
            assertTrue("$step", vm.education.value.errors.isEmpty() && repository.calls.isEmpty())
            assertEquals("$step", 1, events.size)
        }
    }

    @Test fun `removing unlocks the step and clears it`() = flowTest { vm ->
        reopen(vm, PospDocStep.EDUCATION)
        repository.statuses = PospResult.Success(allSent.filter { it.docType != "QUALIFICATION" })
        vm.onEducationAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertEquals(PospEducationState(), vm.education.value)
        vm.onEducationAction(PospDocsAction.OnPrimaryClick)
        assertEquals(setOf(PospField.EDUCATION_FILE, PospField.QUALIFICATION), vm.education.value.errors.keys)
        reopen(vm, PospDocStep.BANK)
        repository.statuses = PospResult.Success(allSent.filter { it.docType != "POSP_ACC_DOC" })
        vm.onBankAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertEquals(PospBankState(), vm.bank.value)
        reopen(vm, PospDocStep.PAN)
        repository.statuses = PospResult.Success(allSent.filter { it.docType != "PAN" })
        vm.onPanAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertEquals(PospPanState(), vm.pan.value)
    }

    @Test fun `rejected or invalid documents are not locked`() = flowTest { vm ->
        reopen(vm, PospDocStep.EDUCATION, allSent.filter { it.docType != "QUALIFICATION" } + rejected("QUALIFICATION", "Dark"))
        assertFalse(vm.education.value.isSaved)
        vm.onEducationAction(PospDocsAction.OnQualificationSelected(PospQualification.GRADUATE))
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals("a new file is needed", setOf(PospField.EDUCATION_FILE), vm.education.value.errors.keys)
        reopen(vm, PospDocStep.PAN, allSent.filter { it.docType != "PAN" } + record("PAN", "No"))
        assertFalse(vm.pan.value.isSaved)
    }

    @Test fun `education without a saved qualification asks for both again`() = flowTest { vm ->
        reopen(vm, PospDocStep.EDUCATION, details = PospResult.Success(saved(qualification = null)))
        assertFalse(vm.education.value.isSaved)
        vm.onEducationAction(PospDocsAction.OnPrimaryClick)
        assertEquals(setOf(PospField.EDUCATION_FILE, PospField.QUALIFICATION), vm.education.value.errors.keys)
    }

    @Test fun `what was just sent wins over the server's older details`() = flowTest { vm ->
        vm.onEducationFilePicked("e"); vm.onEducationAction(PospDocsAction.OnQualificationSelected(PospQualification.GRADUATE))
        vm.onEducationAction(PospDocsAction.OnPrimaryClick); runCurrent()
        vm.onChequePicked("c"); bankTo(vm); runCurrent(); bankTo(vm); runCurrent()
        reopen(vm, PospDocStep.EDUCATION)
        assertEquals(PospQualification.GRADUATE, vm.education.value.qualification)
        reopen(vm, PospDocStep.BANK)
        assertEquals(listOf("1234567890", "Test Bank"), listOf(vm.bank.value.accountNumber, vm.bank.value.bankName))
    }

    @Test fun `removing a document deletes it on the server and clears the step`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PROFILE", "Yes")))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        repository.calls.clear()
        vm.onPhotoAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertTrue(repository.calls.contains("remove PROFILE"))
        assertTrue(repository.calls.contains("statuses"))
        assertEquals("", vm.photo.value.docUrl)
        assertNull(vm.photo.value.photoUri)
    }

    @Test fun `a failed remove keeps the document and shows a notice`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PROFILE", "Yes")))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        repository.remove = failed
        vm.onPhotoAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertNotNull(vm.photo.value.notice)
        assertEquals("https://files.example/PROFILE.jpg", vm.photo.value.docUrl)
    }

    private fun text(field: PospField, value: String) = PospDocsAction.OnTextChange(field, value)

    private fun fillAddress(vm: PospDocsViewModel, proof: PospAddressProof = PospAddressProof.PASSPORT) {
        vm.onAddressAction(PospDocsAction.OnAddressProofSelected(proof))
        vm.onAddressFilePicked(PospField.PROOF_FRONT, "front")
        vm.onAddressAction(text(PospField.ADDRESS_1, "1 Street")); vm.onAddressAction(text(PospField.PINCODE, "400001"))
    }

    @Test fun `address is saved before its proof goes up, and a retry does not log twice`() = flowTest { vm ->
        fillAddress(vm); runCurrent()
        assertEquals("Mumbai", vm.address.value.city); assertEquals("Maharashtra", vm.address.value.state)
        repository.upload = failed
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertNotNull(vm.address.value.notice)
        repository.upload = PospResult.Success(Unit)
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(
            listOf("findCities 400001", "saveAddress", "log ADDRESS_PROOF NA", "upload ADDRESS_PROOF", "saveAddress", "upload ADDRESS_PROOF"),
            repository.calls
        )
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.BANK), events.last())
    }

    @Test fun `nothing is uploaded when the address can't be saved`() = flowTest { vm ->
        repository.addressSave = PospResult.Rejected(PospRejection.NOT_SAVED)
        fillAddress(vm); runCurrent(); vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("findCities 400001", "saveAddress"), repository.calls)
    }

    @Test fun `voter id needs its back side, another proof drops it`() = flowTest { vm ->
        fillAddress(vm, PospAddressProof.VOTER_ID); runCurrent()
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(setOf(PospField.PROOF_BACK), vm.address.value.errors.keys)
        vm.onAddressFilePicked(PospField.PROOF_BACK, "back")
        vm.onAddressAction(PospDocsAction.OnAddressProofSelected(PospAddressProof.PASSPORT))
        assertEquals(listOf("back"), deleted)
        vm.onAddressAction(PospDocsAction.OnAddressProofSelected(PospAddressProof.VOTER_ID)); vm.onAddressFilePicked(PospField.PROOF_BACK, "back2")
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertNotNull((repository.lastUpload as PospDocumentUpload.AddressProof).back)
    }

    @Test fun `several cities are picked, and a failed lookup is repeated by submit`() = flowTest { vm ->
        repository.cities = failed
        fillAddress(vm); runCurrent()
        assertNotNull(vm.address.value.errors[PospField.PINCODE])
        repository.cities = PospResult.Success(listOf(PospCity("Mumbai", "MH"), PospCity("Thane", "MH2")))
        vm.onAddressAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("Mumbai", "Thane"), vm.address.value.cityOptions); assertEquals("", vm.address.value.city)
        vm.onAddressAction(PospDocsAction.OnCitySelected("Thane"))
        assertEquals("MH2", vm.address.value.state)
        vm.onAddressAction(text(PospField.PINCODE, "40000"))
        assertEquals("", vm.address.value.city)
    }

    @Test fun `the pan address fills the form, but never over typed text`() = flowTest { vm ->
        repository.panDetails = PospResult.Success(PospPanDetails("N", "01/02/1990", "M", "12, Some Street", "400001"))
        vm.onPanFilePicked("p"); repeat(3) { panTo(vm); runCurrent() }
        assertEquals("12  Some Street", vm.address.value.line1); assertEquals("Mumbai", vm.address.value.city)
    }

    private fun fillNominee(vm: PospDocsViewModel) {
        vm.onNomineeAction(PospDocsAction.OnNomineeRelationSelected(PospNomineeRelation.MOTHER))
        vm.onNomineeAction(text(PospField.NOMINEE_NAME, "Nom")); vm.onNomineeAction(PospDocsAction.OnDateSelected(PospField.NOMINEE_DOB, "05/06/1960"))
    }

    private fun fillOther(vm: PospDocsViewModel, gst: Boolean) = listOf(
        PospDocsAction.OnMaritalStatusSelected(PospMaritalStatus.SINGLE), PospDocsAction.OnSalesExperienceSelected(false),
        PospDocsAction.OnGstSelected(gst), PospDocsAction.OnConsentChange(true),
    ).forEach(vm::onOtherDetailsAction)

    @Test fun `other details wait for the nominee`() = flowTest { vm ->
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.OTHER_DETAILS)); runCurrent()
        // A hint explains the redirect, then it opens the nominee step.
        assertEquals(
            listOf<PospDocsEvent>(
                PospDocsEvent.ShowMessage(PospDocsMessages.NOMINEE_FIRST),
                PospDocsEvent.OpenStep(PospDocStep.NOMINEE),
            ),
            events,
        )
        vm.onNomineeAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(2, events.size)
        fillNominee(vm); vm.onNomineeAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.OTHER_DETAILS), events.last())
        assertTrue(repository.calls.isEmpty())
    }

    @Test fun `the final save sends the nominee, and missing documents lead back to the list`() = flowTest { vm ->
        fillNominee(vm); fillOther(vm, gst = false)
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("saveProfile"), repository.calls)
        val sent = repository.lastProfile!!
        assertEquals(listOf(PospNomineeRelation.MOTHER, "Nom", "05/06/1960", false), listOf(sent.nomineeRelation, sent.nomineeName, sent.nomineeDob, sent.isGstRegistered))
        assertEquals(PospDocsEvent.OpenList, events.last())
        assertEquals(2, vm.list.value.items.count { it.status == PospDocStatus.SAVED })
    }

    @Test fun `kyc is logged first, then opened, and the result comes from the server`() = flowTest { vm ->
        vm.loadKyc(); runCurrent(); repository.calls.clear()
        vm.onUploadedAction(PospDocsAction.OnProceedToKycClick); vm.onUploadedAction(PospDocsAction.OnProceedToKycClick); runCurrent()
        assertEquals(listOf("logKyc"), repository.calls)
        val opened = events.last() as PospDocsEvent.OpenKyc
        assertTrue(opened.url, opened.url.startsWith("https://www.policyboss.com/hyperverge_kyc?ss_id="))
        repository.kyc = PospResult.Success(PospKycStatus.FAILED)
        vm.loadKyc(); runCurrent()
        assertEquals(PospKycState(PospKycStatus.FAILED), vm.kyc.value)
    }

    @Test fun `kyc that is done, in review or unknown can't be started again`() = flowTest { vm ->
        listOf(PospResult.Success(PospKycStatus.DONE), PospResult.Success(PospKycStatus.IN_REVIEW), failed).forEach {
            repository.kyc = it
            vm.loadKyc(); runCurrent(); repository.calls.clear()
            vm.onUploadedAction(PospDocsAction.OnProceedToKycClick); runCurrent()
            assertTrue(repository.calls.isEmpty()); assertTrue(events.none { e -> e is PospDocsEvent.OpenKyc })
        }
        assertNotNull(vm.kyc.value.notice)
    }

    @Test fun `kyc doesn't open when it could not be logged`() = flowTest { vm ->
        vm.loadKyc(); runCurrent(); repository.kycLog = failed
        vm.onUploadedAction(PospDocsAction.OnProceedToKycClick); runCurrent()
        assertTrue(events.none { it is PospDocsEvent.OpenKyc })
        assertNotNull(vm.kyc.value.notice); assertEquals(PospKycStatus.NOT_DONE, vm.kyc.value.status)
    }

    @Test fun `only our application form ends the kyc page`() {
        listOf("https://www.policyboss.com/posp-form", "https://policyboss.com/posp-form/?a=1", "https://www.policyboss.com/posp-form-test")
            .forEach { assertTrue(it, PospKycPage.isFinished(it)) }
        listOf(PospKycPage.url("101"), "https://www.policyboss.com/", "https://example.com/posp-form", "https://policyboss.com.example.com/posp-form", "about:blank", "")
            .forEach { assertFalse(it, PospKycPage.isFinished(it)) }
    }

    @Test fun `the last save finishes the flow, even with an unverified photo`() = flowTest { vm ->
        repository.statuses = PospResult.Success(
            listOf("PROFILE" to "No", "QUALIFICATION" to "NA", "PAN" to "Yes", "ADDRESS_PROOF" to "NA", "POSP_ACC_DOC" to "Yes").map { record(it.first, it.second) }
        )
        vm.loadStatuses(); runCurrent(); fillNominee(vm); fillOther(vm, gst = false)
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenUploaded, events.last())
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenUploaded, events.last())
    }

    @Test fun `gst goes up first, and only once when the save is repeated`() = flowTest { vm ->
        fillNominee(vm); fillOther(vm, gst = true)
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(setOf(PospField.GST_NUMBER, PospField.GST_FILE), vm.other.value.errors.keys)
        vm.onOtherDetailsAction(text(PospField.GST_NUMBER, "27ABCPX1234Z1Z5")); vm.onGstFilePicked("g")
        repository.profileSave = failed
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertNotNull(vm.other.value.notice)
        repository.profileSave = PospResult.Success(Unit)
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("log GST_CERTIFICATE NA", "upload GST_CERTIFICATE", "saveProfile", "saveProfile"), repository.calls)
    }

    private fun saved(
        nominee: Boolean = true, partner: Boolean = false, dob: String = "", pincode: String = "",
        marital: PospMaritalStatus? = PospMaritalStatus.MARRIED, qualification: PospQualification? = PospQualification.TENTH,
        proof: PospAddressProof = PospAddressProof.UTILITY_BILL, savedNominee: PospSavedNominee? = null,
        lock: PospDocsLock = PospDocsLock.NONE, isDocumentRejected: Boolean = false,
    ) = PospSavedDetails(
        dob, nominee, marital, true, true, "27ABCPX1234Z1Z5", partner, "1 OLD STREET", "", "", pincode,
        qualification, "ABCPX1234Z", PospSavedBank("12345", "ABCD0123456", "Saved Bank", "Saved Branch"),
        city = "MUMBAI", state = "MAHARASHTRA", addressProof = proof, nominee = savedNominee, lock = lock, isDocumentRejected = isDocumentRejected,
    )

    private fun rejected(type: String, remark: String) =
        PospDocumentRecord(type, "A-Reject", "Yes", remark, "https://files.example/$type.jpg")
    private val allSent = listOf("PROFILE", "QUALIFICATION", "PAN", "ADDRESS_PROOF", "POSP_ACC_DOC").map { record(it, "Yes") }
    private fun PospDocsViewModel.status(step: PospDocStep) = list.value.items.first { it.step == step }.status

    @Test fun `after a restart the saved last steps stay done`() = flowTest { vm ->
        data.saveUserSsId("101")
        fillNominee(vm); fillOther(vm, gst = false)
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        repository.statuses = PospResult.Success(allSent)
        val restarted = PospDocsViewModel(repository, files, data, connectivity); runCurrent()
        assertTrue(restarted.list.value.isAllSubmitted)
        data.saveUserSsId("202")
        val otherUser = PospDocsViewModel(repository, files, data, connectivity); runCurrent()
        assertEquals(PospDocStatus.NOT_STARTED, otherUser.status(PospDocStep.NOMINEE))
    }

    @Test fun `the server's saved details count too, half of them don't`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved(marital = null)); vm.loadStatuses(); runCurrent()
        assertEquals(PospDocStatus.NOT_STARTED, vm.status(PospDocStep.OTHER_DETAILS))
        repository.saved = PospResult.Success(saved(partner = true)); vm.loadStatuses(); runCurrent()
        assertEquals(PospDocStatus.SAVED, vm.status(PospDocStep.OTHER_DETAILS))
        assertEquals(false, vm.other.value.isGstAsked)
    }

    @Test fun `the list still opens when the saved details fail`() = flowTest { vm ->
        repository.saved = failed; repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent()
        assertNull(vm.list.value.errorMessage)
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.NOMINEE), events.last())
    }

    @Test fun `without any status the flow goes back to the list, not to a step that may be done`() = flowTest { _ ->
        repository.statuses = failed
        val restored = PospDocsViewModel(repository, files, data, connectivity); runCurrent()
        val sent = mutableListOf<PospDocsEvent>()
        backgroundScope.launch { restored.events.collect { sent += it } }
        restored.onPhotoPicked("p"); restored.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf<PospDocsEvent>(PospDocsEvent.OpenList), sent)
    }

    @Test fun `a rejected photo shows the reason, is sent again, and leads back to the list`() = flowTest { vm ->
        data.saveUserSsId("101"); data.markPospDetailsSaved()
        repository.statuses = PospResult.Success(allSent.drop(1) + rejected("PROFILE", "Face is dark"))
        vm.loadStatuses(); runCurrent(); repository.calls.clear()
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.SELF_PHOTO), events.last())
        assertEquals("Face is dark", vm.photo.value.notice?.message)
        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("checkPhoto", "log PROFILE Yes", "upload PROFILE"), repository.calls)
        assertEquals(PospDocsEvent.OpenList, events.last())
    }

    @Test fun `a rejected address starts from the saved one`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved(pincode = "400001"))
        repository.statuses = PospResult.Success(allSent + rejected("ADDRESS_PROOF", ""))
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.ADDRESS)); runCurrent()
        assertEquals("1 OLD STREET", vm.address.value.line1); assertEquals("Mumbai", vm.address.value.city)
        assertNotNull(vm.address.value.notice)
    }

    @Test fun `a rejected gst certificate is sent again without the nominee`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved())
        repository.statuses = PospResult.Success(allSent + rejected("GST_CERTIFICATE", "Wrong page"))
        vm.loadStatuses(); runCurrent(); repository.calls.clear()
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.OTHER_DETAILS), events.last())
        assertEquals("27ABCPX1234Z1Z5", vm.other.value.gstNumber)
        vm.onGstFilePicked("g"); vm.onOtherDetailsAction(PospDocsAction.OnConsentChange(true))
        vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("log GST_CERTIFICATE NA", "upload GST_CERTIFICATE", "saveProfile"), repository.calls)
        assertNull(repository.lastProfile!!.nomineeRelation)
        assertEquals(PospDocsEvent.OpenList, events.last())
    }

    private val mother = PospSavedNominee(PospNomineeRelation.MOTHER, "Asha Test", "05/06/1960")
    private fun TestScope.openNominee(vm: PospDocsViewModel, nominee: PospSavedNominee = mother) {
        repository.saved = PospResult.Success(saved(savedNominee = nominee)); repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent(); repository.calls.clear()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.NOMINEE)); runCurrent()
    }
    private fun TestScope.saveOther(vm: PospDocsViewModel) { fillOther(vm, gst = false); vm.onOtherDetailsAction(PospDocsAction.OnPrimaryClick); runCurrent() }

    @Test fun `the saved nominee is shown, and not sent again when nothing changed`() = flowTest { vm ->
        openNominee(vm)
        assertEquals(mother, vm.nominee.value.run { PospSavedNominee(relation!!, name, dob) })
        vm.onNomineeAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(vm.nominee.value.errors.isEmpty()); assertEquals(PospDocsEvent.OpenStep(PospDocStep.OTHER_DETAILS), events.last())
        saveOther(vm)
        assertNull(repository.lastProfile!!.nomineeRelation)
    }

    @Test fun `a changed nominee is sent, and shown the next time`() = flowTest { vm ->
        openNominee(vm)
        vm.onNomineeAction(text(PospField.NOMINEE_NAME, "New Name"))
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.NOMINEE)); runCurrent()
        assertEquals("an edit is not overwritten", "New Name", vm.nominee.value.name)
        saveOther(vm)
        assertEquals(listOf(PospNomineeRelation.MOTHER, "New Name", "05/06/1960"), repository.lastProfile!!.run { listOf(nomineeRelation, nomineeName, nomineeDob) })
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.NOMINEE)); runCurrent()
        assertEquals("New Name", vm.nominee.value.name)
    }

    @Test fun `a half changed or half saved nominee must be completed before saving`() = flowTest { vm ->
        openNominee(vm)
        vm.onNomineeAction(PospDocsAction.OnNomineeRelationSelected(PospNomineeRelation.FATHER))
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.OTHER_DETAILS)); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.NOMINEE), events.last())
        val other = PospDocsViewModel(repository, files, data, connectivity); runCurrent()
        openNominee(other, mother.copy(dob = ""))
        other.onNomineeAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(setOf(PospField.NOMINEE_DOB), other.nominee.value.errors.keys)
    }

    private fun TestScope.submitted(vm: PospDocsViewModel, records: List<PospDocumentRecord> = allSent, rejected: Boolean = false) {
        repository.saved = PospResult.Success(saved(savedNominee = mother, lock = PospDocsLock.IN_REVIEW, isDocumentRejected = rejected))
        repository.statuses = PospResult.Success(records)
        vm.loadStatuses(); runCurrent(); repository.calls.clear(); events.clear()
    }

    @Test fun `after the final submit every step opens, but nothing can be changed`() = flowTest { vm ->
        submitted(vm)
        val screens = listOf<Pair<PospDocStep, (PospDocsAction) -> Unit>>(
            PospDocStep.SELF_PHOTO to vm::onPhotoAction, PospDocStep.EDUCATION to vm::onEducationAction, PospDocStep.PAN to vm::onPanAction,
            PospDocStep.ADDRESS to vm::onAddressAction, PospDocStep.BANK to vm::onBankAction,
            PospDocStep.NOMINEE to vm::onNomineeAction, PospDocStep.OTHER_DETAILS to vm::onOtherDetailsAction,
        )
        assertEquals(PospDocStep.entries, screens.map { it.first })
        screens.forEach { (step, act) ->
            vm.onListAction(PospDocsAction.OnStepClick(step)); runCurrent()
            assertEquals(PospDocsEvent.OpenStep(step), events.last())
            assertEquals(PospDocsLock.IN_REVIEW.notice, vm.list.value.lockNotice(step))
            act(PospDocsAction.OnRemoveDocClick); act(text(PospField.NOMINEE_NAME, "Other")); act(PospDocsAction.OnMaritalStatusSelected(PospMaritalStatus.SINGLE))
            act(PospDocsAction.OnPrimaryClick); runCurrent()
            assertEquals(PospDocsEvent.OpenList, events.last())
        }
        vm.onPhotoPicked("p"); vm.onEducationFilePicked("e"); vm.onPanFilePicked("n"); vm.onAddressFilePicked(PospField.PROOF_FRONT, "a"); vm.onChequePicked("c"); vm.onGstFilePicked("g")
        assertEquals(List(6) { null }, listOf(vm.photo.value.photoUri, vm.education.value.fileUri, vm.pan.value.fileUri, vm.address.value.frontUri, vm.bank.value.fileUri, vm.other.value.gstFileUri))
        assertEquals("Asha Test", vm.nominee.value.name); assertEquals(PospMaritalStatus.MARRIED, vm.other.value.maritalStatus)
        assertEquals("nothing reaches the server", emptyList<String>(), repository.calls)
        vm.onPanAction(PospDocsAction.OnDownloadDocClick); runCurrent()
        assertTrue(events.last() is PospDocsEvent.DownloadUrl)
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals("not submitted twice", PospDocsEvent.Close, events.last())
    }

    @Test fun `completed kyc locks the documents, and the application can still be submitted`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved(savedNominee = mother)); repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent()
        assertTrue(vm.list.value.canChangeDocuments)
        listOf(PospKycStatus.FAILED, PospKycStatus.IN_REVIEW, PospKycStatus.REJECTED).forEach {
            repository.kyc = PospResult.Success(it); vm.loadKyc(); runCurrent()
            assertEquals(it.name, PospDocsLock.NONE, vm.list.value.lock)
        }
        repository.kyc = PospResult.Success(PospKycStatus.DONE); vm.loadKyc(); runCurrent()
        assertTrue("locked before the next reload", PospDocStep.entries.all(vm.list.value::isViewOnly))
        vm.loadStatuses(); runCurrent(); repository.calls.clear()
        assertEquals("the saved details may be older", PospDocsLock.KYC_DONE, vm.list.value.lock)
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.PAN)); runCurrent()
        vm.onPanAction(PospDocsAction.OnRemoveDocClick); vm.onPanFilePicked("n"); runCurrent()
        assertEquals(emptyList<String>(), repository.calls)
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals("still has to be submitted", PospDocsEvent.OpenUploaded, events.last())
    }

    @Test fun `after a restart completed kyc still locks, a rejected one opens again`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved(lock = PospDocsLock.KYC_DONE)); repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent()
        assertFalse(vm.list.value.canChangeDocuments); assertTrue(vm.list.value.isViewOnly(PospDocStep.NOMINEE))
        repository.statuses = PospResult.Success(allSent + rejected("KYC", "Not clear")); vm.loadStatuses(); runCurrent()
        assertEquals(PospDocsLock.NONE, vm.list.value.lock)
    }

    @Test fun `after kyc, lost posp details lock every step until they are back`() = flowTest { vm ->
        val left = allSent.filter { it.docType != "PAN" } + record("KYC", "NA")
        repository.saved = PospResult.Success(null); repository.statuses = PospResult.Success(left)
        vm.loadStatuses(); runCurrent(); repository.calls.clear(); events.clear()
        assertEquals(PospDocsLock.RECORD_MISSING, vm.list.value.lock)
        assertTrue(PospDocStep.entries.all(vm.list.value::isViewOnly))
        // A sent document opens to look at, and is not removed or replaced
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.SELF_PHOTO), events.last())
        vm.onPhotoAction(PospDocsAction.OnRemoveDocClick); vm.onPhotoPicked("p"); runCurrent()
        assertNull(vm.photo.value.photoUri)
        // An empty step only says why
        listOf(PospDocStep.PAN, PospDocStep.NOMINEE, PospDocStep.OTHER_DETAILS).forEach {
            vm.onListAction(PospDocsAction.OnStepClick(it)); runCurrent()
            assertTrue("$it", events.last() is PospDocsEvent.ShowMessage)
        }
        assertEquals(emptyList<String>(), repository.calls)
        repository.saved = PospResult.Success(saved())
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals("Check again reads the server", PospDocsLock.NONE, vm.list.value.lock)
    }

    @Test fun `without kyc, or with a rejected one, missing details lock nothing`() = flowTest { vm ->
        repository.saved = PospResult.Success(null)
        listOf(emptyList(), allSent, allSent + rejected("KYC", "Not clear"), allSent + record("KYC", "NA").copy(docUrl = "")).forEach {
            repository.statuses = PospResult.Success(it); vm.loadStatuses(); runCurrent()
            assertEquals(PospDocsLock.NONE, vm.list.value.lock)
        }
    }

    @Test fun `a document the check could not verify is locked too`() = flowTest { vm ->
        submitted(vm, allSent.drop(1) + record("PROFILE", "No"))
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        vm.onPhotoAction(PospDocsAction.OnRemoveDocClick); vm.onPhotoPicked("p"); runCurrent()
        assertNull(vm.photo.value.photoUri); assertEquals(emptyList<String>(), repository.calls)
    }

    @Test fun `only the rejected document opens, then the application is submitted again`() = flowTest { vm ->
        submitted(vm, allSent.drop(1) + rejected("PROFILE", "Face is dark"), rejected = true)
        assertEquals(listOf(PospDocStep.SELF_PHOTO), PospDocStep.entries.filterNot(vm.list.value::isViewOnly))
        assertFalse(vm.list.value.isWaitingForReview)
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.SELF_PHOTO), events.last())
        vm.onPhotoPicked("p"); vm.onPhotoAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue("upload PROFILE" in repository.calls)
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenUploaded, events.last())
    }

    @Test fun `before the final submit a document can still be removed`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved()); repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.PAN)); runCurrent()
        assertNull(vm.list.value.lockNotice(PospDocStep.PAN))
        vm.onPanAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertTrue("remove PAN" in repository.calls)
    }

    @Test fun `when the server doesn't tell, uploaded documents are not removed`() = flowTest { vm ->
        repository.saved = failed; repository.statuses = PospResult.Success(allSent.take(2))
        vm.loadStatuses(); runCurrent(); repository.calls.clear()
        vm.onListAction(PospDocsAction.OnStepClick(PospDocStep.SELF_PHOTO)); runCurrent()
        vm.onPhotoAction(PospDocsAction.OnRemoveDocClick); runCurrent()
        assertEquals(emptyList<String>(), repository.calls)
        assertFalse(vm.list.value.isViewOnly(PospDocStep.PAN))
        submitted(vm); repository.saved = failed; vm.loadStatuses(); runCurrent()
        assertEquals("a failed reload keeps the known answer", PospDocsLock.IN_REVIEW, vm.list.value.lock)
    }

    @Test fun `the final submit locks at once, even when the server still gives the old answer`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved()); repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent()
        vm.loadFinal(); runCurrent()
        vm.onFinalAction(PospDocsAction.OnConsentChange(true)); vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        vm.onFinalAction(PospDocsAction.OnOtpChange("1111")); runCurrent()
        assertEquals(PospFinalPhase.DONE, vm.finalSubmit.value.phase)
        vm.loadStatuses(); runCurrent()
        assertTrue(vm.list.value.isWaitingForReview)
    }

    @Test fun `back leads to the list before the submit, and Home after it like Done`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved()); repository.statuses = PospResult.Success(allSent)
        vm.loadStatuses(); runCurrent()
        vm.loadFinal(); runCurrent()
        vm.onFinalAction(PospDocsAction.OnBackClick); runCurrent()
        assertEquals(PospDocsEvent.OpenList, events.last())
        vm.onFinalAction(PospDocsAction.OnConsentChange(true)); vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        vm.onFinalAction(PospDocsAction.OnOtpChange("1111")); runCurrent()
        assertEquals(PospFinalPhase.DONE, vm.finalSubmit.value.phase)
        listOf(PospDocsAction.OnBackClick, PospDocsAction.OnPrimaryClick).forEach { action ->
            events.clear(); vm.onFinalAction(action); runCurrent()
            assertEquals(listOf<PospDocsEvent>(PospDocsEvent.Close), events)
        }
    }

    @Test fun `a young user is told at once that a child can't be the nominee`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved(nominee = false, dob = "01/02/2004")); vm.loadStatuses(); runCurrent()
        vm.onNomineeAction(PospDocsAction.OnNomineeRelationSelected(PospNomineeRelation.SON))
        assertEquals(setOf(PospField.NOMINEE_RELATION), vm.nominee.value.errors.keys)
        vm.onNomineeAction(PospDocsAction.OnNomineeRelationSelected(PospNomineeRelation.SPOUSE))
        assertTrue(vm.nominee.value.errors.isEmpty())
    }

    @Test fun `the nominee's age is checked with the saved birth date`() = flowTest { vm ->
        repository.saved = PospResult.Success(saved(nominee = false, dob = "01/02/1970")); vm.loadStatuses(); runCurrent()
        fillNominee(vm); vm.onNomineeAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(setOf(PospField.NOMINEE_DOB), vm.nominee.value.errors.keys)
    }

    private fun panTo(vm: PospDocsViewModel) = vm.onPanAction(PospDocsAction.OnPrimaryClick)
    private fun bankTo(vm: PospDocsViewModel) = vm.onBankAction(PospDocsAction.OnPrimaryClick)

    @Test fun `pan is read, checked, verified and uploaded in the website's order`() = flowTest { vm ->
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        // One tap reads the number and checks it; the verified details then wait for Continue
        assertEquals(listOf("readPan", "checkPan ABCPX1234Z", "verifyPan ABCPX1234Z"), repository.calls)
        val shown = vm.pan.value
        assertEquals(PospVerifyStage.VERIFIED, shown.stage); assertFalse(shown.isLoading)
        assertEquals(listOf("ABCPX1234Z", "PAN NAME", "01/02/1990"), listOf(shown.pan, shown.name, shown.dob))
        panTo(vm); runCurrent()
        assertEquals(listOf("readPan", "checkPan ABCPX1234Z", "verifyPan ABCPX1234Z", "log PAN Yes", "upload PAN"), repository.calls)
        val sent = repository.lastUpload as PospDocumentUpload.Pan
        assertEquals(listOf("ABCPX1234Z", "PAN NAME", "01/02/1990", "FATHER", "M"), listOf(sent.pan, sent.name, sent.dob, sent.fatherName, sent.gender))
        assertEquals(PospPanState(), vm.pan.value)
        assertEquals(PospDocStatus.VERIFIED, vm.list.value.items.first { it.step == PospDocStep.PAN }.status)
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.ADDRESS), events.last())
    }

    @Test fun `pan with a missing dob waits for the user, and the api name stays locked`() = flowTest { vm ->
        // Name came from the check but the date of birth did not, so the user must confirm before it finishes.
        repository.panDetails = PospResult.Success(PospPanDetails("PAN NAME", "", "M", "", ""))
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        assertEquals(PospVerifyStage.VERIFIED, vm.pan.value.stage)
        assertTrue(vm.pan.value.isNameFromApi); assertEquals("PAN NAME", vm.pan.value.name)
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NAME, "x"))
        assertEquals("A verified name can't be edited", "PAN NAME", vm.pan.value.name)
        assertTrue("Nothing uploads until the user completes it", repository.calls.none { it.startsWith("upload") })
        vm.onPanAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, "01/02/1990"))
        panTo(vm); runCurrent()
        assertEquals("upload PAN", repository.calls.last())
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.ADDRESS), events.last())
    }

    @Test fun `a registered pan is a hard stop, an unverified one opens manual entry`() = flowTest { vm ->
        // Already registered to someone else: a hard stop, no manual override. The number stays, to correct.
        repository.panAvailable = PospResult.Rejected(PospRejection.PAN_ALREADY_REGISTERED)
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        assertEquals(listOf("readPan", "checkPan ABCPX1234Z"), repository.calls)
        assertEquals("ABCPX1234Z", vm.pan.value.pan); assertFalse(vm.pan.value.isLoading)
        assertEquals("shown under the PAN", duplicatePanError, vm.pan.value.errors)
        assertNull("and only there", vm.pan.value.notice)
        assertFalse(vm.pan.value.showManualEntry)
        // Verification couldn't confirm it (service down / not matched): offer manual entry, don't block.
        repository.panAvailable = PospResult.Success(Unit)
        repository.panDetails = PospResult.Rejected(PospRejection.NOT_VERIFIED)
        panTo(vm); runCurrent()
        assertEquals(PospDocsMessages.PAN_NOT_VERIFIED, vm.pan.value.notice)
        assertTrue(vm.pan.value.showManualEntry)
        assertEquals(PospVerifyStage.READ, vm.pan.value.stage)
        assertTrue("nothing is uploaded until the user submits manually", repository.calls.none { it.startsWith("log") })
    }

    @Test fun `a pan the server can't read opens manual entry on the spot`() = flowTest { vm ->
        repository.panCard = failed            // the server couldn't get the PAN from the image
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        assertTrue("the manual sheet opens straight away", vm.pan.value.showManualEntry)
        assertNotNull("and the reason shows on the card", vm.pan.value.notice)
        assertTrue("nothing uploads yet", repository.calls.none { it.startsWith("log") })
    }

    @Test fun `a manual pan is still pending, not invalid, after the list reloads`() = flowTest { vm ->
        repository.statuses = PospResult.Success(listOf(record("PAN", "NA")))
        vm.loadStatuses(); runCurrent()
        assertEquals(PospDocStatus.VERIFICATION_PENDING, vm.list.value.items.first { it.step == PospDocStep.PAN }.status)
    }

    @Test fun `a pan verified after a failed manual upload is logged as verified`() = flowTest { vm ->
        val verifies = repository.panDetails
        repository.panDetails = PospResult.Rejected(PospRejection.NOT_VERIFIED)
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX1234Z"))
        panTo(vm); runCurrent()
        vm.onPanAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, "01/02/1990"))
        repository.upload = failed
        vm.onPanAction(PospDocsAction.OnManualPanSubmit); runCurrent()
        assertTrue("log PAN NA" in repository.calls)

        vm.onPanAction(PospDocsAction.OnDismissPanFailure)
        repository.panDetails = verifies; repository.upload = PospResult.Success(Unit)
        panTo(vm); runCurrent()
        if (vm.pan.value.stage == PospVerifyStage.VERIFIED) { panTo(vm); runCurrent() }
        assertTrue("${repository.calls}", "log PAN Yes" in repository.calls)
    }

    @Test fun `manual pan submit uploads as pending and advances`() = flowTest { vm ->
        repository.panCard = PospResult.Rejected(PospRejection.NOT_READABLE)
        repository.panDetails = PospResult.Rejected(PospRejection.NOT_VERIFIED)   // auto verify fails
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()                          // unreadable -> manual sheet
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX1234Z"))
        assertTrue(vm.pan.value.showManualEntry)
        vm.onPanAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, "01/02/1990"))
        vm.onPanAction(PospDocsAction.OnManualPanSubmit); runCurrent()
        assertEquals("log PAN NA", repository.calls.first { it.startsWith("log") })   // left for the back office
        assertEquals("upload PAN", repository.calls.last())
        assertEquals(PospDocStatus.VERIFICATION_PENDING, vm.list.value.items.first { it.step == PospDocStep.PAN }.status)
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.ADDRESS), events.last())    // advances like a clean verify
        assertEquals(PospPanState(), vm.pan.value)                                  // sheet closed, step reset
    }

    /** A wrong image, then the details typed in the sheet that opens. */
    private fun TestScope.typeManualPan(vm: PospDocsViewModel, pan: String = "ABCPX1234Z", dob: String = "03/04/1991") {
        repository.panCard = PospResult.Rejected(PospRejection.NOT_READABLE)
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        repository.calls.clear()
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, pan))
        vm.onPanAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, dob))
    }
    private fun TestScope.submitManualPan(vm: PospDocsViewModel) { vm.onPanAction(PospDocsAction.OnManualPanSubmit); runCurrent() }
    private fun panStatus(vm: PospDocsViewModel) = vm.list.value.items.first { it.step == PospDocStep.PAN }.status

    @Test fun `a wrong image opens the manual sheet with nothing sent`() = flowTest { vm ->
        repository.panCard = PospResult.Rejected(PospRejection.NOT_READABLE)
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        assertTrue(vm.pan.value.showManualEntry)
        assertEquals(PospDocsMessages.PAN_NOT_READ.title, vm.pan.value.manualTitle)
        assertEquals("p", vm.pan.value.fileUri)
        assertEquals("readPan", repository.calls.last())
    }

    @Test fun `a misread number opens the manual sheet to be corrected`() = flowTest { vm ->
        repository.panCard = PospResult.Success(PospPanCard("ABC0X1234Z", "", "", ""))
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        assertTrue(vm.pan.value.showManualEntry)
        assertEquals("ABC0X1234Z", vm.pan.value.pan)
        assertNotNull(vm.pan.value.errors[PospField.PAN_NUMBER])
    }

    @Test fun `a manual pan that passes the checks is verified`() = flowTest { vm ->
        typeManualPan(vm); submitManualPan(vm)
        assertEquals(listOf("checkPan ABCPX1234Z", "verifyPan ABCPX1234Z", "log PAN Yes", "upload PAN"), repository.calls)
        val sent = repository.lastUpload as PospDocumentUpload.Pan
        assertEquals("the PAN's own details win over the typed ones", listOf("PAN NAME", "01/02/1990", "M"), listOf(sent.name, sent.dob, sent.gender))
        assertEquals(PospDocStatus.VERIFIED, panStatus(vm))
        assertEquals(PospPanState(), vm.pan.value)
    }

    @Test fun `a manual pan of another account is never saved`() = flowTest { vm ->
        repository.panAvailable = PospResult.Rejected(PospRejection.PAN_ALREADY_REGISTERED)
        typeManualPan(vm); submitManualPan(vm)
        assertEquals(listOf("checkPan ABCPX1234Z"), repository.calls)
        val state = vm.pan.value
        assertTrue("still in the sheet, as typed", state.showManualEntry); assertFalse(state.isLoading)
        assertEquals(listOf("ABCPX1234Z", "03/04/1991"), listOf(state.pan, state.dob))
        assertEquals(duplicatePanError, state.errors)
        vm.onPanAction(PospDocsAction.OnDismissPanFailure)
        assertEquals("closing the sheet doesn't hide the reason", duplicatePanError, vm.pan.value.errors)
    }

    @Test fun `correcting a registered pan clears the message and can be submitted`() = flowTest { vm ->
        repository.panAvailable = PospResult.Rejected(PospRejection.PAN_ALREADY_REGISTERED)
        typeManualPan(vm); submitManualPan(vm)
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX1234Y"))
        assertTrue(vm.pan.value.errors.isEmpty())
        repository.panAvailable = PospResult.Success(Unit)
        submitManualPan(vm)
        assertEquals(PospDocStatus.VERIFIED, panStatus(vm))
    }

    private val duplicatePanError = mapOf(PospField.PAN_NUMBER to PospDocsMessages.PAN_ALREADY_REGISTERED)

    @Test fun `a manual pan is not saved until the duplicate check answers`() = flowTest { vm ->
        repository.panAvailable = failed
        typeManualPan(vm); submitManualPan(vm)
        assertEquals(listOf("checkPan ABCPX1234Z"), repository.calls)
        assertNotNull(vm.pan.value.manualNotice)
        assertTrue(vm.pan.value.showManualEntry); assertFalse(vm.pan.value.isLoading)
        repository.panAvailable = PospResult.Success(Unit)
        submitManualPan(vm)
        assertEquals(PospDocStatus.VERIFIED, panStatus(vm))
    }

    @Test fun `a failed manual upload keeps the sheet and what was typed`() = flowTest { vm ->
        repository.upload = failed
        typeManualPan(vm); submitManualPan(vm)
        val state = vm.pan.value
        assertTrue(state.showManualEntry); assertNotNull(state.manualNotice)
        assertEquals(listOf("ABCPX1234Z", "03/04/1991"), listOf(state.pan, state.dob))
        repository.upload = PospResult.Success(Unit)
        submitManualPan(vm)
        assertEquals("the log is not repeated", 1, repository.calls.count { it.startsWith("log") })
        assertEquals(PospDocStatus.VERIFIED, panStatus(vm))
    }

    @Test fun `a wrong manual pan or a minor is refused on the phone`() = flowTest { vm ->
        typeManualPan(vm, pan = "ABCCX1234Z", dob = "01/01/2020"); submitManualPan(vm)
        assertEquals(setOf(PospField.PAN_NUMBER, PospField.PAN_DOB), vm.pan.value.errors.keys)
        assertTrue(repository.calls.isEmpty())
    }

    @Test fun `a minor by the pan's own date is refused`() = flowTest { vm ->
        repository.panDetails = PospResult.Success(PospPanDetails("PAN NAME", "01/01/2020", "M", "", ""))
        typeManualPan(vm); submitManualPan(vm)
        assertEquals(setOf(PospField.PAN_DOB), vm.pan.value.errors.keys)
        assertTrue(repository.calls.none { it.startsWith("log") })
    }

    @Test fun `an unreadable pan card can be typed, and editing needs a new check`() = flowTest { vm ->
        repository.panCard = PospResult.Rejected(PospRejection.NOT_READABLE)
        repository.panDetails = PospResult.Success(PospPanDetails("", "", "", "", ""))
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        assertEquals(PospDocsMessages.PAN_NOT_READ, vm.pan.value.notice); repository.calls.clear()
        vm.onPanAction(PospDocsAction.OnDismissPanFailure)   // closes the sheet to type on the screen itself
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCCX1234Z")); panTo(vm); runCurrent()
        assertNotNull("A company PAN is refused on the phone", vm.pan.value.errors[PospField.PAN_NUMBER])
        assertTrue(repository.calls.isEmpty())
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX1234Z")); panTo(vm); runCurrent()
        panTo(vm); runCurrent()
        assertEquals(setOf(PospField.PAN_NAME, PospField.PAN_DOB), vm.pan.value.errors.keys)
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NAME, "Typed")); vm.onPanAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, "01/02/1990"))
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX1234Y"))
        assertEquals(PospVerifyStage.READ, vm.pan.value.stage); assertEquals("", vm.pan.value.name)
        assertTrue(repository.calls.none { it.startsWith("upload") })
    }

    @Test fun `a dob typed next to a manually entered pan survives verify`() = flowTest { vm ->
        repository.panCard = PospResult.Rejected(PospRejection.NOT_READABLE)          // OCR can't read it
        repository.panDetails = PospResult.Success(PospPanDetails("PAN NAME", "", "M", "", ""))  // check returns no dob
        vm.onPanFilePicked("p"); panTo(vm); runCurrent()
        vm.onPanAction(PospDocsAction.OnDismissPanFailure)
        vm.onPanAction(PospDocsAction.OnTextChange(PospField.PAN_NUMBER, "ABCPX1234Z"))
        vm.onPanAction(PospDocsAction.OnDateSelected(PospField.PAN_DOB, "01/02/1990"))  // typed next to the PAN
        panTo(vm); runCurrent()
        assertEquals("01/02/1990", vm.pan.value.dob)                                   // kept, not wiped by verify
        assertFalse(vm.pan.value.isDobFromApi)
        assertEquals(PospVerifyStage.VERIFIED, vm.pan.value.stage)                     // user-typed date still gets a confirm step
    }

    @Test fun `bank is read, looked up, verified and uploaded`() = flowTest { vm ->
        vm.onChequePicked("c"); bankTo(vm); runCurrent()
        // A known bank with a verified account has nothing left to confirm, so it finishes in one go.
        bankTo(vm); runCurrent()
        assertEquals(listOf("readCheque", "findBank ABCD0123456", "verifyAccount 1234567890 ABCD0123456", "log POSP_ACC_DOC Yes", "upload POSP_ACC_DOC"), repository.calls)
        val sent = repository.lastUpload as PospDocumentUpload.CancelledCheque
        assertEquals("ACCOUNT NAME", sent.nameInBank); assertEquals(PospBankBranch("Test Bank", "Main Branch", "400"), sent.bank)
        assertEquals(PospDocStatus.VERIFIED, vm.list.value.items.first { it.step == PospDocStep.BANK }.status)
    }

    @Test fun `a cheque that was read reminds to check the account, also after coming back`() = flowTest { vm ->
        vm.onChequePicked("c"); bankTo(vm); runCurrent()
        assertEquals(PospDocsMessages.CHEQUE_READ, vm.bank.value.notice); assertEquals(PospVerifyStage.READ, vm.bank.value.stage)
        vm.onBankAction(PospDocsAction.OnBackClick); runCurrent()
        reopen(vm, PospDocStep.BANK, emptyList())
        assertEquals("1234567890", vm.bank.value.accountNumber); assertEquals(PospDocsMessages.CHEQUE_READ, vm.bank.value.notice)
        repository.account = PospResult.Rejected(PospRejection.NOT_VERIFIED)
        bankTo(vm); runCurrent()
        assertEquals(PospDocsMessages.ACCOUNT_NOT_VERIFIED, vm.bank.value.notice)
    }

    @Test fun `an unknown bank is typed, an unverified account goes no further`() = flowTest { vm ->
        repository.cheque = PospResult.Success(PospCheque("1234567890", ""))
        repository.bank = PospResult.Rejected(PospRejection.BANK_NOT_FOUND)
        vm.onChequePicked("c"); bankTo(vm); runCurrent()
        assertEquals(PospDocsMessages.CHEQUE_NOT_READ, vm.bank.value.notice)
        bankTo(vm); runCurrent()
        assertEquals(setOf(PospField.IFSC), vm.bank.value.errors.keys)
        vm.onBankAction(PospDocsAction.OnTextChange(PospField.IFSC, "ABCD0123456"))
        repository.account = PospResult.Rejected(PospRejection.NOT_VERIFIED)
        bankTo(vm); runCurrent()
        assertEquals(PospDocsMessages.ACCOUNT_NOT_VERIFIED, vm.bank.value.notice); assertEquals(PospVerifyStage.READ, vm.bank.value.stage)
        repository.account = PospResult.Success("N")
        bankTo(vm); runCurrent(); bankTo(vm); runCurrent()
        assertEquals(setOf(PospField.BANK_NAME, PospField.BANK_BRANCH), vm.bank.value.errors.keys)
        vm.onBankAction(PospDocsAction.OnTextChange(PospField.BANK_NAME, "My Bank ")); vm.onBankAction(PospDocsAction.OnTextChange(PospField.BANK_BRANCH, "City"))
        bankTo(vm); runCurrent()
        assertEquals(PospBankBranch("My Bank", "City", ""), (repository.lastUpload as PospDocumentUpload.CancelledCheque).bank)
    }

    @Test fun `no internet during the lookup is not an unknown bank`() = flowTest { vm ->
        repository.bank = failed
        vm.onChequePicked("c"); bankTo(vm); runCurrent(); bankTo(vm); runCurrent()
        assertTrue(repository.calls.none { it.startsWith("verifyAccount") }); assertNotNull(vm.bank.value.notice)
    }

    @Test fun `list reloads by itself after no internet, not after a server error`() = flowTest { vm ->
        repository.statuses = PospResult.Failed(ErrorMessages.of(ErrorKind.SERVER_UNAVAILABLE))
        vm.loadStatuses(); runCurrent(); online.value = false; runCurrent(); online.value = true; runCurrent()
        assertEquals(1, repository.calls.count { it == "statuses" }); assertNotNull(vm.list.value.errorMessage)
        repository.statuses = PospResult.Failed(ErrorMessages.of(ErrorKind.NO_INTERNET))
        vm.loadStatuses(); runCurrent(); online.value = false; runCurrent()
        repository.statuses = PospResult.Success(emptyList())
        online.value = true; runCurrent()
        assertEquals(3, repository.calls.count { it == "statuses" }); assertNull(vm.list.value.errorMessage)
    }

    @Test fun `without a saved email the code comes first, then the step`() = flowTest(email = "") { vm ->
        vm.onListAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf<PospDocsEvent>(PospDocsEvent.OpenEmail), events)
        vm.onEmailAction(PospDocsAction.OnTextChange(PospField.EMAIL, "bad")); vm.onEmailAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(repository.calls.isEmpty())
        vm.onEmailAction(PospDocsAction.OnTextChange(PospField.EMAIL, "n@b.com")); vm.onEmailAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(59, vm.email.value.resendSeconds)
        vm.onEmailAction(PospDocsAction.OnResendOtpClick); runCurrent()
        repository.otp = PospResult.Rejected(PospRejection.OTP_INCORRECT)
        vm.onEmailAction(PospDocsAction.OnOtpChange("1111")); runCurrent()
        assertNotNull(vm.email.value.otpError)
        repository.otp = PospResult.Success(Unit); repository.emailSave = failed
        vm.onEmailAction(PospDocsAction.OnOtpChange("2222")); runCurrent()
        assertTrue(vm.email.value.isVerified); assertEquals("", data.getUserEmail())
        repository.emailSave = PospResult.Success(Unit)
        vm.onEmailAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(listOf("sendOtp n@b.com", "verifyOtp 1111", "verifyOtp 2222", "saveEmail n@b.com", "saveEmail n@b.com"), repository.calls)
        assertEquals("n@b.com", data.getUserEmail())
        assertEquals(PospDocsEvent.OpenStep(PospDocStep.SELF_PHOTO), events.last())
    }

    @Test fun `final submit needs consent, then OTP, then reaches done`() = flowTest { vm ->
        vm.loadFinal(); runCurrent()
        assertEquals("Already started: straight to the agreement", listOf("training"), repository.calls)
        repository.calls.clear()
        // No consent: the primary button does nothing
        vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertTrue(repository.calls.isEmpty())
        assertEquals(PospFinalPhase.TERMS, vm.finalSubmit.value.phase)
        // Consent ticked: sends the OTP and moves to the OTP phase
        vm.onFinalAction(PospDocsAction.OnConsentChange(true)); runCurrent()
        vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospFinalPhase.OTP, vm.finalSubmit.value.phase)
        assertEquals(59, vm.finalSubmit.value.resendSeconds)
        // A wrong code shows an error and stays on OTP
        repository.finalVerify = PospResult.Rejected(PospRejection.OTP_INCORRECT)
        vm.onFinalAction(PospDocsAction.OnOtpChange("1111")); runCurrent()
        assertNotNull(vm.finalSubmit.value.otpError)
        assertEquals(PospFinalPhase.OTP, vm.finalSubmit.value.phase)
        // The right code verifies, submits, and reaches done
        repository.finalVerify = PospResult.Success(Unit)
        vm.onFinalAction(PospDocsAction.OnOtpChange("2222")); runCurrent()
        assertEquals(PospFinalPhase.DONE, vm.finalSubmit.value.phase)
        assertEquals(listOf("sendFinalOtp a@b.com", "verifyFinalOtp 1111", "verifyFinalOtp 2222", "submitRegistration 2222"), repository.calls)
    }

    @Test fun `training starts only on the user's tap, and before the agreement`() = flowTest { vm ->
        repository.training = PospResult.Success(PospTraining())
        vm.loadFinal(); runCurrent()
        assertEquals(PospFinalPhase.TRAINING, vm.finalSubmit.value.phase); assertEquals(listOf("training"), repository.calls)
        repository.trainingStart = PospResult.Rejected(PospRejection.TRAINING_NOT_STARTED)
        vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospFinalPhase.TRAINING, vm.finalSubmit.value.phase); assertNotNull(vm.finalSubmit.value.notice)
        repository.trainingStart = PospResult.Success(Unit); repository.calls.clear()
        vm.onFinalAction(PospDocsAction.OnPrimaryClick); vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals("A double tap starts it once", listOf("startTraining"), repository.calls)
        assertEquals(PospFinalPhase.TERMS, vm.finalSubmit.value.phase); assertEquals(null, vm.finalSubmit.value.notice)
        vm.loadFinal(); runCurrent()
        assertEquals("Turning the phone asks nothing again", listOf("startTraining"), repository.calls)
    }

    @Test fun `an unknown training status blocks the agreement until a retry works`() = flowTest { vm ->
        repository.training = failed
        vm.loadFinal(); runCurrent()
        assertEquals(PospFinalPhase.CHECKING, vm.finalSubmit.value.phase); assertNotNull(vm.finalSubmit.value.notice)
        repository.training = PospResult.Success(PospTraining(isStarted = true))
        vm.onFinalAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospFinalPhase.TERMS, vm.finalSubmit.value.phase); assertFalse("startTraining" in repository.calls)
    }

    @Test fun `KYC done sends the agreement event, not close`() = flowTest { vm ->
        repository.kyc = PospResult.Success(PospKycStatus.DONE)
        vm.loadKyc(); runCurrent()
        vm.onUploadedAction(PospDocsAction.OnPrimaryClick); runCurrent()
        assertEquals(PospDocsEvent.OpenFinalSubmit, events.last())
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
    var remove: PospResult<Unit> = PospResult.Success(Unit)

    var kyc: PospResult<PospKycStatus> = PospResult.Success(PospKycStatus.NOT_DONE)
    var kycLog: PospResult<Unit> = PospResult.Success(Unit)

    var training: PospResult<PospTraining> = PospResult.Success(PospTraining(isStarted = true))
    var trainingStart: PospResult<Unit> = PospResult.Success(Unit)
    override suspend fun getTraining() = training.also { calls += "training" }
    override suspend fun startTraining() = trainingStart.also { calls += "startTraining" }
    override suspend fun getKycStatus() = kyc.also { calls += "kyc" }
    override suspend fun logKycStarted() = kycLog.also { calls += "logKyc" }
    var finalOtp: PospResult<Unit> = PospResult.Success(Unit)
    var finalVerify: PospResult<Unit> = PospResult.Success(Unit)
    var finalSubmit: PospResult<Unit> = PospResult.Success(Unit)
    override suspend fun sendFinalOtp(email: String) = finalOtp.also { calls += "sendFinalOtp $email" }
    override suspend fun verifyFinalOtp(otp: String, email: String) = finalVerify.also { calls += "verifyFinalOtp $otp" }
    override suspend fun submitRegistration(otp: String) = finalSubmit.also { calls += "submitRegistration $otp" }
    override suspend fun getSavedDetails() = saved.also { calls += "details" }
    override suspend fun removeDocument(docType: PospDocType) = remove.also { calls += "remove $docType" }
    override suspend fun getDocumentStatuses() = statuses.also { calls += "statuses" }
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
}
