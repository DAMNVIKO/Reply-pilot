package com.example.core

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.ui.theme.ReplyPilotPrimaryGreen
import com.example.ui.theme.ReplyPilotSidebarDark
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.Customer
import com.example.data.model.DeliveryRecord
import com.example.data.model.FollowUp
import com.example.data.model.Lead
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.QuickReply
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.data.sql.AnalyzedDocumentEntity
import com.example.data.sql.RiderGpsWaypointEntity
import com.example.data.sql.SqlOperationalRepository
import com.example.data.sql.SqlOrderSnapshotEntity
import com.example.security.ComplianceCatalog
import com.example.security.CompliancePreferences
import com.example.security.OperatorBusinessDetails
import com.example.ui.navigation.PrimaryNavDestinations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class DeveloperZipOptions(
    val includeFullAppSourceCode: Boolean = true,
    val includeSqlDump: Boolean = true,
    val includeJsonWorkspace: Boolean = true,
    val includeCsvBackup: Boolean = true,
    val includeThemeAndArchitecture: Boolean = true,
    val redactCustomerPii: Boolean = false
)

data class DeveloperZipPayload(
    val business: Business,
    val userAccount: UserAccount?,
    val actingRole: StaffRole,
    val isCloudAuthenticated: Boolean,
    val themeMode: ThemeMode,
    val compliancePreferences: CompliancePreferences,
    val customers: List<Customer>,
    val products: List<Product>,
    val orders: List<Order>,
    val leads: List<Lead>,
    val followUps: List<FollowUp>,
    val deliveries: List<DeliveryRecord>,
    val conversations: List<Conversation>,
    val quickReplies: List<QuickReply>,
    val autoReplyRules: List<AutoReplyRule>,
    val staffMembers: List<StaffMember>,
    val sqlOrderSnapshots: List<SqlOrderSnapshotEntity>,
    val sqlWaypoints: List<RiderGpsWaypointEntity>,
    val analyzedDocuments: List<AnalyzedDocumentEntity>,
    val csvBackupText: String
)

data class DeveloperZipResult(
    val success: Boolean,
    val fileName: String,
    val displayPath: String,
    val contentUri: Uri? = null,
    val cacheFile: File? = null,
    val byteCount: Long = 0L,
    val entryNames: List<String> = emptyList(),
    val sourceFileCount: Int = 0,
    val errorMessage: String? = null
)

object DeveloperBundleExporter {

    const val SOURCE_ASSET_NAME = "developer_source_bundle.zip"

    fun buildZipFileName(business: Business, nowMillis: Long = System.currentTimeMillis()): String {
        val slug = business.name
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "workspace" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMillis))
        return "replypilot_${slug}_developer_bundle_${stamp}.zip"
    }

    internal fun maskPhone(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.length <= 4) "***" else "***${trimmed.takeLast(4)}"
    }

    internal fun maskEmail(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val at = trimmed.indexOf('@')
        return if (at <= 0) "***" else "***${trimmed.substring(at)}"
    }

    fun countBundledSourceFiles(context: Context): Int {
        return runCatching {
            context.assets.open(SOURCE_ASSET_NAME).use { input ->
                ZipInputStream(input.buffered()).use { zis ->
                    var count = 0
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (!entry.isDirectory) count++
                        zis.closeEntry()
                    }
                    count
                }
            }
        }.getOrDefault(0)
    }

    fun buildZipEntries(
        payload: DeveloperZipPayload,
        options: DeveloperZipOptions,
        nowMillis: Long = System.currentTimeMillis()
    ): LinkedHashMap<String, ByteArray> {
        val entries = LinkedHashMap<String, ByteArray>()
        val includedSummary = mutableListOf<String>()
        val prefix = if (options.includeFullAppSourceCode) "workspace_export/" else ""

        if (options.includeSqlDump) {
            val sqlDump = SqlOperationalRepository.buildPostgresCompatibleSqlDump(
                business = payload.business,
                orders = payload.sqlOrderSnapshots,
                waypoints = payload.sqlWaypoints,
                documents = payload.analyzedDocuments
            )
            val name = "${prefix}database_schema_and_data.sql"
            entries[name] = sqlDump.toByteArray(Charsets.UTF_8)
            includedSummary += name
        }

        if (options.includeJsonWorkspace) {
            val json = buildWorkspaceJson(payload, options.redactCustomerPii, nowMillis)
            val name = "${prefix}workspace_full_export.json"
            entries[name] = json.toString(2).toByteArray(Charsets.UTF_8)
            includedSummary += name
        }

        if (options.includeCsvBackup) {
            val csvText = if (options.redactCustomerPii) {
                buildRedactedCsv(payload)
            } else {
                payload.csvBackupText
            }
            val name = "${prefix}workspace_backup.csv"
            entries[name] = csvText.toByteArray(Charsets.UTF_8)
            includedSummary += name
        }

        if (options.includeThemeAndArchitecture) {
            val themeJson = buildThemeAndDesignJson(payload.business, payload.themeMode)
            val themeName = "${prefix}theme_and_design_tokens.json"
            entries[themeName] = themeJson.toString(2).toByteArray(Charsets.UTF_8)
            includedSummary += themeName

            val archJson = buildArchitectureAndSdkJson(payload, nowMillis)
            val archName = "${prefix}app_architecture_and_sdks.json"
            entries[archName] = archJson.toString(2).toByteArray(Charsets.UTF_8)
            includedSummary += archName
        }

        val readme = buildDeveloperReadme(payload, options, includedSummary, nowMillis)
        entries["README_DEVELOPER.md"] = readme.toByteArray(Charsets.UTF_8)
        return entries
    }

    fun writeZipBytes(entries: Map<String, ByteArray>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (entryName, bytes) ->
                val entry = ZipEntry(entryName)
                zos.putNextEntry(entry)
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    internal data class WrittenZipStats(
        val allEntryNames: List<String>,
        val sourceFileCount: Int
    )

    internal fun writeCombinedZipToFile(
        targetFile: File,
        entries: Map<String, ByteArray>,
        bundledSourceStream: InputStream?
    ): WrittenZipStats {
        val seenNames = LinkedHashSet<String>()
        var sourceCount = 0
        ZipOutputStream(FileOutputStream(targetFile).buffered()).use { zos ->
            if (bundledSourceStream != null) {
                ZipInputStream(bundledSourceStream.buffered()).use { zis ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val srcEntry = zis.nextEntry ?: break
                        if (!srcEntry.isDirectory && seenNames.add(srcEntry.name)) {
                            zos.putNextEntry(ZipEntry(srcEntry.name))
                            while (true) {
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                zos.write(buffer, 0, read)
                            }
                            zos.closeEntry()
                            sourceCount++
                        }
                        zis.closeEntry()
                    }
                }
            }
            entries.forEach { (entryName, bytes) ->
                if (seenNames.add(entryName)) {
                    zos.putNextEntry(ZipEntry(entryName))
                    zos.write(bytes)
                    zos.closeEntry()
                }
            }
        }
        return WrittenZipStats(
            allEntryNames = seenNames.toList(),
            sourceFileCount = sourceCount
        )
    }

    suspend fun downloadDeveloperZipBundle(
        context: Context,
        payload: DeveloperZipPayload,
        options: DeveloperZipOptions,
        nowMillis: Long = System.currentTimeMillis(),
        sourceZipStreamProvider: (() -> InputStream?)? = null
    ): DeveloperZipResult = withContext(Dispatchers.IO) {
        val fileName = buildZipFileName(payload.business, nowMillis)
        return@withContext try {
            val entries = buildZipEntries(payload, options, nowMillis)
            val cacheDir = File(context.cacheDir, "developer_exports").apply { if (!exists()) mkdirs() }
            val cacheFile = File(cacheDir, fileName)

            val bundledStream: InputStream? = if (options.includeFullAppSourceCode) {
                if (sourceZipStreamProvider != null) {
                    sourceZipStreamProvider()
                } else {
                    runCatching { context.assets.open(SOURCE_ASSET_NAME) }.getOrNull()
                }
            } else {
                null
            }

            if (options.includeFullAppSourceCode && bundledStream == null) {
                return@withContext DeveloperZipResult(
                    success = false,
                    fileName = fileName,
                    displayPath = "",
                    errorMessage = "Bundled app source archive was not found in this build. Rebuild the APK and try again."
                )
            }

            val stats = bundledStream.use { stream ->
                writeCombinedZipToFile(
                    targetFile = cacheFile,
                    entries = entries,
                    bundledSourceStream = stream
                )
            }
            val totalBytes = cacheFile.length()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/zip")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ReplyPilot/Developer")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(cacheFile).buffered().use { input ->
                            input.copyTo(out)
                        }
                        out.flush()
                    }
                    values.clear()
                    values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    return@withContext DeveloperZipResult(
                        success = true,
                        fileName = fileName,
                        displayPath = "Downloads/ReplyPilot/Developer/$fileName",
                        contentUri = uri,
                        cacheFile = cacheFile,
                        byteCount = totalBytes,
                        entryNames = stats.allEntryNames,
                        sourceFileCount = stats.sourceFileCount
                    )
                }
            }

            // Fallback for API 24-28 or Robolectric environments without MediaStore insert support
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "developer_exports")
            val targetDir = File(baseDir, "ReplyPilot/Developer").apply { if (!exists()) mkdirs() }
            val outFile = File(targetDir, fileName)
            FileInputStream(cacheFile).buffered().use { input ->
                FileOutputStream(outFile).use { out ->
                    input.copyTo(out)
                }
            }
            val uri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            }.getOrElse { Uri.fromFile(outFile) }

            DeveloperZipResult(
                success = true,
                fileName = fileName,
                displayPath = outFile.absolutePath,
                contentUri = uri,
                cacheFile = cacheFile,
                byteCount = totalBytes,
                entryNames = stats.allEntryNames,
                sourceFileCount = stats.sourceFileCount
            )
        } catch (e: Exception) {
            DeveloperZipResult(
                success = false,
                fileName = fileName,
                displayPath = "",
                errorMessage = e.localizedMessage ?: "Failed to build developer ZIP bundle."
            )
        }
    }

    private fun buildRedactedCsv(payload: DeveloperZipPayload): String {
        val biz = payload.business
        val sb = StringBuilder()
        sb.appendLine("# ReplyPilot Business Export (PII Redacted) - ${biz.name}")
        sb.appendLine("# Customers (${payload.customers.size})")
        sb.appendLine("Name,Phone,Orders,TotalSpentNaira,TotalPaidNaira,OutstandingNaira")
        payload.customers.forEach { c ->
            sb.appendLine("\"${c.name}\",\"${maskPhone(c.phone)}\",${c.totalOrders},${c.totalSpentKobo / 100},${c.totalPaidKobo / 100},${c.outstandingBalanceKobo / 100}")
        }
        sb.appendLine()
        sb.appendLine("# Orders (${payload.orders.size})")
        sb.appendLine("OrderNumber,Customer,TotalNaira,PaidNaira,OutstandingNaira,OrderStatus,PaymentStatus")
        payload.orders.forEach { o ->
            sb.appendLine("\"${o.orderNumber}\",\"${o.customerName}\",${o.totalKobo / 100},${o.amountPaidKobo / 100},${o.outstandingKobo / 100},${o.orderStatus},${o.paymentStatus}")
        }
        sb.appendLine()
        sb.appendLine("# Products (${payload.products.size})")
        sb.appendLine("SKU,Name,Category,SellingNaira,CostNaira,AvailableQty")
        payload.products.forEach { p ->
            sb.appendLine("\"${p.sku}\",\"${p.name}\",\"${p.category}\",${p.sellingPriceKobo / 100},${p.costPriceKobo / 100},${p.availableQty}")
        }
        return sb.toString()
    }

    private fun buildWorkspaceJson(
        payload: DeveloperZipPayload,
        redactPii: Boolean,
        nowMillis: Long
    ): JSONObject {
        val biz = payload.business
        val root = JSONObject()
        root.put("schemaVersion", "1.0")
        root.put("exportedAtMillis", nowMillis)
        root.put("piiRedacted", redactPii)
        root.put("authMode", if (payload.isCloudAuthenticated) "CLOUD_FIREBASE" else "LOCAL_DEVICE_MODE")
        root.put("actingRole", payload.actingRole.name)

        root.put("business", JSONObject().apply {
            put("id", biz.id)
            put("name", biz.name)
            put("category", biz.category)
            put("ownerName", biz.ownerName.orEmpty())
            put("email", if (redactPii) maskEmail(biz.email) else biz.email.orEmpty())
            put("phone", if (redactPii) maskPhone(biz.phone) else biz.phone.orEmpty())
            put("whatsappNumber", if (redactPii) maskPhone(biz.whatsappNumber) else biz.whatsappNumber.orEmpty())
            put("state", biz.state ?: "Lagos")
            put("currency", biz.currency)
            put("brandingMode", biz.brandingMode)
            put("themeMode", biz.themeMode)
            put("whatsappConnected", biz.whatsappConnected == true)
            put("paymentGatewayProvider", biz.paymentGatewayProvider ?: "NONE")
            put("paymentGatewayEnabled", biz.paymentGatewayEnabled == true)
            put("defaultDeliveryFeeKobo", biz.defaultDeliveryFeeKobo ?: 0L)
            put("deliveryAreas", JSONArray(biz.deliveryAreas.orEmpty()))
        })

        root.put("customers", JSONArray().apply {
            payload.customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", if (redactPii) maskPhone(c.phone) else c.phone)
                    put("email", if (redactPii) maskEmail(c.email) else c.email.orEmpty())
                    put("state", c.state.orEmpty())
                    put("totalOrders", c.totalOrders)
                    put("totalSpentKobo", c.totalSpentKobo)
                    put("outstandingBalanceKobo", c.outstandingBalanceKobo)
                })
            }
        })

        root.put("products", JSONArray().apply {
            payload.products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("sku", p.sku)
                    put("name", p.name)
                    put("category", p.category)
                    put("sellingPriceKobo", p.sellingPriceKobo)
                    put("costPriceKobo", p.costPriceKobo)
                    put("availableQty", p.availableQty)
                    put("lowStockThreshold", p.lowStockThreshold)
                    put("publicListingEnabled", p.publicListingEnabled)
                })
            }
        })

        root.put("orders", JSONArray().apply {
            payload.orders.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("orderNumber", o.orderNumber)
                    put("customerName", o.customerName)
                    put("customerPhone", if (redactPii) maskPhone(o.customerPhone) else o.customerPhone.orEmpty())
                    put("totalKobo", o.totalKobo)
                    put("amountPaidKobo", o.amountPaidKobo)
                    put("outstandingKobo", o.outstandingKobo)
                    put("orderStatus", o.orderStatus)
                    put("paymentStatus", o.paymentStatus)
                    put("paymentMethod", o.paymentMethod)
                    put("deliveryState", o.deliveryState.orEmpty())
                    put("deliveryStatus", o.deliveryStatus.orEmpty())
                    put("courierName", o.courierName.orEmpty())
                })
            }
        })

        root.put("leads", JSONArray().apply {
            payload.leads.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("customerName", l.customerName)
                    put("phone", if (redactPii) maskPhone(l.phone) else l.phone)
                    put("sourceChannel", l.sourceChannel)
                    put("stage", l.stage)
                    put("buyingIntent", l.buyingIntent)
                    put("estimatedValueKobo", l.estimatedValueKobo)
                })
            }
        })

        root.put("deliveries", JSONArray().apply {
            payload.deliveries.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("orderNumber", d.orderNumber)
                    put("customerName", d.customerName)
                    put("riderName", d.riderName)
                    put("deliveryCity", d.deliveryCity.orEmpty())
                    put("deliveryZone", d.deliveryZone.orEmpty())
                    put("ledgerStatus", d.ledgerStatus)
                    put("expectedCashKobo", d.expectedCashKobo)
                    put("remittedAmountKobo", d.remittedAmountKobo)
                })
            }
        })

        root.put("autoReplyRules", JSONArray().apply {
            payload.autoReplyRules.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("ruleName", r.ruleName)
                    put("matchType", r.matchType)
                    put("replyMode", r.replyMode)
                    put("enabled", r.enabled)
                    put("priority", r.priority)
                    put("triggerKeywords", JSONArray(r.triggerKeywords))
                })
            }
        })

        root.put("quickRepliesCount", payload.quickReplies.size)
        root.put("conversationsCount", payload.conversations.size)
        root.put("followUpsCount", payload.followUps.size)
        root.put("staffCount", payload.staffMembers.size)
        return root
    }

    private fun buildThemeAndDesignJson(business: Business, themeMode: ThemeMode): JSONObject {
        val primaryColor = LogoBrandingEngine.parseHexColor(business.brandPrimaryHex, ReplyPilotPrimaryGreen)
        val secondaryColor = LogoBrandingEngine.parseHexColor(business.brandSecondaryHex, ReplyPilotSidebarDark)
        val atmosphere = LogoBrandingEngine.deriveAtmospherePalette(
            primary = primaryColor,
            secondary = secondaryColor,
            isDark = themeMode == ThemeMode.DARK
        )
        return JSONObject().apply {
            put("brandingMode", business.brandingMode)
            put("themeMode", themeMode.name)
            put("brandPrimaryHex", business.brandPrimaryHex ?: "#176B4D")
            put("brandSecondaryHex", business.brandSecondaryHex ?: "#0E231D")
            put("brandAccentHex", business.brandAccentHex ?: "#E6F4EE")
            put("hasCustomLogo", !business.logoUrl.isNullOrBlank())
            put("derivedAtmosphere", JSONObject().apply {
                put("primaryArgb", String.format("#%08X", primaryColor.toArgb()))
                put("canvasBackgroundArgb", String.format("#%08X", atmosphere.canvasBackground.toArgb()))
                put("auraPrimaryArgb", String.format("#%08X", atmosphere.auraPrimary.toArgb()))
                put("auraComplementArgb", String.format("#%08X", atmosphere.auraComplement.toArgb()))
                put("heroHighlightArgb", String.format("#%08X", atmosphere.heroHighlight.toArgb()))
            })
        }
    }

    private fun buildArchitectureAndSdkJson(
        payload: DeveloperZipPayload,
        nowMillis: Long
    ): JSONObject {
        return JSONObject().apply {
            put("exportedAtMillis", nowMillis)
            put("applicationId", BuildConfig.APPLICATION_ID)
            put("versionName", BuildConfig.VERSION_NAME)
            put("versionCode", BuildConfig.VERSION_CODE)
            put("isDebugBuild", BuildConfig.DEBUG)
            put("operator", JSONObject().apply {
                put("legalName", OperatorBusinessDetails.LEGAL_NAME)
                put("supportEmail", OperatorBusinessDetails.SUPPORT_EMAIL)
                put("privacyEmail", OperatorBusinessDetails.PRIVACY_EMAIL)
            })
            put("compliancePreferences", JSONObject().apply {
                put("consentBannerSaved", payload.compliancePreferences.consentBannerSaved)
                put("essentialStorageAccepted", payload.compliancePreferences.essentialStorageAccepted)
                put("diagnosticsOptIn", payload.compliancePreferences.diagnosticsOptIn)
                put("marketingOptIn", payload.compliancePreferences.marketingOptIn)
                put("age18PlusConfirmed", payload.compliancePreferences.age18PlusConfirmed)
            })
            put("navigationRoutes", JSONArray().apply {
                PrimaryNavDestinations.forEach { dest ->
                    put(JSONObject().apply {
                        put("route", dest.route)
                        put("label", dest.label)
                        put("section", dest.section.name)
                    })
                }
            })
            put("sdkAudit", JSONArray().apply {
                ComplianceCatalog.sdkAuditEntries.forEach { sdk ->
                    put(JSONObject().apply {
                        put("name", sdk.name)
                        put("provider", sdk.provider)
                        put("purpose", sdk.purpose)
                        put("adTracking", sdk.adTracking)
                    })
                }
            })
            put("licenses", JSONArray().apply {
                ComplianceCatalog.licenseAssetEntries.forEach { lic ->
                    put(JSONObject().apply {
                        put("category", lic.category)
                        put("source", lic.source)
                        put("license", lic.license)
                    })
                }
            })
        }
    }

    private fun buildDeveloperReadme(
        payload: DeveloperZipPayload,
        options: DeveloperZipOptions,
        includedFiles: List<String>,
        nowMillis: Long
    ): String {
        val stamp = DateFormatters.formatEpochMillis(nowMillis)
        return buildString {
            appendLine("# ReplyPilot Developer Project & Bundle Export")
            appendLine()
            appendLine("- **Workspace:** ${payload.business.name} (`${payload.business.id}`)")
            appendLine("- **Application ID:** `${BuildConfig.APPLICATION_ID}`")
            appendLine("- **Version:** `${BuildConfig.VERSION_NAME}` (build `${BuildConfig.VERSION_CODE}`)")
            appendLine("- **Exported At:** $stamp")
            appendLine("- **Full App Source Included:** ${options.includeFullAppSourceCode}")
            appendLine("- **PII Redacted:** ${options.redactCustomerPii}")
            appendLine()
            if (options.includeFullAppSourceCode) {
                appendLine("## Opening & Editing in Android Studio")
                appendLine("1. Extract this `.zip` archive into a folder.")
                appendLine("2. Open the extracted folder directly in **Android Studio** (it contains `settings.gradle.kts`, `build.gradle.kts`, `gradle/`, `app/build.gradle.kts`, and `app/src/`).")
                appendLine("3. Copy `.env.example` to `.env` and add your `MAPS_API_KEY` if building locally.")
                appendLine("4. Edit any Kotlin, Jetpack Compose, or resource files directly under `app/src/main/`.")
                appendLine()
            }
            appendLine("## Included Workspace Export Files")
            includedFiles.forEach { appendLine("- `$it`") }
            appendLine("- `README_DEVELOPER.md`")
        }
    }
}
