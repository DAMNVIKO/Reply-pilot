package com.example.security

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

data class CompliancePreferences(
    val consentBannerSaved: Boolean = false,
    val essentialStorageAccepted: Boolean = true,
    val diagnosticsOptIn: Boolean = false,
    val marketingOptIn: Boolean = false,
    val age18PlusConfirmed: Boolean = false,
    val policiesAcceptedAtMillis: Long = 0L,
    val consentUpdatedAtMillis: Long = 0L,
    val unsubscribedAtMillis: Long = 0L
)

data class CompliancePolicySection(
    val id: String,
    val title: String,
    val summary: String,
    val bullets: List<String>
)

data class SdkAuditEntry(
    val name: String,
    val provider: String,
    val purpose: String,
    val dataProcessed: String,
    val adTracking: String
)

data class LicenseAssetEntry(
    val category: String,
    val source: String,
    val license: String,
    val notes: String
)

object OperatorBusinessDetails {
    const val LEGAL_NAME = "ReplyPilot Commerce Technologies Ltd."
    const val REGISTRATION_STATUS = "Nigerian Merchant Operations Platform"
    const val SUPPORT_EMAIL = "support@replypilot.app"
    const val PRIVACY_EMAIL = "privacy@replypilot.app"
    const val REFUND_EMAIL = "refunds@replypilot.app"
    const val SUPPORT_PHONE = "+234 800 737 5974"
    const val PHYSICAL_ADDRESS = "Plot 14 Admiralty Road, Lekki Phase 1, Lagos, Nigeria"
    const val OPERATING_HOURS = "Mon–Sat, 8:30 AM – 6:00 PM WAT"
}

object AccessibilityContrastUtils {
    fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = foreground.luminance().toDouble()
        val l2 = background.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    fun meetsWcagAaNormalText(foreground: Color, background: Color): Boolean =
        contrastRatio(foreground, background) >= 4.5
}

object ComplianceCatalog {
    const val LAST_UPDATED = "Updated December 2026"

    val minimalDataNotice = CompliancePolicySection(
        id = "minimal_data",
        title = "Data Minimization Commitment",
        summary = "ReplyPilot collects only the minimum details needed to operate your store workspace.",
        bullets = listOf(
            "Only Owner Name and Business Name are required during onboarding.",
            "Business email, WhatsApp number, street address, business logo, biometric lock, and App PIN are all optional.",
            "Device Mode lets you run your store locally without creating a cloud account.",
            "Zero third-party ad tracking, zero contact-list harvesting, and zero background microphone access."
        )
    )

    val privacyPolicySections = listOf(
        CompliancePolicySection(
            id = "privacy_collection",
            title = "1. What Data We Collect & Why",
            summary = "You stay in control of both your account details and the merchant records you enter.",
            bullets = listOf(
                "Account Info (Optional Cloud Sync): If you choose Google Sign-In, we store your name, email address, and Firebase UID to sync your businesses across devices.",
                "Merchant Workspace Records: Stock items, orders, customer notes, invoices, and rider ledger entries you create remain scoped strictly to your workspace.",
                "Optional Logo & Theme: Uploaded via the zero-permission Android Photo Picker and saved locally in app-private storage.",
                "Location (Only While Tracking): Coarse/fine location is requested only when you tap to broadcast live rider GPS on the Dispatch Map."
            )
        ),
        CompliancePolicySection(
            id = "privacy_ai_security",
            title = "2. AI Drafting, Security & Your Rights",
            summary = "Your operational data is protected in transit and removable at any time.",
            bullets = listOf(
                "Gemini AI Prompts: Only the active customer inquiry and relevant store pricing/policy context you choose to draft against are sent to Firebase AI Logic.",
                "App Check & Security: Requests are protected by Firebase App Check, and local PINs use PBKDF2-HMAC-SHA256 hashing with random per-device salts.",
                "Portability & Deletion: Export full CSV or PostgreSQL-compatible SQL backups anytime, or permanently wipe all local and session data in one confirmation step."
            )
        )
    )

    val termsOfServiceSections = listOf(
        CompliancePolicySection(
            id = "terms_usage",
            title = "1. Merchant Responsibilities & Acceptable Use",
            summary = "Fair, transparent terms with zero lock-in.",
            bullets = listOf(
                "Merchant Accuracy: You are responsible for verifying product prices, stock levels, bank details, and statutory taxes on PDF invoices you issue to buyers.",
                "AI Draft Review: Gemini AI replies, auto-reply simulations, and document summaries are drafting aids — review amounts and delivery timelines before sending.",
                "Prohibited Activity: You may not use ReplyPilot for spam broadcasts, counterfeit goods, fraud, or unlawful harassment.",
                "Termination: You may stop using the service, downgrade to the Free plan, or delete all workspace data at any time without penalty."
            )
        ),
        CompliancePolicySection(
            id = "terms_liability",
            title = "2. Availability & Third-Party Services",
            summary = "Clear boundaries without hidden legal traps.",
            bullets = listOf(
                "Third-Party Gateways: If you configure Paystack, Flutterwave, Monnify, or Meta WhatsApp links, transactions occur directly with those providers under their respective terms.",
                "No Surprise Fees: ReplyPilot never adds hidden surcharges onto your customer invoices or manual bank transfer records."
            )
        )
    )

    val refundPolicySections = listOf(
        CompliancePolicySection(
            id = "refund_plans",
            title = "1. AI Plan Cancellation & Refund Policy",
            summary = "Transparent billing with friction-free cancellation.",
            bullets = listOf(
                "Current Beta Pricing: Starter and Pro tiers are currently accessible at ₦0 during evaluation with no automatic card charges.",
                "1-Tap Downgrade: When paid subscriptions apply, you can downgrade to the Free tier anytime directly inside Pricing with zero cancellation fees or phone-call hoops.",
                "7-Day Refund Eligibility: Full refunds are issued within 7 calendar days of any paid plan charge or accidental renewal if the cycle's paid credits are unused, or pro-rata for verified billing errors via ${OperatorBusinessDetails.REFUND_EMAIL}."
            )
        ),
        CompliancePolicySection(
            id = "refund_merchant_orders",
            title = "2. Store Order Refunds & Ledger Records",
            summary = "Clear refund tracking inside Orders & PDF Receipts.",
            bullets = listOf(
                "Merchants can record full or partial customer refunds directly inside each order's payment ledger.",
                "Updated PDF invoices/receipts automatically reflect net paid amounts and any remaining balance."
            )
        )
    )

    val cookieAndStorageSections = listOf(
        CompliancePolicySection(
            id = "cookie_storage",
            title = "Local Storage & Mobile Cookie Equivalent Policy",
            summary = "ReplyPilot is a native Android app — we use zero web advertising cookies.",
            bullets = listOf(
                "Essential Security Preferences (SharedPreferences): Stores your optional Biometric lock state, salted App PIN hash, Tutorial checklist, and Cookie/Privacy consent choices.",
                "Operational Cache (Room SQLite): Stores offline-ready order snapshots, rider GPS waypoints, and analyzed document summaries strictly on-device.",
                "Authentication & Integrity Tokens (Firebase): Essential session tokens for Google Sign-In and Firebase App Check anti-abuse protection.",
                "Optional Categories Default OFF: Optional crash diagnostics and product update alerts remain unchecked unless you explicitly opt in."
            )
        )
    )

    val childrenAgePolicySections = listOf(
        CompliancePolicySection(
            id = "age_kids",
            title = "Age Requirement & Youth Protection (18+)",
            summary = "ReplyPilot is built for adult business operators and supervised merchant teams.",
            bullets = listOf(
                "Minimum Age: Account owners and store creators must be at least 18 years old (or 13–17 only under verifiable parent/guardian business supervision).",
                "No Child Profiling: We do not target children with ads, behavioral tracking, or age-inappropriate prompts.",
                "Deletion Upon Request: Parents or guardians may contact ${OperatorBusinessDetails.PRIVACY_EMAIL} or use in-app Data Deletion to remove any underage record immediately."
            )
        )
    )

    val sdkAuditEntries = listOf(
        SdkAuditEntry(
            name = "Firebase Auth & Jetpack Credential Manager",
            provider = "Google LLC",
            purpose = "Optional Google Sign-In authentication",
            dataProcessed = "Name, email, Firebase UID (only when user signs in)",
            adTracking = "None (Strictly functional auth)"
        ),
        SdkAuditEntry(
            name = "Cloud Firestore",
            provider = "Google Firebase",
            purpose = "Multi-device cloud sync for authenticated businesses",
            dataProcessed = "Store catalog, orders, chats & settings authored by user",
            adTracking = "None"
        ),
        SdkAuditEntry(
            name = "Firebase AI Logic (Gemini)",
            provider = "Google Firebase",
            purpose = "On-demand reply drafting, sales coaching & document Q&A",
            dataProcessed = "User-submitted prompt context & selected file bytes",
            adTracking = "None"
        ),
        SdkAuditEntry(
            name = "Firebase Cloud Messaging (FCM)",
            provider = "Google Firebase",
            purpose = "Real-time WhatsApp order & payment alerts (if permitted)",
            dataProcessed = "Device push token & opt-in notification channel settings",
            adTracking = "None"
        ),
        SdkAuditEntry(
            name = "Firebase App Check (reCAPTCHA)",
            provider = "Google Firebase",
            purpose = "API abuse prevention and app integrity verification",
            dataProcessed = "App attestation token",
            adTracking = "None"
        ),
        SdkAuditEntry(
            name = "Google Maps SDK & Play Services Location",
            provider = "Google LLC",
            purpose = "Dispatch map rendering & optional rider GPS tracking",
            dataProcessed = "Coordinates when rider dispatch / GPS broadcast is used",
            adTracking = "None"
        ),
        SdkAuditEntry(
            name = "AndroidX Room, Biometric & Coil",
            provider = "Android Jetpack / Open Source",
            purpose = "On-device SQL cache, optional fingerprint lock, logo display",
            dataProcessed = "Processed locally on device; zero external transmission",
            adTracking = "None"
        ),
        SdkAuditEntry(
            name = "Ad Networks & Behavioral Analytics SDKs",
            provider = "Audit Verification",
            purpose = "N/A — None integrated",
            dataProcessed = "0 bytes (No AdMob, Meta SDK, AppsFlyer, or ad trackers)",
            adTracking = "Zero ad SDKs present"
        )
    )

    val licenseAssetEntries = listOf(
        LicenseAssetEntry(
            category = "UI Icons & Symbols",
            source = "Google Material Icons (androidx.compose.material.icons)",
            license = "Apache License 2.0",
            notes = "Bundled open-source vector iconography with descriptive alt text."
        ),
        LicenseAssetEntry(
            category = "App Notification & Launcher Vectors",
            source = "ReplyPilot Bundled Drawables",
            license = "First-Party Project Assets",
            notes = "Custom XML vector assets; zero unlicensed third-party stock images."
        ),
        LicenseAssetEntry(
            category = "Merchant Logos",
            source = "User-Uploaded via Android Photo Picker",
            license = "100% Merchant-Owned",
            notes = "Uploaded logos belong strictly to the merchant and are stored locally."
        ),
        LicenseAssetEntry(
            category = "Android Jetpack, Room, Coil & Kotlin Coroutines",
            source = "Google / JetBrains / Coil Contributors",
            license = "Apache License 2.0",
            notes = "Open-source runtime libraries audited in app/build.gradle.kts."
        )
    )
}

object ComplianceManager {
    private const val PREFS_NAME = "replypilot_compliance_prefs"
    private const val KEY_BANNER_SAVED = "consent_banner_saved"
    private const val KEY_ESSENTIAL = "essential_accepted"
    private const val KEY_DIAGNOSTICS = "diagnostics_opt_in"
    private const val KEY_MARKETING = "marketing_opt_in"
    private const val KEY_AGE_18 = "age_18_plus_confirmed"
    private const val KEY_POLICIES_AT = "policies_accepted_at"
    private const val KEY_UPDATED_AT = "consent_updated_at"
    private const val KEY_UNSUBSCRIBED_AT = "unsubscribed_at"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPreferences(context: Context): CompliancePreferences {
        val p = prefs(context)
        return CompliancePreferences(
            consentBannerSaved = p.getBoolean(KEY_BANNER_SAVED, false),
            essentialStorageAccepted = p.getBoolean(KEY_ESSENTIAL, true),
            diagnosticsOptIn = p.getBoolean(KEY_DIAGNOSTICS, false),
            marketingOptIn = p.getBoolean(KEY_MARKETING, false),
            age18PlusConfirmed = p.getBoolean(KEY_AGE_18, false),
            policiesAcceptedAtMillis = p.getLong(KEY_POLICIES_AT, 0L),
            consentUpdatedAtMillis = p.getLong(KEY_UPDATED_AT, 0L),
            unsubscribedAtMillis = p.getLong(KEY_UNSUBSCRIBED_AT, 0L)
        )
    }

    fun acceptEssentialOnly(context: Context): CompliancePreferences {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .putBoolean(KEY_BANNER_SAVED, true)
            .putBoolean(KEY_ESSENTIAL, true)
            .putBoolean(KEY_DIAGNOSTICS, false)
            .putBoolean(KEY_MARKETING, false)
            .putLong(KEY_UPDATED_AT, now)
            .apply()
        return loadPreferences(context)
    }

    fun saveConsentChoices(
        context: Context,
        diagnosticsOptIn: Boolean,
        marketingOptIn: Boolean
    ): CompliancePreferences {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .putBoolean(KEY_BANNER_SAVED, true)
            .putBoolean(KEY_ESSENTIAL, true)
            .putBoolean(KEY_DIAGNOSTICS, diagnosticsOptIn)
            .putBoolean(KEY_MARKETING, marketingOptIn)
            .putLong(KEY_UPDATED_AT, now)
            .apply()
        return loadPreferences(context)
    }

    fun acceptRecommendedPreferences(context: Context): CompliancePreferences =
        saveConsentChoices(
            context = context,
            diagnosticsOptIn = true,
            marketingOptIn = false // Never auto-enroll users into marketing without explicit toggle
        )

    fun saveOnboardingConsents(
        context: Context,
        age18PlusConfirmed: Boolean,
        policiesAccepted: Boolean,
        marketingOptIn: Boolean
    ): CompliancePreferences {
        val now = System.currentTimeMillis()
        val editor = prefs(context).edit()
            .putBoolean(KEY_AGE_18, age18PlusConfirmed)
            .putBoolean(KEY_MARKETING, marketingOptIn)
            .putLong(KEY_UPDATED_AT, now)
        if (policiesAccepted) {
            editor.putLong(KEY_POLICIES_AT, now)
        }
        editor.apply()
        return loadPreferences(context)
    }

    fun unsubscribeFromMarketing(context: Context): CompliancePreferences {
        val now = System.currentTimeMillis()
        prefs(context).edit()
            .putBoolean(KEY_MARKETING, false)
            .putLong(KEY_UNSUBSCRIBED_AT, now)
            .putLong(KEY_UPDATED_AT, now)
            .apply()
        return loadPreferences(context)
    }

    fun setMarketingOptIn(context: Context, enabled: Boolean): CompliancePreferences {
        val now = System.currentTimeMillis()
        val editor = prefs(context).edit()
            .putBoolean(KEY_MARKETING, enabled)
            .putLong(KEY_UPDATED_AT, now)
        if (!enabled) {
            editor.putLong(KEY_UNSUBSCRIBED_AT, now)
        }
        editor.apply()
        return loadPreferences(context)
    }

    fun clearAll(context: Context): CompliancePreferences {
        prefs(context).edit().clear().apply()
        return loadPreferences(context)
    }
}
