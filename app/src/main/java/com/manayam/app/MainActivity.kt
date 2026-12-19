package com.manayam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.ui.navigation.ManaYamNavGraph
import com.manayam.app.ui.settings.PinLockCallbacks
import com.manayam.app.ui.settings.PinLockMode
import com.manayam.app.ui.settings.PinLockScreen
import com.manayam.app.ui.theme.ManaYamTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ManaYamApplication).container

        setContent {
            val themeMode by container.preferencesRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val storeProfile by container.preferencesRepository.storeProfile
                .collectAsStateWithLifecycle(initialValue = StoreProfile())

            // Hold initial PIN state as null until DataStore emits its first value so
            // protected screens never flash on cold start when PIN lock is enabled.
            val isPinEnabledState by produceState<Boolean?>(
                initialValue = null,
                container.pinLockManager
            ) {
                container.pinLockManager.isPinEnabled.collect { enabled ->
                    value = enabled
                }
            }
            var isSessionUnlocked by rememberSaveable { mutableStateOf(false) }

            val pinLockCallbacks = remember(container.pinLockManager, isPinEnabledState) {
                PinLockCallbacks(
                    isPinEnabled = isPinEnabledState == true,
                    onVerifyPin = { pin -> container.pinLockManager.verifyPin(pin) },
                    onSetPin = { pin ->
                        container.pinLockManager.setPin(pin)
                        isSessionUnlocked = true
                    },
                    onDisablePin = {
                        container.pinLockManager.disablePin()
                        isSessionUnlocked = true
                    }
                )
            }

            ManaYamTheme(themeMode = themeMode) {
                val pinEnabled = isPinEnabledState
                when {
                    pinEnabled == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    }

                    pinEnabled && !isSessionUnlocked -> {
                        PinLockScreen(
                            mode = PinLockMode.UNLOCK,
                            callbacks = pinLockCallbacks,
                            onSuccess = { isSessionUnlocked = true },
                            storeName = storeProfile.storeName.ifBlank { "ManaYam" },
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .safeDrawingPadding()
                        )
                    }

                    else -> {
                        ManaYamNavGraph(
                            container = container,
                            pinLockCallbacks = pinLockCallbacks
                        )
                    }
                }
            }
        }
    }
}
