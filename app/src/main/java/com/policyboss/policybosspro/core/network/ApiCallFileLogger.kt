package com.policyboss.policybosspro.core.network

import android.content.Context
import android.util.Log
import com.policyboss.policybosspro.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug-only log of the LATEST quote cycle in `files/docs/apicallLog.txt`
 * (pull it with `./gradlew pullApiLog`):
 * - the last `premium_initiate` request + response, and
 * - the LAST `premium_list_db` response of that same search (request + response).
 *
 * Every `premium_initiate` replaces the whole file, so it never grows and needs no cleanup.
 * The search polls `premium_list_db` for about a minute; each poll replaces the one before, so the
 * file ends up with the prices the app last received. A failed poll never replaces a successful one.
 * A poll whose `search_reference_number` is not the current one
 * (a cancelled search) is ignored.
 * JSON is pretty-printed with a 2-space indent. The file holds keys and customer data:
 * never commit it.
 */
@Singleton
class ApiCallFileLogger internal constructor(
    private val logDirProvider: () -> File?,
    private val isDebug: Boolean,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val timeProvider: () -> LocalTime = { LocalTime.now() }
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        logDirProvider = { context.getExternalFilesDir("docs") ?: File(context.filesDir, "docs") },
        isDebug = BuildConfig.DEBUG
    )

    private val lock = Any()

    @Volatile
    private var currentTrigger: String = ""

    // Guarded by [lock]
    private var initiateSection: String = ""
    private var listSection: String = ""
    private var currentSearchReference: String = ""
    private var pollCount: Int = 0
    private var hasSuccessfulList: Boolean = false

    @OptIn(ExperimentalSerializationApi::class)
    private val prettyJson = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        isLenient = true
    }

    /** Names the quote action (GET_QUOTES, FILTER_APPLY, CPA_CHANGE ...) for the next premium_initiate. */
    fun startNewLogCycle(trigger: String) {
        if (!isDebug) return
        currentTrigger = trigger
    }

    /** Starts a fresh file: this premium_initiate, with an empty premium_list_db section. */
    fun logPremiumInitiate(
        method: String,
        url: String,
        statusCode: Int,
        durationMs: Long,
        rawRequest: String,
        rawResponse: String
    ) {
        if (!isDebug) return
        val searchReference = readString(rawResponse, "Summary", "Request_Unique_Id")
        val section = formatEntry(
            title = "PREMIUM_INITIATE",
            details = listOf(
                "TRIGGER   : ${currentTrigger.ifBlank { "UNKNOWN" }}",
                "DATE/TIME : ${timestamp()}",
                "URL       : $method $url",
                "STATUS    : $statusCode ($durationMs ms)",
                "SRN       : ${searchReference.ifBlank { "(none in response)" }}"
            ),
            requestBody = formatJsonOrRaw(rawRequest),
            responseBody = formatJsonOrRaw(rawResponse)
        )
        synchronized(lock) {
            initiateSection = section
            listSection = ""
            pollCount = 0
            hasSuccessfulList = false
            currentSearchReference = searchReference
            writeFile()
        }
    }

    /** Writes this premium_list_db response in place of the current search's previous one. */
    fun logPremiumListDb(
        method: String,
        url: String,
        statusCode: Int,
        durationMs: Long,
        rawRequest: String,
        rawResponse: String
    ) {
        if (!isDebug) return
        val searchReference = readString(rawRequest, "search_reference_number")
        synchronized(lock) {
            // No premium_initiate yet, or a late poll from an earlier (cancelled) search
            if (currentSearchReference.isBlank() || searchReference != currentSearchReference) return
            pollCount++
            val isSuccess = statusCode in 200..299
            if (!isSuccess && hasSuccessfulList) return
            hasSuccessfulList = isSuccess
            listSection = formatEntry(
                title = "PREMIUM_LIST_DB (last response)",
                details = listOf(
                    "DATE/TIME : ${timestamp()}",
                    "URL       : $method $url",
                    "STATUS    : $statusCode ($durationMs ms)",
                    "SRN       : $searchReference",
                    "POLL      : $pollCount"
                ),
                requestBody = formatJsonOrRaw(rawRequest),
                responseBody = formatJsonOrRaw(rawResponse)
            )
            writeFile()
        }
    }

    /** Caller holds [lock]. */
    private fun writeFile() {
        runCatching {
            val dir = logDirProvider() ?: return
            if (!dir.exists()) dir.mkdirs()
            val logFile = File(dir, LOG_FILE_NAME)
            val content = buildString {
                appendLine(FILE_HEADER)
                appendLine()
                append(initiateSection)
                if (listSection.isNotEmpty()) {
                    appendLine()
                    append(listSection)
                }
            }
            logFile.writeText(content, StandardCharsets.UTF_8)
        }.onFailure { e ->
            Log.e(LOG_TAG, "Write failed", e)
        }
    }

    private fun formatEntry(
        title: String,
        details: List<String>,
        requestBody: String,
        responseBody: String
    ): String = buildString {
        appendLine(SEPARATOR)
        appendLine(title)
        appendLine(SEPARATOR)
        details.forEach { appendLine(it) }
        appendLine(REQUEST_DIVIDER)
        appendLine(requestBody)
        appendLine(RESPONSE_DIVIDER)
        appendLine(responseBody)
    }

    private fun timestamp(): String = "${todayProvider()} ${timeProvider().format(TIME_FORMATTER)}"

    /** A string value at [path] in a JSON object body; blank when missing or not JSON. */
    private fun readString(raw: String, vararg path: String): String = runCatching {
        var element: JsonElement = prettyJson.parseToJsonElement(raw.trim())
        for (key in path) element = (element as JsonObject).getValue(key)
        element.jsonPrimitive.contentOrNull?.trim().orEmpty()
    }.getOrDefault("")

    internal fun formatJsonOrRaw(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "(empty)"
        return runCatching {
            val element = prettyJson.parseToJsonElement(trimmed)
            prettyJson.encodeToString(JsonElement.serializer(), element)
        }.getOrDefault(trimmed)
    }

    companion object {
        private const val LOG_TAG = "ApiCallFileLogger"
        private const val LOG_FILE_NAME = "apicallLog.txt"
        private const val FILE_HEADER =
            "Latest quote cycle (debug only): last premium_initiate + last premium_list_db response of the same search."
        private const val SEPARATOR = "================================================================================"
        private const val REQUEST_DIVIDER = "----------------------------------- REQUEST ------------------------------------"
        private const val RESPONSE_DIVIDER = "----------------------------------- RESPONSE -----------------------------------"
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

        fun noOp(): ApiCallFileLogger = ApiCallFileLogger(
            logDirProvider = { null },
            isDebug = false
        )
    }
}
