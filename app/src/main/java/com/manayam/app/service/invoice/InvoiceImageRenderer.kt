package com.manayam.app.service.invoice

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
import kotlin.math.ceil

/**
 * Renders crisp 1080px-wide PNG receipt/invoice cards using native Android [Canvas]/[Bitmap],
 * styled with ManaYam's warm culinary terracotta & turmeric palette.
 */
class InvoiceImageRenderer(private val context: Context) {

    suspend fun generateOrderInvoicePng(
        order: OrderDetail,
        storeProfile: StoreProfile
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "invoices").apply {
            if (!exists()) mkdirs()
        }
        val safeOrderNo = InvoiceTextUtils.sanitizeFileNameSegment(order.orderNumber, "invoice")
        val outputFile = File(dir, "invoice_${safeOrderNo}.png")

        val measuredHeight = drawInvoice(
            canvas = null,
            totalCanvasHeight = 0,
            order = order,
            storeProfile = storeProfile
        ).coerceAtLeast(640)

        val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, measuredHeight, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            drawInvoice(
                canvas = canvas,
                totalCanvasHeight = measuredHeight,
                order = order,
                storeProfile = storeProfile
            )
            FileOutputStream(outputFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
            }
        } finally {
            bitmap.recycle()
        }

        outputFile
    }

    private fun drawInvoice(
        canvas: Canvas?,
        totalCanvasHeight: Int,
        order: OrderDetail,
        storeProfile: StoreProfile
    ): Int {
        val draw = canvas != null
        val cardLeft = OUTER_PADDING
        val cardTop = OUTER_PADDING
        val cardRight = CANVAS_WIDTH - OUTER_PADDING
        val cardWidth = cardRight - cardLeft
        val contentLeft = cardLeft + INNER_PADDING
        val contentRight = cardRight - INNER_PADDING
        val contentWidth = (contentRight - contentLeft).toInt()

        // Measure header height first
        val storeName = storeProfile.storeName.ifBlank { "ManaYam" }
        val storeNameLayout = buildLayout(
            text = storeName,
            paint = textPaint(42f, Color.WHITE, Typeface.BOLD),
            width = (contentWidth - 340).coerceAtLeast(240)
        )
        val taglineLayout = if (storeProfile.tagline.isNotBlank()) {
            buildLayout(
                text = storeProfile.tagline,
                paint = textPaint(22f, COLOR_TERRACOTTA_CONTAINER, Typeface.NORMAL),
                width = (contentWidth - 340).coerceAtLeast(240)
            )
        } else {
            null
        }
        val contactParts = buildList {
            if (storeProfile.address.isNotBlank()) add(storeProfile.address.trim())
            if (storeProfile.phone.isNotBlank()) add("Telp / WA: ${storeProfile.phone.trim()}")
        }
        val contactLayout = if (contactParts.isNotEmpty()) {
            buildLayout(
                text = contactParts.joinToString("\n"),
                paint = textPaint(19f, Color.argb(230, 255, 248, 244), Typeface.NORMAL),
                width = (contentWidth - 340).coerceAtLeast(240),
                lineSpacingAdd = 3f
            )
        } else {
            null
        }
        val headerLeftTextH = storeNameLayout.height +
            (taglineLayout?.let { 4f + it.height } ?: 0f) +
            (contactLayout?.let { 10f + it.height } ?: 0f)
        val headerHeight = maxOf(headerLeftTextH + 64f, 196f)

        // Pre-pass draws background only when we have a canvas, computing exact card bottom
        val backgroundFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }

        if (draw) {
            canvas!!.drawColor(COLOR_WARM_BG)
        }

        // First compute exact cardBottom by dry-running content layout if canvas == null
        var y = cardTop + headerHeight + 34f

        if (draw) {
            // Draw card shadow + white body using pre-measured height
            val cardRect = RectF(cardLeft, cardTop, cardRight, (totalCanvasHeight - OUTER_PADDING))
            val shadowRect = RectF(cardLeft, cardTop + 6f, cardRight, (totalCanvasHeight - OUTER_PADDING) + 6f)
            backgroundFill.color = Color.argb(26, 56, 30, 14)
            canvas!!.drawRoundRect(shadowRect, CARD_RADIUS, CARD_RADIUS, backgroundFill)

            backgroundFill.color = Color.WHITE
            canvas.drawRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, backgroundFill)

            // Clip header band cleanly to top rounded corners
            canvas.save()
            val clipPath = Path().apply {
                addRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            backgroundFill.color = COLOR_TERRACOTTA
            canvas.drawRect(cardLeft, cardTop, cardRight, cardTop + headerHeight, backgroundFill)
            // Warm turmeric accent strip
            backgroundFill.color = COLOR_TURMERIC_ACCENT
            canvas.drawRect(cardLeft, cardTop + headerHeight - 8f, cardRight, cardTop + headerHeight, backgroundFill)
            // Subtle decorative circle on top-right
            backgroundFill.color = Color.argb(28, 255, 255, 255)
            canvas.drawCircle(cardRight - 55f, cardTop + 32f, 118f, backgroundFill)
            canvas.restore()

            // Card border
            strokePaint.color = COLOR_OUTLINE_VARIANT
            strokePaint.strokeWidth = 2f
            canvas.drawRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, strokePaint)

            // Draw brand emblem circle
            val badgeCenterX = contentLeft + 34f
            val badgeCenterY = cardTop + 64f
            backgroundFill.color = COLOR_WARM_BG
            canvas.drawCircle(badgeCenterX, badgeCenterY, 34f, backgroundFill)
            val initialPaint = textPaint(36f, COLOR_TERRACOTTA, Typeface.BOLD).apply {
                textAlign = Paint.Align.CENTER
            }
            val initialText = storeName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
            val initialBaseline = badgeCenterY - (initialPaint.descent() + initialPaint.ascent()) / 2f
            canvas.drawText(initialText, badgeCenterX, initialBaseline, initialPaint)

            // Draw store name, tagline, address/phone
            val textX = contentLeft + 88f
            var hy = cardTop + 32f
            drawLayout(canvas, storeNameLayout, textX, hy)
            hy += storeNameLayout.height
            if (taglineLayout != null) {
                hy += 4f
                drawLayout(canvas, taglineLayout, textX, hy)
                hy += taglineLayout.height
            }
            if (contactLayout != null) {
                hy += 10f
                drawLayout(canvas, contactLayout, textX, hy)
            }

            // Right-side Nota / Pesanan Katering badge
            val badgeLabel = if (order.orderKind == OrderKind.PRE_ORDER) "PESANAN KATERING" else "NOTA TAGIHAN"
            val badgePaint = textPaint(19f, COLOR_TERRACOTTA, Typeface.BOLD)
            val badgeW = badgePaint.measureText(badgeLabel) + 34f
            val badgeH = 42f
            val badgeRect = RectF(contentRight - badgeW, cardTop + 34f, contentRight, cardTop + 34f + badgeH)
            backgroundFill.color = COLOR_WARM_BG
            canvas.drawRoundRect(badgeRect, 21f, 21f, backgroundFill)
            val bTextY = badgeRect.centerY() - (badgePaint.descent() + badgePaint.ascent()) / 2f
            canvas.drawText(badgeLabel, badgeRect.left + 17f, bTextY, badgePaint)

            val orderNoPaint = textPaint(21f, Color.WHITE, Typeface.BOLD).apply {
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(order.orderNumber, contentRight, badgeRect.bottom + 34f, orderNoPaint)

            val kindSubPaint = textPaint(17f, COLOR_TERRACOTTA_CONTAINER, Typeface.NORMAL).apply {
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(order.orderKind.label, contentRight, badgeRect.bottom + 60f, kindSubPaint)
        }

        // Cancelled banner (if cancelled)
        if (order.fulfillmentStatus == FulfillmentStatus.CANCELLED) {
            val bannerH = 54f
            if (draw) {
                val rect = RectF(contentLeft, y, contentRight, y + bannerH)
                backgroundFill.color = COLOR_LOSS_BG
                canvas!!.drawRoundRect(rect, 12f, 12f, backgroundFill)
                strokePaint.color = COLOR_LOSS_RED
                strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(rect, 12f, 12f, strokePaint)
                val p = textPaint(22f, COLOR_LOSS_RED, Typeface.BOLD).apply {
                    textAlign = Paint.Align.CENTER
                }
                val baseY = rect.centerY() - (p.descent() + p.ascent()) / 2f
                canvas.drawText("PESANAN DIBATALKAN", rect.centerX(), baseY, p)
            }
            y += bannerH + 20f
        }

        // Metadata box
        val channelLabel = buildString {
            append(order.channelName.ifBlank { order.channelCode.ifBlank { "-" } })
            if (order.externalOrderRef.isNotBlank()) append(" (${order.externalOrderRef})")
        }
        val metaRows = listOf(
            "No. Pesanan" to order.orderNumber,
            "Tanggal Pesan" to Formatters.formatDateTime(order.orderDateMillis),
            "Asal Pesanan" to channelLabel,
            "Status Pesanan" to order.fulfillmentStatus.label
        )
        val hasScheduleBanner = order.orderKind == OrderKind.PRE_ORDER && order.scheduledDueMillis != null
        val metaInnerPad = 24f
        val colGap = 24f
        val metaColW = (contentWidth - metaInnerPad * 2 - colGap) / 2f

        val metaBlockTop = y
        val labelPaint = textPaint(17f, COLOR_TEXT_MUTED, Typeface.NORMAL)
        val valuePaint = textPaint(20f, COLOR_TEXT_PRIMARY, Typeface.BOLD)
        val metaPairLayouts = mutableListOf<Pair<Pair<String, StaticLayout>, Pair<String, StaticLayout>?>>()
        var metaInnerHeight = 20f
        for (i in metaRows.indices step 2) {
            val leftPair = metaRows[i]
            val rightPair = metaRows.getOrNull(i + 1)
            val leftValLayout = buildLayout(leftPair.second, valuePaint, metaColW.toInt())
            val rightValLayout = rightPair?.let {
                buildLayout(it.second, valuePaint, metaColW.toInt())
            }
            metaPairLayouts += (leftPair.first to leftValLayout) to (rightPair?.let { it.first to rightValLayout!! })
            metaInnerHeight += maxOf(leftValLayout.height, rightValLayout?.height ?: 0) + 36f
        }
        val dueLayout = if (hasScheduleBanner) {
            buildLayout(
                "Jadwal Kirim / Ambil: ${Formatters.formatDateTime(order.scheduledDueMillis!!)}",
                textPaint(21f, COLOR_WARNING_DARK, Typeface.BOLD),
                (contentWidth - metaInnerPad * 2 - 28f).toInt()
            )
        } else {
            null
        }
        if (dueLayout != null) {
            metaInnerHeight += dueLayout.height + 38f
        }
        val metaHeight = metaInnerHeight + 8f

        if (draw) {
            val metaRect = RectF(contentLeft, metaBlockTop, contentRight, metaBlockTop + metaHeight)
            backgroundFill.color = COLOR_META_BG
            canvas!!.drawRoundRect(metaRect, 14f, 14f, backgroundFill)
            strokePaint.color = COLOR_BORDER_SOFT
            strokePaint.strokeWidth = 2f
            canvas.drawRoundRect(metaRect, 14f, 14f, strokePaint)

            var metaY = metaBlockTop + 20f
            metaPairLayouts.forEach { (leftItem, rightItem) ->
                canvas.drawText(leftItem.first, contentLeft + metaInnerPad, metaY + 16f, labelPaint)
                drawLayout(canvas, leftItem.second, contentLeft + metaInnerPad, metaY + 24f)
                var rowH = leftItem.second.height
                if (rightItem != null) {
                    val rx = contentLeft + metaInnerPad + metaColW + colGap
                    canvas.drawText(rightItem.first, rx, metaY + 16f, labelPaint)
                    drawLayout(canvas, rightItem.second, rx, metaY + 24f)
                    rowH = maxOf(rowH, rightItem.second.height)
                }
                metaY += rowH + 36f
            }
            if (dueLayout != null) {
                val pillH = dueLayout.height + 24f
                val rect = RectF(
                    contentLeft + metaInnerPad,
                    metaY + 2f,
                    contentRight - metaInnerPad,
                    metaY + 2f + pillH
                )
                backgroundFill.color = COLOR_WARNING_BG
                canvas.drawRoundRect(rect, 10f, 10f, backgroundFill)
                drawLayout(canvas, dueLayout, rect.left + 14f, rect.top + 12f)
            }
        }
        y = metaBlockTop + metaHeight + 24f

        // Customer section (optional)
        val hasCustomer = order.customerName.isNotBlank() ||
            order.customerPhone.isNotBlank() ||
            order.deliveryAddress.isNotBlank()
        if (hasCustomer) {
            if (draw) {
                canvas!!.drawText(
                    "DATA PELANGGAN",
                    contentLeft,
                    y + 18f,
                    textPaint(17f, COLOR_TERRACOTTA, Typeface.BOLD)
                )
            }
            y += 28f
            if (order.customerName.isNotBlank()) {
                val nameLayout = buildLayout(
                    order.customerName,
                    textPaint(24f, COLOR_TEXT_PRIMARY, Typeface.BOLD),
                    contentWidth
                )
                if (draw) drawLayout(canvas!!, nameLayout, contentLeft, y)
                y += nameLayout.height + 4f
            }
            if (order.customerPhone.isNotBlank()) {
                val phoneLayout = buildLayout(
                    "WhatsApp / Telp: ${order.customerPhone}",
                    textPaint(20f, COLOR_TEXT_MUTED, Typeface.NORMAL),
                    contentWidth
                )
                if (draw) drawLayout(canvas!!, phoneLayout, contentLeft, y)
                y += phoneLayout.height + 4f
            }
            if (order.deliveryAddress.isNotBlank()) {
                val addrLayout = buildLayout(
                    "Alamat: ${order.deliveryAddress}",
                    textPaint(20f, COLOR_TEXT_MUTED, Typeface.NORMAL),
                    contentWidth,
                    lineSpacingAdd = 3f
                )
                if (draw) drawLayout(canvas!!, addrLayout, contentLeft, y)
                y += addrLayout.height + 4f
            }
            y += 18f
        }

        // Itemized table header
        val colItemW = (contentWidth * 0.52f).toInt()
        val colQtyX = contentLeft + colItemW
        val colQtyW = (contentWidth * 0.10f).toInt()
        val colPriceX = colQtyX + colQtyW
        val colPriceW = (contentWidth * 0.18f).toInt()
        val colSubX = colPriceX + colPriceW
        val colSubW = (contentRight - colSubX).toInt()

        val tableHeaderH = 46f
        if (draw) {
            val hRect = RectF(contentLeft, y, contentRight, y + tableHeaderH)
            backgroundFill.color = COLOR_SURFACE_VARIANT
            canvas!!.drawRoundRect(hRect, 10f, 10f, backgroundFill)
            val hp = textPaint(17f, COLOR_TEXT_SECONDARY, Typeface.BOLD)
            val baseY = hRect.centerY() - (hp.descent() + hp.ascent()) / 2f
            canvas.drawText("MENU / PAKET", contentLeft + 14f, baseY, hp)
            hp.textAlign = Paint.Align.CENTER
            canvas.drawText("JML", colQtyX + colQtyW / 2f, baseY, hp)
            hp.textAlign = Paint.Align.RIGHT
            canvas.drawText("HARGA", colPriceX + colPriceW - 8f, baseY, hp)
            canvas.drawText("JUMLAH", contentRight - 14f, baseY, hp)
        }
        y += tableHeaderH + 10f

        // Table rows
        order.items.forEachIndexed { idx, item ->
            val itemNameText = if (item.isPackageSnapshot) {
                "${item.menuNameSnapshot} [Paket]"
            } else {
                item.menuNameSnapshot
            }
            val itemNameLayout = buildLayout(
                itemNameText,
                textPaint(21f, COLOR_TEXT_PRIMARY, Typeface.BOLD),
                (colItemW - 22).coerceAtLeast(120)
            )
            val bulletHeaderLayout = if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                val parsed = InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot)
                if (parsed.isNotEmpty()) {
                    buildLayout(
                        "Isi di Dalam Paket:",
                        textPaint(16f, COLOR_TEXT_SECONDARY, Typeface.BOLD),
                        (colItemW - 28).coerceAtLeast(100)
                    )
                } else {
                    null
                }
            } else {
                null
            }
            val bulletLayouts = if (bulletHeaderLayout != null) {
                InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot).map { bullet ->
                    buildLayout(
                        "• $bullet",
                        textPaint(17f, COLOR_TEXT_MUTED, Typeface.NORMAL),
                        (colItemW - 34).coerceAtLeast(100),
                        lineSpacingAdd = 2f
                    )
                }
            } else {
                emptyList()
            }
            val addonLayouts = item.selectedAddons.map { addon ->
                buildLayout(
                    InvoiceTextUtils.formatAddonLine(addon),
                    textPaint(17f, COLOR_TERRACOTTA_DARK, Typeface.NORMAL),
                    (colItemW - 34).coerceAtLeast(100)
                )
            }
            val noteLayout = if (item.notes.isNotBlank()) {
                buildLayout(
                    "Catatan: ${item.notes}",
                    textPaint(17f, COLOR_TEXT_MUTED, Typeface.ITALIC),
                    (colItemW - 34).coerceAtLeast(100)
                )
            } else {
                null
            }

            var itemBlockH = itemNameLayout.height.toFloat()
            if (bulletHeaderLayout != null && bulletLayouts.isNotEmpty()) {
                itemBlockH += 6f + bulletHeaderLayout.height + 3f + bulletLayouts.sumOf { it.height + 3 }.toFloat()
            }
            if (addonLayouts.isNotEmpty()) {
                itemBlockH += 4f + addonLayouts.sumOf { it.height + 2 }.toFloat()
            }
            if (noteLayout != null) {
                itemBlockH += 4f + noteLayout.height
            }
            val rowTotalH = maxOf(itemBlockH, 32f) + 22f

            if (draw) {
                val topRowY = y + 8f
                drawLayout(canvas!!, itemNameLayout, contentLeft + 14f, topRowY)
                var subY = topRowY + itemNameLayout.height
                if (bulletHeaderLayout != null && bulletLayouts.isNotEmpty()) {
                    subY += 6f
                    drawLayout(canvas, bulletHeaderLayout, contentLeft + 22f, subY)
                    subY += bulletHeaderLayout.height + 3f
                    bulletLayouts.forEach { bl ->
                        drawLayout(canvas, bl, contentLeft + 26f, subY)
                        subY += bl.height + 3f
                    }
                }
                if (addonLayouts.isNotEmpty()) {
                    subY += 4f
                    addonLayouts.forEach { al ->
                        drawLayout(canvas, al, contentLeft + 26f, subY)
                        subY += al.height + 2f
                    }
                }
                if (noteLayout != null) {
                    subY += 4f
                    drawLayout(canvas, noteLayout, contentLeft + 26f, subY)
                }

                val numY = topRowY + 21f
                val qtyPaint = textPaint(20f, COLOR_TEXT_PRIMARY, Typeface.BOLD).apply {
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("${item.quantity}", colQtyX + colQtyW / 2f, numY, qtyPaint)

                val pricePaint = textPaint(19f, COLOR_TEXT_MUTED, Typeface.NORMAL).apply {
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(
                    Formatters.formatRupiah(item.unitPrice, withPrefix = false),
                    colPriceX + colPriceW - 8f,
                    numY,
                    pricePaint
                )

                val subPaint = textPaint(20f, COLOR_TEXT_PRIMARY, Typeface.BOLD).apply {
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(
                    Formatters.formatRupiah(item.lineSubtotal, withPrefix = false),
                    colSubX + colSubW - 14f,
                    numY,
                    subPaint
                )

                // Hairline divider
                val divPaint = Paint().apply {
                    color = if (idx == order.items.lastIndex) COLOR_OUTLINE_VARIANT else COLOR_DIVIDER_LIGHT
                    strokeWidth = if (idx == order.items.lastIndex) 2.5f else 1.5f
                }
                canvas.drawLine(contentLeft, y + rowTotalH, contentRight, y + rowTotalH, divPaint)
            }
            y += rowTotalH
        }

        y += 18f

        // Totals section (right-aligned summary panel width)
        val totalsLeft = contentLeft + contentWidth * 0.42f
        val totalsRows = buildList {
            add(Triple("Total Jualan", Formatters.formatRupiah(order.grossSubtotal), COLOR_TEXT_PRIMARY))
            if (order.discountAmount > 0L) {
                add(Triple("Potongan Harga", "-${Formatters.formatRupiah(order.discountAmount)}", COLOR_LOSS_RED))
            }
            if (order.deliveryFee > 0L) {
                add(Triple("Ongkos Kirim", Formatters.formatRupiah(order.deliveryFee), COLOR_TEXT_PRIMARY))
            }
        }
        totalsRows.forEach { (label, valText, valColor) ->
            if (draw) {
                val lp = textPaint(20f, COLOR_TEXT_MUTED, Typeface.NORMAL)
                val vp = textPaint(21f, valColor, Typeface.BOLD).apply {
                    textAlign = Paint.Align.RIGHT
                }
                canvas!!.drawText(label, totalsLeft, y + 20f, lp)
                canvas.drawText(valText, contentRight - 14f, y + 20f, vp)
            }
            y += 34f
        }

        y += 6f
        if (draw) {
            val divPaint = Paint().apply {
                color = COLOR_TEXT_PRIMARY
                strokeWidth = 2.5f
            }
            canvas!!.drawLine(totalsLeft, y, contentRight, y, divPaint)
        }
        y += 14f

        if (draw) {
            val totalLabelPaint = textPaint(24f, COLOR_TEXT_PRIMARY, Typeface.BOLD)
            val totalValPaint = textPaint(28f, COLOR_TERRACOTTA, Typeface.BOLD).apply {
                textAlign = Paint.Align.RIGHT
            }
            canvas!!.drawText("TOTAL BAYAR", totalsLeft, y + 24f, totalLabelPaint)
            canvas.drawText(
                Formatters.formatRupiah(order.totalCustomerBill),
                contentRight - 14f,
                y + 24f,
                totalValPaint
            )
        }
        y += 54f

        // Payment history panel
        val sortedPayments = order.payments.sortedBy { it.paidAt }
        if (sortedPayments.isNotEmpty() || order.paidAmount > 0L) {
            val payTop = y
            val preparedPayments = sortedPayments.mapIndexed { idx, payment ->
                val label = InvoiceTextUtils.buildPaymentLabel(idx, sortedPayments.size, order, payment)
                val metaText = buildString {
                    append(Formatters.formatDate(payment.paidAt))
                    append(" • ")
                    append(payment.paymentMethod)
                    if (payment.notes.isNotBlank()) {
                        append(" • ")
                        append(payment.notes)
                    }
                }
                val metaLayout = buildLayout(
                    metaText,
                    textPaint(17f, COLOR_TEXT_MUTED, Typeface.NORMAL),
                    (contentWidth * 0.62f).toInt()
                )
                Triple(label, metaLayout, payment.amount)
            }
            val payH = 50f + if (preparedPayments.isNotEmpty()) {
                preparedPayments.sumOf { 38 + it.second.height }.toFloat() + 8f
            } else {
                42f
            }
            if (draw) {
                val rect = RectF(contentLeft, payTop, contentRight, payTop + payH)
                backgroundFill.color = COLOR_PANEL_SOFT
                canvas!!.drawRoundRect(rect, 12f, 12f, backgroundFill)
                strokePaint.color = COLOR_BORDER_SOFT
                strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

                var py = payTop + 20f
                canvas.drawText(
                    "UANG MASUK (DP / BAYAR)",
                    contentLeft + 20f,
                    py + 16f,
                    textPaint(17f, COLOR_TEXT_SECONDARY, Typeface.BOLD)
                )
                py += 30f
                val amtPaint = textPaint(20f, COLOR_PROFIT_GREEN, Typeface.BOLD).apply {
                    textAlign = Paint.Align.RIGHT
                }
                if (preparedPayments.isNotEmpty()) {
                    preparedPayments.forEach { (label, metaLayout, amount) ->
                        canvas.drawText(
                            label,
                            contentLeft + 20f,
                            py + 18f,
                            textPaint(19f, COLOR_TEXT_PRIMARY, Typeface.BOLD)
                        )
                        drawLayout(canvas, metaLayout, contentLeft + 20f, py + 24f)
                        canvas.drawText(
                            Formatters.formatRupiah(amount),
                            contentRight - 20f,
                            py + 22f,
                            amtPaint
                        )
                        py += 28f + metaLayout.height + 10f
                    }
                } else {
                    canvas.drawText(
                        "Uang Masuk (DP / Bayar)",
                        contentLeft + 20f,
                        py + 18f,
                        textPaint(19f, COLOR_TEXT_PRIMARY, Typeface.BOLD)
                    )
                    canvas.drawText(
                        Formatters.formatRupiah(order.paidAmount),
                        contentRight - 20f,
                        py + 18f,
                        amtPaint
                    )
                }
            }
            y = payTop + payH + 22f
        }

        // Prominent LUNAS / SISA TAGIHAN callout box
        val isPaid = order.remainingBalance == 0L && order.paymentStatus == PaymentStatus.PAID
        val calloutH = if (isPaid) 108f else 118f
        if (draw) {
            val rect = RectF(contentLeft, y, contentRight, y + calloutH)
            backgroundFill.color = if (isPaid) COLOR_PROFIT_BG else COLOR_WARNING_BG
            canvas!!.drawRoundRect(rect, 16f, 16f, backgroundFill)
            strokePaint.color = if (isPaid) COLOR_PROFIT_GREEN else COLOR_WARNING_AMBER
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(rect, 16f, 16f, strokePaint)

            // Left vertical accent pill
            val accentRect = RectF(contentLeft, y, contentLeft + 14f, y + calloutH)
            backgroundFill.color = if (isPaid) COLOR_PROFIT_GREEN else COLOR_TERRACOTTA
            canvas.save()
            val clip = Path().apply { addRoundRect(rect, 16f, 16f, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawRect(accentRect, backgroundFill)
            canvas.restore()

            if (isPaid) {
                val sub = textPaint(17f, COLOR_PROFIT_GREEN, Typeface.BOLD)
                val big = textPaint(38f, COLOR_PROFIT_GREEN, Typeface.BOLD)
                val hint = textPaint(18f, COLOR_TEXT_SECONDARY, Typeface.NORMAL).apply {
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText("STATUS BAYAR", contentLeft + 34f, y + 34f, sub)
                canvas.drawText("SUDAH LUNAS", contentLeft + 34f, y + 80f, big)
                canvas.drawText("Terima kasih, sudah dibayar semua", contentRight - 24f, y + 66f, hint)
            } else {
                val sub = textPaint(18f, COLOR_WARNING_DARK, Typeface.BOLD)
                val statusBadge = textPaint(18f, COLOR_TERRACOTTA_DARK, Typeface.BOLD).apply {
                    textAlign = Paint.Align.RIGHT
                }
                val big = textPaint(38f, COLOR_TERRACOTTA_DARK, Typeface.BOLD)
                canvas.drawText("SISA YANG HARUS DIBAYAR", contentLeft + 34f, y + 38f, sub)
                canvas.drawText("Status: ${order.paymentStatus.label}", contentRight - 24f, y + 38f, statusBadge)
                canvas.drawText(
                    Formatters.formatRupiah(order.remainingBalance),
                    contentLeft + 34f,
                    y + 90f,
                    big
                )
            }
        }
        y += calloutH + 24f

        // Order notes (optional)
        if (order.notes.isNotBlank()) {
            if (draw) {
                canvas!!.drawText(
                    "CATATAN PESANAN",
                    contentLeft,
                    y + 18f,
                    textPaint(17f, COLOR_TEXT_SECONDARY, Typeface.BOLD)
                )
            }
            y += 28f
            val notesLayout = buildLayout(
                order.notes,
                textPaint(19f, COLOR_TEXT_MUTED, Typeface.NORMAL),
                contentWidth,
                lineSpacingAdd = 4f
            )
            if (draw) drawLayout(canvas!!, notesLayout, contentLeft, y)
            y += notesLayout.height + 22f
        }

        // Bank payment instructions (prominent when unpaid, compact reference when paid)
        if (storeProfile.bankPaymentInfo.isNotBlank()) {
            val bankTitle = if (isPaid) "NOMOR REKENING TOKO:" else "Cara Pembayaran (Transfer):"
            val bankLayout = buildLayout(
                storeProfile.bankPaymentInfo.trim(),
                textPaint(19f, COLOR_TEXT_PRIMARY, Typeface.NORMAL),
                contentWidth - 40,
                lineSpacingAdd = 4f
            )
            val boxH = bankLayout.height + 64f
            if (draw) {
                val rect = RectF(contentLeft, y, contentRight, y + boxH)
                backgroundFill.color = if (isPaid) COLOR_WARM_BG else COLOR_INFO_SOFT
                canvas!!.drawRoundRect(rect, 12f, 12f, backgroundFill)
                strokePaint.color = if (isPaid) COLOR_BORDER_SOFT else COLOR_TERRACOTTA_CONTAINER
                strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

                canvas.drawText(
                    bankTitle,
                    contentLeft + 20f,
                    y + 30f,
                    textPaint(17f, COLOR_TERRACOTTA, Typeface.BOLD)
                )
                drawLayout(canvas, bankLayout, contentLeft + 20f, y + 44f)
            }
            y += boxH + 24f
        }

        // Footer divider + note
        if (draw) {
            val divPaint = Paint().apply {
                color = COLOR_OUTLINE_VARIANT
                strokeWidth = 2f
            }
            canvas!!.drawLine(contentLeft, y, contentRight, y, divPaint)
        }
        y += 22f
        val footerNote = storeProfile.receiptFooterNote.ifBlank { "Terima kasih atas pesanan Anda!" }
        val footerLayout = buildLayout(
            footerNote,
            textPaint(20f, COLOR_TEXT_SECONDARY, Typeface.BOLD),
            contentWidth,
            alignment = Layout.Alignment.ALIGN_CENTER,
            lineSpacingAdd = 3f
        )
        if (draw) drawLayout(canvas!!, footerLayout, contentLeft, y)
        y += footerLayout.height + 10f

        val stampLayout = buildLayout(
            "Dibuat di HP dengan ManaYam (Tanpa Internet) • ${Formatters.formatDateTime(System.currentTimeMillis())}",
            textPaint(16f, COLOR_TEXT_MUTED, Typeface.NORMAL),
            contentWidth,
            alignment = Layout.Alignment.ALIGN_CENTER
        )
        if (draw) drawLayout(canvas!!, stampLayout, contentLeft, y)
        y += stampLayout.height + INNER_PADDING + OUTER_PADDING

        return ceil(y).toInt()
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
        val safeW = width.coerceAtLeast(16)
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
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

    private companion object {
        const val CANVAS_WIDTH = 1080
        const val OUTER_PADDING = 36f
        const val INNER_PADDING = 40f
        const val CARD_RADIUS = 28f

        // Crisp Operational Light palette (Color System spec)
        val COLOR_WARM_BG = Color.parseColor("#F8FAFC")             // Cool Alabaster
        val COLOR_TERRACOTTA = Color.parseColor("#059669")          // Deep Emerald (accent-primary)
        val COLOR_TERRACOTTA_DARK = Color.parseColor("#047857")     // Forest Green (accent-primary-hover)
        val COLOR_TERRACOTTA_CONTAINER = Color.parseColor("#ECFDF5")// Soft Emerald tint
        val COLOR_TURMERIC_ACCENT = Color.parseColor("#F59E0B")     // Amber accent
        val COLOR_SURFACE_VARIANT = Color.parseColor("#F1F5F9")     // Slate 100
        val COLOR_OUTLINE_VARIANT = Color.parseColor("#E2E8F0")     // Slate Mist
        val COLOR_BORDER_SOFT = Color.parseColor("#E2E8F0")         // Slate Mist
        val COLOR_DIVIDER_LIGHT = Color.parseColor("#F1F5F9")       // Slate 100
        val COLOR_INFO_SOFT = Color.parseColor("#EFF6FF")           // Info soft tint
        val COLOR_META_BG = Color.parseColor("#F8FAFC")             // Cool Alabaster
        val COLOR_PANEL_SOFT = Color.parseColor("#F8FAFC")          // Cool Alabaster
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
