package com.manayam.app.ui.settings

data class PinLockCallbacks(
    val isPinEnabled: Boolean,
    val onVerifyPin: suspend (String) -> Boolean,
    val onSetPin: suspend (String) -> Unit,
    val onDisablePin: suspend () -> Unit
)
