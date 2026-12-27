package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Business
import com.example.security.ComplianceManager
import com.example.security.CompliancePreferences
import com.example.ui.components.ConsentBanner
import com.example.ui.screens.LegalAndPrivacyScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.ReplyPilotTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h900dp")
class ComplianceRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBusiness = Business(
        id = "biz_compliance_1",
        ownerId = "owner_1",
        name = "MTC Auto Spares",
        ownerName = "Chidi Okafor",
        category = "Automobile Spare Parts",
        currency = "₦"
    )

    @Test
    fun compliance_manager_defaults_optional_consents_off_and_supports_unsubscribe_and_clear() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplianceManager.clearAll(context)

        val initial = ComplianceManager.loadPreferences(context)
        assertFalse(initial.consentBannerSaved)
        assertFalse(initial.diagnosticsOptIn)
        assertFalse(initial.marketingOptIn)
        assertFalse(initial.age18PlusConfirmed)

        val essentialOnly = ComplianceManager.acceptEssentialOnly(context)
        assertTrue(essentialOnly.consentBannerSaved)
        assertFalse(essentialOnly.diagnosticsOptIn)
        assertFalse(essentialOnly.marketingOptIn)

        val savedOnboarding = ComplianceManager.saveOnboardingConsents(
            context = context,
            age18PlusConfirmed = true,
            policiesAccepted = true,
            marketingOptIn = true
        )
        assertTrue(savedOnboarding.age18PlusConfirmed)
        assertTrue(savedOnboarding.policiesAcceptedAtMillis > 0L)
        assertTrue(savedOnboarding.marketingOptIn)

        val unsubscribed = ComplianceManager.unsubscribeFromMarketing(context)
        assertFalse(unsubscribed.marketingOptIn)
        assertTrue(unsubscribed.unsubscribedAtMillis > 0L)

        val cleared = ComplianceManager.clearAll(context)
        assertFalse(cleared.consentBannerSaved)
        assertFalse(cleared.marketingOptIn)
        assertFalse(cleared.age18PlusConfirmed)
    }

    @Test
    fun consent_banner_provides_essential_only_and_unchecked_custom_marketing_option() {
        var essentialOnlyClicks = 0
        var savedDiagnostics: Boolean? = null
        var savedMarketing: Boolean? = null

        composeRule.setContent {
            ReplyPilotTheme {
                ConsentBanner(
                    preferences = CompliancePreferences(),
                    onAcceptEssentialOnly = { essentialOnlyClicks++ },
                    onAcceptAllSelected = { diag, mkt ->
                        savedDiagnostics = diag
                        savedMarketing = mkt
                    },
                    onReadPolicies = {}
                )
            }
        }

        composeRule.onNodeWithTag("consent_banner_card").assertIsDisplayed()
        composeRule.onNodeWithTag("consent_essential_only_button").performClick()
        assertEquals(1, essentialOnlyClicks)

        composeRule.onNodeWithTag("consent_customize_button").performClick()
        composeRule.onNodeWithTag("consent_dialog_marketing_checkbox").assertIsOff()
        composeRule.onNodeWithTag("consent_dialog_save_button").performClick()
        assertEquals(false, savedDiagnostics)
        assertEquals(false, savedMarketing)
    }

    @Test
    fun onboarding_requires_age_and_policy_consent_while_marketing_starts_unchecked() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ComplianceManager.clearAll(context)
        var completedCount = 0

        composeRule.setContent {
            ReplyPilotTheme {
                OnboardingScreen(
                    defaultOwnerName = "Chidi Okafor",
                    defaultEmail = "chidi@example.com",
                    isSaving = false,
                    canDismiss = false,
                    previewPalette = null,
                    onAnalyzeLogo = {},
                    onDismiss = {},
                    onComplete = { _, _, _, _, _, _, _, _, _, _, _, _, _ ->
                        completedCount++
                    }
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_business_name").performScrollTo().performTextInput("MTC Auto Spares")
        composeRule.onNodeWithTag("onboarding_age_consent_checkbox").performScrollTo().assertIsOff()
        composeRule.onNodeWithTag("onboarding_policy_consent_checkbox").performScrollTo().assertIsOff()
        composeRule.onNodeWithTag("onboarding_marketing_consent_checkbox").performScrollTo().assertIsOff()

        // Trying to submit before checking required Age + Policy checkboxes is blocked
        composeRule.onNodeWithTag("onboarding_submit_button").performScrollTo().performClick()
        assertEquals(0, completedCount)

        // Check Age 18+ and Policies, leave optional marketing OFF
        composeRule.onNodeWithTag("onboarding_age_consent_checkbox").performScrollTo().performClick().assertIsOn()
        composeRule.onNodeWithTag("onboarding_policy_consent_checkbox").performScrollTo().performClick().assertIsOn()
        composeRule.onNodeWithTag("onboarding_submit_button").performScrollTo().performClick()

        assertEquals(1, completedCount)
        val saved = ComplianceManager.loadPreferences(context)
        assertTrue(saved.age18PlusConfirmed)
        assertFalse(saved.marketingOptIn)
    }

    @Test
    fun legal_and_privacy_screen_renders_policies_sdk_audit_unsubscribe_and_data_deletion() {
        var unsubscribedCount = 0
        var confirmedDeleteCount = 0

        composeRule.setContent {
            ReplyPilotTheme {
                LegalAndPrivacyScreen(
                    business = sampleBusiness,
                    compliancePreferences = CompliancePreferences(
                        consentBannerSaved = true,
                        diagnosticsOptIn = false,
                        marketingOptIn = true
                    ),
                    isExpanded = true,
                    onUpdateConsentChoices = { _, _ -> },
                    onAcceptEssentialOnly = {},
                    onUnsubscribeMarketing = { unsubscribedCount++ },
                    onExportCsv = { "header\nrow" },
                    onConfirmDeleteAllData = { confirmedDeleteCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("legal_business_details_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("legal_unsubscribe_button").performScrollTo().performClick()
        assertEquals(1, unsubscribedCount)

        composeRule.onNodeWithTag("legal_tab_privacy").performScrollTo().performClick()
        composeRule.onNodeWithTag("policy_section_privacy_collection").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("policy_section_cookie_storage").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("policy_section_age_kids").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("legal_tab_terms").performScrollTo().performClick()
        composeRule.onNodeWithTag("policy_section_terms_usage").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("policy_section_refund_plans").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("legal_tab_sdks").performScrollTo().performClick()
        composeRule.onNodeWithTag("legal_sdk_audit_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("0 Ad SDKs").assertIsDisplayed()
        composeRule.onNodeWithTag("legal_licenses_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("legal_tab_overview").performScrollTo().performClick()
        composeRule.onNodeWithTag("legal_delete_my_data_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("legal_confirm_delete_data_button").performClick()
        assertEquals(1, confirmedDeleteCount)
    }

    @Test
    fun derived_atmosphere_muted_text_passes_wcag_aa_contrast_in_light_and_dark_modes() {
        val lightAtmosphere = com.example.core.LogoBrandingEngine.deriveAtmospherePalette(
            primary = androidx.compose.ui.graphics.Color(0xFF1B4B7A),
            secondary = androidx.compose.ui.graphics.Color(0xFF0E1F33),
            isDark = false
        )
        val darkAtmosphere = com.example.core.LogoBrandingEngine.deriveAtmospherePalette(
            primary = androidx.compose.ui.graphics.Color(0xFF1B4B7A),
            secondary = androidx.compose.ui.graphics.Color(0xFF0E1F33),
            isDark = true
        )
        assertTrue(
            com.example.security.AccessibilityContrastUtils.meetsWcagAaNormalText(
                lightAtmosphere.mutedText,
                com.example.ui.theme.ReplyPilotCardWhite
            )
        )
        assertTrue(
            com.example.security.AccessibilityContrastUtils.meetsWcagAaNormalText(
                lightAtmosphere.mutedText,
                lightAtmosphere.canvasBackground
            )
        )
        assertTrue(
            com.example.security.AccessibilityContrastUtils.meetsWcagAaNormalText(
                darkAtmosphere.mutedText,
                darkAtmosphere.darkCardSurface
            )
        )
        assertTrue(
            com.example.security.AccessibilityContrastUtils.meetsWcagAaNormalText(
                darkAtmosphere.mutedText,
                darkAtmosphere.darkElevatedSurface
            )
        )
    }
}
