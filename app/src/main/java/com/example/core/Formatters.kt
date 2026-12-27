package com.example.core

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object NigerianGeo {
    val states = listOf(
        "Lagos", "Abuja FCT", "Rivers", "Ogun", "Oyo", "Kano", "Enugu",
        "Anambra", "Delta", "Edo", "Kaduna", "Abia", "Imo", "Akwa Ibom",
        "Cross River", "Kwara", "Osun", "Ondo", "Ekiti", "Plateau",
        "Benue", "Borno", "Bauchi", "Bayelsa", "Adamawa", "Ebonyi",
        "Gombe", "Jigawa", "Katsina", "Kebbi", "Kogi", "Nasarawa",
        "Niger", "Sokoto", "Taraba", "Yobe", "Zamfara"
    )

    val stateHubCoordinates: Map<String, Pair<Double, Double>> = mapOf(
        "Lagos" to (6.5244 to 3.3792),
        "Abuja FCT" to (9.0765 to 7.3986),
        "Rivers" to (4.8156 to 7.0498),
        "Ogun" to (7.1475 to 3.3619),
        "Oyo" to (7.3775 to 3.9470),
        "Kano" to (12.0022 to 8.5920),
        "Enugu" to (6.4584 to 7.5464),
        "Anambra" to (6.2209 to 7.0722),
        "Delta" to (5.5167 to 5.7500),
        "Edo" to (6.3350 to 5.6037)
    )

    fun coordinatesForState(state: String?): Pair<Double, Double> {
        return stateHubCoordinates[state] ?: (6.5244 to 3.3792) // Default Lagos hub
    }

    fun normalizeNigerianPhone(raw: String): String {
        val cleaned = raw.trim().replace(" ", "").replace("-", "")
        return when {
            cleaned.startsWith("+234") -> cleaned
            cleaned.startsWith("234") && cleaned.length >= 13 -> "+$cleaned"
            cleaned.startsWith("0") && cleaned.length == 11 -> "+234${cleaned.drop(1)}"
            else -> cleaned
        }
    }
}

object CurrencyFormat {
    private val nairaFormat = NumberFormat.getNumberInstance(Locale("en", "NG")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun formatNaira(kobo: Long, currencySymbol: String = "₦"): String {
        val sign = if (kobo < 0) "-" else ""
        val nairaWhole = kotlin.math.abs(kobo) / 100L
        return "$sign$currencySymbol${nairaFormat.format(nairaWhole)}"
    }

    fun parseNairaInputToKobo(input: String): Long {
        val cleaned = input.replace(",", "").replace("₦", "").trim()
        val parsed = cleaned.toDoubleOrNull() ?: return 0L
        return (parsed * 100.0).roundToLong().coerceAtLeast(0L)
    }

    fun koboToEditableNaira(kobo: Long): String {
        return if (kobo <= 0L) "" else (kobo / 100L).toString()
    }
}

object DateFormatters {
    private val shortDate = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dayLabel = SimpleDateFormat("EEE", Locale.getDefault())
    private val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val dateTime = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    private val headerDate = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())

    fun todayHeader(): String = headerDate.format(Date())
    fun todayIso(): String = isoDate.format(Date())
    fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

    fun formatTimestamp(ts: Timestamp?): String {
        val d = ts?.toDate() ?: return "Just now"
        return dateTime.format(d)
    }

    fun formatEpochMillis(millis: Long): String {
        if (millis <= 0L) return "Just now"
        return dateTime.format(Date(millis))
    }

    fun formatDateOnly(ts: Timestamp?): String {
        val d = ts?.toDate() ?: return "Today"
        return shortDate.format(d)
    }

    fun formatDayShort(date: Date): String = dayLabel.format(date)
}

object SystemActions {
    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }

    fun openUrl(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            copyToClipboard(context, "Link", url)
            false
        } catch (_: Exception) {
            copyToClipboard(context, "Link", url)
            false
        }
    }

    fun sanitizeTelNumber(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length < 5 || digits.length > 20) return null
        return if (hasPlus) "+$digits" else digits
    }

    fun buildTelUrl(raw: String?): String? {
        val clean = sanitizeTelNumber(raw) ?: return null
        return "tel:$clean"
    }

    fun dialPhone(context: Context, rawPhone: String?): Boolean {
        val telUrl = buildTelUrl(rawPhone) ?: return false
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse(telUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            sanitizeTelNumber(rawPhone)?.let { copyToClipboard(context, "Rider Phone", it) }
            false
        }
    }

    fun sharePdfFile(context: Context, file: java.io.File, subject: String): Boolean {
        return try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, subject))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareImageFile(context: Context, file: java.io.File, subject: String, extraText: String? = null): Boolean {
        return try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!extraText.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, extraText)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, subject))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openPdfUri(context: Context, uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open PDF Receipt"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareZipFile(context: Context, file: java.io.File, subject: String): Boolean {
        return try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, subject))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openZipUri(context: Context, uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/zip")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open Developer ZIP"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
