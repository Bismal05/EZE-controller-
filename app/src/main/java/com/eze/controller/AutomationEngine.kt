package com.eze.controller

import android.content.Context

class AutomationEngine(context: Context) {
    private val scanner = AppScanner(context)
    private val store = CommandStore(context)
    private val matcher = CommandMatcher()

    fun runAppCommand(command: String, apps: List<AppInfo>, confirm: Boolean = false): String {
        val result = matcher.match(command, apps, store.all())
        val app = result.app ?: return "Not completed: ${result.reason}"
        if (result.ambiguous && !confirm) return "Confirmation required: ${app.label} (${result.confidence}% match). Tap its app-list entry to open."
        return scanner.launch(app).fold(
            { "Success: ${app.label} opened." },
            { "Could not open ${app.label}: ${it.message ?: "Unknown error"}. Refresh and retry." }
        )
    }
    fun addCustomCommand(phrase: String, app: AppInfo) = store.add(phrase, app.packageName)
}
