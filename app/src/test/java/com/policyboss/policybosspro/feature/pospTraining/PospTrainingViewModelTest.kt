package com.policyboss.policybosspro.feature.pospTraining

import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.pospDocs.FakePospDocumentsRepository
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospTraining.data.PospReadTime
import com.policyboss.policybosspro.feature.pospTraining.data.PospTrainingRepository
import com.policyboss.policybosspro.feature.pospTraining.model.*
import com.policyboss.policybosspro.feature.pospTraining.viewmodel.PospTrainingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PospTrainingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val failed = PospResult.Failed(ErrorMessages.of(ErrorKind.TIMEOUT))
    private val done = PospResult.Success(Unit)
    private val documents = FakePospDocumentsRepository()
    private val events = mutableListOf<PospTrainingEvent>()
    private val hour = 3600

    private fun section(id: Int, name: String) = PospTrainingSection(id, name, listOf(1, 2).map { c ->
        PospTrainingChapter(c, "Title $c", listOf(1, 2, 3).map { PospTrainingPage(it, "", "<p>$it</p>") })
    })
    private val course = PospTrainingCourse(12, 30 * hour, listOf(section(3, "General Insurance"), section(20, "Life Insurance")))
    private val training = FakeTraining()

    private inner class FakeTraining : PospTrainingRepository {
        val calls = mutableListOf<String>()
        val places = mutableListOf<PospTrainingPlace>()
        var courseResult: PospResult<PospTrainingCourse> = PospResult.Success(course)
        var status = PospTrainingStatus.STARTED
        var saved = 2 * hour
        var sections = mapOf("General Insurance" to 2 * hour, "Life Insurance" to 0)
        var last: PospTrainingPlace? = PospTrainingPlace(3, 2, 2)
        var end: PospResult<Unit> = done
        var save: PospResult<PospReadTime>? = null
        var read: PospResult<PospReadTime>? = null
        var slow = 0L
        override suspend fun getCourse() = courseResult
        override suspend fun getProgress() = PospResult.Success(PospTrainingProgress(status, saved, sections, last)).also { calls += "progress" }
        override suspend fun getReadTime(course: PospTrainingCourse) =
            (read ?: PospResult.Success(PospReadTime.Running(saved))).also { calls += "read" }
        override suspend fun startReading(course: PospTrainingCourse, section: PospTrainingSection) = done.also { calls += "start ${section.id}" }
        override suspend fun endReading(course: PospTrainingCourse, section: PospTrainingSection, totalSeconds: Int): PospResult<Unit> {
            delay(slow)
            return end.also { calls += "end ${section.id} $totalSeconds" }
        }
        override suspend fun saveReadTime(course: PospTrainingCourse, totalSeconds: Int): PospResult<PospReadTime> {
            calls += "save $totalSeconds"
            return save ?: PospResult.Success(PospReadTime.Running(totalSeconds)).also { saved = totalSeconds }
        }
        override suspend fun savePlace(section: PospTrainingSection, place: PospTrainingPlace) = done.also { places += place }
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun trainingTest(body: suspend TestScope.(PospTrainingViewModel) -> Unit) = runTest(dispatcher) {
        val vm = PospTrainingViewModel(training, documents) { testScheduler.currentTime }
        backgroundScope.launch { vm.events.collect { events += it } }
        vm.onAction(PospTrainingAction.OnScreenShown)
        runCurrent()
        training.calls.clear()
        body(vm)
        send(vm, PospTrainingAction.OnScreenHidden)
    }

    private fun TestScope.send(vm: PospTrainingViewModel, action: PospTrainingAction) { vm.onAction(action); runCurrent() }
    private fun TestScope.wait(seconds: Int) { advanceTimeBy(seconds * 1000L); runCurrent() }
    private val PospTrainingViewModel.now get() = state.value

    @Test fun `resume opens the last page and counts on from the server's total`() = trainingTest { vm ->
        assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase); assertEquals(3, vm.now.openSectionId)
        send(vm, PospTrainingAction.OnPrimaryClick)
        assertEquals(PospTrainingPosition(0, 1, 1), vm.now.position)
        assertEquals(listOf("read", "start 3"), training.calls)
        wait(75)
        assertEquals(2 * hour + 75, vm.now.readerSeconds); assertTrue(vm.now.isClockRunning)
        send(vm, PospTrainingAction.OnBackClick)
        assertEquals(listOf("read", "start 3", "end 3 7275", "save 7275", "progress"), training.calls)
        assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase); assertEquals(7275, vm.now.progress?.completedSeconds)
        wait(60)
        assertEquals("no time on the dashboard", 5, training.calls.size)
        send(vm, PospTrainingAction.OnBackClick)
        assertEquals(listOf<PospTrainingEvent>(PospTrainingEvent.Close), events)
    }

    @Test fun `time stops while the screen is hidden`() = trainingTest { vm ->
        send(vm, PospTrainingAction.OnPrimaryClick); wait(10)
        send(vm, PospTrainingAction.OnScreenHidden)
        assertEquals(listOf("end 3 7210", "save 7210"), training.calls.takeLast(2)); assertFalse(vm.now.isClockRunning)
        wait(5000)
        send(vm, PospTrainingAction.OnScreenShown); wait(5)
        assertEquals(7215, vm.now.readerSeconds)
    }

    @Test fun `hidden and shown during a slow save never counts the hidden time`() = trainingTest { vm ->
        training.slow = 2000
        send(vm, PospTrainingAction.OnPrimaryClick); wait(10)
        send(vm, PospTrainingAction.OnScreenHidden); send(vm, PospTrainingAction.OnScreenShown)
        wait(2); wait(5)
        assertEquals(7215, vm.now.readerSeconds)
        assertEquals(listOf("read", "start 3", "end 3 7210", "save 7210", "read", "start 3"), training.calls)
    }

    @Test fun `time is saved every three minutes without stopping the clock`() = trainingTest { vm ->
        send(vm, PospTrainingAction.OnPrimaryClick); wait(365)
        assertEquals(listOf("read", "start 3", "end 3 7380", "save 7380", "start 3", "end 3 7560", "save 7560", "start 3"), training.calls)
        assertEquals(7565, vm.now.readerSeconds)
    }

    @Test fun `a failed save stops the clock, and try again sends the same time`() = trainingTest { vm ->
        training.save = failed
        send(vm, PospTrainingAction.OnPrimaryClick); wait(180)
        assertFalse(vm.now.isClockRunning); assertEquals("Your training time has stopped", vm.now.notice?.title)
        wait(600)
        assertEquals(7380, vm.now.readerSeconds)
        training.save = null; training.calls.clear()
        send(vm, PospTrainingAction.OnRetryTimeClick); wait(1)
        assertEquals("the end was saved already", listOf("save 7380", "read", "start 3"), training.calls)
        assertNull(vm.now.notice); assertEquals(7381, vm.now.readerSeconds)
    }

    @Test fun `nothing is sent when the saved total can't be read`() = trainingTest { vm ->
        training.read = failed
        send(vm, PospTrainingAction.OnPrimaryClick); wait(300)
        assertEquals(listOf("read"), training.calls); assertFalse(vm.now.isClockRunning); assertNotNull(vm.now.notice)
        send(vm, PospTrainingAction.OnBackClick)
        assertEquals("nothing to save, so it just leaves", PospTrainingPhase.DASHBOARD, vm.now.phase)
        assertEquals(2 * hour, training.saved)
    }

    @Test fun `the total never goes below what the server had`() = trainingTest { vm ->
        training.read = PospResult.Success(PospReadTime.Running(0))
        send(vm, PospTrainingAction.OnPrimaryClick); wait(3); send(vm, PospTrainingAction.OnBackClick)
        assertTrue("save 7203" in training.calls)
    }

    @Test fun `leaving with unsaved minutes asks first`() = trainingTest { vm ->
        training.end = failed
        send(vm, PospTrainingAction.OnPrimaryClick); wait(20); send(vm, PospTrainingAction.OnBackClick)
        assertTrue(vm.now.isLeaveDialogShown); assertEquals(PospTrainingPhase.READER, vm.now.phase); assertFalse(vm.now.isLoading)
        send(vm, PospTrainingAction.OnLeaveDismiss); assertFalse(vm.now.isLeaveDialogShown)
        send(vm, PospTrainingAction.OnBackClick); send(vm, PospTrainingAction.OnLeaveConfirm)
        assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase); assertFalse(vm.now.isLeaveDialogShown)
    }

    @Test fun `pages turn across chapters and the place is saved`() = trainingTest { vm ->
        training.places.clear()
        send(vm, PospTrainingAction.OnChapterClick(20, 1))
        assertEquals("Life Insurance", vm.now.section?.name); assertFalse(vm.now.hasPrevious)
        send(vm, PospTrainingAction.OnPreviousClick)
        repeat(3) { send(vm, PospTrainingAction.OnNextClick) }
        assertEquals(PospTrainingPosition(1, 1, 0), vm.now.position)
        send(vm, PospTrainingAction.OnPreviousClick)
        assertEquals(PospTrainingPosition(1, 0, 2), vm.now.position); assertTrue(vm.now.isLastPage)
        repeat(9) { send(vm, PospTrainingAction.OnNextClick) }
        assertEquals(PospTrainingPosition(1, 1, 2), vm.now.position); assertFalse(vm.now.hasNext)
        assertEquals(
            listOf(1 to 1, 1 to 2, 1 to 3, 2 to 1, 1 to 3, 2 to 1, 2 to 2, 2 to 3), training.places.map { it.chapter to it.page }
        )
        assertEquals("one clock for the whole visit", listOf("read", "start 20"), training.calls)
    }

    @Test fun `a finished section closes and the next one starts at its first page`() {
        training.saved = 15 * hour - 5; training.sections = mapOf("General Insurance" to 15 * hour - 5, "Life Insurance" to 0)
        trainingTest { vm ->
            send(vm, PospTrainingAction.OnPrimaryClick)
            training.sections = mapOf("General Insurance" to 15 * hour, "Life Insurance" to 0)
            wait(6)
            assertEquals(listOf("read", "start 3", "end 3 54000", "save 54000", "progress"), training.calls)
            assertEquals(listOf<PospTrainingEvent>(PospTrainingEvent.ShowMessage("General Insurance is complete.")), events)
            assertFalse(vm.now.canRead(course.sections[0])); assertEquals(20, vm.now.openSectionId)
            send(vm, PospTrainingAction.OnChapterClick(3, 1)); assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase)
            send(vm, PospTrainingAction.OnPrimaryClick); assertEquals(PospTrainingPosition(1, 0, 0), vm.now.position)
        }
    }

    @Test fun `only the server completes the training`() {
        training.saved = 30 * hour - 2; training.sections = mapOf("General Insurance" to 15 * hour, "Life Insurance" to 15 * hour - 2)
        training.last = PospTrainingPlace(20, 1, 1)
        trainingTest { vm ->
            send(vm, PospTrainingAction.OnPrimaryClick)
            training.sections = mapOf("General Insurance" to 15 * hour, "Life Insurance" to 15 * hour)
            wait(3)
            assertEquals(PospTrainingStatus.STARTED, vm.now.status)
            assertTrue("both can still be read", course.sections.all { vm.now.canRead(it) })
            training.read = PospResult.Success(PospReadTime.Completed); training.status = PospTrainingStatus.COMPLETED
            send(vm, PospTrainingAction.OnPrimaryClick)
            assertEquals(PospTrainingStatus.COMPLETED, vm.now.status); assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase)
            assertEquals(PospTrainingEvent.ShowMessage("You've completed your training."), events.last())
        }
    }

    @Test fun `after the training, reading sends nothing and the button opens the exam`() {
        training.status = PospTrainingStatus.COMPLETED; training.saved = 30 * hour
        trainingTest { vm ->
            send(vm, PospTrainingAction.OnChapterClick(3, 1)); wait(400); send(vm, PospTrainingAction.OnNextClick)
            send(vm, PospTrainingAction.OnScreenHidden); send(vm, PospTrainingAction.OnScreenShown)
            assertEquals(PospTrainingPosition(0, 0, 1), vm.now.position)
            assertTrue(training.calls.isEmpty()); assertTrue(training.places.isEmpty())
            send(vm, PospTrainingAction.OnBackClick); send(vm, PospTrainingAction.OnPrimaryClick)
            assertEquals(listOf<PospTrainingEvent>(PospTrainingEvent.OpenExam), events)
        }
    }

    @Test fun `a training not started yet is started first`() {
        training.status = PospTrainingStatus.NOT_STARTED; training.saved = 0; training.sections = emptyMap(); training.last = null
        trainingTest { vm ->
            send(vm, PospTrainingAction.OnChapterClick(3, 1)); assertEquals("locked", PospTrainingPhase.DASHBOARD, vm.now.phase)
            documents.trainingStart = PospResult.Rejected(PospRejection.TRAINING_NOT_STARTED)
            send(vm, PospTrainingAction.OnPrimaryClick)
            assertNotNull(vm.now.notice); assertFalse(vm.now.isLoading); assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase)
            documents.trainingStart = done; training.status = PospTrainingStatus.STARTED
            send(vm, PospTrainingAction.OnPrimaryClick); wait(2)
            assertEquals(PospTrainingPhase.READER, vm.now.phase); assertEquals(2, vm.now.readerSeconds)
        }
    }

    @Test fun `a failed load can be tried again`() {
        training.courseResult = failed
        trainingTest { vm ->
            assertEquals(PospTrainingPhase.FAILED, vm.now.phase); assertNotNull(vm.now.notice)
            training.courseResult = PospResult.Success(course)
            send(vm, PospTrainingAction.OnPrimaryClick); assertEquals(PospTrainingPhase.DASHBOARD, vm.now.phase)
        }
    }
}
