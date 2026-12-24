package com.eze.controller

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WorkflowWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val id = inputData.getString("workflow_id") ?: return Result.failure()
        val workflow = WorkflowStore(applicationContext).all().firstOrNull { it.id == id } ?: return Result.failure()
        // Background activity launches are restricted by Android. This scheduled job records
        // a reminder; the user opens the app and starts the workflow in the foreground.
        ActivityLog(applicationContext).add("Scheduled workflow reminder due: ${workflow.name}. Open EZE Controller and run it.")
        applicationContext.getSharedPreferences("eze_workflow_reminders", Context.MODE_PRIVATE)
            .edit().putString("latest_due", workflow.name).apply()
        return Result.success()
    }
}
