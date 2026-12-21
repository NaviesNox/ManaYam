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
                    "Tanggal",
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
                    "Tanggal",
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
        sb.append(formatRow(listOf("LAPORAN UANG MANAYAM")))
        sb.append(
            formatRow(
                listOf(
                    "Tanggal",
                    "${Formatters.formatDate(report.startMillis, zoneId)} s/d ${Formatters.formatDate(report.endMillis, zoneId)}"
                )
            )
        )
        sb.append(CRLF)

        // 1. Realized Profit Waterfall
        sb.append(formatRow(listOf("RINGKASAN UNTUNG RUGI (PESANAN SUDAH SELESAI)")))
        sb.append(formatRow(listOf("Keterangan", "Nominal (Rp)")))
        sb.append(formatRow(listOf("Jumlah Pesanan Selesai", report.completedOrderCount)))
        sb.append(formatRow(listOf("Jumlah Pesanan Dibatalkan", report.cancelledOrderCount)))
        sb.append(formatRow(listOf("Total Jualan", report.grossSales)))
        sb.append(formatRow(listOf("Potongan Harga", -report.totalDiscounts)))
        sb.append(formatRow(listOf("Ongkos Kirim", report.totalDeliveryFees)))
        sb.append(formatRow(listOf("Potongan Aplikasi", -report.totalPlatformFees)))
        sb.append(formatRow(listOf("Uang Bersih Masuk", report.netRevenue)))
        sb.append(formatRow(listOf("Modal Bahan", -report.totalEstimatedHpp)))
        sb.append(formatRow(listOf("Untung Sebelum Biaya", report.grossProfit)))
        sb.append(formatRow(listOf("Total Belanja & Biaya", -report.totalExpenses)))
        sb.append(formatRow(listOf("Untung Bersih", report.netProfit)))
        sb.append(CRLF)

        // 2. Separated Active Pre-Order / Catering List
        sb.append(formatRow(listOf("PESANAN NANTI / KATERING AKTIF (BELUM SELESAI)")))
        sb.append(formatRow(listOf("Keterangan", "Nilai")))
        sb.append(formatRow(listOf("Jumlah Pesanan Aktif", report.activePreOrderCount)))
        sb.append(formatRow(listOf("Total Harga Pesanan Aktif (Rp)", report.activePreOrderTotalValue)))
        sb.append(formatRow(listOf("Uang DP Masuk (Rp)", report.activePreOrderDpReceived)))
        sb.append(
            formatRow(listOf("Sisa Belum Dibayar (Rp)", report.activePreOrderRemainingReceivable))
        )
        sb.append(CRLF)

        // 3. Channel Breakdown
        sb.append(formatRow(listOf("RINCIAN PER ASAL PESANAN")))
        sb.append(
            formatRow(
                listOf(
                    "Asal Pesanan",
                    "Jenis",
                    "Pesanan Selesai",
                    "Total Jualan (Rp)",
                    "Potongan Aplikasi (Rp)",
                    "Uang Bersih Masuk (Rp)",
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
        sb.append(formatRow(listOf("MENU PALING LAKU")))
        sb.append(
            formatRow(
                listOf(
                    "Nama Menu",
                    "Jumlah Terjual",
                    "Total Jualan (Rp)",
                    "Modal Bahan (Rp)",
                    "Untung Sebelum Biaya (Rp)"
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
        sb.append(formatRow(listOf("PENGELUARAN PER JENIS")))
        sb.append(formatRow(listOf("Jenis Pengeluaran", "Total (Rp)")))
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
                    "Asal Pesanan",
                    "No. Pesanan Aplikasi",
                    "Tanggal Pesan",
                    "Jadwal Kirim / Ambil",
                    "Nama Pelanggan",
                    "No WA",
                    "Alamat Kirim",
                    "Isi Pesanan",
                    "Total Jualan (Rp)",
                    "Potongan Harga (Rp)",
                    "Ongkos Kirim (Rp)",
                    "Total Bayar (Rp)",
                    "Potongan Aplikasi (Rp)",
                    "Uang Bersih Masuk (Rp)",
                    "Modal Bahan (Rp)",
                    "Untung Sebelum Biaya (Rp)",
                    "Uang Masuk (Rp)",
                    "Sisa Bayar (Rp)",
                    "Status Bayar",
                    "Status Pesanan",
                    "Cara Bayar",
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
                    "Jenis Pengeluaran",
                    "Nama Pengeluaran",
                    "Nominal (Rp)",
                    "Cara Bayar",
                    "Nama Toko / Penjual",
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
                    "TOTAL (${expenses.size} catatan)",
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
