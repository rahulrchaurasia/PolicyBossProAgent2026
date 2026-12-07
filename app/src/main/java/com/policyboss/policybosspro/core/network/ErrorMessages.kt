package com.policyboss.policybosspro.core.network

/**
 * What kind of failure happened, independent of the screen. The UI picks the title, the icon and
 * whether to offer Retry from this, so the agent can tell a server problem from their own internet
 * (and knows the app did not crash).
 */
enum class ErrorKind(val isRetryable: Boolean) {
    /** HTTP 5xx: the server is down or overloaded. */
    SERVER_UNAVAILABLE(true),
    /** The server did not answer in time. */
    TIMEOUT(true),
    /** The device could not reach the server. */
    NO_INTERNET(true),
    /** HTTP 401 / 403. */
    ACCESS_DENIED(true),
    /** Other HTTP 4xx: sending the same request again will not help. */
    REQUEST_REJECTED(false),
    /** Unparseable / empty body, or a required field (e.g. search reference) missing. */
    BAD_RESPONSE(true),
    /** Business-rule rejection from the server; it sends its own title and message. */
    VALIDATION(false),
    UNKNOWN(true)
}

/** A failure ready to show: [title] null means "use the screen's own title". */
data class AppError(
    val kind: ErrorKind,
    val message: String,
    val title: String? = null,
    val code: Int? = null
)

/**
 * Every network / server error text the app shows, in one place. Repositories and ViewModels never
 * build these strings themselves, and never show a raw exception message.
 */
object ErrorMessages {

    const val TITLE_SERVER_UNAVAILABLE = "Server not responding"
    const val TITLE_TIMEOUT = "Server is taking too long"
    const val TITLE_NO_INTERNET = "No internet connection"
    const val TITLE_ACCESS_DENIED = "Request not authorised"
    const val TITLE_REQUEST_REJECTED = "Request not accepted"
    const val TITLE_BAD_RESPONSE = "Unexpected server response"
    const val TITLE_UNKNOWN = "Something went wrong"

    const val SERVER_UNAVAILABLE =
        "Our server is temporarily unavailable. Your details are safe. Please try again in a few minutes."
    const val TIMEOUT = "The server didn't respond in time. Please try again."
    const val NO_INTERNET = "Please check your mobile data or Wi-Fi and try again."
    const val ACCESS_DENIED = "The server couldn't verify this request. Please try again."
    const val REQUEST_REJECTED = "We couldn't process this request. Please review the details or contact support."
    const val BAD_RESPONSE = "We received an incomplete response from our server. Please try again."
    const val UNKNOWN = "Something went wrong. Please try again. If it keeps happening, contact support."

    /** Small second line under the message, for support; never part of the main sentence. */
    fun errorCodeLine(code: Int): String = "Error code: $code"

    fun of(kind: ErrorKind, code: Int? = null): AppError = when (kind) {
        ErrorKind.SERVER_UNAVAILABLE -> AppError(kind, SERVER_UNAVAILABLE, TITLE_SERVER_UNAVAILABLE, code)
        ErrorKind.TIMEOUT -> AppError(kind, TIMEOUT, TITLE_TIMEOUT, code)
        ErrorKind.NO_INTERNET -> AppError(kind, NO_INTERNET, TITLE_NO_INTERNET, code)
        ErrorKind.ACCESS_DENIED -> AppError(kind, ACCESS_DENIED, TITLE_ACCESS_DENIED, code)
        ErrorKind.REQUEST_REJECTED -> AppError(kind, REQUEST_REJECTED, TITLE_REQUEST_REJECTED, code)
        ErrorKind.BAD_RESPONSE -> AppError(kind, BAD_RESPONSE, TITLE_BAD_RESPONSE, code)
        ErrorKind.VALIDATION, ErrorKind.UNKNOWN -> AppError(kind, UNKNOWN, TITLE_UNKNOWN, code)
    }

    fun kindForHttpCode(code: Int): ErrorKind = when (code) {
        401, 403 -> ErrorKind.ACCESS_DENIED
        408 -> ErrorKind.TIMEOUT
        429 -> ErrorKind.SERVER_UNAVAILABLE
        in 500..599 -> ErrorKind.SERVER_UNAVAILABLE
        in 400..499 -> ErrorKind.REQUEST_REJECTED
        // 2xx with an empty body
        in 200..299 -> ErrorKind.BAD_RESPONSE
        else -> ErrorKind.UNKNOWN
    }

    /** A non-2xx response, or a 2xx response with no body. */
    fun forHttpCode(code: Int): AppError = of(kindForHttpCode(code), code)

    /** An exception from a call; never exposes the exception's own text. */
    fun forThrowable(throwable: Throwable): AppError = when (val error = NetworkError.fromThrowable(throwable)) {
        is NetworkError.NoInternet -> of(ErrorKind.NO_INTERNET)
        is NetworkError.Timeout -> of(ErrorKind.TIMEOUT)
        is NetworkError.ServerError -> forHttpCode(error.code)
        is NetworkError.Unauthorized -> of(ErrorKind.ACCESS_DENIED)
        is NetworkError.ParsingError -> of(ErrorKind.BAD_RESPONSE)
        is NetworkError.Unknown -> of(ErrorKind.UNKNOWN)
    }
}
