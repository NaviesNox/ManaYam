package com.manayam.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

internal const val MANAYAM_DATASTORE_NAME: String = "manayam_preferences"

val Context.manaYamDataStore: DataStore<Preferences> by preferencesDataStore(
    name = MANAYAM_DATASTORE_NAME
)
