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

class PremiumInitiateFileLoggerInterceptorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `unarmed calls do not write to apicallLog`() {
        val docsDir = tempFolder.newFolder("docs_unarmed")
        val logger = ApiCallFileLogger(
            logDirProvider = { docsDir },
            isDebug = true
        )
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger, isDebug = true)

        executeCall(
            interceptor = interceptor,
            url = "https://api.policyboss.com:5443/quote/premium_initiate",
            requestJson = """{"vehicle_id":6917}""",
            responseJson = """{"Summary":{"crn":12733303}}"""
        )

        assertFalse(File(docsDir, "apicallLog.txt").exists())
    }

    @Test
    fun `VIEW_QUOTES and APPLY_FILTER arm cycle, clear on initiate, append 4th list hit, and disarm`() {
        val docsDir = tempFolder.newFolder("docs")
        val logFile = File(docsDir, "apicallLog.txt")
        logFile.writeText("STALE_PREVIOUS_LOG_CONTENT")

        val logger = ApiCallFileLogger(
            logDirProvider = { docsDir },
            isDebug = true,
            todayProvider = { LocalDate.of(2026, 12, 3) },
            timeProvider = { LocalTime.of(18, 55, 10) }
        )
        val interceptor = PremiumInitiateFileLoggerInterceptor(logger, isDebug = true)

        // 1. Arm via View Quotes
        logger.startNewLogCycle("VIEW_QUOTES")
        assertTrue(logger.isArmed())

        executeCall(
            interceptor = interceptor,
            url = "https://api.policyboss.com:5443/quote/premium_initiate",
            requestJson = """{"vehicle_id":6917,"is_pa_od":"yes"}""",
            responseJson = """{"Summary":{"crn":12733303}}"""
        )

        val afterInitiate = logFile.readText()
        assertFalse(afterInitiate.contains("STALE_PREVIOUS_LOG_CONTENT"))
        assertTrue(afterInitiate.contains("API       : PREMIUM_INITIATE"))
        assertTrue(afterInitiate.contains("TRIGGER   : VIEW_QUOTES"))
        assertTrue(afterInitiate.contains("  \"vehicle_id\": 6917,"))

        // 2. Hit 1 of premium_list_db appends cleanly below premium_initiate and disarms
        executeCall(
            interceptor = interceptor,
            url = "https://api.policyboss.com:5443/quote/premium_list_db",
            requestJson = """{"hit":1}""",
            responseJson = """{"Summary":{"Status":"complete","Success":14}}"""
        )
        assertFalse(logger.isArmed())

        val afterFirstListHit = logFile.readText()
        assertTrue(afterFirstListHit.contains("API       : PREMIUM_LIST_DB"))
        assertTrue(afterFirstListHit.contains("TRIGGER   : VIEW_QUOTES"))
        assertTrue(afterFirstListHit.contains("\"Status\": \"complete\""))

        // 3. Subsequent hits (2, 3, 4) do nothing
        for (hit in 2..4) {
            executeCall(
                interceptor = interceptor,
                url = "https://api.policyboss.com:5443/quote/premium_list_db",
                requestJson = """{"hit":$hit}""",
                responseJson = """{"Summary":{"Status":"pending","hit":$hit}}"""
            )
            assertEquals(afterFirstListHit, logFile.readText())
        }

        // 4. Stray background call while disarmed does NOT overwrite log
        executeCall(
            interceptor = interceptor,
            url = "https://api.policyboss.com:5443/quote/premium_initiate",
            requestJson = """{"vehicle_id":9999}""",
            responseJson = """{"Summary":{"crn":99999999}}"""
        )
        assertEquals(afterFirstListHit, logFile.readText())

        // 5. Arm via Apply Filter -> clears previous content and logs APPLY_FILTER
        logger.startNewLogCycle("APPLY_FILTER")
        executeCall(
            interceptor = interceptor,
            url = "https://api.policyboss.com:5443/quote/premium_initiate",
            requestJson = """{"vehicle_id":8002}""",
            responseJson = """{"Summary":{"crn":12733305}}"""
        )
        val afterApplyFilter = logFile.readText()
        assertFalse(afterApplyFilter.contains("12733303"))
        assertFalse(afterApplyFilter.contains("PREMIUM_LIST_DB"))
        assertTrue(afterApplyFilter.contains("TRIGGER   : APPLY_FILTER"))
        assertTrue(afterApplyFilter.contains("12733305"))
    }

    @Test
    fun `skips logging when release build or non-logged endpoint`() {
        val docsDir = tempFolder.newFolder("docs_skip")
        val releaseLogger = ApiCallFileLogger(
            logDirProvider = { docsDir },
            isDebug = false
        )
        releaseLogger.startNewLogCycle("VIEW_QUOTES")
        val releaseInterceptor = PremiumInitiateFileLoggerInterceptor(releaseLogger, isDebug = false)
        executeCall(
            interceptor = releaseInterceptor,
            url = "https://api.policyboss.com:5443/quote/premium_initiate",
            requestJson = """{"a":1}""",
            responseJson = """{"b":2}"""
        )

        val debugLogger = ApiCallFileLogger(
            logDirProvider = { docsDir },
            isDebug = true
        )
        debugLogger.startNewLogCycle("VIEW_QUOTES")
        val debugInterceptor = PremiumInitiateFileLoggerInterceptor(debugLogger, isDebug = true)
        executeCall(
            interceptor = debugInterceptor,
            url = "https://api.policyboss.com:5443/quote/premium_summary",
            requestJson = """{"a":1}""",
            responseJson = """{"b":2}"""
        )

        assertFalse(File(docsDir, "apicallLog.txt").exists())
    }

    private fun executeCall(
        interceptor: PremiumInitiateFileLoggerInterceptor,
        url: String,
        requestJson: String,
        responseJson: String
    ): String {
        val mediaType = "application/json".toMediaType()
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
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
