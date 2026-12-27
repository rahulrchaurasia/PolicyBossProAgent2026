package com.policyboss.policybosspro.feature.pospTraining.data

import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.core.repository.posp.callPosp
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospOnboardingMapper
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingCourse
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingPlace
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingProgress
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingSection
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingStatus
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PospTrainingRepositoryImpl internal constructor(
    private val api: PospOnboardingApi,
    private val currentUser: suspend () -> PospUser,
) : PospTrainingRepository {

    @Inject
    constructor(api: PospOnboardingApi, appDataManager: AppDataManager) : this(
        api = api,
        currentUser = { PospUser(ssId = appDataManager.getUserSsId(), mobile = appDataManager.getUserMobile()) },
    )

    @Volatile
    private var savedCourse: PospTrainingCourse? = null

    override suspend fun getCourse(): PospResult<PospTrainingCourse> {
        savedCourse?.let { return PospResult.Success(it) }
        val details = call(
            request = { getTrainingDetails() },
            read = { body -> PospTrainingMapper.details(body)?.let { PospResult.Success(it) } ?: noCourse() },
        ).orReturn { return it }
        val sections = call(
            request = { getTrainingModules(details.trainingId) },
            read = { body -> PospTrainingMapper.sections(body).let { if (it.isEmpty()) noCourse() else PospResult.Success(it) } },
        ).orReturn { return it }
        val withChapters = call(
            request = { getTrainingPages(sections.joinToString(",") { it.id.toString() }) },
            read = { body ->
                val filled = sections.map { PospTrainingMapper.withChapters(it, body) }
                if (filled.any { it.chapters.isEmpty() }) noCourse() else PospResult.Success(filled)
            },
        ).orReturn { return it }
        val course = PospTrainingCourse(details.trainingId, details.totalSeconds, withChapters)
        savedCourse = course
        return PospResult.Success(course)
    }

    override suspend fun getProgress(): PospResult<PospTrainingProgress> {
        val status = call(
            request = { getUserStatus(it.ssId) },
            read = { if (PospOnboardingMapper.isSuccess(it)) PospResult.Success(it) else badResponse() },
        ).orReturn { return it }
        val withoutSections = PospTrainingMapper.progress(status, null)
        if (withoutSections.status == PospTrainingStatus.NOT_STARTED) return PospResult.Success(withoutSections)
        val sections = call(
            request = { getSectionTimer(it.ssId) },
            // Any other Status: no section times yet
            read = { if (PospOnboardingMapper.hasStatus(it)) PospResult.Success(it) else badResponse() },
        ).orReturn { return it }
        return PospResult.Success(PospTrainingMapper.progress(status, sections.takeIf { PospOnboardingMapper.isSuccess(it) }))
    }

    override suspend fun getReadTime(course: PospTrainingCourse) = call(
        request = { updateTrainingSchedule(mapOf("User_Id" to it.ssId) + scheduleOf(course)) },
        read = { body ->
            val seconds = if (PospOnboardingMapper.isSuccess(body)) PospTrainingMapper.completedSeconds(body) else null
            when {
                PospTrainingMapper.isTrainingCompleted(body) -> PospResult.Success(PospReadTime.Completed)
                seconds != null -> PospResult.Success(PospReadTime.Running(seconds))
                else -> badResponse()
            }
        },
    )

    override suspend fun startReading(course: PospTrainingCourse, section: PospTrainingSection) =
        saveHistory("Start", course, section, timer = "")

    override suspend fun endReading(course: PospTrainingCourse, section: PospTrainingSection, totalSeconds: Int) =
        saveHistory("End", course, section, timer = PospTrainingTime.format(totalSeconds.coerceIn(0, course.totalSeconds)))

    private suspend fun saveHistory(slot: String, course: PospTrainingCourse, section: PospTrainingSection, timer: String) = call(
        request = {
            saveTrainingHistory(
                mapOf(
                    "Training_Slot" to slot,
                    "Mobile_Number" to it.mobile,
                    "User_Id" to it.ssId,
                    "timer" to timer,
                    "Training_Id" to course.trainingId.toString(),
                    "Section_Id" to section.id.toString(),
                    "Section_Name" to section.name,
                    "Training_Timing" to PospTrainingTime.format(course.totalSeconds),
                    // The website's login session; it sends "" too when there is none
                    "Session_Id" to "",
                )
            )
        },
        read = ::saved,
    )

    override suspend fun saveReadTime(course: PospTrainingCourse, totalSeconds: Int): PospResult<PospReadTime> {
        val completed = totalSeconds.coerceIn(0, course.totalSeconds)
        return call(
            request = {
                updateTrainingSchedule(
                    mapOf(
                        "Mobile_Number" to it.mobile,
                        "User_Id" to it.ssId,
                        "remaining_hours" to PospTrainingTime.format(course.totalSeconds - completed),
                        "completed_hours" to PospTrainingTime.format(completed),
                        "training_timing" to PospTrainingTime.format(course.totalSeconds),
                    ) + scheduleOf(course)
                )
            },
            read = { body ->
                when {
                    PospTrainingMapper.isTrainingCompleted(body) -> PospResult.Success(PospReadTime.Completed)
                    PospOnboardingMapper.isSuccess(body) -> PospResult.Success(PospReadTime.Running(completed))
                    else -> PospResult.Rejected(PospRejection.NOT_SAVED)
                }
            },
        )
    }

    /** The website always names the first section here, whichever one is being read. */
    private fun scheduleOf(course: PospTrainingCourse) = course.sections.first().let {
        mapOf("Training_Id" to course.trainingId.toString(), "Section_Id" to it.id.toString(), "Section_Name" to it.name)
    }

    override suspend fun savePlace(section: PospTrainingSection, place: PospTrainingPlace) = call(
        request = {
            saveTrainingPlace(
                mapOf(
                    "mobileno" to it.mobile,
                    "User_Id" to it.ssId,
                    "Module_Id" to section.id.toString(),
                    // The website's name for the chapter
                    "Content_Id" to place.chapter.toString(),
                    "Module_Name" to section.name,
                    "Page_Id" to place.page.toString(),
                )
            )
        },
        read = ::saved,
    )

    private fun saved(body: JsonElement): PospResult<Unit> =
        if (PospOnboardingMapper.isSuccess(body)) PospResult.Success(Unit) else PospResult.Rejected(PospRejection.NOT_SAVED)

    private suspend fun <T> call(
        request: suspend PospOnboardingApi.(PospUser) -> Response<JsonElement>,
        read: (JsonElement) -> PospResult<T>,
    ): PospResult<T> = callPosp(api, currentUser(), request, read)

    private fun noCourse() = PospResult.Rejected(PospRejection.TRAINING_NOT_AVAILABLE)
    private fun badResponse() = PospResult.Failed(ErrorMessages.of(ErrorKind.BAD_RESPONSE))

    private inline fun <T> PospResult<T>.orReturn(leave: (PospResult<Nothing>) -> Nothing): T = when (this) {
        is PospResult.Success -> data
        is PospResult.Rejected -> leave(this)
        is PospResult.Failed -> leave(this)
    }
}
