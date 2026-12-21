package com.manayam.app.service

import com.manayam.app.core.model.ChannelBreakdownItem
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderItemDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.OrderPaymentRecord
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.model.TopMenuStat
import com.manayam.app.service.printer.EscPosFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class EscPosFormatterTest {

    private val jakartaZone: ZoneId = ZoneId.of("Asia/Jakarta")

    private val sampleStore = StoreProfile(
        storeName = "ManaYam Katering & Resto",
        tagline = "Ayam Bakar Spesial — Bumbu Rempah Nusantara",
        address = "Jl. Kemang Raya No. 45, Jakarta Selatan, DKI Jakarta 12730",
        phone = "0812-3456-7890",
        bankPaymentInfo = "BCA 1234567890 a/n Warung ManaYam\nMandiri 9876543210 a/n Warung ManaYam",
        receiptFooterNote = "Terima kasih telah memesan di ManaYam! Selamat menikmati."
    )

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(jakartaZone)
            .toInstant()
            .toEpochMilli()
    }

    private fun samplePreOrder(
        paymentStatus: PaymentStatus = PaymentStatus.DP_PARTIAL,
        paidAmount: Long = 500_000L,
        payments: List<OrderPaymentRecord> = listOf(
            OrderPaymentRecord(
                id = 1L,
                orderId = 10L,
                amount = 500_000L,
                paymentMethod = "Transfer BCA",
                paidAt = epoch(2026, 5, 10, 10, 15),
                notes = "DP 50%"
            )
        )
    ): OrderDetail {
        val item1 = OrderItemDetail(
            id = 1L,
            orderId = 10L,
            menuItemId = 101L,
            menuNameSnapshot = "Paket Nasi Box Ayam Bakar Madu Spesial Komplit Acara Kantor",
            isPackageSnapshot = true,
            packageContentsSnapshot = "Nasi putih pulen; Ayam bakar madu (paha/dada), Sambal terasi segar • Lalapan timun kemangi\nKerupuk udang & buah potong segar",
            quantity = 30,
            unitPrice = 35_000L,
            selectedAddons = listOf(
                SelectedAddonSnapshot(name = "Sambal Korek Ekstra Pedas", price = 3_000L, quantity = 1),
                SelectedAddonSnapshot(name = "Telur Balado", price = 5_000L, quantity = 1)
            ),
            notes = "Pisahkan sambal dalam cup kecil"
        )
        val item2 = OrderItemDetail(
            id = 2L,
            orderId = 10L,
            menuItemId = 102L,
            menuNameSnapshot = "Es Teh Melati Dingin",
            isPackageSnapshot = false,
            quantity = 30,
            unitPrice = 5_000L,
            notes = ""
        )
        val gross = item1.lineSubtotal + item2.lineSubtotal // 30*(35000+8000) + 150000 = 1,440,000
        return OrderDetail(
            id = 10L,
            orderNumber = "PO-20260510-001",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 5L,
            channelCode = "CATERING",
            channelName = "Katering / PO",
            channelType = ChannelType.DIRECT,
            externalOrderRef = "INV-PT-ABC",
            customerName = "Ibu Sari Wulandari (Divisi HRD)",
            customerPhone = "0813-9876-5432",
            deliveryAddress = "Gedung Menara Sudirman Lantai 12, Jl. Jend. Sudirman Kav. 60, Jakarta",
            orderDateMillis = epoch(2026, 5, 10, 9, 30),
            scheduledDueMillis = epoch(2026, 5, 15, 11, 0),
            grossSubtotal = gross,
            deliveryFee = 50_000L,
            discountAmount = 40_000L,
            platformCommissionPct = 0.0,
            platformFeeAmount = 0L,
            netPayoutAmount = gross - 40_000L + 50_000L,
            totalEstimatedHpp = 800_000L,
            paymentStatus = paymentStatus,
            paidAmount = paidAmount,
            paymentMethod = "Transfer BCA",
            fulfillmentStatus = FulfillmentStatus.SCHEDULED,
            notes = "Mohon tiba pukul 10.45 sebelum rapat dimulai.",
            items = listOf(item1, item2),
            payments = payments
        )
    }

    private fun sampleReport(): FinancialReportSummary {
        return FinancialReportSummary(
            startMillis = epoch(2026, 5, 1, 0, 0),
            endMillis = epoch(2026, 5, 31, 23, 59),
            completedOrderCount = 42,
            cancelledOrderCount = 2,
            grossSales = 12_500_000L,
            totalDiscounts = 300_000L,
            totalDeliveryFees = 250_000L,
            totalPlatformFees = 1_100_000L,
            netRevenue = 11_350_000L,
            totalEstimatedHpp = 5_800_000L,
            totalExpenses = 1_550_000L,
            activePreOrderCount = 3,
            activePreOrderTotalValue = 4_200_000L,
            activePreOrderDpReceived = 1_800_000L,
            activePreOrderRemainingReceivable = 2_400_000L,
            channelBreakdown = listOf(
                ChannelBreakdownItem(1L, "GOFOOD", "GoFood", ChannelType.ONLINE_PLATFORM, "#EE2737", 18, 5_000_000L, 1_000_000L, 4_000_000L, 35.2),
                ChannelBreakdownItem(2L, "WHATSAPP", "WhatsApp Langsung", ChannelType.DIRECT, "#1EBE57", 24, 7_500_000L, 100_000L, 7_350_000L, 64.8)
            ),
            topMenus = listOf(
                TopMenuStat(1L, "Paket Ayam Bakar Madu Komplit", 140, 4_900_000L, 2_400_000L),
                TopMenuStat(2L, "Ayam Geprek Sambal Korek", 95, 2_375_000L, 1_150_000L)
            ),
            expensesByCategory = mapOf(
                ExpenseCategory.RAW_MATERIAL to 1_200_000L,
                ExpenseCategory.PACKAGING to 350_000L
            )
        )
    }

    private fun assertAllLinesWithinWidth(text: String, maxWidth: Int, label: String) {
        val lines = text.split('\n')
        assertTrue("$label should not be empty", lines.isNotEmpty())
        lines.forEachIndexed { idx, line ->
            assertTrue(
                "$label line ${idx + 1} exceeded $maxWidth chars (${line.length}): '$line'",
                line.length <= maxWidth
            )
            line.forEach { ch ->
                assertTrue(
                    "$label line ${idx + 1} has non-ASCII char '${ch}' (${ch.code})",
                    ch.code in 0x20..0x7E
                )
            }
        }
    }

    private fun containsSubsequence(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || needle.size > haystack.size) return false
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return true
        }
        return false
    }

    @Test
    fun receiptText_58mmAnd80mm_obeysExactWidthAndWrapsPackageContents() {
        val order = samplePreOrder()

        val text58 = EscPosFormatter.formatReceiptText(order, sampleStore, PaperWidth.MM_58, zoneId = jakartaZone)
        assertAllLinesWithinWidth(text58, PaperWidth.MM_58.charsPerLine, "Receipt 58mm")
        assertTrue(text58.contains("PESANAN KATERING"))
        assertTrue(text58.contains("SISA BAYAR"))
        assertTrue(text58.contains("Nasi putih pulen"))
        assertTrue(text58.contains("Ayam bakar madu"))
        assertTrue(text58.contains("Sambal Korek"))
        assertTrue(text58.contains("Uang Muka / Bayar"))
        assertTrue(text58.contains("BCA 1234567890"))

        val text80 = EscPosFormatter.formatReceiptText(order, sampleStore, PaperWidth.MM_80, zoneId = jakartaZone)
        assertAllLinesWithinWidth(text80, PaperWidth.MM_80.charsPerLine, "Receipt 80mm")
        assertTrue(text80.contains("SISA BAYAR"))
    }

    @Test
    fun receiptText_paidOrder_showsLunasInsteadOfSisaTagihan() {
        val total = 1_450_000L
        val paidOrder = samplePreOrder(
            paymentStatus = PaymentStatus.PAID,
            paidAmount = total,
            payments = listOf(
                OrderPaymentRecord(1L, 10L, 500_000L, "Transfer BCA", epoch(2026, 5, 10, 10, 0), "DP"),
                OrderPaymentRecord(2L, 10L, 950_000L, "Transfer BCA", epoch(2026, 5, 14, 15, 0), "Pelunasan")
            )
        )

        val text = EscPosFormatter.formatReceiptText(paidOrder, sampleStore, PaperWidth.MM_58, zoneId = jakartaZone)
        assertAllLinesWithinWidth(text, 32, "Paid Receipt 58mm")
        assertTrue(text.contains("SUDAH LUNAS"))
        assertTrue(text.contains("Pelunasan"))
        assertFalse(text.contains("SISA BAYAR"))
        assertFalse(text.contains("Cara Bayar (Transfer):"))
    }

    @Test
    fun kitchenTicket_obeysWidthAndOmitsPrices() {
        val order = samplePreOrder()
        val text58 = EscPosFormatter.formatKitchenTicketText(order, PaperWidth.MM_58, zoneId = jakartaZone)
        val text80 = EscPosFormatter.formatKitchenTicketText(order, PaperWidth.MM_80, zoneId = jakartaZone)

        assertAllLinesWithinWidth(text58, 32, "Kitchen Ticket 58mm")
        assertAllLinesWithinWidth(text80, 48, "Kitchen Ticket 80mm")
        assertTrue(text58.contains("DAFTAR MASAK DAPUR"))
        assertTrue(text58.contains("30x"))
        assertTrue(text58.contains("Nasi putih pulen"))
        assertTrue(text58.contains("Sambal Korek"))
        assertTrue(text58.contains("Pisahkan sambal"))
        assertTrue(text58.contains("Total Porsi"))
        assertTrue(text58.contains("60"))
        assertFalse("Kitchen ticket must omit prices", text58.contains("Rp "))
    }

    @Test
    fun dailySummaryAndTestPage_obeyWidthAndSeparateActivePoPipeline() {
        val report = sampleReport()
        val summary58 = EscPosFormatter.formatDailySummaryText(report, sampleStore, PaperWidth.MM_58, zoneId = jakartaZone)
        val summary80 = EscPosFormatter.formatDailySummaryText(report, sampleStore, PaperWidth.MM_80, zoneId = jakartaZone)
        val test58 = EscPosFormatter.formatTestPageText(sampleStore, PaperWidth.MM_58, zoneId = jakartaZone)

        assertAllLinesWithinWidth(summary58, 32, "Daily Summary 58mm")
        assertAllLinesWithinWidth(summary80, 48, "Daily Summary 80mm")
        assertAllLinesWithinWidth(test58, 32, "Test Page 58mm")

        assertTrue(summary58.contains("HITUNGAN UNTUNG"))
        assertTrue(summary58.contains("UNTUNG BERSIH"))
        assertTrue(summary58.contains("PESANAN NANTI"))
        assertTrue(summary58.contains("SISA BAYAR"))
        assertTrue(summary58.contains("GoFood"))
        assertTrue(summary58.contains("MENU PALING LAKU"))
        assertTrue(test58.contains("TES ALAT CETAK"))
    }

    @Test
    fun sanitizeAscii_stripsDiacriticsAndReplacesTypographicPunctuation() {
        val sanitized = EscPosFormatter.sanitizeAscii("Café “Ayam” — Rp 25.000 • Pedas… 2×")
        assertEquals("Cafe \"Ayam\" - Rp 25.000 * Pedas... 2x", sanitized)
        assertTrue(sanitized.all { it.code in 0x20..0x7E })
    }

    @Test
    fun twoColumnAndWrapText_handleExtremeLengthsWithinWidth() {
        val line = EscPosFormatter.twoColumnLine("Paket Ayam Bakar Super Panjang Sekali", "Rp 1.450.000", 32)
        assertEquals(32, line.length)
        assertTrue(line.endsWith("Rp 1.450.000"))

        val wrapped = EscPosFormatter.wrapText(
            text = "SupercalifragilisticexpialidociousNasiBoxAyamBakar",
            maxWidth = 20,
            indent = "  - "
        )
        assertTrue(wrapped.size >= 3)
        assertTrue(wrapped.first().startsWith("  - "))
        assertTrue(wrapped[1].startsWith("    "))
        assertTrue(wrapped.all { it.length <= 20 })
    }

    @Test
    fun escPosBytes_emitInitDoubleHeightBoldFeedAndOptionalCut() {
        val order = samplePreOrder()
        val bytesWithCut = EscPosFormatter.buildReceiptBytes(
            order = order,
            storeProfile = sampleStore,
            paperWidth = PaperWidth.MM_58,
            feedLines = 4,
            autoCut = true,
            zoneId = jakartaZone
        )
        assertEquals(0x1B.toByte(), bytesWithCut[0])
        assertEquals(0x40.toByte(), bytesWithCut[1])
        assertTrue(containsSubsequence(bytesWithCut, EscPosFormatter.CMD_ALIGN_CENTER))
        assertTrue(containsSubsequence(bytesWithCut, EscPosFormatter.CMD_BOLD_ON))
        assertTrue(containsSubsequence(bytesWithCut, EscPosFormatter.CMD_SIZE_DOUBLE_HEIGHT))
        assertTrue(containsSubsequence(bytesWithCut, byteArrayOf(0x1B, 0x64, 0x04)))
        assertTrue(containsSubsequence(bytesWithCut, EscPosFormatter.CMD_CUT_PARTIAL))

        val bytesWithoutCut = EscPosFormatter.buildKitchenTicketBytes(
            order = order,
            paperWidth = PaperWidth.MM_80,
            feedLines = 3,
            autoCut = false,
            zoneId = jakartaZone
        )
        assertEquals(0x1B.toByte(), bytesWithoutCut[0])
        assertEquals(0x40.toByte(), bytesWithoutCut[1])
        assertTrue(containsSubsequence(bytesWithoutCut, byteArrayOf(0x1B, 0x64, 0x03)))
        assertFalse(containsSubsequence(bytesWithoutCut, EscPosFormatter.CMD_CUT_PARTIAL))
    }
}
