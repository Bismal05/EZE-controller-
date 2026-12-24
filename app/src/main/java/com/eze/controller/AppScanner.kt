package com.eze.controller

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

class AppScanner(private val context: Context) {
    fun scanLaunchableApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)
        }
        return found.mapNotNull { ri ->
            val ai = ri.activityInfo ?: return@mapNotNull null
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isBlank()) null else AppInfo(label, ai.packageName)
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    fun launch(app: AppInfo): Result<Unit> = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: error("App does not expose a launcher activity.")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun saveRegistry(apps: List<AppInfo>) {
        val a = JSONArray()
        apps.forEach { a.put(JSONObject().put("label", it.label).put("package", it.packageName)) }
        context.getSharedPreferences("eze_registry", Context.MODE_PRIVATE).edit()
            .putString("apps", a.toString()).putLong("updated_at", System.currentTimeMillis()).apply()
    }

    fun loadRegistry(): List<AppInfo> {
        val raw = context.getSharedPreferences("eze_registry", Context.MODE_PRIVATE).getString("apps", null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                AppInfo(o.getString("label"), o.getString("package"))
            }
        }.getOrDefault(emptyList())
    }
}
