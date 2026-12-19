package com.mertcakh.llmplayground.data

import android.content.Context

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("playground_preferences", Context.MODE_PRIVATE)
    var hasSeenIntro: Boolean
        get() = prefs.getBoolean("seen_intro_v2", false)
        set(value) { prefs.edit().putBoolean("seen_intro_v2", value).apply() }

    fun toggleFavorite(id: String) {
        val set = prefs.getStringSet("favorites", emptySet()).orEmpty().toMutableSet()
        if (!set.add(id)) set.remove(id)
        prefs.edit().putStringSet("favorites", set).apply()
    }

    fun favorites(): Set<String> = prefs.getStringSet("favorites", emptySet()).orEmpty().toSet()
}
