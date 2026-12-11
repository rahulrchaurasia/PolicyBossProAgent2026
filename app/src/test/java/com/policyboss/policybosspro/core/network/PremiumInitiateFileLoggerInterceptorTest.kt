package com.policyboss.policybosspro.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/** apicallLog.txt keeps only the latest premium_initiate and the last premium_list_db response. */
class PremiumInitiateFileLoggerInterceptorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val initiateUrl = "https://api.policyboss.com:5443/quote/premium_initiate"
    private val listUrl = "https://api.policyboss.com:5443/quote/premium_list_db"

    private fun initiateResponse(srn: String, crn: Long) =
        """{"Summary":{"Request_Unique_Id":"$srn","crn":$crn}}"""

    private fun listRequest(srn: String) = """{"search_reference_number":"$srn","secret_key":"S"}"""

    private fun logger(dir: File, isDebug: Boolean = true) = ApiCallFileLogger(
        logDirProvider = { dir },
        isDebug = isDebug,
        todayProvider = { LocalDate.of(2026, 12, 4) },
        timeProvider = { LocalTime.of(15, 42, 10) }
    )

    @Test
    fun `premium_initiate replaces the whole file and is labelled with its trigger`() {
        val dir = tempFolder.newFolder("docs")
        val logFile = File(dir, "apicallLog.txt")
        logFile.writeText("OLD_CONTENT")
        val logger = logger(dir)
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger, isDebug = true)

        logger.startNewLogCycle("FILTER_APPLY")
        executeCall(interceptor, initiateUrl, """{"vehicle_id":6917,"crn":0}""", initiateResponse("SRN-A", 12738599))

        val text = logFile.readText()
        assertFalse(text.contains("OLD_CONTENT"))
        assertTrue(text.contains("PREMIUM_INITIATE"))
        assertTrue(text.contains("TRIGGER   : FILTER_APPLY"))
        assertTrue(text.contains("DATE/TIME : 2026-12-04 15:42:10"))
        assertTrue(text.contains("SRN       : SRN-A"))
        // Pretty-printed with a 2-space indent
        assertTrue(text.contains("  \"vehicle_id\": 6917,"))
        assertFalse(text.contains("PREMIUM_LIST_DB"))
    }

    @Test
    fun `only the last premium_list_db response is kept`() {
        val dir = tempFolder.newFolder("docs")
        val logFile = File(dir, "apicallLog.txt")
        val logger = logger(dir)
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger, isDebug = true)

        logger.startNewLogCycle("GET_QUOTES")
        executeCall(interceptor, initiateUrl, """{"crn":0}""", initiateResponse("SRN-A", 12738599))
        for (poll in 1..3) {
            executeCall(interceptor, listUrl, listRequest("SRN-A"), """{"Summary":{"Status":"poll-$poll"}}""")
        }

        val text = logFile.readText()
        assertTrue(text.contains("PREMIUM_INITIATE"))
        assertTrue(text.contains("TRIGGER   : GET_QUOTES"))
        assertEquals(1, Regex("PREMIUM_LIST_DB").findAll(text).count())
        assertTrue(text.contains("PREMIUM_LIST_DB (last response)"))
        assertTrue(text.contains("\"Status\": \"poll-3\""))
        assertTrue(text.contains("POLL      : 3"))
        assertFalse(text.contains("poll-1"))
        assertFalse(text.contains("poll-2"))
        // premium_initiate comes first
        assertTrue(text.indexOf("PREMIUM_INITIATE") < text.indexOf("PREMIUM_LIST_DB"))
    }

    @Test
    fun `a failed poll does not replace a successful one but is replaced by it`() {
        val dir = tempFolder.newFolder("docs")
        val logFile = File(dir, "apicallLog.txt")
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger(dir), isDebug = true)

        executeCall(interceptor, initiateUrl, """{"crn":0}""", initiateResponse("SRN-A", 12738599))
        executeCall(interceptor, listUrl, listRequest("SRN-A"), "server-error-1", code = 500)
        assertTrue(logFile.readText().contains("server-error-1"))

        executeCall(interceptor, listUrl, listRequest("SRN-A"), """{"Summary":{"Status":"good"}}""")
        executeCall(interceptor, listUrl, listRequest("SRN-A"), "server-error-2", code = 500)

        val text = logFile.readText()
        assertTrue(text.contains("\"Status\": \"good\""))
        assertFalse(text.contains("server-error"))
    }

    @Test
    fun `a poll from another search or before any premium_initiate is ignored`() {
        val dir = tempFolder.newFolder("docs")
        val logFile = File(dir, "apicallLog.txt")
        val logger = logger(dir)
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger, isDebug = true)

        executeCall(interceptor, listUrl, listRequest("SRN-X"), """{"Summary":{"Status":"early"}}""")
        assertFalse(logFile.exists())

        logger.startNewLogCycle("CPA_CHANGE")
        executeCall(interceptor, initiateUrl, """{"crn":12738599}""", initiateResponse("SRN-B", 12738599))
        executeCall(interceptor, listUrl, listRequest("SRN-A"), """{"Summary":{"Status":"stale"}}""")

        val text = logFile.readText()
        assertFalse(text.contains("stale"))
        assertFalse(text.contains("PREMIUM_LIST_DB"))
    }

    @Test
    fun `a new premium_initiate clears the previous list section`() {
        val dir = tempFolder.newFolder("docs")
        val logFile = File(dir, "apicallLog.txt")
        val logger = logger(dir)
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger, isDebug = true)

        logger.startNewLogCycle("GET_QUOTES")
        executeCall(interceptor, initiateUrl, """{"crn":0}""", initiateResponse("SRN-A", 12738599))
        executeCall(interceptor, listUrl, listRequest("SRN-A"), """{"Summary":{"Status":"complete-A"}}""")

        logger.startNewLogCycle("VARIANT_CHANGE")
        executeCall(interceptor, initiateUrl, """{"crn":0,"vehicle_id":7001}""", initiateResponse("SRN-B", 12740001))

        val text = logFile.readText()
        assertTrue(text.contains("TRIGGER   : VARIANT_CHANGE"))
        assertTrue(text.contains("SRN-B"))
        assertFalse(text.contains("SRN-A"))
        assertFalse(text.contains("complete-A"))
        assertFalse(text.contains("PREMIUM_LIST_DB"))
    }

    @Test
    fun `release builds and other endpoints write nothing`() {
        val dir = tempFolder.newFolder("docs")
        val releaseLogger = logger(dir, isDebug = false)
        releaseLogger.startNewLogCycle("GET_QUOTES")
        executeCall(
            PremiumInitiateFileLoggerInterceptor(releaseLogger, isDebug = false),
            initiateUrl, """{"a":1}""", initiateResponse("SRN-A", 1)
        )

        val debugLogger = logger(dir)
        executeCall(
            PremiumInitiateFileLoggerInterceptor(debugLogger, isDebug = true),
            "https://api.policyboss.com:5443/quote/premium_summary", """{"a":1}""", """{"b":2}"""
        )

        assertFalse(File(dir, "apicallLog.txt").exists())
    }

    private fun executeCall(
        interceptor: PremiumInitiateFileLoggerInterceptor,
        url: String,
        requestJson: String,
        responseJson: String,
        code: Int = 200
    ): String {
        val mediaType = "application/json".toMediaType()
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("OK")
                    .body(responseJson.toResponseBody(mediaType))
                    .build()
            }
            .build()
        val request = Request.Builder()
            .url(url)
            .post(requestJson.toRequestBody(mediaType))
            .build()
        return client.newCall(request).execute().use { it.body.string() }
    }
}
