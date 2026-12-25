package com.altomedia.altoprint.core.model

/** USB printer-class port status, when the printer answers the request. */
data class PortStatus(
    val paperEmpty: Boolean?,
    val selected: Boolean?,
    val notError: Boolean?,
    val raw: Int?
)

data class PrinterInfo(
    val deviceName: String,
    val vendorId: Int,
    val productId: Int,
    val manufacturer: String? = null,
    val model: String? = null,
    val serial: String? = null,
    val commandSet: String? = null,
    val deviceIdRaw: String? = null
) {
    val isEpson: Boolean get() = vendorId == 0x04B8
    val isL3210Family: Boolean get() = isEpson && productId in KNOWN_L32XX_IDS

    companion object {
        val KNOWN_L32XX_IDS = setOf(0x1188, 0x1189)
    }
}

enum class ConnectionPhase { DISCONNECTED, PERMISSION_REQUIRED, CONNECTING, CONNECTED, ERROR }

data class PrinterStatus(
    val phase: ConnectionPhase,
    val info: PrinterInfo? = null,
    val port: PortStatus? = null,
    val message: String? = null,
    val inkLevel: String = "Tidak tersedia melalui koneksi ini",
    val paperStatus: String = "Tidak tersedia melalui koneksi ini",
    val hardwareVerified: Boolean = false
)
