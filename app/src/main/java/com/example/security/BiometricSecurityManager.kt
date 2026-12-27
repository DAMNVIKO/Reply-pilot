package com.example.security

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class BiometricAvailability(val label: String, val detail: String) {
    READY(
        label = "Ready",
        detail = "Fingerprint, face unlock, or device PIN is enrolled and ready."
    ),
    NONE_ENROLLED(
        label = "Not Enrolled",
        detail = "No fingerprint, face lock, or screen PIN is enrolled on this phone yet."
    ),
    UNAVAILABLE(
        label = "Unavailable",
        detail = "Biometric or device credential hardware is unavailable right now."
    )
}

data class BiometricSecuritySettings(
    val appLockEnabled: Boolean = false,
    val lockOnBackground: Boolean = true,
    val protectSensitiveExports: Boolean = true,
    val requireSecurityOnLogin: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinLength: Int = 4,
    val lastUnlockedMillis: Long = 0L
)

object BiometricSecurityManager {

    private const val PREFS_NAME = "replypilot_biometric_security"
    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    private const val KEY_LOCK_ON_BACKGROUND = "lock_on_background"
    private const val KEY_PROTECT_EXPORTS = "protect_sensitive_exports"
    private const val KEY_REQUIRE_ON_LOGIN = "require_security_on_login"
    private const val KEY_PIN_HASH = "app_pin_hash"
    private const val KEY_PIN_SALT = "app_pin_salt"
    private const val KEY_PIN_LENGTH = "app_pin_length"
    private const val KEY_LAST_UNLOCKED = "last_unlocked_millis"

    private const val PBKDF2_ITERATIONS = 10_000
    private const val PBKDF2_KEY_BITS = 256

    fun loadSettings(context: Context): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()
        val storedLen = prefs.getInt(KEY_PIN_LENGTH, 4).coerceIn(4, 6)
        return BiometricSecuritySettings(
            appLockEnabled = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false),
            lockOnBackground = prefs.getBoolean(KEY_LOCK_ON_BACKGROUND, true),
            protectSensitiveExports = prefs.getBoolean(KEY_PROTECT_EXPORTS, true),
            requireSecurityOnLogin = prefs.getBoolean(KEY_REQUIRE_ON_LOGIN, false),
            pinEnabled = hasPin,
            pinLength = storedLen,
            lastUnlockedMillis = prefs.getLong(KEY_LAST_UNLOCKED, 0L)
        )
    }

    fun setAppLockEnabled(context: Context, enabled: Boolean): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
        return loadSettings(context)
    }

    fun setLockOnBackground(context: Context, enabled: Boolean): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_LOCK_ON_BACKGROUND, enabled).apply()
        return loadSettings(context)
    }

    fun setProtectSensitiveExports(context: Context, enabled: Boolean): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_PROTECT_EXPORTS, enabled).apply()
        return loadSettings(context)
    }

    fun setRequireSecurityOnLogin(context: Context, enabled: Boolean): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_REQUIRE_ON_LOGIN, enabled).apply()
        return loadSettings(context)
    }

    fun hasCustomPin(context: Context): Boolean = loadSettings(context).pinEnabled

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..6 && pin.all { it.isDigit() }

    fun setCustomPin(context: Context, pin: String): BiometricSecuritySettings {
        require(isValidPinFormat(pin)) { "PIN must be 4 to 6 digits." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val derived = derivePinHash(pin, salt)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(derived, Base64.NO_WRAP))
            .putInt(KEY_PIN_LENGTH, pin.length)
            .apply()
        return loadSettings(context)
    }

    fun clearCustomPin(context: Context): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_LENGTH)
            .apply()
        return loadSettings(context)
    }

    fun clearAll(context: Context): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        return loadSettings(context)
    }

    fun verifyPin(context: Context, candidatePin: String): Boolean {
        if (!isValidPinFormat(candidatePin)) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = runCatching { Base64.decode(saltB64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(hashB64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = derivePinHash(candidatePin, salt)
        val matches = MessageDigest.isEqual(expected, actual)
        if (matches) {
            recordSuccessfulUnlock(context)
        }
        return matches
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback for older JVM providers without PBKDF2WithHmacSHA256
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun recordSuccessfulUnlock(context: Context, timestampMillis: Long = System.currentTimeMillis()): BiometricSecuritySettings {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_UNLOCKED, timestampMillis).apply()
        return loadSettings(context)
    }

    fun supportedAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
    }

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context.applicationContext)
        return when (manager.canAuthenticate(supportedAuthenticators())) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun canUseAnyLockMethod(context: Context): Boolean {
        return checkAvailability(context) == BiometricAvailability.READY || hasCustomPin(context)
    }

    fun openDeviceSecurityEnrollment(context: Context): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                    putExtra(
                        Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                }
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun findFragmentActivity(context: Context): FragmentActivity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is FragmentActivity) return current
            current = current.baseContext
        }
        return null
    }

    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val activity = findFragmentActivity(context)
        if (activity == null) {
            onError("Biometric prompt requires an active screen window.")
            return
        }
        val availability = checkAvailability(activity)
        if (availability != BiometricAvailability.READY) {
            onError(availability.detail)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    recordSuccessfulUnlock(activity)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val msg = errString.toString().ifBlank { "Biometric verification cancelled." }
                    onError(msg)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Fingerprint or face did not match. Please try again.")
                }
            }
        )

        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            infoBuilder.setAllowedAuthenticators(supportedAuthenticators())
        } else {
            @Suppress("DEPRECATION")
            infoBuilder.setDeviceCredentialAllowed(true)
        }

        prompt.authenticate(infoBuilder.build())
    }
}
