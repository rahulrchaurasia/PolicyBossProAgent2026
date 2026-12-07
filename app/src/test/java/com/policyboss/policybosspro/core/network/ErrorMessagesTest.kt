package com.policyboss.policybosspro.core.network

import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ErrorMessagesTest {

    @Test
    fun `5xx is a server problem with its own title and the code kept`() {
        listOf(500, 502, 503, 504).forEach { code ->
            val error = ErrorMessages.forHttpCode(code)
            assertEquals(ErrorKind.SERVER_UNAVAILABLE, error.kind)
            assertEquals(ErrorMessages.TITLE_SERVER_UNAVAILABLE, error.title)
            assertEquals(ErrorMessages.SERVER_UNAVAILABLE, error.message)
            assertEquals(code, error.code)
            assertTrue(error.kind.isRetryable)
        }
    }

    @Test
    fun `401 and 403 give a plain access message, not a login prompt`() {
        listOf(401, 403).forEach { code ->
            val error = ErrorMessages.forHttpCode(code)
            assertEquals(ErrorKind.ACCESS_DENIED, error.kind)
            assertFalse(error.message.contains("log in", ignoreCase = true))
            assertTrue(error.kind.isRetryable)
        }
    }

    @Test
    fun `other 4xx is a rejected request that Retry cannot fix`() {
        listOf(400, 404, 422).forEach { code ->
            val error = ErrorMessages.forHttpCode(code)
            assertEquals(ErrorKind.REQUEST_REJECTED, error.kind)
            assertFalse(error.kind.isRetryable)
        }
    }

    @Test
    fun `408 is a timeout and 429 is server busy`() {
        assertEquals(ErrorKind.TIMEOUT, ErrorMessages.forHttpCode(408).kind)
        assertEquals(ErrorKind.SERVER_UNAVAILABLE, ErrorMessages.forHttpCode(429).kind)
    }

    @Test
    fun `exceptions map to a category and never show their own text`() {
        val offline = ErrorMessages.forThrowable(UnknownHostException("Unable to resolve host api.policyboss.com"))
        assertEquals(ErrorKind.NO_INTERNET, offline.kind)
        assertEquals(ErrorMessages.NO_INTERNET, offline.message)
        assertNull(offline.code)

        assertEquals(ErrorKind.TIMEOUT, ErrorMessages.forThrowable(SocketTimeoutException("timeout")).kind)

        val parsing = ErrorMessages.forThrowable(SerializationException("Expected BEGIN_OBJECT"))
        assertEquals(ErrorKind.BAD_RESPONSE, parsing.kind)
        assertFalse(parsing.message.contains("BEGIN_OBJECT"))

        val unknown = ErrorMessages.forThrowable(IllegalStateException("lateinit property x not initialized"))
        assertEquals(ErrorKind.UNKNOWN, unknown.kind)
        assertEquals(ErrorMessages.UNKNOWN, unknown.message)
    }
}
