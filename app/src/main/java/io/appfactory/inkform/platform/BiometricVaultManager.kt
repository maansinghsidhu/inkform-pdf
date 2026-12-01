package io.appfactory.inkform.platform

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Wraps AndroidX BiometricPrompt for unlocking the Pro Signature & Company Stamp Vault.
 * Handles API 26–29 device-credential compatibility without crashing on combined flags,
 * and falls back cleanly only when no screen lock / biometric is enrolled or in Robolectric tests.
 */
class BiometricVaultManager(
    private val context: Context,
) {
    private val modernAuthenticators =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticateStrongOrCredential(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.from(context).canAuthenticate(modernAuthenticators) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            runCatching {
                val biometricReady =
                    BiometricManager
                        .from(context)
                        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                        BiometricManager.BIOMETRIC_SUCCESS
                val keyguardSecure = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
                biometricReady || keyguardSecure
            }.getOrDefault(false)
        }
    }

    fun authenticateVault(
        activity: FragmentActivity?,
        onUnlocked: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (activity == null || !canAuthenticateStrongOrCredential()) {
            onUnlocked()
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt =
            BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onUnlocked()
                    }

                    override fun onAuthenticationError(
                        errorCode: Int,
                        errString: CharSequence,
                    ) {
                        onError(errString.toString())
                    }
                },
            )
        runCatching {
            val builder =
                BiometricPrompt.PromptInfo
                    .Builder()
                    .setTitle("Unlock Signature & Stamp Vault")
                    .setSubtitle("Verify your identity to access saved seals and signatures")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(modernAuthenticators)
            } else {
                // Biometric 1.1.0 throws IllegalArgumentException on combined authenticators below API 30.
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onError(err.message ?: "Biometric authentication unavailable")
        }
    }
}
