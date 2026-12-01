package io.appfactory.inkform.data.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts sensitive Identity Profile payloads at rest using AES-256-GCM.
 * Uses Android Keystore hardware/OS key protection on devices, with a per-install random
 * 256-bit software AES-GCM fallback stored in app-private storage when AndroidKeyStore
 * is unavailable (e.g. Robolectric JVM tests).
 */
class ProfileCryptoEngine(
    private val context: Context,
) {
    private val appContext = context.applicationContext
    private val keyAlias = "${appContext.packageName}.identity_vault_key_v1"
    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: String): String {
        val rawBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        val (prefix, key) = resolveKey()
        val iv = ByteArray(GCM_IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        if (prefix == KEYSTORE_PREFIX) {
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val cipherIv = cipher.iv
            val encrypted = cipher.doFinal(rawBytes)
            val packed = ByteArray(1 + cipherIv.size + encrypted.size)
            packed[0] = cipherIv.size.toByte()
            System.arraycopy(cipherIv, 0, packed, 1, cipherIv.size)
            System.arraycopy(encrypted, 0, packed, 1 + cipherIv.size, encrypted.size)
            return prefix + Base64.encodeToString(packed, Base64.NO_WRAP)
        } else {
            secureRandom.nextBytes(iv)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(rawBytes)
            val packed = ByteArray(1 + iv.size + encrypted.size)
            packed[0] = iv.size.toByte()
            System.arraycopy(iv, 0, packed, 1, iv.size)
            System.arraycopy(encrypted, 0, packed, 1 + iv.size, encrypted.size)
            return prefix + Base64.encodeToString(packed, Base64.NO_WRAP)
        }
    }

    fun decryptResult(encoded: String): Result<String> = runCatching {
        val isKeystore = encoded.startsWith(KEYSTORE_PREFIX)
        val isSoftware = encoded.startsWith(SOFTWARE_PREFIX)
        if (!isKeystore && !isSoftware) {
            return@runCatching encoded.ifBlank { "" }
        }
        val b64 = encoded.substring(KEYSTORE_PREFIX.length)
        val packed = Base64.decode(b64, Base64.NO_WRAP)
        val ivLen = packed.firstOrNull()?.toInt()?.and(0xFF) ?: 0
        require(packed.size >= 2 && ivLen > 0 && packed.size > 1 + ivLen) {
            "Malformed encrypted payload."
        }
        val iv = packed.copyOfRange(1, 1 + ivLen)
        val cipherBytes = packed.copyOfRange(1 + ivLen, packed.size)
        val key =
            if (isKeystore) {
                requireNotNull(getOrCreateKeystoreKey()) { "AndroidKeyStore key unavailable." }
            } else {
                softwareFallbackKey()
            }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
    }

    fun decrypt(encoded: String): String = decryptResult(encoded).getOrElse { "" }

    private fun resolveKey(): Pair<String, SecretKey> {
        val keystoreKey = getOrCreateKeystoreKey()
        return if (keystoreKey != null) {
            KEYSTORE_PREFIX to keystoreKey
        } else {
            SOFTWARE_PREFIX to softwareFallbackKey()
        }
    }

    private fun getOrCreateKeystoreKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return@runCatching existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec =
            KeyGenParameterSpec
                .Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        generator.init(spec)
        generator.generateKey()
    }.getOrNull()

    private fun softwareFallbackKey(): SecretKey {
        val prefs = appContext.getSharedPreferences(FALLBACK_PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(FALLBACK_KEY_PREF, null)
        val keyBytes =
            stored
                ?.let { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() }
                ?.takeIf { it.size == 32 }
                ?: ByteArray(32).also { generated ->
                    secureRandom.nextBytes(generated)
                    prefs
                        .edit()
                        .putString(FALLBACK_KEY_PREF, Base64.encodeToString(generated, Base64.NO_WRAP))
                        .apply()
                }
        return SecretKeySpec(keyBytes, "AES")
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val KEYSTORE_PREFIX = "KS1:"
        private const val SOFTWARE_PREFIX = "SW1:"
        private const val FALLBACK_PREFS = "inkform_crypto_prefs"
        private const val FALLBACK_KEY_PREF = "sw_aes256_key"
    }
}
