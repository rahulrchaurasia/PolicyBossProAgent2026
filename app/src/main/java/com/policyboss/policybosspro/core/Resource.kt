package com.policyboss.policybosspro.core

sealed class Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>()
    data class Error(
        val message: String,
        val title: String? = null,
        val referenceToken: String? = null,
        val isValidation: Boolean = false
    ) : Resource<Nothing>()
}