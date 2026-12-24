package com.eze.controller

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class CommandStore(context: Context) {
    private val prefs = context.getSharedPreferences("eze_custom_commands", Context.MODE_PRIVATE)
    fun all(): Map<String, String> {
        val raw = prefs.getString("commands", null) ?: return emptyMap()
        return runCatching {
            val a = JSONArray(raw)
            buildMap {
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    put(o.getString("phrase"), o.getString("package"))
                }
            }
        }.getOrDefault(emptyMap())
    }
    fun replaceAll(commands: Map<String, String>) {
        val a = JSONArray()
        commands.forEach { (k, v) -> a.put(JSONObject().put("phrase", k).put("package", v)) }
        prefs.edit().putString("commands", a.toString()).apply()
    }
    fun add(phrase: String, packageName: String) {
        val p = phrase.trim()
        require(p.length in 2..60) { "Command must be 2–60 characters." }
        val map = all().toMutableMap()
        map[p] = packageName
        val a = JSONArray()
        map.forEach { (k, v) -> a.put(JSONObject().put("phrase", k).put("package", v)) }
        prefs.edit().putString("commands", a.toString()).apply()
    }
}
