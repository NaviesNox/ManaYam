package com.manayam.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PinLockManager(
    private val dataStore: DataStore<Preferences>
) {

    constructor(context: Context) : this(context.applicationContext.manaYamDataStore)

    private object Keys {
        val PIN_HASH = stringPreferencesKey("app_pin_hash")
        val PIN_SALT = stringPreferencesKey("app_pin_salt")
    }

    val isPinEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        !prefs[Keys.PIN_HASH].isNullOrBlank() && !prefs[Keys.PIN_SALT].isNullOrBlank()
    }

    suspend fun isPinEnabledNow(): Boolean {
        return isPinEnabled.first()
    }

    suspend fun setPin(pin: String) {
        require(PinHasher.isValidPinFormat(pin)) {
            "Kode PIN harus berupa ${PinHasher.MIN_PIN_LENGTH} sampai ${PinHasher.MAX_PIN_LENGTH} angka saja. Silakan coba lagi."
        }
        val salt = PinHasher.generateSaltBase64()
        val hash = PinHasher.hashPin(pin, salt)
        dataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val prefs = dataStore.data.first()
        val salt = prefs[Keys.PIN_SALT].orEmpty()
        val expectedHash = prefs[Keys.PIN_HASH].orEmpty()
        if (salt.isBlank() || expectedHash.isBlank()) return false
        return PinHasher.verifyPin(pin, salt, expectedHash)
    }

    suspend fun disablePin() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.PIN_HASH)
        }
    }
}
