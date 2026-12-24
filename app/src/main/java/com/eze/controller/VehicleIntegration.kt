package com.eze.controller

/**
 * Contract only. A real implementation requires a supported OEM/vehicle API,
 * authenticated connection, compatible hardware and user consent.
 */
interface VehicleIntegration {
    fun isVehicleConnected(): Boolean
    fun supportedCapabilities(): Set<String>
    fun requestCapability(capability: String): Result<String>
}

class NoVehicleIntegration : VehicleIntegration {
    override fun isVehicleConnected() = false
    override fun supportedCapabilities() = emptySet<String>()
    override fun requestCapability(capability: String) =
        Result.failure<String>(UnsupportedOperationException("No vehicle provider is connected."))
}
