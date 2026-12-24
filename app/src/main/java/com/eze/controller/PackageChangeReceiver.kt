package com.eze.controller

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PackageChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try {
                val scanner = AppScanner(context.applicationContext)
                scanner.saveRegistry(scanner.scanLaunchableApps())
                ActivityLog(context).add("App inventory refreshed after package change.")
            } finally {
                pending.finish()
            }
        }.start()
    }
}
