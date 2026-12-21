package com.manayam.app.data.preferences

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object PinHasher {
    const val MIN_PIN_LENGTH: Int = 4
    const val MAX_PIN_LENGTH: Int = 6
    private const val SALT_BYTES: Int = 16

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length in MIN_PIN_LENGTH..MAX_PIN_LENGTH && pin.all { it in '0'..'9' }
    }

    fun generateSaltBase64(numBytes: Int = SALT_BYTES): String {
        require(numBytes > 0) { "Salt byte length must be positive" }
        val salt = ByteArray(numBytes)
        secureRandom.nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        require(isValidPinFormat(pin)) {
            "Kode PIN harus berupa $MIN_PIN_LENGTH sampai $MAX_PIN_LENGTH angka saja."
        }
        require(saltBase64.isNotBlank()) { "Kunci pengaman PIN kosong. Silakan atur ulang PIN." }

        val saltBytes = Base64.getDecoder().decode(saltBase64)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltBytes)
        digest.update(':'.code.toByte())
        digest.update(pin.toByteArray(StandardCharsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest.digest())
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (!isValidPinFormat(pin) || saltBase64.isBlank() || expectedHashBase64.isBlank()) {
            return false
        }
        return runCatching {
            val computed = Base64.getDecoder().decode(hashPin(pin, saltBase64))
            val expected = Base64.getDecoder().decode(expectedHashBase64)
            MessageDigest.isEqual(computed, expected)
        }.getOrDefault(false)
    }
}
