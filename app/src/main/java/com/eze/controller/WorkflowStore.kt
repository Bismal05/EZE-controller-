package com.eze.controller

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class WorkflowStore(context: Context) {
    private val prefs = context.getSharedPreferences("eze_workflows", Context.MODE_PRIVATE)
    fun all(): List<Workflow> {
        val raw = prefs.getString("items", null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                val steps = o.getJSONArray("packages")
                Workflow(o.getString("id"), o.getString("name"),
                    (0 until steps.length()).map { steps.getString(it) }, o.optBoolean("enabled", true))
            }
        }.getOrDefault(emptyList())
    }
    fun save(name: String, packages: List<String>): Workflow {
        require(name.isNotBlank() && packages.isNotEmpty()) { "Workflow needs a name and at least one app." }
        val item = Workflow(UUID.randomUUID().toString(), name.trim(), packages.distinct())
        write(all() + item)
        return item
    }
    fun replaceAll(items: List<Workflow>) = write(items)
    fun remove(id: String) = write(all().filterNot { it.id == id })
    private fun write(items: List<Workflow>) {
        val a = JSONArray()
        items.forEach { w ->
            val steps = JSONArray()
            w.packageNames.forEach { steps.put(it) }
            a.put(JSONObject().put("id", w.id).put("name", w.name).put("packages", steps).put("enabled", w.enabled))
        }
        prefs.edit().putString("items", a.toString()).apply()
    }
}
