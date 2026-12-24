package com.eze.controller

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : Activity() {
    private lateinit var scanner: AppScanner
    private lateinit var voice: VoiceController
    private lateinit var automation: AutomationEngine
    private lateinit var workflows: WorkflowStore
    private lateinit var log: ActivityLog
    private lateinit var backup: BackupManager
    private lateinit var settings: SettingsStore
    private lateinit var status: TextView
    private lateinit var command: EditText
    private lateinit var appList: LinearLayout
    private var apps: List<AppInfo> = emptyList()
    private var speech: SpeechRecognizer? = null
    @Volatile private var emergencyStop = false
    private val createBackupRequest = 501
    private val restoreBackupRequest = 502

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scanner = AppScanner(this)
        voice = VoiceController(this)
        automation = AutomationEngine(this)
        workflows = WorkflowStore(this)
        log = ActivityLog(this)
        backup = BackupManager(this)
        settings = SettingsStore(this)
        buildUi()
        refreshApps()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 22, 18, 18)
            setBackgroundColor(0xFF080D1B.toInt())
        }
        fun label(s: String, size: Float, color: Int = 0xFFFFFFFF.toInt()) =
            TextView(this).apply { text = s; textSize = size; setTextColor(color) }

        root.addView(label("EZE CONTROLLER V5", 24f))
        root.addView(label("Unified Master Edition • 15 Features", 14f, 0xFF9DB2D8.toInt()))
        status = label("Initializing...", 14f, 0xFFB9C8E5.toInt()).apply { setPadding(0, 14, 0, 8) }
        root.addView(status)
        root.addView(Button(this).apply { text = "SCAN / REFRESH APPS"; setOnClickListener { refreshApps() } })
        command = EditText(this).apply {
            hint = "Try: WhatsApp kholo"
            setSingleLine(true); setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF9AA8C0.toInt())
        }
        root.addView(command)
        val row1 = LinearLayout(this)
        row1.addView(Button(this).apply { text = "RUN OFFLINE"; setOnClickListener { runCommand() } }, LinearLayout.LayoutParams(0, -2, 1f))
        row1.addView(Button(this).apply { text = "VOICE"; setOnClickListener { startVoice() } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row1)
        val row2 = LinearLayout(this)
        row2.addView(Button(this).apply { text = "CUSTOM COMMAND"; setOnClickListener { customDialog() } }, LinearLayout.LayoutParams(0, -2, 1f))
        row2.addView(Button(this).apply { text = "WORKFLOWS"; setOnClickListener { workflowDialog() } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row2)
        val row3 = LinearLayout(this)
        row3.addView(Button(this).apply { text = "ACTIVITY LOG"; setOnClickListener {
            AlertDialog.Builder(this@MainActivity).setTitle("Activity log").setMessage(log.all()).setPositiveButton("OK", null).show()
        } }, LinearLayout.LayoutParams(0, -2, 1f))
        row3.addView(Button(this).apply { text = "EMERGENCY STOP"; setOnClickListener {
            emergencyStop = true
            show("Emergency stop enabled. Any active workflow will stop at its next step.")
        } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row3)
        val row4 = LinearLayout(this)
        row4.addView(Button(this).apply { text = "BACKUP / EXPORT"; setOnClickListener { exportBackup() } }, LinearLayout.LayoutParams(0, -2, 1f))
        row4.addView(Button(this).apply { text = "RESTORE / IMPORT"; setOnClickListener { importBackup() } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row4)
        root.addView(Button(this).apply { text = "SETTINGS & PERSONALIZATION"; setOnClickListener { settingsDialog() } })
        root.addView(label("OFFLINE MODE: LOCAL TYPED COMMANDS AVAILABLE", 12f, 0xFF72D6A0.toInt()))
        root.addView(label("INSTALLED LAUNCHABLE APPS — TAP TO OPEN", 15f).apply { setPadding(0, 12, 0, 6) })
        val scroll = ScrollView(this)
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun refreshApps() {
        try {
            apps = scanner.scanLaunchableApps()
            scanner.saveRegistry(apps)
            appList.removeAllViews()
            apps.forEach { app ->
                appList.addView(Button(this).apply {
                    text = "${app.label}\n${app.packageName}"
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    textSize = 13f
                    setOnClickListener {
                        val msg = scanner.launch(app).fold(
                            { "Opened ${app.label}." },
                            { "Could not open ${app.label}: ${it.message ?: "unknown error"}" }
                        )
                        show(msg); log.add(msg)
                    }
                })
            }
            show("Scanner complete: ${apps.size} launchable apps. Registry updated.")
            log.add("App scanner refreshed: ${apps.size} apps.")
        } catch (e: Exception) {
            show("Scanner error: ${e.message ?: "unknown"}. Retry.")
        }
    }

    private fun runCommand() {
        val input = command.text.toString()
        if (input.isBlank()) { show("Enter a command first."); return }
        val result = automation.runAppCommand(input, apps)
        show(result); log.add("Typed command '$input': $result")
    }

    private fun customDialog() {
        if (apps.isEmpty()) { show("Scan apps first."); return }
        val phrase = EditText(this).apply { hint = "Custom phrase, e.g. meri video app" }
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, apps.map { it.label })
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 8, 20, 8); addView(phrase); addView(spinner) }
        AlertDialog.Builder(this).setTitle("Create custom command").setView(box)
            .setPositiveButton("SAVE") { _, _ ->
                try {
                    val app = apps[spinner.selectedItemPosition]
                    automation.addCustomCommand(phrase.text.toString(), app)
                    show("Custom command saved for ${app.label}.")
                } catch (e: Exception) { show("Could not save: ${e.message}") }
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun workflowDialog() {
        val saved = workflows.all()
        val options = arrayOf("Create workflow (select apps)", "Run saved workflow", "Schedule workflow", "Cancel scheduled workflow")
        AlertDialog.Builder(this).setTitle("Automation Studio")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> createWorkflow()
                    1 -> chooseWorkflow(false)
                    2 -> chooseWorkflow(true)
                    3 -> cancelWorkflow()
                }
            }.show()
    }

    private fun createWorkflow() {
        if (apps.isEmpty()) { show("Scan apps first."); return }
        val name = EditText(this).apply { hint = "Workflow name" }
        val labels = apps.map { it.label }.toTypedArray()
        val checked = BooleanArray(apps.size)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 6, 20, 6); addView(name) }
        val list = ListView(this).apply {
            choiceMode = ListView.CHOICE_MODE_MULTIPLE
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_list_item_multiple_choice, labels)
            setOnItemClickListener { _, _, position, _ -> checked[position] = isItemChecked(position) }
        }
        layout.addView(list, LinearLayout.LayoutParams(-1, 500))
        AlertDialog.Builder(this).setTitle("Create app-launch workflow").setView(layout)
            .setPositiveButton("SAVE") { _, _ ->
                try {
                    val packages = apps.filterIndexed { i, _ -> checked[i] }.map { it.packageName }
                    val w = workflows.save(name.text.toString(), packages)
                    show("Workflow '${w.name}' saved with ${w.packageNames.size} steps.")
                } catch (e: Exception) { show("Workflow not saved: ${e.message}") }
            }.setNegativeButton("CANCEL", null).show()
    }

    private fun chooseWorkflow(schedule: Boolean) {
        val list = workflows.all()
        if (list.isEmpty()) { show("No saved workflows."); return }
        AlertDialog.Builder(this).setTitle(if (schedule) "Choose workflow to schedule" else "Choose workflow to run")
            .setItems(list.map { it.name }.toTypedArray()) { _, index ->
                val w = list[index]
                if (schedule) {
                    val minutes = EditText(this).apply { hint = "Delay in minutes (minimum 1)"; inputType = 2 }
                    AlertDialog.Builder(this).setTitle("Schedule ${w.name}").setView(minutes)
                        .setPositiveButton("SCHEDULE") { _, _ ->
                            val delay = minutes.text.toString().toLongOrNull() ?: 0L
                            try {
                                WorkflowScheduler(this).schedule(w.id, delay)
                                show("Reminder scheduled. When it is due, open EZE Controller and start the workflow; Android restricts automatic background app launches.")
                            } catch (e: Exception) { show("Schedule error: ${e.message}") }
                        }.setNegativeButton("CANCEL", null).show()
                } else {
                    emergencyStop = false
                    Thread {
                        val result = WorkflowRunner(this).run(w, apps) { emergencyStop }
                        runOnUiThread { show(result); log.add(result) }
                    }.start()
                    show("Running ${w.name}. Use Emergency Stop to halt.")
                }
            }.show()
    }

    private fun cancelWorkflow() {
        val list = workflows.all()
        if (list.isEmpty()) { show("No saved workflows."); return }
        AlertDialog.Builder(this).setTitle("Cancel scheduled workflow")
            .setItems(list.map { it.name }.toTypedArray()) { _, index ->
                WorkflowScheduler(this).cancel(list[index].id)
                show("Scheduled work cancellation requested for ${list[index].name}.")
            }.show()
    }

    private fun startVoice() {
        if (!voice.available()) { show("Speech service unavailable. Use offline typing."); return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 41); return
        }
        try {
            speech?.destroy()
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { show("Listening...") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { show("Processing speech...") }
                override fun onError(error: Int) { show("Voice error ($error). Retry or type offline.") }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    command.setText(spoken)
                    val result = automation.runAppCommand(spoken, apps)
                    show("Heard: $spoken\n$result"); log.add("Voice '$spoken': $result")
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            speech?.startListening(voice.intent())
        } catch (e: Exception) { show("Voice start failed: ${e.message ?: "unknown"}. Use typing.") }
    }


    private fun exportBackup() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "EZE_Controller_Backup.json")
        }
        startActivityForResult(intent, createBackupRequest)
    }

    private fun importBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
        }
        startActivityForResult(intent, restoreBackupRequest)
    }

    private fun settingsDialog() {
        val language = EditText(this).apply { hint = "Preferred language (Auto / Urdu / English etc.)"; setText(settings.preferredLanguage) }
        val assistant = EditText(this).apply { hint = "Assistant display name"; setText(settings.assistantName) }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 8, 20, 8); addView(language); addView(assistant) }
        AlertDialog.Builder(this).setTitle("Settings & Personalization").setView(box)
            .setPositiveButton("SAVE") { _, _ ->
                settings.preferredLanguage = language.text.toString().ifBlank { "Auto" }
                settings.assistantName = assistant.text.toString().ifBlank { "EZE" }
                show("Preferences saved locally on this phone.")
            }.setNegativeButton("CANCEL", null).show()
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return
        try {
            when (requestCode) {
                createBackupRequest -> {
                    contentResolver.openOutputStream(uri)?.use { it.write(backup.exportJson().toByteArray(Charsets.UTF_8)) }
                    show("Backup exported. Keep this JSON file safe; restore it on the new phone.")
                }
                restoreBackupRequest -> {
                    val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Could not read backup file.")
                    val message = backup.importJson(raw)
                    refreshApps(); show(message)
                }
            }
        } catch (e: Exception) { show("Backup operation failed: ${e.message ?: "invalid file"}. Existing data was not intentionally cleared.") }
    }

    private fun show(message: String) { status.text = message }
    override fun onDestroy() { speech?.destroy(); speech = null; super.onDestroy() }
}
