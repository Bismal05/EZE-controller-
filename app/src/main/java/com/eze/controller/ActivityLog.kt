package com.eze.controller

import android.content.Context

class ActivityLog(context: Context) {
    private val prefs = context.getSharedPreferences("eze_activity_log", Context.MODE_PRIVATE)
    fun add(message: String) {
        val old = prefs.getString("entries", "").orEmpty()
        val next = (listOf(message) + old.split("\n").filter { it.isNotBlank() }).take(80).joinToString("\n")
        prefs.edit().putString("entries", next).apply()
    }
    fun all(): String = prefs.getString("entries", "No activity yet.").orEmpty()
}
