package com.manayam.app.service.export

import android.content.Context
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.util.Formatters
import com.manayam.app.service.invoice.InvoiceTextUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.ZoneId
import java.util.Locale

/**
 * Pure Kotlin RFC 4180 CSV generator with UTF-8 BOM (`\uFEFF`) for seamless Excel and
 * Google Sheets import with Indonesian headers and totals.
 */
object CsvFormatter {

    const val UTF8_BOM: String = "\uFEFF"
    private const val CRLF: String = "\r\n"

    fun escapeField(value: String): String {
        val needsQuoting = value.any { ch ->
            ch == ',' || ch == '"' || ch == '\r' || ch == '\n'
        }
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun formatRow(fields: List<Any?>): String {
        return fields.joinToString(",") { field ->
            escapeField(field?.toString().orEmpty())
        } + CRLF
    }

    fun buildOrdersCsv(
        orders: List<OrderDetail>,
        startMillis: Long,
        endMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(formatRow(listOf("LAPORAN PESANAN MANAYAM")))
        sb.append(
            formatRow(
                listOf(
                    "Periode",
                    "${Formatters.formatDate(startMillis, zoneId)} s/d ${Formatters.formatDate(endMillis, zoneId)}"
                )
            )
        )
        sb.append(CRLF)
        sb.append(formatOrdersTable(orders, zoneId))
        return sb.toString()
    }

    fun buildExpensesCsv(
        expenses: List<ExpenseRecord>,
        startMillis: Long,
        endMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(formatRow(listOf("LAPORAN PENGELUARAN MANAYAM")))
        sb.append(
            formatRow(
                listOf(
                    "Periode",
                    "${Formatters.formatDate(startMillis, zoneId)} s/d ${Formatters.formatDate(endMillis, zoneId)}"
                )
            )
        )
        sb.append(CRLF)
        sb.append(formatExpensesTable(expenses, zoneId))
        return sb.toString()
    }

    fun buildFinancialReportCsv(
        report: FinancialReportSummary,
        orders: List<OrderDetail>,
        expenses: List<ExpenseRecord>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.append(formatRow(listOf("LAPORAN KEUANGAN GABUNGAN MANAYAM")))
        sb.append(
            formatRow(
                listOf(
                    "Periode",
                    "${Formatters.formatDate(report.startMillis, zoneId)} s/d ${Formatters.formatDate(report.endMillis, zoneId)}"
                )
            )
        )
        sb.append(CRLF)

        // 1. Realized Profit Waterfall
        sb.append(formatRow(listOf("RINGKASAN LABA RUGI TEREALISASI (PESANAN SELESAI)")))
        sb.append(formatRow(listOf("Komponen", "Nominal (Rp)")))
        sb.append(formatRow(listOf("Jumlah Pesanan Selesai", report.completedOrderCount)))
        sb.append(formatRow(listOf("Jumlah Pesanan Dibatalkan", report.cancelledOrderCount)))
        sb.append(formatRow(listOf("Penjualan Kotor", report.grossSales)))
        sb.append(formatRow(listOf("Diskon", -report.totalDiscounts)))
        sb.append(formatRow(listOf("Ongkos Kirim", report.totalDeliveryFees)))
        sb.append(formatRow(listOf("Komisi Platform", -report.totalPlatformFees)))
        sb.append(formatRow(listOf("Pendapatan Bersih (Net Revenue)", report.netRevenue)))
        sb.append(formatRow(listOf("Estimasi HPP", -report.totalEstimatedHpp)))
        sb.append(formatRow(listOf("Laba Kotor", report.grossProfit)))
        sb.append(formatRow(listOf("Total Pengeluaran Operasional", -report.totalExpenses)))
        sb.append(formatRow(listOf("Laba Bersih", report.netProfit)))
        sb.append(CRLF)

        // 2. Separated Active PO Pipeline
        sb.append(formatRow(listOf("PIPELINE PRE-ORDER / KATERING AKTIF (BELUM TEREALISASI)")))
        sb.append(formatRow(listOf("Komponen", "Nilai")))
        sb.append(formatRow(listOf("Jumlah PO Aktif", report.activePreOrderCount)))
        sb.append(formatRow(listOf("Total Nilai PO Aktif (Rp)", report.activePreOrderTotalValue)))
        sb.append(formatRow(listOf("DP Diterima (Rp)", report.activePreOrderDpReceived)))
        sb.append(
            formatRow(listOf("Sisa Piutang PO (Rp)", report.activePreOrderRemainingReceivable))
        )
        sb.append(CRLF)

        // 3. Channel Breakdown
        sb.append(formatRow(listOf("RINCIAN PER KANAL PENJUALAN")))
        sb.append(
            formatRow(
                listOf(
                    "Kanal",
                    "Tipe",
                    "Pesanan Selesai",
                    "Omzet Kotor (Rp)",
                    "Komisi Platform (Rp)",
                    "Omzet Bersih (Rp)",
                    "Porsi (%)"
                )
            )
        )
        report.channelBreakdown.forEach { ch ->
            sb.append(
                formatRow(
                    listOf(
                        ch.channelName,
                        ch.channelType.label,
                        ch.completedOrderCount,
                        ch.grossRevenue,
                        ch.platformFeeTotal,
                        ch.netRevenue,
                        String.format(Locale.US, "%.2f", ch.shareOfNetPct)
                    )
                )
            )
        }
        sb.append(CRLF)

        // 4. Top Menus
        sb.append(formatRow(listOf("MENU TERLARIS")))
        sb.append(
            formatRow(
                listOf(
                    "Nama Menu",
                    "Qty Terjual",
                    "Penjualan Kotor (Rp)",
                    "Est. HPP (Rp)",
                    "Est. Laba Kotor (Rp)"
                )
            )
        )
        report.topMenus.forEach { menu ->
            sb.append(
                formatRow(
                    listOf(
                        menu.menuName,
                        menu.quantitySold,
                        menu.grossSalesAmount,
                        menu.estimatedHppAmount,
                        menu.estimatedGrossProfit
                    )
                )
            )
        }
        sb.append(CRLF)

        // 5. Expenses by Category
        sb.append(formatRow(listOf("PENGELUARAN PER KATEGORI")))
        sb.append(formatRow(listOf("Kategori", "Total (Rp)")))
        report.expensesByCategory.entries.sortedByDescending { it.value }.forEach { (cat, total) ->
            sb.append(formatRow(listOf(cat.label, total)))
        }
        sb.append(CRLF)

        // 6. Detailed Orders & Expenses
        sb.append(formatRow(listOf("DAFTAR PESANAN")))
        sb.append(formatOrdersTable(orders, zoneId))
        sb.append(CRLF)
        sb.append(formatRow(listOf("DAFTAR PENGELUARAN")))
        sb.append(formatExpensesTable(expenses, zoneId))

        return sb.toString()
    }

    private fun formatOrdersTable(
        orders: List<OrderDetail>,
        zoneId: ZoneId
    ): String {
        val sb = StringBuilder()
        sb.append(
            formatRow(
                listOf(
                    "No Pesanan",
                    "Jenis",
                    "Kanal",
                    "Ref Eksternal",
                    "Tanggal Pesan",
                    "Jadwal Kirim",
                    "Nama Pelanggan",
                    "No WA",
                    "Alamat Pengiriman",
                    "Rincian Item",
                    "Subtotal Kotor (Rp)",
                    "Diskon (Rp)",
                    "Ongkir (Rp)",
                    "Total Tagihan (Rp)",
                    "Komisi Platform (Rp)",
                    "Pendapatan Bersih (Rp)",
                    "Est. HPP (Rp)",
                    "Est. Laba Kotor (Rp)",
                    "Sudah Dibayar (Rp)",
                    "Sisa Tagihan (Rp)",
                    "Status Bayar",
                    "Status Pesanan",
                    "Metode Bayar",
                    "Catatan"
                )
            )
        )
        orders.forEach { order ->
            val itemsSummary = order.items.joinToString("; ") { item ->
                val addons = if (item.selectedAddons.isNotEmpty()) {
                    " [${InvoiceTextUtils.formatAddonsSummary(item.selectedAddons)}]"
                } else {
                    ""
                }
                "${item.quantity}x ${item.menuNameSnapshot}$addons"
            }
            sb.append(
                formatRow(
                    listOf(
                        order.orderNumber,
                        order.orderKind.label,
                        order.channelName.ifBlank { order.channelCode },
                        order.externalOrderRef,
                        Formatters.formatDateTime(order.orderDateMillis, zoneId),
                        order.scheduledDueMillis?.let {
                            Formatters.formatDateTime(it, zoneId)
                        }.orEmpty(),
                        order.customerName,
                        order.customerPhone,
                        order.deliveryAddress,
                        itemsSummary,
                        order.grossSubtotal,
                        order.discountAmount,
                        order.deliveryFee,
                        order.totalCustomerBill,
                        order.platformFeeAmount,
                        order.netPayoutAmount,
                        order.totalEstimatedHpp,
                        order.estimatedGrossProfit,
                        order.paidAmount,
                        order.remainingBalance,
                        order.paymentStatus.label,
                        order.fulfillmentStatus.label,
                        order.paymentMethod,
                        order.notes
                    )
                )
            )
        }
        // Totals row
        sb.append(
            formatRow(
                listOf(
                    "TOTAL (${orders.size} pesanan)",
                    "", "", "", "", "", "", "", "", "",
                    orders.sumOf { it.grossSubtotal },
                    orders.sumOf { it.discountAmount },
                    orders.sumOf { it.deliveryFee },
                    orders.sumOf { it.totalCustomerBill },
                    orders.sumOf { it.platformFeeAmount },
                    orders.sumOf { it.netPayoutAmount },
                    orders.sumOf { it.totalEstimatedHpp },
                    orders.sumOf { it.estimatedGrossProfit },
                    orders.sumOf { it.paidAmount },
                    orders.sumOf { it.remainingBalance },
                    "", "", "", ""
                )
            )
        )
        return sb.toString()
    }

    private fun formatExpensesTable(
        expenses: List<ExpenseRecord>,
        zoneId: ZoneId
    ): String {
        val sb = StringBuilder()
        sb.append(
            formatRow(
                listOf(
                    "Tanggal",
                    "Kategori",
                    "Judul",
                    "Nominal (Rp)",
                    "Metode Bayar",
                    "Vendor / Toko",
                    "Catatan"
                )
            )
        )
        expenses.forEach { expense ->
            sb.append(
                formatRow(
                    listOf(
                        Formatters.formatDateTime(expense.expenseDateMillis, zoneId),
                        expense.category.label,
                        expense.title,
                        expense.amount,
                        expense.paymentMethod,
                        expense.vendorName,
                        expense.notes
                    )
                )
            )
        }
        sb.append(
            formatRow(
                listOf(
                    "TOTAL (${expenses.size} transaksi)",
                    "",
                    "",
                    expenses.sumOf { it.amount },
                    "",
                    "",
                    ""
                )
            )
        )
        return sb.toString()
    }
}

class ReportCsvExporter(private val context: Context) {

    private fun exportsDir(): File {
        return File(context.filesDir, "exports").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun exportOrdersCsv(
        orders: List<OrderDetail>,
        startMillis: Long,
        endMillis: Long
    ): File = withContext(Dispatchers.IO) {
        val from = InvoiceTextUtils.formatDateForFile(startMillis)
        val to = InvoiceTextUtils.formatDateForFile(endMillis)
        val file = File(exportsDir(), "pesanan_manayam_${from}_${to}.csv")
        file.writeText(
            text = CsvFormatter.buildOrdersCsv(orders, startMillis, endMillis),
            charset = StandardCharsets.UTF_8
        )
        file
    }

    suspend fun exportExpensesCsv(
        expenses: List<ExpenseRecord>,
        startMillis: Long,
        endMillis: Long
    ): File = withContext(Dispatchers.IO) {
        val from = InvoiceTextUtils.formatDateForFile(startMillis)
        val to = InvoiceTextUtils.formatDateForFile(endMillis)
        val file = File(exportsDir(), "pengeluaran_manayam_${from}_${to}.csv")
        file.writeText(
            text = CsvFormatter.buildExpensesCsv(expenses, startMillis, endMillis),
            charset = StandardCharsets.UTF_8
        )
        file
    }

    suspend fun exportFinancialReportCsv(
        report: FinancialReportSummary,
        orders: List<OrderDetail>,
        expenses: List<ExpenseRecord>
    ): File = withContext(Dispatchers.IO) {
        val from = InvoiceTextUtils.formatDateForFile(report.startMillis)
        val to = InvoiceTextUtils.formatDateForFile(report.endMillis)
        val file = File(exportsDir(), "laporan_keuangan_manayam_${from}_${to}.csv")
        file.writeText(
            text = CsvFormatter.buildFinancialReportCsv(report, orders, expenses),
            charset = StandardCharsets.UTF_8
        )
        file
    }
}
