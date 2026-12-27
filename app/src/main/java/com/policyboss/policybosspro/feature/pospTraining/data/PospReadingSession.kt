package com.policyboss.policybosspro.feature.pospTraining.data

import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingCourse
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingSection
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Counts and saves the reading time.
 *
 * The server replaces the saved total with whatever is sent. So the clock always starts from the
 * server's own total, and nothing is sent before that total is known.
 *
 * Every call answers true when the server has closed the training.
 *
 * @param knownSeconds the total already seen on the dashboard; the clock never starts below it.
 * @param clock a clock in milliseconds that the user can't change.
 */
class PospReadingSession(
    private val repository: PospTrainingRepository,
    private val course: PospTrainingCourse,
    knownSeconds: Int,
    private val clock: () -> Long,
) {
    private val mutex = Mutex()

    /** Reading that the server knows has started but not that it ended. */
    private var openSection: PospTrainingSection? = null
    private var isEndSaved = false

    private var startSeconds = knownSeconds
    private var countedMs = 0L
    private var runningSince: Long? = null

    /** The whole training's time, with this reading in it. */
    val totalSeconds: Int get() = startSeconds + readSeconds

    /** Read since [open]. */
    val readSeconds: Int get() = ((countedMs + (runningSince?.let { clock() - it } ?: 0L)) / 1000).toInt()

    fun startClock() {
        if (runningSince == null) runningSince = clock()
    }

    /** Takes effect at once, also while a save is on its way. */
    fun stopClock() {
        runningSince?.let { countedMs += clock() - it }
        runningSince = null
    }

    /** Call [startClock] after a success. Time that couldn't be saved before is saved first. */
    suspend fun open(section: PospTrainingSection): PospResult<Boolean> = mutex.withLock {
        val earlier = close()
        if (earlier !is PospResult.Success || earlier.data) return@withLock earlier
        when (val time = repository.getReadTime(course)) {
            is PospResult.Success -> when (val saved = time.data) {
                PospReadTime.Completed -> PospResult.Success(true)
                is PospReadTime.Running -> {
                    startSeconds = maxOf(saved.seconds, totalSeconds)
                    countedMs = 0L
                    runningSince = null
                    begin(section)
                }
            }
            is PospResult.Rejected -> time
            is PospResult.Failed -> time
        }
    }

    /** Saves and carries on; the clock keeps running. */
    suspend fun saveAndContinue(): PospResult<Boolean> = mutex.withLock {
        val section = openSection ?: return@withLock PospResult.Success(false)
        val saved = close()
        if (saved is PospResult.Success && !saved.data) begin(section) else saved
    }

    /** Saves the last minutes. After a failure it can be called again. */
    suspend fun save(): PospResult<Boolean> = mutex.withLock { close() }

    private suspend fun begin(section: PospTrainingSection): PospResult<Boolean> {
        val started = repository.startReading(course, section)
        if (started is PospResult.Success) openSection = section
        return started.with(false)
    }

    private suspend fun close(): PospResult<Boolean> {
        val section = openSection ?: return PospResult.Success(false)
        val seconds = totalSeconds
        if (!isEndSaved) {
            val ended = repository.endReading(course, section, seconds)
            if (ended !is PospResult.Success) return ended.with(false)
            isEndSaved = true
        }
        val saved = repository.saveReadTime(course, seconds)
        if (saved is PospResult.Success) {
            openSection = null
            isEndSaved = false
        }
        return saved.with(saved is PospResult.Success && saved.data == PospReadTime.Completed)
    }

    private fun PospResult<*>.with(isCompleted: Boolean): PospResult<Boolean> = when (this) {
        is PospResult.Success -> PospResult.Success(isCompleted)
        is PospResult.Rejected -> this
        is PospResult.Failed -> this
    }
}
