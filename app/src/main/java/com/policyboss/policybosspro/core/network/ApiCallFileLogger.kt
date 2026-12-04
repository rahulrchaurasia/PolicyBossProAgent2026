package com.policyboss.policybosspro.core.network

import android.content.Context
import android.util.Log
import com.policyboss.policybosspro.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Debug-only, cycle-armed file logger for `premium_initiate` and the 4th hit of `premium_list_db`.
 * Writes 2-space beautified JSON into `files/docs/apicallLog.txt` on [Dispatchers.IO].
 */
@Singleton
class ApiCallFileLogger internal constructor(
    private val logDirProvider: () -> File?,
    private val isDebug: Boolean,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val timeProvider: () -> LocalTime = { LocalTime.now() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        logDirProvider = { context.getExternalFilesDir("docs") ?: File(context.filesDir, "docs") },
        isDebug = BuildConfig.DEBUG
    )

    private val lock = Any()
    private val isCycleArmed = AtomicBoolean(false)
    private val premiumListDbHitCount = AtomicInteger(0)

    @Volatile
    private var currentTrigger: String = ""

    @OptIn(ExperimentalSerializationApi::class)
    private val prettyJson = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        isLenient = true
    }

    fun startNewLogCycle(trigger: String) {
        if (!isDebug) return
        currentTrigger = trigger
        premiumListDbHitCount.set(0)
        isCycleArmed.set(true)
    }

    fun isArmed(): Boolean = isDebug && isCycleArmed.get()

    fun resetListHitCounter() {
        premiumListDbHitCount.set(0)
    }

    fun incrementAndGetListHit(): Int = premiumListDbHitCount.incrementAndGet()

    fun logPremiumInitiate(
        method: String,
        url: String,
        statusCode: Int,
        durationMs: Long,
        rawRequest: String,
        rawResponse: String
    ) {
        if (!isDebug) return
        val trigger = currentTrigger.ifBlank { "UNKNOWN" }
        val reqBody = formatJsonOrRaw(rawRequest)
        val respBody = formatJsonOrRaw(rawResponse)

        runCatching {
            runBlocking(ioDispatcher) {
                val dir = logDirProvider() ?: return@runBlocking
                synchronized(lock) {
                    if (!dir.exists()) dir.mkdirs()
                    val logFile = File(dir, LOG_FILE_NAME)
                    val entry = formatEntry(
                        headerLabel = "PREMIUM_INITIATE",
                        trigger = trigger,
                        method = method,
                        url = url,
                        statusCode = statusCode,
                        durationMs = durationMs,
                        requestBody = reqBody,
                        responseBody = respBody
                    )
                    logFile.writeText(entry, StandardCharsets.UTF_8)
                    Log.d(LOG_TAG, "Logged PREMIUM_INITIATE ($trigger) to ${logFile.absolutePath}")
                }
            }
        }.onFailure { e ->
            Log.e(LOG_TAG, "Write failed", e)
        }
    }

    fun logPremiumListDbFourthHit(
        method: String,
        url: String,
        statusCode: Int,
        durationMs: Long,
        rawRequest: String,
        rawResponse: String
    ) {
        if (!isDebug) return
        val trigger = currentTrigger.ifBlank { "UNKNOWN" }
        val reqBody = formatJsonOrRaw(rawRequest)
        val respBody = formatJsonOrRaw(rawResponse)

        runCatching {
            runBlocking(ioDispatcher) {
                val dir = logDirProvider() ?: return@runBlocking
                synchronized(lock) {
                    if (!dir.exists()) dir.mkdirs()
                    val logFile = File(dir, LOG_FILE_NAME)
                    val entry = formatEntry(
                        headerLabel = "PREMIUM_LIST_DB",
                        trigger = trigger,
                        method = method,
                        url = url,
                        statusCode = statusCode,
                        durationMs = durationMs,
                        requestBody = reqBody,
                        responseBody = respBody
                    )
                    if (logFile.exists()) {
                        logFile.appendText("\n$entry", StandardCharsets.UTF_8)
                    } else {
                        logFile.writeText(entry, StandardCharsets.UTF_8)
                    }
                    Log.d(LOG_TAG, "Logged PREMIUM_LIST_DB ($trigger) to ${logFile.absolutePath}")
                }
            }
        }.onFailure { e ->
            Log.e(LOG_TAG, "Write failed", e)
        }
        isCycleArmed.set(false)
    }

    private fun formatEntry(
        headerLabel: String,
        trigger: String,
        method: String,
        url: String,
        statusCode: Int,
        durationMs: Long,
        requestBody: String,
        responseBody: String
    ): String {
        val timestamp = "${todayProvider()} ${timeProvider().format(TIME_FORMATTER)}"
        return buildString {
            appendLine(SEPARATOR)
            appendLine("API       : $headerLabel")
            appendLine("TRIGGER   : $trigger")
            appendLine("DATE/TIME : $timestamp")
            appendLine("URL       : $method $url")
            appendLine("STATUS    : $statusCode ($durationMs ms)")
            appendLine(REQUEST_DIVIDER)
            appendLine(requestBody)
            appendLine(RESPONSE_DIVIDER)
            appendLine(responseBody)
            appendLine(SEPARATOR)
        }
    }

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
