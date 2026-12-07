package com.policyboss.policybosspro.core

import com.policyboss.policybosspro.core.network.AppError
import com.policyboss.policybosspro.core.network.ErrorKind

sealed class Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>()
    data class Error(
        val message: String,
        val title: String? = null,
        val referenceToken: String? = null,
        val isValidation: Boolean = false,
        /** What failed (server down, no internet, ...); drives the UI title, icon and Retry. */
        val kind: ErrorKind = if (isValidation) ErrorKind.VALIDATION else ErrorKind.UNKNOWN,
        /** HTTP status, when there was one; shown as a small "Error code" line. */
        val code: Int? = null
    ) : Resource<Nothing>() {
        val appError: AppError get() = AppError(kind = kind, message = message, title = title, code = code)
    }
}

fun AppError.toResourceError(referenceToken: String? = null): Resource.Error =
    Resource.Error(
        message = message,
        title = title,
        referenceToken = referenceToken,
        isValidation = kind == ErrorKind.VALIDATION,
        kind = kind,
        code = code
    )
