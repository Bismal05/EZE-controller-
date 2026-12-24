package com.eze.controller

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** User-controlled portable backup. The user chooses the destination through Android's document picker. */
class BackupManager(context: Context) {
    private val commands = CommandStore(context)
    private val workflows = WorkflowStore(context)
    private val settings = SettingsStore(context)

    fun exportJson(): String {
        val commandArray = JSONArray()
        commands.all().forEach { (phrase, pkg) -> commandArray.put(JSONObject().put("phrase", phrase).put("package", pkg)) }
        val workflowArray = JSONArray()
        workflows.all().forEach { w ->
            val steps = JSONArray(); w.packageNames.forEach { steps.put(it) }
            workflowArray.put(JSONObject().put("id", w.id).put("name", w.name).put("packages", steps).put("enabled", w.enabled))
        }
        val settingsObject = JSONObject(); settings.snapshot().forEach { (k, v) -> settingsObject.put(k, v) }
        return JSONObject().put("format", "eze-controller-backup").put("version", 1)
            .put("custom_commands", commandArray).put("workflows", workflowArray)
            .put("settings", settingsObject).toString(2)
    }

    fun importJson(raw: String): String {
        val root = JSONObject(raw)
        require(root.optString("format") == "eze-controller-backup") { "This is not an EZE Controller backup." }
        require(root.optInt("version") == 1) { "Unsupported backup version." }
        val commandMap = linkedMapOf<String, String>()
        val commandArray = root.optJSONArray("custom_commands") ?: JSONArray()
        for (i in 0 until commandArray.length()) {
            val item = commandArray.getJSONObject(i)
            val phrase = item.getString("phrase").trim(); val pkg = item.getString("package").trim()
            if (phrase.length in 2..60 && pkg.isNotBlank()) commandMap[phrase] = pkg
        }
        val workflowList = mutableListOf<Workflow>()
        val workflowArray = root.optJSONArray("workflows") ?: JSONArray()
        for (i in 0 until workflowArray.length()) {
            val item = workflowArray.getJSONObject(i); val arr = item.optJSONArray("packages") ?: JSONArray()
            val packages = (0 until arr.length()).map { arr.getString(it) }.filter { it.isNotBlank() }
            val name = item.optString("name").trim()
            if (name.isNotBlank() && packages.isNotEmpty()) workflowList.add(Workflow(item.optString("id").ifBlank { "restored-$i" }, name, packages.distinct(), item.optBoolean("enabled", true)))
        }
        commands.replaceAll(commandMap)
        workflows.replaceAll(workflowList)
        val so = root.optJSONObject("settings") ?: JSONObject()
        val values = mutableMapOf<String, String>()
        so.keys().forEach { key -> values[key] = so.optString(key) }
        settings.restore(values)
        return "Restored ${commandMap.size} custom commands, ${workflowList.size} workflows and preferences. Apps are re-scanned on this phone."
    }
}
