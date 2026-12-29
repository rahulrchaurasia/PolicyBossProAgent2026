package com.policyboss.policybosspro.feature.pospExam.data

import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospExam.model.PospExamAnswer
import com.policyboss.policybosspro.feature.pospExam.model.PospExamPaper

/** The POSP exam, for the logged-in user. The server marks it; the app only sends the answers. */
interface PospExamRepository {

    /** True = passed, false = failed, null = not taken yet. */
    suspend fun getPastResult(): PospResult<Boolean?>

    suspend fun getPaper(): PospResult<PospExamPaper>

    /** Tells the server the exam has begun. */
    suspend fun markStarted(): PospResult<Unit>

    /** Between two sections. */
    suspend fun markInProgress(): PospResult<Unit>

    /** All answers are in; comes right before [getResult]. */
    suspend fun markAnswered(): PospResult<Unit>

    suspend fun saveAnswers(answers: List<PospExamAnswer>): PospResult<Unit>

    suspend fun sendOtp(email: String): PospResult<Unit>
    suspend fun verifyOtp(otp: String, email: String): PospResult<Unit>

    /** Marks the saved answers. True = passed. */
    suspend fun getResult(trainingId: Int): PospResult<Boolean>

    /** After a pass: without it the server still counts the exam as open. */
    suspend fun markPassed(): PospResult<Unit>

    /** The certificate's PDF address. */
    suspend fun getCertificateUrl(): PospResult<String>
}
