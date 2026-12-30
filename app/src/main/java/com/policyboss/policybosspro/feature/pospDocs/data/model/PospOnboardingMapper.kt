package com.policyboss.policybosspro.feature.pospDocs.data.model

import com.policyboss.policybosspro.feature.pospPayment.data.PospPaymentMapper
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.core.network.NetworkConstants
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeRelation
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressProof
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospMaritalStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospQualification
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocStep
import com.policyboss.policybosspro.feature.pospDocs.model.PospKycStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining
import com.policyboss.policybosspro.feature.pospTraining.model.PospTrainingTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
 * Reads the onboarding API's JSON. The field names are the ones the website's own script reads
 * (posp_document_testing.js). A missing or odd value becomes "", never a crash or a made-up value.
 * TODO(test user): check these against real responses.
 */
object PospOnboardingMapper {

    private val uiDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/uuuu")
    private val apiDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-uuuu")
    private val knownDates = listOf("uuuu-MM-dd", "uuuu/MM/dd", "dd-MM-uuuu", "dd/MM/uuuu")
        .map { DateTimeFormatter.ofPattern(it).withResolverStyle(ResolverStyle.STRICT) }

    // ---- answers -----------------------------------------------------------------------------

    /** "Success", or "SUCCESS" from check_pan_status. */
    fun isSuccess(body: JsonElement): Boolean = body.text("Status").equals("Success", ignoreCase = true)

    fun hasStatus(body: JsonElement): Boolean = body.text("Status").isNotEmpty()

    /** The OTP calls answer in `Msg`, not `Status`. */
    fun isOtpSent(body: JsonElement): Boolean = body.text("Msg").equals("Success", ignoreCase = true)

    fun isTooLarge(body: JsonElement): Boolean = body.text("Error") == "Size"

    fun isPanTaken(body: JsonElement): Boolean = body.text("Msg") == "PAN_ALREADY_EXIST"

    /** Upload said the server has no document-log row to attach the file to. */
    fun isDocLogMissing(body: JsonElement): Boolean = body.text("Msg").contains("Document log", ignoreCase = true)

    // ---- data --------------------------------------------------------------------------------

    fun panCard(body: JsonElement): PospPanCard {
        val card = body.at("data", "result", "card_info")
        return PospPanCard(
            pan = card.text("card_number").uppercase(),
            name = card.text("name_on_card"),
            dob = toUiDate(card.text("date_of_birth")),
            fatherName = card.text("father_name"),
        )
    }

    fun panDetails(body: JsonElement): PospPanDetails {
        val result = body.at("data", "result")
        val address = result.at("user_address")
        return PospPanDetails(
            name = result.text("user_full_name"),
            dob = toUiDate(result.text("user_dob")),
            gender = result.text("user_gender"),
            address = address.text("full"),
            pincode = address.text("zip"),
        )
    }

    fun cheque(body: JsonElement): PospCheque {
        val result = body.at("data", "result")
        return PospCheque(
            accountNumber = result.text("account_number").takeUnless { it == "NA" }.orEmpty(),
            ifsc = result.text("ifsc_code").takeUnless { it == "NA" }.orEmpty().uppercase(),
        )
    }

    fun bankBranch(body: JsonElement): PospBankBranch {
        val data = body.at("data")
        val bank = data.at("result") as? JsonObject ?: data.at("Response_Core")
        return PospBankBranch(bankName = bank.text("bank"), branch = bank.text("branch"), micr = bank.text("micr"))
    }

    fun beneficiaryName(body: JsonElement): String = body.at("data", "result").text("beneficiary_name")

    /** The pincode API answers with a bare list. The same city can come more than once. */
    fun cities(body: JsonElement): List<PospCity> = (body as? JsonArray).orEmpty()
        .map { PospCity(city = it.text("City"), state = it.text("StateName")) }
        .filter { it.city.isNotEmpty() }
        .distinctBy { it.city.lowercase() }
        .sortedBy { it.city.lowercase() }

    fun documentRecords(body: JsonElement): List<PospDocumentRecord> =
        (body.at("data") as? JsonArray).orEmpty().takeIf { isSuccess(body) }.orEmpty().map {
            PospDocumentRecord(
                docType = it.text("Doc_Type"),
                status = it.text("Status"),
                verifiedByApi = it.text("Verified_By_API"),
                remark = it.text("Remark"),
                docUrl = absoluteDocUrl(it.text("Doc_URL")),
            )
        }

    /**
     * `Doc_URL` comes back host-less (a path that contains `/onboarding/`). Rebase it onto the
     * current onboarding host, exactly as the website does
     * (`GetUrl() + '/onboarding/' + Doc_URL.split('/onboarding/')[1]`), so Coil and the downloader
     * get a URL they can actually fetch.
     */
    private fun absoluteDocUrl(docUrl: String): String {
        if (docUrl.isBlank()) return ""
        val base = NetworkConstants.QUOTE_API_BASE_URL.trimEnd('/')
        val marker = "/onboarding/"
        return when {
            docUrl.contains(marker) -> base + marker + docUrl.substringAfter(marker)
            docUrl.startsWith("http", ignoreCase = true) -> docUrl
            else -> "$base/${docUrl.trimStart('/')}"
        }
    }

    /**
     * Null when the reply has no user in it. TODO(test user): confirm that the marital status, sales
     * experience and GST fields come back here once saved; they are absent before that.
     */
    fun savedDetails(body: JsonElement): PospSavedDetails? {
        val user = body.at("POSP_USER") as? JsonObject ?: return null
        return PospSavedDetails(
            userDob = toUiDate(user.text("DOB_On_PAN")),
            hasNominee = user.text("Nominee_Relationship") !in NOT_SELECTED,
            maritalStatus = PospMaritalStatus.entries.firstOrNull { it.label == user.text("Marital_Status") },
            hasSalesExperience = yesNo(user.text("Is_Sale_Experience")),
            isGstRegistered = yesNo(user.text("Is_GST_Registration")),
            gstNumber = user.text("GST_Registration_Number"),
            isPartnerPos = user.text("POSP_Sources") == "PARTNERPOS",
            line1 = user.text("Present_Add1"),
            line2 = user.text("Present_Add2"),
            line3 = user.text("Present_Add3"),
            pincode = user.text("Present_Pincode"),
            qualification = PospQualification.entries.firstOrNull { it.code.toString() == user.text("Education") },
            pan = user.known("Pan_No").uppercase(),
            bank = PospSavedBank(
                accountNumber = user.known("Bank_Account_No"),
                ifsc = user.known("Ifsc_Code").uppercase(),
                bankName = user.known("Bank_Name"),
                branch = user.known("Bank_Branch"),
            ),
            training = training(user),
            payment = PospPaymentMapper.status(user),
            city = user.known("Present_City"),
            state = user.known("Present_State"),
            // The server keeps the code; the name is what the address save sends
            addressProof = user.text("Address_Proof_Type").let { type ->
                PospAddressProof.entries.firstOrNull { it.code.toString() == type || it.apiName == type }
            },
            hasAppointmentLetter = user.text("Is_Appointment_Letter_Generated") == "Yes",
            nominee = savedNominee(user),
            lock = when {
                user.text("Is_Doc_Approved") == "Yes" -> PospDocsLock.APPROVED
                user.text("Is_Doc_Verified") == "Yes" -> PospDocsLock.VERIFIED
                // Despite its name, "Yes" only after the final submit, not after the uploads
                user.text("Is_Document_Uploaded") == "Yes" -> PospDocsLock.IN_REVIEW
                user.text("KYC_Status").equals("SUCCESS", ignoreCase = true) && !user.text("Is_KYC_Rejected").equals("Yes", ignoreCase = true) ->
                    PospDocsLock.KYC_DONE
                else -> PospDocsLock.NONE
            },
            isDocumentRejected = user.text("Is_Document_Rejected") == "Yes",
        )
    }

    /** Sent as one `Nominee_Name`; the server returns it in parts, which the website joins again. */
    private fun savedNominee(user: JsonElement): PospSavedNominee? {
        val relation = PospNomineeRelation.entries
            .firstOrNull { it.label.equals(user.text("Nominee_Relationship"), ignoreCase = true) } ?: return null
        if (relation == PospNomineeRelation.SELF) return PospSavedNominee(relation)
        return PospSavedNominee(
            relation = relation,
            name = listOf("Nominee_First_Name", "Nominee_Middle_Name", "Nominee_Last_Name")
                .map { user.known(it) }.filter { it.isNotEmpty() }.joinToString(" "),
            dob = toUiDate(user.text("Nominee_DOB_On_Pan")),
        )
    }

    private fun JsonElement.known(key: String) = text(key).takeUnless { it in NOT_SELECTED }.orEmpty()

    private val NOT_SELECTED = setOf("", "Select", "NA")

    private fun yesNo(value: String): Boolean? = when (value) {
        "Yes" -> true
        "No" -> false
        else -> null
    }

    // ---- training ----------------------------------------------------------------------------

    /** From get_posp_user_status, which has the same training fields as `POSP_USER`. */
    fun trainingStatus(body: JsonElement): PospTraining = training(body.at("data"))

    /** The rules of the website's training page (posp-training-dashboard). */
    private fun training(user: JsonElement?): PospTraining {
        val isCompleted = user.text("Training_Status") == "Completed"
        return PospTraining(
            isStarted = isCompleted || user.text("Training_Start_Date").isNotEmpty(),
            isCompleted = isCompleted,
            completedSeconds = (PospTrainingTime.parse(user.text("Completed_Hours")) ?: 0)
                .coerceAtMost(PospTraining.TOTAL_SECONDS),
            isPanAtIib = user.text("POSP_UploadingDateAtIIB").isNotEmpty(),
            isExamPassed = user.text("Exam_Status") == "Completed",
        )
    }

    // ---- KYC ---------------------------------------------------------------------------------

    fun kycStatus(body: JsonElement): PospKycStatus {
        val user = body.at("data")
        return when {
            user.text("Is_KYC_Rejected").equals("Yes", ignoreCase = true) -> PospKycStatus.REJECTED
            else -> when (user.text("KYC_Status").uppercase()) {
                "SUCCESS" -> PospKycStatus.DONE
                "", "PENDING" -> PospKycStatus.NOT_DONE
                "FAIL", "FAILED" -> PospKycStatus.FAILED
                // TODO(backend): confirm what KYC_Status is while HyperVerge reviews it by hand
                else -> PospKycStatus.IN_REVIEW
            }
        }
    }

    // ---- status ------------------------------------------------------------------------------

    /** The website's labels: Pending + Yes = Verified, Pending + NA = Verification Pending, Pending + No = Invalid. */
    fun status(record: PospDocumentRecord): PospDocStatus = when (record.status) {
        "" -> PospDocStatus.NOT_STARTED
        "Approved", "Verified" -> PospDocStatus.VERIFIED
        "A-Reject", "V-Reject" -> PospDocStatus.REJECTED
        "Pending" -> when {
            // Logged, but the file never arrived: the upload after it failed
            !record.hasFile -> PospDocStatus.NOT_STARTED
            record.verifiedByApi == PospVerifiedByApi.YES.value -> PospDocStatus.VERIFIED
            record.verifiedByApi == PospVerifiedByApi.NA.value -> PospDocStatus.VERIFICATION_PENDING
            else -> PospDocStatus.INVALID
        }
        else -> PospDocStatus.VERIFICATION_PENDING
    }

    /** The document the API calls [docType]; the last entry wins, as on the website. */
    private fun List<PospDocumentRecord>.latest(docType: PospDocType) = lastOrNull { it.docType == docType.name }

    /** KYC has an entry in the document log too, where a reviewer can reject it. */
    fun isKycRejected(records: List<PospDocumentRecord>): Boolean =
        records.lastOrNull { it.docType == "KYC" }?.let(::status) == PospDocStatus.REJECTED

    /** KYC was done or started, and nobody rejected it. */
    fun hasKyc(records: List<PospDocumentRecord>): Boolean =
        records.lastOrNull { it.docType == "KYC" }?.hasFile == true && !isKycRejected(records)

    /** The document a step uploads, or null for a step with no document (nominee). Shared by status, remove and download. */
    fun docTypeFor(step: PospDocStep): PospDocType? = when (step) {
        PospDocStep.SELF_PHOTO -> PospDocType.PROFILE
        PospDocStep.EDUCATION -> PospDocType.QUALIFICATION
        PospDocStep.PAN -> PospDocType.PAN
        PospDocStep.ADDRESS -> PospDocType.ADDRESS_PROOF
        PospDocStep.BANK -> PospDocType.POSP_ACC_DOC
        PospDocStep.NOMINEE -> null
        PospDocStep.OTHER_DETAILS -> PospDocType.GST_CERTIFICATE
    }

    /** The uploaded file's URL for a step, "" when there is none. For the address, the front proof. */
    fun stepDocUrl(step: PospDocStep, records: List<PospDocumentRecord>): String =
        docTypeFor(step)?.let { records.latest(it)?.docUrl }.orEmpty()

    /** The back of a Voter ID, "" when there is none. */
    fun stepBackDocUrl(step: PospDocStep, records: List<PospDocumentRecord>): String =
        if (step == PospDocStep.ADDRESS) records.latest(PospDocType.ADDRESS_PROOF_BACK)?.docUrl.orEmpty() else ""

    /**
     * Status and remark of one step, or null for steps without a document (nominee, other details).
     * A rejected GST certificate is the exception: it opens other details again.
     * A Voter ID whose back side was rejected makes the whole address step rejected.
     */
    fun stepStatus(step: PospDocStep, records: List<PospDocumentRecord>): Pair<PospDocStatus, String?>? {
        val docType = when (step) {
            PospDocStep.NOMINEE -> return null
            PospDocStep.OTHER_DETAILS -> return records.latest(PospDocType.GST_CERTIFICATE)
                ?.takeIf { status(it) == PospDocStatus.REJECTED }
                ?.let { PospDocStatus.REJECTED to it.remark.ifBlank { null } }
            else -> docTypeFor(step)!!
        }
        val back = records.latest(PospDocType.ADDRESS_PROOF_BACK)
            ?.takeIf { step == PospDocStep.ADDRESS && status(it) == PospDocStatus.REJECTED }
        val record = back ?: records.latest(docType) ?: return PospDocStatus.NOT_STARTED to null
        return status(record) to record.remark.ifBlank { null }
    }

    // ---- dates -------------------------------------------------------------------------------

    /** Any format the APIs use → dd/MM/yyyy; "" when it is not a real date. */
    fun toUiDate(value: String): String = parseDate(value)?.format(uiDate).orEmpty()

    /** dd/MM/yyyy → the dd-MM-yyyy the API expects. */
    fun toApiDate(value: String): String = parseDate(value)?.format(apiDate).orEmpty()

    private fun parseDate(value: String): LocalDate? =
        knownDates.firstNotNullOfOrNull { runCatching { LocalDate.parse(value.trim(), it) }.getOrNull() }

    // ---- JSON --------------------------------------------------------------------------------

    private fun JsonElement?.at(vararg keys: String): JsonElement? =
        keys.fold(this) { element, key -> (element as? JsonObject)?.get(key) }

    private fun JsonElement?.text(key: String): String =
        ((this as? JsonObject)?.get(key) as? JsonPrimitive)
            ?.takeUnless { it is JsonNull }?.content?.trim()
            ?.takeUnless { it == "null" || it == "undefined" }.orEmpty()
}
