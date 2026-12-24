package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.feature.pospDocs.data.model.PospAddressDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospBankBranch
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospCheque
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospCity
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocType
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentRecord
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentUpload
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospFile
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospPanCard
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospPanDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospProfileDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospVerifiedByApi
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining

/**
 * POSP documents, for the logged-in user.
 *
 * Order for each document: verify (photo, PAN, bank) → [logDocument] → [uploadDocument].
 * If the upload fails after the log succeeded, repeat only the upload.
 */
interface PospDocumentsRepository {

    suspend fun getDocumentStatuses(): PospResult<List<PospDocumentRecord>>

    /** Null when the server has nothing yet. */
    suspend fun getSavedDetails(): PospResult<PospSavedDetails?>

    // Only when no email is saved. The code is checked against the mobile.
    suspend fun sendOtp(email: String): PospResult<Unit>
    suspend fun resendOtp(email: String): PospResult<Unit>
    suspend fun verifyOtp(otp: String): PospResult<Unit>
    suspend fun saveEmail(email: String): PospResult<Unit>

    /** NOT_VERIFIED still allows the upload, logged with [PospVerifiedByApi.NO] (as on the website). */
    suspend fun checkPhoto(file: PospFile): PospResult<Unit>

    suspend fun readPan(file: PospFile): PospResult<PospPanCard>

    /** PAN_ALREADY_REGISTERED means stop: no verify, log or upload. */
    suspend fun checkPanAvailable(pan: String): PospResult<Unit>
    suspend fun verifyPan(pan: String): PospResult<PospPanDetails>

    suspend fun readCheque(file: PospFile): PospResult<PospCheque>
    suspend fun findBank(ifsc: String): PospResult<PospBankBranch>

    /** Returns the account holder's name. */
    suspend fun verifyBankAccount(accountNumber: String, ifsc: String): PospResult<String>

    suspend fun findCities(pincode: String): PospResult<List<PospCity>>

    suspend fun logDocument(upload: PospDocumentUpload, verified: PospVerifiedByApi): PospResult<Unit>
    suspend fun uploadDocument(upload: PospDocumentUpload): PospResult<Unit>

    /** Removes an uploaded document from the server, so the step can be filled in again. */
    suspend fun removeDocument(docType: PospDocType): PospResult<Unit>

    suspend fun saveAddress(address: PospAddressDetails): PospResult<Unit>
    suspend fun saveProfileDetails(details: PospProfileDetails): PospResult<Unit>

    suspend fun getKycStatus(): PospResult<PospKycStatus>

    /** Creates the "KYC pending" record its result is saved in. Never call it when KYC is done. */
    suspend fun logKycStarted(): PospResult<Unit>

    suspend fun getTraining(): PospResult<PospTraining>

    /** Only on the user's own tap: the server records the start date. */
    suspend fun startTraining(): PospResult<Unit>

    /** Final registration: OTP to the saved mobile, then its check, then submit. */
    suspend fun sendFinalOtp(email: String): PospResult<Unit>
    suspend fun verifyFinalOtp(otp: String, email: String): PospResult<Unit>
    suspend fun submitRegistration(otp: String): PospResult<Unit>
}
