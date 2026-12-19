package com.manayam.app.data.preferences

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    @Test
    fun `valid 4 to 6 digit pins pass format check and verify with matching salt and hash`() {
        val pins = listOf("1234", "08521", "987654")
        for (pin in pins) {
            assertTrue("Expected valid PIN: $pin", PinHasher.isValidPinFormat(pin))
            val salt = PinHasher.generateSaltBase64()
            val hash = PinHasher.hashPin(pin, salt)
            assertTrue(PinHasher.verifyPin(pin, salt, hash))
        }
    }

    @Test
    fun `same pin produces different hashes with different random salts`() {
        val saltA = PinHasher.generateSaltBase64()
        val saltB = PinHasher.generateSaltBase64()
        val hashA = PinHasher.hashPin("2580", saltA)
        val hashB = PinHasher.hashPin("2580", saltB)

        assertNotEquals(saltA, saltB)
        assertNotEquals(hashA, hashB)
        assertTrue(PinHasher.verifyPin("2580", saltA, hashA))
        assertTrue(PinHasher.verifyPin("2580", saltB, hashB))
    }

    @Test
    fun `wrong pin or tampered hash is rejected`() {
        val salt = PinHasher.generateSaltBase64()
        val hash = PinHasher.hashPin("1357", salt)

        assertFalse(PinHasher.verifyPin("1358", salt, hash))
        assertFalse(PinHasher.verifyPin("01357", salt, hash))
        assertFalse(PinHasher.verifyPin("1357", PinHasher.generateSaltBase64(), hash))
        assertFalse(PinHasher.verifyPin("1357", salt, "AAAA"))
        assertFalse(PinHasher.verifyPin("", salt, hash))
    }

    @Test
    fun `invalid pin formats fail validation and throw on hashPin`() {
        val invalidPins = listOf("", "123", "1234567", "12ab", "12 4", "-123")
        val salt = PinHasher.generateSaltBase64()

        for (bad in invalidPins) {
            assertFalse("Expected invalid PIN: '$bad'", PinHasher.isValidPinFormat(bad))
            var threw = false
            try {
                PinHasher.hashPin(bad, salt)
            } catch (_: IllegalArgumentException) {
                threw = true
            }
            assertTrue("Expected IllegalArgumentException for '$bad'", threw)
        }
    }
}
