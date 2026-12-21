package com.manayam.app.service

import com.manayam.app.core.model.ChannelBreakdownItem
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderItemDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.OrderPaymentRecord
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.model.TopMenuStat
import com.manayam.app.service.export.CsvFormatter
import com.manayam.app.service.export.ShareHelper
import com.manayam.app.service.invoice.InvoiceTextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ReportCsvExporterTest {

    private val jakartaZone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return LocalDateTime.of(year, month, day, hour, minute)
            .atZone(jakartaZone)
            .toInstant()
            .toEpochMilli()
    }

    private val sampleStore = StoreProfile(
        storeName = "ManaYam",
        tagline = "Kuliner Ayam & Katering",
        address = "Jl. Merdeka No. 10, Bandung",
        phone = "0812-0000-1111",
        bankPaymentInfo = "BCA 8880001112 a/n ManaYam",
        receiptFooterNote = "Terima kasih sudah pesan di ManaYam!"
    )

    private fun sampleOrder(
        paymentStatus: PaymentStatus = PaymentStatus.DP_PARTIAL,
        paidAmount: Long = 200_000L,
        payments: List<OrderPaymentRecord> = listOf(
            OrderPaymentRecord(1L, 1L, 200_000L, "Transfer BCA", epoch(2026, 6, 1, 10, 0), "DP awal")
        )
    ): OrderDetail {
        val item = OrderItemDetail(
            id = 1L,
            orderId = 1L,
            menuItemId = 1L,
            menuNameSnapshot = "Paket \"Raja\" Ayam, Nasi & Sambal",
            isPackageSnapshot = true,
            packageContentsSnapshot = "Nasi uduk; Ayam bakar (paha, dada), Lalapan segar\nKerupuk",
            quantity = 10,
            unitPrice = 30_000L,
            unitHppSnapshot = 16_000L,
            selectedAddons = listOf(
                SelectedAddonSnapshot(name = "Sambal Matah", price = 5_000L, hppCost = 2_000L, quantity = 1)
            ),
            notes = "Jangan terlalu pedas,\nkirim jam 11"
        )
        return OrderDetail(
            id = 1L,
            orderNumber = "PO-20260601-007",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 5L,
            channelCode = "CATERING",
            channelName = "Katering / PO",
            channelType = ChannelType.DIRECT,
            customerName = "Budi, S.E.",
            customerPhone = "081234567890",
            deliveryAddress = "Jl. Asia Afrika No. 8, Bandung",
            orderDateMillis = epoch(2026, 6, 1, 9, 0),
            scheduledDueMillis = epoch(2026, 6, 5, 11, 30),
            grossSubtotal = item.lineSubtotal, // 350_000
            deliveryFee = 25_000L,
            discountAmount = 15_000L,
            platformFeeAmount = 0L,
            netPayoutAmount = 360_000L,
            totalEstimatedHpp = 180_000L,
            paymentStatus = paymentStatus,
            paidAmount = paidAmount,
            paymentMethod = "Transfer BCA",
            fulfillmentStatus = FulfillmentStatus.SCHEDULED,
            notes = "Hubungi satpam \"Lobby Timur\"",
            items = listOf(item),
            payments = payments
        )
    }

    private fun sampleExpense(): ExpenseRecord = ExpenseRecord(
        id = 1L,
        category = ExpenseCategory.RAW_MATERIAL,
        title = "Ayam Fillet, Beras & \"Minyak\"",
        amount = 450_000L,
        expenseDateMillis = epoch(2026, 6, 2, 8, 15),
        paymentMethod = "Tunai",
        vendorName = "Pasar Baru, Bandung",
        notes = "Nota #123\nSudah dicek"
    )

    private fun sampleReport(): FinancialReportSummary = FinancialReportSummary(
        startMillis = epoch(2026, 6, 1, 0, 0),
        endMillis = epoch(2026, 6, 30, 23, 59),
        completedOrderCount = 15,
        cancelledOrderCount = 1,
        grossSales = 4_500_000L,
        totalDiscounts = 100_000L,
        totalDeliveryFees = 150_000L,
        totalPlatformFees = 400_000L,
        netRevenue = 4_150_000L,
        totalEstimatedHpp = 2_100_000L,
        totalExpenses = 600_000L,
        activePreOrderCount = 2,
        activePreOrderTotalValue = 1_500_000L,
        activePreOrderDpReceived = 500_000L,
        activePreOrderRemainingReceivable = 1_000_000L,
        channelBreakdown = listOf(
            ChannelBreakdownItem(1L, "GOFOOD", "GoFood", ChannelType.ONLINE_PLATFORM, "#EE2737", 10, 2_000_000L, 400_000L, 1_600_000L, 38.55),
            ChannelBreakdownItem(2L, "WA", "WhatsApp", ChannelType.DIRECT, "#1EBE57", 5, 2_500_000L, 0L, 2_550_000L, 61.45)
        ),
        topMenus = listOf(
            TopMenuStat(1L, "Paket Ayam Bakar", 50, 1_750_000L, 850_000L)
        ),
        expensesByCategory = mapOf(
            ExpenseCategory.RAW_MATERIAL to 450_000L,
            ExpenseCategory.GAS_UTILITY to 150_000L
        )
    )

    @Test
    fun escapeField_followsRfc4180() {
        assertEquals("Biasa", CsvFormatter.escapeField("Biasa"))
        assertEquals("\"Ada, koma\"", CsvFormatter.escapeField("Ada, koma"))
        assertEquals("\"Kata \"\"hebat\"\"\"", CsvFormatter.escapeField("Kata \"hebat\""))
        assertEquals("\"Baris 1\nBaris 2\"", CsvFormatter.escapeField("Baris 1\nBaris 2"))
        assertEquals("\"Baris 1\r\nBaris 2\"", CsvFormatter.escapeField("Baris 1\r\nBaris 2"))
    }

    @Test
    fun ordersCsv_startsWithUtf8Bom_escapesFieldsAndIncludesIndonesianHeadersAndTotals() {
        val csv = CsvFormatter.buildOrdersCsv(
            orders = listOf(sampleOrder()),
            startMillis = epoch(2026, 6, 1, 0, 0),
            endMillis = epoch(2026, 6, 30, 23, 59),
            zoneId = jakartaZone
        )

        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith(CsvFormatter.UTF8_BOM))
        assertTrue(csv.contains("LAPORAN PESANAN MANAYAM"))
        assertTrue(csv.contains("No Pesanan,Jenis,Asal Pesanan"))
        assertTrue(csv.contains("\"Budi, S.E.\""))
        assertTrue(csv.contains("\"Hubungi satpam \"\"Lobby Timur\"\"\""))
        assertTrue(csv.contains("\"10x Paket \"\"Raja\"\" Ayam, Nasi & Sambal [Sambal Matah]\""))
        assertTrue(csv.contains("TOTAL (1 pesanan)"))
        assertTrue(csv.contains("360000"))
    }

    @Test
    fun expensesAndFinancialReportCsv_includeAllSectionsAndBom() {
        val expCsv = CsvFormatter.buildExpensesCsv(
            expenses = listOf(sampleExpense()),
            startMillis = epoch(2026, 6, 1, 0, 0),
            endMillis = epoch(2026, 6, 30, 23, 59),
            zoneId = jakartaZone
        )
        assertTrue(expCsv.startsWith(CsvFormatter.UTF8_BOM))
        assertTrue(expCsv.contains("LAPORAN PENGELUARAN MANAYAM"))
        assertTrue(expCsv.contains("\"Ayam Fillet, Beras & \"\"Minyak\"\"\""))
        assertTrue(expCsv.contains("\"Nota #123\nSudah dicek\""))
        assertTrue(expCsv.contains("TOTAL (1 catatan)"))
        assertTrue(expCsv.contains("450000"))

        val combinedCsv = CsvFormatter.buildFinancialReportCsv(
            report = sampleReport(),
            orders = listOf(sampleOrder()),
            expenses = listOf(sampleExpense()),
            zoneId = jakartaZone
        )
        assertTrue(combinedCsv.startsWith(CsvFormatter.UTF8_BOM))
        assertTrue(combinedCsv.contains("RINGKASAN UNTUNG RUGI"))
        assertTrue(combinedCsv.contains("Untung Bersih,1450000"))
        assertTrue(combinedCsv.contains("PESANAN NANTI / KATERING AKTIF"))
        assertTrue(combinedCsv.contains("Sisa Belum Dibayar (Rp),1000000"))
        assertTrue(combinedCsv.contains("RINCIAN PER ASAL PESANAN"))
        assertTrue(combinedCsv.contains("GoFood,Aplikasi Ojol,10,2000000,400000,1600000,38.55"))
        assertTrue(combinedCsv.contains("MENU PALING LAKU"))
        assertTrue(combinedCsv.contains("PENGELUARAN PER JENIS"))
        assertTrue(combinedCsv.contains("DAFTAR PESANAN"))
        assertTrue(combinedCsv.contains("DAFTAR PENGELUARAN"))
    }

    @Test
    fun parsePackageBullets_respectsParentheses() {
        val bullets = InvoiceTextUtils.parsePackageBullets(
            "Nasi uduk; Ayam bakar (paha, dada), Lalapan segar • - Kerupuk\nSambal terasi"
        )
        assertEquals(
            listOf("Nasi uduk", "Ayam bakar (paha, dada)", "Lalapan segar", "Kerupuk", "Sambal terasi"),
            bullets
        )
    }

    @Test
    fun buildWhatsAppInvoiceMessage_formatsDpAndLunasProperly() {
        val dpMsg = ShareHelper.buildWhatsAppInvoiceMessage(
            order = sampleOrder(),
            storeProfile = sampleStore,
            zoneId = jakartaZone
        )
        assertTrue(dpMsg.contains("*ManaYam*"))
        assertTrue(dpMsg.contains("*PESANAN KATERING*"))
        assertTrue(dpMsg.contains("PO-20260601-007"))
        assertTrue(dpMsg.contains("Jadwal Kirim / Ambil"))
        assertTrue(dpMsg.contains("Isi di Dalam Paket:"))
        assertTrue(dpMsg.contains("- Ayam bakar (paha, dada)"))
        assertTrue(dpMsg.contains("+ Sambal Matah (Rp 5.000)"))
        assertTrue(dpMsg.contains("Uang Muka / Bayar"))
        assertTrue(dpMsg.contains("*SISA YANG HARUS DIBAYAR : Rp 160.000*"))
        assertTrue(dpMsg.contains("BCA 8880001112"))
        assertTrue(dpMsg.contains("Terima kasih sudah pesan di ManaYam!"))

        val paidMsg = ShareHelper.buildWhatsAppInvoiceMessage(
            order = sampleOrder(
                paymentStatus = PaymentStatus.PAID,
                paidAmount = 360_000L,
                payments = listOf(
                    OrderPaymentRecord(1L, 1L, 200_000L, "Transfer BCA", epoch(2026, 6, 1, 10, 0)),
                    OrderPaymentRecord(2L, 1L, 160_000L, "Tunai", epoch(2026, 6, 5, 11, 0))
                )
            ),
            storeProfile = sampleStore,
            zoneId = jakartaZone
        )
        assertTrue(paidMsg.contains("Status Bayar : *SUDAH LUNAS*"))
        assertTrue(paidMsg.contains("Pelunasan"))
        assertFalse(paidMsg.contains("SISA YANG HARUS DIBAYAR"))
        assertFalse(paidMsg.contains("Cara Pembayaran (Transfer):"))
    }
}
