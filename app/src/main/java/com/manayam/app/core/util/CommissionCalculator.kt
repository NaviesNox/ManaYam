package com.manayam.app.core.util

import com.manayam.app.core.model.CommissionResult
import com.manayam.app.core.model.PaymentStatus
import kotlin.math.ceil
import kotlin.math.round

object CommissionCalculator {

    /**
     * Computes customer total bill, estimated platform commission fee, effective platform fee,
     * and merchant net payout in Rupiah (`Long`).
     *
     * - Platform commission percentage ([commissionPct], 0..100) is calculated on the
     *   post-discount food base `(grossSubtotal - discountAmount).coerceAtLeast(0L)`.
     * - Customer total bill is `(grossSubtotal - discountAmount + deliveryFee).coerceAtLeast(0L)`.
     * - When [manualNetOverride] is non-null, `isNetManualOverride` is `true`, `netPayoutAmount`
     *   uses the overridden payout, and `platformFeeAmount` reflects the actual deduction
     *   `(customerTotalBill - netPayoutAmount).coerceAtLeast(0L)` while preserving
     *   `estimatedCommissionFee` for comparison.
     */
    fun calculate(
        grossSubtotal: Long,
        commissionPct: Double = 0.0,
        discountAmount: Long = 0L,
        deliveryFee: Long = 0L,
        manualNetOverride: Long? = null
    ): CommissionResult {
        val safeGross = grossSubtotal.coerceAtLeast(0L)
        val safeDiscount = discountAmount.coerceAtLeast(0L)
        val safeDelivery = deliveryFee.coerceAtLeast(0L)
        val clampedPct = commissionPct.coerceIn(0.0, 100.0)

        val commissionBaseAmount = (safeGross - safeDiscount).coerceAtLeast(0L)
        val customerTotalBill = (safeGross - safeDiscount + safeDelivery).coerceAtLeast(0L)
        val estimatedCommissionFee = round(commissionBaseAmount * (clampedPct / 100.0)).toLong()
        val calculatedNetPayout = (customerTotalBill - estimatedCommissionFee).coerceAtLeast(0L)

        val isOverride = manualNetOverride != null
        val finalNetPayout = manualNetOverride?.coerceAtLeast(0L) ?: calculatedNetPayout
        val effectivePlatformFee = if (isOverride) {
            (customerTotalBill - finalNetPayout).coerceAtLeast(0L)
        } else {
            estimatedCommissionFee
        }

        return CommissionResult(
            grossSubtotal = safeGross,
            discountAmount = safeDiscount,
            deliveryFee = safeDelivery,
            customerTotalBill = customerTotalBill,
            commissionBaseAmount = commissionBaseAmount,
            commissionPct = clampedPct,
            estimatedCommissionFee = estimatedCommissionFee,
            platformFeeAmount = effectivePlatformFee,
            calculatedNetPayout = calculatedNetPayout,
            netPayoutAmount = finalNetPayout,
            isNetManualOverride = isOverride
        )
    }

    /**
     * Suggests a marked-up platform selling price so the merchant retains at least [targetNetPrice]
     * after [commissionPct]% deduction, rounded up to [roundUpToNearest] Rupiah (default Rp 500).
     */
    fun suggestMarkedUpPrice(
        targetNetPrice: Long,
        commissionPct: Double,
        roundUpToNearest: Long = 500L
    ): Long {
        val safeTarget = targetNetPrice.coerceAtLeast(0L)
        val clampedPct = commissionPct.coerceIn(0.0, 99.0)
        if (safeTarget == 0L || clampedPct == 0.0) return safeTarget

        val rawPrice = safeTarget.toDouble() / (1.0 - clampedPct / 100.0)
        val step = roundUpToNearest.coerceAtLeast(1L)
        return (ceil(rawPrice / step.toDouble()) * step).toLong()
    }

    /**
     * Derives [PaymentStatus] from [totalBill] and cumulative [paidAmount].
     */
    fun derivePaymentStatus(totalBill: Long, paidAmount: Long): PaymentStatus {
        if (totalBill <= 0L) return PaymentStatus.PAID
        if (paidAmount <= 0L) return PaymentStatus.UNPAID
        return if (paidAmount >= totalBill) PaymentStatus.PAID else PaymentStatus.DP_PARTIAL
    }
}
