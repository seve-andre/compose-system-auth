package com.mitch.systemauth

import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt

/**
 * This class correctly routes authentication requests based on API level and
 * available biometric strength, following these rules:
 *
 * @param activity The [AppCompatActivity] required to display the [BiometricPrompt].
 */
class SystemAuthenticationManagerCompat(
    private val activity: AppCompatActivity,
    private val biometricManager: BiometricManager
) {

    /**
     * Authenticates the user with biometrics or device credentials.
     *
     * @param title The title for the prompt.
     * @param description The description for the prompt.
     * @param onResult The callback to invoke with the result of the authentication attempt.
     * @receiver
     */
    fun authenticate(
        onResult: (SystemAuthenticationResult) -> Unit,
        title: String,
        description: String
    ) {
        if (!isSecurityEnabled()) {
            Log.w("AuthCompat", "No device security set up.")
            onResult(SystemAuthenticationResult.Error.AuthenticationNotSet)
            return
        }

        try {
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setDescription(description)
                .setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                .build()
            showPrompt(onResult = onResult, promptInfo = promptInfo)
        } catch (e: Exception) {
            Log.e("AuthCompat", "Error building PromptInfo", e)
            onResult(SystemAuthenticationResult.Error.GenericError("Error building prompt: ${e.message}"))
            return
        }
    }

    /**
     * Checks if any device security (PIN, Pattern, Password, or Biometrics) is enabled.
     */
    private fun isSecurityEnabled(): Boolean {
        val availableAuth = biometricManager.canAuthenticate(
            BIOMETRIC_STRONG or DEVICE_CREDENTIAL or BIOMETRIC_WEAK
        )
        return availableAuth == BiometricManager.BIOMETRIC_SUCCESS
    }

    /**
     * Wraps the callback-based BiometricPrompt API in a suspend function.
     */
    private fun showPrompt(
        onResult: (SystemAuthenticationResult) -> Unit,
        promptInfo: BiometricPrompt.PromptInfo
    ) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onResult(SystemAuthenticationResult.Success)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                Log.d("AuthCompat", "Error: $errString")
                val result = when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> SystemAuthenticationResult.Error.Canceled

                    else -> SystemAuthenticationResult.Error.GenericError(errString.toString())
                }
                onResult(result)
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onResult(SystemAuthenticationResult.Error.AuthenticationFailed("Authentication failed"))
            }
        }

        val prompt = BiometricPrompt(activity, callback)

        try {
            prompt.authenticate(promptInfo)
        } catch (e: Exception) {
            Log.e("AuthCompat", "Error calling prompt.authenticate() $e")
            onResult(SystemAuthenticationResult.Error.GenericError(e.message ?: "Authentication error"))
        }
    }
}

/**
 * Defines the possible outcomes of a system authentication attempt.
 */
sealed interface SystemAuthenticationResult {
    data object Success : SystemAuthenticationResult

    sealed interface Error : SystemAuthenticationResult {
        /**
         * Generic error (e.g., error building prompt).
         *
         * @property errorMessage The system-provided error message.
         */
        data class GenericError(val errorMessage: String) : Error

        /**
         * Authentication failed (e.g., wrong PIN or biometric).
         *
         * @param errorMessage The system-provided error message.
         */
        data class AuthenticationFailed(val errorMessage: String) : Error

        /**
         * User has no security (PIN, pattern, password, or biometrics) set up on their device.
         */
        data object AuthenticationNotSet : Error

        /**
         * The user canceled the authentication flow (e.g., pressed "Cancel" or back).
         */
        data object Canceled : Error
    }
}
