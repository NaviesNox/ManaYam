package com.manayam.app.ui.finance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.InfoBlue
import com.manayam.app.ui.theme.InfoBlueContainer
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.LossRedContainer
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

enum class PeriodPreset(val label: String) {
    TODAY("Hari Ini"),
    LAST_7_DAYS("7 Hari"),
    THIS_MONTH("Bulan Ini"),
    CUSTOM("Kustom")
}

data class DateRangeMillis(
    val startMillis: Long,
    val endMillis: Long
) {
    fun formattedLabel(): String {
        val start = Formatters.formatDate(startMillis)
        val end = Formatters.formatDate(endMillis)
        return if (start == end) start else "$start – $end"
    }
}

internal fun computePeriodRange(
    preset: PeriodPreset,
    customRange: DateRangeMillis?,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): DateRangeMillis {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    return when (preset) {
        PeriodPreset.TODAY -> DateRangeMillis(
            startMillis = Formatters.startOfDayMillis(today, zoneId),
            endMillis = Formatters.endOfDayMillis(today, zoneId)
        )

        PeriodPreset.LAST_7_DAYS -> DateRangeMillis(
            startMillis = Formatters.startOfDayMillis(today.minusDays(6), zoneId),
            endMillis = Formatters.endOfDayMillis(today, zoneId)
        )

        PeriodPreset.THIS_MONTH -> DateRangeMillis(
            startMillis = Formatters.startOfMonthMillis(nowMillis, zoneId),
            endMillis = Formatters.endOfMonthMillis(nowMillis, zoneId)
        )

        PeriodPreset.CUSTOM -> customRange ?: DateRangeMillis(
            startMillis = Formatters.startOfMonthMillis(nowMillis, zoneId),
            endMillis = Formatters.endOfDayMillis(today, zoneId)
        )
    }
}

internal fun utcPickerMillisToLocalDate(utcMillis: Long): LocalDate {
    return Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
}

internal fun localDateToUtcPickerMillis(localDate: LocalDate): Long {
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

internal fun parseFinanceDecimal(raw: String): Double? {
    val cleaned = raw.trim().replace(',', '.')
    if (cleaned.isEmpty()) return null
    return cleaned.toDoubleOrNull()
}

internal fun formatPlainNumber(value: Double): String {
    if (value == value.toLong().toDouble()) {
        return value.toLong().toString()
    }
    return String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

internal class FinanceRupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val rawDigits = text.text.filter { it.isDigit() }
        if (rawDigits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }
        val formatted = buildString {
            val len = rawDigits.length
            rawDigits.forEachIndexed { index, ch ->
                append(ch)
                val remaining = len - index - 1
                if (remaining > 0 && remaining % 3 == 0) {
                    append('.')
                }
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, rawDigits.length)
                if (safe == 0) return 0
                val digitsAfter = rawDigits.length - safe
                val totalDots = (rawDigits.length - 1) / 3
                val dotsAfter = if (digitsAfter == 0) 0 else digitsAfter / 3
                val dotsBefore = (totalDots - dotsAfter).coerceAtLeast(0)
                return (safe + dotsBefore).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, formatted.length)
                var digitsCount = 0
                for (i in 0 until safe) {
                    if (formatted[i].isDigit()) digitsCount++
                }
                return digitsCount.coerceIn(0, text.text.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

internal data class FinanceSemanticColors(
    val profitBg: Color,
    val profitFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val lossBg: Color,
    val lossFg: Color,
    val infoBg: Color,
    val infoFg: Color
)

@Composable
internal fun rememberFinanceSemanticColors(): FinanceSemanticColors {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) {
        FinanceSemanticColors(
            profitBg = Color(0xFF144224),
            profitFg = Color(0xFFA7F0BA),
            warningBg = Color(0xFF4D3400),
            warningFg = Color(0xFFFFDF9E),
            lossBg = Color(0xFF641515),
            lossFg = Color(0xFFFFDAD6),
            infoBg = Color(0xFF143561),
            infoFg = Color(0xFFC2DCFF)
        )
    } else {
        FinanceSemanticColors(
            profitBg = ProfitGreenContainer,
            profitFg = ProfitGreen,
            warningBg = WarningAmberContainer,
            warningFg = WarningAmber,
            lossBg = LossRedContainer,
            lossFg = LossRed,
            infoBg = InfoBlueContainer,
            infoFg = InfoBlue
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IndonesianDateRangePickerDialog(
    initialRange: DateRangeMillis,
    onRangeSelected: (DateRangeMillis) -> Unit,
    onDismiss: () -> Unit
) {
    val zoneId = ZoneId.systemDefault()
    val startLocal = Instant.ofEpochMilli(initialRange.startMillis).atZone(zoneId).toLocalDate()
    val endLocal = Instant.ofEpochMilli(initialRange.endMillis).atZone(zoneId).toLocalDate()
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = localDateToUtcPickerMillis(startLocal),
        initialSelectedEndDateMillis = localDateToUtcPickerMillis(endLocal)
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val s = state.selectedStartDateMillis
                    val e = state.selectedEndDateMillis ?: s
                    if (s != null && e != null) {
                        val sDate = utcPickerMillisToLocalDate(s)
                        val eDate = utcPickerMillisToLocalDate(e)
                        onRangeSelected(
                            DateRangeMillis(
                                startMillis = Formatters.startOfDayMillis(sDate, zoneId),
                                endMillis = Formatters.endOfDayMillis(eDate, zoneId)
                            )
                        )
                    }
                },
                enabled = state.selectedStartDateMillis != null
            ) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = "Pilih Rentang Tanggal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            },
            headline = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val startText = state.selectedStartDateMillis?.let {
                        Formatters.formatDate(Formatters.startOfDayMillis(utcPickerMillisToLocalDate(it)))
                    } ?: "Mulai"
                    val endText = state.selectedEndDateMillis?.let {
                        Formatters.formatDate(Formatters.startOfDayMillis(utcPickerMillisToLocalDate(it)))
                    } ?: "Selesai"
                    Text(
                        text = "$startText  –  $endText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            showModeToggle = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
        )
    }
}
