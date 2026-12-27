package com.policyboss.policybosspro.feature.pospExam.data

import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.core.repository.posp.callPosp
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospOnboardingMapper
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAnswer
import com.policyboss.policybosspro.feature.pospExam.model.PospExamPaper
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class PospExamRepositoryImpl internal constructor(
    private val api: PospOnboardingApi,
    private val random: Random,
    private val currentUser: suspend () -> PospUser,
) : PospExamRepository {

    @Inject
    constructor(api: PospOnboardingApi, appDataManager: AppDataManager) : this(
        api = api,
        random = Random.Default,
        currentUser = { PospUser(ssId = appDataManager.getUserSsId(), mobile = appDataManager.getUserMobile()) },
    )

    override suspend fun getPastResult(): PospResult<Boolean?> = call(
        request = { getExamResult(it.ssId) },
        // Any other Status means "Result doesn't exist"
        read = { body ->
            when {
                PospOnboardingMapper.isSuccess(body) -> PospResult.Success(PospExamMapper.wasPassed(body))
                PospOnboardingMapper.hasStatus(body) -> PospResult.Success(null)
                else -> badResponse()
            }
        },
    )

    override suspend fun getPaper(): PospResult<PospExamPaper> {
        val trainingId = call(
            request = { getTrainingDetails() },
            read = { body -> PospExamMapper.trainingId(body)?.let { PospResult.Success(it) } ?: noExam() },
        ).orReturn { return it }
        val sections = call(
            request = { getTrainingSections(trainingId) },
            read = { body -> PospExamMapper.sections(body).let { if (it.isEmpty()) noExam() else PospResult.Success(it) } },
        ).orReturn { return it }
        val withQuestions = sections.map { section ->
            val questions = call(
                request = { fetchExamQuestions(section.id, trainingId) },
                read = { body ->
                    PospExamMapper.questions(body, section.id, random).let { if (it.isEmpty()) noExam() else PospResult.Success(it) }
                },
            ).orReturn { return it }
            section.copy(questions = questions)
        }
        return PospResult.Success(PospExamPaper(trainingId, withQuestions))
    }

    override suspend fun markStarted() = updateStatus("Started", "Exam_Started", "Exam_Start_Date" to Instant.now().toString())

    override suspend fun markInProgress() = updateStatus("Inprogress", "Exam_Started")

    override suspend fun markAnswered() = updateStatus("Started", "Exam_Started")

    override suspend fun markPassed() = updateStatus("Completed", "Exam_Completed")

    private suspend fun updateStatus(exam: String, onboarding: String, vararg extra: Pair<String, String>) = call(
        request = {
            updateTrainingSchedule(
                mapOf("Mobile_Number" to it.mobile, "User_Id" to it.ssId, "Exam_Status" to exam, "Onboarding_Status" to onboarding) + extra
            )
        },
        read = ::saved,
    )

    override suspend fun saveAnswers(answers: List<PospExamAnswer>) = call(
        request = { saveExamAnswers(PospExamMapper.answersJson(it.ssId, answers)) },
        read = ::saved,
    )

    override suspend fun sendOtp(email: String) = call(
        request = { generateExamOtp(it.mobile, it.ssId, email.trim()) },
        read = { if (PospOnboardingMapper.isOtpSent(it)) PospResult.Success(Unit) else PospResult.Rejected(PospRejection.OTP_NOT_SENT) },
    )

    override suspend fun verifyOtp(otp: String, email: String) = call(
        request = { verifyExamOtp(otp, it.mobile, email.trim()) },
        read = { if (PospOnboardingMapper.isOtpSent(it)) PospResult.Success(Unit) else PospResult.Rejected(PospRejection.OTP_INCORRECT) },
    )

    override suspend fun getResult(trainingId: Int) = call(
        request = { saveExamResult(trainingId, it.ssId) },
        read = { body ->
            val passed = if (PospOnboardingMapper.isSuccess(body)) PospExamMapper.isPassed(body) else null
            passed?.let { PospResult.Success(it) } ?: badResponse()
        },
    )

    override suspend fun getCertificateUrl(): PospResult<String> {
        val first = call(request = { generateCertificate(it.ssId) }, read = ::certificate)
        // As on the website: the second address only when the first one says no
        return if (first is PospResult.Rejected) call(request = { generateCertificateNew(it.ssId) }, read = ::certificate) else first
    }

    private fun certificate(body: JsonElement): PospResult<String> {
        val url = if (PospOnboardingMapper.isSuccess(body)) PospExamMapper.certificateUrl(body) else null
        return url?.let { PospResult.Success(it) } ?: PospResult.Rejected(PospRejection.CERTIFICATE_NOT_READY)
    }

    private fun saved(body: JsonElement): PospResult<Unit> =
        if (PospOnboardingMapper.isSuccess(body)) PospResult.Success(Unit) else PospResult.Rejected(PospRejection.NOT_SAVED)

    private suspend fun <T> call(
        request: suspend PospOnboardingApi.(PospUser) -> Response<JsonElement>,
        read: (JsonElement) -> PospResult<T>,
    ): PospResult<T> = callPosp(api, currentUser(), request, read)

    private fun noExam() = PospResult.Rejected(PospRejection.EXAM_NOT_AVAILABLE)
    private fun badResponse() = PospResult.Failed(ErrorMessages.of(ErrorKind.BAD_RESPONSE))

    private inline fun <T> PospResult<T>.orReturn(leave: (PospResult<Nothing>) -> Nothing): T = when (this) {
        is PospResult.Success -> data
        is PospResult.Rejected -> leave(this)
        is PospResult.Failed -> leave(this)
    }
}
