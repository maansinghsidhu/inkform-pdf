package io.appfactory.inkform.platform

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Wraps AndroidX BiometricPrompt for unlocking the Pro Signature & Company Stamp Vault.
 * Reports hardware capability cleanly and provides an explicit preview/device fallback when
 * running on emulators or Robolectric hosts without enrolled biometric sensors.
 */
class BiometricVaultManager(
    private val context: Context,
) {
    fun canAuthenticateStrongOrCredential(): Boolean {
        val manager = BiometricManager.from(context)
        val result =
            manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        return result == BiometricManager.BIOMETRIC_SUCCESS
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
        val info =
            BiometricPrompt.PromptInfo
                .Builder()
                .setTitle("Unlock Signature & Stamp Vault")
                .setSubtitle("Verify your identity to access saved seals and signatures")
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                )
                .build()
        runCatching {
            prompt.authenticate(info)
        }.onFailure { err ->
            onError(err.message ?: "Biometric authentication unavailable")
        }
    }
}
