package com.example.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Lightweight Firebase Analytics wrapper guaranteeing safe, non-throwing event dispatch.
 * Automatically tracks `first_open` and `session_start` once Firebase Analytics is linked.
 */
object VeeryaAnalytics {
    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        if (analytics == null) {
            runCatching {
                analytics = FirebaseAnalytics.getInstance(context.applicationContext)
            }
        }
    }

    fun logEvent(name: String, params: Bundle? = null) {
        runCatching {
            analytics?.logEvent(name, params)
        }
    }

    fun logAwakeningCompleted(startingLevel: String, goal: String, tone: String) {
        val bundle = Bundle().apply {
            putString("starting_level", startingLevel)
            putString("primary_goal", goal)
            putString("quote_tone", tone)
        }
        logEvent("awakening_completed", bundle)
    }

    fun logCardioLogged(modality: String, durationMin: Int, calories: Int) {
        val bundle = Bundle().apply {
            putString("modality", modality)
            putInt("duration_min", durationMin)
            putInt("calories", calories)
        }
        logEvent("cardio_logged", bundle)
    }

    fun logStoryRecapShared(format: String) {
        val bundle = Bundle().apply {
            putString("format", format)
        }
        logEvent("story_recap_shared", bundle)
    }
}
