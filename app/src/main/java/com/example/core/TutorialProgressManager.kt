package com.example.core

import android.content.Context

/**
 * Persists which ReplyPilot step-by-step guides a user has completed on this device.
 */
object TutorialProgressManager {
    private const val PREFS_NAME = "replypilot_tutorial_prefs"
    private const val KEY_COMPLETED_IDS = "completed_guide_ids"

    fun loadCompletedGuideIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_COMPLETED_IDS, emptySet())?.toSet().orEmpty()
    }

    fun setGuideCompleted(context: Context, guideId: String, completed: Boolean): Set<String> {
        val current = loadCompletedGuideIds(context).toMutableSet()
        if (completed) {
            current.add(guideId)
        } else {
            current.remove(guideId)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_COMPLETED_IDS, current).apply()
        return current
    }

    fun resetProgress(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_COMPLETED_IDS).apply()
        return emptySet()
    }
}
