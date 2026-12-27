package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class GeneratedBrandPalette(
    val primaryHex: String = "#176B4D",
    val secondaryHex: String = "#0E231D",
    val accentHex: String = "#E6F4EE",
    val contrastRatio: Double = 6.2
)

data class LogoExtractionOutcome(
    val palette: GeneratedBrandPalette,
    val persistedLogoUri: String?,
    val extractedFromImage: Boolean
)

data class PresetBrandTheme(
    val id: String,
    val label: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String
)

data class BrandAtmospherePalette(
    val canvasBackground: Color,
    val subtleSurface: Color,
    val surfaceVariant: Color,
    val cardBorder: Color,
    val mutedText: Color,
    val darkCardSurface: Color,
    val darkElevatedSurface: Color,
    val heroDeep: Color,
    val heroMid: Color,
    val auraPrimary: Color,
    val auraComplement: Color,
    val heroHighlight: Color
)

object LogoBrandingEngine {

    private const val MAX_LOGO_BYTES = 5 * 1024 * 1024 // 5 MB safety limit
    private const val LOGO_STORAGE_DIR = "business_logos"

    val curatedPresets: List<PresetBrandTheme> = listOf(
        PresetBrandTheme(
            id = "emerald",
            label = "ReplyPilot Emerald",
            primaryHex = "#176B4D",
            secondaryHex = "#0E231D",
            accentHex = "#E6F4EE"
        ),
        PresetBrandTheme(
            id = "deep_forest",
            label = "Obsidian Forest",
            primaryHex = "#0B4631",
            secondaryHex = "#051912",
            accentHex = "#DCF1E9"
        ),
        PresetBrandTheme(
            id = "lagos_navy",
            label = "Midnight Sapphire",
            primaryHex = "#103A70",
            secondaryHex = "#06152B",
            accentHex = "#E0ECFB"
        ),
        PresetBrandTheme(
            id = "cobalt_royal",
            label = "Deep Royal Cobalt",
            primaryHex = "#242D85",
            secondaryHex = "#0B0E2E",
            accentHex = "#E6E8FC"
        ),
        PresetBrandTheme(
            id = "abyssal_teal",
            label = "Abyssal Deep Teal",
            primaryHex = "#094E56",
            secondaryHex = "#041A1D",
            accentHex = "#DCF2F5"
        ),
        PresetBrandTheme(
            id = "royal_plum",
            label = "Velvet Aubergine",
            primaryHex = "#4E186E",
            secondaryHex = "#170624",
            accentHex = "#F2E4FA"
        ),
        PresetBrandTheme(
            id = "crimson_garnet",
            label = "Deep Garnet Wine",
            primaryHex = "#7D132D",
            secondaryHex = "#24040D",
            accentHex = "#FCE4EA"
        ),
        PresetBrandTheme(
            id = "terracotta",
            label = "Burnt Sienna",
            primaryHex = "#852714",
            secondaryHex = "#240904",
            accentHex = "#FCE7E2"
        ),
        PresetBrandTheme(
            id = "abuja_amber",
            label = "Burnished Bronze",
            primaryHex = "#6E3D00",
            secondaryHex = "#211102",
            accentHex = "#FCEFD9"
        ),
        PresetBrandTheme(
            id = "magenta_berry",
            label = "Mulberry Velvet",
            primaryHex = "#751452",
            secondaryHex = "#220418",
            accentHex = "#FCE5F4"
        ),
        PresetBrandTheme(
            id = "espresso_mocha",
            label = "Roasted Espresso",
            primaryHex = "#4E2B1D",
            secondaryHex = "#1A0D08",
            accentHex = "#F6EBE6"
        ),
        PresetBrandTheme(
            id = "obsidian_slate",
            label = "Midnight Charcoal",
            primaryHex = "#1E2933",
            secondaryHex = "#090E13",
            accentHex = "#E6ECF0"
        )
    )

    fun isValidImageUri(context: Context, uri: Uri): Boolean {
        val scheme = uri.scheme.orEmpty().lowercase()
        if (scheme == "file") {
            val file = uri.path?.let { File(it) } ?: return false
            return file.exists() && file.length() in 1L..MAX_LOGO_BYTES
        }
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        if (mime.isNotBlank() && !mime.startsWith("image/")) return false
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                afd.length <= MAX_LOGO_BYTES || afd.length == -1L
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun extractPaletteFromUri(context: Context, uri: Uri): GeneratedBrandPalette =
        withContext(Dispatchers.IO) {
            try {
                if (!isValidImageUri(context, uri)) {
                    return@withContext GeneratedBrandPalette()
                }
                val bitmap = decodeSampledBitmap(context, uri, reqWidth = 96, reqHeight = 96)
                    ?: return@withContext GeneratedBrandPalette()

                val palette = extractPaletteFromBitmap(bitmap)
                bitmap.recycle()
                palette
            } catch (_: Exception) {
                GeneratedBrandPalette()
            }
        }

    /**
     * Copies a scaled PNG version of the selected logo into app-private storage so Photo Picker
     * temporary URI grants do not expire across restarts, then extracts a high-contrast palette.
     */
    suspend fun persistAndExtractLogo(
        context: Context,
        uri: Uri,
        businessIdHint: String = "workspace"
    ): LogoExtractionOutcome = withContext(Dispatchers.IO) {
        try {
            if (!isValidImageUri(context, uri)) {
                return@withContext LogoExtractionOutcome(
                    palette = GeneratedBrandPalette(),
                    persistedLogoUri = null,
                    extractedFromImage = false
                )
            }
            val storageBitmap = decodeSampledBitmap(context, uri, reqWidth = 512, reqHeight = 512)
                ?: return@withContext LogoExtractionOutcome(
                    palette = GeneratedBrandPalette(),
                    persistedLogoUri = uri.toString(),
                    extractedFromImage = false
                )

            val palette = extractPaletteFromBitmap(storageBitmap)
            val persistedPath = saveLogoBitmap(context, storageBitmap, businessIdHint)
            storageBitmap.recycle()

            LogoExtractionOutcome(
                palette = palette,
                persistedLogoUri = persistedPath ?: uri.toString(),
                extractedFromImage = true
            )
        } catch (_: Exception) {
            LogoExtractionOutcome(
                palette = GeneratedBrandPalette(),
                persistedLogoUri = uri.toString(),
                extractedFromImage = false
            )
        }
    }

    private fun decodeSampledBitmap(
        context: Context,
        uri: Uri,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openUriStream(context, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val sampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return openUriStream(context, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }

    private fun openUriStream(context: Context, uri: Uri) =
        if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
            File(uri.path!!).takeIf { it.exists() }?.inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }

    private fun saveLogoBitmap(
        context: Context,
        bitmap: Bitmap,
        businessIdHint: String
    ): String? {
        return try {
            val dir = File(context.filesDir, LOGO_STORAGE_DIR).apply {
                if (!exists()) mkdirs()
            }
            val safeId = businessIdHint.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "workspace" }
            val outFile = File(dir, "logo_${safeId}_${System.currentTimeMillis()}.png")
            val scaledForStorage = downscaleIfLarger(bitmap, maxSide = 360)
            FileOutputStream(outFile).use { fos ->
                scaledForStorage.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            if (scaledForStorage !== bitmap) {
                scaledForStorage.recycle()
            }
            Uri.fromFile(outFile).toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun downscaleIfLarger(bitmap: Bitmap, maxSide: Int): Bitmap {
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim <= maxSide || maxDim <= 0) return bitmap
        val ratio = maxSide.toFloat() / maxDim.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    fun extractPaletteFromBitmap(bitmap: Bitmap): GeneratedBrandPalette {
        val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
        val bucketCounts = HashMap<Int, Int>()
        val bucketSums = HashMap<Int, Triple<Long, Long, Long>>()

        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val pixel = scaled.getPixel(x, y)
                val alpha = android.graphics.Color.alpha(pixel)
                if (alpha < 128) continue

                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)

                // Ignore near-pure white and near-pure black for dominant brand extraction
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                if (maxC > 242 && minC > 235) continue
                if (maxC < 18 && minC < 18) continue

                val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
                bucketCounts[key] = (bucketCounts[key] ?: 0) + 1
                val cur = bucketSums[key] ?: Triple(0L, 0L, 0L)
                bucketSums[key] = Triple(cur.first + r, cur.second + g, cur.third + b)
            }
        }
        if (scaled != bitmap) {
            scaled.recycle()
        }

        if (bucketCounts.isEmpty()) {
            return GeneratedBrandPalette()
        }

        val sortedBuckets = bucketCounts.entries.sortedByDescending { entry ->
            val sum = bucketSums[entry.key]!!
            val count = entry.value.toFloat()
            val avgR = (sum.first / count).toInt()
            val avgG = (sum.second / count).toInt()
            val avgB = (sum.third / count).toInt()
            val hsl = FloatArray(3)
            ColorUtils.RGBToHSL(avgR, avgG, avgB, hsl)
            val saturationBoost = 1f + hsl[1] * 1.4f
            entry.value * saturationBoost
        }

        val primaryKey = sortedBuckets.first().key
        val primaryRgb = averageColor(primaryKey, bucketCounts[primaryKey]!!, bucketSums[primaryKey]!!)
        val accessiblePrimary = clampBrandPrimaryForContrast(primaryRgb)

        val secondaryRgb = sortedBuckets
            .drop(1)
            .firstOrNull { candidate ->
                val rgb = averageColor(candidate.key, candidate.value, bucketSums[candidate.key]!!)
                colorDistance(rgb, accessiblePrimary) > 70.0
            }
            ?.let { averageColor(it.key, it.value, bucketSums[it.key]!!) }
            ?: deriveDarkSidebarColor(accessiblePrimary)

        val accessibleSecondary = deriveDarkSidebarColor(secondaryRgb)
        val accentRgb = deriveSoftAccent(accessiblePrimary)
        val contrast = ColorUtils.calculateContrast(Color.White.toArgb(), accessiblePrimary)

        return GeneratedBrandPalette(
            primaryHex = toHex(accessiblePrimary),
            secondaryHex = toHex(accessibleSecondary),
            accentHex = toHex(accentRgb),
            contrastRatio = contrast
        )
    }

    fun parseHexColor(hex: String?, fallback: Color): Color {
        if (hex.isNullOrBlank()) return fallback
        val clean = normalizeHexOrNull(hex) ?: return fallback
        return try {
            val rgb = clean.removePrefix("#").toLong(16)
            Color(0xFF000000L or rgb)
        } catch (_: Exception) {
            fallback
        }
    }

    fun normalizeHexOrNull(raw: String): String? {
        val trimmed = raw.trim().removePrefix("#")
        if (!trimmed.matches(Regex("^[0-9a-fA-F]{6}$"))) return null
        return "#${trimmed.uppercase()}"
    }

    fun contrastRatioWithWhite(hex: String?): Double {
        val bg = parseHexColor(hex, Color(0xFF176B4D))
        val l1 = 1.0 // White relative luminance
        val l2 = bg.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    fun contrastBadgeLabel(contrastRatio: Double): String {
        val formatted = String.format("%.1f:1", contrastRatio)
        return when {
            contrastRatio >= 7.0 -> "AAA $formatted"
            contrastRatio >= 4.5 -> "AA $formatted"
            else -> "Low $formatted"
        }
    }

    fun accessibleOnColor(background: Color): Color {
        return if (background.luminance() > 0.42f) Color(0xFF14231F) else Color.White
    }

    fun toHex(argb: Int): String {
        return String.format("#%06X", 0xFFFFFF and argb)
    }

    /**
     * Derives hue-harmonized canvas backgrounds, dark/light surfaces, borders, and dual
     * complementary mesh/aura colors so changing the brand color transforms the entire
     * atmosphere rather than leaving static green backgrounds behind.
     */
    fun deriveAtmospherePalette(
        primary: Color,
        secondary: Color,
        isDark: Boolean
    ): BrandAtmospherePalette {
        val pHsl = FloatArray(3)
        ColorUtils.colorToHSL(primary.toArgb(), pHsl)
        val sHsl = FloatArray(3)
        ColorUtils.colorToHSL(secondary.toArgb(), sHsl)

        val hue = pHsl[0]
        val sat = pHsl[1].coerceIn(0.18f, 0.85f)

        // Analogous / complementary shift (+46° around the wheel, avoiding muddy olive-yellow)
        val rawCompHue = (hue + 46f) % 360f
        val compHue = if (rawCompHue in 68f..95f && hue !in 60f..140f) {
            (hue + 320f) % 360f
        } else {
            rawCompHue
        }

        val auraPrimary = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(hue, (sat * 1.15f).coerceIn(0.56f, 0.92f), if (isDark) 0.56f else 0.62f)
            )
        )
        val auraComplement = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(compHue, (sat * 1.08f).coerceIn(0.52f, 0.88f), if (isDark) 0.54f else 0.64f)
            )
        )
        val heroHighlight = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(hue, (sat * 0.98f).coerceIn(0.48f, 0.90f), 0.77f)
            )
        )
        val heroDeep = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(sHsl[0], sHsl[1].coerceIn(0.34f, 0.72f), 0.06f)
            )
        )
        val heroMid = Color(
            ColorUtils.blendARGB(secondary.toArgb(), primary.toArgb(), 0.48f)
        )

        val darkCardSurface = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(hue, (sat * 0.42f).coerceIn(0.16f, 0.36f), 0.095f)
            )
        )
        val darkElevatedSurface = Color(
            ColorUtils.HSLToColor(
                floatArrayOf(hue, (sat * 0.48f).coerceIn(0.18f, 0.40f), 0.135f)
            )
        )

        val canvasBackground = if (isDark) {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.40f).coerceIn(0.18f, 0.38f), 0.055f)
                )
            )
        } else {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.34f).coerceIn(0.14f, 0.32f), 0.946f)
                )
            )
        }

        val subtleSurface = if (isDark) {
            darkElevatedSurface
        } else {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.28f).coerceIn(0.10f, 0.26f), 0.972f)
                )
            )
        }

        val surfaceVariant = if (isDark) {
            darkElevatedSurface
        } else {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.24f).coerceIn(0.10f, 0.24f), 0.925f)
                )
            )
        }

        val cardBorder = if (isDark) {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.38f).coerceIn(0.14f, 0.30f), 0.195f)
                )
            )
        } else {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.22f).coerceIn(0.08f, 0.22f), 0.875f)
                )
            )
        }

        val mutedText = if (isDark) {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.16f).coerceIn(0.06f, 0.16f), 0.70f)
                )
            )
        } else {
            Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hue, (sat * 0.16f).coerceIn(0.06f, 0.18f), 0.34f)
                )
            )
        }

        return BrandAtmospherePalette(
            canvasBackground = canvasBackground,
            subtleSurface = subtleSurface,
            surfaceVariant = surfaceVariant,
            cardBorder = cardBorder,
            mutedText = mutedText,
            darkCardSurface = darkCardSurface,
            darkElevatedSurface = darkElevatedSurface,
            heroDeep = heroDeep,
            heroMid = heroMid,
            auraPrimary = auraPrimary,
            auraComplement = auraComplement,
            heroHighlight = heroHighlight
        )
    }

    private fun clampBrandPrimaryForContrast(rgb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL(
            android.graphics.Color.red(rgb),
            android.graphics.Color.green(rgb),
            android.graphics.Color.blue(rgb),
            hsl
        )
        // Keep saturation moderate-vibrant and lightness dark enough for crisp white text contrast (>= 4.5:1)
        hsl[1] = hsl[1].coerceIn(0.32f, 0.78f)
        hsl[2] = hsl[2].coerceIn(0.22f, 0.38f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun deriveDarkSidebarColor(rgb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL(
            android.graphics.Color.red(rgb),
            android.graphics.Color.green(rgb),
            android.graphics.Color.blue(rgb),
            hsl
        )
        hsl[1] = hsl[1].coerceIn(0.25f, 0.55f)
        hsl[2] = 0.11f
        return ColorUtils.HSLToColor(hsl)
    }

    private fun deriveSoftAccent(rgb: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.RGBToHSL(
            android.graphics.Color.red(rgb),
            android.graphics.Color.green(rgb),
            android.graphics.Color.blue(rgb),
            hsl
        )
        hsl[1] = hsl[1].coerceIn(0.24f, 0.55f)
        hsl[2] = 0.93f
        return ColorUtils.HSLToColor(hsl)
    }

    private fun averageColor(key: Int, count: Int, sum: Triple<Long, Long, Long>): Int {
        val r = (sum.first / count).toInt().coerceIn(0, 255)
        val g = (sum.second / count).toInt().coerceIn(0, 255)
        val b = (sum.third / count).toInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(r, g, b)
    }

    private fun colorDistance(c1: Int, c2: Int): Double {
        val dr = abs(android.graphics.Color.red(c1) - android.graphics.Color.red(c2))
        val dg = abs(android.graphics.Color.green(c1) - android.graphics.Color.green(c2))
        val db = abs(android.graphics.Color.blue(c1) - android.graphics.Color.blue(c2))
        return (dr + dg + db).toDouble()
    }

    private fun calculateSampleSize(w: Int, h: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (h > reqH || w > reqW) {
            val halfH = h / 2
            val halfW = w / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
