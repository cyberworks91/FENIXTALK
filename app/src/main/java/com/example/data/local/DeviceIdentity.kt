package com.example.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object DeviceIdentity {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val KNOWN_BAD_ANDROID_ID = "9774d56d682e549c"

    const val TEST_USER_USERNAME = "prueba"
    private const val TEST_USER_PASSWORD_HASH =
        "pbkdf2\$100000\$0e725bf08969f7f0f030f3ac440f2f78\$add8b3fc8f4b7b87c1069949dbd584c7105d22d022dd4c718b4877e4e2cf1dcd"

    // Acceso administrativo temporal local (solo mientras no exista un administrador en el servidor)
    const val TEMP_LOCAL_ADMIN_USERNAME = "admin"
    private const val TEMP_LOCAL_ADMIN_PASSWORD_HASH =
        "pbkdf2\$100000\$0e725bf08969f7f0f030f3ac440f2f78\$add8b3fc8f4b7b87c1069949dbd584c7105d22d022dd4c718b4877e4e2cf1dcd"

    fun verifyTestUserCredentials(rawUsername: String, password: String): Boolean {
        if (rawUsername.trim().lowercase() != TEST_USER_USERNAME) return false
        return verifyPassword(password, TEST_USER_PASSWORD_HASH)
    }

    fun verifyTempLocalAdminCredentials(rawUsername: String, password: String): Boolean {
        if (rawUsername.trim().lowercase() != TEMP_LOCAL_ADMIN_USERNAME) return false
        return verifyPassword(password, TEMP_LOCAL_ADMIN_PASSWORD_HASH)
    }

    @SuppressLint("HardwareIds")
    fun getAndroidId(context: Context, prefs: PreferencesManager): String {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        if (raw.length >= 8 && raw != KNOWN_BAD_ANDROID_ID) {
            return raw
        }
        val existing = prefs.loadFallbackDeviceId()
        if (existing.isNotBlank()) return existing
        val generated = "fallback-${UUID.randomUUID()}"
        prefs.saveFallbackDeviceId(generated)
        return generated
    }

    fun hashDeviceId(rawAndroidId: String): String =
        sha256Hex("fenixtalk-device:${rawAndroidId.trim()}")

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val hash = try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return "pbkdf2$$PBKDF2_ITERATIONS$${salt.toHex()}$${hash.toHex()}"
    }

    fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations < 10_000) return false
        val salt = parts[2].hexToBytesOrNull() ?: return false
        val expected = parts[3].hexToBytesOrNull() ?: return false

        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val actual = try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return MessageDigest.isEqual(actual, expected)
    }

    private fun ByteArray.toHex(): String = buildString(size * 2) {
        for (b in this@toHex) {
            val v = b.toInt() and 0xFF
            append("0123456789abcdef"[v ushr 4])
            append("0123456789abcdef"[v and 0x0F])
        }
    }

    private fun String.hexToBytesOrNull(): ByteArray? {
        if (isEmpty() || length % 2 != 0) return null
        val result = ByteArray(length / 2)
        for (i in result.indices) {
            val hi = this[i * 2].digitToIntOrNull(16) ?: return null
            val lo = this[i * 2 + 1].digitToIntOrNull(16) ?: return null
            result[i] = ((hi shl 4) or lo).toByte()
        }
        return result
    }
}
