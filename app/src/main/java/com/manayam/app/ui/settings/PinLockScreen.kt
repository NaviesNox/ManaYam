package com.manayam.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

enum class PinLockMode {
    UNLOCK,
    SETUP_NEW,
    DISABLE_VERIFY
}

@Composable
fun PinLockScreen(
    mode: PinLockMode,
    callbacks: PinLockCallbacks,
    onSuccess: () -> Unit,
    onCancel: (() -> Unit)? = null,
    storeName: String = "ManaYam",
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val maxPinLength = 6
    val minPinLength = 4

    var currentInput by remember(mode) { mutableStateOf("") }
    var firstSetupPin by remember(mode) { mutableStateOf<String?>(null) }
    var errorMessage by remember(mode) { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val isConfirmStep = mode == PinLockMode.SETUP_NEW && firstSetupPin != null

    val title = when (mode) {
        PinLockMode.UNLOCK -> "Masukkan PIN Anda"
        PinLockMode.SETUP_NEW -> if (isConfirmStep) "Ulangi PIN Sekali Lagi" else "Buat PIN Baru (4–6 angka)"
        PinLockMode.DISABLE_VERIFY -> "Masukkan PIN Lama untuk Mematikan Kunci"
    }

    val subtitle = when (mode) {
        PinLockMode.UNLOCK -> "Ketik 4–6 angka rahasia untuk membuka $storeName"
        PinLockMode.SETUP_NEW -> if (isConfirmStep) {
            "Ketik ulang ${firstSetupPin?.length ?: 4} angka yang sama agar tidak salah"
        } else {
            "Pilih angka yang mudah Anda ingat untuk menjaga catatan usaha"
        }
        PinLockMode.DISABLE_VERIFY -> "Setelah dimatikan, aplikasi bisa langsung dibuka tanpa PIN"
    }

    fun appendDigit(digit: String) {
        if (isProcessing || currentInput.length >= maxPinLength) return
        currentInput += digit
        errorMessage = null
    }

    fun deleteLast() {
        if (isProcessing || currentInput.isEmpty()) return
        currentInput = currentInput.dropLast(1)
        errorMessage = null
    }

    fun submit() {
        if (isProcessing) return
        if (currentInput.length < minPinLength) {
            errorMessage = "PIN minimal $minPinLength angka ya."
            return
        }

        when (mode) {
            PinLockMode.SETUP_NEW -> {
                val first = firstSetupPin
                if (first == null) {
                    firstSetupPin = currentInput
                    currentInput = ""
                    errorMessage = null
                } else {
                    if (currentInput != first) {
                        errorMessage = "PIN kedua tidak sama. Yuk coba ketik ulang."
                        currentInput = ""
                    } else {
                        isProcessing = true
                        scope.launch {
                            runCatching {
                                callbacks.onSetPin(currentInput)
                            }.onSuccess {
                                onSuccess()
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Gagal menyimpan PIN. Silakan coba lagi."
                                currentInput = ""
                            }
                            isProcessing = false
                        }
                    }
                }
            }

            PinLockMode.UNLOCK -> {
                isProcessing = true
                scope.launch {
                    val ok = runCatching { callbacks.onVerifyPin(currentInput) }.getOrDefault(false)
                    isProcessing = false
                    if (ok) {
                        onSuccess()
                    } else {
                        errorMessage = "PIN belum benar. Silakan coba lagi."
                        currentInput = ""
                    }
                }
            }

            PinLockMode.DISABLE_VERIFY -> {
                isProcessing = true
                scope.launch {
                    val ok = runCatching { callbacks.onVerifyPin(currentInput) }.getOrDefault(false)
                    if (!ok) {
                        isProcessing = false
                        errorMessage = "PIN belum benar, jadi kunci belum dimatikan."
                        currentInput = ""
                        return@launch
                    }
                    runCatching {
                        callbacks.onDisablePin()
                    }.onSuccess {
                        onSuccess()
                    }.onFailure { err ->
                        errorMessage = err.message ?: "Gagal mematikan kunci PIN. Silakan coba lagi."
                        currentInput = ""
                    }
                    isProcessing = false
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (onCancel != null) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Dot Indicators (6 slots; first 4 prominent, 5-6 active when typed)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    val slotCount = if (isConfirmStep) {
                        firstSetupPin?.length ?: maxPinLength
                    } else {
                        maxPinLength
                    }
                    repeat(slotCount) { index ->
                        val isFilled = index < currentInput.length
                        val isOptionalSlot = !isConfirmStep && index >= minPinLength
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                errorMessage != null -> MaterialTheme.colorScheme.error
                                isFilled -> MaterialTheme.colorScheme.primary
                                isOptionalSlot -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            },
                            label = "pinDot"
                        )
                        Box(
                            modifier = Modifier
                                .size(if (isFilled) 16.dp else 14.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                // Status / Error line
                Box(
                    modifier = Modifier.height(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isProcessing -> CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        errorMessage != null -> Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        currentInput.length in minPinLength..maxPinLength -> Text(
                            text = "Tekan tombol centang untuk lanjut",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    rows.forEach { rowDigits ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowDigits.forEach { digit ->
                                KeypadDigitButton(
                                    digit = digit,
                                    enabled = !isProcessing,
                                    onClick = { appendDigit(digit) }
                                )
                            }
                        }
                    }

                    // Bottom row: Backspace | 0 | Submit
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isProcessing && currentInput.isNotEmpty(), onClick = ::deleteLast),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                alpha = if (currentInput.isNotEmpty()) 0.6f else 0.25f
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Hapus angka",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(
                                        alpha = if (currentInput.isNotEmpty()) 1f else 0.38f
                                    )
                                )
                            }
                        }

                        KeypadDigitButton(
                            digit = "0",
                            enabled = !isProcessing,
                            onClick = { appendDigit("0") }
                        )

                        val canSubmit = !isProcessing && currentInput.length >= minPinLength
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canSubmit, onClick = ::submit),
                            shape = CircleShape,
                            color = if (canSubmit) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Konfirmasi PIN",
                                    tint = if (canSubmit) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }

                if (isConfirmStep) {
                    TextButton(
                        onClick = {
                            firstSetupPin = null
                            currentInput = ""
                            errorMessage = null
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ulangi dari awal")
                    }
                } else if (onCancel != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(onClick = onCancel) {
                        Text("Batal")
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
