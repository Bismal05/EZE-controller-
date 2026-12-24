package com.eze.controller

import android.content.Context

class WorkflowRunner(context: Context) {
    private val scanner = AppScanner(context)
    fun run(workflow: Workflow, apps: List<AppInfo>, stopRequested: () -> Boolean = { false }): String {
        if (!workflow.enabled) return "Workflow is disabled."
        val missing = workflow.packageNames.filter { p -> apps.none { it.packageName == p } }
        if (missing.isNotEmpty()) return "Workflow stopped: ${missing.size} app(s) are unavailable. Rescan apps."
        var completed = 0
        for (pkg in workflow.packageNames) {
            if (stopRequested()) return "Emergency stop: $completed/${workflow.packageNames.size} steps completed."
            val app = apps.first { it.packageName == pkg }
            val result = scanner.launch(app)
            if (result.isFailure) return "Workflow stopped at ${app.label}: ${result.exceptionOrNull()?.message ?: "launch failed"}."
            completed++
            Thread.sleep(450)
        }
        return "Workflow complete: $completed app-launch steps executed."
    }
}
