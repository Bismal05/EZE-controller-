package com.eze.controller

/**
 * Safe extension point for app-provided/exported APIs or user-selected content.
 * Android sandboxing prevents arbitrary reading of another app's private content.
 */
interface InternalScannerAdapter {
    val providerName: String
    fun isSupported(): Boolean
    fun scanExplicitlyExposedItems(): List<String>
}

/** Default implementation deliberately reports unsupported until a real provider is integrated. */
class UnsupportedInternalScannerAdapter : InternalScannerAdapter {
    override val providerName = "No connected app provider"
    override fun isSupported() = false
    override fun scanExplicitlyExposedItems(): List<String> = emptyList()
}
