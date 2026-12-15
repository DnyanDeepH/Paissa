package com.example.security

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.compose.runtime.Immutable
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Immutable
data class AppLockConfig(
    val isLockEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val hasPinConfigured: Boolean = false,
    val isDeviceAuthAvailable: Boolean = false,
    val isBiometricHardwareAvailable: Boolean = false
)

enum class PinVerifyResult {
    SUCCESS,
    INVALID,
    LOCKED_OUT
}

class AppLockManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _config = MutableStateFlow(AppLockConfig())
    val config: StateFlow<AppLockConfig> = _config.asStateFlow()

    fun loadFastConfig(): AppLockConfig {
        val fast = readFastConfig()
        _config.value = fast
        return fast
    }

    fun isLockEnabledFast(): Boolean {
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrEmpty()
        val storedBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        return prefs.getBoolean(KEY_LOCK_ENABLED, false) && (hasPin || storedBiometricEnabled)
    }

    fun refreshCapabilities() {
        _config.value = readConfig()
    }

    private fun readFastConfig(): AppLockConfig {
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrEmpty()
        val storedBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        val storedLockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && (hasPin || storedBiometricEnabled)

        return AppLockConfig(
            isLockEnabled = storedLockEnabled,
            isBiometricEnabled = storedBiometricEnabled,
            hasPinConfigured = hasPin,
            isDeviceAuthAvailable = storedBiometricEnabled,
            isBiometricHardwareAvailable = storedBiometricEnabled
        )
    }

    private fun readConfig(): AppLockConfig {
        val biometricOnlyAvailable = canAuthenticateBiometricOnly()
        val deviceCredentialAvailable = canAuthenticateBiometricOrDeviceCredential()
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrEmpty()
        val storedBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false) && deviceCredentialAvailable
        val storedLockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && (hasPin || storedBiometricEnabled)

        return AppLockConfig(
            isLockEnabled = storedLockEnabled,
            isBiometricEnabled = storedBiometricEnabled,
            hasPinConfigured = hasPin,
            isDeviceAuthAvailable = deviceCredentialAvailable,
            isBiometricHardwareAvailable = biometricOnlyAvailable
        )
    }

    fun canAuthenticateBiometricOnly(): Boolean {
        val manager = BiometricManager.from(appContext)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun canAuthenticateBiometricOrDeviceCredential(): Boolean {
        val manager = BiometricManager.from(appContext)
        val authenticators = allowedDeviceAuthenticators()
        return manager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun allowedDeviceAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
    }

    fun setPin(pin: String): Boolean {
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) return false
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putBoolean(KEY_LOCK_ENABLED, true)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        _config.value = readConfig()
        return true
    }

    fun removePin() {
        val biometricStillActive = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false) &&
            canAuthenticateBiometricOrDeviceCredential()
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .putBoolean(KEY_LOCK_ENABLED, biometricStillActive)
            .apply()
        _config.value = readConfig()
    }

    fun setBiometricEnabled(enabled: Boolean): Boolean {
        if (enabled && !canAuthenticateBiometricOrDeviceCredential()) {
            return false
        }
        prefs.edit()
            .putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
            .putBoolean(KEY_LOCK_ENABLED, enabled)
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
        _config.value = readConfig()
        return true
    }

    fun setAppLockEnabled(enabled: Boolean) {
        if (!enabled) {
            prefs.edit()
                .putBoolean(KEY_LOCK_ENABLED, false)
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
        } else {
            val current = readConfig()
            val enableBio = if (!current.hasPinConfigured && current.isDeviceAuthAvailable) {
                true
            } else {
                prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
            }
            prefs.edit()
                .putBoolean(KEY_BIOMETRIC_ENABLED, enableBio)
                .putBoolean(KEY_LOCK_ENABLED, current.hasPinConfigured || enableBio)
                .apply()
        }
        _config.value = readConfig()
    }

    fun getRemainingLockoutSeconds(): Int {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val remainingMs = until - System.currentTimeMillis()
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    fun verifyPin(pin: String): PinVerifyResult {
        if (getRemainingLockoutSeconds() > 0) {
            return PinVerifyResult.LOCKED_OUT
        }
        val storedSalt = prefs.getString(KEY_PIN_SALT, null) ?: return PinVerifyResult.INVALID
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return PinVerifyResult.INVALID
        if (pin.length != PIN_LENGTH || !pin.all { it.isDigit() }) {
            return PinVerifyResult.INVALID
        }

        val saltBytes = Base64.decode(storedSalt, Base64.NO_WRAP)
        val expectedHash = Base64.decode(storedHash, Base64.NO_WRAP)
        val candidateHash = derivePinHash(pin, saltBytes)

        return if (MessageDigest.isEqual(expectedHash, candidateHash)) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
            PinVerifyResult.SUCCESS
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts)
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                editor.putLong(KEY_LOCKOUT_UNTIL, System.currentTimeMillis() + LOCKOUT_DURATION_MS)
                editor.putInt(KEY_FAILED_ATTEMPTS, 0)
                editor.apply()
                PinVerifyResult.LOCKED_OUT
            } else {
                editor.apply()
                PinVerifyResult.INVALID
            }
        }
    }

    fun resetSecurityOnClearData() {
        // Keep app lock intact when financial records are reset so user privacy stays protected
        _config.value = readConfig()
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "Unlock Paisa",
        subtitle: String = "Verify your identity to access financial records",
        allowDeviceCredentialFallback: Boolean = true,
        onSuccess: () -> Unit,
        onCancelOrUsePin: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    prefs.edit()
                        .putInt(KEY_FAILED_ATTEMPTS, 0)
                        .putLong(KEY_LOCKOUT_UNTIL, 0L)
                        .apply()
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED -> onCancelOrUsePin()
                        else -> onError(errString.toString())
                    }
                }
            }
        )

        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (allowDeviceCredentialFallback) {
            promptBuilder.setAllowedAuthenticators(allowedDeviceAuthenticators())
        } else {
            promptBuilder
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
                .setNegativeButtonText("Use App PIN")
        }

        try {
            biometricPrompt.authenticate(promptBuilder.build())
        } catch (e: Exception) {
            onError(e.message ?: "Unable to start authentication")
        }
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val algorithm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            "PBKDF2WithHmacSHA256"
        } else {
            "PBKDF2WithHmacSHA1"
        }
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val PIN_LENGTH = 4
        private const val PREFS_NAME = "paisa_security_prefs"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val SALT_BYTES = 16
        private const val PBKDF2_ITERATIONS = 100_000
        private const val HASH_BITS = 256
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }
}
