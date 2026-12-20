package com.danstudios.reelnotes.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.security.MessageDigest

/**
 * Computes a salted SHA-256 hash of ANDROID_ID for anonymous anti-reinstall free quota tracking.
 * ANDROID_ID persists across uninstall/reinstall on the same device and app signing key,
 * while hashing ensures no raw device identifier is ever sent or stored.
 */
object DeviceIdHelper {
    private const val SALT = "reelfoody-quota-v1:"

    @SuppressLint("HardwareIds")
    fun getDeviceHash(context: Context?): String? {
        if (context == null) return null
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        if (androidId.isBlank()) return null
        return sha256Hex(SALT + androidId)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
