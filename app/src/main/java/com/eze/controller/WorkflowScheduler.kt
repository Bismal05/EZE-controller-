package com.eze.controller

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class WorkflowScheduler(private val context: Context) {
    fun schedule(workflowId: String, delayMinutes: Long) {
        require(delayMinutes >= 1) { "Delay must be at least one minute." }
        val request = OneTimeWorkRequestBuilder<WorkflowWorker>()
            .setInputData(workDataOf("workflow_id" to workflowId))
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .addTag("eze_workflow_$workflowId")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "eze_workflow_$workflowId", ExistingWorkPolicy.REPLACE, request
        )
    }
    fun cancel(workflowId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("eze_workflow_$workflowId")
    }
}
