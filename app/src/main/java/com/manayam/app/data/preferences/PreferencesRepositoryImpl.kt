package com.manayam.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : PreferencesRepository {

    constructor(context: Context) : this(context.applicationContext.manaYamDataStore)

    private object Keys {
        val STORE_NAME = stringPreferencesKey("store_name")
        val STORE_TAGLINE = stringPreferencesKey("store_tagline")
        val STORE_ADDRESS = stringPreferencesKey("store_address")
        val STORE_PHONE = stringPreferencesKey("store_phone")
        val STORE_BANK_INFO = stringPreferencesKey("store_bank_info")
        val RECEIPT_FOOTER_NOTE = stringPreferencesKey("receipt_footer_note")
        val TRACK_PAYMENT_STATUS = booleanPreferencesKey("track_payment_status")

        val PRINTER_DEVICE_NAME = stringPreferencesKey("printer_device_name")
        val PRINTER_DEVICE_ADDRESS = stringPreferencesKey("printer_device_address")
        val PRINTER_PAPER_WIDTH = stringPreferencesKey("printer_paper_width")
        val PRINTER_AUTO_PRINT = booleanPreferencesKey("printer_auto_print")
        val PRINTER_PRINT_HEADER = booleanPreferencesKey("printer_print_header")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    override val storeProfile: Flow<StoreProfile> = dataStore.data.map { prefs ->
        prefs.toStoreProfile()
    }

    override val printerConfig: Flow<PrinterConfig> = dataStore.data.map { prefs ->
        prefs.toPrinterConfig()
    }

    override val themeMode: Flow<AppThemeMode> = dataStore.data.map { prefs ->
        prefs.toThemeMode()
    }

    override val hasCompletedOnboarding: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETED] ?: false
    }

    override suspend fun getStoreProfile(): StoreProfile {
        return dataStore.data.first().toStoreProfile()
    }

    override suspend fun updateStoreProfile(profile: StoreProfile) {
        dataStore.edit { prefs ->
            prefs[Keys.STORE_NAME] = profile.storeName.trim().ifBlank { "ManaYam" }
            prefs[Keys.STORE_TAGLINE] = profile.tagline.trim()
            prefs[Keys.STORE_ADDRESS] = profile.address.trim()
            prefs[Keys.STORE_PHONE] = profile.phone.trim()
            prefs[Keys.STORE_BANK_INFO] = profile.bankPaymentInfo.trim()
            prefs[Keys.RECEIPT_FOOTER_NOTE] = profile.receiptFooterNote.trim()
            prefs[Keys.TRACK_PAYMENT_STATUS] = profile.trackPaymentStatus
        }
    }

    override suspend fun getPrinterConfig(): PrinterConfig {
        return dataStore.data.first().toPrinterConfig()
    }

    override suspend fun updatePrinterConfig(config: PrinterConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.PRINTER_DEVICE_NAME] = config.pairedDeviceName.trim()
            prefs[Keys.PRINTER_DEVICE_ADDRESS] = config.pairedDeviceAddress.trim()
            prefs[Keys.PRINTER_PAPER_WIDTH] = config.paperWidth.name
            prefs[Keys.PRINTER_AUTO_PRINT] = config.autoPrintOnSave
            prefs[Keys.PRINTER_PRINT_HEADER] = config.printStoreHeader
        }
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    private fun Preferences.toStoreProfile(): StoreProfile {
        val defaults = StoreProfile()
        return StoreProfile(
            storeName = this[Keys.STORE_NAME] ?: defaults.storeName,
            tagline = this[Keys.STORE_TAGLINE] ?: defaults.tagline,
            address = this[Keys.STORE_ADDRESS] ?: defaults.address,
            phone = this[Keys.STORE_PHONE] ?: defaults.phone,
            bankPaymentInfo = this[Keys.STORE_BANK_INFO] ?: defaults.bankPaymentInfo,
            receiptFooterNote = this[Keys.RECEIPT_FOOTER_NOTE] ?: defaults.receiptFooterNote,
            trackPaymentStatus = this[Keys.TRACK_PAYMENT_STATUS] ?: defaults.trackPaymentStatus
        )
    }

    private fun Preferences.toPrinterConfig(): PrinterConfig {
        val defaults = PrinterConfig()
        val widthName = this[Keys.PRINTER_PAPER_WIDTH]
        val width = widthName?.let { name ->
            PaperWidth.entries.firstOrNull { it.name == name }
        } ?: defaults.paperWidth

        return PrinterConfig(
            pairedDeviceName = this[Keys.PRINTER_DEVICE_NAME] ?: defaults.pairedDeviceName,
            pairedDeviceAddress = this[Keys.PRINTER_DEVICE_ADDRESS] ?: defaults.pairedDeviceAddress,
            paperWidth = width,
            autoPrintOnSave = this[Keys.PRINTER_AUTO_PRINT] ?: defaults.autoPrintOnSave,
            printStoreHeader = this[Keys.PRINTER_PRINT_HEADER] ?: defaults.printStoreHeader
        )
    }

    private fun Preferences.toThemeMode(): AppThemeMode {
        val raw = this[Keys.THEME_MODE] ?: return AppThemeMode.SYSTEM
        return AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.SYSTEM
    }
}
