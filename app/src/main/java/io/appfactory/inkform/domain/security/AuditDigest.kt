package io.appfactory.inkform.domain.security

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Pure-Kotlin SHA-256 digest calculator and audit seal formatter for signed PDF exports.
 */
object AuditDigest {
    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8 * 1024)
        FileInputStream(file).use { stream ->
            var read = stream.read(buffer)
            while (read >= 0) {
                if (read > 0) digest.update(buffer, 0, read)
                read = stream.read(buffer)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    fun shortFingerprint(sha256Hex: String): String {
        val clean = sha256Hex.trim()
        if (clean.length <= 14) return clean.uppercase()
        return "${clean.take(8).uppercase()}…${clean.takeLast(6).uppercase()}"
    }

    fun formatAuditFooter(
        sha256Hex: String,
        timestampIso: String,
    ): String = "INKFORM SEAL SHA-256 ${shortFingerprint(sha256Hex)} • $timestampIso"
}
