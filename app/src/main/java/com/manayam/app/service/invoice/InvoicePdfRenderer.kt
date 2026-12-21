package com.manayam.app.service.invoice

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Multi-page safe native Android [PdfDocument] renderer (A4 595 x 842 pt) for formal
 * Order / PO Catering Invoices and Financial Reports.
 */
class InvoicePdfRenderer(private val context: Context) {

    suspend fun generateOrderInvoicePdf(
        order: OrderDetail,
        storeProfile: StoreProfile
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "invoices").apply {
            if (!exists()) mkdirs()
        }
        val safeOrderNo = InvoiceTextUtils.sanitizeFileNameSegment(order.orderNumber, "invoice")
        val file = File(dir, "invoice_${safeOrderNo}.pdf")

        val document = PdfDocument()
        try {
            val cursor = PdfPageCursor(document, "Nota ${order.orderNumber}")
            cursor.startFirstPage()
            renderOrderInvoice(cursor, order, storeProfile)
            cursor.finishCurrentPage()

            FileOutputStream(file).use { out ->
                document.writeTo(out)
                out.flush()
            }
        } finally {
            document.close()
        }
        file
    }

    suspend fun generateFinancialReportPdf(
        report: FinancialReportSummary,
        storeProfile: StoreProfile
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exports").apply {
            if (!exists()) mkdirs()
        }
        val from = InvoiceTextUtils.formatDateForFile(report.startMillis)
        val to = InvoiceTextUtils.formatDateForFile(report.endMillis)
        val file = File(dir, "laporan_keuangan_manayam_${from}_${to}.pdf")

        val document = PdfDocument()
        try {
            val cursor = PdfPageCursor(document, "Laporan Uang $from-$to")
            cursor.startFirstPage()
            renderFinancialReport(cursor, report, storeProfile)
            cursor.finishCurrentPage()

            FileOutputStream(file).use { out ->
                document.writeTo(out)
                out.flush()
            }
        } finally {
            document.close()
        }
        file
    }

    // ========================================================================
    // Order / PO Catering Invoice PDF
    // ========================================================================

    private fun renderOrderInvoice(
        cursor: PdfPageCursor,
        order: OrderDetail,
        storeProfile: StoreProfile
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Top terracotta accent bar
        fill.color = COLOR_TERRACOTTA
        cursor.canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 10f, fill)

        // Header block: store profile left, Invoice/PO badge right
        val storeName = storeProfile.storeName.ifBlank { "ManaYam" }
        val leftHeaderW = (CONTENT_WIDTH * 0.62f).toInt()
        val storeLayout = buildLayout(storeName, textPaint(22f, COLOR_TERRACOTTA, Typeface.BOLD), leftHeaderW)
        val tagLayout = if (storeProfile.tagline.isNotBlank()) {
            buildLayout(storeProfile.tagline, textPaint(10f, COLOR_TEXT_MUTED, Typeface.NORMAL), leftHeaderW)
        } else {
            null
        }
        val contactText = buildList {
            if (storeProfile.address.isNotBlank()) add(storeProfile.address.trim())
            if (storeProfile.phone.isNotBlank()) add("Telp / WA: ${storeProfile.phone.trim()}")
        }.joinToString("\n")
        val contactLayout = if (contactText.isNotBlank()) {
            buildLayout(contactText, textPaint(9f, COLOR_TEXT_SECONDARY, Typeface.NORMAL), leftHeaderW, lineSpacingAdd = 2f)
        } else {
            null
        }

        var leftY = cursor.y
        drawLayout(cursor.canvas, storeLayout, MARGIN, leftY)
        leftY += storeLayout.height
        if (tagLayout != null) {
            leftY += 2f
            drawLayout(cursor.canvas, tagLayout, MARGIN, leftY)
            leftY += tagLayout.height
        }
        if (contactLayout != null) {
            leftY += 5f
            drawLayout(cursor.canvas, contactLayout, MARGIN, leftY)
            leftY += contactLayout.height
        }

        // Right invoice badge
        val badgeTitle = if (order.orderKind == OrderKind.PRE_ORDER) "PESANAN KATERING" else "NOTA TAGIHAN"
        val badgePaint = textPaint(10f, Color.WHITE, Typeface.BOLD)
        val badgeW = badgePaint.measureText(badgeTitle) + 22f
        val badgeRect = RectF(CONTENT_RIGHT - badgeW, cursor.y, CONTENT_RIGHT, cursor.y + 22f)
        fill.color = COLOR_TERRACOTTA
        cursor.canvas.drawRoundRect(badgeRect, 11f, 11f, fill)
        val bBase = badgeRect.centerY() - (badgePaint.descent() + badgePaint.ascent()) / 2f
        cursor.canvas.drawText(badgeTitle, badgeRect.left + 11f, bBase, badgePaint)

        val orderNoPaint = textPaint(12f, COLOR_TEXT_PRIMARY, Typeface.BOLD).apply {
            textAlign = Paint.Align.RIGHT
        }
        cursor.canvas.drawText(order.orderNumber, CONTENT_RIGHT, badgeRect.bottom + 18f, orderNoPaint)
        val kindPaint = textPaint(8.5f, COLOR_TEXT_MUTED, Typeface.NORMAL).apply {
            textAlign = Paint.Align.RIGHT
        }
        cursor.canvas.drawText(order.orderKind.label, CONTENT_RIGHT, badgeRect.bottom + 30f, kindPaint)

        cursor.y = maxOf(leftY, badgeRect.bottom + 38f) + 12f
        drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_TERRACOTTA, 1.5f)
        cursor.y += 14f

        // Cancelled banner
        if (order.fulfillmentStatus == FulfillmentStatus.CANCELLED) {
            cursor.ensureSpace(34f)
            val rect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + 26f)
            fill.color = COLOR_LOSS_BG
            cursor.canvas.drawRoundRect(rect, 6f, 6f, fill)
            stroke.color = COLOR_LOSS_RED
            stroke.strokeWidth = 1f
            cursor.canvas.drawRoundRect(rect, 6f, 6f, stroke)
            val p = textPaint(10f, COLOR_LOSS_RED, Typeface.BOLD).apply {
                textAlign = Paint.Align.CENTER
            }
            cursor.canvas.drawText(
                "PESANAN DIBATALKAN",
                rect.centerX(),
                rect.centerY() - (p.descent() + p.ascent()) / 2f,
                p
            )
            cursor.y += 36f
        }

        // Two-column metadata & customer block
        val halfW = (CONTENT_WIDTH - 16f) / 2f
        val leftInfo = buildString {
            appendLine("Tanggal Pesan: ${Formatters.formatDateTime(order.orderDateMillis)}")
            val ch = order.channelName.ifBlank { order.channelCode.ifBlank { "-" } }
            appendLine("Asal Pesanan: $ch")
            if (order.externalOrderRef.isNotBlank()) {
                appendLine("No. Pesanan Aplikasi: ${order.externalOrderRef}")
            }
            appendLine("Status Pesanan: ${order.fulfillmentStatus.label}")
            append("Status Bayar: ${order.paymentStatus.label}")
        }
        val rightInfo = buildString {
            if (order.customerName.isNotBlank()) appendLine("Pelanggan: ${order.customerName}")
            if (order.customerPhone.isNotBlank()) appendLine("No. WA / Telp: ${order.customerPhone}")
            if (order.deliveryAddress.isNotBlank()) appendLine("Alamat: ${order.deliveryAddress}")
        }.trim()

        val leftLayout = buildLayout(leftInfo, textPaint(9f, COLOR_TEXT_PRIMARY, Typeface.NORMAL), (halfW - 16f).toInt(), lineSpacingAdd = 3f)
        val rightLayout = if (rightInfo.isNotEmpty()) {
            buildLayout(rightInfo, textPaint(9f, COLOR_TEXT_PRIMARY, Typeface.NORMAL), (halfW - 16f).toInt(), lineSpacingAdd = 3f)
        } else {
            null
        }
        val scheduleText = if (order.orderKind == OrderKind.PRE_ORDER && order.scheduledDueMillis != null) {
            "Jadwal Kirim / Ambil: ${Formatters.formatDateTime(order.scheduledDueMillis)}"
        } else {
            null
        }
        val boxInnerH = maxOf(leftLayout.height, rightLayout?.height ?: 0) + 28f
        val totalInfoH = boxInnerH + if (scheduleText != null) 30f else 0f
        cursor.ensureSpace(totalInfoH + 10f)

        val infoRect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + boxInnerH)
        fill.color = COLOR_WARM_BG
        cursor.canvas.drawRoundRect(infoRect, 8f, 8f, fill)
        stroke.color = COLOR_BORDER_SOFT
        stroke.strokeWidth = 0.8f
        cursor.canvas.drawRoundRect(infoRect, 8f, 8f, stroke)

        val secTitlePaint = textPaint(8f, COLOR_TERRACOTTA, Typeface.BOLD)
        cursor.canvas.drawText("INFO PESANAN", MARGIN + 10f, cursor.y + 14f, secTitlePaint)
        drawLayout(cursor.canvas, leftLayout, MARGIN + 10f, cursor.y + 20f)
        if (rightLayout != null) {
            val rx = MARGIN + halfW + 16f
            cursor.canvas.drawText("DATA PELANGGAN", rx + 4f, cursor.y + 14f, secTitlePaint)
            drawLayout(cursor.canvas, rightLayout, rx + 4f, cursor.y + 20f)
        }
        cursor.y += boxInnerH + 8f

        if (scheduleText != null) {
            val schedRect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + 24f)
            fill.color = COLOR_WARNING_BG
            cursor.canvas.drawRoundRect(schedRect, 6f, 6f, fill)
            val sp = textPaint(9.5f, COLOR_WARNING_DARK, Typeface.BOLD)
            cursor.canvas.drawText(
                scheduleText,
                MARGIN + 10f,
                schedRect.centerY() - (sp.descent() + sp.ascent()) / 2f,
                sp
            )
            cursor.y += 32f
        } else {
            cursor.y += 6f
        }

        // Item table columns
        val colItemW = CONTENT_WIDTH * 0.50f
        val colQtyX = MARGIN + colItemW
        val colQtyW = CONTENT_WIDTH * 0.09f
        val colPriceX = colQtyX + colQtyW
        val colPriceW = CONTENT_WIDTH * 0.19f
        val colSubX = colPriceX + colPriceW
        val colSubW = CONTENT_WIDTH - colItemW - colQtyW - colPriceW

        fun drawItemsHeader() {
            val rect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + 22f)
            fill.color = COLOR_SURFACE_VARIANT
            cursor.canvas.drawRect(rect, fill)
            val hp = textPaint(8.5f, COLOR_TEXT_SECONDARY, Typeface.BOLD)
            val baseY = rect.centerY() - (hp.descent() + hp.ascent()) / 2f
            cursor.canvas.drawText("MENU / PAKET", MARGIN + 8f, baseY, hp)
            hp.textAlign = Paint.Align.CENTER
            cursor.canvas.drawText("JML", colQtyX + colQtyW / 2f, baseY, hp)
            hp.textAlign = Paint.Align.RIGHT
            cursor.canvas.drawText("HARGA SATUAN", colPriceX + colPriceW - 6f, baseY, hp)
            cursor.canvas.drawText("JUMLAH", colSubX + colSubW - 8f, baseY, hp)
            cursor.y += 24f
        }

        cursor.ensureSpace(50f)
        drawItemsHeader()

        order.items.forEach { item ->
            val nameText = if (item.isPackageSnapshot) "${item.menuNameSnapshot} [Paket]" else item.menuNameSnapshot
            val nameLayout = buildLayout(nameText, textPaint(9.5f, COLOR_TEXT_PRIMARY, Typeface.BOLD), (colItemW - 16f).toInt())
            val bulletHeader = if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                if (InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot).isNotEmpty()) {
                    buildLayout("Isi di Dalam Paket:", textPaint(8f, COLOR_TEXT_SECONDARY, Typeface.BOLD), (colItemW - 22f).toInt())
                } else {
                    null
                }
            } else {
                null
            }
            val bullets = if (bulletHeader != null) {
                InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot).map { b ->
                    buildLayout("• $b", textPaint(8f, COLOR_TEXT_MUTED, Typeface.NORMAL), (colItemW - 26f).toInt(), lineSpacingAdd = 1.5f)
                }
            } else {
                emptyList()
            }
            val addons = item.selectedAddons.map { a ->
                buildLayout(InvoiceTextUtils.formatAddonLine(a), textPaint(8f, COLOR_TERRACOTTA_DARK, Typeface.NORMAL), (colItemW - 26f).toInt())
            }
            val noteLayout = if (item.notes.isNotBlank()) {
                buildLayout("Catatan: ${item.notes}", textPaint(8f, COLOR_TEXT_MUTED, Typeface.ITALIC), (colItemW - 26f).toInt())
            } else {
                null
            }

            var blockH = nameLayout.height.toFloat()
            if (bulletHeader != null && bullets.isNotEmpty()) blockH += 3f + bulletHeader.height + 2f + bullets.sumOf { it.height + 2 }.toFloat()
            if (addons.isNotEmpty()) blockH += 2f + addons.sumOf { it.height + 1 }.toFloat()
            if (noteLayout != null) blockH += 2f + noteLayout.height
            val rowH = maxOf(blockH, 16f) + 12f

            cursor.ensureSpace(rowH) {
                drawItemsHeader()
            }

            val topY = cursor.y + 5f
            drawLayout(cursor.canvas, nameLayout, MARGIN + 8f, topY)
            var subY = topY + nameLayout.height
            if (bulletHeader != null && bullets.isNotEmpty()) {
                subY += 3f
                drawLayout(cursor.canvas, bulletHeader, MARGIN + 12f, subY)
                subY += bulletHeader.height + 2f
                bullets.forEach { b ->
                    drawLayout(cursor.canvas, b, MARGIN + 16f, subY)
                    subY += b.height + 2f
                }
            }
            if (addons.isNotEmpty()) {
                subY += 2f
                addons.forEach { a ->
                    drawLayout(cursor.canvas, a, MARGIN + 16f, subY)
                    subY += a.height + 1f
                }
            }
            if (noteLayout != null) {
                subY += 2f
                drawLayout(cursor.canvas, noteLayout, MARGIN + 16f, subY)
            }

            val numY = topY + 9.5f
            cursor.canvas.drawText(
                "${item.quantity}",
                colQtyX + colQtyW / 2f,
                numY,
                textPaint(9f, COLOR_TEXT_PRIMARY, Typeface.BOLD).apply { textAlign = Paint.Align.CENTER }
            )
            cursor.canvas.drawText(
                Formatters.formatRupiah(item.unitPrice),
                colPriceX + colPriceW - 6f,
                numY,
                textPaint(8.5f, COLOR_TEXT_MUTED, Typeface.NORMAL).apply { textAlign = Paint.Align.RIGHT }
            )
            cursor.canvas.drawText(
                Formatters.formatRupiah(item.lineSubtotal),
                colSubX + colSubW - 8f,
                numY,
                textPaint(9f, COLOR_TEXT_PRIMARY, Typeface.BOLD).apply { textAlign = Paint.Align.RIGHT }
            )

            cursor.y += rowH
            drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_DIVIDER_LIGHT, 0.7f)
        }

        // Totals block
        cursor.y += 10f
        val totalsH = 68f + (if (order.discountAmount > 0L) 16f else 0f) + (if (order.deliveryFee > 0L) 16f else 0f)
        cursor.ensureSpace(totalsH)
        val tLeft = MARGIN + CONTENT_WIDTH * 0.50f
        drawKeyValueRow(cursor, tLeft, CONTENT_RIGHT - 8f, "Total Jualan", Formatters.formatRupiah(order.grossSubtotal))
        if (order.discountAmount > 0L) {
            drawKeyValueRow(cursor, tLeft, CONTENT_RIGHT - 8f, "Potongan Harga", "-${Formatters.formatRupiah(order.discountAmount)}", COLOR_LOSS_RED)
        }
        if (order.deliveryFee > 0L) {
            drawKeyValueRow(cursor, tLeft, CONTENT_RIGHT - 8f, "Ongkos Kirim", Formatters.formatRupiah(order.deliveryFee))
        }
        drawHorizontalRule(cursor.canvas, tLeft, CONTENT_RIGHT, cursor.y + 2f, COLOR_TEXT_PRIMARY, 1.2f)
        cursor.y += 8f
        drawKeyValueRow(
            cursor = cursor,
            leftX = tLeft,
            rightX = CONTENT_RIGHT - 8f,
            label = "TOTAL BAYAR",
            value = Formatters.formatRupiah(order.totalCustomerBill),
            valueColor = COLOR_TERRACOTTA,
            textSize = 12f,
            bold = true
        )
        cursor.y += 10f

        // Payment history table
        val sortedPayments = order.payments.sortedBy { it.paidAt }
        if (sortedPayments.isNotEmpty() || order.paidAmount > 0L) {
            cursor.ensureSpace(48f)
            cursor.canvas.drawText(
                "UANG MASUK (DP / BAYAR)",
                MARGIN,
                cursor.y + 10f,
                textPaint(9f, COLOR_TERRACOTTA, Typeface.BOLD)
            )
            cursor.y += 14f
            if (sortedPayments.isNotEmpty()) {
                sortedPayments.forEachIndexed { idx, payment ->
                    cursor.ensureSpace(22f)
                    val label = InvoiceTextUtils.buildPaymentLabel(idx, sortedPayments.size, order, payment)
                    val detail = "$label  •  ${Formatters.formatDate(payment.paidAt)}  •  ${payment.paymentMethod}" +
                        if (payment.notes.isNotBlank()) " (${payment.notes})" else ""
                    val layout = buildLayout(detail, textPaint(8.5f, COLOR_TEXT_SECONDARY, Typeface.NORMAL), (CONTENT_WIDTH * 0.72f).toInt())
                    drawLayout(cursor.canvas, layout, MARGIN + 6f, cursor.y + 3f)
                    cursor.canvas.drawText(
                        Formatters.formatRupiah(payment.amount),
                        CONTENT_RIGHT - 8f,
                        cursor.y + 11f,
                        textPaint(9f, COLOR_PROFIT_GREEN, Typeface.BOLD).apply { textAlign = Paint.Align.RIGHT }
                    )
                    cursor.y += maxOf(layout.height.toFloat(), 12f) + 6f
                    drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_DIVIDER_LIGHT, 0.5f)
                }
            } else {
                drawKeyValueRow(
                    cursor,
                    MARGIN + 6f,
                    CONTENT_RIGHT - 8f,
                    "Uang Masuk (DP / Bayar)",
                    Formatters.formatRupiah(order.paidAmount),
                    COLOR_PROFIT_GREEN
                )
            }
            cursor.y += 10f
        }

        // Prominent LUNAS / SISA TAGIHAN callout
        val isPaid = order.remainingBalance == 0L && order.paymentStatus == PaymentStatus.PAID
        cursor.ensureSpace(58f)
        val statusRect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + 46f)
        fill.color = if (isPaid) COLOR_PROFIT_BG else COLOR_WARNING_BG
        cursor.canvas.drawRoundRect(statusRect, 8f, 8f, fill)
        stroke.color = if (isPaid) COLOR_PROFIT_GREEN else COLOR_WARNING_AMBER
        stroke.strokeWidth = 1.2f
        cursor.canvas.drawRoundRect(statusRect, 8f, 8f, stroke)
        if (isPaid) {
            cursor.canvas.drawText(
                "STATUS BAYAR",
                MARGIN + 14f,
                cursor.y + 17f,
                textPaint(8f, COLOR_PROFIT_GREEN, Typeface.BOLD)
            )
            cursor.canvas.drawText(
                "SUDAH LUNAS",
                MARGIN + 14f,
                cursor.y + 35f,
                textPaint(16f, COLOR_PROFIT_GREEN, Typeface.BOLD)
            )
            cursor.canvas.drawText(
                "Sudah dibayar semua, terima kasih",
                CONTENT_RIGHT - 14f,
                cursor.y + 28f,
                textPaint(9f, COLOR_TEXT_SECONDARY, Typeface.NORMAL).apply { textAlign = Paint.Align.RIGHT }
            )
        } else {
            cursor.canvas.drawText(
                "SISA YANG HARUS DIBAYAR (${order.paymentStatus.label})",
                MARGIN + 14f,
                cursor.y + 17f,
                textPaint(8f, COLOR_WARNING_DARK, Typeface.BOLD)
            )
            cursor.canvas.drawText(
                Formatters.formatRupiah(order.remainingBalance),
                MARGIN + 14f,
                cursor.y + 37f,
                textPaint(16f, COLOR_TERRACOTTA_DARK, Typeface.BOLD)
            )
        }
        cursor.y += 58f

        // Order notes
        if (order.notes.isNotBlank()) {
            val nLayout = buildLayout(order.notes, textPaint(9f, COLOR_TEXT_MUTED, Typeface.NORMAL), CONTENT_WIDTH.toInt(), lineSpacingAdd = 2f)
            cursor.ensureSpace(nLayout.height + 24f)
            cursor.canvas.drawText("CATATAN PESANAN", MARGIN, cursor.y + 9f, textPaint(8.5f, COLOR_TEXT_SECONDARY, Typeface.BOLD))
            cursor.y += 14f
            drawLayout(cursor.canvas, nLayout, MARGIN, cursor.y)
            cursor.y += nLayout.height + 12f
        }

        // Bank details
        if (storeProfile.bankPaymentInfo.isNotBlank()) {
            val bankLayout = buildLayout(
                storeProfile.bankPaymentInfo.trim(),
                textPaint(9f, COLOR_TEXT_PRIMARY, Typeface.NORMAL),
                (CONTENT_WIDTH - 24f).toInt(),
                lineSpacingAdd = 2.5f
            )
            val bH = bankLayout.height + 30f
            cursor.ensureSpace(bH + 10f)
            val rect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + bH)
            fill.color = if (isPaid) COLOR_WARM_BG else COLOR_INFO_SOFT
            cursor.canvas.drawRoundRect(rect, 8f, 8f, fill)
            stroke.color = COLOR_BORDER_SOFT
            stroke.strokeWidth = 0.8f
            cursor.canvas.drawRoundRect(rect, 8f, 8f, stroke)
            cursor.canvas.drawText(
                if (isPaid) "NOMOR REKENING TOKO:" else "Cara Pembayaran (Transfer):",
                MARGIN + 12f,
                cursor.y + 14f,
                textPaint(8.5f, COLOR_TERRACOTTA, Typeface.BOLD)
            )
            drawLayout(cursor.canvas, bankLayout, MARGIN + 12f, cursor.y + 20f)
            cursor.y += bH + 14f
        }

        // Footer note
        val footerText = storeProfile.receiptFooterNote.ifBlank { "Terima kasih atas pesanan Anda!" }
        val fLayout = buildLayout(footerText, textPaint(9.5f, COLOR_TEXT_SECONDARY, Typeface.BOLD), CONTENT_WIDTH.toInt(), Layout.Alignment.ALIGN_CENTER)
        cursor.ensureSpace(fLayout.height + 24f)
        drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_OUTLINE_VARIANT, 0.8f)
        cursor.y += 10f
        drawLayout(cursor.canvas, fLayout, MARGIN, cursor.y)
        cursor.y += fLayout.height + 6f
    }

    // ========================================================================
    // Financial Report PDF
    // ========================================================================

    private fun renderFinancialReport(
        cursor: PdfPageCursor,
        report: FinancialReportSummary,
        storeProfile: StoreProfile
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Accent bar
        fill.color = COLOR_TERRACOTTA
        cursor.canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 10f, fill)

        // Header
        val storeName = storeProfile.storeName.ifBlank { "ManaYam" }
        cursor.canvas.drawText(
            storeName,
            MARGIN,
            cursor.y + 18f,
            textPaint(20f, COLOR_TERRACOTTA, Typeface.BOLD)
        )
        cursor.canvas.drawText(
            "LAPORAN UANG",
            CONTENT_RIGHT,
            cursor.y + 16f,
            textPaint(13f, COLOR_TEXT_PRIMARY, Typeface.BOLD).apply { textAlign = Paint.Align.RIGHT }
        )
        val periodStr = "${Formatters.formatDate(report.startMillis)} – ${Formatters.formatDate(report.endMillis)}"
        cursor.canvas.drawText(
            "Tanggal: $periodStr",
            CONTENT_RIGHT,
            cursor.y + 30f,
            textPaint(9f, COLOR_TEXT_MUTED, Typeface.NORMAL).apply { textAlign = Paint.Align.RIGHT }
        )
        cursor.canvas.drawText(
            storeProfile.tagline.ifBlank { "Ringkasan Jualan & Untung" },
            MARGIN,
            cursor.y + 32f,
            textPaint(9.5f, COLOR_TEXT_MUTED, Typeface.NORMAL)
        )
        cursor.y += 44f
        drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_TERRACOTTA, 1.5f)
        cursor.y += 14f

        // 4 Summary Cards row
        val gap = 8f
        val kpiW = (CONTENT_WIDTH - gap * 3f) / 4f
        val kpiH = 54f
        val kpis = listOf(
            Triple("Pesanan Selesai", "${report.completedOrderCount}", COLOR_TEXT_PRIMARY),
            Triple("Uang Bersih Masuk", Formatters.formatCompactRupiah(report.netRevenue), COLOR_TERRACOTTA),
            Triple("Belanja & Biaya", Formatters.formatCompactRupiah(report.totalExpenses), COLOR_WARNING_DARK),
            Triple(
                "Untung Bersih",
                Formatters.formatCompactRupiah(report.netProfit),
                if (report.netProfit >= 0L) COLOR_PROFIT_GREEN else COLOR_LOSS_RED
            )
        )
        kpis.forEachIndexed { idx, (label, value, color) ->
            val left = MARGIN + idx * (kpiW + gap)
            val rect = RectF(left, cursor.y, left + kpiW, cursor.y + kpiH)
            fill.color = COLOR_WARM_BG
            cursor.canvas.drawRoundRect(rect, 8f, 8f, fill)
            stroke.color = COLOR_BORDER_SOFT
            stroke.strokeWidth = 0.8f
            cursor.canvas.drawRoundRect(rect, 8f, 8f, stroke)
            cursor.canvas.drawText(label, left + 10f, cursor.y + 18f, textPaint(8f, COLOR_TEXT_MUTED, Typeface.NORMAL))
            cursor.canvas.drawText(value, left + 10f, cursor.y + 38f, textPaint(12.5f, color, Typeface.BOLD))
        }
        cursor.y += kpiH + 18f

        // Section 1: Realized Profit Waterfall
        drawSectionTitle(cursor, "1. HITUNGAN UNTUNG (PESANAN YANG SUDAH SELESAI)")
        val waterfall = listOf(
            Triple("Total Jualan", Formatters.formatRupiah(report.grossSales), COLOR_TEXT_PRIMARY to false),
            Triple("(-) Potongan Harga", "-${Formatters.formatRupiah(report.totalDiscounts)}", COLOR_LOSS_RED to false),
            Triple("(+) Ongkos Kirim", Formatters.formatRupiah(report.totalDeliveryFees), COLOR_TEXT_PRIMARY to false),
            Triple("(-) Potongan Aplikasi", "-${Formatters.formatRupiah(report.totalPlatformFees)}", COLOR_LOSS_RED to false),
            Triple("(=) Uang Bersih Masuk", Formatters.formatRupiah(report.netRevenue), COLOR_TERRACOTTA to true),
            Triple("(-) Modal Bahan", "-${Formatters.formatRupiah(report.totalEstimatedHpp)}", COLOR_LOSS_RED to false),
            Triple("(=) Untung Sebelum Biaya", Formatters.formatRupiah(report.grossProfit), COLOR_TEXT_PRIMARY to true),
            Triple("(-) Semua Belanja & Biaya", "-${Formatters.formatRupiah(report.totalExpenses)}", COLOR_LOSS_RED to false),
            Triple(
                "(=) UNTUNG BERSIH",
                Formatters.formatRupiah(report.netProfit),
                (if (report.netProfit >= 0L) COLOR_PROFIT_GREEN else COLOR_LOSS_RED) to true
            )
        )
        waterfall.forEachIndexed { idx, (label, value, style) ->
            cursor.ensureSpace(20f)
            val (valColor, isBold) = style
            if (isBold) {
                fill.color = if (idx == waterfall.lastIndex) {
                    if (report.netProfit >= 0L) COLOR_PROFIT_BG else COLOR_LOSS_BG
                } else {
                    COLOR_WARM_BG
                }
                cursor.canvas.drawRect(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + 19f, fill)
            }
            drawKeyValueRow(
                cursor = cursor,
                leftX = MARGIN + 8f,
                rightX = CONTENT_RIGHT - 8f,
                label = label,
                value = value,
                valueColor = valColor,
                textSize = if (idx == waterfall.lastIndex) 10f else 9f,
                bold = isBold,
                rowHeight = 19f
            )
            drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_DIVIDER_LIGHT, 0.5f)
        }
        if (report.cancelledOrderCount > 0) {
            cursor.y += 4f
            cursor.canvas.drawText(
                "Catatan: ${report.cancelledOrderCount} pesanan dibatalkan pada tanggal ini (tidak dihitung ke untung).",
                MARGIN + 4f,
                cursor.y + 9f,
                textPaint(8f, COLOR_TEXT_MUTED, Typeface.ITALIC)
            )
            cursor.y += 14f
        }
        cursor.y += 14f

        // Section 2: Separated Active PO Pipeline
        cursor.ensureSpace(92f)
        val poBoxH = 74f
        val poRect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + poBoxH)
        fill.color = COLOR_WARNING_BG
        cursor.canvas.drawRoundRect(poRect, 8f, 8f, fill)
        stroke.color = COLOR_WARNING_AMBER
        stroke.strokeWidth = 1f
        cursor.canvas.drawRoundRect(poRect, 8f, 8f, stroke)
        cursor.canvas.drawText(
            "2. PESANAN NANTI / KATERING BELUM SELESAI (BELUM MASUK UNTUNG)",
            MARGIN + 12f,
            cursor.y + 16f,
            textPaint(8.5f, COLOR_WARNING_DARK, Typeface.BOLD)
        )
        val poColW = (CONTENT_WIDTH - 24f) / 4f
        val poStats = listOf(
            "Jumlah Pesanan" to "${report.activePreOrderCount} pesanan",
            "Total Harga Pesanan" to Formatters.formatRupiah(report.activePreOrderTotalValue),
            "Uang DP Masuk" to Formatters.formatRupiah(report.activePreOrderDpReceived),
            "Sisa Belum Dibayar" to Formatters.formatRupiah(report.activePreOrderRemainingReceivable)
        )
        poStats.forEachIndexed { i, (label, valStr) ->
            val x = MARGIN + 12f + i * poColW
            cursor.canvas.drawText(label, x, cursor.y + 38f, textPaint(8f, COLOR_WARNING_DARK, Typeface.NORMAL))
            cursor.canvas.drawText(
                valStr,
                x,
                cursor.y + 56f,
                textPaint(10f, COLOR_TERRACOTTA_DARK, Typeface.BOLD)
            )
        }
        cursor.y += poBoxH + 18f

        // Section 3: Channel Breakdown Table
        drawSectionTitle(cursor, "3. RINCIAN PER ASAL PESANAN")
        val chWidths = floatArrayOf(130f, 85f, 44f, 76f, 66f, 76f, 46f)
        fun drawChannelHeader() {
            drawTableHeaderRow(
                cursor,
                listOf("Asal Pesanan", "Jenis", "Jml", "Total", "Pot. Apl", "Bersih", "Porsi"),
                chWidths,
                booleanArrayOf(false, false, true, true, true, true, true)
            )
        }
        if (report.channelBreakdown.isEmpty()) {
            cursor.canvas.drawText("Belum ada jualan selesai pada tanggal ini.", MARGIN + 6f, cursor.y + 12f, textPaint(9f, COLOR_TEXT_MUTED, Typeface.ITALIC))
            cursor.y += 24f
        } else {
            drawChannelHeader()
            report.channelBreakdown.forEach { ch ->
                cursor.ensureSpace(20f) { drawChannelHeader() }
                drawTableDataRow(
                    cursor,
                    listOf(
                        ch.channelName,
                        ch.channelType.label,
                        "${ch.completedOrderCount}",
                        Formatters.formatRupiah(ch.grossRevenue, false),
                        Formatters.formatRupiah(ch.platformFeeTotal, false),
                        Formatters.formatRupiah(ch.netRevenue, false),
                        String.format(Locale.US, "%.1f%%", ch.shareOfNetPct)
                    ),
                    chWidths,
                    booleanArrayOf(false, false, true, true, true, true, true)
                )
            }
        }
        cursor.y += 14f

        // Section 4: Top Menus Table
        drawSectionTitle(cursor, "4. MENU PALING LAKU")
        val menuWidths = floatArrayOf(28f, 195f, 48f, 84f, 80f, 88f)
        fun drawMenuHeader() {
            drawTableHeaderRow(
                cursor,
                listOf("#", "Nama Menu", "Jml", "Total Jualan", "Modal Bahan", "Untung"),
                menuWidths,
                booleanArrayOf(true, false, true, true, true, true)
            )
        }
        if (report.topMenus.isEmpty()) {
            cursor.canvas.drawText("Belum ada menu yang terjual pada tanggal ini.", MARGIN + 6f, cursor.y + 12f, textPaint(9f, COLOR_TEXT_MUTED, Typeface.ITALIC))
            cursor.y += 24f
        } else {
            drawMenuHeader()
            report.topMenus.forEachIndexed { idx, menu ->
                cursor.ensureSpace(20f) { drawMenuHeader() }
                drawTableDataRow(
                    cursor,
                    listOf(
                        "${idx + 1}",
                        menu.menuName,
                        "${menu.quantitySold}",
                        Formatters.formatRupiah(menu.grossSalesAmount, false),
                        Formatters.formatRupiah(menu.estimatedHppAmount, false),
                        Formatters.formatRupiah(menu.estimatedGrossProfit, false)
                    ),
                    menuWidths,
                    booleanArrayOf(true, false, true, true, true, true)
                )
            }
        }
        cursor.y += 14f

        // Section 5: Expenses by Category (if present)
        if (report.expensesByCategory.isNotEmpty()) {
            drawSectionTitle(cursor, "5. PENGELUARAN PER JENIS")
            val expWidths = floatArrayOf(260f, 155f, 108f)
            fun drawExpHeader() {
                drawTableHeaderRow(
                    cursor,
                    listOf("Jenis Pengeluaran", "Total (Rp)", "Porsi"),
                    expWidths,
                    booleanArrayOf(false, true, true)
                )
            }
            drawExpHeader()
            val expTotal = report.expensesByCategory.values.sum().coerceAtLeast(1L)
            report.expensesByCategory.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                cursor.ensureSpace(20f) { drawExpHeader() }
                val pct = (amt.toDouble() / expTotal.toDouble()) * 100.0
                drawTableDataRow(
                    cursor,
                    listOf(
                        cat.label,
                        Formatters.formatRupiah(amt, false),
                        String.format(Locale.US, "%.1f%%", pct)
                    ),
                    expWidths,
                    booleanArrayOf(false, true, true)
                )
            }
        }
    }

    // ========================================================================
    // Shared PDF Drawing Primitives
    // ========================================================================

    private fun drawSectionTitle(cursor: PdfPageCursor, title: String) {
        cursor.ensureSpace(34f)
        cursor.canvas.drawText(title, MARGIN, cursor.y + 11f, textPaint(9.5f, COLOR_TERRACOTTA, Typeface.BOLD))
        cursor.y += 16f
    }

    private fun drawKeyValueRow(
        cursor: PdfPageCursor,
        leftX: Float,
        rightX: Float,
        label: String,
        value: String,
        valueColor: Int = COLOR_TEXT_PRIMARY,
        textSize: Float = 9f,
        bold: Boolean = false,
        rowHeight: Float = 16f
    ) {
        val style = if (bold) Typeface.BOLD else Typeface.NORMAL
        val baseY = cursor.y + rowHeight / 2f + textSize / 3f
        cursor.canvas.drawText(label, leftX, baseY, textPaint(textSize, COLOR_TEXT_PRIMARY, style))
        cursor.canvas.drawText(
            value,
            rightX,
            baseY,
            textPaint(textSize, valueColor, Typeface.BOLD).apply { textAlign = Paint.Align.RIGHT }
        )
        cursor.y += rowHeight
    }

    private fun drawTableHeaderRow(
        cursor: PdfPageCursor,
        headers: List<String>,
        widths: FloatArray,
        alignRight: BooleanArray
    ) {
        val h = 20f
        val rect = RectF(MARGIN, cursor.y, CONTENT_RIGHT, cursor.y + h)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_SURFACE_VARIANT }
        cursor.canvas.drawRect(rect, fill)
        val p = textPaint(8f, COLOR_TEXT_SECONDARY, Typeface.BOLD)
        val baseY = rect.centerY() - (p.descent() + p.ascent()) / 2f
        var x = MARGIN
        headers.forEachIndexed { i, title ->
            if (alignRight[i]) {
                p.textAlign = Paint.Align.RIGHT
                cursor.canvas.drawText(title, x + widths[i] - 5f, baseY, p)
            } else {
                p.textAlign = Paint.Align.LEFT
                cursor.canvas.drawText(title, x + 5f, baseY, p)
            }
            x += widths[i]
        }
        cursor.y += h
    }

    private fun drawTableDataRow(
        cursor: PdfPageCursor,
        cells: List<String>,
        widths: FloatArray,
        alignRight: BooleanArray
    ) {
        var maxH = 11f
        val cellLayouts = cells.mapIndexed { i, text ->
            val align = if (alignRight[i]) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
            val layout = buildLayout(
                text = text,
                paint = textPaint(8f, COLOR_TEXT_PRIMARY, Typeface.NORMAL),
                width = (widths[i] - 10f).toInt().coerceAtLeast(16),
                alignment = align
            )
            if (layout.height > maxH) maxH = layout.height.toFloat()
            layout
        }
        val rowH = maxH + 8f
        var x = MARGIN
        cellLayouts.forEachIndexed { i, layout ->
            drawLayout(cursor.canvas, layout, x + 5f, cursor.y + 4f)
            x += widths[i]
        }
        cursor.y += rowH
        drawHorizontalRule(cursor.canvas, MARGIN, CONTENT_RIGHT, cursor.y, COLOR_DIVIDER_LIGHT, 0.5f)
    }

    private fun drawHorizontalRule(
        canvas: Canvas,
        startX: Float,
        endX: Float,
        y: Float,
        color: Int,
        strokeWidth: Float
    ) {
        val paint = Paint().apply {
            this.color = color
            this.strokeWidth = strokeWidth
        }
        canvas.drawLine(startX, y, endX, y, paint)
    }

    private fun textPaint(size: Float, color: Int, style: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, style)
        }
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
        lineSpacingAdd: Float = 0f
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(12))
            .setAlignment(alignment)
            .setLineSpacing(lineSpacingAdd, 1f)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private class PdfPageCursor(
        private val document: PdfDocument,
        private val docLabel: String
    ) {
        private var currentPage: PdfDocument.Page? = null
        private var pageNumber: Int = 0
        var y: Float = MARGIN

        val canvas: Canvas
            get() = checkNotNull(currentPage) { "PDF page has not been started" }.canvas

        fun startFirstPage() {
            startNewPage()
        }

        fun ensureSpace(neededHeight: Float, onPageBreak: (() -> Unit)? = null) {
            if (y + neededHeight > MAX_CONTENT_Y) {
                finishCurrentPage()
                startNewPage()
                onPageBreak?.invoke()
            }
        }

        private fun startNewPage() {
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(info)
            y = MARGIN
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            val c = page.canvas
            val rulePaint = Paint().apply {
                color = COLOR_BORDER_SOFT
                strokeWidth = 0.6f
            }
            c.drawLine(MARGIN, PAGE_HEIGHT - 30f, CONTENT_RIGHT, PAGE_HEIGHT - 30f, rulePaint)
            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 7.5f
                color = COLOR_TEXT_MUTED
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val stamp = "ManaYam • $docLabel • Dicetak ${Formatters.formatDateTime(System.currentTimeMillis())}"
            c.drawText(stamp, MARGIN, PAGE_HEIGHT - 17f, footerPaint)
            footerPaint.textAlign = Paint.Align.RIGHT
            c.drawText("Hal. $pageNumber", CONTENT_RIGHT, PAGE_HEIGHT - 17f, footerPaint)
            document.finishPage(page)
            currentPage = null
        }
    }

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 36f
        const val CONTENT_RIGHT = PAGE_WIDTH - MARGIN
        const val CONTENT_WIDTH = CONTENT_RIGHT - MARGIN
        const val MAX_CONTENT_Y = PAGE_HEIGHT - 44f

        val COLOR_WARM_BG = Color.parseColor("#F8FAFC")             // Cool Alabaster
        val COLOR_TERRACOTTA = Color.parseColor("#059669")          // Deep Emerald (accent-primary)
        val COLOR_TERRACOTTA_DARK = Color.parseColor("#047857")     // Forest Green (accent-primary-hover)
        val COLOR_SURFACE_VARIANT = Color.parseColor("#F1F5F9")     // Slate 100
        val COLOR_OUTLINE_VARIANT = Color.parseColor("#E2E8F0")     // Slate Mist
        val COLOR_BORDER_SOFT = Color.parseColor("#E2E8F0")         // Slate Mist
        val COLOR_DIVIDER_LIGHT = Color.parseColor("#F1F5F9")       // Slate 100
        val COLOR_INFO_SOFT = Color.parseColor("#EFF6FF")           // Info soft tint
        val COLOR_TEXT_PRIMARY = Color.parseColor("#0F172A")        // Slate 900
        val COLOR_TEXT_SECONDARY = Color.parseColor("#334155")      // Slate 700
        val COLOR_TEXT_MUTED = Color.parseColor("#64748B")          // Slate 500

        val COLOR_PROFIT_GREEN = Color.parseColor("#10B981")        // status-success
        val COLOR_PROFIT_BG = Color.parseColor("#ECFDF5")           // status-success-bg
        val COLOR_WARNING_AMBER = Color.parseColor("#F59E0B")       // status-warning
        val COLOR_WARNING_DARK = Color.parseColor("#B45309")        // high-contrast amber text
        val COLOR_WARNING_BG = Color.parseColor("#FFFBEB")          // status-warning-bg
        val COLOR_LOSS_RED = Color.parseColor("#EF4444")            // status-danger
        val COLOR_LOSS_BG = Color.parseColor("#FEF2F2")             // status-danger-bg
    }
}
