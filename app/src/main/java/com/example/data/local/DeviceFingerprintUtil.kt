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

    fun getDeviceModel(): String {
        return "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }.take(120)
    }
}
