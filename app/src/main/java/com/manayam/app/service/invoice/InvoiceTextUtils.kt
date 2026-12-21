package com.manayam.app.service.invoice

import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderPaymentRecord
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.util.Formatters
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object InvoiceTextUtils {

    private val fileDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)

    private val fileDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)

    private val leadingBulletRegex = Regex("""^[\u2022\u00B7\u25AA\-\*]+\s*""")

    /**
     * Parses a package contents snapshot string into clean bullet item lines.
     * Splits on newlines, semicolons, bullet glyphs, or top-level commas (outside parentheses).
     */
    fun parsePackageBullets(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        raw.split(Regex("""[\r\n;\u2022]+""")).forEach { segment ->
            splitTopLevelCommas(segment).forEach { part ->
                val cleaned = part.trim().replace(leadingBulletRegex, "").trim()
                if (cleaned.isNotEmpty()) {
                    result += cleaned
                }
            }
        }
        return result
    }

    private fun splitTopLevelCommas(input: String): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var parenDepth = 0
        for (ch in input) {
            when (ch) {
                '(' -> {
                    parenDepth++
                    current.append(ch)
                }
                ')' -> {
                    if (parenDepth > 0) parenDepth--
                    current.append(ch)
                }
                ',' -> {
                    if (parenDepth == 0) {
                        parts += current.toString()
                        current.setLength(0)
                    } else {
                        current.append(ch)
                    }
                }
                else -> current.append(ch)
            }
        }
        parts += current.toString()
        return parts
    }

    fun formatAddonLine(addon: SelectedAddonSnapshot): String {
        val qtyPart = if (addon.quantity > 1) " x${addon.quantity}" else ""
        val pricePart = if (addon.totalPrice > 0L) {
            " (${Formatters.formatRupiah(addon.totalPrice)})"
        } else {
            ""
        }
        return "+ ${addon.name.trim()}$qtyPart$pricePart"
    }

    fun formatAddonLabelNoPrice(addon: SelectedAddonSnapshot): String {
        val qtyPart = if (addon.quantity > 1) " x${addon.quantity}" else ""
        return "+ ${addon.name.trim()}$qtyPart"
    }

    fun formatAddonsSummary(addons: List<SelectedAddonSnapshot>): String {
        if (addons.isEmpty()) return ""
        return addons.joinToString(", ") { addon ->
            val qtyPart = if (addon.quantity > 1) " x${addon.quantity}" else ""
            "${addon.name.trim()}$qtyPart"
        }
    }

    fun buildPaymentLabel(
        index: Int,
        totalCount: Int,
        order: OrderDetail,
        payment: OrderPaymentRecord
    ): String {
        return when {
            totalCount == 1 -> {
                if (order.paymentStatus == PaymentStatus.PAID &&
                    payment.amount >= order.totalCustomerBill
                ) {
                    "Bayar (Sudah Lunas)"
                } else {
                    "Uang Muka / Bayar"
                }
            }
            index == 0 -> "Uang Muka / Bayar #1"
            index == totalCount - 1 && order.paymentStatus == PaymentStatus.PAID -> "Pelunasan"
            else -> "Bayar #${index + 1}"
        }
    }

    fun sanitizeFileNameSegment(raw: String, fallback: String = "dokumen"): String {
        val sanitized = raw
            .trim()
            .replace(Regex("""[^A-Za-z0-9_\-]+"""), "_")
            .replace(Regex("""_+"""), "_")
            .trim('_')
            .take(48)
        return sanitized.ifEmpty { fallback }
    }

    fun formatDateForFile(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(fileDateFormatter)
    }

    fun formatDateTimeForFile(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(fileDateTimeFormatter)
    }
}
