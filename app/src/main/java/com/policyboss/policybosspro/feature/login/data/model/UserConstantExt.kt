package com.policyboss.policybosspro.feature.login.data.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * `MasterData.LeadDashUrl` from user-constant-pb, or null when missing, blank or not a string.
 * Reads the raw [UserConstantResponse.masterData] so an unexpected MasterData shape never fails parsing.
 */
fun UserConstantResponse.leadDashUrl(): String? {
    val master = masterData as? JsonObject ?: return null
    val value = master["LeadDashUrl"] as? JsonPrimitive ?: return null
    if (!value.isString) return null
    return value.content.trim().takeIf { it.isNotBlank() }
}
