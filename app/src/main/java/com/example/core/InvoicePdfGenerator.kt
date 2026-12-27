package com.example.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.model.BrandingMode
import com.example.data.model.Business
import com.example.data.model.Order
import com.example.data.model.PaymentGatewayProvider
import com.example.ui.theme.ReplyPilotLightGreen
import com.example.ui.theme.ReplyPilotPrimaryGreen
import com.example.ui.theme.ReplyPilotSidebarDark
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DownloadPdfResult(
    val success: Boolean,
    val fileName: String,
    val displayPath: String,
    val contentUri: Uri? = null,
    val errorMessage: String? = null
)

object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595  // A4 width in 72 dpi points
    private const val PAGE_HEIGHT = 842 // A4 height in 72 dpi points
    private const val MARGIN = 36f

    fun buildFileName(business: Business, order: Order): String {
        val docPrefix = if (order.outstandingKobo <= 0L) "Receipt" else "Invoice"
        val cleanBiz = business.name.replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_').take(18).ifBlank { "ReplyPilot" }
        val cleanOrd = order.orderNumber.replace(Regex("[^a-zA-Z0-9_-]+"), "_")
        return "${cleanBiz}_${docPrefix}_${cleanOrd}.pdf"
    }

    fun generatePdfBytes(context: Context, business: Business, order: Order): ByteArray {
        val document = PdfDocument()
        return try {
            renderIntoPdfDocument(context, business, order, document)
            ByteArrayOutputStream().use { out ->
                document.writeTo(out)
                out.toByteArray()
            }
        } catch (_: IllegalStateException) {
            generatePureKotlinFallbackPdfBytes(business, order)
        } catch (_: UnsatisfiedLinkError) {
            generatePureKotlinFallbackPdfBytes(business, order)
        } finally {
            runCatching { document.close() }
        }
    }

    suspend fun savePdfToCacheForShare(
        context: Context,
        business: Business,
        order: Order
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "invoices").apply { if (!exists()) mkdirs() }
        val outFile = File(dir, buildFileName(business, order))
        val bytes = generatePdfBytes(context, business, order)
        FileOutputStream(outFile).use { it.write(bytes) }
        outFile
    }

    suspend fun downloadPdfToDeviceDownloads(
        context: Context,
        business: Business,
        order: Order
    ): DownloadPdfResult = withContext(Dispatchers.IO) {
        val fileName = buildFileName(business, order)
        return@withContext try {
            val bytes = generatePdfBytes(context, business, order)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ReplyPilot")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    return@withContext DownloadPdfResult(
                        success = true,
                        fileName = fileName,
                        displayPath = "Downloads/ReplyPilot/$fileName",
                        contentUri = uri
                    )
                }
            }

            // Fallback for API 24-28 or Robolectric environments without MediaStore insert support
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "invoices")
            val targetDir = File(baseDir, "ReplyPilot").apply { if (!exists()) mkdirs() }
            val outFile = File(targetDir, fileName)
            FileOutputStream(outFile).use { it.write(bytes) }
            val uri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }.getOrElse { Uri.fromFile(outFile) }
            DownloadPdfResult(
                success = true,
                fileName = fileName,
                displayPath = outFile.absolutePath,
                contentUri = uri
            )
        } catch (e: Exception) {
            DownloadPdfResult(
                success = false,
                fileName = fileName,
                displayPath = "",
                errorMessage = e.localizedMessage ?: "Unable to save PDF receipt."
            )
        }
    }

    fun printInvoiceOrReceipt(context: Context, business: Business, order: Order): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = "${business.name} ${if (order.outstandingKobo <= 0L) "Receipt" else "Invoice"} ${order.orderNumber}"
        val adapter = InvoicePrintDocumentAdapter(
            context = context.applicationContext,
            business = business,
            order = order,
            fileName = buildFileName(business, order)
        )
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
        return true
    }

    internal fun renderIntoPdfDocument(
        context: Context,
        business: Business,
        order: Order,
        doc: PdfDocument
    ) {
        val isReceipt = order.outstandingKobo <= 0L
        val cur = business.currency.ifBlank { "₦" }
        val items = order.parsedItems()

        val useCustom = business.brandingModeEnum() != BrandingMode.DEFAULT
        val primaryArgb = if (useCustom) {
            LogoBrandingEngine.parseHexColor(business.brandPrimaryHex, ReplyPilotPrimaryGreen).toArgb()
        } else {
            ReplyPilotPrimaryGreen.toArgb()
        }
        val secondaryArgb = if (useCustom) {
            LogoBrandingEngine.parseHexColor(business.brandSecondaryHex, ReplyPilotSidebarDark).toArgb()
        } else {
            ReplyPilotSidebarDark.toArgb()
        }
        val accentArgb = if (useCustom) {
            LogoBrandingEngine.parseHexColor(business.brandAccentHex, ReplyPilotLightGreen).toArgb()
        } else {
            ReplyPilotLightGreen.toArgb()
        }

        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = android.graphics.Color.rgb(218, 226, 222)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(215, 255, 255, 255)
            textSize = 9.5f
        }
        val sectionLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(28, 37, 34)
            textSize = 10f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 28, 25)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(96, 112, 106)
            textSize = 9f
        }

        // Top Branded Header Banner
        fillPaint.color = secondaryArgb
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 92f),
            12f, 12f, fillPaint
        )

        var textStartX = MARGIN + 18f
        val logoBitmap = loadLogoBitmap(context, business.logoUrl)
        if (logoBitmap != null) {
            val logoRect = RectF(MARGIN + 16f, MARGIN + 18f, MARGIN + 72f, MARGIN + 74f)
            canvas.drawBitmap(logoBitmap, null, logoRect, null)
            logoBitmap.recycle()
            textStartX = MARGIN + 84f
        }

        canvas.drawText(business.name.take(32), textStartX, MARGIN + 34f, titlePaint)
        canvas.drawText(
            "${business.category} · ${business.state ?: "Nigeria"}",
            textStartX,
            MARGIN + 51f,
            subHeaderWhite
        )
        val contactLine = listOfNotNull(
            business.whatsappNumber?.takeIf { it.isNotBlank() },
            business.address?.takeIf { it.isNotBlank() }?.take(38)
        ).joinToString(" · ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, textStartX, MARGIN + 67f, subHeaderWhite)
        }

        // Document Type Badge on right side of header
        val docTitle = if (isReceipt) "OFFICIAL RECEIPT" else "INVOICE"
        fillPaint.color = primaryArgb
        val badgeRect = RectF(PAGE_WIDTH - MARGIN - 134f, MARGIN + 18f, PAGE_WIDTH - MARGIN - 16f, MARGIN + 44f)
        canvas.drawRoundRect(badgeRect, 8f, 8f, fillPaint)
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 10f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(docTitle, badgeRect.centerX(), badgeRect.centerY() + 3.5f, badgeTextPaint)
        subHeaderWhite.textAlign = Paint.Align.RIGHT
        canvas.drawText(order.orderNumber, PAGE_WIDTH - MARGIN - 16f, MARGIN + 61f, subHeaderWhite)
        canvas.drawText(DateFormatters.formatDateOnly(order.createdAt), PAGE_WIDTH - MARGIN - 16f, MARGIN + 75f, subHeaderWhite)
        subHeaderWhite.textAlign = Paint.Align.LEFT

        var y = MARGIN + 112f

        // Billed To & Payment Meta Two-Column Card
        fillPaint.color = android.graphics.Color.rgb(246, 249, 247)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, fillPaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, strokePaint)

        canvas.drawText("BILLED TO", MARGIN + 12f, y + 18f, sectionLabelPaint)
        canvas.drawText(order.customerName.take(36), MARGIN + 12f, y + 34f, bodyBoldPaint)
        canvas.drawText(order.customerPhone ?: "-", MARGIN + 12f, y + 48f, mutedPaint)

        val rightColX = PAGE_WIDTH / 2f + 16f
        canvas.drawText("PAYMENT & DISPATCH", rightColX, y + 18f, sectionLabelPaint)
        canvas.drawText(
            "${order.paymentStatusEnum().label} · ${order.paymentMethodEnum().label}",
            rightColX,
            y + 34f,
            bodyBoldPaint
        )
        val delText = listOfNotNull(
            order.deliveryAddress?.takeIf { it.isNotBlank() }?.take(34),
            order.deliveryState?.takeIf { it.isNotBlank() }
        ).joinToString(", ").ifBlank { "Order pickup / standard dispatch" }
        canvas.drawText(delText, rightColX, y + 48f, mutedPaint)

        y += 84f

        // Table Header
        fillPaint.color = accentArgb
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f), 6f, 6f, fillPaint)
        canvas.drawText("ITEM DESCRIPTION", MARGIN + 10f, y + 17f, sectionLabelPaint)
        val rightAlignedSection = Paint(sectionLabelPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("QTY", PAGE_WIDTH - MARGIN - 170f, y + 17f, rightAlignedSection)
        canvas.drawText("UNIT PRICE", PAGE_WIDTH - MARGIN - 92f, y + 17f, rightAlignedSection)
        canvas.drawText("TOTAL", PAGE_WIDTH - MARGIN - 10f, y + 17f, rightAlignedSection)

        y += 32f

        val rightAlignedBody = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightAlignedBold = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }

        val maxItemsToDraw = 16
        val visibleItems = items.take(maxItemsToDraw)
        visibleItems.forEachIndexed { idx, item ->
            if (idx % 2 == 1) {
                fillPaint.color = android.graphics.Color.rgb(250, 252, 251)
                canvas.drawRect(MARGIN, y - 4f, PAGE_WIDTH - MARGIN, y + 18f, fillPaint)
            }
            val lineTotal = item.unitPriceKobo * item.quantity
            canvas.drawText(item.productName.take(40), MARGIN + 10f, y + 11f, bodyPaint)
            canvas.drawText(item.quantity.toString(), PAGE_WIDTH - MARGIN - 170f, y + 11f, rightAlignedBody)
            canvas.drawText(CurrencyFormat.formatNaira(item.unitPriceKobo, cur), PAGE_WIDTH - MARGIN - 92f, y + 11f, rightAlignedBody)
            canvas.drawText(CurrencyFormat.formatNaira(lineTotal, cur), PAGE_WIDTH - MARGIN - 10f, y + 11f, rightAlignedBold)
            y += 22f
        }
        if (items.size > maxItemsToDraw) {
            canvas.drawText("+ ${items.size - maxItemsToDraw} additional item(s)", MARGIN + 10f, y + 10f, mutedPaint)
            y += 20f
        }

        y += 8f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
        y += 16f

        val trackingUrl = CustomerPortalLinks.buildTrackingPortalUrl(
            business.id,
            order.trackingToken ?: order.orderNumber
        )
        val qrMatrix = runCatching { QrCodeEncoder.encode(trackingUrl) }.getOrNull()

        // Left: Scannable QR Verification Box; Right: Totals Summary Box
        val qrTop = y - 6f
        val qrBoxSize = 96f
        if (qrMatrix != null) {
            fillPaint.color = android.graphics.Color.WHITE
            canvas.drawRoundRect(RectF(MARGIN, qrTop, MARGIN + qrBoxSize, qrTop + qrBoxSize), 6f, 6f, fillPaint)
            canvas.drawRoundRect(RectF(MARGIN, qrTop, MARGIN + qrBoxSize, qrTop + qrBoxSize), 6f, 6f, strokePaint)

            val quiet = 7f
            val cell = (qrBoxSize - quiet * 2f) / qrMatrix.size.toFloat()
            fillPaint.color = android.graphics.Color.BLACK
            for (r in 0 until qrMatrix.size) {
                for (c in 0 until qrMatrix.size) {
                    if (qrMatrix.isDark(r, c)) {
                        val left = MARGIN + quiet + c * cell
                        val top = qrTop + quiet + r * cell
                        canvas.drawRect(left, top, left + cell + 0.1f, top + cell + 0.1f, fillPaint)
                    }
                }
            }
            val qrLabelPaint = Paint(sectionLabelPaint).apply { textSize = 8f }
            val qrUrlPaint = Paint(mutedPaint).apply { textSize = 7.5f }
            canvas.drawText("SCAN QR FOR LIVE TRACKING & RECEIPT", MARGIN, qrTop + qrBoxSize + 12f, qrLabelPaint)
            canvas.drawText(trackingUrl.take(56), MARGIN, qrTop + qrBoxSize + 23f, qrUrlPaint)
        }

        // Totals Summary Box (Right-aligned)
        val summaryX = PAGE_WIDTH - MARGIN - 220f
        val subtotalKobo = items.sumOf { it.unitPriceKobo * it.quantity }
        val discountKobo = order.discountKobo ?: 0L
        val deliveryFeeKobo = order.deliveryFeeKobo ?: 0L
        val rows = buildList {
            if (subtotalKobo > 0L) add("Subtotal" to CurrencyFormat.formatNaira(subtotalKobo, cur))
            if (discountKobo > 0L) add("Discount" to "-${CurrencyFormat.formatNaira(discountKobo, cur)}")
            if (deliveryFeeKobo > 0L) add("Delivery Fee" to CurrencyFormat.formatNaira(deliveryFeeKobo, cur))
            add("Order Total" to CurrencyFormat.formatNaira(order.totalKobo, cur))
            add("Amount Paid" to CurrencyFormat.formatNaira(order.amountPaidKobo, cur))
        }
        rows.forEach { (label, amount) ->
            canvas.drawText(label, summaryX, y, mutedPaint)
            canvas.drawText(amount, PAGE_WIDTH - MARGIN - 10f, y, rightAlignedBody)
            y += 17f
        }

        fillPaint.color = if (isReceipt) accentArgb else android.graphics.Color.rgb(253, 241, 223)
        canvas.drawRoundRect(RectF(summaryX - 10f, y - 4f, PAGE_WIDTH - MARGIN, y + 24f), 6f, 6f, fillPaint)
        val balLabel = if (isReceipt) "BALANCE DUE (PAID)" else "BALANCE DUE"
        val balColor = if (isReceipt) primaryArgb else android.graphics.Color.rgb(158, 59, 38)
        val balPaint = Paint(bodyBoldPaint).apply { color = balColor }
        val balRightPaint = Paint(rightAlignedBold).apply { color = balColor }
        canvas.drawText(balLabel, summaryX, y + 14f, balPaint)
        canvas.drawText(CurrencyFormat.formatNaira(order.outstandingKobo, cur), PAGE_WIDTH - MARGIN - 10f, y + 14f, balRightPaint)

        y = maxOf(y + 42f, if (qrMatrix != null) qrTop + qrBoxSize + 36f else y + 42f)

        // Payment & Bank Details Footer Card
        val checkoutUrl = if (order.outstandingKobo > 0L) {
            business.buildPaymentCheckoutUrl(order.orderNumber, order.outstandingKobo)
        } else null
        val waMetaLink = business.buildWhatsAppMetaLink("Hi ${business.name}, updating on Order ${order.orderNumber}.")

        val hasBank = !business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()
        if (hasBank || checkoutUrl != null || waMetaLink != null) {
            val boxTop = y
            var innerY = boxTop + 18f
            val linesToDraw = mutableListOf<Pair<String, Paint>>()
            linesToDraw.add("PAYMENT & SUPPORT CHANNELS" to sectionLabelPaint)
            if (hasBank) {
                linesToDraw.add(
                    "Bank Transfer: ${business.bankName} · ${business.accountNumber} (${business.accountName.orEmpty()})" to bodyPaint
                )
            }
            if (checkoutUrl != null) {
                val gw = business.paymentGatewayProviderEnum().takeIf { it != PaymentGatewayProvider.NONE }?.label ?: "Online"
                linesToDraw.add("$gw Checkout: ${checkoutUrl.take(66)}" to bodyPaint)
            }
            if (waMetaLink != null) {
                linesToDraw.add("WhatsApp Support: ${waMetaLink.take(66)}" to mutedPaint)
            }
            val boxHeight = 16f + linesToDraw.size * 16f
            fillPaint.color = android.graphics.Color.rgb(246, 249, 247)
            canvas.drawRoundRect(RectF(MARGIN, boxTop, PAGE_WIDTH - MARGIN, boxTop + boxHeight), 8f, 8f, fillPaint)
            canvas.drawRoundRect(RectF(MARGIN, boxTop, PAGE_WIDTH - MARGIN, boxTop + boxHeight), 8f, 8f, strokePaint)
            linesToDraw.forEach { (text, paint) ->
                canvas.drawText(text, MARGIN + 12f, innerY, paint)
                innerY += 16f
            }
        }

        // Bottom Footer
        mutedPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(
            "Thank you for shopping with ${business.name} · Powered by ReplyPilot",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 26f,
            mutedPaint
        )

        doc.finishPage(page)
    }

    internal fun generatePureKotlinFallbackPdfBytes(business: Business, order: Order): ByteArray {
        val isReceipt = order.outstandingKobo <= 0L
        val cur = business.currency.ifBlank { "NGN " }
        val items = order.parsedItems()
        val trackingUrl = CustomerPortalLinks.buildTrackingPortalUrl(
            business.id,
            order.trackingToken ?: order.orderNumber
        )
        val qrMatrix = runCatching { QrCodeEncoder.encode(trackingUrl) }.getOrNull()
        val lines = buildList {
            add("${business.name} - ${if (isReceipt) "OFFICIAL RECEIPT" else "INVOICE"}")
            add("Order: ${order.orderNumber} | Date: ${DateFormatters.formatDateOnly(order.createdAt)}")
            add("Customer: ${order.customerName} (${order.customerPhone ?: "-"})")
            add("Status: ${order.paymentStatusEnum().label} via ${order.paymentMethodEnum().label}")
            add("------------------------------------------------------------")
            items.take(20).forEach { item ->
                val lineTotal = CurrencyFormat.formatNaira(item.unitPriceKobo * item.quantity, cur)
                add("${item.quantity}x ${item.productName} - $lineTotal")
            }
            add("------------------------------------------------------------")
            add("Order Total: ${CurrencyFormat.formatNaira(order.totalKobo, cur)}")
            add("Amount Paid: ${CurrencyFormat.formatNaira(order.amountPaidKobo, cur)}")
            add("Balance Due: ${CurrencyFormat.formatNaira(order.outstandingKobo, cur)}")
            if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
                add("Bank Transfer: ${business.bankName} ${business.accountNumber} (${business.accountName.orEmpty()})")
            }
            add("Track & Download Receipt:")
            add(trackingUrl.take(100))
            add("Thank you for shopping with ${business.name} - Powered by ReplyPilot")
        }

        fun escapePdfText(raw: String): String {
            val ascii = raw.replace("₦", "NGN ").replace(Regex("[^\\x20-\\x7E]"), " ")
            return ascii.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
        }

        val contentStream = buildString {
            appendLine("BT")
            appendLine("/F1 11 Tf")
            var y = 780
            lines.forEach { line ->
                appendLine("1 0 0 1 42 $y Tm")
                appendLine("(${escapePdfText(line)}) Tj")
                y -= 18
            }
            appendLine("ET")
            if (qrMatrix != null) {
                val qrX = 42.0
                val qrYBottom = (y - 110).coerceAtLeast(56).toDouble()
                val qrSize = 92.0
                val quiet = 6.0
                val cell = (qrSize - quiet * 2.0) / qrMatrix.size.toDouble()
                appendLine("0 0 0 rg")
                for (r in 0 until qrMatrix.size) {
                    for (c in 0 until qrMatrix.size) {
                        if (qrMatrix.isDark(r, c)) {
                            val rx = qrX + quiet + c * cell
                            val ry = qrYBottom + qrSize - quiet - (r + 1) * cell
                            appendLine(
                                String.format(
                                    java.util.Locale.US,
                                    "%.2f %.2f %.2f %.2f re f",
                                    rx, ry, cell + 0.05, cell + 0.05
                                )
                            )
                        }
                    }
                }
            }
        }
        val streamBytes = contentStream.toByteArray(Charsets.US_ASCII)

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$contentStream\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )

        val sb = StringBuilder()
        sb.append("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets.add(sb.length)
            sb.append(obj)
        }
        val xrefOffset = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        offsets.forEach { offset ->
            sb.append(String.format(java.util.Locale.US, "%010d 00000 n \n", offset))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
        sb.append("startxref\n$xrefOffset\n%%EOF\n")
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }

    private fun loadLogoBitmap(context: Context, logoUrl: String?): Bitmap? {
        if (logoUrl.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(logoUrl)
            val stream = if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
                File(uri.path!!).takeIf { it.exists() }?.inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            } ?: return null
            stream.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        }
    }
}

private class InvoicePrintDocumentAdapter(
    private val context: Context,
    private val business: Business,
    private val order: Order,
    private val fileName: String
) : PrintDocumentAdapter() {

    private var pdfBytes: ByteArray? = null

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        pdfBytes = InvoicePdfGenerator.generatePdfBytes(context, business, order)
        val info = PrintDocumentInfo.Builder(fileName)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }
        val bytes = pdfBytes ?: InvoicePdfGenerator.generatePdfBytes(context, business, order)
        try {
            FileOutputStream(destination.fileDescriptor).use { out ->
                out.write(bytes)
                out.flush()
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.localizedMessage ?: "Failed to write PDF print output.")
        }
    }
}
