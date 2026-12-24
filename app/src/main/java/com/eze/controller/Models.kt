package com.eze.controller

data class AppInfo(val label: String, val packageName: String)
data class MatchResult(val app: AppInfo?, val confidence: Int, val ambiguous: Boolean, val reason: String)
data class Workflow(val id: String, val name: String, val packageNames: List<String>, val enabled: Boolean = true)
