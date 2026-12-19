package com.manayam.app.data.repository

import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.util.CommissionCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class OrderLedgerLogicTest {

    @Test
    fun resolveDailyRecapPaidAmount_keepsEditedBillPaidAndClampsBounds() {
        val upwardPaid = OrderRepositoryImpl.resolveDailyRecapPaidAmount(
            initialPaidAmount = 75_000L,
            customerTotalBill = 75_000L
        )
        assertEquals(75_000L, upwardPaid)
        assertEquals(PaymentStatus.PAID, CommissionCalculator.derivePaymentStatus(75_000L, upwardPaid))

        val clampedOverpay = OrderRepositoryImpl.resolveDailyRecapPaidAmount(
            initialPaidAmount = 90_000L,
            customerTotalBill = 50_000L
        )
        assertEquals(50_000L, clampedOverpay)
        assertEquals(PaymentStatus.PAID, CommissionCalculator.derivePaymentStatus(50_000L, clampedOverpay))

        assertEquals(
            0L,
            OrderRepositoryImpl.resolveDailyRecapPaidAmount(initialPaidAmount = -5_000L, customerTotalBill = 50_000L)
        )
        assertEquals(
            0L,
            OrderRepositoryImpl.resolveDailyRecapPaidAmount(initialPaidAmount = 10_000L, customerTotalBill = 0L)
        )
    }

    @Test
    fun computeStockDeduction_sufficientStockLogsFullDeduction() {
        val result = OrderRepositoryImpl.computeStockDeduction(currentQty = 10.0, requestedQty = 4.5)
        assertEquals(5.5, result.newBalance, 1e-9)
        assertEquals(4.5, result.actualDeducted, 1e-9)
        assertEquals(0.0, result.shortfall, 1e-9)
        assertEquals(-4.5, result.movementDelta, 1e-9)
    }

    @Test
    fun computeStockDeduction_shortfallLogsOnlyActualDeductedToPreventPhantomRestore() {
        val result = OrderRepositoryImpl.computeStockDeduction(currentQty = 3.0, requestedQty = 5.0)
        assertEquals(0.0, result.newBalance, 1e-9)
        assertEquals(3.0, result.actualDeducted, 1e-9)
        assertEquals(2.0, result.shortfall, 1e-9)
        assertEquals(-3.0, result.movementDelta, 1e-9)

        // Simulates restoreOrderStockLocked summing abs(OUT_SALE.deltaQty).
        val restoredBalance = result.newBalance + abs(result.movementDelta)
        assertEquals(3.0, restoredBalance, 1e-9)
    }

    @Test
    fun computeStockDeduction_zeroStockLogsZeroDeltaWithoutNegativeZero() {
        val result = OrderRepositoryImpl.computeStockDeduction(currentQty = 0.0, requestedQty = 5.0)
        assertEquals(0.0, result.newBalance, 1e-9)
        assertEquals(0.0, result.actualDeducted, 1e-9)
        assertEquals(5.0, result.shortfall, 1e-9)
        assertEquals(0.0.toRawBits(), result.movementDelta.toRawBits())
    }
}
