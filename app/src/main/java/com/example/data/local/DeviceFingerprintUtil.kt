package com.example.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.util.UUID

/**
 * Generates a stable, privacy-safe, zero-permission device fingerprint shared across all user
 * profiles that sign in on the same physical Android device.
 *
 * Uses Android's app-scoped Settings.Secure.ANDROID_ID (SHA-256 hashed) so multi-account logins
 * on the same phone produce the exact same device ID without accessing restricted hardware IDs.
 */
object DeviceFingerprintUtil {

    private const val PREFS_NAME = "lunanft_device_fingerprint_v1"
    private const val KEY_FALLBACK_ID = "fallback_device_id"

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        val appCtx = context.applicationContext
        val androidId = runCatching {
            Settings.Secure.getString(appCtx.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        val rawSeed = if (androidId.length >= 8 && androidId != "9774d56d682e549c") {
            "android_id:$androidId"
        } else {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val existing = prefs.getString(KEY_FALLBACK_ID, null)?.takeIf { it.isNotBlank() }
            val resolved = existing ?: UUID.randomUUID().toString().also {
                prefs.edit().putString(KEY_FALLBACK_ID, it).apply()
            }
            "fallback:$resolved"
        }

        val digest = MessageDigest.getInstance("SHA-256").digest("lunanft_dev:$rawSeed".toByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }.take(16)
        return "dev_$hex"
    }

    private const val KEY_BOUND_PRIMARY_EMAIL = "bound_primary_email"

    fun getDeviceModel(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }.take(120)
    }

    /**
     * Returns the single primary Gmail address bound to this phone after first registration, or null if none yet.
     */
    fun getBoundPrimaryEmail(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_BOUND_PRIMARY_EMAIL, null)?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
    }

    /**
     * Locks this phone to the customer's first registered Gmail so accidentally tapping another Gmail
     * after logout will never create a duplicate account.
     */
    fun bindPrimaryEmailIfUnset(context: Context, email: String?): String? {
        val clean = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return getBoundPrimaryEmail(context)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_BOUND_PRIMARY_EMAIL, null)?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (existing != null) return existing
        prefs.edit().putString(KEY_BOUND_PRIMARY_EMAIL, clean).apply()
        return clean
    }

    fun isAllowedEmailOnThisDevice(context: Context, email: String?): Boolean {
        val bound = getBoundPrimaryEmail(context) ?: return true
        val candidate = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return false
        return bound.equals(candidate, ignoreCase = true)
    }
}
