package com.manayam.app.core.util

import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.RequiredIngredientProjection
import com.manayam.app.core.model.SalesChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class CommissionCalculatorTest {

    private val jakartaZone: ZoneId = ZoneId.of("Asia/Jakarta")

    @Test
    fun `online platform 20 percent commission computes expected fee and net payout`() {
        val result = CommissionCalculator.calculate(
            grossSubtotal = 150_000L,
            commissionPct = 20.0
        )

        assertEquals(150_000L, result.customerTotalBill)
        assertEquals(150_000L, result.commissionBaseAmount)
        assertEquals(30_000L, result.estimatedCommissionFee)
        assertEquals(30_000L, result.platformFeeAmount)
        assertEquals(120_000L, result.calculatedNetPayout)
        assertEquals(120_000L, result.netPayoutAmount)
        assertFalse(result.isNetManualOverride)
    }

    @Test
    fun `commission applies to post-discount food base and excludes merchant delivery fee`() {
        val result = CommissionCalculator.calculate(
            grossSubtotal = 200_000L,
            discountAmount = 25_000L,
            deliveryFee = 15_000L,
            commissionPct = 20.0
        )

        // Post-discount food base: 175.000 -> 20% commission = 35.000
        // Customer bill: 175.000 + 15.000 = 190.000
        // Net payout: 190.000 - 35.000 = 155.000
        assertEquals(175_000L, result.commissionBaseAmount)
        assertEquals(190_000L, result.customerTotalBill)
        assertEquals(35_000L, result.estimatedCommissionFee)
        assertEquals(35_000L, result.platformFeeAmount)
        assertEquals(155_000L, result.netPayoutAmount)
        assertFalse(result.isNetManualOverride)
    }

    @Test
    fun `direct catering order with zero commission includes delivery fee and discount`() {
        val result = CommissionCalculator.calculate(
            grossSubtotal = 1_250_000L,
            discountAmount = 50_000L,
            deliveryFee = 30_000L,
            commissionPct = 0.0
        )

        assertEquals(1_230_000L, result.customerTotalBill)
        assertEquals(0L, result.estimatedCommissionFee)
        assertEquals(0L, result.platformFeeAmount)
        assertEquals(1_230_000L, result.netPayoutAmount)
        assertFalse(result.isNetManualOverride)
    }

    @Test
    fun `manual net payout override supersedes calculated net and updates effective platform fee`() {
        val result = CommissionCalculator.calculate(
            grossSubtotal = 100_000L,
            commissionPct = 20.0,
            manualNetOverride = 77_800L
        )

        assertTrue(result.isNetManualOverride)
        assertEquals(100_000L, result.customerTotalBill)
        assertEquals(20_000L, result.estimatedCommissionFee)
        assertEquals(80_000L, result.calculatedNetPayout)
        assertEquals(77_800L, result.netPayoutAmount)
        assertEquals(22_200L, result.platformFeeAmount)
    }

    @Test
    fun `discount exceeding subtotal clamps customer bill and payout safely to zero`() {
        val result = CommissionCalculator.calculate(
            grossSubtotal = 40_000L,
            discountAmount = 60_000L,
            commissionPct = 20.0
        )

        assertEquals(0L, result.commissionBaseAmount)
        assertEquals(0L, result.customerTotalBill)
        assertEquals(0L, result.platformFeeAmount)
        assertEquals(0L, result.netPayoutAmount)
    }

    @Test
    fun `suggestMarkedUpPrice and derivePaymentStatus work accurately`() {
        // Target Rp 20.000 net with 20% commission -> Rp 25.000 gross
        assertEquals(
            25_000L,
            CommissionCalculator.suggestMarkedUpPrice(targetNetPrice = 20_000L, commissionPct = 20.0)
        )
        // Target Rp 18.000 net with 20% commission -> 22.500 gross
        assertEquals(
            22_500L,
            CommissionCalculator.suggestMarkedUpPrice(targetNetPrice = 18_000L, commissionPct = 20.0)
        )

        assertEquals(PaymentStatus.UNPAID, CommissionCalculator.derivePaymentStatus(500_000L, 0L))
        assertEquals(PaymentStatus.DP_PARTIAL, CommissionCalculator.derivePaymentStatus(500_000L, 150_000L))
        assertEquals(PaymentStatus.PAID, CommissionCalculator.derivePaymentStatus(500_000L, 500_000L))
        assertEquals(PaymentStatus.PAID, CommissionCalculator.derivePaymentStatus(500_000L, 550_000L))
    }

    @Test
    fun `menuItem priceForChannel and ingredient shortage projections resolve accurately`() {
        val goFood = SalesChannel(id = 1L, code = "GOFOOD", name = "GoFood", type = ChannelType.ONLINE_PLATFORM)
        val whatsapp = SalesChannel(id = 4L, code = "WHATSAPP", name = "WhatsApp", type = ChannelType.DIRECT)
        val menu = MenuItem(
            id = 10L,
            name = "Paket Ayam Bakar Madu",
            isPackage = true,
            packageContents = "Ayam Bakar, Nasi, Lalapan, Sambal",
            basePrice = 24_000L,
            hppCost = 13_500L,
            channelPrices = mapOf("GOFOOD" to 30_000L)
        )

        assertEquals(30_000L, menu.priceForChannel(goFood))
        assertEquals(24_000L, menu.priceForChannel(whatsapp))

        val projection = RequiredIngredientProjection(
            stockItemId = 1L,
            stockItemName = "Ayam Potong",
            unit = "ekor",
            requiredQty = 25.0,
            availableQty = 10.5,
            costPerUnit = 38_000L
        )
        assertEquals(14.5, projection.shortageQty, 0.0001)
        assertTrue(projection.isShortage)
        assertEquals(551_000L, projection.estimatedPurchaseCost)
    }

    @Test
    fun `rupiah formatter and parser format Indonesian currency consistently`() {
        assertEquals("Rp 125.000", Formatters.formatRupiah(125_000L))
        assertEquals("Rp 0", Formatters.formatRupiah(0L))
        assertEquals("Rp 1.450.750", Formatters.formatRupiah(1_450_750L))
        assertEquals("-Rp 25.000", Formatters.formatRupiah(-25_000L))
        assertEquals("125.000", Formatters.formatRupiah(125_000L, withPrefix = false))
        assertEquals(125_000L, Formatters.parseRupiahDigits("Rp 125.000"))
        assertEquals(0L, Formatters.parseRupiahDigits(""))
    }

    @Test
    fun `whatsapp phone normalizer handles 08, +62, +620, and bare 8 prefixes`() {
        assertEquals("6281234567890", Formatters.normalizeWhatsAppPhone("0812-3456-7890"))
        assertEquals("6281234567890", Formatters.normalizeWhatsAppPhone("+62 812 3456 7890"))
        assertEquals("6281234567890", Formatters.normalizeWhatsAppPhone("+62 0812-3456-7890"))
        assertEquals("6285711223344", Formatters.normalizeWhatsAppPhone("85711223344"))
        assertEquals("", Formatters.normalizeWhatsAppPhone("   "))

        assertNull(Formatters.buildWhatsAppUrl(""))
        assertEquals(
            "https://wa.me/6281234567890?text=Halo%20Kak",
            Formatters.buildWhatsAppUrl("0812-3456-7890", "Halo Kak")
        )
    }

    @Test
    fun `date and month boundary helpers compute accurate epoch millis in Jakarta timezone`() {
        val sampleMillis = LocalDateTime.of(2026, 12, 19, 14, 35, 10)
            .atZone(jakartaZone)
            .toInstant()
            .toEpochMilli()

        val expectedStartDay = LocalDate.of(2026, 12, 19)
            .atStartOfDay(jakartaZone)
            .toInstant()
            .toEpochMilli()
        val expectedEndDay = LocalDate.of(2026, 12, 20)
            .atStartOfDay(jakartaZone)
            .toInstant()
            .toEpochMilli() - 1L

        assertEquals(expectedStartDay, Formatters.startOfDayMillis(sampleMillis, jakartaZone))
        assertEquals(expectedEndDay, Formatters.endOfDayMillis(sampleMillis, jakartaZone))
        assertTrue(Formatters.endOfDayMillis(sampleMillis, jakartaZone) - expectedStartDay == 86_400_000L - 1L)

        val ym = YearMonth.of(2026, 2)
        val febStart = Formatters.startOfMonthMillis(ym, jakartaZone)
        val febEnd = Formatters.endOfMonthMillis(ym, jakartaZone)
        val expectedFebEnd = LocalDate.of(2026, 3, 1)
            .atStartOfDay(jakartaZone)
            .toInstant()
            .toEpochMilli() - 1L

        assertEquals(
            LocalDate.of(2026, 2, 1).atStartOfDay(jakartaZone).toInstant().toEpochMilli(),
            febStart
        )
        assertEquals(expectedFebEnd, febEnd)
    }
}
