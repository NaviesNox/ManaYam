package com.manayam.app.service.printer

import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.util.Formatters
import com.manayam.app.service.invoice.InvoiceTextUtils
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.text.Normalizer
import java.time.ZoneId

/**
 * Pure Kotlin ESC/POS formatter supporting 58 mm (32 chars/line) and 80 mm (48 chars/line)
 * Bluetooth thermal printers. Generates both human-readable plain-text previews and
 * ESC/POS binary byte streams.
 */
object EscPosFormatter {

    // Standard ESC/POS control byte sequences
    val CMD_INIT: ByteArray = byteArrayOf(0x1B, 0x40)                  // ESC @
    val CMD_ALIGN_LEFT: ByteArray = byteArrayOf(0x1B, 0x61, 0x00)      // ESC a 0
    val CMD_ALIGN_CENTER: ByteArray = byteArrayOf(0x1B, 0x61, 0x01)    // ESC a 1
    val CMD_ALIGN_RIGHT: ByteArray = byteArrayOf(0x1B, 0x61, 0x02)     // ESC a 2
    val CMD_BOLD_ON: ByteArray = byteArrayOf(0x1B, 0x45, 0x01)         // ESC E 1
    val CMD_BOLD_OFF: ByteArray = byteArrayOf(0x1B, 0x45, 0x00)        // ESC E 0
    val CMD_SIZE_NORMAL: ByteArray = byteArrayOf(0x1D, 0x21, 0x00)     // GS ! 0
    val CMD_SIZE_DOUBLE_HEIGHT: ByteArray = byteArrayOf(0x1D, 0x21, 0x01) // GS ! 1
    val CMD_SIZE_DOUBLE_WH: ByteArray = byteArrayOf(0x1D, 0x21, 0x11)  // GS ! 17
    val CMD_CUT_PARTIAL: ByteArray = byteArrayOf(0x1D, 0x56, 0x42, 0x00) // GS V 66 0
    val CMD_CUT_FULL: ByteArray = byteArrayOf(0x1D, 0x56, 0x00)        // GS V 0
    private const val LF: Byte = 0x0A

    private enum class Align { LEFT, CENTER, RIGHT }

    private sealed interface PrintOp {
        data class TextLine(
            val text: String,
            val align: Align = Align.LEFT,
            val bold: Boolean = false,
            val doubleHeight: Boolean = false
        ) : PrintOp

        data class Blank(val count: Int = 1) : PrintOp
        data class Feed(val lines: Int) : PrintOp
        data object Cut : PrintOp
    }

    // ========================================================================
    // Text Sanitization & Layout Helpers
    // ========================================================================

    /**
     * Converts Unicode/Indonesian diacritics and typographic punctuation into safe printable
     * 7-bit ASCII so inexpensive thermal printers never emit mojibake.
     */
    fun sanitizeAscii(input: String): String {
        if (input.isEmpty()) return ""
        val preReplaced = buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '\u00A0', '\u2007', '\u202F' -> append(' ')
                    '\u2018', '\u2019', '\u201A', '\u2032' -> append('\'')
                    '\u201C', '\u201D', '\u201E', '\u2033' -> append('"')
                    '\u2013', '\u2014', '\u2015', '\u2212' -> append('-')
                    '\u2022', '\u00B7', '\u25AA', '\u25E6' -> append('*')
                    '\u2026' -> append("...")
                    '\u00D7' -> append('x')
                    '\u00F7' -> append('/')
                    '\u2264' -> append("<=")
                    '\u2265' -> append(">=")
                    '\u00B0' -> append(" deg")
                    '\u00DF' -> append("ss")
                    '\u00C6' -> append("AE")
                    '\u00E6' -> append("ae")
                    '\u00D8' -> append('O')
                    '\u00F8' -> append('o')
                    '\u0141' -> append('L')
                    '\u0142' -> append('l')
                    '\t' -> append(' ')
                    '\r' -> Unit
                    else -> append(ch)
                }
            }
        }
        val normalized = Normalizer.normalize(preReplaced, Normalizer.Form.NFD)
        return buildString(normalized.length) {
            for (ch in normalized) {
                val type = Character.getType(ch)
                if (type == Character.NON_SPACING_MARK.toInt() ||
                    type == Character.COMBINING_SPACING_MARK.toInt() ||
                    type == Character.ENCLOSING_MARK.toInt()
                ) {
                    continue
                }
                if (ch == '\n' || ch.code in 0x20..0x7E) {
                    append(ch)
                }
            }
        }
    }

    private fun sanitizeSingleLine(input: String): String {
        return sanitizeAscii(input)
            .replace('\n', ' ')
            .replace(Regex(" {2,}"), " ")
            .trim()
    }

    /**
     * Wraps [text] onto multiple lines each strictly `<= maxWidth` characters.
     * Supports an optional prefix [indent] on the first line and [continuationIndent] on
     * subsequent wrapped lines (defaults to spaces matching [indent]'s length for hanging indent).
     */
    fun wrapText(
        text: String,
        maxWidth: Int,
        indent: String = "",
        continuationIndent: String = " ".repeat(indent.length)
    ): List<String> {
        val safeWidth = maxWidth.coerceAtLeast(1)
        val rawFirstIndent = sanitizeAscii(indent).replace('\n', ' ')
        val firstIndent = if (rawFirstIndent.length >= safeWidth) {
            rawFirstIndent.take((safeWidth - 1).coerceAtLeast(0))
        } else {
            rawFirstIndent
        }
        val rawNextIndent = sanitizeAscii(continuationIndent).replace('\n', ' ')
        val nextIndent = if (rawNextIndent.length >= safeWidth) {
            rawNextIndent.take((safeWidth - 1).coerceAtLeast(0))
        } else {
            rawNextIndent
        }
        val sanitized = sanitizeAscii(text)
        if (sanitized.isBlank()) return emptyList()

        val lines = mutableListOf<String>()
        for (paragraph in sanitized.split('\n')) {
            val trimmedParagraph = paragraph.trim().replace(Regex(" {2,}"), " ")
            if (trimmedParagraph.isEmpty()) continue

            val words = trimmedParagraph.split(' ')
            val current = StringBuilder()
            var isFirstLineOfParagraph = true

            fun activeIndent(): String = if (isFirstLineOfParagraph) firstIndent else nextIndent
            fun activeContentWidth(): Int = (safeWidth - activeIndent().length).coerceAtLeast(1)

            fun emitLine(content: String) {
                lines += (activeIndent() + content).take(safeWidth)
                isFirstLineOfParagraph = false
            }

            for (word in words) {
                if (word.isEmpty()) continue
                val available = activeContentWidth()
                if (current.isEmpty()) {
                    if (word.length <= available) {
                        current.append(word)
                    } else {
                        var start = 0
                        while (start < word.length) {
                            val chunkWidth = activeContentWidth()
                            val end = (start + chunkWidth).coerceAtMost(word.length)
                            val chunk = word.substring(start, end)
                            if (end < word.length) {
                                emitLine(chunk)
                            } else {
                                current.append(chunk)
                            }
                            start = end
                        }
                    }
                } else if (current.length + 1 + word.length <= available) {
                    current.append(' ').append(word)
                } else {
                    emitLine(current.toString())
                    current.setLength(0)
                    val nextAvailable = activeContentWidth()
                    if (word.length <= nextAvailable) {
                        current.append(word)
                    } else {
                        var start = 0
                        while (start < word.length) {
                            val chunkWidth = activeContentWidth()
                            val end = (start + chunkWidth).coerceAtMost(word.length)
                            val chunk = word.substring(start, end)
                            if (end < word.length) {
                                emitLine(chunk)
                            } else {
                                current.append(chunk)
                            }
                            start = end
                        }
                    }
                }
            }
            if (current.isNotEmpty()) {
                emitLine(current.toString())
            }
        }
        return lines
    }

    /**
     * Aligns [left] on the left and [right] on the right inside a single line strictly `<= width`.
     */
    fun twoColumnLine(left: String, right: String, width: Int): String {
        val safeWidth = width.coerceAtLeast(1)
        val cleanLeft = sanitizeSingleLine(left)
        val cleanRight = sanitizeSingleLine(right)

        if (cleanRight.isEmpty()) return cleanLeft.take(safeWidth)
        if (cleanRight.length >= safeWidth) return cleanRight.take(safeWidth)
        if (cleanLeft.isEmpty()) return cleanRight.padStart(safeWidth)

        val minGap = 1
        val maxLeft = safeWidth - cleanRight.length - minGap
        val finalLeft = if (cleanLeft.length > maxLeft) {
            cleanLeft.take(maxLeft.coerceAtLeast(0))
        } else {
            cleanLeft
        }
        val spaces = (safeWidth - finalLeft.length - cleanRight.length).coerceAtLeast(0)
        return finalLeft + " ".repeat(spaces) + cleanRight
    }

    /**
     * Wraps [left] cleanly if needed and places [right] right-aligned on the last line
     * (or on a dedicated right-aligned line if there is not enough room). Every line is `<= width`.
     */
    fun twoColumnLines(left: String, right: String, width: Int): List<String> {
        val safeWidth = width.coerceAtLeast(1)
        val cleanRight = sanitizeSingleLine(right).take(safeWidth)
        val wrappedLeft = wrapText(left, safeWidth)
        if (wrappedLeft.isEmpty()) {
            return if (cleanRight.isEmpty()) emptyList() else listOf(cleanRight.padStart(safeWidth))
        }
        if (cleanRight.isEmpty()) return wrappedLeft

        val last = wrappedLeft.last()
        return if (last.length + 1 + cleanRight.length <= safeWidth) {
            wrappedLeft.dropLast(1) + twoColumnLine(last, cleanRight, safeWidth)
        } else {
            wrappedLeft + cleanRight.padStart(safeWidth)
        }
    }

    fun centerText(text: String, width: Int): String {
        val safeWidth = width.coerceAtLeast(1)
        val clean = sanitizeSingleLine(text).take(safeWidth)
        val totalPad = (safeWidth - clean.length).coerceAtLeast(0)
        val leftPad = totalPad / 2
        return " ".repeat(leftPad) + clean
    }

    fun divider(width: Int, char: Char = '-'): String {
        val safeWidth = width.coerceAtLeast(1)
        return char.toString().repeat(safeWidth)
    }

    fun doubleDivider(width: Int): String = divider(width, '=')

    // ========================================================================
    // Public Plain-Text Preview Builders
    // ========================================================================

    fun formatReceiptText(
        order: OrderDetail,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        printStoreHeader: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return renderPreview(
            ops = buildReceiptOps(order, storeProfile, paperWidth, printStoreHeader, zoneId),
            width = paperWidth.charsPerLine
        )
    }

    fun formatKitchenTicketText(
        order: OrderDetail,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return renderPreview(
            ops = buildKitchenTicketOps(order, paperWidth, zoneId),
            width = paperWidth.charsPerLine
        )
    }

    fun formatDailySummaryText(
        report: FinancialReportSummary,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        printStoreHeader: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return renderPreview(
            ops = buildDailySummaryOps(report, storeProfile, paperWidth, printStoreHeader, zoneId),
            width = paperWidth.charsPerLine
        )
    }

    fun formatTestPageText(
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        return renderPreview(
            ops = buildTestPageOps(storeProfile, paperWidth, zoneId),
            width = paperWidth.charsPerLine
        )
    }

    // ========================================================================
    // Public Binary ESC/POS Byte-Array Builders
    // ========================================================================

    fun buildReceiptBytes(
        order: OrderDetail,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        printStoreHeader: Boolean = true,
        feedLines: Int = 4,
        autoCut: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ByteArray {
        val ops = buildReceiptOps(order, storeProfile, paperWidth, printStoreHeader, zoneId)
            .withTrailingFeedAndCut(feedLines, autoCut)
        return renderEscPosBytes(ops)
    }

    fun buildKitchenTicketBytes(
        order: OrderDetail,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        feedLines: Int = 4,
        autoCut: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ByteArray {
        val ops = buildKitchenTicketOps(order, paperWidth, zoneId)
            .withTrailingFeedAndCut(feedLines, autoCut)
        return renderEscPosBytes(ops)
    }

    fun buildDailySummaryBytes(
        report: FinancialReportSummary,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        printStoreHeader: Boolean = true,
        feedLines: Int = 4,
        autoCut: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ByteArray {
        val ops = buildDailySummaryOps(report, storeProfile, paperWidth, printStoreHeader, zoneId)
            .withTrailingFeedAndCut(feedLines, autoCut)
        return renderEscPosBytes(ops)
    }

    fun buildTestPageBytes(
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58,
        feedLines: Int = 4,
        autoCut: Boolean = true,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ByteArray {
        val ops = buildTestPageOps(storeProfile, paperWidth, zoneId)
            .withTrailingFeedAndCut(feedLines, autoCut)
        return renderEscPosBytes(ops)
    }

    // ========================================================================
    // Internal Document Op Builders
    // ========================================================================

    private fun List<PrintOp>.withTrailingFeedAndCut(
        feedLines: Int,
        autoCut: Boolean
    ): List<PrintOp> {
        val list = this.toMutableList()
        if (feedLines > 0) list += PrintOp.Feed(feedLines)
        if (autoCut) list += PrintOp.Cut
        return list
    }

    private fun MutableList<PrintOp>.addStoreHeader(
        storeProfile: StoreProfile,
        width: Int
    ) {
        val name = storeProfile.storeName.ifBlank { "ManaYam" }
        wrapText(name, width).forEach { line ->
            add(PrintOp.TextLine(line, align = Align.CENTER, bold = true, doubleHeight = true))
        }
        if (storeProfile.tagline.isNotBlank()) {
            wrapText(storeProfile.tagline, width).forEach { line ->
                add(PrintOp.TextLine(line, align = Align.CENTER))
            }
        }
        if (storeProfile.address.isNotBlank()) {
            wrapText(storeProfile.address, width).forEach { line ->
                add(PrintOp.TextLine(line, align = Align.CENTER))
            }
        }
        if (storeProfile.phone.isNotBlank()) {
            wrapText("Telp/WA: ${storeProfile.phone}", width).forEach { line ->
                add(PrintOp.TextLine(line, align = Align.CENTER))
            }
        }
    }

    private fun buildReceiptOps(
        order: OrderDetail,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth,
        printStoreHeader: Boolean,
        zoneId: ZoneId
    ): List<PrintOp> {
        val w = paperWidth.charsPerLine
        val ops = mutableListOf<PrintOp>()

        if (printStoreHeader) {
            ops.addStoreHeader(storeProfile, w)
            ops += PrintOp.TextLine(doubleDivider(w))
        }

        val docTitle = if (order.orderKind == OrderKind.PRE_ORDER) {
            "PESANAN KATERING"
        } else {
            "NOTA TAGIHAN"
        }
        ops += PrintOp.TextLine(docTitle, align = Align.CENTER, bold = true)
        if (order.fulfillmentStatus == FulfillmentStatus.CANCELLED) {
            ops += PrintOp.TextLine("[DIBATALKAN]", align = Align.CENTER, bold = true)
        }
        ops += PrintOp.TextLine(divider(w))

        // Order Metadata
        ops += PrintOp.TextLine(twoColumnLine("No", order.orderNumber, w), bold = true)
        val channelLabel = order.channelName.ifBlank { order.channelCode.ifBlank { "-" } }
        ops += PrintOp.TextLine(twoColumnLine("Asal", channelLabel, w))
        if (order.externalOrderRef.isNotBlank()) {
            ops += PrintOp.TextLine(twoColumnLine("No.Apl", order.externalOrderRef, w))
        }
        ops += PrintOp.TextLine(
            twoColumnLine("Tgl", Formatters.formatDateTime(order.orderDateMillis, zoneId), w)
        )
        if (order.orderKind == OrderKind.PRE_ORDER && order.scheduledDueMillis != null) {
            ops += PrintOp.TextLine(
                twoColumnLine(
                    "Kirim",
                    Formatters.formatDateTime(order.scheduledDueMillis, zoneId),
                    w
                ),
                bold = true
            )
        }

        // Customer Block
        if (order.customerName.isNotBlank() ||
            order.customerPhone.isNotBlank() ||
            order.deliveryAddress.isNotBlank()
        ) {
            ops += PrintOp.TextLine(divider(w))
            if (order.customerName.isNotBlank()) {
                wrapText("Nama: ${order.customerName}", w).forEach {
                    ops += PrintOp.TextLine(it, bold = true)
                }
            }
            if (order.customerPhone.isNotBlank()) {
                wrapText("WA  : ${order.customerPhone}", w).forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
            if (order.deliveryAddress.isNotBlank()) {
                wrapText("Alamat: ${order.deliveryAddress}", w).forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
        }

        ops += PrintOp.TextLine(divider(w))

        // Line Items
        order.items.forEach { item ->
            val nameTitle = if (item.isPackageSnapshot) {
                "${item.menuNameSnapshot} [Paket]"
            } else {
                item.menuNameSnapshot
            }
            wrapText(nameTitle, w).forEach {
                ops += PrintOp.TextLine(it, bold = true)
            }
            val qtyPrice = "${item.quantity} x ${Formatters.formatRupiah(item.unitPrice)}"
            val lineTotal = Formatters.formatRupiah(item.lineSubtotal)
            twoColumnLines(qtyPrice, lineTotal, w).forEach {
                ops += PrintOp.TextLine(it)
            }
            if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                val bullets = InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot)
                if (bullets.isNotEmpty()) {
                    ops += PrintOp.TextLine("  Isi paket:")
                    bullets.forEach { bullet ->
                        wrapText(bullet, w, indent = "  - ").forEach {
                            ops += PrintOp.TextLine(it)
                        }
                    }
                }
            }
            item.selectedAddons.forEach { addon ->
                wrapText(InvoiceTextUtils.formatAddonLine(addon), w, indent = "  ").forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
            if (item.notes.isNotBlank()) {
                wrapText("Cat: ${item.notes}", w, indent = "  ").forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
        }

        ops += PrintOp.TextLine(divider(w))

        // Totals
        ops += PrintOp.TextLine(
            twoColumnLine("TOTAL JUALAN", Formatters.formatRupiah(order.grossSubtotal), w)
        )
        if (order.discountAmount > 0L) {
            ops += PrintOp.TextLine(
                twoColumnLine("POTONGAN", "-${Formatters.formatRupiah(order.discountAmount)}", w)
            )
        }
        if (order.deliveryFee > 0L) {
            ops += PrintOp.TextLine(
                twoColumnLine("ONGKIR", Formatters.formatRupiah(order.deliveryFee), w)
            )
        }
        ops += PrintOp.TextLine(doubleDivider(w))
        ops += PrintOp.TextLine(
            twoColumnLine("TOTAL BAYAR", Formatters.formatRupiah(order.totalCustomerBill), w),
            bold = true
        )

        // Payment History
        val sortedPayments = order.payments.sortedBy { it.paidAt }
        if (sortedPayments.isNotEmpty() || order.paidAmount > 0L) {
            ops += PrintOp.TextLine(divider(w))
            if (sortedPayments.isNotEmpty()) {
                sortedPayments.forEachIndexed { idx, payment ->
                    val label = InvoiceTextUtils.buildPaymentLabel(
                        index = idx,
                        totalCount = sortedPayments.size,
                        order = order,
                        payment = payment
                    )
                    twoColumnLines(label, Formatters.formatRupiah(payment.amount), w).forEach {
                        ops += PrintOp.TextLine(it)
                    }
                    val meta = "${Formatters.formatDate(payment.paidAt, zoneId)} | ${payment.paymentMethod}"
                    wrapText(meta, w, indent = "  ").forEach {
                        ops += PrintOp.TextLine(it)
                    }
                    if (payment.notes.isNotBlank()) {
                        wrapText(payment.notes, w, indent = "  ").forEach {
                            ops += PrintOp.TextLine(it)
                        }
                    }
                }
            } else {
                ops += PrintOp.TextLine(
                    twoColumnLine("DIBAYAR", Formatters.formatRupiah(order.paidAmount), w)
                )
            }
        }

        // Balance / Paid Status Box
        ops += PrintOp.TextLine(divider(w))
        val isPaid = order.remainingBalance == 0L && order.paymentStatus == PaymentStatus.PAID
        if (isPaid) {
            ops += PrintOp.TextLine("SUDAH LUNAS", align = Align.CENTER, bold = true)
        } else {
            ops += PrintOp.TextLine(
                twoColumnLine(
                    "SISA BAYAR",
                    Formatters.formatRupiah(order.remainingBalance),
                    w
                ),
                bold = true
            )
            ops += PrintOp.TextLine(
                "Status: ${order.paymentStatus.label}",
                align = Align.CENTER
            )
        }

        if (order.notes.isNotBlank()) {
            ops += PrintOp.TextLine(divider(w))
            wrapText("Catatan: ${order.notes}", w).forEach {
                ops += PrintOp.TextLine(it)
            }
        }

        if (storeProfile.bankPaymentInfo.isNotBlank() && !isPaid) {
            ops += PrintOp.TextLine(divider(w))
            ops += PrintOp.TextLine("Cara Bayar (Transfer):", bold = true)
            wrapText(storeProfile.bankPaymentInfo, w).forEach {
                ops += PrintOp.TextLine(it)
            }
        }

        ops += PrintOp.TextLine(doubleDivider(w))
        val footer = storeProfile.receiptFooterNote.ifBlank { "Terima kasih atas pesanan Anda!" }
        wrapText(footer, w).forEach { line ->
            ops += PrintOp.TextLine(line, align = Align.CENTER)
        }
        ops += PrintOp.TextLine(
            "Dicetak oleh ManaYam",
            align = Align.CENTER
        )
        return ops
    }

    private fun buildKitchenTicketOps(
        order: OrderDetail,
        paperWidth: PaperWidth,
        zoneId: ZoneId
    ): List<PrintOp> {
        val w = paperWidth.charsPerLine
        val ops = mutableListOf<PrintOp>()

        val title = if (order.orderKind == OrderKind.PRE_ORDER) {
            "DAFTAR MASAK DAPUR (KATERING)"
        } else {
            "DAFTAR MASAK DAPUR"
        }
        ops += PrintOp.TextLine(title, align = Align.CENTER, bold = true, doubleHeight = true)
        ops += PrintOp.TextLine(doubleDivider(w))
        ops += PrintOp.TextLine(twoColumnLine("No", order.orderNumber, w), bold = true)
        val channelLabel = order.channelName.ifBlank { order.channelCode.ifBlank { "-" } }
        ops += PrintOp.TextLine(twoColumnLine("Asal", channelLabel, w))
        if (order.orderKind == OrderKind.PRE_ORDER && order.scheduledDueMillis != null) {
            ops += PrintOp.TextLine(
                twoColumnLine(
                    "JADWAL",
                    Formatters.formatDateTime(order.scheduledDueMillis, zoneId),
                    w
                ),
                bold = true
            )
        } else {
            ops += PrintOp.TextLine(
                twoColumnLine("Jam", Formatters.formatTime(order.orderDateMillis, zoneId), w)
            )
        }
        if (order.customerName.isNotBlank()) {
            wrapText("Nama: ${order.customerName}", w).forEach {
                ops += PrintOp.TextLine(it, bold = true)
            }
        }
        if (order.fulfillmentStatus == FulfillmentStatus.CANCELLED) {
            ops += PrintOp.TextLine("*** DIBATALKAN ***", align = Align.CENTER, bold = true)
        }
        ops += PrintOp.TextLine(doubleDivider(w))

        var totalPortions = 0
        order.items.forEach { item ->
            totalPortions += item.quantity
            val pkgTag = if (item.isPackageSnapshot) " [Paket]" else ""
            wrapText("${item.quantity}x ${item.menuNameSnapshot}$pkgTag", w).forEach {
                ops += PrintOp.TextLine(it, bold = true)
            }
            if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                val bullets = InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot)
                if (bullets.isNotEmpty()) {
                    ops += PrintOp.TextLine("  Isi paket:")
                    bullets.forEach { bullet ->
                        wrapText(bullet, w, indent = "  - ").forEach {
                            ops += PrintOp.TextLine(it)
                        }
                    }
                }
            }
            item.selectedAddons.forEach { addon ->
                wrapText(InvoiceTextUtils.formatAddonLabelNoPrice(addon), w, indent = "  ").forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
            if (item.notes.isNotBlank()) {
                wrapText("* ${item.notes}", w, indent = "  ").forEach {
                    ops += PrintOp.TextLine(it, bold = true)
                }
            }
            ops += PrintOp.TextLine(divider(w))
        }

        ops += PrintOp.TextLine(twoColumnLine("Total Porsi", "$totalPortions", w), bold = true)
        if (order.notes.isNotBlank()) {
            ops += PrintOp.TextLine(divider(w))
            ops += PrintOp.TextLine("CATATAN PESANAN:", bold = true)
            wrapText(order.notes, w).forEach {
                ops += PrintOp.TextLine(it)
            }
        }
        ops += PrintOp.TextLine(doubleDivider(w))
        return ops
    }

    private fun buildDailySummaryOps(
        report: FinancialReportSummary,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth,
        printStoreHeader: Boolean,
        zoneId: ZoneId
    ): List<PrintOp> {
        val w = paperWidth.charsPerLine
        val ops = mutableListOf<PrintOp>()

        if (printStoreHeader) {
            ops.addStoreHeader(storeProfile, w)
            ops += PrintOp.TextLine(doubleDivider(w))
        }
        ops += PrintOp.TextLine("RINGKASAN HARI INI", align = Align.CENTER, bold = true)
        val periodStr = "${Formatters.formatDate(report.startMillis, zoneId)} - " +
            Formatters.formatDate(report.endMillis, zoneId)
        wrapText(periodStr, w).forEach { line ->
            ops += PrintOp.TextLine(line, align = Align.CENTER)
        }
        ops += PrintOp.TextLine(divider(w))

        ops += PrintOp.TextLine("HITUNGAN UNTUNG (SELESAI)", bold = true)
        ops += PrintOp.TextLine(
            twoColumnLine("Pesanan Selesai", "${report.completedOrderCount}", w)
        )
        if (report.cancelledOrderCount > 0) {
            ops += PrintOp.TextLine(
                twoColumnLine("Dibatalkan", "${report.cancelledOrderCount}", w)
            )
        }
        ops += PrintOp.TextLine(
            twoColumnLine("TOTAL JUALAN", Formatters.formatRupiah(report.grossSales), w)
        )
        if (report.totalDiscounts > 0L) {
            ops += PrintOp.TextLine(
                twoColumnLine("POTONGAN", "-${Formatters.formatRupiah(report.totalDiscounts)}", w)
            )
        }
        if (report.totalDeliveryFees > 0L) {
            ops += PrintOp.TextLine(
                twoColumnLine("ONGKIR", Formatters.formatRupiah(report.totalDeliveryFees), w)
            )
        }
        if (report.totalPlatformFees > 0L) {
            twoColumnLines(
                "POTONGAN APLIKASI",
                "-${Formatters.formatRupiah(report.totalPlatformFees)}",
                w
            ).forEach { ops += PrintOp.TextLine(it) }
        }
        twoColumnLines(
            "UANG BERSIH MASUK",
            Formatters.formatRupiah(report.netRevenue),
            w
        ).forEach { ops += PrintOp.TextLine(it, bold = true) }
        ops += PrintOp.TextLine(
            twoColumnLine("MODAL BAHAN", "-${Formatters.formatRupiah(report.totalEstimatedHpp)}", w)
        )
        ops += PrintOp.TextLine(
            twoColumnLine("UNTUNG KOTOR", Formatters.formatRupiah(report.grossProfit), w),
            bold = true
        )
        twoColumnLines(
            "BELANJA & BIAYA",
            "-${Formatters.formatRupiah(report.totalExpenses)}",
            w
        ).forEach { ops += PrintOp.TextLine(it) }
        ops += PrintOp.TextLine(doubleDivider(w))
        ops += PrintOp.TextLine(
            twoColumnLine("UNTUNG BERSIH", Formatters.formatRupiah(report.netProfit), w),
            bold = true
        )

        // Separated Active Pre-Order List
        if (report.activePreOrderCount > 0 || report.activePreOrderTotalValue > 0L) {
            ops += PrintOp.TextLine(divider(w))
            ops += PrintOp.TextLine("PESANAN NANTI (BELUM SELESAI)", bold = true)
            ops += PrintOp.TextLine(
                twoColumnLine("Jumlah Pesanan", "${report.activePreOrderCount}", w)
            )
            ops += PrintOp.TextLine(
                twoColumnLine("Total Harga", Formatters.formatRupiah(report.activePreOrderTotalValue), w)
            )
            ops += PrintOp.TextLine(
                twoColumnLine(
                    "DIBAYAR (DP)",
                    Formatters.formatRupiah(report.activePreOrderDpReceived),
                    w
                )
            )
            ops += PrintOp.TextLine(
                twoColumnLine(
                    "SISA BAYAR",
                    Formatters.formatRupiah(report.activePreOrderRemainingReceivable),
                    w
                ),
                bold = true
            )
        }

        if (report.channelBreakdown.isNotEmpty()) {
            ops += PrintOp.TextLine(divider(w))
            ops += PrintOp.TextLine("PER ASAL PESANAN", bold = true)
            report.channelBreakdown.forEach { ch ->
                val left = "${ch.channelName} (${ch.completedOrderCount})"
                twoColumnLines(left, Formatters.formatRupiah(ch.netRevenue), w).forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
        }

        if (report.topMenus.isNotEmpty()) {
            ops += PrintOp.TextLine(divider(w))
            ops += PrintOp.TextLine("MENU PALING LAKU", bold = true)
            report.topMenus.take(5).forEachIndexed { idx, menu ->
                val left = "${idx + 1}. ${menu.menuName} (${menu.quantitySold}x)"
                twoColumnLines(left, Formatters.formatRupiah(menu.grossSalesAmount), w).forEach {
                    ops += PrintOp.TextLine(it)
                }
            }
        }

        ops += PrintOp.TextLine(doubleDivider(w))
        ops += PrintOp.TextLine("Dicetak oleh ManaYam", align = Align.CENTER)
        return ops
    }

    private fun buildTestPageOps(
        storeProfile: StoreProfile,
        paperWidth: PaperWidth,
        zoneId: ZoneId
    ): List<PrintOp> {
        val w = paperWidth.charsPerLine
        val ops = mutableListOf<PrintOp>()
        ops.addStoreHeader(storeProfile, w)
        ops += PrintOp.TextLine(doubleDivider(w))
        ops += PrintOp.TextLine("TES ALAT CETAK", align = Align.CENTER, bold = true)
        ops += PrintOp.TextLine(
            twoColumnLine("Ukuran", paperWidth.label, w)
        )
        ops += PrintOp.TextLine(
            twoColumnLine("Waktu", Formatters.formatDateTime(System.currentTimeMillis(), zoneId), w)
        )
        ops += PrintOp.TextLine(divider(w))
        ops += PrintOp.TextLine("Kiri", align = Align.LEFT)
        ops += PrintOp.TextLine("Tengah", align = Align.CENTER)
        ops += PrintOp.TextLine("Kanan", align = Align.RIGHT)
        ops += PrintOp.TextLine("Teks Tebal OK", bold = true)
        ops += PrintOp.TextLine(twoColumnLine("Kolom Kiri", Formatters.formatRupiah(125_000L), w))
        ops += PrintOp.TextLine(divider(w))
        val ruler = buildString {
            for (i in 1..w) append(i % 10)
        }
        ops += PrintOp.TextLine(ruler)
        ops += PrintOp.TextLine(doubleDivider(w))
        ops += PrintOp.TextLine("Alat cetak siap dipakai!", align = Align.CENTER, bold = true)
        return ops
    }

    // ========================================================================
    // Renderers (Plain Text Preview & ESC/POS Bytes)
    // ========================================================================

    private fun renderPreview(ops: List<PrintOp>, width: Int): String {
        val lines = mutableListOf<String>()
        for (op in ops) {
            when (op) {
                is PrintOp.TextLine -> {
                    val clean = sanitizeSingleLine(op.text).take(width)
                    val formatted = when (op.align) {
                        Align.LEFT -> clean
                        Align.CENTER -> centerText(clean, width)
                        Align.RIGHT -> clean.padStart(width)
                    }
                    lines += formatted
                }
                is PrintOp.Blank -> repeat(op.count) { lines += "" }
                is PrintOp.Feed -> Unit
                PrintOp.Cut -> Unit
            }
        }
        return lines.joinToString("\n")
    }

    private fun renderEscPosBytes(ops: List<PrintOp>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(CMD_INIT)

        var currentAlign = Align.LEFT
        var currentBold = false
        var currentDoubleHeight = false

        for (op in ops) {
            when (op) {
                is PrintOp.TextLine -> {
                    if (op.align != currentAlign) {
                        out.write(
                            when (op.align) {
                                Align.LEFT -> CMD_ALIGN_LEFT
                                Align.CENTER -> CMD_ALIGN_CENTER
                                Align.RIGHT -> CMD_ALIGN_RIGHT
                            }
                        )
                        currentAlign = op.align
                    }
                    if (op.bold != currentBold) {
                        out.write(if (op.bold) CMD_BOLD_ON else CMD_BOLD_OFF)
                        currentBold = op.bold
                    }
                    if (op.doubleHeight != currentDoubleHeight) {
                        out.write(if (op.doubleHeight) CMD_SIZE_DOUBLE_HEIGHT else CMD_SIZE_NORMAL)
                        currentDoubleHeight = op.doubleHeight
                    }
                    val bytes = sanitizeSingleLine(op.text).toByteArray(StandardCharsets.US_ASCII)
                    out.write(bytes)
                    out.write(LF.toInt())
                }
                is PrintOp.Blank -> {
                    repeat(op.count.coerceAtLeast(1)) { out.write(LF.toInt()) }
                }
                is PrintOp.Feed -> {
                    val n = op.lines.coerceIn(0, 255)
                    if (currentDoubleHeight) {
                        out.write(CMD_SIZE_NORMAL)
                        currentDoubleHeight = false
                    }
                    if (currentBold) {
                        out.write(CMD_BOLD_OFF)
                        currentBold = false
                    }
                    out.write(byteArrayOf(0x1B, 0x64, n.toByte())) // ESC d n
                }
                PrintOp.Cut -> {
                    out.write(CMD_CUT_PARTIAL)
                }
            }
        }

        if (currentDoubleHeight) out.write(CMD_SIZE_NORMAL)
        if (currentBold) out.write(CMD_BOLD_OFF)
        if (currentAlign != Align.LEFT) out.write(CMD_ALIGN_LEFT)
        return out.toByteArray()
    }
}
