package com.manayam.app.core.util

import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formatters {

    val INDONESIAN_LOCALE: Locale = Locale.forLanguageTag("id-ID")

    private val rupiahSymbols: DecimalFormatSymbols =
        DecimalFormatSymbols(INDONESIAN_LOCALE).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", INDONESIAN_LOCALE)

    private val fullDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", INDONESIAN_LOCALE)

    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", INDONESIAN_LOCALE)

    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", INDONESIAN_LOCALE)

    private val monthYearFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM yyyy", INDONESIAN_LOCALE)

    /**
     * Formats a `Long` Rupiah amount using Indonesian dot thousands grouping, e.g. `"Rp 125.000"`.
     * Negative values format as `"-Rp 25.000"` (or `"-25.000"` when [withPrefix] is `false`).
     */
    fun formatRupiah(amount: Long, withPrefix: Boolean = true): String {
        val isNegative = amount < 0L
        val absValue = if (amount == Long.MIN_VALUE) Long.MAX_VALUE else abs(amount)
        val formattedDigits = DecimalFormat("#,##0", rupiahSymbols).format(absValue)
        val prefix = if (withPrefix) "Rp " else ""
        val sign = if (isNegative) "-" else ""
        return "$sign$prefix$formattedDigits"
    }

    /**
     * Compact Indonesian currency formatter for chart axes & KPI chips (e.g. `"Rp 1,25 Jt"`, `"Rp 850 Rb"`).
     */
    fun formatCompactRupiah(amount: Long): String {
        val sign = if (amount < 0L) "-" else ""
        val absVal = if (amount == Long.MIN_VALUE) Long.MAX_VALUE else abs(amount)
        val compactDf = DecimalFormat("0.##", rupiahSymbols)
        return when {
            absVal >= 1_000_000_000L -> "${sign}Rp ${compactDf.format(absVal / 1_000_000_000.0)} M"
            absVal >= 1_000_000L -> "${sign}Rp ${compactDf.format(absVal / 1_000_000.0)} Jt"
            absVal >= 1_000L -> "${sign}Rp ${compactDf.format(absVal / 1_000.0)} Rb"
            else -> formatRupiah(amount)
        }
    }

    /**
     * Extracts digits from a formatted Rupiah text input (e.g. `"Rp 125.000"` -> `125000L`).
     */
    fun parseRupiahDigits(raw: String): Long {
        val digits = raw.filter { it.isDigit() }
        return digits.toLongOrNull() ?: 0L
    }

    /**
     * Formats fractional stock/recipe quantities cleanly in Indonesian notation (`2.0` -> `"2"`, `2.5` -> `"2,5"`).
     */
    fun formatQuantity(qty: Double): String {
        return DecimalFormat("#,##0.##", rupiahSymbols).format(qty)
    }

    // ========================================================================
    // Indonesian Date & Time Formatters (java.time.*)
    // ========================================================================

    fun formatDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(shortDateFormatter)
    }

    fun formatFullDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(fullDateFormatter)
    }

    fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(dateTimeFormatter)
    }

    fun formatTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(timeFormatter)
    }

    fun formatMonthYear(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(monthYearFormatter)
    }

    // ========================================================================
    // Epoch Millis Range Helpers (Start/End of Day & Month)
    // ========================================================================

    fun startOfDayMillis(
        epochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val localDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return startOfDayMillis(localDate, zoneId)
    }

    fun startOfDayMillis(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return date.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    fun endOfDayMillis(
        epochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val localDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        return endOfDayMillis(localDate, zoneId)
    }

    fun endOfDayMillis(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    }

    fun startOfMonthMillis(
        epochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val yearMonth = YearMonth.from(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
        return startOfMonthMillis(yearMonth, zoneId)
    }

    fun startOfMonthMillis(
        yearMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return startOfDayMillis(yearMonth.atDay(1), zoneId)
    }

    fun endOfMonthMillis(
        epochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val yearMonth = YearMonth.from(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
        return endOfMonthMillis(yearMonth, zoneId)
    }

    fun endOfMonthMillis(
        yearMonth: YearMonth,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return endOfDayMillis(yearMonth.atEndOfMonth(), zoneId)
    }

    // ========================================================================
    // WhatsApp Phone Normalizer & Deep-Link Helper
    // ========================================================================

    /**
     * Normalizes Indonesian mobile numbers (`"0812-3456-7890"`, `"+62 812 3456 7890"`,
     * `"+62 0812..."`, `"812..."`) into international WhatsApp format `"6281234567890"`.
     */
    fun normalizeWhatsAppPhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("620") -> "62" + digits.drop(3)
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    /**
     * Builds an `https://wa.me/<phone>?text=<encoded>` link, or returns `null` if [rawPhone] has no digits.
     */
    fun buildWhatsAppUrl(rawPhone: String, message: String = ""): String? {
        val normalized = normalizeWhatsAppPhone(rawPhone)
        if (normalized.isBlank()) return null
        return if (message.isBlank()) {
            "https://wa.me/$normalized"
        } else {
            val encodedText = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
            "https://wa.me/$normalized?text=$encodedText"
        }
    }
}
