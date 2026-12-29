package com.policyboss.policybosspro.core.repository.posp

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// The POSP API mixes numbers and text, so every value is read as text. Missing = empty.

internal fun JsonElement?.at(key: String): JsonElement? = (this as? JsonObject)?.get(key)

internal fun JsonElement?.list(key: String): List<JsonElement> = (at(key) as? JsonArray).orEmpty()

internal fun JsonElement?.text(key: String): String = (at(key) as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
