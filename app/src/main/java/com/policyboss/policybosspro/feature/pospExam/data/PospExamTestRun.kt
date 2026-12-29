package com.policyboss.policybosspro.feature.pospExam.data

import com.policyboss.policybosspro.BuildConfig
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.model.PospNotice
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAnswer

/**
 * === TEST EXAM (SSID 25674) - DEBUG ONLY ===
 * Opens the exam for the test user before the server allows it, to check the screens on a phone.
 * The questions and the OTP message are real; 0000 also passes as the OTP. The start, the answers and the result are NOT sent: a result on
 * the live server can't be undone, and this user still has to take the real exam.
 *
 * TODO(before release): delete this file and its uses in PospExamViewModel (search "PospExamTestRun").
 */
class PospExamTestRun(private val real: PospExamRepository) : PospExamRepository by real {

    override suspend fun markStarted() = notSent()
    override suspend fun markInProgress() = notSent()
    override suspend fun markAnswered() = notSent()
    override suspend fun markPassed() = notSent()
    override suspend fun saveAnswers(answers: List<PospExamAnswer>) = notSent()

    /** [TEST_OTP] passes without the server; any other code is checked for real. */
    override suspend fun verifyOtp(otp: String, email: String): PospResult<Unit> =
        if (otp == TEST_OTP) PospResult.Success(Unit) else real.verifyOtp(otp, email)

    /** Only the server can mark the exam, and asking it would save a result. */
    override suspend fun getResult(trainingId: Int): PospResult<Boolean> = error("A test run has no result")

    override suspend fun getCertificateUrl(): PospResult<String> = PospResult.Rejected(PospRejection.CERTIFICATE_NOT_READY)

    private fun notSent(): PospResult<Unit> = PospResult.Success(Unit)

    companion object {
        private const val TEST_SSID = "25674"
        private const val TEST_OTP = "0000"

        fun isFor(ssId: String) = BuildConfig.DEBUG && ssId.trim() == TEST_SSID

        val START_NOTICE = PospNotice("Test mode", "This is only for testing. Your answers won't be sent or marked.", isError = false)
        val END_NOTICE = PospNotice("Test mode", "This is how a pass looks. Your answers weren't sent or marked, so there is no certificate.", isError = false)
    }
}
