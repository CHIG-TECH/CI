package com.example.admin

import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale

object AdminSecurity {
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()
    private val recoveryAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val emailRegex = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Multi-round salted SHA-256 hash using JDK standard crypto (API 24+ compatible).
     * Never stores plaintext passphrases or recovery codes.
     */
    fun hashSecret(secret: String, saltHex: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        var current = "$saltHex:$secret".toByteArray(Charsets.UTF_8)
        repeat(4096) {
            md.reset()
            current = md.digest(current)
        }
        return current.joinToString("") { "%02x".format(it) }
    }

    fun verifySecret(secret: String, saltHex: String, expectedHashHex: String): Boolean {
        if (secret.isBlank() || saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashSecret(secret, saltHex).toByteArray(Charsets.UTF_8)
        val expected = expectedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    /**
     * Generates a readable one-time recovery code (e.g., COAP-7K2M-P9QX-4R8N).
     * Caller displays it once to the owner and stores only its salted hash.
     */
    fun generateRecoveryCode(): String {
        fun chunk(): String = (1..4).map {
            recoveryAlphabet[secureRandom.nextInt(recoveryAlphabet.length)]
        }.joinToString("")
        return "COAP-${chunk()}-${chunk()}-${chunk()}"
    }

    fun hashRecoveryCode(code: String): String {
        val normalized = normalizeRecoveryCode(code)
        return hashSecret(normalized, "coap_recovery_v1")
    }

    fun verifyRecoveryCode(input: String, expectedHash: String): Boolean {
        if (input.isBlank() || expectedHash.isBlank()) return false
        val normalized = normalizeRecoveryCode(input)
        val actual = hashSecret(normalized, "coap_recovery_v1").toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun normalizeRecoveryCode(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(" ", "")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase(Locale.US)

    fun isValidEmail(raw: String): Boolean = emailRegex.matches(normalizeEmail(raw))

    /**
     * Strictly allows empty URLs or explicit http/https URLs.
     * Blocks javascript:, data:, file:, content:, intent:, and malformed schemes.
     */
    fun isSafeExternalUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeText(raw: String, maxLen: Int): String = raw.trim().take(maxLen)

    fun sha256Text(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
