package com.example.core

import android.content.Context
import com.example.BuildConfig
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

object MapsRuntimeHelper {

    private const val PREFS_NAME = "replypilot_maps_runtime"
    private const val KEY_AUTH_FAILED_HASH = "maps_auth_failed_key_hash"

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        return key.isNotBlank() && key != "MY_MAPS_API_KEY"
    }

    fun isPlayServicesReady(context: Context): Boolean {
        return runCatching {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context.applicationContext) == ConnectionResult.SUCCESS
        }.getOrDefault(false)
    }

    fun isKeyMarkedAuthFailed(context: Context): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        if (key.isBlank()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_AUTH_FAILED_HASH, 0) == key.hashCode()
    }

    fun markKeyAuthFailed(context: Context) {
        val key = BuildConfig.MAPS_API_KEY.trim()
        if (key.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_AUTH_FAILED_HASH, key.hashCode()).apply()
    }

    fun clearKeyAuthFailure(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_AUTH_FAILED_HASH).apply()
    }
}
