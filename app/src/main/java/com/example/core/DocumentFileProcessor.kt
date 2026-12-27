package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

object SupportedDocumentMimeTypes {
    const val PDF = "application/pdf"
    const val DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val PPTX = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    const val TEXT = "text/plain"
    const val CSV = "text/csv"

    val PICKER_MIME_TYPES = arrayOf(PDF, DOCX, XLSX, PPTX, TEXT, CSV)

    fun resolveMimeType(rawMime: String?, fileName: String): String {
        val clean = rawMime?.trim()?.lowercase().orEmpty()
        if (clean in setOf(PDF, DOCX, XLSX, PPTX, TEXT, CSV)) {
            return clean
        }
        val lowerName = fileName.trim().lowercase()
        return when {
            lowerName.endsWith(".pdf") -> PDF
            lowerName.endsWith(".docx") -> DOCX
            lowerName.endsWith(".xlsx") -> XLSX
            lowerName.endsWith(".pptx") -> PPTX
            lowerName.endsWith(".csv") -> CSV
            lowerName.endsWith(".txt") -> TEXT
            clean.isNotBlank() -> clean
            else -> PDF
        }
    }

    fun shortLabel(mimeType: String, fileName: String = ""): String = when (resolveMimeType(mimeType, fileName)) {
        PDF -> "PDF"
        DOCX -> "Word (.docx)"
        XLSX -> "Excel (.xlsx)"
        PPTX -> "PowerPoint (.pptx)"
        CSV -> "CSV"
        else -> "Text"
    }
}

data class PickedDocumentPayload(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val fileSizeBytes: Long,
    val extractedTextFallback: String?
)

object DocumentFileProcessor {
    const val MAX_INLINE_DOCUMENT_BYTES = 18 * 1024 * 1024 // < 20 MB request cap

    fun readDocumentFromUri(context: Context, uri: Uri): PickedDocumentPayload {
        val resolver = context.contentResolver
        var fileName = "document"
        var declaredSize = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) fileName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: fileName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) declaredSize = cursor.getLong(sizeIdx)
            }
        }

        if (declaredSize > MAX_INLINE_DOCUMENT_BYTES) {
            throw IllegalArgumentException("File is too large (${declaredSize / (1024 * 1024)} MB). Please upload a document under 18 MB.")
        }

        val bytes = resolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_INLINE_DOCUMENT_BYTES) {
                    throw IllegalArgumentException("File exceeds 18 MB inline analysis limit.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Could not read selected file.")

        if (bytes.isEmpty()) {
            throw IllegalStateException("Selected document is empty.")
        }

        val mimeType = SupportedDocumentMimeTypes.resolveMimeType(resolver.getType(uri), fileName)
        val fallbackText = extractOfficeOrTextContent(bytes, mimeType)

        return PickedDocumentPayload(
            fileName = fileName,
            mimeType = mimeType,
            bytes = bytes,
            fileSizeBytes = bytes.size.toLong(),
            extractedTextFallback = fallbackText
        )
    }

    fun extractOfficeOrTextContent(bytes: ByteArray, mimeType: String): String? {
        return when (mimeType.lowercase()) {
            SupportedDocumentMimeTypes.TEXT, SupportedDocumentMimeTypes.CSV ->
                bytes.toString(Charsets.UTF_8).trim().take(60_000).ifBlank { null }
            SupportedDocumentMimeTypes.DOCX -> extractDocxText(bytes)
            SupportedDocumentMimeTypes.XLSX -> extractXlsxText(bytes)
            SupportedDocumentMimeTypes.PPTX -> extractPptxText(bytes)
            else -> null
        }
    }

    fun extractDocxText(bytes: ByteArray): String? = runCatching {
        val entries = unzipXmlEntries(bytes) { name ->
            name == "word/document.xml" || name.startsWith("word/header") || name.startsWith("word/footer")
        }
        val docXml = entries["word/document.xml"] ?: return@runCatching null
        val paragraphs = parseDocxParagraphs(docXml)
        val extras = entries.filterKeys { it != "word/document.xml" }.values.flatMap { parseDocxParagraphs(it) }
        (paragraphs + extras).joinToString("\n").trim().take(60_000).ifBlank { null }
    }.getOrNull()

    fun extractXlsxText(bytes: ByteArray): String? = runCatching {
        val entries = unzipXmlEntries(bytes) { name ->
            name == "xl/sharedStrings.xml" || (name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml"))
        }
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseXlsxSharedStrings(it) }.orEmpty()
        val sheetNames = entries.keys
            .filter { it.startsWith("xl/worksheets/sheet") }
            .sortedWith(compareBy { extractTrailingNumber(it) })
        if (sheetNames.isEmpty()) return@runCatching null

        buildString {
            sheetNames.forEachIndexed { idx, path ->
                val xml = entries[path] ?: return@forEachIndexed
                appendLine("=== Sheet ${idx + 1} (${path.substringAfterLast('/')}) ===")
                parseXlsxSheetRows(xml, sharedStrings).forEach { row ->
                    if (row.isNotEmpty()) appendLine(row.joinToString(" | "))
                }
                appendLine()
            }
        }.trim().take(60_000).ifBlank { null }
    }.getOrNull()

    fun extractPptxText(bytes: ByteArray): String? = runCatching {
        val entries = unzipXmlEntries(bytes) { name ->
            name.startsWith("ppt/slides/slide") && name.endsWith(".xml")
        }
        val slidePaths = entries.keys.sortedWith(compareBy { extractTrailingNumber(it) })
        if (slidePaths.isEmpty()) return@runCatching null

        buildString {
            slidePaths.forEachIndexed { idx, path ->
                val xml = entries[path] ?: return@forEachIndexed
                val lines = parseSlideTextRuns(xml)
                appendLine("=== Slide ${idx + 1} ===")
                if (lines.isEmpty()) {
                    appendLine("(No text)")
                } else {
                    lines.forEach { appendLine(it) }
                }
                appendLine()
            }
        }.trim().take(60_000).ifBlank { null }
    }.getOrNull()

    private fun unzipXmlEntries(bytes: ByteArray, predicate: (String) -> Boolean): Map<String, String> {
        val result = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory && predicate(entry.name)) {
                    val buf = ByteArrayOutputStream()
                    val chunk = ByteArray(4096)
                    while (true) {
                        val n = zis.read(chunk)
                        if (n <= 0) break
                        buf.write(chunk, 0, n)
                    }
                    result[entry.name] = buf.toByteArray().toString(Charsets.UTF_8)
                }
                zis.closeEntry()
            }
        }
        return result
    }

    private fun newParser(xml: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        return factory.newPullParser().apply { setInput(StringReader(xml)) }
    }

    private fun localTagName(raw: String?): String = raw.orEmpty().substringAfter(':')

    private fun parseDocxParagraphs(xml: String): List<String> {
        val parser = newParser(xml)
        val lines = mutableListOf<String>()
        val currentParagraph = StringBuilder()
        var insideText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTagName(parser.name)) {
                        "t" -> insideText = true
                        "tab" -> currentParagraph.append('\t')
                        "br" -> currentParagraph.append(' ')
                        "tc" -> if (currentParagraph.isNotEmpty() && !currentParagraph.endsWith(" | ")) {
                            currentParagraph.append(" | ")
                        }
                    }
                }
                XmlPullParser.TEXT -> if (insideText) {
                    currentParagraph.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localTagName(parser.name)) {
                        "t" -> insideText = false
                        "p" -> {
                            val clean = currentParagraph.toString().trim()
                            if (clean.isNotBlank()) lines.add(clean)
                            currentParagraph.clear()
                        }
                    }
                }
            }
            event = parser.next()
        }
        val tail = currentParagraph.toString().trim()
        if (tail.isNotBlank()) lines.add(tail)
        return lines
    }

    private fun parseXlsxSharedStrings(xml: String): List<String> {
        val parser = newParser(xml)
        val strings = mutableListOf<String>()
        val current = StringBuilder()
        var insideSi = false
        var insideT = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTagName(parser.name)) {
                        "si" -> {
                            insideSi = true
                            current.clear()
                        }
                        "t" -> if (insideSi) insideT = true
                    }
                }
                XmlPullParser.TEXT -> if (insideSi && insideT) {
                    current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localTagName(parser.name)) {
                        "t" -> insideT = false
                        "si" -> {
                            strings.add(current.toString())
                            insideSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun parseXlsxSheetRows(xml: String, sharedStrings: List<String>): List<List<String>> {
        val parser = newParser(xml)
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        var cellType = ""
        val valueBuf = StringBuilder()
        var insideValue = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localTagName(parser.name)) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            valueBuf.clear()
                        }
                        "v", "t" -> {
                            insideValue = true
                            valueBuf.clear()
                        }
                    }
                }
                XmlPullParser.TEXT -> if (insideValue) {
                    valueBuf.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (localTagName(parser.name)) {
                        "v", "t" -> insideValue = false
                        "c" -> {
                            val raw = valueBuf.toString().trim()
                            val resolved = if (cellType == "s") {
                                raw.toIntOrNull()?.let { idx -> sharedStrings.getOrNull(idx) } ?: raw
                            } else {
                                raw
                            }
                            if (resolved.isNotBlank()) currentRow.add(resolved)
                        }
                        "row" -> if (currentRow.isNotEmpty()) rows.add(currentRow)
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseSlideTextRuns(xml: String): List<String> {
        val parser = newParser(xml)
        val lines = mutableListOf<String>()
        val paraBuf = StringBuilder()
        var insideT = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (localTagName(parser.name) == "t") insideT = true
                }
                XmlPullParser.TEXT -> if (insideT) paraBuf.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> {
                    when (localTagName(parser.name)) {
                        "t" -> insideT = false
                        "p" -> {
                            val clean = paraBuf.toString().trim()
                            if (clean.isNotBlank()) lines.add(clean)
                            paraBuf.clear()
                        }
                    }
                }
            }
            event = parser.next()
        }
        val tail = paraBuf.toString().trim()
        if (tail.isNotBlank()) lines.add(tail)
        return lines
    }

    private fun extractTrailingNumber(path: String): Int =
        Regex("(\\d+)\\.xml$").find(path)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: Int.MAX_VALUE
}
