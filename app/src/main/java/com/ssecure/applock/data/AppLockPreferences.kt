package com.ssecure.applock.data

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import com.ssecure.applock.model.LockType

class AppLockPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isAppLockEnabled: Boolean
        // Without a PIN or pattern there would be no way to unlock, so the lock counts as off
        get() = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false) && hasCredential()
        set(value) = prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, value).apply()

    var lockType: LockType
        get() {
            val chosen = LockType.fromId(prefs.getInt(KEY_LOCK_TYPE, LockType.PIN.id))
            return when {
                chosen == LockType.PATTERN && !hasSetPattern() && hasSetPin() -> LockType.PIN
                chosen != LockType.PATTERN && !hasSetPin() && hasSetPattern() -> LockType.PATTERN
                else -> chosen
            }
        }
        set(value) = prefs.edit().putInt(KEY_LOCK_TYPE, value.id).apply()

    var isBiometricsEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRICS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRICS_ENABLED, value).apply()

    fun getLockedPackages(): Set<String> {
        return prefs.getStringSet(KEY_LOCKED_PACKAGES, emptySet()) ?: emptySet()
    }

    fun setLockedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_LOCKED_PACKAGES, packages).apply()
    }

    fun toggleAppLocked(packageName: String): Boolean {
        val current = getLockedPackages().toMutableSet()
        val isNowLocked = if (current.contains(packageName)) {
            current.remove(packageName)
            false
        } else {
            current.add(packageName)
            true
        }
        setLockedPackages(current)
        return isNowLocked
    }


    fun setPin(pin: String) = saveCredential(KEY_PIN_HASH, pin)
    fun verifyPin(pin: String): Boolean = verifyCredential(KEY_PIN_HASH, pin)

    fun setPattern(pattern: String) = saveCredential(KEY_PATTERN_HASH, pattern)
    fun verifyPattern(pattern: String): Boolean = verifyCredential(KEY_PATTERN_HASH, pattern)

    fun hasSetPin(): Boolean = prefs.contains(KEY_PIN_HASH)
    fun hasSetPattern(): Boolean = prefs.contains(KEY_PATTERN_HASH)
    fun hasCredential(): Boolean = hasSetPin() || hasSetPattern()

    /** Milliseconds until another attempt is allowed, or 0. */
    fun lockoutRemaining(): Long {
        val failures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
        val lastFailure = prefs.getLong(KEY_LAST_FAILURE, 0L)
        val now = SystemClock.elapsedRealtime()
        if (failures > 0 && AttemptLimiter.hasRebooted(lastFailure, now)) {
            prefs.edit().putLong(KEY_LAST_FAILURE, now).commit()
        }
        return AttemptLimiter.remaining(failures, lastFailure, now)
    }

    fun clearFailedAttempts() {
        prefs.edit().remove(KEY_FAILED_ATTEMPTS).remove(KEY_LAST_FAILURE).apply()
    }

    private fun saveCredential(key: String, value: String) {
        prefs.edit().putString(key, CredentialHasher.hash(value)).apply()
    }

    private fun verifyCredential(key: String, value: String): Boolean {
        val stored = prefs.getString(key, null) ?: return false
        if (lockoutRemaining() > 0) return false
        if (!CredentialHasher.verify(value, stored)) {
            // commit() so that closing the app straight away doesn't lose the count
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1)
                .putLong(KEY_LAST_FAILURE, SystemClock.elapsedRealtime())
                .commit()
            return false
        }
        if (CredentialHasher.isLegacy(stored)) saveCredential(key, value)
        clearFailedAttempts()
        return true
    }

    companion object {
        private const val PREFS_NAME = "lockeyy_preferences"
        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_LOCK_TYPE = "applock_lock_type"
        private const val KEY_BIOMETRICS_ENABLED = "biometrics_enabled"
        private const val KEY_LOCKED_PACKAGES = "locked_packages"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PATTERN_HASH = "pattern_hash"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LAST_FAILURE = "last_failure_elapsed"

        @Volatile
        private var instance: AppLockPreferences? = null

        fun getInstance(context: Context): AppLockPreferences {
            return instance ?: synchronized(this) {
                instance ?: AppLockPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
