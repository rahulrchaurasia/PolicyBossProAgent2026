package com.policyboss.policybosspro.feature.pospDocs

import com.policyboss.policybosspro.core.network.ErrorKind
import com.policyboss.policybosspro.core.network.PospOnboardingInterceptor
import com.policyboss.policybosspro.core.network.QuoteRequestIdentityInterceptor
import com.policyboss.policybosspro.core.repository.posp.PospDocumentsRepositoryImpl
import com.policyboss.policybosspro.core.repository.posp.PospUser
import com.policyboss.policybosspro.feature.pospDocs.data.api.PospOnboardingApi
import com.policyboss.policybosspro.feature.pospDocs.data.model.*
import com.policyboss.policybosspro.feature.pospDocs.model.PospAddressProof
import com.policyboss.policybosspro.feature.pospDocs.model.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.net.URLDecoder

/** The real API interface and interceptors over a fake server: nothing reaches the network. */
class PospDocumentsRepositoryTest {

    private class Sent(val method: String, val url: String, val body: String) {
        val form: Map<String, String> = if ("=" !in body || body.startsWith("--")) emptyMap() else
            body.split("&").associate { pair ->
                val (k, v) = pair.split("=", limit = 2)
                URLDecoder.decode(k, "UTF-8") to URLDecoder.decode(v, "UTF-8")
            }

        /** name → value (text parts) or file name (file parts). */
        val parts: Map<String, String> = Regex("name=\"([^\"]+)\"(?:; filename=\"([^\"]+)\")?[\\s\\S]*?\r\n\r\n([\\s\\S]*?)\r\n--")
            .findAll(body).associate { it.groupValues[1] to it.groupValues[2].ifEmpty { it.groupValues[3] } }
    }

    private val sent = mutableListOf<Sent>()
    private val log = StringBuilder()

    private fun repository(
        user: PospUser = PospUser("101", "9000000000"),
        answer: (Request) -> Pair<Int, String>,
    ): PospDocumentsRepositoryImpl {
        val logger = HttpLoggingInterceptor { log.appendLine(it) }.apply { level = HttpLoggingInterceptor.Level.BODY }
        val client = OkHttpClient.Builder()
            .addInterceptor(QuoteRequestIdentityInterceptor(resolveDeviceId = { "device" }))
            .addInterceptor(PospOnboardingInterceptor(logger))
            .addInterceptor(Interceptor { chain ->
                val request = chain.request()
                sent += Sent(request.method, request.url.toString(), request.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }.orEmpty())
                val (code, json) = answer(request)
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("m")
                    .body(json.toResponseBody("application/json".toMediaType())).build()
            }).build()
        val api = Retrofit.Builder().baseUrl("https://horizon.policyboss.com:5443/").client(client)
            .addConverterFactory(Json { isLenient = true }.asConverterFactory("application/json".toMediaType()))
            .build().create(PospOnboardingApi::class.java)
        return PospDocumentsRepositoryImpl(api) { user }
    }

    private fun answering(json: String, code: Int = 200) = repository { code to json }
    private fun file(name: String = "a.jpg", size: Int = 4) =
        ByteArray(size) { 'x'.code.toByte() }.let { PospFile(name, "image/jpeg", it.size.toLong()) { it.inputStream() } }

    private val ok = """{"Status":"Success"}"""
    private val no = """{"Status":"Fail"}"""
    private fun rejected(reason: PospRejection) = PospResult.Rejected(reason)
    private fun <T> PospResult<T>.data() = (this as PospResult.Success).data

    @Test fun `urls match the website and carry no quote identity`() = runTest {
        val r = repository { 200 to """{"Msg":"Success","Status":"Success"}""" }
        r.sendOtp(" a@b.com "); r.resendOtp("a@b.com"); r.verifyOtp("1234")
        r.getDocumentStatuses(); r.checkPanAvailable("ABCPX1234Z"); r.findCities("400001")
        assertEquals(
            listOf(
                "https://api.policyboss.com:5443/generateOTP/9000000000/a@b.com/EduApp/515/EduApp",
                "https://api.policyboss.com:5443/resendOTP/9000000000/a@b.com/EduApp/515/EduApp",
                "https://api.policyboss.com:5443/onboarding/verifyOTP/9000000000/1234",
                "https://api.policyboss.com:5443/onboarding/get_posp_doc_log_details?User_Id=101",
                "https://api.policyboss.com:5443/onboarding/check_pan_status?pan=ABCPX1234Z&ss_id=101",
                "https://api.policyboss.com:5443/onboarding/get_pincode_details?Pincode=400001",
            ),
            sent.map { it.url }
        )
    }

    @Test fun `nothing private is logged`() = runTest {
        val r = answering("""{"Status":"Success","data":{"result":{"user_full_name":"SECRET NAME"}}}""")
        r.verifyPan("ABCPX1234Z"); r.verifyOtp("4321"); r.checkPanAvailable("ABCPX1234Z")
        assertEquals("", log.toString())
    }

    @Test fun `other calls are still logged`() {
        val logger = HttpLoggingInterceptor { log.appendLine(it) }.apply { level = HttpLoggingInterceptor.Level.BODY }
        OkHttpClient.Builder().addInterceptor(PospOnboardingInterceptor(logger)).addInterceptor(Interceptor {
            Response.Builder().request(it.request()).protocol(Protocol.HTTP_1_1).code(200).message("m").body("{}".toResponseBody(null)).build()
        }).build().newCall(Request.Builder().url("https://api.policyboss.com:5443/quote/premium_summary").build()).execute().close()
        assertTrue("premium_summary" in log)
    }

    @Test fun `without an ssid or mobile nothing is sent`() = runTest {
        listOf(PospUser("", "9"), PospUser("0", "9"), PospUser("101", "")).forEach {
            assertEquals(rejected(PospRejection.NOT_SIGNED_IN), repository(it) { 200 to ok }.getDocumentStatuses())
        }
        assertTrue(sent.isEmpty())
    }

    @Test fun `empty and large files are never sent`() = runTest {
        val r = answering(ok)
        assertEquals(rejected(PospRejection.FILE_EMPTY), r.checkPhoto(file(size = 0)))
        val big = PospFile("b.jpg", "image/jpeg", 2L * 1024 * 1024 + 1) { error("must not be opened") }
        assertEquals(rejected(PospRejection.FILE_TOO_LARGE), r.uploadDocument(PospDocumentUpload.Photo(big)))
        assertTrue(sent.isEmpty())
        assertEquals(rejected(PospRejection.FILE_TOO_LARGE), answering("""{"Status":"Fail","Error":"Size","Msg":"x"}""").checkPhoto(file()))
    }

    @Test fun `pan card is read, and odd values become empty`() = runTest {
        val card = answering("""{"Status":"Success","data":{"result":{"card_info":{"card_number":"abcpx1234z","name_on_card":null,"date_of_birth":"1990-12-31","father_name":"F"}}}}""")
            .readPan(file("pan.jpg")).data()
        assertEquals(listOf("ABCPX1234Z", "", "31/12/1990", "F"), listOf(card.pan, card.name, card.dob, card.fatherName))
        assertEquals(mapOf("Mobile_Number" to "9000000000", "User_Id" to "101", "DocType" to "PAN", "PanCard" to "pan.jpg"), sent.single().parts)

        listOf("""{"Status":"Success"}""", """{"Status":"Success","data":[]}""", """{"Status":"Success","data":{"result":"x"}}""", no).forEach {
            assertEquals(rejected(PospRejection.NOT_READABLE), answering(it).readPan(file()))
        }
    }

    @Test fun `pan already registered stops, and an unclear answer is not a yes`() = runTest {
        assertEquals(
            rejected(PospRejection.PAN_ALREADY_REGISTERED),
            answering("""{"Status":"SUCCESS","Msg":"PAN_ALREADY_EXIST","Data":{"First_Name":"Other"}}""").checkPanAvailable("P")
        )
        assertEquals(PospResult.Success(Unit), answering("""{"Status":"SUCCESS","Msg":"NO"}""").checkPanAvailable("P"))
        assertTrue(answering("{}").checkPanAvailable("P") is PospResult.Failed)
    }

    @Test fun `pan verification`() = runTest {
        val d = answering("""{"Status":"Success","data":{"result":{"user_full_name":"N","user_dob":"1990-01-02","user_gender":"M","user_address":{"full":"A","zip":400001}}}}""")
            .verifyPan("ABCPX1234Z").data()
        assertEquals(PospPanDetails("N", "02/01/1990", "M", "A", "400001"), d)
        assertEquals(mapOf("User_Id" to "101", "Pan_Number" to "ABCPX1234Z", "Doc_Type" to "PAN"), sent.single().form)
        assertEquals(rejected(PospRejection.NOT_VERIFIED), answering(no).verifyPan("P"))
    }

    @Test fun `cheque, bank and account`() = runTest {
        assertEquals(PospCheque("123456", "ABCD0123456"), answering("""{"Status":"Success","data":{"result":{"account_number":123456,"ifsc_code":"abcd0123456"}}}""").readCheque(file()).data())
        assertEquals(rejected(PospRejection.NOT_READABLE), answering("""{"Status":"Success","data":{"result":{"account_number":"NA","ifsc_code":"NA"}}}""").readCheque(file()))
        val bank = PospBankBranch("B", "Br", "400")
        listOf("result", "Response_Core").forEach {
            assertEquals(bank, answering("""{"Status":"Success","data":{"$it":{"bank":"B","branch":"Br","micr":"400"}}}""").findBank("I").data())
        }
        assertEquals(rejected(PospRejection.BANK_NOT_FOUND), answering("""{"Status":"Success","data":{"result":{"bank":"B"}}}""").findBank("I"))
        sent.clear()
        assertEquals("NAME", answering("""{"Status":"Success","data":{"result":{"beneficiary_name":"NAME"}}}""").verifyBankAccount("12345", "I").data())
        assertEquals(mapOf("User_Id" to "101", "Account_Number" to "12345", "Ifsc_Code" to "I", "docType" to "POSP_ACC_DOC"), sent.single().form)
    }

    @Test fun `pincode answers with a bare list`() = runTest {
        assertEquals(
            listOf(PospCity("Mumbai", "MH"), PospCity("Thane", "MH")),
            answering("""[{"City":"Thane","StateName":"MH"},{"City":"Mumbai","StateName":"MH"},{"City":"MUMBAI","StateName":"MH"}]""").findCities("4").data()
        )
        assertEquals(rejected(PospRejection.PINCODE_NOT_FOUND), answering("[]").findCities("4"))
    }

    @Test fun `log is repeated once, then gives up`() = runTest {
        val photo = PospDocumentUpload.Photo(file())
        assertEquals(rejected(PospRejection.NOT_SAVED), answering(no).logDocument(photo, PospVerifiedByApi.NO))
        assertEquals(2, sent.size)
        assertEquals(
            mapOf("Mobile_Number" to "9000000000", "User_Id" to "101", "Verified_By_API" to "No", "Uploaded_By_Ss_Id" to "101", "Doc_Type" to "PROFILE", "Remark" to ""),
            sent.first().form
        )
    }

    @Test fun `voter id logs both sides and uploads them together`() = runTest {
        val r = answering(ok)
        val upload = PospDocumentUpload.AddressProof(PospAddressProof.VOTER_ID, file("f.jpg"), file("b.jpg"))
        r.logDocument(upload, PospVerifiedByApi.NA)
        assertEquals(listOf("ADDRESS_PROOF", "ADDRESS_PROOF_BACK"), sent.map { it.form["Doc_Type"] })
        sent.clear()
        r.uploadDocument(upload)
        val parts = sent.single().parts
        assertEquals(listOf("f.jpg", "b.jpg", "6", "ADDRESS_PROOF"), listOf("Address_Proof_Certificate", "Address_Proof_Certificate_Back", "Address_Proof_Type", "DocType").map { parts[it] })
        assertThrows(IllegalArgumentException::class.java) { PospDocumentUpload.AddressProof(PospAddressProof.VOTER_ID, file(), null) }
        assertThrows(IllegalArgumentException::class.java) { PospDocumentUpload.AddressProof(PospAddressProof.PASSPORT, file(), file()) }
    }

    @Test fun `upload fields for the other documents`() = runTest {
        val r = answering(ok)
        val who = mapOf("Mobile_Number" to "9000000000", "User_Id" to "101")
        suspend fun check(upload: PospDocumentUpload, expected: Map<String, String>) {
            sent.clear()
            assertEquals(PospResult.Success(Unit), r.uploadDocument(upload))
            assertEquals(who + expected, sent.single().parts)
        }
        check(PospDocumentUpload.Photo(file("p.jpg")), mapOf("DocType" to "PROFILE", "Profile_Photo" to "p.jpg"))
        check(PospDocumentUpload.Education(file("e.pdf"), PospQualification.GRADUATE), mapOf("DocType" to "QUALIFICATION", "Educational_Certificate" to "e.pdf", "Education" to "4"))
        check(
            PospDocumentUpload.Pan(file("c.jpg"), "ABCPX1234Z", " N ", "02/01/1990", "F", ""),
            mapOf("DocType" to "PAN", "PanCard" to "c.jpg", "Pan_No" to "ABCPX1234Z", "Name_On_PAN" to "N", "DOB_On_PAN" to "02-01-1990", "Father_Name" to "F")
        )
        check(
            PospDocumentUpload.CancelledCheque(file("q.jpg"), "12345", "ABCD0123456", "N", PospBankBranch("B", "Br", "400")),
            mapOf("DocType" to "POSP_ACC_DOC", "POSP_Cancel_Cheque" to "q.jpg", "Bank_Account_No" to "12345", "Ifsc_Code" to "ABCD0123456", "Name_as_in_Bank" to "N", "Bank_Name" to "B", "Bank_Branch" to "Br", "Micr_Code" to "400")
        )
        check(PospDocumentUpload.GstCertificate(file("g.pdf"), "GST1"), mapOf("DocType" to "GST_CERTIFICATE", "GST_CertificateFile" to "g.pdf", "GST_Registration_Number" to "GST1", "Is_GST_Registration" to "Yes"))
    }

    private fun details(relation: PospNomineeRelation, gst: Boolean?) = PospProfileDetails(
        relation, "Nom", "05/06/1960",
        PospMaritalStatus.SINGLE, false, gst
    )

    @Test fun `saved details are read, and a reply without them is nothing saved`() = runTest {
        val user = """{"DOB_On_PAN":"1990-02-01","Nominee_Relationship":"Self","Marital_Status":"Married","Is_Sale_Experience":"No","Is_GST_Registration":"Yes","GST_Registration_Number":"G1","POSP_Sources":"PARTNERPOS","Present_Pincode":400001,"Education":3,"Pan_No":"abcpx1234z","Bank_Account_No":"12345","Ifsc_Code":"ABCD0123456","Bank_Name":"B","Bank_Branch":"Br","Present_City":"MUMBAI","Present_State":"MAHARASHTRA","Address_Proof_Type":"4"}"""
        val d = answering("""{"status":"SUCCESS","POSP":{"Education":"2"},"POSP_USER":$user}""").getSavedDetails().data()!!
        assertEquals(listOf("01/02/1990", true, false, true, "G1", true, "400001"), listOf(d.userDob, d.isComplete, d.hasSalesExperience, d.isGstRegistered, d.gstNumber, d.isPartnerPos, d.pincode))
        assertEquals(listOf(PospQualification.TWELFTH, "ABCPX1234Z"), listOf(d.qualification, d.pan))
        assertEquals(listOf("MUMBAI", "MAHARASHTRA", PospAddressProof.UTILITY_BILL), listOf(d.city, d.state, d.addressProof))
        assertEquals(listOf("12345", "ABCD0123456", "B", "Br"), listOf(d.bank.accountNumber, d.bank.ifsc, d.bank.bankName, d.bank.branch))
        assertEquals("https://horizon.policyboss.com:5443/posps/dsas/view/101", sent.last().url)
        assertEquals("the reply holds bank details", "", log.toString())

        val empty = answering("""{"POSP_USER":{"Nominee_Relationship":"Select","Education":"","Bank_Account_No":null,"Bank_Name":"NA"}}""").getSavedDetails().data()!!
        assertEquals(false, empty.isComplete)
        assertEquals(listOf(null, "", ""), listOf(empty.qualification, empty.bank.accountNumber, empty.bank.bankName))
        listOf("""{"POSP_USER":null}""", "{}", no).forEach { assertEquals(null, answering(it).getSavedDetails().data()) }
    }

    @Test fun `the saved nominee is read back`() = runTest {
        suspend fun nominee(fields: String) = answering("""{"POSP_USER":{$fields}}""").getSavedDetails().data()!!.nominee
        assertEquals(
            PospSavedNominee(PospNomineeRelation.MOTHER, "Asha K Test", "05/06/1960"),
            nominee(""""Nominee_Relationship":"Mother","Nominee_First_Name":"Asha ","Nominee_Middle_Name":"K","Nominee_Last_Name":"Test","Nominee_DOB_On_Pan":"1960-06-05"""")
        )
        assertEquals(
            PospSavedNominee(PospNomineeRelation.SPOUSE, "Asha", ""),
            nominee(""""Nominee_Relationship":"spouse","Nominee_First_Name":"Asha","Nominee_Middle_Name":null,"Nominee_Last_Name":"","Nominee_DOB_On_Pan":""""")
        )
        assertEquals(PospSavedNominee(PospNomineeRelation.SELF), nominee(""""Nominee_Relationship":"SELF","Nominee_First_Name":"Old""""))
        assertEquals(null, nominee(""""Nominee_Relationship":"Select""""))
    }

    @Test fun `the lock follows the server's review flags`() = runTest {
        suspend fun details(fields: String) = answering("""{"POSP_USER":{$fields}}""").getSavedDetails().data()!!
        assertEquals(PospDocsLock.NONE, details("").lock)
        assertEquals(PospDocsLock.NONE, details(""""Is_Document_Uploaded":"No"""").lock)
        assertEquals(PospDocsLock.IN_REVIEW, details(""""Is_Document_Uploaded":"Yes","Is_Doc_Verified":"No"""").lock)
        assertEquals(PospDocsLock.VERIFIED, details(""""Is_Document_Uploaded":"Yes","Is_Doc_Verified":"Yes","Is_Doc_Approved":"No"""").lock)
        assertEquals(PospDocsLock.APPROVED, details(""""Is_Doc_Verified":"Yes","Is_Doc_Approved":"Yes"""").lock)
        assertEquals(PospDocsLock.KYC_DONE, details(""""KYC_Status":"SUCCESS","Is_KYC_Rejected":"No","Is_Document_Uploaded":"No"""").lock)
        assertEquals(PospDocsLock.NONE, details(""""KYC_Status":"SUCCESS","Is_KYC_Rejected":"Yes"""").lock)
        assertEquals(PospDocsLock.NONE, details(""""KYC_Status":"Pending"""").lock)
        assertEquals(PospDocsLock.IN_REVIEW, details(""""KYC_Status":"SUCCESS","Is_Document_Uploaded":"Yes"""").lock)
        assertEquals(true, details(""""Is_Document_Rejected":"Yes"""").isDocumentRejected)
    }

    @Test fun `a nominee that is saved already is not sent again`() = runTest {
        answering(ok).saveProfileDetails(PospProfileDetails(null, "", "", PospMaritalStatus.SINGLE, true, true))
        assertEquals(setOf("User_Id", "Marital_Status", "Is_Sale_Experience", "Is_GST_Registration"), sent.single().form.keys)
    }

    @Test fun `address goes out in capitals, as present and permanent`() = runTest {
        answering(ok).saveAddress(PospAddressDetails("1 Street ", "Area", "", "400001", "Mumbai", "Maharashtra", PospAddressProof.VOTER_ID))
        assertEquals("https://api.policyboss.com:5443/onboarding/update_posp_user_test", sent.single().url)
        val both = listOf("Present", "Permanant").flatMap {
            listOf("${it}_State" to "Maharashtra", "${it}_City" to "Mumbai", "${it}_Pincode" to "400001", "${it}_Add1" to "1 STREET", "${it}_Add2" to "AREA", "${it}_Add3" to "")
        }
        assertEquals(both.toMap() + mapOf("User_Id" to "101", "address_proof_type" to "Voter ID Card"), sent.single().form)
    }

    @Test fun `profile details for self and for another nominee`() = runTest {
        val r = answering(ok)
        r.saveProfileDetails(details(PospNomineeRelation.SELF, gst = null))
        val self = sent.single().form
        assertEquals("No", self["Is_Sale_Experience"])
        assertFalse("Nominee_Name" in self); assertFalse("Nominee_DOB_On_Pan" in self); assertFalse("Is_GST_Registration" in self)
        sent.clear()
        r.saveProfileDetails(details(PospNomineeRelation.MOTHER, gst = true))
        val other = sent.single().form
        assertEquals(listOf("Mother", "Nom", "05-06-1960", "", "Yes"), listOf("Nominee_Relationship", "Nominee_Name", "Nominee_DOB_On_Pan", "Nominee_Pan", "Is_GST_Registration").map { other[it] })
    }

    @Test fun `kyc is logged as pending like the website, and its status is read`() = runTest {
        answering(ok).logKycStarted()
        assertEquals("https://api.policyboss.com:5443/onboarding/update_doc_log", sent.last().url)
        assertEquals(mapOf("User_Id" to "101", "Verified_By_API" to "NA", "Uploaded_By_Ss_Id" to "101", "Doc_Type" to "KYC", "Status" to "Pending"), sent.last().form)
        mapOf(
            """"KYC_Status":"SUCCESS","Is_KYC_Rejected":"No"""" to PospKycStatus.DONE,
            """"KYC_Status":"SUCCESS","Is_KYC_Rejected":"Yes"""" to PospKycStatus.REJECTED,
            """"KYC_Status":"FAIL"""" to PospKycStatus.FAILED,
            """"KYC_Status":"Pending"""" to PospKycStatus.NOT_DONE,
            """"KYC_Status":null""" to PospKycStatus.NOT_DONE,
            """"Pan_No":"x"""" to PospKycStatus.NOT_DONE,
            """"KYC_Status":"manualReview"""" to PospKycStatus.IN_REVIEW,
        ).forEach { (fields, status) ->
            assertEquals(fields, PospResult.Success(status), answering("""{"Status":"Success","data":{$fields}}""").getKycStatus())
        }
        assertEquals("https://api.policyboss.com:5443/onboarding/get_posp_user_status?Ss_Id=101", sent.last().url)
        assertTrue(answering(no).getKycStatus() is PospResult.Failed)
    }

    @Test fun `training is read the same from both servers, and started like the website`() = runTest {
        mapOf(
            """"Training_Status":"","Training_Start_Date":null,"Completed_Hours":null""" to PospTraining(),
            """"Training_Status":"Started","Training_Start_Date":"2026-12-18T16:02:50.000Z","Completed_Hours":"12:30:00"""" to PospTraining(isStarted = true, completedSeconds = 12 * 3600 + 30 * 60),
            """"Training_Status":"Completed","Training_Start_Date":"2026-12-18T16:02:50.000Z","Completed_Hours":"30:00:00","Exam_Status":"","POSP_UploadingDateAtIIB":null""" to PospTraining(true, true, 30 * 3600),
            """"Training_Status":"Completed","Completed_Hours":"30:00:00","Exam_Status":"Completed","POSP_UploadingDateAtIIB":"2026-12-22T00:00:00.000Z"""" to PospTraining(true, true, 30 * 3600, isPanAtIib = true, isExamPassed = true),
        ).forEach { (fields, training) ->
            assertEquals(PospResult.Success(training), answering("""{"Status":"Success","data":{$fields}}""").getTraining())
            assertEquals(training, answering("""{"POSP_USER":{$fields}}""").getSavedDetails().data()!!.training)
        }
        assertEquals(PospResult.Success(Unit), answering("""{"Status":"SUCCESS"}""").startTraining())
        assertEquals("GET", sent.last().method)
        assertEquals("https://api.policyboss.com:5443/onboarding/start_training_call?ss_id=101", sent.last().url)
        assertEquals(PospResult.Rejected(PospRejection.TRAINING_NOT_STARTED), answering("""{"Status":"FAIL"}""").startTraining())
    }

    @Test fun `failures get their own kind`() = runTest {
        fun kind(r: PospResult<*>) = (r as PospResult.Failed).error.kind
        assertEquals(ErrorKind.SERVER_UNAVAILABLE, kind(answering("{}", 503).getDocumentStatuses()))
        assertEquals(ErrorKind.BAD_RESPONSE, kind(answering("<html>").getDocumentStatuses()))
        assertEquals(ErrorKind.BAD_RESPONSE, kind(answering("{}").getDocumentStatuses()))
        // A new user: the server has no document log yet
        assertEquals(emptyList<PospDocumentRecord>(), answering(no).getDocumentStatuses().data())
        assertEquals(ErrorKind.NO_INTERNET, kind(repository { throw IOException("network unreachable") }.getDocumentStatuses()))
    }

    @Test fun `statuses map as on the website`() = runTest {
        val records = answering("""{"Status":"Success","data":[
            {"Doc_Type":"PROFILE","Status":"Pending","Verified_By_API":"Yes","Doc_URL":"u"},
            {"Doc_Type":"QUALIFICATION","Status":"Pending","Verified_By_API":"NA","Doc_URL":"u"},
            {"Doc_Type":"PAN","Status":"Pending","Verified_By_API":"No","Doc_URL":"u"},
            {"Doc_Type":"ADDRESS_PROOF","Status":"Approved","Doc_URL":"u"},
            {"Doc_Type":"ADDRESS_PROOF_BACK","Status":"V-Reject","Remark":"Not clear","Doc_URL":"u"},
            {"Doc_Type":"POSP_ACC_DOC","Status":"Pending","Verified_By_API":"Yes","Doc_URL":null}]}""").getDocumentStatuses().data()
        val map = PospDocStep.entries.associateWith { PospOnboardingMapper.stepStatus(it, records) }
        assertEquals(PospDocStatus.VERIFIED, map[PospDocStep.SELF_PHOTO]?.first)
        assertEquals(PospDocStatus.VERIFICATION_PENDING, map[PospDocStep.EDUCATION]?.first)
        assertEquals(PospDocStatus.INVALID, map[PospDocStep.PAN]?.first)
        assertEquals(PospDocStatus.REJECTED to "Not clear", map[PospDocStep.ADDRESS])
        assertEquals(PospDocStatus.NOT_STARTED, map[PospDocStep.BANK]?.first) // logged, but the file never arrived
        assertEquals(null, map[PospDocStep.NOMINEE])
        assertEquals(PospDocStatus.NOT_STARTED to null, PospOnboardingMapper.stepStatus(PospDocStep.PAN, emptyList()))
    }
}
