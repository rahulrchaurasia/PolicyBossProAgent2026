package com.policyboss.policybosspro.feature.pospDocs.data.model

import com.policyboss.policybosspro.feature.pospPayment.model.PospPaymentStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospDocsLock
import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressProof
import com.policyboss.policybosspro.feature.pospDocs.model.PospMaritalStatus
import com.policyboss.policybosspro.feature.pospDocs.model.PospNomineeRelation
import com.policyboss.policybosspro.feature.pospDocs.model.PospQualification
import com.policyboss.policybosspro.feature.pospDocs.model.PospTraining
import java.io.InputStream

/** Every date in this file is dd/MM/yyyy, as shown to the user; the repository converts it for the API. */

sealed interface PospResult<out T> {
    data class Success<T>(val data: T) : PospResult<T>

    /** The server answered, but said no. */
    data class Rejected(val reason: PospRejection) : PospResult<Nothing>

    /** The call itself failed (offline, timeout, server down, unreadable answer). */
    data class Failed(val error: AppError) : PospResult<Nothing>
}

enum class PospRejection {
    FILE_EMPTY,
    FILE_TOO_LARGE,
    NOT_READABLE,
    PAN_ALREADY_REGISTERED,
    NOT_VERIFIED,
    /** remove_documents did not confirm the delete. */
    NOT_REMOVED,
    BANK_NOT_FOUND,
    PINCODE_NOT_FOUND,
    OTP_NOT_SENT,
    OTP_INCORRECT,
    NOT_SAVED,
    /**
     * Upload answered "Document log doesn't exist": the server has no document-log row to attach
     * the file to. Seen when the account was not set up for POSP document upload on the server.
     */
    DOC_LOG_MISSING,
    /** The server would not start the training. */
    TRAINING_NOT_STARTED,
    /** The server sent no chapters. */
    TRAINING_NOT_AVAILABLE,
    /** The server sent no exam sections or questions. */
    EXAM_NOT_AVAILABLE,
    CERTIFICATE_NOT_READY,
    /** The server has no POSP record for this user. */
    POSP_NOT_FOUND,
    /** No SSID or mobile saved: nothing was sent. */
    NOT_SIGNED_IN,
}

/** A picked file. [open] is called for each upload, so the bytes are never kept in memory. */
class PospFile(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val open: () -> InputStream,
)

enum class PospDocType {
    PROFILE, QUALIFICATION, PAN, ADDRESS_PROOF, ADDRESS_PROOF_BACK, POSP_ACC_DOC, GST_CERTIFICATE,
}

/** [NA] when the back office has to check it: education, address proof, GST, and a PAN typed by hand. */
enum class PospVerifiedByApi(val value: String) { YES("Yes"), NO("No"), NA("NA") }

/** One entry of the server's document log. */
data class PospDocumentRecord(
    val docType: String,
    val status: String,
    val verifiedByApi: String,
    val remark: String,
    /** The uploaded file's URL, "" when none. Used for download; [hasFile] is derived from it. */
    val docUrl: String,
) {
    val hasFile: Boolean get() = docUrl.isNotEmpty()
}

// toString() hides personal data, so it can't reach a log or crash report by accident.

data class PospPanCard(val pan: String, val name: String, val dob: String, val fatherName: String) {
    override fun toString() = "PospPanCard(hidden)"
}

data class PospPanDetails(
    val name: String,
    val dob: String,
    val gender: String,
    val address: String,
    val pincode: String,
) {
    override fun toString() = "PospPanDetails(hidden)"
}

data class PospCheque(val accountNumber: String, val ifsc: String) {
    override fun toString() = "PospCheque(hidden)"
}

data class PospBankBranch(val bankName: String, val branch: String, val micr: String)

data class PospCity(val city: String, val state: String)

/** A document with the details that go up with it. */
sealed interface PospDocumentUpload {
    val docType: PospDocType

    class Photo(val file: PospFile) : PospDocumentUpload {
        override val docType = PospDocType.PROFILE
    }

    class Education(val file: PospFile, val qualification: PospQualification) : PospDocumentUpload {
        override val docType = PospDocType.QUALIFICATION
    }

    class Pan(
        val file: PospFile,
        val pan: String,
        val name: String,
        val dob: String,
        val fatherName: String,
        val gender: String,
    ) : PospDocumentUpload {
        override val docType = PospDocType.PAN
    }

    class AddressProof(
        val proof: PospAddressProof,
        val front: PospFile,
        val back: PospFile?,
    ) : PospDocumentUpload {
        override val docType = PospDocType.ADDRESS_PROOF

        init {
            require(proof.needsBackSide == (back != null)) { "Only Voter ID has a back side, and it needs one" }
        }
    }

    class CancelledCheque(
        val file: PospFile,
        val accountNumber: String,
        val ifsc: String,
        val nameInBank: String,
        val bank: PospBankBranch,
    ) : PospDocumentUpload {
        override val docType = PospDocType.POSP_ACC_DOC
    }

    class GstCertificate(val file: PospFile, val gstNumber: String) : PospDocumentUpload {
        override val docType = PospDocType.GST_CERTIFICATE
    }
}

/** Saved on its own before the proof goes up, so a proof never exists without its address. */
class PospAddressDetails(
    val line1: String,
    val line2: String,
    val line3: String,
    val pincode: String,
    val city: String,
    val state: String,
    val proof: PospAddressProof,
)

/** What the server already holds for the user. A field it doesn't send is "" or null. */
class PospSavedDetails(
    /** The date on the user's PAN, dd/MM/yyyy. */
    val userDob: String,
    val hasNominee: Boolean,
    val maritalStatus: PospMaritalStatus?,
    val hasSalesExperience: Boolean?,
    val isGstRegistered: Boolean?,
    val gstNumber: String,
    /** PARTNERPOS users are not asked about GST. */
    val isPartnerPos: Boolean,
    val line1: String,
    val line2: String,
    val line3: String,
    val pincode: String,
    val qualification: PospQualification? = null,
    val pan: String = "",
    val bank: PospSavedBank = PospSavedBank(),
    val training: PospTraining = PospTraining(),
    val payment: PospPaymentStatus = PospPaymentStatus.UNKNOWN,
    /** The end of the documents part: comes after the agreement and its OTP. */
    val hasAppointmentLetter: Boolean = false,
    val city: String = "",
    val state: String = "",
    val addressProof: PospAddressProof? = null,
    /** Null when there is none, or its relation is not one the app offers. */
    val nominee: PospSavedNominee? = null,
    /** How far the submitted application is; NONE until KYC is completed. */
    val lock: PospDocsLock = PospDocsLock.NONE,
    /** A reviewer turned something down, so the application has to be submitted again. */
    val isDocumentRejected: Boolean = false,
) {
    /** Steps 6 and 7 reached the server. */
    val isComplete: Boolean get() = hasNominee && maritalStatus != null && hasSalesExperience != null
}

/** For [PospNomineeRelation.SELF] the name and date are "". [dob] is dd/MM/yyyy. */
data class PospSavedNominee(val relation: PospNomineeRelation, val name: String = "", val dob: String = "")

class PospSavedBank(
    val accountNumber: String = "",
    val ifsc: String = "",
    val bankName: String = "",
    val branch: String = "",
)

/** Nominee and other details: saved together at the end of the flow. */
class PospProfileDetails(
    /** Null when the server already has the nominee: then nothing about the nominee is sent. */
    val nomineeRelation: PospNomineeRelation?,
    val nomineeName: String,
    val nomineeDob: String,
    val maritalStatus: PospMaritalStatus,
    val hasSalesExperience: Boolean,
    /** Null when the user is not asked (PARTNERPOS). */
    val isGstRegistered: Boolean?,
)
