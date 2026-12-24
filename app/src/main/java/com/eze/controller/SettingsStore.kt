package com.eze.controller

import android.content.Context

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("eze_user_settings", Context.MODE_PRIVATE)
    var preferredLanguage: String
        get() = prefs.getString("language", "Auto") ?: "Auto"
        set(value) { prefs.edit().putString("language", value).apply() }
    var assistantName: String
        get() = prefs.getString("assistant_name", "EZE") ?: "EZE"
        set(value) { prefs.edit().putString("assistant_name", value.trim().take(30)).apply() }
    var voiceEnabled: Boolean
        get() = prefs.getBoolean("voice_enabled", true)
        set(value) { prefs.edit().putBoolean("voice_enabled", value).apply() }
    fun snapshot() = mapOf("language" to preferredLanguage, "assistant_name" to assistantName, "voice_enabled" to voiceEnabled.toString())
    fun restore(values: Map<String, String>) {
        preferredLanguage = values["language"] ?: "Auto"
        assistantName = values["assistant_name"] ?: "EZE"
        voiceEnabled = values["voice_enabled"]?.toBooleanStrictOrNull() ?: true
    }
}
