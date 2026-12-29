package com.example.core

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Handles private, offline PIN hashing & verification using salted PBKDF2-HMAC-SHA256.
 * Never stores raw PINs in plaintext, never logs PIN values, and enforces cooldown after
 * repeated failed attempts.
 */
class SecurityManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )
    private val random = SecureRandom()

    fun isUserPinEnabled(): Boolean = prefs.contains(KEY_USER_PIN_HASH) && prefs.contains(KEY_USER_PIN_SALT)

    fun isAdminPinConfigured(): Boolean = prefs.contains(KEY_ADMIN_PIN_HASH) && prefs.contains(KEY_ADMIN_PIN_SALT)

    fun setUserPin(pin: String): Result<Unit> {
        validatePinFormat(pin).onFailure { return Result.failure(it) }
        val (saltB64, hashB64) = hashPin(pin)
        prefs.edit()
            .putString(KEY_USER_PIN_SALT, saltB64)
            .putString(KEY_USER_PIN_HASH, hashB64)
            .putInt(KEY_USER_FAILED_COUNT, 0)
            .putLong(KEY_USER_LOCKOUT_UNTIL, 0L)
            .apply()
        return Result.success(Unit)
    }

    fun clearUserPin() {
        prefs.edit()
            .remove(KEY_USER_PIN_SALT)
            .remove(KEY_USER_PIN_HASH)
            .putInt(KEY_USER_FAILED_COUNT, 0)
            .putLong(KEY_USER_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    fun verifyUserPin(pin: String): PinVerifyResult {
        return verifyStoredPin(
            pin = pin,
            saltKey = KEY_USER_PIN_SALT,
            hashKey = KEY_USER_PIN_HASH,
            failCountKey = KEY_USER_FAILED_COUNT,
            lockoutKey = KEY_USER_LOCKOUT_UNTIL
        )
    }

    fun setAdminPin(pin: String): Result<Unit> {
        validatePinFormat(pin).onFailure { return Result.failure(it) }
        val (saltB64, hashB64) = hashPin(pin)
        prefs.edit()
            .putString(KEY_ADMIN_PIN_SALT, saltB64)
            .putString(KEY_ADMIN_PIN_HASH, hashB64)
            .putInt(KEY_ADMIN_FAILED_COUNT, 0)
            .putLong(KEY_ADMIN_LOCKOUT_UNTIL, 0L)
            .apply()
        return Result.success(Unit)
    }

    fun verifyAdminPin(pin: String): PinVerifyResult {
        return verifyStoredPin(
            pin = pin,
            saltKey = KEY_ADMIN_PIN_SALT,
            hashKey = KEY_ADMIN_PIN_HASH,
            failCountKey = KEY_ADMIN_FAILED_COUNT,
            lockoutKey = KEY_ADMIN_LOCKOUT_UNTIL
        )
    }

    fun remainingUserLockoutSeconds(): Int = remainingLockoutSeconds(KEY_USER_LOCKOUT_UNTIL)

    fun remainingAdminLockoutSeconds(): Int = remainingLockoutSeconds(KEY_ADMIN_LOCKOUT_UNTIL)

    private fun remainingLockoutSeconds(key: String): Int {
        val until = prefs.getLong(key, 0L)
        val now = System.currentTimeMillis()
        if (until <= now) return 0
        return ((until - now + 999) / 1000).toInt()
    }

    private fun verifyStoredPin(
        pin: String,
        saltKey: String,
        hashKey: String,
        failCountKey: String,
        lockoutKey: String
    ): PinVerifyResult {
        val waitSec = remainingLockoutSeconds(lockoutKey)
        if (waitSec > 0) {
            return PinVerifyResult.LockedOut(waitSec)
        }
        val saltB64 = prefs.getString(saltKey, null) ?: return PinVerifyResult.NotConfigured
        val expectedB64 = prefs.getString(hashKey, null) ?: return PinVerifyResult.NotConfigured

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(expectedB64, Base64.NO_WRAP)
        val actual = deriveKey(pin, salt)

        return if (MessageDigest.isEqual(expected, actual)) {
            prefs.edit()
                .putInt(failCountKey, 0)
                .putLong(lockoutKey, 0L)
                .apply()
            PinVerifyResult.Success
        } else {
            val fails = prefs.getInt(failCountKey, 0) + 1
            if (fails >= MAX_FAILED_ATTEMPTS) {
                prefs.edit()
                    .putInt(failCountKey, 0)
                    .putLong(lockoutKey, System.currentTimeMillis() + LOCKOUT_DURATION_MS)
                    .apply()
                PinVerifyResult.LockedOut((LOCKOUT_DURATION_MS / 1000).toInt())
            } else {
                prefs.edit().putInt(failCountKey, fails).apply()
                PinVerifyResult.Invalid(remainingAttempts = MAX_FAILED_ATTEMPTS - fails)
            }
        }
    }

    fun recordBackgroundTimestamp() {
        prefs.edit().putLong(KEY_LAST_BACKGROUND_ELAPSED, SystemClock.elapsedRealtime()).apply()
    }

    fun shouldAutoLockOnResume(autoLockMinutes: Int): Boolean {
        if (!isUserPinEnabled()) return false
        val last = prefs.getLong(KEY_LAST_BACKGROUND_ELAPSED, 0L)
        if (last == 0L) return false
        val elapsed = SystemClock.elapsedRealtime() - last
        if (elapsed < 0L) return true // device rebooted
        val thresholdMs = when {
            autoLockMinutes <= 0 -> 0L // immediate lock on leaving app
            else -> autoLockMinutes * 60_000L
        }
        return elapsed >= thresholdMs
    }

    fun clearBackgroundTimestamp() {
        prefs.edit().remove(KEY_LAST_BACKGROUND_ELAPSED).apply()
    }

    private fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val hash = deriveKey(pin, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to
            Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    sealed interface PinVerifyResult {
        data object Success : PinVerifyResult
        data object NotConfigured : PinVerifyResult
        data class Invalid(val remainingAttempts: Int) : PinVerifyResult
        data class LockedOut(val secondsRemaining: Int) : PinVerifyResult
    }

    companion object {
        private const val PREFS_NAME = "cycle_care_security"
        private const val KEY_USER_PIN_SALT = "user_pin_salt"
        private const val KEY_USER_PIN_HASH = "user_pin_hash"
        private const val KEY_USER_FAILED_COUNT = "user_fail_count"
        private const val KEY_USER_LOCKOUT_UNTIL = "user_lockout_until"

        private const val KEY_ADMIN_PIN_SALT = "admin_pin_salt"
        private const val KEY_ADMIN_PIN_HASH = "admin_pin_hash"
        private const val KEY_ADMIN_FAILED_COUNT = "admin_fail_count"
        private const val KEY_ADMIN_LOCKOUT_UNTIL = "admin_lockout_until"

        private const val KEY_LAST_BACKGROUND_ELAPSED = "last_bg_elapsed"

        private const val SALT_BYTES = 16
        private const val ITERATIONS = 120_000
        private const val KEY_LENGTH_BITS = 256
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L

        fun validatePinFormat(pin: String): Result<Unit> {
            val trimmed = pin.trim()
            if (trimmed.length !in 4..6 || trimmed.any { !it.isDigit() }) {
                return Result.failure(IllegalArgumentException("PIN must be 4 to 6 digits."))
            }
            return Result.success(Unit)
        }
    }
}
