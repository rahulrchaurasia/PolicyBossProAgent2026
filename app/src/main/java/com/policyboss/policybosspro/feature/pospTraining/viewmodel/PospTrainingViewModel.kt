package com.policyboss.policybosspro.feature.pospTraining.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.policyboss.policybosspro.core.repository.posp.PospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsMessages
import com.policyboss.policybosspro.feature.pospTraining.data.PospReadingSession
import com.policyboss.policybosspro.feature.pospTraining.data.PospTrainingRepository
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingAction
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingEvent
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPhase
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPlace
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPosition
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingState
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * The 30-hour POSP training: dashboard → chapter pages.
 * Time counts only while a page is on screen. It is saved every few minutes and on leaving, and the
 * server alone decides when the training is completed.
 */
@HiltViewModel
class PospTrainingViewModel internal constructor(
    private val training: PospTrainingRepository,
    private val documents: PospDocumentsRepository,
    private val clock: () -> Long,
) : ViewModel() {

    @Inject
    constructor(training: PospTrainingRepository, documents: PospDocumentsRepository) :
        this(training, documents, SystemClock::elapsedRealtime)

    private val _state = MutableStateFlow(PospTrainingState())
    val state = _state.asStateFlow()

    private val _events = Channel<PospTrainingEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    /** Null outside the reader, and in revision. */
    private var session: PospReadingSession? = null
    private var isScreenShown = false
    private var workJob: Job? = null
    private var tickJob: Job? = null

    init {
        load()
    }

    fun onAction(action: PospTrainingAction) {
        when (action) {
            PospTrainingAction.OnBackClick -> onBack()
            PospTrainingAction.OnPrimaryClick -> onPrimary()
            is PospTrainingAction.OnSectionClick ->
                _state.update { it.copy(openSectionId = if (it.openSectionId == action.sectionId) null else action.sectionId) }
            is PospTrainingAction.OnChapterClick -> openChapter(action.sectionId, action.chapterNumber)
            PospTrainingAction.OnNextClick -> turnPage(forward = true)
            PospTrainingAction.OnPreviousClick -> turnPage(forward = false)
            PospTrainingAction.OnRetryTimeClick -> startTime()
            PospTrainingAction.OnLeaveConfirm -> {
                _state.update { it.copy(isLeaveDialogShown = false) }
                showDashboard()
            }
            PospTrainingAction.OnLeaveDismiss -> _state.update { it.copy(isLeaveDialogShown = false) }
            PospTrainingAction.OnScreenShown -> {
                isScreenShown = true
                startTime()
            }
            PospTrainingAction.OnScreenHidden -> {
                isScreenShown = false
                pauseTime()
            }
        }
    }

    private fun onPrimary() {
        val now = _state.value
        when (now.phase) {
            PospTrainingPhase.FAILED -> load()
            PospTrainingPhase.DASHBOARD -> when (now.status) {
                PospTrainingStatus.NOT_STARTED -> startTraining()
                PospTrainingStatus.STARTED -> now.resumePosition()?.let(::openReader)
                PospTrainingStatus.COMPLETED -> send(PospTrainingEvent.OpenExam)
            }
            PospTrainingPhase.LOADING, PospTrainingPhase.READER -> Unit
        }
    }

    private fun onBack() {
        if (_state.value.phase == PospTrainingPhase.READER) leaveReader() else send(PospTrainingEvent.Close)
    }

    // ---- dashboard ---------------------------------------------------------------------------

    private fun load() = work {
        _state.value = PospTrainingState()
        refresh()
    }

    /** The course comes once; the progress is asked every time. */
    private suspend fun refresh() = coroutineScope {
        val courseCall = async { training.getCourse() }
        val progressCall = async { training.getProgress() }
        val course = courseCall.await()
        val progress = progressCall.await()
        if (course is PospResult.Success && progress is PospResult.Success) {
            _state.update { old ->
                val new = old.copy(
                    phase = PospTrainingPhase.DASHBOARD, course = course.data, progress = progress.data, isLoading = false, notice = null
                )
                new.copy(openSectionId = new.resumePosition()?.let { course.data.sections[it.section].id } ?: course.data.sections.first().id)
            }
        } else {
            val failed = if (course is PospResult.Success) progress else course
            _state.update { it.copy(phase = PospTrainingPhase.FAILED, isLoading = false, notice = PospDocsMessages.notice(failed)) }
        }
    }

    private fun startTraining() = work {
        _state.update { it.copy(isLoading = true, notice = null) }
        val started = documents.startTraining()
        if (started !is PospResult.Success) {
            _state.update { it.copy(isLoading = false, notice = PospDocsMessages.notice(started)) }
            return@work
        }
        refresh()
        val now = _state.value
        if (now.phase == PospTrainingPhase.DASHBOARD && now.status == PospTrainingStatus.STARTED) now.resumePosition()?.let(::openReader)
    }

    // ---- reader ------------------------------------------------------------------------------

    private fun openChapter(sectionId: Int, chapterNumber: Int) {
        val now = _state.value
        if (now.phase != PospTrainingPhase.DASHBOARD || now.isLoading) return
        val sections = now.course?.sections.orEmpty()
        val section = sections.indexOfFirst { it.id == sectionId }
        if (section < 0 || !now.canRead(sections[section])) return
        val chapter = sections[section].chapters.indexOfFirst { it.number == chapterNumber }
        if (chapter >= 0) openReader(PospTrainingPosition(section, chapter))
    }

    private fun openReader(position: PospTrainingPosition) {
        val now = _state.value
        val course = now.course ?: return
        val progress = now.progress ?: return
        session = if (now.isRevision) null else PospReadingSession(training, course, progress.completedSeconds, clock)
        _state.update {
            it.copy(
                phase = PospTrainingPhase.READER, position = position, notice = null, isLoading = false,
                readerSeconds = progress.completedSeconds, isClockRunning = false
            )
        }
        savePlace()
        startTime()
    }

    private fun turnPage(forward: Boolean) {
        val now = _state.value
        if (now.phase != PospTrainingPhase.READER || now.isLoading) return
        val at = now.position
        val chapters = now.section?.chapters ?: return
        val to = when {
            forward && !now.isLastPage -> at.copy(page = at.page + 1)
            forward && now.hasNext -> at.copy(chapter = at.chapter + 1, page = 0)
            !forward && !now.isFirstPage -> at.copy(page = at.page - 1)
            !forward && now.hasPrevious -> at.copy(chapter = at.chapter - 1, page = chapters[at.chapter - 1].pages.lastIndex)
            else -> return
        }
        _state.update { it.copy(position = to) }
        savePlace()
    }

    /** Only for "Resume"; a failure is not worth stopping the reader. */
    private fun savePlace() {
        val now = _state.value
        val section = now.section ?: return
        val place = PospTrainingPlace(section.id, now.chapter?.number ?: return, now.page?.number ?: return)
        if (!now.isRevision) viewModelScope.launch { training.savePlace(section, place) }
    }

    /** With the last minutes saved, back to the dashboard; otherwise ask first. */
    private fun leaveReader() {
        val current = session ?: return showDashboard()
        work {
            stopClock()
            _state.update { it.copy(isLoading = true) }
            val saved = withContext(NonCancellable) { current.save() }
            if (saved is PospResult.Success) {
                session = null
                refresh()
            } else {
                _state.update { it.copy(isLoading = false, isLeaveDialogShown = true, notice = timeNotice(saved)) }
            }
        }
    }

    private fun showDashboard() {
        stopClock()
        session = null
        work {
            _state.update { it.copy(isLoading = true) }
            refresh()
        }
    }

    // ---- time --------------------------------------------------------------------------------

    /** The clock starts only after the server has told the saved total. */
    private fun startTime() {
        val current = session ?: return
        val section = _state.value.section ?: return
        if (!canCount(current) || _state.value.isLoading) return
        viewModelScope.launch {
            val opened = withContext(NonCancellable) { current.open(section) }
            when {
                session !== current -> Unit
                opened !is PospResult.Success -> onTimeNotSaved(opened)
                opened.data -> onReadingDone()
                canCount(current) -> {
                    current.startClock()
                    _state.update { it.copy(readerSeconds = current.totalSeconds, isClockRunning = true, notice = null) }
                    tick(current)
                }
            }
        }
    }

    private fun canCount(current: PospReadingSession) =
        session === current && isScreenShown && _state.value.phase == PospTrainingPhase.READER

    private fun tick(current: PospReadingSession) {
        val now = _state.value
        val course = now.course ?: return
        val sectionBefore = now.section?.let { now.secondsOf(it) }
        // Time read earlier in this visit isn't in the dashboard's numbers yet
        val alreadyRead = current.totalSeconds - (now.progress?.completedSeconds ?: 0)
        val untilSectionDone = sectionBefore?.let { course.sectionSeconds - it - alreadyRead }?.takeIf { it > 0 }
        val untilAllDone = (course.totalSeconds - current.totalSeconds).takeIf { it > 0 }
        val stopAfter = listOfNotNull(untilSectionDone, untilAllDone).minOrNull()
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            var savedAt = 0
            while (true) {
                delay(1_000)
                val read = current.readSeconds
                _state.update { it.copy(readerSeconds = current.totalSeconds) }
                if (stopAfter != null && read >= stopAfter) {
                    viewModelScope.launch { onReadingDone() }
                    return@launch
                }
                if (read - savedAt >= SAVE_EVERY_SECONDS) {
                    savedAt = read
                    saveInBackground(current)
                }
            }
        }
    }

    private fun saveInBackground(current: PospReadingSession) = viewModelScope.launch {
        val saved = withContext(NonCancellable) { current.saveAndContinue() }
        when {
            session !== current -> Unit
            saved !is PospResult.Success -> onTimeNotSaved(saved)
            saved.data -> onReadingDone()
        }
    }

    /** The screen may be closing, so this save must not end with the ViewModel. */
    private fun pauseTime() {
        val current = session ?: return
        stopClock()
        viewModelScope.launch {
            val saved = withContext(NonCancellable) { current.save() }
            if (saved !is PospResult.Success && session === current) _state.update { it.copy(notice = timeNotice(saved)) }
        }
    }

    /** Stops the clock: time that can't be saved must not look saved. */
    private fun onTimeNotSaved(result: PospResult<*>) {
        stopClock()
        _state.update { it.copy(notice = timeNotice(result)) }
    }

    /** A section or the whole training has its hours, or the server has closed it. */
    private fun onReadingDone() {
        val current = session ?: return
        val name = _state.value.section?.name.orEmpty()
        work {
            stopClock()
            _state.update { it.copy(isLoading = true) }
            val saved = withContext(NonCancellable) { current.save() }
            if (saved !is PospResult.Success) {
                _state.update { it.copy(isLoading = false) }
                return@work onTimeNotSaved(saved)
            }
            session = null
            refresh()
            val now = _state.value
            when {
                now.phase != PospTrainingPhase.DASHBOARD -> Unit
                now.isRevision -> send(PospTrainingEvent.ShowMessage("You've completed your training."))
                now.course?.sections.orEmpty().any { it.name == name && now.isFinished(it) } ->
                    send(PospTrainingEvent.ShowMessage("$name is complete."))
            }
        }
    }

    private fun stopClock() {
        tickJob?.cancel()
        session?.stopClock()
        _state.update { it.copy(isClockRunning = false, readerSeconds = session?.totalSeconds ?: it.readerSeconds) }
    }

    private fun timeNotice(result: PospResult<*>) =
        PospDocsMessages.notice(result).copy(title = "Your training time has stopped")

    // ---- helpers -----------------------------------------------------------------------------

    private fun send(event: PospTrainingEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    private fun work(block: suspend () -> Unit) {
        if (workJob?.isActive == true) return
        workJob = viewModelScope.launch { block() }
    }

    private companion object {
        /** A crash or a dead battery loses at most this much. */
        const val SAVE_EVERY_SECONDS = 180
    }
}
