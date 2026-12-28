package com.policyboss.policybosspro.feature.pospDocs.viewmodel

import com.policyboss.policybosspro.core.repository.posp.PospDocSteps
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ConnectivityObserver
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.repository.posp.PospDocStepsLoader
import com.policyboss.policybosspro.core.repository.posp.PospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.PospFileReader
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospBankBranch
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocType
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentUpload
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospOnboardingMapper
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospFile
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospPanCard
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospPanDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedBank
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedNominee
import com.policyboss.policybosspro.feature.pospDocs.model.PospQualification
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospVerifiedByApi
import com.policyboss.policybosspro.feature.pospDocs.model.PospBankState
import com.policyboss.policybosspro.feature.pospDocs.util.PospAddressSplitter
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospProfileDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospCity
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospAddressDetails
import com.policyboss.policybosspro.feature.pospDocs.model.PospOtherDetailsState
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeRelation
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeState
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListItem
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocListState
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsAction
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsEvent
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospDocs.model.PospEducationState
import com.policyboss.policybosspro.feature.pospDocs.model.PospEmailState
import com.policyboss.policybosspro.feature.pospDocs.model.PospField
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycPage
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycState
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalPhase
import com.policyboss.policybosspro.feature.pospDocs.model.PospFinalState
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospDocs.model.PospPanState
import com.policyboss.policybosspro.feature.pospDocs.model.PospSelfPhotoState
import com.policyboss.policybosspro.feature.pospDocs.model.PospVerifyStage
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import com.policyboss.policybosspro.feature.register.util.RegisterValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** One instance for the whole POSP documents flow, so going back and forth keeps what was entered. */
@HiltViewModel
class PospDocsViewModel @Inject constructor(
    private val repository: PospDocumentsRepository,
    private val files: PospFileReader,
    private val appDataManager: AppDataManager,
    private val connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val _list = MutableStateFlow(PospDocListState(isLoading = true))
    val list = _list.asStateFlow()

    private val _email = MutableStateFlow(PospEmailState())
    val email = _email.asStateFlow()

    private val _photo = MutableStateFlow(PospSelfPhotoState())
    val photo = _photo.asStateFlow()

    private val _education = MutableStateFlow(PospEducationState())
    val education = _education.asStateFlow()

    private val _pan = MutableStateFlow(PospPanState())
    val pan = _pan.asStateFlow()

    private val _bank = MutableStateFlow(PospBankState())
    val bank = _bank.asStateFlow()

    private val _address = MutableStateFlow(PospAddressState())
    val address = _address.asStateFlow()

    private val _nominee = MutableStateFlow(PospNomineeState())
    val nominee = _nominee.asStateFlow()

    // PARTNERPOS users are not asked about GST; when the server doesn't say who is one, everyone is asked
    private val _other = MutableStateFlow(PospOtherDetailsState())
    val other = _other.asStateFlow()

    private val _kyc = MutableStateFlow(PospKycState())
    val kyc = _kyc.asStateFlow()
    private var kycJob: Job? = null

    private val _finalSubmit = MutableStateFlow(PospFinalState())
    val finalSubmit = _finalSubmit.asStateFlow()
    private var finalResendTimerJob: Job? = null

    private val _events = Channel<PospDocsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val stepsLoader = PospDocStepsLoader(repository, appDataManager)
    private var loadJob: Job? = null

    /** Goes up with every reload and upload, so the screens never show a replaced document from the cache. */
    private var docVersion = System.currentTimeMillis()

    /** False until the server has told which steps are done. */
    private var hasStatuses = false
    private var saved: PospSavedDetails? = null
    private var listErrorKind: ErrorKind? = null

    // Sent in this session: newer than [saved], which the server may still answer from its cache
    private var sentQualification: PospQualification? = null
    private var sentPan: String? = null
    private var sentBank: PospSavedBank? = null
    private var sentAddress: PospAddressDetails? = null
    private var sentNominee: PospSavedNominee? = null

    /** The final submit just went through; the saved details may still say otherwise. */
    private var isSubmittedNow = false

    /** The one submit in progress; going back cancels it. */
    private var submitJob: Job? = null
    private var resendTimerJob: Job? = null

    /** The file whose log entry is saved but whose upload isn't yet: a retry repeats only the upload. */
    private var loggedFileKey: String? = null
    private var stepAfterEmail: PospDocStep? = null

    // Not shown on screen, but sent with the document
    private var panCard: PospPanCard? = null
    private var panDetails: PospPanDetails? = null
    private var accountHolder = ""
    private var micr = ""

    /** From the PAN step; blank after a restart, and then the nominee's age is not compared. */
    private var userDob = ""
    private var pincodeJob: Job? = null
    private var pincodeCities: List<PospCity> = emptyList()

    /** GST number + certificate that is already uploaded, so a retry of the final save skips it. */
    private var uploadedGst: String? = null

    init {
        // Also when Android restores the app on a later step, where the list never opens
        loadStatuses()
        viewModelScope.launch {
            connectivityObserver.isConnected.distinctUntilChanged().collect { isConnected ->
                // Network failures repeat by themselves; server failures wait for "Try again"
                if (isConnected && listErrorKind in NETWORK_ERRORS) loadStatuses()
            }
        }
    }

    // ---- list --------------------------------------------------------------------------------

    /** Called every time the list opens, because the server decides each status. */
    fun loadStatuses() {
        if (loadJob?.isActive == true) return
        listErrorKind = null
        _list.update { it.copy(isLoading = true, errorMessage = null) }
        loadJob = viewModelScope.launch {
            val result = stepsLoader.load()
            listErrorKind = (result as? PospResult.Failed)?.error?.kind
            if (result is PospResult.Success) {
                hasStatuses = true
                saved = result.data.saved
                saved?.let { details ->
                    if (userDob.isEmpty()) userDob = details.userDob
                    _other.update { it.copy(isGstAsked = !details.isPartnerPos) }
                }
            }
            val version = ++docVersion
            _list.update { state ->
                if (result is PospResult.Success) state.copy(isLoading = false, items = result.data.items.map { it.withFreshPreview(version) })
                    .withLock(result.data)
                else state.copy(isLoading = false, errorMessage = PospDocsMessages.notice(result).message)
            }
        }
    }

    private fun PospDocListState.withLock(steps: PospDocSteps): PospDocListState {
        // Turned down since: from here on the server's own answer counts
        if (items.any { it.status == PospDocStatus.REJECTED } || steps.isKycRejected) isSubmittedNow = false
        // A failed check doesn't undo what the server said before
        val known = if (steps.lock == PospDocsLock.UNKNOWN && lock != PospDocsLock.NONE) lock else steps.lock
        return copy(
            lock = when {
                known !in NOT_KNOWN_AS_SUBMITTED -> known
                isSubmittedNow -> PospDocsLock.IN_REVIEW
                // The KYC has to be done again, so its documents can still change
                steps.isKycRejected -> if (known == PospDocsLock.KYC_DONE) PospDocsLock.NONE else known
                _kyc.value.status == PospKycStatus.DONE -> PospDocsLock.KYC_DONE
                else -> known
            },
            needsSubmitAgain = !isSubmittedNow && (steps.isKycRejected || steps.saved?.isDocumentRejected ?: needsSubmitAgain),
        )
    }

    fun onListAction(action: PospDocsAction) {
        when (action) {
            PospDocsAction.OnBackClick -> send(PospDocsEvent.Close)
            PospDocsAction.OnRetryClick -> loadStatuses()
            PospDocsAction.OnPrimaryClick -> when {
                _list.value.lock == PospDocsLock.RECORD_MISSING -> loadStatuses()
                _list.value.isWaitingForReview -> send(PospDocsEvent.Close)
                _list.value.isAllSubmitted -> send(PospDocsEvent.OpenUploaded)
                else -> _list.value.nextStep?.let(::openStep)
            }
            is PospDocsAction.OnStepClick -> openStep(action.step)
            else -> Unit
        }
    }

    private fun openStep(step: PospDocStep) {
        _list.update { it.copy(notice = null) }
        when {
            // Nothing to look at, and nothing may be added
            _list.value.lock == PospDocsLock.RECORD_MISSING && _list.value.items.none { it.step == step && it.docUrl.isNotBlank() } ->
                PospDocsLock.RECORD_MISSING.notice?.let { send(PospDocsEvent.ShowMessage(it.title)) }
            // Only looked at: nothing has to be filled in first
            isViewOnly(step) -> {
                prepare(step)
                send(PospDocsEvent.OpenStep(step))
            }
            // Both are saved together, so the nominee has to be filled in first
            step == PospDocStep.OTHER_DETAILS && !isNomineeReady() -> {
                send(PospDocsEvent.ShowMessage(PospDocsMessages.NOMINEE_FIRST))
                openStep(PospDocStep.NOMINEE)
            }
            else -> viewModelScope.launch {
                prepare(step)
                // Registration saves the email, so almost nobody sees the email screen
                if (appDataManager.getUserEmail().isBlank()) {
                    stepAfterEmail = step
                    _email.update { it.copy(mobile = appDataManager.getUserMobile()) }
                    _events.send(PospDocsEvent.OpenEmail)
                } else {
                    _events.send(PospDocsEvent.OpenStep(step))
                }
            }
        }
    }

    /** Shows why a rejected document must be sent again, and fills in what the server already has. */
    private fun prepare(step: PospDocStep) {
        val item = _list.value.items.first { it.step == step }
        val notice = item.takeIf { it.status == PospDocStatus.REJECTED }?.let { PospDocsMessages.sendAgain(it.remark) }
        when (step) {
            PospDocStep.SELF_PHOTO -> _photo.update {
                if (isViewOnly(step)) it.photoUri?.let(files::deleteIfCameraPhoto)
                (if (isViewOnly(step)) PospSelfPhotoState() else it).copy(notice = notice, docUrl = item.docUrl, previewUrl = item.previewUrl)
            }
            PospDocStep.EDUCATION -> prepareEducation(item, notice)
            PospDocStep.PAN -> preparePan(item, notice)
            PospDocStep.ADDRESS -> prepareAddress(item, notice)
            PospDocStep.BANK -> prepareBank(item, notice)
            PospDocStep.NOMINEE -> prepareNominee()
            PospDocStep.OTHER_DETAILS -> _other.update { state ->
                val details = saved
                val next = (if (isViewOnly(step)) PospOtherDetailsState(isGstAsked = state.isGstAsked) else state)
                    .copy(notice = notice, docUrl = item.docUrl, previewUrl = item.previewUrl)
                // Only an untouched form is filled in
                if (details == null) next
                else if (!isViewOnly(step) && (state.maritalStatus != null || state.hasSalesExperience != null || state.isGstRegistered != null)) next
                else next.copy(
                    maritalStatus = details.maritalStatus,
                    hasSalesExperience = details.hasSalesExperience,
                    isGstRegistered = details.isGstRegistered,
                    gstNumber = details.gstNumber,
                )
            }
        }
    }

    /** Accepted or waiting for a person. Rejected and invalid ones stay open, to be sent again. */
    private val PospDocListItem.isSaved: Boolean
        get() = docUrl.isNotBlank() &&
            (status == PospDocStatus.VERIFIED || status == PospDocStatus.VERIFICATION_PENDING || isViewOnly(step))

    // A saved step shows what the server has; an unsent file picked earlier is dropped.

    private fun prepareEducation(item: PospDocListItem, notice: PospNotice?) {
        val qualification = sentQualification ?: saved?.qualification
        // The server has the file but not the qualification, and takes it only together with a file
        val isSaved = item.isSaved && (qualification != null || saved == null || isViewOnly(item.step))
        _education.update { old ->
            if (isSaved) old.fileUri?.let(files::deleteIfCameraPhoto)
            val base = if (isSaved || old.isSaved) PospEducationState() else old
            base.copy(
                qualification = if (isSaved) qualification else base.qualification,
                notice = notice, docUrl = item.docUrl, previewUrl = item.previewUrl, isSaved = isSaved,
            )
        }
    }

    private fun preparePan(item: PospDocListItem, notice: PospNotice?) = _pan.update { old ->
        if (item.isSaved) old.fileUri?.let(files::deleteIfCameraPhoto)
        val base = if (item.isSaved || old.isSaved) PospPanState() else old
        base.copy(
            pan = if (item.isSaved) sentPan ?: saved?.pan.orEmpty() else base.pan,
            stage = if (item.isSaved && item.status == PospDocStatus.VERIFIED) PospVerifyStage.VERIFIED else base.stage,
            notice = notice, docUrl = item.docUrl, previewUrl = item.previewUrl, isSaved = item.isSaved,
        )
    }

    private fun prepareAddress(item: PospDocListItem, notice: PospNotice?) {
        if (!item.isSaved) {
            _address.update { (if (it.isSaved) PospAddressState() else it).copy(notice = notice) }
            saved?.let { prefillAddress(it.line1, it.line2, it.line3, it.pincode) }
            return
        }
        pincodeJob?.cancel()
        _address.value.let { listOfNotNull(it.frontUri, it.backUri) }.forEach(files::deleteIfCameraPhoto)
        val sent = sentAddress
        val proof = sent?.proof ?: saved?.addressProof
        val hasBack = proof?.needsBackSide == true
        _address.value = PospAddressState(
            proof = proof,
            line1 = sent?.line1 ?: saved?.line1.orEmpty(),
            line2 = sent?.line2 ?: saved?.line2.orEmpty(),
            line3 = sent?.line3 ?: saved?.line3.orEmpty(),
            pincode = sent?.pincode ?: saved?.pincode.orEmpty(),
            city = sent?.city ?: saved?.city.orEmpty(),
            state = sent?.state ?: saved?.state.orEmpty(),
            notice = notice,
            docUrl = item.docUrl, previewUrl = item.previewUrl,
            // Another proof can follow a Voter ID, whose back then stays on the server
            backDocUrl = if (hasBack) item.backDocUrl else "",
            backPreviewUrl = if (hasBack) item.backPreviewUrl else "",
            isSaved = true,
        )
    }

    private fun prepareBank(item: PospDocListItem, notice: PospNotice?) = _bank.update { old ->
        if (item.isSaved) old.fileUri?.let(files::deleteIfCameraPhoto)
        val base = if (item.isSaved || old.isSaved) PospBankState() else old
        val bank = (sentBank ?: saved?.bank)?.takeIf { item.isSaved }
        // Left after the cheque was read: remind again that the account is not checked yet
        val isWaitingForCheck = !item.isSaved && base.stage == PospVerifyStage.READ &&
            base.accountNumber.isNotEmpty() && base.ifsc.isNotEmpty()
        base.copy(
            accountNumber = bank?.accountNumber ?: base.accountNumber,
            ifsc = bank?.ifsc ?: base.ifsc,
            bankName = bank?.bankName ?: base.bankName,
            branch = bank?.branch ?: base.branch,
            stage = if (item.isSaved && item.status == PospDocStatus.VERIFIED) PospVerifyStage.VERIFIED else base.stage,
            notice = notice ?: PospDocsMessages.CHEQUE_READ.takeIf { isWaitingForCheck },
            docUrl = item.docUrl, previewUrl = item.previewUrl, isSaved = item.isSaved,
        )
    }

    /** Only an untouched form is filled in, so edits stay while moving between the steps. */
    private fun prepareNominee() = _nominee.update { state ->
        val nominee = savedNominee
        if (nominee == null || (state.relation != null && !isViewOnly(PospDocStep.NOMINEE))) state
        else PospNomineeState(relation = nominee.relation, name = nominee.name, dob = nominee.dob, userDob = userDob)
    }

    private fun isViewOnly(step: PospDocStep) = _list.value.isViewOnly(step)

    /** True when [step] can only be viewed: then only leaving it and downloading go through. */
    private fun isBlocked(step: PospDocStep, action: PospDocsAction): Boolean {
        if (!isViewOnly(step) || action == PospDocsAction.OnBackClick || action == PospDocsAction.OnDownloadDocClick) return false
        if (action == PospDocsAction.OnPrimaryClick) send(PospDocsEvent.OpenList)
        return true
    }

    private fun isDone(step: PospDocStep) = _list.value.items.any { it.step == step && it.status.isDone }

    /** The step before, or the list when that one is already sent. */
    private fun openPrevious(step: PospDocStep) {
        val previous = PospDocStep.entries[step.ordinal - 1]
        if (!isDone(previous)) openStep(previous) else send(PospDocsEvent.OpenList)
    }

    /** Goes on to the next step that needs the user. A document sent again leads back to the list. */
    private fun finishStep(step: PospDocStep, status: PospDocStatus, notice: PospNotice? = null) {
        val wasRejected = _list.value.items.any { it.step == step && it.status == PospDocStatus.REJECTED }
        val version = ++docVersion
        _list.update { state ->
            state.copy(
                items = state.items.map {
                    if (it.step == step) it.copy(status = status, remark = null).withFreshPreview(version) else it
                },
                notice = notice,
            )
        }
        val list = _list.value
        val next = list.items.firstOrNull { it.step > step && !it.status.isSubmitted }?.step
        when {
            notice != null || !hasStatuses || wasRejected -> send(PospDocsEvent.OpenList)
            list.isWaitingForReview -> send(PospDocsEvent.OpenList)
            list.isAllSubmitted -> send(PospDocsEvent.OpenUploaded)
            next != null -> openStep(next)
            else -> send(PospDocsEvent.OpenList)
        }
    }

    // ---- manage an uploaded document (download / remove / re-upload) --------------------------

    /** Manage mode: the document on the server is unchanged, so move on without re-uploading it. */
    private fun proceedWithoutChange(step: PospDocStep) {
        val status = _list.value.items.firstOrNull { it.step == step }?.status ?: return
        finishStep(step, status)
    }

    /** Saves the uploaded file to the device's Downloads folder. */
    private fun downloadDoc(step: PospDocStep, url: String, suffix: String = "") {
        if (url.isNotBlank()) send(PospDocsEvent.DownloadUrl(url, documentFileName(step, url, suffix)))
    }

    /** A friendly name for the saved file: the step's name plus the document's own extension. */
    private fun documentFileName(step: PospDocStep, url: String, suffix: String): String {
        val ext = url.substringBefore('?').substringAfterLast('.', "").lowercase().ifBlank { "jpg" }
        return "${step.listTitle.replace(' ', '_')}$suffix.$ext"
    }

    /** Removes the step's uploaded document, then refreshes so the step can be filled in again. */
    private fun removeDoc(step: PospDocStep) {
        val docType = PospOnboardingMapper.docTypeFor(step) ?: return
        setStepLoading(step, true)
        submit {
            // The back of a Voter ID goes first: while the front is there the step still counts as sent
            if (step == PospDocStep.ADDRESS && _address.value.backDocUrl.isNotBlank()) {
                val back = repository.removeDocument(PospDocType.ADDRESS_PROOF_BACK)
                if (back !is PospResult.Success) return@submit setStepNotice(step, PospDocsMessages.notice(back))
                _address.update { it.copy(backDocUrl = "", backPreviewUrl = "") }
            }
            when (val result = repository.removeDocument(docType)) {
                is PospResult.Success -> {
                    forgetSent(step)
                    resetStep(step)
                    loadStatuses()
                }
                else -> setStepNotice(step, PospDocsMessages.notice(result))
            }
        }
    }

    private fun forgetSent(step: PospDocStep) {
        when (step) {
            PospDocStep.EDUCATION -> sentQualification = null
            PospDocStep.PAN -> sentPan = null
            PospDocStep.BANK -> sentBank = null
            PospDocStep.ADDRESS -> sentAddress = null
            else -> Unit
        }
    }

    private fun setStepLoading(step: PospDocStep, loading: Boolean) = when (step) {
        PospDocStep.SELF_PHOTO -> _photo.update { it.copy(isLoading = loading) }
        PospDocStep.EDUCATION -> _education.update { it.copy(isLoading = loading) }
        PospDocStep.PAN -> _pan.update { it.copy(isLoading = loading) }
        PospDocStep.BANK -> _bank.update { it.copy(isLoading = loading) }
        PospDocStep.ADDRESS -> _address.update { it.copy(isLoading = loading) }
        else -> Unit
    }

    private fun setStepNotice(step: PospDocStep, notice: PospNotice) = when (step) {
        PospDocStep.SELF_PHOTO -> _photo.update { it.copy(isLoading = false, notice = notice) }
        PospDocStep.EDUCATION -> _education.update { it.copy(isLoading = false, notice = notice) }
        PospDocStep.PAN -> _pan.update { it.copy(isLoading = false, notice = notice) }
        PospDocStep.BANK -> _bank.update { it.copy(isLoading = false, notice = notice) }
        PospDocStep.ADDRESS -> _address.update { it.copy(isLoading = false, notice = notice) }
        else -> Unit
    }

    /** Back to an empty step after a remove, so the user can upload a new file. */
    private fun resetStep(step: PospDocStep) = when (step) {
        PospDocStep.SELF_PHOTO -> _photo.value = PospSelfPhotoState()
        PospDocStep.EDUCATION -> _education.value = PospEducationState()
        PospDocStep.PAN -> _pan.value = PospPanState()
        PospDocStep.BANK -> _bank.value = PospBankState()
        PospDocStep.ADDRESS -> _address.update { it.withoutProof() }
        else -> Unit
    }

    // ---- 1 self photo ------------------------------------------------------------------------

    fun onPhotoPicked(uri: String) {
        if (isSubmitting() || isViewOnly(PospDocStep.SELF_PHOTO)) return
        _photo.value.photoUri?.takeIf { it != uri }?.let(files::deleteIfCameraPhoto)
        _photo.value = PospSelfPhotoState(photoUri = uri)
    }

    fun onPhotoAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.SELF_PHOTO, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> leaveStep { _photo.update { it.copy(isLoading = false) } }
            PospDocsAction.OnPrimaryClick -> submitPhoto()
            PospDocsAction.OnDownloadDocClick -> downloadDoc(PospDocStep.SELF_PHOTO, _photo.value.docUrl)
            PospDocsAction.OnRemoveDocClick -> removeDoc(PospDocStep.SELF_PHOTO)
            else -> Unit
        }
    }

    private fun submitPhoto() {
        val state = _photo.value
        val uri = state.photoUri ?: run {
            // Reopened with the photo already on the server and no new one picked: just move on.
            if (state.docUrl.isNotBlank()) proceedWithoutChange(PospDocStep.SELF_PHOTO)
            return
        }
        submit {
            _photo.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val file = files.read(uri)
            if (file == null) {
                _photo.update { it.copy(isLoading = false, errors = mapOf(PospField.PHOTO to PospDocsMessages.CANNOT_OPEN_FILE)) }
                return@submit
            }
            var isVerified = true
            val result = repository.checkPhoto(file).let { check ->
                // As on the website, a photo that isn't recognised is still uploaded, marked "No"
                if (check == PospResult.Rejected(PospRejection.NOT_VERIFIED)) isVerified = false
                else if (check !is PospResult.Success) return@let check
                logAndUpload(uri, PospDocumentUpload.Photo(file), if (isVerified) PospVerifiedByApi.YES else PospVerifiedByApi.NO)
            }
            if (result !is PospResult.Success) {
                _photo.update {
                    val fileError = fileError(result)
                    it.copy(
                        isLoading = false,
                        errors = fileError?.let { error -> mapOf(PospField.PHOTO to error) }.orEmpty(),
                        notice = if (fileError == null) PospDocsMessages.notice(result) else null,
                    )
                }
                return@submit
            }
            files.deleteIfCameraPhoto(uri)
            _photo.value = PospSelfPhotoState()
            if (isVerified) finishStep(PospDocStep.SELF_PHOTO, PospDocStatus.VERIFIED)
            else finishStep(PospDocStep.SELF_PHOTO, PospDocStatus.INVALID, PospDocsMessages.PHOTO_NOT_VERIFIED)
        }
    }

    // ---- 2 education -------------------------------------------------------------------------

    fun onEducationFilePicked(uri: String) {
        if (isSubmitting() || isViewOnly(PospDocStep.EDUCATION) || _education.value.isSaved) return
        _education.value.fileUri?.takeIf { it != uri }?.let(files::deleteIfCameraPhoto)
        _education.update { it.copy(fileUri = uri, errors = it.errors - PospField.EDUCATION_FILE, notice = null) }
    }

    fun onEducationAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.EDUCATION, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> leaveStep { _education.update { it.copy(isLoading = false) } }
            PospDocsAction.OnPreviousClick -> {
                cancelSubmit { _education.update { it.copy(isLoading = false) } }
                openPrevious(PospDocStep.EDUCATION)
            }
            PospDocsAction.OnPrimaryClick -> submitEducation()
            is PospDocsAction.OnQualificationSelected -> if (!isSubmitting() && !_education.value.isSaved) {
                _education.update { it.copy(qualification = action.value, errors = it.errors - PospField.QUALIFICATION) }
            }
            PospDocsAction.OnDownloadDocClick -> downloadDoc(PospDocStep.EDUCATION, _education.value.docUrl)
            PospDocsAction.OnRemoveDocClick -> removeDoc(PospDocStep.EDUCATION)
            else -> Unit
        }
    }

    private fun submitEducation() {
        val state = _education.value
        if (state.isSaved) return proceedWithoutChange(PospDocStep.EDUCATION)
        val errors = PospDocValidator.education(state)
        if (errors.isNotEmpty()) {
            _education.update { it.copy(errors = errors) }
            return
        }
        val qualification = state.qualification ?: return
        val uri = state.fileUri ?: return
        submit {
            _education.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val file: PospFile? = files.read(uri)
            if (file == null) {
                _education.update { it.copy(isLoading = false, errors = mapOf(PospField.EDUCATION_FILE to PospDocsMessages.CANNOT_OPEN_FILE)) }
                return@submit
            }
            val error = PospDocValidator.fileSize(file.sizeBytes)
            if (error != null) {
                // Checked before the log call, which would otherwise record a file that never arrives
                _education.update { it.copy(isLoading = false, errors = mapOf(PospField.EDUCATION_FILE to error)) }
                return@submit
            }
            // No API checks a certificate: a person does, so it is logged as NA
            val result = logAndUpload(uri, PospDocumentUpload.Education(file, qualification), PospVerifiedByApi.NA)
            if (result !is PospResult.Success) {
                _education.update {
                    val fileError = fileError(result)
                    it.copy(
                        isLoading = false,
                        errors = fileError?.let { text -> mapOf(PospField.EDUCATION_FILE to text) }.orEmpty(),
                        notice = if (fileError == null) PospDocsMessages.notice(result) else null,
                    )
                }
                return@submit
            }
            files.deleteIfCameraPhoto(uri)
            sentQualification = qualification
            _education.value = PospEducationState()
            finishStep(PospDocStep.EDUCATION, PospDocStatus.VERIFICATION_PENDING)
        }
    }

    // ---- 3 PAN: read the card and check the number in one go → submit ----------------------------------------

    fun onPanFilePicked(uri: String) {
        if (isSubmitting() || _pan.value.isSaved) return
        _pan.value.fileUri?.takeIf { it != uri }?.let(files::deleteIfCameraPhoto)
        panCard = null
        panDetails = null
        _pan.update { it.withFile(uri) }
    }

    fun onPanAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.PAN, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> leaveStep { _pan.update { it.copy(isLoading = false) } }
            PospDocsAction.OnPreviousClick -> {
                cancelSubmit { _pan.update { it.copy(isLoading = false) } }
                openPrevious(PospDocStep.PAN)
            }
            PospDocsAction.OnPrimaryClick -> if (_pan.value.isSaved) proceedWithoutChange(PospDocStep.PAN) else when (_pan.value.stage) {
                PospVerifyStage.NOT_READ -> readPanCard()
                PospVerifyStage.READ -> verifyPan()
                PospVerifyStage.VERIFIED -> submitPan()
            }
            is PospDocsAction.OnTextChange -> if (!isSubmitting() && !_pan.value.isSaved) {
                _pan.update {
                    when {
                        // In the manual-entry sheet the number is edited in place; it must not reset the step.
                        action.field == PospField.PAN_NUMBER && it.showManualEntry ->
                            it.copy(pan = action.value, errors = it.errors - PospField.PAN_NUMBER, manualNotice = null)
                        action.field == PospField.PAN_NUMBER -> it.withPan(action.value)
                        action.field == PospField.PAN_NAME && !it.isNameFromApi ->
                            it.copy(name = action.value, errors = it.errors - PospField.PAN_NAME)
                        else -> it
                    }
                }
            }
            is PospDocsAction.OnDateSelected -> if (!isSubmitting() && !_pan.value.isDobFromApi) {
                _pan.update { it.copy(dob = action.value, errors = it.errors - PospField.PAN_DOB) }
            }
            PospDocsAction.OnManualPanSubmit -> manualSubmitPan()
            PospDocsAction.OnDismissPanFailure -> if (!isSubmitting()) {
                _pan.update {
                    // A PAN of another account stays marked on the card too, until it is changed
                    val errors = it.errors.filterValues { text -> text == PospDocsMessages.PAN_ALREADY_REGISTERED }
                    it.copy(showManualEntry = false, manualNotice = null, errors = errors)
                }
            }
            PospDocsAction.OnDownloadDocClick -> downloadDoc(PospDocStep.PAN, _pan.value.docUrl)
            PospDocsAction.OnRemoveDocClick -> removeDoc(PospDocStep.PAN)
            else -> Unit
        }
    }

    /** Reads the number off the card, then checks it straight away: one tap for the user. */
    private fun readPanCard() {
        val uri = _pan.value.fileUri ?: return
        submit {
            _pan.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val file = files.read(uri) ?: return@submit showPanFileError(PospDocsMessages.CANNOT_OPEN_FILE)
            val result = repository.readPan(file)
            when {
                result is PospResult.Success -> {
                    panCard = result.data
                    val number = result.data.pan
                    val numberError = PospDocValidator.pan(number)
                    _pan.update {
                        it.copy(
                            // A good number goes on to the check below, so it keeps loading
                            isLoading = numberError == null,
                            stage = PospVerifyStage.READ,
                            pan = number,
                            // The number and date read off the card are shown for the user to correct.
                            // Both stay editable (not from the check), and the date is confirmed on verify.
                            dob = result.data.dob,
                            errors = numberError?.let { text -> mapOf(PospField.PAN_NUMBER to text) }.orEmpty(),
                            // A misread number: the sheet opens with it, for the user to correct
                            showManualEntry = numberError != null,
                            manualTitle = PospDocsMessages.PAN_NOT_READ.title,
                            manualNotice = null,
                        )
                    }
                    if (numberError == null) checkPan(number)
                }
                // Wrong or blurred image: as on the website, the user types the PAN straight away.
                // READ, so that closing the sheet leaves a PAN field to type in.
                result == PospResult.Rejected(PospRejection.NOT_READABLE) -> _pan.update {
                    it.copy(
                        isLoading = false,
                        stage = PospVerifyStage.READ,
                        notice = PospDocsMessages.PAN_NOT_READ,
                        showManualEntry = true,
                        manualTitle = PospDocsMessages.PAN_NOT_READ.title,
                        manualNotice = null,
                    )
                }
                else -> offerManualPanEntry(result, PospDocsMessages.PAN_NOT_READ.title)
            }
        }
    }

    /** Checks the number again, after a failed check or when the user changed it. */
    private fun verifyPan() {
        val number = _pan.value.pan
        PospDocValidator.pan(number)?.let { error ->
            _pan.update { it.copy(errors = mapOf(PospField.PAN_NUMBER to error)) }
            return
        }
        submit { checkPan(number) }
    }

    /** Is the number free, then is it real. The verified details then wait for the user's Continue. */
    private suspend fun checkPan(number: String) {
        _pan.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
        val available = repository.checkPanAvailable(number)
        if (available !is PospResult.Success) return offerManualPanEntry(available)
        val result = repository.verifyPan(number)
        if (result !is PospResult.Success) return offerManualPanEntry(result)
        val details = result.data
        panDetails = details
        _pan.update {
            it.copy(
                isLoading = false,
                stage = PospVerifyStage.VERIFIED,
                // What the check doesn't return is taken from the card, then from what the user typed
                // next to the PAN (as on the website: the API date wins, else the entered one), and stays editable.
                name = details.name.ifBlank { panCard?.name.orEmpty() },
                dob = details.dob.ifBlank { panCard?.dob.orEmpty() }.ifBlank { it.dob },
                isNameFromApi = details.name.isNotBlank(),
                isDobFromApi = details.dob.isNotBlank(),
            )
        }
    }

    private fun submitPan() {
        val state = _pan.value
        val errors = PospDocValidator.panDetails(state)
        if (errors.isNotEmpty() || state.fileUri == null) {
            _pan.update { it.copy(errors = errors) }
            return
        }
        submit { uploadAndFinishPan(state) }
    }

    /**
     * The server could not read or verify the PAN. Opens the manual PAN + DOB sheet on the spot, as on
     * the website; the reason stays on the card for when the sheet is closed. A PAN of another account
     * is a hard stop (message under the PAN, no sheet); a bad file is reported under the upload box.
     */
    private fun offerManualPanEntry(result: PospResult<*>, title: String = PospDocsMessages.PAN_NOT_VERIFIED.title) {
        val reason = (result as? PospResult.Rejected)?.reason
        if (fileError(result) != null || reason == PospRejection.PAN_ALREADY_REGISTERED) return showPanFailure(result)
        _pan.update {
            it.copy(
                isLoading = false,
                showManualEntry = true,
                manualTitle = title,
                manualNotice = null,
                notice = if (reason == PospRejection.NOT_VERIFIED) PospDocsMessages.PAN_NOT_VERIFIED else PospDocsMessages.notice(result),
            )
        }
    }

    /**
     * Submit from the manual sheet. As on the website, the typed PAN goes through the same checks as one
     * read off the card. One that belongs to another account is never saved.
     */
    private fun manualSubmitPan() {
        val state = _pan.value
        val errors = PospDocValidator.panManual(state)
        if (errors.isNotEmpty()) {
            _pan.update { it.copy(errors = errors) }
            return
        }
        submit {
            _pan.update { it.copy(isLoading = true, errors = emptyMap(), manualNotice = null) }
            panDetails = null
            val available = repository.checkPanAvailable(state.pan)
            // Without a clear "it's free" nothing is saved; the sheet keeps what was typed for another try
            if (available !is PospResult.Success) return@submit showPanFailure(available)

            val details = (repository.verifyPan(state.pan) as? PospResult.Success)?.data
            panDetails = details
            val name = details?.name.orEmpty().ifBlank { panCard?.name.orEmpty() }.ifBlank { appDataManager.getUserName() }
            val dob = details?.dob.orEmpty().ifBlank { state.dob }
            // The date on the PAN itself counts, not the typed one
            PospDocValidator.adultDob(dob)?.let { error ->
                _pan.update { it.copy(isLoading = false, errors = mapOf(PospField.PAN_DOB to error)) }
                return@submit
            }
            val checked = state.copy(name = name, dob = dob)
            if (details != null) {
                uploadAndFinishPan(checked)
            } else {
                // NA, not NO: the list would show a NO as "Invalid", though the user has done all they can.
                // (The website sends YES here, which would call a PAN verified that failed the check.)
                uploadAndFinishPan(checked, PospVerifiedByApi.NA, PospDocStatus.VERIFICATION_PENDING)
            }
        }
    }

    /** Uploads the PAN card and finishes the step. Shared by Continue (verified)
     * and the manual sheet (verified, or pending when the check failed). */
    private suspend fun uploadAndFinishPan(
        state: PospPanState,
        verifiedByApi: PospVerifiedByApi = PospVerifiedByApi.YES,
        status: PospDocStatus = PospDocStatus.VERIFIED,
    ) {
        val uri = state.fileUri ?: return showPanFileError(PospDocsMessages.CANNOT_OPEN_FILE)
        _pan.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
        val file = files.read(uri) ?: return showPanFileError(PospDocsMessages.CANNOT_OPEN_FILE)
        val upload = PospDocumentUpload.Pan(
            file = file,
            pan = state.pan,
            name = state.name,
            dob = state.dob,
            fatherName = panCard?.fatherName.orEmpty(),
            gender = panDetails?.gender.orEmpty(),
        )
        val result = logAndUpload(uri, upload, verifiedByApi)
        if (result !is PospResult.Success) return showPanFailure(result)
        files.deleteIfCameraPhoto(uri)
        userDob = state.dob
        sentPan = state.pan
        panDetails?.let(::prefillAddress)
        _pan.value = PospPanState()
        finishStep(PospDocStep.PAN, status)
    }

    /** Closes the manual sheet, which would cover the message and can't fix the file. */
    private fun showPanFileError(text: String) =
        _pan.update { it.copy(isLoading = false, showManualEntry = false, errors = mapOf(PospField.PAN_FILE to text)) }

    private fun showPanFailure(result: PospResult<*>) {
        fileError(result)?.let { return showPanFileError(it) }
        if ((result as? PospResult.Rejected)?.reason == PospRejection.PAN_ALREADY_REGISTERED) {
            val errors = mapOf(PospField.PAN_NUMBER to PospDocsMessages.PAN_ALREADY_REGISTERED)
            _pan.update { it.copy(isLoading = false, notice = null, manualNotice = null, errors = errors) }
            return
        }
        val notice = PospDocsMessages.notice(result)
        _pan.update {
            it.copy(
                isLoading = false,
                notice = notice,
                manualNotice = notice.takeIf { _ -> it.showManualEntry },
            )
        }
    }

    // ---- 4 address ---------------------------------------------------------------------------

    /** As on the website, the address registered with the PAN is a starting point the user can change. */
    private fun prefillAddress(details: PospPanDetails) {
        val (line1, line2, line3) = PospAddressSplitter.split(details.address)
        prefillAddress(line1, line2, line3, details.pincode)
    }

    /** Never over something the user typed. */
    private fun prefillAddress(line1: String, line2: String, line3: String, pincode: String) {
        val isUntouched = _address.value.let { it.line1.isEmpty() && it.pincode.isEmpty() }
        if (!isUntouched || isDone(PospDocStep.ADDRESS)) return
        _address.update { it.copy(line1 = line1, line2 = line2, line3 = line3) }
        if (PospDocValidator.pincode(pincode) == null) changePincode(pincode)
    }

    fun onAddressFilePicked(field: PospField, uri: String) {
        if (isSubmitting() || _address.value.isSaved) return
        val old = if (field == PospField.PROOF_BACK) _address.value.backUri else _address.value.frontUri
        old?.takeIf { it != uri }?.let(files::deleteIfCameraPhoto)
        _address.update {
            val next = it.copy(errors = it.errors - field, notice = null)
            if (field == PospField.PROOF_BACK) next.copy(backUri = uri) else next.copy(frontUri = uri)
        }
    }

    fun onAddressAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.ADDRESS, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> leaveStep { _address.update { it.copy(isLoading = false) } }
            PospDocsAction.OnPreviousClick -> {
                cancelSubmit { _address.update { it.copy(isLoading = false) } }
                openPrevious(PospDocStep.ADDRESS)
            }
            PospDocsAction.OnPrimaryClick -> if (_address.value.isSaved) proceedWithoutChange(PospDocStep.ADDRESS) else submitAddress()
            PospDocsAction.OnDownloadDocClick -> {
                downloadDoc(PospDocStep.ADDRESS, _address.value.docUrl)
                downloadDoc(PospDocStep.ADDRESS, _address.value.backDocUrl, suffix = "_Back")
            }
            PospDocsAction.OnRemoveDocClick -> removeDoc(PospDocStep.ADDRESS)
            else -> if (!isSubmitting() && !_address.value.isSaved) editAddress(action)
        }
    }

    private fun editAddress(action: PospDocsAction) {
        when (action) {
            is PospDocsAction.OnAddressProofSelected -> {
                val oldBack = _address.value.backUri
                _address.update { it.withProof(action.value) }
                if (_address.value.backUri == null) oldBack?.let(files::deleteIfCameraPhoto)
            }
            is PospDocsAction.OnCitySelected -> _address.update { state ->
                val city = pincodeCities.firstOrNull { it.city == action.value } ?: return@update state
                state.copy(city = city.city, state = city.state, errors = state.errors - PospField.CITY)
            }
            is PospDocsAction.OnTextChange -> if (action.field == PospField.PINCODE) {
                // Keep only digits so a pasted "400 001" still drives the city lookup.
                changePincode(action.value.filterNot { it.isWhitespace() })
            } else {
                _address.update {
                    val next = it.copy(errors = it.errors - action.field)
                    when (action.field) {
                        PospField.ADDRESS_1 -> next.copy(line1 = action.value)
                        PospField.ADDRESS_2 -> next.copy(line2 = action.value)
                        PospField.ADDRESS_3 -> next.copy(line3 = action.value)
                        else -> it
                    }
                }
            }
            else -> Unit
        }
    }

    private fun changePincode(value: String) {
        if (value == _address.value.pincode) return
        pincodeJob?.cancel()
        pincodeCities = emptyList()
        _address.update { it.withPincode(value).copy(isPincodeLoading = false) }
        if (value.length == PINCODE_LENGTH) findCities()
    }

    private fun findCities() {
        val pincode = _address.value.pincode
        PospDocValidator.pincode(pincode)?.let { error ->
            _address.update { it.copy(errors = it.errors + (PospField.PINCODE to error)) }
            return
        }
        pincodeJob?.cancel()
        pincodeJob = viewModelScope.launch {
            _address.update { it.copy(isPincodeLoading = true, errors = it.errors - PospField.PINCODE) }
            val result = repository.findCities(pincode)
            _address.update {
                if (result !is PospResult.Success) {
                    val error = PospDocsMessages.notice(result).message
                    return@update it.copy(isPincodeLoading = false, errors = it.errors + (PospField.PINCODE to error))
                }
                pincodeCities = result.data
                val only = result.data.singleOrNull()
                it.copy(
                    isPincodeLoading = false,
                    cityOptions = result.data.map(PospCity::city),
                    city = only?.city.orEmpty(),
                    state = only?.state.orEmpty(),
                    errors = it.errors - PospField.CITY,
                )
            }
        }
    }

    private fun submitAddress() {
        val state = _address.value
        if (state.isPincodeLoading) return
        val errors = PospDocValidator.address(state)
        val front = state.frontUri
        val proof = state.proof
        if (errors.isNotEmpty() || front == null || proof == null) {
            _address.update { it.copy(errors = errors) }
            // The lookup failed earlier (e.g. no internet): Submit tries it again
            if (errors.keys == setOf(PospField.CITY) && pincodeCities.isEmpty()) findCities()
            return
        }
        submit {
            _address.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val frontFile = files.read(front)
                ?: return@submit showProofError(PospField.PROOF_FRONT, PospDocsMessages.CANNOT_OPEN_FILE)
            val backFile = state.backUri?.let { uri ->
                files.read(uri) ?: return@submit showProofError(PospField.PROOF_BACK, PospDocsMessages.CANNOT_OPEN_FILE)
            }
            // Checked before anything is saved or logged
            PospDocValidator.fileSize(frontFile.sizeBytes)?.let { return@submit showProofError(PospField.PROOF_FRONT, it) }
            backFile?.let { PospDocValidator.fileSize(it.sizeBytes) }
                ?.let { return@submit showProofError(PospField.PROOF_BACK, it) }

            val details = with(state) { PospAddressDetails(line1, line2, line3, pincode, city, this.state, proof) }
            var result = repository.saveAddress(details)
            if (result is PospResult.Success) {
                val upload = PospDocumentUpload.AddressProof(proof, frontFile, backFile)
                // Nobody but a person checks an address proof, so it is logged as NA
                result = logAndUpload("$front|${state.backUri}", upload, PospVerifiedByApi.NA)
            }
            if (result !is PospResult.Success) {
                val notice = PospDocsMessages.notice(result)
                _address.update { it.copy(isLoading = false, notice = notice) }
                return@submit
            }
            listOfNotNull(front, state.backUri).forEach(files::deleteIfCameraPhoto)
            sentAddress = details
            _address.value = PospAddressState()
            finishStep(PospDocStep.ADDRESS, PospDocStatus.VERIFICATION_PENDING)
        }
    }

    private fun showProofError(field: PospField, text: String) =
        _address.update { it.copy(isLoading = false, errors = mapOf(field to text)) }

    // ---- 5 bank: read the cheque → check the account → submit -------------------------------------

    fun onChequePicked(uri: String) {
        if (isSubmitting() || _bank.value.isSaved) return
        _bank.value.fileUri?.takeIf { it != uri }?.let(files::deleteIfCameraPhoto)
        _bank.update { it.withFile(uri) }
    }

    fun onBankAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.BANK, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> leaveStep { _bank.update { it.copy(isLoading = false) } }
            PospDocsAction.OnPreviousClick -> {
                cancelSubmit { _bank.update { it.copy(isLoading = false) } }
                openPrevious(PospDocStep.BANK)
            }
            PospDocsAction.OnPrimaryClick -> if (_bank.value.isSaved) proceedWithoutChange(PospDocStep.BANK) else when (_bank.value.stage) {
                PospVerifyStage.NOT_READ -> readCheque()
                PospVerifyStage.READ -> verifyAccount()
                PospVerifyStage.VERIFIED -> submitBank()
            }
            is PospDocsAction.OnTextChange -> if (!isSubmitting() && !_bank.value.isSaved) _bank.update { it.with(action.field, action.value) }
            PospDocsAction.OnDownloadDocClick -> downloadDoc(PospDocStep.BANK, _bank.value.docUrl)
            PospDocsAction.OnRemoveDocClick -> removeDoc(PospDocStep.BANK)
            else -> Unit
        }
    }

    private fun PospBankState.with(field: PospField, value: String): PospBankState = when {
        // Store the account as digits only, and the IFSC upper-cased, so the lookups and submit get clean values.
        field == PospField.ACCOUNT_NUMBER -> withAccountNumber(value.filterNot { it.isWhitespace() || it == '-' })
        field == PospField.IFSC -> withIfsc(value.trim().uppercase())
        isBankFromApi -> this
        field == PospField.BANK_NAME -> copy(bankName = value, errors = errors - field)
        field == PospField.BANK_BRANCH -> copy(branch = value, errors = errors - field)
        else -> this
    }

    private fun readCheque() {
        val uri = _bank.value.fileUri ?: return
        submit {
            _bank.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val file = files.read(uri) ?: return@submit showChequeError(PospDocsMessages.CANNOT_OPEN_FILE)
            val result = repository.readCheque(file)
            when {
                result is PospResult.Success -> _bank.update {
                    val cheque = result.data
                    val isComplete = cheque.accountNumber.isNotEmpty() && cheque.ifsc.isNotEmpty()
                    it.copy(
                        isLoading = false,
                        stage = PospVerifyStage.READ,
                        accountNumber = cheque.accountNumber,
                        ifsc = cheque.ifsc,
                        notice = if (isComplete) PospDocsMessages.CHEQUE_READ else PospDocsMessages.CHEQUE_NOT_READ,
                    )
                }
                result == PospResult.Rejected(PospRejection.NOT_READABLE) ->
                    _bank.update { it.copy(isLoading = false, stage = PospVerifyStage.READ, notice = PospDocsMessages.CHEQUE_NOT_READ) }
                else -> showBankFailure(result)
            }
        }
    }

    private fun verifyAccount() {
        val state = _bank.value
        val errors = listOfNotNull(
            PospDocValidator.accountNumber(state.accountNumber)?.let { PospField.ACCOUNT_NUMBER to it },
            PospDocValidator.ifsc(state.ifsc)?.let { PospField.IFSC to it },
        ).toMap()
        if (errors.isNotEmpty()) {
            _bank.update { it.copy(errors = errors) }
            return
        }
        submit {
            _bank.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val lookup = repository.findBank(state.ifsc)
            // As on the website, an unknown bank is typed by the user; the account is checked either way
            val isUnknown = lookup == PospResult.Rejected(PospRejection.BANK_NOT_FOUND)
            if (lookup !is PospResult.Success && !isUnknown) return@submit showBankFailure(lookup)
            val branch = (lookup as? PospResult.Success)?.data
            val account = repository.verifyBankAccount(state.accountNumber, state.ifsc)
            if (account !is PospResult.Success) return@submit showBankFailure(account)
            accountHolder = account.data
            micr = branch?.micr.orEmpty()
            val verified = _bank.value.copy(
                stage = PospVerifyStage.VERIFIED,
                bankName = branch?.bankName.orEmpty(),
                branch = branch?.branch.orEmpty(),
                isBankFromApi = branch != null,
                notice = if (isUnknown) PospDocsMessages.BANK_NOT_FOUND else null,
            )
            // Bank known and everything valid → finish in one go so the step reaches the list and
            // auto-advances. An unknown bank needs the user to type its name/branch first.
            if (verified.isBankFromApi && verified.fileUri != null &&
                PospDocValidator.bankDetails(verified).isEmpty()
            ) {
                _bank.value = verified
                uploadAndFinishBank(verified)
            } else {
                _bank.update { verified.copy(isLoading = false) }
            }
        }
    }

    private fun submitBank() {
        val state = _bank.value
        val errors = PospDocValidator.bankDetails(state)
        if (errors.isNotEmpty() || state.fileUri == null) {
            _bank.update { it.copy(errors = errors) }
            return
        }
        submit { uploadAndFinishBank(state) }
    }

    /** Uploads the cheque and finishes the step. Shared by the explicit Submit and the auto-finish after a clean verify. */
    private suspend fun uploadAndFinishBank(state: PospBankState) {
        val uri = state.fileUri ?: return showChequeError(PospDocsMessages.CANNOT_OPEN_FILE)
        _bank.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
        val file = files.read(uri) ?: return showChequeError(PospDocsMessages.CANNOT_OPEN_FILE)
        val upload = PospDocumentUpload.CancelledCheque(
            file = file,
            accountNumber = state.accountNumber,
            ifsc = state.ifsc,
            nameInBank = accountHolder,
            bank = PospBankBranch(state.bankName.trim(), state.branch.trim(), micr),
        )
        val result = logAndUpload(uri, upload, PospVerifiedByApi.YES)
        if (result !is PospResult.Success) return showBankFailure(result)
        files.deleteIfCameraPhoto(uri)
        sentBank = PospSavedBank(state.accountNumber, state.ifsc, upload.bank.bankName, upload.bank.branch)
        _bank.value = PospBankState()
        finishStep(PospDocStep.BANK, PospDocStatus.VERIFIED)
    }

    private fun showChequeError(text: String) =
        _bank.update { it.copy(isLoading = false, errors = mapOf(PospField.CHEQUE to text)) }

    private fun showBankFailure(result: PospResult<*>) {
        fileError(result)?.let { return showChequeError(it) }
        val isUnverified = result == PospResult.Rejected(PospRejection.NOT_VERIFIED)
        val notice = if (isUnverified) PospDocsMessages.ACCOUNT_NOT_VERIFIED else PospDocsMessages.notice(result)
        _bank.update { it.copy(isLoading = false, notice = notice) }
    }

    // ---- 6 nominee: kept here until step 7 saves both ----------------------------------------------

    fun onNomineeAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.NOMINEE, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> send(PospDocsEvent.OpenList)
            PospDocsAction.OnPreviousClick -> openPrevious(PospDocStep.NOMINEE)
            PospDocsAction.OnPrimaryClick -> {
                val errors = if (isNomineeUnchanged()) emptyMap() else PospDocValidator.nominee(_nominee.value, userDob)
                _nominee.update { it.copy(errors = errors) }
                if (errors.isEmpty()) openStep(PospDocStep.OTHER_DETAILS)
            }
            is PospDocsAction.OnNomineeRelationSelected ->
                _nominee.update {
                    val error = PospDocValidator.nomineeRelation(action.value, userDob)
                    it.withRelation(action.value).copy(
                        userDob = userDob,
                        errors = error?.let { text -> mapOf(PospField.NOMINEE_RELATION to text) }.orEmpty(),
                    )
                }
            is PospDocsAction.OnTextChange -> if (action.field == PospField.NOMINEE_NAME) {
                _nominee.update { it.copy(name = action.value, errors = it.errors - action.field) }
            }
            is PospDocsAction.OnDateSelected ->
                _nominee.update { it.copy(dob = action.value, errors = it.errors - PospField.NOMINEE_DOB) }
            else -> Unit
        }
    }

    /** Filled in now, or on the server already (then only other details are sent again). */
    private fun isNomineeReady() = when {
        _nominee.value.relation == null -> isDone(PospDocStep.NOMINEE)
        else -> isNomineeUnchanged() || PospDocValidator.nominee(_nominee.value, userDob).isEmpty()
    }

    private val savedNominee: PospSavedNominee? get() = sentNominee ?: saved?.nominee

    /** On the server just as it is here. One saved without its name or date still has to be completed. */
    private fun isNomineeUnchanged(): Boolean {
        val state = _nominee.value
        val nominee = savedNominee ?: return false
        val isComplete = nominee.relation == PospNomineeRelation.SELF || (nominee.name.isNotEmpty() && nominee.dob.isNotEmpty())
        return isComplete && nominee == PospSavedNominee(state.relation ?: return false, state.name.trim(), state.dob)
    }

    // ---- 7 other details, and the final save -----------------------------------------------------

    fun onGstFilePicked(uri: String) {
        if (isSubmitting() || isViewOnly(PospDocStep.OTHER_DETAILS)) return
        _other.value.gstFileUri?.takeIf { it != uri }?.let(files::deleteIfCameraPhoto)
        _other.update { it.copy(gstFileUri = uri, errors = it.errors - PospField.GST_FILE, notice = null) }
    }

    fun onOtherDetailsAction(action: PospDocsAction) {
        if (isBlocked(PospDocStep.OTHER_DETAILS, action)) return
        when (action) {
            PospDocsAction.OnBackClick -> leaveStep { _other.update { it.copy(isLoading = false) } }
            PospDocsAction.OnPreviousClick -> {
                cancelSubmit { _other.update { it.copy(isLoading = false) } }
                openPrevious(PospDocStep.OTHER_DETAILS)
            }
            PospDocsAction.OnPrimaryClick -> submitOtherDetails()
            PospDocsAction.OnDownloadDocClick -> downloadDoc(PospDocStep.OTHER_DETAILS, _other.value.docUrl)
            else -> if (!isSubmitting()) editOtherDetails(action)
        }
    }

    private fun editOtherDetails(action: PospDocsAction) {
        when (action) {
            is PospDocsAction.OnMaritalStatusSelected ->
                _other.update { it.copy(maritalStatus = action.value, errors = it.errors - PospField.MARITAL_STATUS) }
            is PospDocsAction.OnSalesExperienceSelected ->
                _other.update { it.copy(hasSalesExperience = action.value, errors = it.errors - PospField.SALES_EXPERIENCE) }
            is PospDocsAction.OnGstSelected -> {
                if (!action.value) _other.value.gstFileUri?.let(files::deleteIfCameraPhoto)
                _other.update { it.withGst(action.value) }
            }
            is PospDocsAction.OnTextChange -> if (action.field == PospField.GST_NUMBER) {
                _other.update { it.copy(gstNumber = action.value, errors = it.errors - action.field) }
            }
            is PospDocsAction.OnConsentChange ->
                _other.update { it.copy(hasConsent = action.value, errors = it.errors - PospField.CONSENT) }
            else -> Unit
        }
    }

    private fun submitOtherDetails() {
        val state = _other.value
        val errors = PospDocValidator.otherDetails(state)
        val nominee = _nominee.value
        val relation = nominee.relation.takeUnless { isNomineeUnchanged() }
        val maritalStatus = state.maritalStatus
        val hasSalesExperience = state.hasSalesExperience
        if (errors.isNotEmpty() || maritalStatus == null || hasSalesExperience == null) {
            _other.update { it.copy(errors = errors) }
            return
        }
        if (!isNomineeReady()) return openStep(PospDocStep.NOMINEE)
        submit {
            _other.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val gstFile = state.gstFileUri?.takeIf { state.needsGstDetails }
            if (gstFile != null && !uploadGst(gstFile, state.gstNumber)) return@submit
            val result = repository.saveProfileDetails(
                PospProfileDetails(
                    nomineeRelation = relation,
                    nomineeName = nominee.name,
                    nomineeDob = nominee.dob,
                    maritalStatus = maritalStatus,
                    hasSalesExperience = hasSalesExperience,
                    isGstRegistered = state.isGstRegistered.takeIf { state.isGstAsked },
                )
            )
            if (result !is PospResult.Success) {
                _other.update { it.copy(isLoading = false, notice = PospDocsMessages.notice(result)) }
                return@submit
            }
            gstFile?.let(files::deleteIfCameraPhoto)
            uploadedGst = null
            if (relation != null) sentNominee = PospSavedNominee(relation, nominee.name.trim(), nominee.dob)
            _nominee.value = PospNomineeState()
            _other.update { PospOtherDetailsState(isGstAsked = it.isGstAsked) }
            // Keeps both steps done after a restart, even if the server doesn't send them back
            appDataManager.markPospDetailsSaved()
            _list.update { list ->
                list.copy(items = list.items.map { if (it.step == PospDocStep.NOMINEE) it.copy(status = PospDocStatus.SAVED) else it })
            }
            finishStep(PospDocStep.OTHER_DETAILS, PospDocStatus.SAVED)
        }
    }

    /** False when it failed; the reason is then on the screen. */
    private suspend fun uploadGst(uri: String, number: String): Boolean {
        val key = "$uri|$number"
        if (uploadedGst == key) return true
        val file = files.read(uri)
        val fileError = if (file == null) PospDocsMessages.CANNOT_OPEN_FILE else PospDocValidator.fileSize(file.sizeBytes)
        if (file == null || fileError != null) {
            _other.update { it.copy(isLoading = false, errors = mapOf(PospField.GST_FILE to fileError.orEmpty())) }
            return false
        }
        val result = logAndUpload(uri, PospDocumentUpload.GstCertificate(file, number), PospVerifiedByApi.NA)
        if (result !is PospResult.Success) {
            _other.update { it.copy(isLoading = false, notice = PospDocsMessages.notice(result)) }
            return false
        }
        uploadedGst = key
        return true
    }

    fun onUploadedAction(action: PospDocsAction) {
        when (action) {
            PospDocsAction.OnBackClick -> send(PospDocsEvent.OpenList)
            PospDocsAction.OnProceedToKycClick -> startKyc()
            PospDocsAction.OnRetryClick -> loadKyc()
            // KYC done: go to the agreement + final OTP; otherwise this button isn't shown
            PospDocsAction.OnPrimaryClick ->
                if (_kyc.value.status == PospKycStatus.DONE) send(PospDocsEvent.OpenFinalSubmit) else send(PospDocsEvent.Close)
            else -> Unit
        }
    }

    // ---- agreement + final OTP ---------------------------------------------------------------

    fun loadFinal() {
        viewModelScope.launch { _finalSubmit.update { it.copy(mobile = appDataManager.getUserMobile()) } }
        // Also called when the phone turns: a later phase stays as it is
        if (_finalSubmit.value.phase == PospFinalPhase.CHECKING) checkTraining()
    }

    private fun checkTraining() {
        submit {
            _finalSubmit.update { it.copy(isLoading = true, notice = null) }
            val result = repository.getTraining()
            _finalSubmit.update {
                if (result is PospResult.Success) {
                    it.copy(isLoading = false, phase = if (result.data.isStarted) PospFinalPhase.TERMS else PospFinalPhase.TRAINING)
                } else it.copy(isLoading = false, notice = PospDocsMessages.notice(result))
            }
        }
    }

    private fun startTraining() {
        submit {
            _finalSubmit.update { it.copy(isLoading = true, notice = null) }
            val result = repository.startTraining()
            _finalSubmit.update {
                if (result is PospResult.Success) it.copy(isLoading = false, phase = PospFinalPhase.TERMS)
                else it.copy(isLoading = false, notice = PospDocsMessages.notice(result))
            }
        }
    }

    fun onFinalAction(action: PospDocsAction) {
        when (action) {
            PospDocsAction.OnBackClick -> when (_finalSubmit.value.phase) {
                PospFinalPhase.OTP -> {
                    finalResendTimerJob?.cancel()
                    _finalSubmit.update { it.copy(phase = PospFinalPhase.TERMS, otp = "", otpError = null, resendMessage = null) }
                }
                // Submitted: nothing is left in the documents, so Back leads Home like Done
                PospFinalPhase.DONE -> send(PospDocsEvent.Close)
                else -> send(PospDocsEvent.OpenList)
            }
            is PospDocsAction.OnConsentChange -> _finalSubmit.update { it.copy(consent = action.value, notice = null) }
            PospDocsAction.OnPrimaryClick -> when (_finalSubmit.value.phase) {
                PospFinalPhase.CHECKING -> checkTraining()
                PospFinalPhase.TRAINING -> startTraining()
                PospFinalPhase.TERMS -> if (_finalSubmit.value.consent) sendFinalOtp()
                PospFinalPhase.DONE -> send(PospDocsEvent.Close)
                PospFinalPhase.OTP -> Unit
            }
            is PospDocsAction.OnOtpChange -> onFinalOtpChange(action.otp)
            PospDocsAction.OnResendOtpClick -> resendFinalOtp()
            else -> Unit
        }
    }

    private fun sendFinalOtp() {
        submit {
            _finalSubmit.update { it.copy(isLoading = true, notice = null) }
            val result = repository.sendFinalOtp(appDataManager.getUserEmail())
            if (result is PospResult.Success) {
                _finalSubmit.update { it.copy(isLoading = false, phase = PospFinalPhase.OTP, otp = "", otpError = null, resendMessage = null) }
                startFinalResendTimer()
            } else {
                _finalSubmit.update { it.copy(isLoading = false, notice = PospDocsMessages.notice(result)) }
            }
        }
    }

    private fun onFinalOtpChange(text: String) {
        if (isSubmitting()) return
        val otp = text.filter(Char::isDigit).take(OTP_LENGTH)
        _finalSubmit.update { it.copy(otp = otp, otpError = null) }
        if (otp.length < OTP_LENGTH) return
        submit {
            _finalSubmit.update { it.copy(isLoading = true) }
            when (repository.verifyFinalOtp(otp, appDataManager.getUserEmail())) {
                is PospResult.Success -> submitRegistration(otp)
                else -> _finalSubmit.update { it.copy(isLoading = false, otpError = PospDocsMessages.rejection(PospRejection.OTP_INCORRECT)) }
            }
        }
    }

    private suspend fun submitRegistration(otp: String) {
        when (val result = repository.submitRegistration(otp)) {
            is PospResult.Success -> {
                finalResendTimerJob?.cancel()
                isSubmittedNow = true
                _list.update { it.copy(lock = PospDocsLock.IN_REVIEW, needsSubmitAgain = false) }
                _finalSubmit.update { it.copy(isLoading = false, phase = PospFinalPhase.DONE, otp = "", otpError = null, notice = null) }
            }
            else -> _finalSubmit.update { it.copy(isLoading = false, otpError = PospDocsMessages.notice(result).message) }
        }
    }

    private fun resendFinalOtp() {
        if (_finalSubmit.value.resendSeconds > 0) return
        submit {
            _finalSubmit.update { it.copy(isResending = true, otp = "", otpError = null, resendMessage = null) }
            val result = repository.sendFinalOtp(appDataManager.getUserEmail())
            if (result is PospResult.Success) {
                _finalSubmit.update { it.copy(isResending = false, resendMessage = PospDocsMessages.CODE_SENT_AGAIN) }
                startFinalResendTimer()
            } else {
                _finalSubmit.update { it.copy(isResending = false, otpError = PospDocsMessages.notice(result).message) }
            }
        }
    }

    private fun startFinalResendTimer() {
        finalResendTimerJob?.cancel()
        finalResendTimerJob = viewModelScope.launch {
            for (seconds in RESEND_SECONDS downTo 0) {
                _finalSubmit.update { it.copy(resendSeconds = seconds) }
                delay(1_000)
            }
        }
    }

    // ---- KYC ---------------------------------------------------------------------------------

    /** Called every time the screen opens, also after the KYC page closed: only the server knows the result. */
    fun loadKyc() {
        if (kycJob?.isActive == true) return
        _kyc.update { it.copy(isLoading = true, notice = null) }
        kycJob = viewModelScope.launch {
            val result = repository.getKycStatus()
            _kyc.value = if (result is PospResult.Success) PospKycState(result.data)
            // An old status could be wrong now
            else PospKycState(notice = PospDocsMessages.notice(result))
            // At once, so nothing changes between the KYC and the next reload of the list
            if (_kyc.value.status == PospKycStatus.DONE) {
                _list.update { if (it.lock in NOT_KNOWN_AS_SUBMITTED) it.copy(lock = PospDocsLock.KYC_DONE) else it }
            }
        }
    }

    private fun startKyc() {
        if (kycJob?.isActive == true || _kyc.value.status !in KYC_CAN_START) return
        _kyc.update { it.copy(isLoading = true, notice = null) }
        kycJob = viewModelScope.launch {
            val result = repository.logKycStarted()
            _kyc.update { it.copy(isLoading = false, notice = if (result is PospResult.Success) null else PospDocsMessages.notice(result)) }
            if (result is PospResult.Success) send(PospDocsEvent.OpenKyc(PospKycPage.url(appDataManager.getUserSsId())))
        }
    }

    // ---- email, only when none is saved --------------------------------------------------------

    fun onEmailAction(action: PospDocsAction) {
        when (action) {
            PospDocsAction.OnBackClick -> {
                val wasOtpShown = _email.value.isOtpSent
                cancelSubmit {
                    resendTimerJob?.cancel()
                    _email.update { it.copy(isOtpSent = false, isLoading = false, isResending = false, otp = "", otpError = null) }
                }
                if (!wasOtpShown) send(PospDocsEvent.OpenList)
            }
            is PospDocsAction.OnTextChange -> if (!isSubmitting()) {
                _email.value = PospEmailState(email = action.value, mobile = _email.value.mobile)
            }
            PospDocsAction.OnPrimaryClick -> if (_email.value.isVerified) submit { saveEmail() } else sendCode()
            is PospDocsAction.OnOtpChange -> onOtpChange(action.otp)
            PospDocsAction.OnResendOtpClick -> resendCode()
            else -> Unit
        }
    }

    private fun sendCode() {
        val error = RegisterValidator.validateEmail(_email.value.email)
        if (error != null) {
            _email.update { it.copy(errors = mapOf(PospField.EMAIL to error)) }
            return
        }
        submit {
            _email.update { it.copy(isLoading = true, errors = emptyMap(), notice = null) }
            val result = repository.sendOtp(_email.value.email)
            if (result is PospResult.Success) {
                _email.update { it.copy(isLoading = false, isOtpSent = true, otp = "", otpError = null, resendMessage = null) }
                startResendTimer()
            } else {
                _email.update { it.copy(isLoading = false, notice = PospDocsMessages.notice(result)) }
            }
        }
    }

    private fun onOtpChange(text: String) {
        if (isSubmitting()) return
        val otp = text.filter(Char::isDigit).take(OTP_LENGTH)
        _email.update { it.copy(otp = otp, otpError = null) }
        if (otp.length < OTP_LENGTH) return
        submit {
            _email.update { it.copy(isLoading = true) }
            when (val result = repository.verifyOtp(otp)) {
                is PospResult.Success -> saveEmail()
                else -> _email.update { it.copy(isLoading = false, otpError = PospDocsMessages.notice(result).message) }
            }
        }
    }

    private suspend fun saveEmail() {
        _email.update { it.copy(isLoading = true, isVerified = true, notice = null) }
        val address = _email.value.email
        if (repository.saveEmail(address) !is PospResult.Success) {
            resendTimerJob?.cancel()
            _email.update { it.copy(isLoading = false, isOtpSent = false, otp = "", notice = PospDocsMessages.EMAIL_NOT_SAVED) }
            return
        }
        appDataManager.saveUserEmail(address)
        resendTimerJob?.cancel()
        _email.value = PospEmailState()
        _events.send(stepAfterEmail?.let(PospDocsEvent::OpenStep) ?: PospDocsEvent.OpenList)
    }

    private fun resendCode() {
        if (_email.value.resendSeconds > 0) return
        submit {
            _email.update { it.copy(isResending = true, otp = "", otpError = null, resendMessage = null) }
            val result = repository.resendOtp(_email.value.email)
            if (result is PospResult.Success) {
                _email.update { it.copy(isResending = false, resendMessage = PospDocsMessages.CODE_SENT_AGAIN) }
                startResendTimer()
            } else {
                _email.update { it.copy(isResending = false, otpError = PospDocsMessages.notice(result).message) }
            }
        }
    }

    private fun startResendTimer() {
        resendTimerJob?.cancel()
        resendTimerJob = viewModelScope.launch {
            for (seconds in RESEND_SECONDS downTo 0) {
                _email.update { it.copy(resendSeconds = seconds) }
                delay(1_000)
            }
        }
    }

    // ---- shared ------------------------------------------------------------------------------

    private fun isSubmitting() = submitJob?.isActive == true

    private fun submit(block: suspend () -> Unit) {
        if (isSubmitting()) return
        submitJob = viewModelScope.launch { block() }
    }

    private fun cancelSubmit(reset: () -> Unit) {
        submitJob?.cancel()
        submitJob = null
        reset()
    }

    private fun leaveStep(reset: () -> Unit) {
        cancelSubmit(reset)
        send(PospDocsEvent.OpenList)
    }

    private suspend fun logAndUpload(fileKey: String, upload: PospDocumentUpload, verified: PospVerifiedByApi): PospResult<Unit> {
        // With the result, so a file sent as unverified and then verified is logged again
        val logKey = "$fileKey|${verified.value}"
        if (loggedFileKey != logKey) {
            val log = repository.logDocument(upload, verified)
            if (log !is PospResult.Success) return log
            loggedFileKey = logKey
        }
        return repository.uploadDocument(upload).also { if (it is PospResult.Success) loggedFileKey = null }
    }

    /** The message when the file itself is the problem, so it shows under the upload box. */
    private fun fileError(result: PospResult<*>): String? = (result as? PospResult.Rejected)?.reason
        ?.takeIf { it == PospRejection.FILE_EMPTY || it == PospRejection.FILE_TOO_LARGE }
        ?.let(PospDocsMessages::rejection)

    private fun send(event: PospDocsEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    override fun onCleared() {
        // Photos of the user and their documents must not stay behind on the phone
        listOfNotNull(
            _photo.value.photoUri, _education.value.fileUri, _pan.value.fileUri, _address.value.frontUri,
            _address.value.backUri, _bank.value.fileUri, _other.value.gstFileUri,
        ).forEach(files::deleteIfCameraPhoto)
    }

    private companion object {
        private val NOT_KNOWN_AS_SUBMITTED = setOf(PospDocsLock.NONE, PospDocsLock.UNKNOWN, PospDocsLock.KYC_DONE)
        val NETWORK_ERRORS = setOf(ErrorKind.NO_INTERNET, ErrorKind.TIMEOUT)
        const val OTP_LENGTH = 4
        const val PINCODE_LENGTH = 6
        const val RESEND_SECONDS = 59
        val KYC_CAN_START = setOf(PospKycStatus.NOT_DONE, PospKycStatus.FAILED, PospKycStatus.REJECTED)
    }
}
