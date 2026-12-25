package com.altomedia.altoprint.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import com.altomedia.altoprint.core.model.PrinterInfo

data class UsbEndpointInfo(
    val address: Int,
    val direction: Int,
    val type: Int,
    val maxPacketSize: Int
) {
    val isBulkOut: Boolean
        get() = type == UsbConstants.USB_ENDPOINT_XFER_BULK && direction == UsbConstants.USB_DIR_OUT
    val isBulkIn: Boolean
        get() = type == UsbConstants.USB_ENDPOINT_XFER_BULK && direction == UsbConstants.USB_DIR_IN
}

data class UsbInterfaceInfo(
    val id: Int,
    val interfaceClass: Int,
    val interfaceSubclass: Int,
    val interfaceProtocol: Int,
    val endpoints: List<UsbEndpointInfo>
) {
    val isPrinterClass: Boolean get() = interfaceClass == UsbConstants.USB_CLASS_PRINTER
    val hasBulkOut: Boolean get() = endpoints.any { it.isBulkOut }
}

data class UsbDeviceInfo(
    val deviceId: Int,
    val vendorId: Int,
    val productId: Int,
    val deviceName: String,
    val manufacturer: String?,
    val product: String?,
    val serial: String?,
    val interfaces: List<UsbInterfaceInfo>
) {
    val isEpson: Boolean get() = vendorId == EPSON_VENDOR_ID
    val isKnownL3210Family: Boolean get() = isEpson && productId in KNOWN_L32XX_IDS
    val displayName: String
        get() = buildString {
            append(product ?: deviceName)
            if (isEpson) append(" (Epson)")
        }

    fun toPrinterInfo(deviceIdString: String? = null): PrinterInfo {
        val parsed = deviceIdString?.let(::parseIeee1284DeviceId) ?: emptyMap()
        return PrinterInfo(
            deviceName = deviceName,
            vendorId = vendorId,
            productId = productId,
            manufacturer = parsed["MFG"] ?: manufacturer,
            model = parsed["MDL"] ?: product,
            serial = parsed["SN"] ?: serial,
            commandSet = parsed["CMD"],
            deviceIdRaw = deviceIdString
        )
    }

    companion object {
        const val EPSON_VENDOR_ID = 0x04B8
        val KNOWN_L32XX_IDS = setOf(0x1188, 0x1189)

        fun from(device: UsbDevice): UsbDeviceInfo {
            val interfaces = (0 until device.interfaceCount).map { i ->
                val iface = device.getInterface(i)
                val endpoints = (0 until iface.endpointCount).map { j ->
                    val ep = iface.getEndpoint(j)
                    UsbEndpointInfo(ep.address, ep.direction, ep.type, ep.maxPacketSize)
                }
                UsbInterfaceInfo(
                    iface.id, iface.interfaceClass, iface.interfaceSubclass,
                    iface.interfaceProtocol, endpoints
                )
            }
            return UsbDeviceInfo(
                deviceId = device.deviceId,
                vendorId = device.vendorId,
                productId = device.productId,
                deviceName = device.deviceName,
                manufacturer = device.manufacturerName,
                product = device.productName,
                serial = device.serialNumber,
                interfaces = interfaces
            )
        }

        /** Parses an IEEE-1284 device ID string such as "MFG:Epson;MDL:L3210 Series;CMD:ESCPR;". */
        fun parseIeee1284DeviceId(raw: String): Map<String, String> =
            raw.split(';')
                .mapNotNull { part ->
                    val idx = part.indexOf(':')
                    if (idx <= 0) null
                    else part.substring(0, idx).trim().uppercase() to part.substring(idx + 1).trim()
                }
                .toMap()
    }
}
