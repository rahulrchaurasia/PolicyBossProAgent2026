package com.policyboss.policybosspro.core.repository.posp

import com.policyboss.policybosspro.core.datastore.AppDataManager
import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.ErrorMessages
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospAddressDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospBankBranch
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospCheque
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospCity
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocType
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentRecord
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospDocumentUpload
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospFile
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospOnboardingMapper
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospPanCard
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospPanDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospProfileDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospRejection
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospResult
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospSavedDetails
import com.policyboss.policybosspro.feature.pospDocs.data.model.PospVerifiedByApi
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeRelation
import com.policyboss.policybosspro.feature.pospDocs.util.PospDocValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.serialization.json.JsonElement
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

/** Who is uploading. */
class PospUser(val ssId: String, val mobile: String)

@Singleton
class PospDocumentsRepositoryImpl internal constructor(
    private val api: PospOnboardingApi,
    private val currentUser: suspend () -> PospUser,
) : PospDocumentsRepository {

    @Inject
    constructor(api: PospOnboardingApi, appDataManager: AppDataManager) : this(
        api = api,
        currentUser = { PospUser(ssId = appDataManager.getUserSsId(), mobile = appDataManager.getUserMobile()) },
    )

    override suspend fun getDocumentStatuses(): PospResult<List<PospDocumentRecord>> = call(
        request = { getDocumentStatuses(it.ssId) },
        // As on the website, any other Status means "no documents yet"
        read = { body ->
            if (PospOnboardingMapper.hasStatus(body)) success(PospOnboardingMapper.documentRecords(body))
            else badResponse()
        },
    )

    override suspend fun getSavedDetails(): PospResult<PospSavedDetails?> = call(
        request = { getSavedDetails(it.ssId) },
        read = { success(PospOnboardingMapper.savedDetails(it)) },
    )

    // ---- email -------------------------------------------------------------------------------

    override suspend fun sendOtp(email: String) = call(
        request = { generateOtp(it.mobile, email.trim()) },
        read = { if (PospOnboardingMapper.isOtpSent(it)) success(Unit) else rejected(PospRejection.OTP_NOT_SENT) },
    )

    override suspend fun resendOtp(email: String) = call(
        request = { resendOtp(it.mobile, email.trim()) },
        read = { if (PospOnboardingMapper.isOtpSent(it)) success(Unit) else rejected(PospRejection.OTP_NOT_SENT) },
    )

    override suspend fun verifyOtp(otp: String) = call(
        request = { verifyOtp(it.mobile, otp) },
        read = { it.orReject(PospRejection.OTP_INCORRECT) { } },
    )

    override suspend fun saveEmail(email: String) = call(
        request = { uploadDocuments(textParts("Email_Id" to email.trim(), "User_Id" to it.ssId)) },
        read = { it.orReject(PospRejection.NOT_SAVED) { } },
    )

    // ---- photo -------------------------------------------------------------------------------

    override suspend fun checkPhoto(file: PospFile) = readDocument(PospDocType.PROFILE, "Profile_Photo", file) {
        it.orReject(PospRejection.NOT_VERIFIED) { }
    }

    // ---- PAN ---------------------------------------------------------------------------------

    override suspend fun readPan(file: PospFile): PospResult<PospPanCard> =
        readDocument(PospDocType.PAN, "PanCard", file) { body ->
            body.orReject(PospRejection.NOT_READABLE) { PospOnboardingMapper.panCard(body) }
                .rejectIf(PospRejection.NOT_READABLE) { it.pan.isEmpty() }
        }

    override suspend fun checkPanAvailable(pan: String) = call(
        request = { checkPanStatus(pan, it.ssId) },
        read = { body ->
            when {
                PospOnboardingMapper.isPanTaken(body) -> rejected(PospRejection.PAN_ALREADY_REGISTERED)
                PospOnboardingMapper.isSuccess(body) -> success(Unit)
                // Never go on without a clear answer
                else -> badResponse()
            }
        },
    )

    override suspend fun verifyPan(pan: String): PospResult<PospPanDetails> = call(
        request = {
            verifyPan(mapOf("User_Id" to it.ssId, "Pan_Number" to pan, "Doc_Type" to PospDocType.PAN.name))
        },
        read = { body -> body.orReject(PospRejection.NOT_VERIFIED) { PospOnboardingMapper.panDetails(body) } },
    )

    // ---- bank --------------------------------------------------------------------------------

    override suspend fun readCheque(file: PospFile): PospResult<PospCheque> =
        readDocument(PospDocType.POSP_ACC_DOC, "POSP_Cancel_Cheque", file) { body ->
            body.orReject(PospRejection.NOT_READABLE) { PospOnboardingMapper.cheque(body) }
                .rejectIf(PospRejection.NOT_READABLE) { it.accountNumber.isEmpty() && it.ifsc.isEmpty() }
        }

    override suspend fun findBank(ifsc: String): PospResult<PospBankBranch> = call(
        request = {
            findBank(mapOf("User_Id" to it.ssId, "Ifsc" to ifsc, "doc_type" to PospDocType.POSP_ACC_DOC.name))
        },
        read = { body ->
            body.orReject(PospRejection.BANK_NOT_FOUND) { PospOnboardingMapper.bankBranch(body) }
                .rejectIf(PospRejection.BANK_NOT_FOUND) { it.bankName.isEmpty() || it.branch.isEmpty() }
        },
    )

    override suspend fun verifyBankAccount(accountNumber: String, ifsc: String): PospResult<String> = call(
        request = {
            verifyBankAccount(
                mapOf(
                    "User_Id" to it.ssId,
                    "Account_Number" to accountNumber,
                    "Ifsc_Code" to ifsc,
                    "docType" to PospDocType.POSP_ACC_DOC.name,
                )
            )
        },
        read = { body -> body.orReject(PospRejection.NOT_VERIFIED) { PospOnboardingMapper.beneficiaryName(body) } },
    )

    // ---- address -----------------------------------------------------------------------------

    override suspend fun findCities(pincode: String): PospResult<List<PospCity>> = call(
        request = { getPincodeDetails(pincode) },
        read = { body ->
            PospOnboardingMapper.cities(body).let {
                if (it.isEmpty()) rejected(PospRejection.PINCODE_NOT_FOUND) else success(it)
            }
        },
    )

    // ---- log and upload ----------------------------------------------------------------------

    override suspend fun logDocument(upload: PospDocumentUpload, verified: PospVerifiedByApi): PospResult<Unit> {
        val docTypes = buildList {
            add(upload.docType)
            if (upload is PospDocumentUpload.AddressProof && upload.back != null) add(PospDocType.ADDRESS_PROOF_BACK)
        }
        docTypes.forEach { docType ->
            var result = logOnce(docType, verified)
            // The website repeats a refused log every 3 seconds forever; the app tries once more.
            if (result is PospResult.Rejected && result.reason == PospRejection.NOT_SAVED) {
                delay(LOG_RETRY_MILLIS)
                result = logOnce(docType, verified)
            }
            if (result !is PospResult.Success) return result
        }
        return success(Unit)
    }

    private suspend fun logOnce(docType: PospDocType, verified: PospVerifiedByApi) = call(
        request = {
            updateDocLog(
                mapOf(
                    "Mobile_Number" to it.mobile,
                    "User_Id" to it.ssId,
                    "Verified_By_API" to verified.value,
                    "Uploaded_By_Ss_Id" to it.ssId,
                    "Doc_Type" to docType.name,
                    "Remark" to "",
                )
            )
        },
        read = { it.orReject(PospRejection.NOT_SAVED) { } },
    )

    override suspend fun uploadDocument(upload: PospDocumentUpload): PospResult<Unit> {
        val files: List<Pair<String, PospFile>>
        val fields: List<Pair<String, String>>
        when (upload) {
            is PospDocumentUpload.Photo -> {
                files = listOf("Profile_Photo" to upload.file)
                fields = emptyList()
            }
            is PospDocumentUpload.Education -> {
                files = listOf("Educational_Certificate" to upload.file)
                fields = listOf("Education" to upload.qualification.code.toString())
            }
            is PospDocumentUpload.Pan -> {
                files = listOf("PanCard" to upload.file)
                fields = listOfNotNull(
                    "Pan_No" to upload.pan,
                    "Name_On_PAN" to upload.name.trim(),
                    "DOB_On_PAN" to PospOnboardingMapper.toApiDate(upload.dob),
                    "Father_Name" to upload.fatherName,
                    ("Gender" to upload.gender).takeIf { upload.gender.isNotBlank() },
                )
            }
            is PospDocumentUpload.AddressProof -> {
                files = listOfNotNull(
                    "Address_Proof_Certificate" to upload.front,
                    upload.back?.let { "Address_Proof_Certificate_Back" to it },
                )
                fields = listOf("Address_Proof_Type" to upload.proof.code.toString())
            }
            is PospDocumentUpload.CancelledCheque -> {
                files = listOf("POSP_Cancel_Cheque" to upload.file)
                fields = listOf(
                    "Bank_Account_No" to upload.accountNumber,
                    "Ifsc_Code" to upload.ifsc,
                    "Name_as_in_Bank" to upload.nameInBank,
                    "Bank_Name" to upload.bank.bankName,
                    "Bank_Branch" to upload.bank.branch,
                    "Micr_Code" to upload.bank.micr,
                )
            }
            is PospDocumentUpload.GstCertificate -> {
                files = listOf("GST_CertificateFile" to upload.file)
                fields = listOf("GST_Registration_Number" to upload.gstNumber, "Is_GST_Registration" to "Yes")
            }
        }
        return sendFiles(upload.docType, files, fields, { uploadDocuments(it) }) { body ->
            when {
                PospOnboardingMapper.isSuccess(body) -> success(Unit)
                // Server has no document-log row to attach to (account not set up for POSP upload)
                PospOnboardingMapper.isDocLogMissing(body) -> rejected(PospRejection.DOC_LOG_MISSING)
                else -> rejected(PospRejection.NOT_SAVED)
            }
        }
    }

    override suspend fun removeDocument(docType: PospDocType) = call(
        request = { removeDocument(it.ssId, docType.name) },
        read = { it.orReject(PospRejection.NOT_REMOVED) { } },
    )

    // ---- address, nominee and other details ----------------------------------------------------

    override suspend fun saveAddress(address: PospAddressDetails) = call(
        request = { updateProfile(addressFields(it.ssId, address)) },
        read = { it.orReject(PospRejection.NOT_SAVED) { } },
    )

    private fun addressFields(ssId: String, address: PospAddressDetails): Map<String, String> = buildMap {
        put("User_Id", ssId)
        // "Permanant" is the API's own spelling; the website sends the same address for both, in capitals
        listOf("Present", "Permanant").forEach { kind ->
            put("${kind}_State", address.state)
            put("${kind}_City", address.city)
            put("${kind}_Pincode", address.pincode)
            put("${kind}_Add1", address.line1.trim().uppercase())
            put("${kind}_Add2", address.line2.trim().uppercase())
            put("${kind}_Add3", address.line3.trim().uppercase())
        }
        put("address_proof_type", address.proof.apiName)
    }

    override suspend fun saveProfileDetails(details: PospProfileDetails) = call(
        request = { updateProfile(profileFields(it.ssId, details)) },
        read = { it.orReject(PospRejection.NOT_SAVED) { } },
    )

    private fun profileFields(ssId: String, details: PospProfileDetails): Map<String, String> = buildMap {
        put("User_Id", ssId)
        details.nomineeRelation?.let { put("Nominee_Relationship", it.label) }
        if (details.nomineeRelation != null && details.nomineeRelation != PospNomineeRelation.SELF) {
            put("Nominee_Name", details.nomineeName.trim())
            put("Nominee_DOB_On_Pan", PospOnboardingMapper.toApiDate(details.nomineeDob))
            // As on the website: clears what an earlier nominee left behind
            CLEARED_NOMINEE_FIELDS.forEach { put(it, "") }
        }
        put("Marital_Status", details.maritalStatus.label)
        put("Is_Sale_Experience", yesNo(details.hasSalesExperience))
        details.isGstRegistered?.let { put("Is_GST_Registration", yesNo(it)) }
    }

    private fun yesNo(value: Boolean) = if (value) "Yes" else "No"

    // ---- KYC ---------------------------------------------------------------------------------

    override suspend fun getKycStatus() = call(
        request = { getUserStatus(it.ssId) },
        read = { if (PospOnboardingMapper.isSuccess(it)) success(PospOnboardingMapper.kycStatus(it)) else badResponse() },
    )

    override suspend fun getTraining() = call(
        request = { getUserStatus(it.ssId) },
        read = { if (PospOnboardingMapper.isSuccess(it)) success(PospOnboardingMapper.trainingStatus(it)) else badResponse() },
    )

    override suspend fun startTraining() = call(
        request = { startTraining(it.ssId) },
        read = { it.orReject(PospRejection.TRAINING_NOT_STARTED) { } },
    )

    override suspend fun sendFinalOtp(email: String) = call(
        request = { generateFinalOtp(it.mobile, email.trim()) },
        read = { if (PospOnboardingMapper.isOtpSent(it)) success(Unit) else rejected(PospRejection.OTP_NOT_SENT) },
    )

    override suspend fun verifyFinalOtp(otp: String, email: String) = call(
        request = { verifyFinalOtp(otp, it.mobile, email.trim()) },
        read = { if (PospOnboardingMapper.isOtpSent(it)) success(Unit) else rejected(PospRejection.OTP_INCORRECT) },
    )

    override suspend fun submitRegistration(otp: String) = call(
        request = { sendAppointmentLetter(it.ssId, otp) },
        read = { it.orReject(PospRejection.NOT_SAVED) { } },
    )

    override suspend fun logKycStarted() = call(
        request = {
            updateDocLog(
                mapOf(
                    "User_Id" to it.ssId,
                    "Verified_By_API" to PospVerifiedByApi.NA.value,
                    "Uploaded_By_Ss_Id" to it.ssId,
                    "Doc_Type" to "KYC",
                    "Status" to "Pending",
                )
            )
        },
        read = { it.orReject(PospRejection.NOT_SAVED) { } },
    )

    // ---- calls -------------------------------------------------------------------------------

    private suspend fun <T> readDocument(
        docType: PospDocType,
        fileField: String,
        file: PospFile,
        read: (JsonElement) -> PospResult<T>,
    ) = sendFiles(docType, listOf(fileField to file), emptyList(), { readDocument(it) }, read)

    /** Checks the files on the phone first: an empty or too large one is never sent. */
    private suspend fun <T> sendFiles(
        docType: PospDocType,
        files: List<Pair<String, PospFile>>,
        fields: List<Pair<String, String>>,
        send: suspend PospOnboardingApi.(List<MultipartBody.Part>) -> Response<JsonElement>,
        read: (JsonElement) -> PospResult<T>,
    ): PospResult<T> {
        files.forEach { (_, file) ->
            if (file.sizeBytes <= 0L) return rejected(PospRejection.FILE_EMPTY)
            if (file.sizeBytes > PospDocValidator.MAX_FILE_BYTES) return rejected(PospRejection.FILE_TOO_LARGE)
        }
        return call(
            request = { user ->
                val text = textParts(
                    "Mobile_Number" to user.mobile,
                    "User_Id" to user.ssId,
                    "DocType" to docType.name,
                    *fields.toTypedArray(),
                )
                send(text + files.map { (field, file) -> filePart(field, file) })
            },
            read = { if (PospOnboardingMapper.isTooLarge(it)) rejected(PospRejection.FILE_TOO_LARGE) else read(it) },
        )
    }

    private suspend fun <T> call(
        request: suspend PospOnboardingApi.(PospUser) -> Response<JsonElement>,
        read: (JsonElement) -> PospResult<T>,
    ): PospResult<T> {
        val user = currentUser()
        if (user.ssId.isBlank() || user.ssId == "0" || user.mobile.isBlank()) {
            return rejected(PospRejection.NOT_SIGNED_IN)
        }
        return try {
            val response = api.request(user)
            val body = response.body()
            if (response.isSuccessful && body != null) read(body)
            else PospResult.Failed(ErrorMessages.forHttpCode(response.code()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            PospResult.Failed(ErrorMessages.forThrowable(e))
        }
    }

    private fun textParts(vararg fields: Pair<String, String>) =
        fields.map { (name, value) -> MultipartBody.Part.createFormData(name, value) }

    private fun filePart(field: String, file: PospFile): MultipartBody.Part {
        val body = object : RequestBody() {
            override fun contentType(): MediaType? = file.mimeType.toMediaTypeOrNull()
            override fun contentLength(): Long = file.sizeBytes
            override fun writeTo(sink: BufferedSink) {
                file.open().source().use { sink.writeAll(it) }
            }
        }
        return MultipartBody.Part.createFormData(field, file.name, body)
    }

    private fun <T> success(data: T): PospResult<T> = PospResult.Success(data)
    private fun rejected(reason: PospRejection) = PospResult.Rejected(reason)
    private fun badResponse() = PospResult.Failed(ErrorMessages.of(ErrorKind.BAD_RESPONSE))

    private fun <T> JsonElement.orReject(reason: PospRejection, data: () -> T): PospResult<T> =
        if (PospOnboardingMapper.isSuccess(this)) success(data()) else rejected(reason)

    private fun <T> PospResult<T>.rejectIf(reason: PospRejection, isUnusable: (T) -> Boolean): PospResult<T> =
        if (this is PospResult.Success && isUnusable(data)) rejected(reason) else this

    private companion object {
        const val LOG_RETRY_MILLIS = 3_000L

        val CLEARED_NOMINEE_FIELDS = listOf(
            "Nominee_Pan", "Nominee_Name_On_Pan", "Nominee_First_Name", "Nominee_Middle_Name",
            "Nominee_Last_Name", "Nominee_Gender", "Nominee_Aadhar", "Nominee_Bank_Account_Number",
            "Nominee_Ifsc_Code", "Nominee_Micr_Code", "Nominee_Name_as_in_Bank", "Nominee_Bank_Branch",
            "Nominee_Bank_Name", "Nominee_Bank_City",
        )
    }
}
