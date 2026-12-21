package com.manayam.app.service.export

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.util.Formatters
import com.manayam.app.service.invoice.InvoiceTextUtils
import java.io.File
import java.time.ZoneId

class ShareHelper(private val context: Context) {

    fun getShareableUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun buildWhatsAppInvoiceMessage(
        order: OrderDetail,
        storeProfile: StoreProfile
    ): String {
        return Companion.buildWhatsAppInvoiceMessage(order, storeProfile)
    }

    /**
     * Shares [file] via Android's share sheet, optionally targeting [preferredPackage] first.
     * Falls back cleanly to the system chooser if the preferred app is unavailable.
     */
    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        title: String,
        preferredPackage: String? = null
    ): Boolean {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            clipData = ClipData.newUri(context.contentResolver, title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        if (!preferredPackage.isNullOrBlank() && isPackageInstalled(context, preferredPackage)) {
            val targeted = Intent(baseIntent).apply {
                setPackage(preferredPackage)
            }
            if (tryStartActivity(context, targeted)) {
                return true
            }
        }

        val chooser = Intent.createChooser(baseIntent, title).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return tryStartActivity(context, chooser)
    }

    /**
     * Shares [file] directly to WhatsApp (or WhatsApp Business), optionally pre-filling [message]
     * and targeting [phone]. Falls back gracefully to the system chooser if WhatsApp is not installed.
     */
    fun shareToWhatsApp(
        context: Context,
        file: File,
        mimeType: String,
        phone: String? = null,
        message: String? = null
    ): Boolean {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val normalizedPhone = phone?.let { Formatters.normalizeWhatsAppPhone(it) }.orEmpty()
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (!message.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, message)
            }
            if (normalizedPhone.isNotBlank()) {
                putExtra("jid", "$normalizedPhone@s.whatsapp.net")
            }
            clipData = ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val whatsAppPackage = findInstalledWhatsAppPackage(context)
        if (whatsAppPackage != null) {
            val waIntent = Intent(baseIntent).apply {
                setPackage(whatsAppPackage)
            }
            if (tryStartActivity(context, waIntent)) {
                return true
            }
        }

        val chooser = Intent.createChooser(baseIntent, "Kirim Nota / Dokumen").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return tryStartActivity(context, chooser)
    }

    /**
     * Opens a WhatsApp chat deep-link (`https://wa.me/...`) with an optional pre-filled message.
     */
    fun openWhatsAppChat(
        context: Context,
        phone: String,
        message: String = ""
    ): Boolean {
        val url = Formatters.buildWhatsAppUrl(phone, message) ?: return false
        val uri = Uri.parse(url)
        val whatsAppPackage = findInstalledWhatsAppPackage(context)
        if (whatsAppPackage != null) {
            val targeted = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(whatsAppPackage)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (tryStartActivity(context, targeted)) {
                return true
            }
        }

        val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return tryStartActivity(context, fallback)
    }

    private fun findInstalledWhatsAppPackage(context: Context): String? {
        return when {
            isPackageInstalled(context, WHATSAPP_PACKAGE) -> WHATSAPP_PACKAGE
            isPackageInstalled(context, WHATSAPP_BUSINESS_PACKAGE) -> WHATSAPP_BUSINESS_PACKAGE
            else -> null
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        const val WHATSAPP_PACKAGE: String = "com.whatsapp"
        const val WHATSAPP_BUSINESS_PACKAGE: String = "com.whatsapp.w4b"

        /**
         * Pure Kotlin formatter for WhatsApp invoice messages in warm, clear Indonesian.
         */
        fun buildWhatsAppInvoiceMessage(
            order: OrderDetail,
            storeProfile: StoreProfile,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): String {
            val sb = StringBuilder()
            val storeName = storeProfile.storeName.ifBlank { "ManaYam" }
            val docHeader = if (order.orderKind == OrderKind.PRE_ORDER) {
                "🧾 *PESANAN KATERING*"
            } else {
                "🧾 *NOTA TAGIHAN*"
            }

            sb.appendLine("*$storeName*")
            if (storeProfile.tagline.isNotBlank()) {
                sb.appendLine("_${storeProfile.tagline}_")
            }
            sb.appendLine("------------------------")
            sb.appendLine(docHeader)
            sb.appendLine("No. Pesanan : *${order.orderNumber}*")
            sb.appendLine("📅 Tanggal : ${Formatters.formatDateTime(order.orderDateMillis, zoneId)}")
            if (order.channelName.isNotBlank()) {
                sb.appendLine("Asal Pesanan : ${order.channelName}")
            }
            if (order.orderKind == OrderKind.PRE_ORDER && order.scheduledDueMillis != null) {
                sb.appendLine(
                    "📅 Jadwal Kirim / Ambil : *${Formatters.formatDateTime(order.scheduledDueMillis, zoneId)}*"
                )
            }
            if (order.fulfillmentStatus == FulfillmentStatus.CANCELLED) {
                sb.appendLine("⚠️ Status : *DIBATALKAN*")
            }
            if (order.customerName.isNotBlank()) {
                sb.appendLine("Pelanggan : ${order.customerName}")
            }
            if (order.deliveryAddress.isNotBlank()) {
                sb.appendLine("📍 Alamat : ${order.deliveryAddress}")
            }

            sb.appendLine()
            sb.appendLine("🍱 *Rincian Pesanan:*")
            order.items.forEach { item ->
                val pkgTag = if (item.isPackageSnapshot) " (Paket)" else ""
                sb.appendLine(
                    "• ${item.quantity}x ${item.menuNameSnapshot}$pkgTag — " +
                        Formatters.formatRupiah(item.lineSubtotal)
                )
                if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                    sb.appendLine("   _Isi di Dalam Paket:_")
                    InvoiceTextUtils.parsePackageBullets(item.packageContentsSnapshot).forEach { bullet ->
                        sb.appendLine("   - $bullet")
                    }
                }
                item.selectedAddons.forEach { addon ->
                    sb.appendLine("   ${InvoiceTextUtils.formatAddonLine(addon)}")
                }
                if (item.notes.isNotBlank()) {
                    sb.appendLine("   _Catatan: ${item.notes}_")
                }
            }

            sb.appendLine()
            sb.appendLine("Total Jualan : ${Formatters.formatRupiah(order.grossSubtotal)}")
            if (order.discountAmount > 0L) {
                sb.appendLine("Potongan Harga : -${Formatters.formatRupiah(order.discountAmount)}")
            }
            if (order.deliveryFee > 0L) {
                sb.appendLine("Ongkos Kirim : ${Formatters.formatRupiah(order.deliveryFee)}")
            }
            sb.appendLine("💰 *TOTAL BAYAR : ${Formatters.formatRupiah(order.totalCustomerBill)}*")

            val sortedPayments = order.payments.sortedBy { it.paidAt }
            if (sortedPayments.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("💰 *Uang Masuk (DP / Bayar):*")
                sortedPayments.forEachIndexed { idx, payment ->
                    val label = InvoiceTextUtils.buildPaymentLabel(
                        index = idx,
                        totalCount = sortedPayments.size,
                        order = order,
                        payment = payment
                    )
                    sb.appendLine(
                        "• $label (${Formatters.formatDate(payment.paidAt, zoneId)}, " +
                            "${payment.paymentMethod}): ${Formatters.formatRupiah(payment.amount)}"
                    )
                }
            } else if (order.paidAmount > 0L) {
                sb.appendLine("Uang Masuk (DP / Bayar) : ${Formatters.formatRupiah(order.paidAmount)}")
            }

            sb.appendLine()
            val isPaid = order.remainingBalance == 0L && order.paymentStatus == PaymentStatus.PAID
            if (isPaid) {
                sb.appendLine("✅ Status Bayar : *SUDAH LUNAS*")
            } else {
                sb.appendLine("⚠️ Status Bayar : ${order.paymentStatus.label}")
                sb.appendLine(
                    "*SISA YANG HARUS DIBAYAR : ${Formatters.formatRupiah(order.remainingBalance)}*"
                )
            }

            if (order.notes.isNotBlank()) {
                sb.appendLine()
                sb.appendLine("Catatan: ${order.notes}")
            }

            if (!isPaid && storeProfile.bankPaymentInfo.isNotBlank()) {
                sb.appendLine()
                sb.appendLine("🏦 *Cara Pembayaran (Transfer):*")
                sb.appendLine(storeProfile.bankPaymentInfo.trim())
            }

            sb.appendLine()
            val footer = storeProfile.receiptFooterNote.ifBlank { "Terima kasih atas pesanan Anda!" }
            sb.append(footer.trim())
            return sb.toString()
        }
    }
}
