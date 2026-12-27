package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.DeveloperBundleExporter
import com.example.core.DeveloperZipOptions
import com.example.core.DeveloperZipPayload
import com.example.core.DeveloperZipResult
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.StaffRole
import com.example.data.model.ThemeMode
import com.example.data.model.UserAccount
import com.example.security.BiometricAvailability
import com.example.security.BiometricSecuritySettings
import com.example.security.CompliancePreferences
import com.example.security.DeveloperAccessManager
import com.example.security.DeveloperAccessStatus
import com.example.ui.screens.DeveloperExportSection
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ReplyPilotTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h900dp")
class DeveloperExportRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBusiness = Business(
        id = "biz_dev_1",
        ownerId = "owner_dev_1",
        name = "MTC Auto Spares",
        ownerName = "Viko Dev",
        email = "merchant@mtcautospares.ng",
        phone = "+2348012345678",
        category = "Automobile Spare Parts",
        currency = "₦"
    )

    private fun buildSamplePayload(): DeveloperZipPayload = DeveloperZipPayload(
        business = sampleBusiness,
        userAccount = UserAccount(
            id = "u1",
            userId = "u1",
            fullName = "Viko Dev",
            email = DeveloperAccessManager.AUTHORIZED_DEVELOPER_EMAIL
        ),
        actingRole = StaffRole.OWNER,
        isCloudAuthenticated = true,
        themeMode = ThemeMode.DARK,
        compliancePreferences = CompliancePreferences(consentBannerSaved = true),
        customers = listOf(
            Customer(
                id = "c1",
                businessId = sampleBusiness.id,
                name = "Ada Obi",
                phone = "+2348099887766",
                email = "ada.obi@example.ng"
            )
        ),
        products = listOf(
            Product(
                id = "p1",
                businessId = sampleBusiness.id,
                name = "Brake Pad Set",
                sku = "BP-001",
                sellingPriceKobo = 2500000L,
                costPriceKobo = 1800000L,
                availableQty = 12L
            )
        ),
        orders = listOf(
            Order(
                id = "o1",
                businessId = sampleBusiness.id,
                orderNumber = "RP-1001",
                customerName = "Ada Obi",
                customerPhone = "+2348099887766",
                totalKobo = 2500000L
            )
        ),
        leads = emptyList(),
        followUps = emptyList(),
        deliveries = emptyList(),
        conversations = emptyList(),
        quickReplies = emptyList(),
        autoReplyRules = emptyList(),
        staffMembers = emptyList(),
        sqlOrderSnapshots = emptyList(),
        sqlWaypoints = emptyList(),
        analyzedDocuments = emptyList(),
        csvBackupText = "Name,Phone\n\"Ada Obi\",\"+2348099887766\"\n"
    )

    @Test
    fun developer_access_manager_restricts_non_owners_and_unauthorized_emails() {
        val repEval = DeveloperAccessManager.evaluateAccess(
            actingRole = StaffRole.SALES_REP,
            isCloudAuthenticated = true,
            signedInEmail = DeveloperAccessManager.AUTHORIZED_DEVELOPER_EMAIL,
            developerModeUnlocked = true
        )
        assertEquals(DeveloperAccessStatus.ROLE_RESTRICTED, repEval.status)
        assertFalse(repEval.isAuthorized)

        val accountantEval = DeveloperAccessManager.evaluateAccess(
            actingRole = StaffRole.ACCOUNTANT,
            isCloudAuthenticated = false,
            signedInEmail = null,
            developerModeUnlocked = true
        )
        assertEquals(DeveloperAccessStatus.ROLE_RESTRICTED, accountantEval.status)
        assertFalse(accountantEval.isAuthorized)

        val otherUserEval = DeveloperAccessManager.evaluateAccess(
            actingRole = StaffRole.OWNER,
            isCloudAuthenticated = true,
            signedInEmail = "someone.else@example.com",
            developerModeUnlocked = true
        )
        assertEquals(DeveloperAccessStatus.ACCOUNT_NOT_AUTHORIZED, otherUserEval.status)
        assertFalse(otherUserEval.isAuthorized)

        val lockedDevEval = DeveloperAccessManager.evaluateAccess(
            actingRole = StaffRole.OWNER,
            isCloudAuthenticated = true,
            signedInEmail = "DAMNVIKO@GMAIL.COM",
            developerModeUnlocked = false
        )
        assertEquals(DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK, lockedDevEval.status)
        assertTrue(lockedDevEval.isDeveloperAccountMatch)

        val unlockedDevEval = DeveloperAccessManager.evaluateAccess(
            actingRole = StaffRole.OWNER,
            isCloudAuthenticated = true,
            signedInEmail = "damnviko@gmail.com",
            developerModeUnlocked = true
        )
        assertEquals(DeveloperAccessStatus.AUTHORIZED, unlockedDevEval.status)
        assertTrue(unlockedDevEval.isAuthorized)
    }

    @Test
    fun developer_bundle_exporter_builds_valid_zip_with_full_app_source_and_excludes_secrets() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val payload = buildSamplePayload()

        // Verify Gradle bundled the real Android Studio project files into assets/developer_source_bundle.zip
        val bundledCount = DeveloperBundleExporter.countBundledSourceFiles(context)
        assertTrue("Expected bundled source files > 0, got $bundledCount", bundledCount > 10)

        // Verify full combined ZIP (App Source + Workspace Exports + PII Redaction)
        val result = DeveloperBundleExporter.downloadDeveloperZipBundle(
            context = context,
            payload = payload,
            options = DeveloperZipOptions(
                includeFullAppSourceCode = true,
                redactCustomerPii = true
            ),
            nowMillis = 1_765_000_000_000L
        )
        assertTrue(result.success)
        assertTrue(result.fileName.endsWith(".zip"))
        assertTrue(result.byteCount > 0L)
        assertTrue(result.sourceFileCount > 10)
        val cacheFile = result.cacheFile!!
        assertTrue(cacheFile.exists())

        val unpacked = linkedMapOf<String, String>()
        ZipInputStream(cacheFile.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                unpacked[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
            }
        }

        // Editable Android Studio project files
        assertTrue(unpacked.containsKey("settings.gradle.kts"))
        assertTrue(unpacked.containsKey("app/build.gradle.kts"))
        assertTrue(unpacked.containsKey("app/src/main/java/com/example/MainActivity.kt"))
        assertTrue(unpacked.containsKey("app/src/main/java/com/example/core/DeveloperBundleExporter.kt"))
        assertTrue(unpacked.containsKey("README_DEVELOPER.md"))

        // Workspace exports neatly organized under workspace_export/
        assertTrue(unpacked.containsKey("workspace_export/database_schema_and_data.sql"))
        assertTrue(unpacked.containsKey("workspace_export/workspace_full_export.json"))
        assertTrue(unpacked.containsKey("workspace_export/workspace_backup.csv"))
        assertTrue(unpacked.containsKey("workspace_export/theme_and_design_tokens.json"))
        assertTrue(unpacked.containsKey("workspace_export/app_architecture_and_sdks.json"))

        // Secrets & keystores strictly excluded
        assertFalse(unpacked.keys.any { it.endsWith(".env") || it.endsWith(".keystore") || it.endsWith(".jks") || it.endsWith(".base64") })

        val jsonText = unpacked.getValue("workspace_export/workspace_full_export.json")
        assertFalse(jsonText.contains("+2348099887766"))
        assertFalse(jsonText.contains("ada.obi@example.ng"))
        assertTrue(jsonText.contains("***7766"))
        assertTrue(jsonText.contains("***@example.ng"))
    }

    @Test
    fun settings_hides_developer_tab_for_non_owners_and_shows_for_owner() {
        composeRule.setContent {
            ReplyPilotTheme {
                SettingsScreen(
                    business = sampleBusiness,
                    allBusinesses = listOf(sampleBusiness),
                    userAccount = null,
                    staffMembers = emptyList(),
                    quickReplies = emptyList(),
                    previewPalette = null,
                    isExpanded = true,
                    actingRole = StaffRole.ACCOUNTANT,
                    onAnalyzeLogo = {},
                    onUpdateSettings = { _, _ -> },
                    onSwitchBusiness = {},
                    onCreateBusiness = {},
                    onSaveStaff = { _, _, _, _, _, _, _ -> },
                    onDeleteStaff = {},
                    onSaveQuickReply = { _, _, _, _ -> },
                    onDeleteQuickReply = {},
                    onExportCsv = { "" },
                    onSignOut = {}
                )
            }
        }
        composeRule.onNodeWithTag("settings_tab_developer").assertDoesNotExist()
    }

    @Test
    fun developer_export_section_unlocks_and_downloads_full_app_zip_for_owner() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DeveloperAccessManager.clearAll(context)
        var generatedOptions: DeveloperZipOptions? = null

        composeRule.setContent {
            ReplyPilotTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DeveloperExportSection(
                        business = sampleBusiness,
                        actingRole = StaffRole.OWNER,
                        isCloudAuthenticated = true,
                        signedInEmail = DeveloperAccessManager.AUTHORIZED_DEVELOPER_EMAIL,
                        securitySettings = BiometricSecuritySettings(protectSensitiveExports = false),
                        biometricAvailability = BiometricAvailability.NONE_ENROLLED,
                        onGenerateDeveloperZip = { opts ->
                            generatedOptions = opts
                            DeveloperZipResult(
                                success = true,
                                fileName = "replypilot_mtc_auto_spares_developer_bundle.zip",
                                displayPath = "Downloads/ReplyPilot/Developer/replypilot_mtc_auto_spares_developer_bundle.zip",
                                byteCount = 245760L,
                                entryNames = listOf("settings.gradle.kts", "app/build.gradle.kts", "README_DEVELOPER.md"),
                                sourceFileCount = 82
                            )
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("developer_unlock_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("developer_download_source_only_button").performScrollTo().performClick()

        composeRule.waitForIdle()
        assertTrue(generatedOptions?.includeFullAppSourceCode == true)
        assertFalse(generatedOptions?.includeSqlDump == true)
        composeRule.onNodeWithTag("developer_zip_result_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ZIP Ready: replypilot_mtc_auto_spares_developer_bundle.zip").performScrollTo().assertIsDisplayed()
    }
}
