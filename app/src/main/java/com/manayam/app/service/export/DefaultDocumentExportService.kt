package com.manayam.app.service.export

import android.content.Context
import android.net.Uri
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.DocumentExportService
import com.manayam.app.service.invoice.InvoiceImageRenderer
import com.manayam.app.service.invoice.InvoicePdfRenderer
import java.io.File

class DefaultDocumentExportService(
    private val context: Context,
    val shareHelper: ShareHelper = ShareHelper(context),
    private val invoiceImageRenderer: InvoiceImageRenderer = InvoiceImageRenderer(context),
    private val invoicePdfRenderer: InvoicePdfRenderer = InvoicePdfRenderer(context),
    private val csvExporter: ReportCsvExporter = ReportCsvExporter(context)
) : DocumentExportService {

    suspend fun generateOrderInvoicePng(
        order: OrderDetail,
        storeProfile: StoreProfile
    ): File = invoiceImageRenderer.generateOrderInvoicePng(order, storeProfile)

    override suspend fun generateOrderInvoicePdf(
        order: OrderDetail,
        storeProfile: StoreProfile
    ): File = invoicePdfRenderer.generateOrderInvoicePdf(order, storeProfile)

    override suspend fun generateFinancialReportPdf(
        report: FinancialReportSummary,
        storeProfile: StoreProfile
    ): File = invoicePdfRenderer.generateFinancialReportPdf(report, storeProfile)

    override suspend fun exportOrdersCsv(
        orders: List<OrderDetail>,
        startMillis: Long,
        endMillis: Long
    ): File = csvExporter.exportOrdersCsv(orders, startMillis, endMillis)

    override suspend fun exportExpensesCsv(
        expenses: List<ExpenseRecord>,
        startMillis: Long,
        endMillis: Long
    ): File = csvExporter.exportExpensesCsv(expenses, startMillis, endMillis)

    override suspend fun exportFinancialReportCsv(
        report: FinancialReportSummary,
        orders: List<OrderDetail>,
        expenses: List<ExpenseRecord>
    ): File = csvExporter.exportFinancialReportCsv(report, orders, expenses)

    override fun buildWhatsAppInvoiceMessage(
        order: OrderDetail,
        storeProfile: StoreProfile
    ): String = shareHelper.buildWhatsAppInvoiceMessage(order, storeProfile)

    override fun getShareableUri(file: File): Uri = shareHelper.getShareableUri(file)
}
