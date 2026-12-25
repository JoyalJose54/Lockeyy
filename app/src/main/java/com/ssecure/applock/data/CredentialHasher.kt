package com.ssecure.applock.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Hashes PINs and patterns with PBKDF2 and a random salt, stored as "v2:salt:hash". */
object CredentialHasher {
    private const val PREFIX = "v2"
    private const val ITERATIONS = 60_000
    private const val SALT_BYTES = 16
    private const val HASH_BITS = 256

    fun hash(input: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val encoder = Base64.getEncoder()
        return "$PREFIX:${encoder.encodeToString(salt)}:${encoder.encodeToString(pbkdf2(input, salt))}"
    }

    fun verify(input: String, stored: String): Boolean {
        if (input.isEmpty()) return false
        if (isLegacy(stored)) {
            return MessageDigest.isEqual(legacyHash(input).toByteArray(), stored.toByteArray())
        }
        val parts = stored.split(":")
        if (parts.size != 3) return false
        return try {
            val decoder = Base64.getDecoder()
            MessageDigest.isEqual(pbkdf2(input, decoder.decode(parts[1])), decoder.decode(parts[2]))
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /** Version 1.0.0 stored a plain SHA-256 hash. It is replaced after the next correct entry. */
    fun isLegacy(stored: String): Boolean = !stored.startsWith("$PREFIX:")

    internal fun legacyHash(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun pbkdf2(input: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(input.toCharArray(), salt, ITERATIONS, HASH_BITS))
            .encoded
}
