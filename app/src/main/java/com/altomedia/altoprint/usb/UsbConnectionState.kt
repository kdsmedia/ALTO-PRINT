package com.altomedia.altoprint.usb

import com.altomedia.altoprint.core.model.PrinterInfo

sealed interface UsbConnectionState {
    data object Disconnected : UsbConnectionState
    data class PermissionRequired(val device: UsbDeviceInfo) : UsbConnectionState
    data class Connecting(val device: UsbDeviceInfo) : UsbConnectionState
    data class Connected(val info: PrinterInfo, val device: UsbDeviceInfo) : UsbConnectionState
    data class Error(val message: String, val device: UsbDeviceInfo? = null) : UsbConnectionState
}
