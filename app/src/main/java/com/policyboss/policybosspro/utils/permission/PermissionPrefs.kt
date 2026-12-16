package com.policyboss.policybosspro.utils.permission

import android.content.Context

/**
 * Remembers whether a permission was ever requested.
 *
 * Android returns shouldShowRequestPermissionRationale = false both before the first request
 * and after a permanent denial, so this flag is what tells the two apart.
 */
object PermissionPrefs {

    private const val PREFS_NAME = "permission_prefs"
    private const val KEY_PREFIX = "asked_"

    fun wasAsked(context: Context, permission: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PREFIX + permission, false)

    fun markAsked(context: Context, permissions: Array<String>) {
        val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        permissions.forEach { editor.putBoolean(KEY_PREFIX + it, true) }
        editor.apply()
    }
}
