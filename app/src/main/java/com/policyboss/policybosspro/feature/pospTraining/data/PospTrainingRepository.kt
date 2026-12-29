package com.policyboss.policybosspro.feature.pospTraining.data

import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingCourse
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPlace
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingProgress
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingSection

/** The POSP training, for the logged-in user. */
interface PospTrainingRepository {

    /** Every section, chapter and page. Kept while the app runs: the text is the same for everyone. */
    suspend fun getCourse(): PospResult<PospTrainingCourse>

    suspend fun getProgress(): PospResult<PospTrainingProgress>

    /** The saved total, read right before the clock starts. */
    suspend fun getReadTime(course: PospTrainingCourse): PospResult<PospReadTime>

    /** Tells the server that reading of [section] starts now. */
    suspend fun startReading(course: PospTrainingCourse, section: PospTrainingSection): PospResult<Unit>

    /** Ends what [startReading] began. [totalSeconds] is the whole training's time. */
    suspend fun endReading(course: PospTrainingCourse, section: PospTrainingSection, totalSeconds: Int): PospResult<Unit>

    /** REPLACES the saved total, so [totalSeconds] must include the time saved before. */
    suspend fun saveReadTime(course: PospTrainingCourse, totalSeconds: Int): PospResult<PospReadTime>

    /** Where "Resume training" opens next time. */
    suspend fun savePlace(section: PospTrainingSection, place: PospTrainingPlace): PospResult<Unit>
}

sealed interface PospReadTime {
    data class Running(val seconds: Int) : PospReadTime

    /** The server has closed the training; no more time is counted. */
    data object Completed : PospReadTime
}
