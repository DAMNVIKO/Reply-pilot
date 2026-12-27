package com.example.security

import android.content.Context
import com.example.data.model.StaffRole

enum class DeveloperAccessStatus {
    AUTHORIZED,
    ROLE_RESTRICTED,
    ACCOUNT_NOT_AUTHORIZED,
    LOCKED_NEEDS_UNLOCK
}

data class DeveloperAccessEvaluation(
    val status: DeveloperAccessStatus,
    val title: String,
    val message: String,
    val isDeveloperAccountMatch: Boolean
) {
    val isAuthorized: Boolean
        get() = status == DeveloperAccessStatus.AUTHORIZED

    val canUnlock: Boolean
        get() = status == DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK
}

object DeveloperAccessManager {
    private const val PREFS_NAME = "replypilot_developer_access"
    private const val KEY_DEV_MODE_UNLOCKED = "developer_mode_unlocked"
    private const val KEY_LAST_ZIP_EXPORT_MILLIS = "last_zip_export_millis"

    const val AUTHORIZED_DEVELOPER_EMAIL = "damnviko@gmail.com"

    fun isDeveloperModeUnlocked(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DEV_MODE_UNLOCKED, false)
    }

    fun setDeveloperModeUnlocked(context: Context, unlocked: Boolean): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DEV_MODE_UNLOCKED, unlocked).apply()
        return unlocked
    }

    fun getLastExportTimestamp(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_ZIP_EXPORT_MILLIS, 0L)
    }

    fun recordExportTimestamp(context: Context, timestampMillis: Long = System.currentTimeMillis()) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_ZIP_EXPORT_MILLIS, timestampMillis).apply()
    }

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    fun isAuthorizedDeveloperEmail(email: String?): Boolean {
        val normalized = email?.trim()?.lowercase().orEmpty()
        return normalized.isNotEmpty() && normalized == AUTHORIZED_DEVELOPER_EMAIL
    }

    fun evaluateAccess(
        actingRole: StaffRole,
        isCloudAuthenticated: Boolean,
        signedInEmail: String?,
        developerModeUnlocked: Boolean
    ): DeveloperAccessEvaluation {
        if (actingRole != StaffRole.OWNER) {
            return DeveloperAccessEvaluation(
                status = DeveloperAccessStatus.ROLE_RESTRICTED,
                title = "Developer-Only Area Restricted",
                message = "Active role is ${actingRole.label}. Developer ZIP exports are strictly restricted to the Workspace Owner / Developer.",
                isDeveloperAccountMatch = false
            )
        }

        val emailMatch = isAuthorizedDeveloperEmail(signedInEmail)
        if (isCloudAuthenticated && !signedInEmail.isNullOrBlank() && !emailMatch) {
            return DeveloperAccessEvaluation(
                status = DeveloperAccessStatus.ACCOUNT_NOT_AUTHORIZED,
                title = "Developer Identity Required",
                message = "Signed-in account (${signedInEmail.trim()}) is not on the authorized developer allowlist ($AUTHORIZED_DEVELOPER_EMAIL).",
                isDeveloperAccountMatch = false
            )
        }

        if (!developerModeUnlocked) {
            val identityNote = if (emailMatch) {
                "Verified developer account ($AUTHORIZED_DEVELOPER_EMAIL) detected."
            } else {
                "Running in local Device Owner mode."
            }
            return DeveloperAccessEvaluation(
                status = DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK,
                title = "Developer ZIP Area Locked",
                message = "$identityNote Unlock Developer Access to build and download technical ZIP bundles. Store staff and buyers cannot access this section.",
                isDeveloperAccountMatch = emailMatch
            )
        }

        return DeveloperAccessEvaluation(
            status = DeveloperAccessStatus.AUTHORIZED,
            title = "Developer ZIP Access Unlocked",
            message = if (emailMatch) {
                "Authorized developer ($AUTHORIZED_DEVELOPER_EMAIL) verified."
            } else {
                "Local Owner developer mode active."
            },
            isDeveloperAccountMatch = emailMatch
        )
    }
}
