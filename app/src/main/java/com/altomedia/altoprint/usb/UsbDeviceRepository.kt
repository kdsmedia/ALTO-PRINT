package com.altomedia.altoprint.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.altomedia.altoprint.core.model.PortStatus
import com.altomedia.altoprint.core.model.PrinterInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.io.InputStream

/**
 * USB Host transport for the printer. It only finds interfaces/endpoints,
 * claims them, and moves bytes; it knows nothing about page rendering or
 * ESC/P-R. Scanner protocol support is intentionally kept separate.
 */
class UsbDeviceRepository(private val context: Context) {

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val ioMutex = Mutex()

    private val _devices = MutableStateFlow<List<UsbDeviceInfo>>(emptyList())
    val devices: StateFlow<List<UsbDeviceInfo>> = _devices.asStateFlow()

    private val _state = MutableStateFlow<UsbConnectionState>(UsbConnectionState.Disconnected)
    val state: StateFlow<UsbConnectionState> = _state.asStateFlow()

    private val _diagnostics = MutableStateFlow<List<String>>(emptyList())
    val diagnostics: StateFlow<List<String>> = _diagnostics.asStateFlow()

    private var open: OpenPrinter? = null
    private var pendingConnectId: Int? = null
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_USB_PERMISSION -> handlePermission(intent)
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    log("Perangkat USB terpasang")
                    refresh()
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = getDevice(intent)
                    log("Perangkat USB dilepas")
                    if (device != null && open?.device?.deviceId == device.deviceId) {
                        closeInternal("Kabel atau perangkat terlepas")
                        _state.value = UsbConnectionState.Error("Perangkat USB terlepas")
                    }
                    refresh()
                }
            }
        }
    }

    fun start() {
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(ACTION_USB_PERMISSION)
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            ContextCompat.registerReceiver(
                context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
        refresh()
    }

    fun stop() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(receiver) }
            receiverRegistered = false
        }
        closeInternal("Aplikasi berhenti")
    }

    fun refresh() {
        val list = usbManager.deviceList.values.map { UsbDeviceInfo.from(it) }
            .sortedWith(compareByDescending<UsbDeviceInfo> { it.isEpson }.thenBy { it.deviceName })
        _devices.value = list
        if (open == null) {
            val candidate = list.firstOrNull { it.isEpson } ?: list.firstOrNull()
            val current = _state.value
            if (candidate != null && (current is UsbConnectionState.Disconnected ||
                        current is UsbConnectionState.PermissionRequired)
            ) {
                _state.value = if (usbManager.hasPermission(getDevice(candidate.deviceId) ?: return)) {
                    UsbConnectionState.Disconnected
                } else {
                    UsbConnectionState.PermissionRequired(candidate)
                }
            }
        }
    }

    fun hasPermission(deviceId: Int): Boolean {
        val device = getDevice(deviceId) ?: return false
        return usbManager.hasPermission(device)
    }

    /** Requests permission if needed, otherwise opens the device. Safe to call repeatedly. */
    suspend fun connect(deviceId: Int) {
        val device = getDevice(deviceId)
        if (device == null) {
            _state.value = UsbConnectionState.Error("Perangkat USB tidak ditemukan")
            return
        }
        val info = UsbDeviceInfo.from(device)
        if (!usbManager.hasPermission(device)) {
            pendingConnectId = deviceId
            _state.value = UsbConnectionState.PermissionRequired(info)
            requestPermission(device)
            return
        }
        openDevice(device)
    }

    private fun requestPermission(device: UsbDevice) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        val intent = Intent(ACTION_USB_PERMISSION).setPackage(context.packageName)
        val pending = PendingIntent.getBroadcast(context, 0, intent, flags)
        usbManager.requestPermission(device, pending)
        log("Meminta izin USB untuk ${device.deviceName}")
    }

    private fun handlePermission(intent: Intent) {
        val device = getDevice(intent)
        if (device == null) {
            _state.value = UsbConnectionState.Error("Izin USB gagal: perangkat tidak diketahui")
            return
        }
        val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
        if (!granted) {
            log("Izin USB ditolak")
            _state.value = UsbConnectionState.Error(
                "Izin USB ditolak oleh pengguna", UsbDeviceInfo.from(device)
            )
            return
        }
        log("Izin USB diberikan")
        if (pendingConnectId == null || pendingConnectId == device.deviceId) {
            scope.launch { openDevice(device) }
        }
    }

    private suspend fun openDevice(device: UsbDevice) = ioMutex.withLock {
        val info = UsbDeviceInfo.from(device)
        open?.let {
            if (it.device.deviceId == device.deviceId) {
                _state.value = UsbConnectionState.Connected(it.printerInfo, info)
                return@withLock
            }
        }
        _state.value = UsbConnectionState.Connecting(info)
        closeInternal(null)
        var connection: UsbDeviceConnection? = null
        try {
            connection = usbManager.openDevice(device)
                ?: throw IOException("Tidak dapat membuka koneksi USB")
            val iface = selectInterface(device)
                ?: throw IOException("Interface printer tidak ditemukan pada perangkat")
            if (!connection.claimInterface(iface, true)) {
                throw IOException("Gagal mengklaim interface USB")
            }
            val out = iface.findBulkOut()
                ?: throw IOException("Endpoint bulk OUT tidak ditemukan")
            val printerInfo = info.toPrinterInfo(readDeviceId(connection, iface))
            open = OpenPrinter(device, connection, iface, out, iface.findBulkIn(), printerInfo)
            _state.value = UsbConnectionState.Connected(printerInfo, info)
            log("Terhubung ke ${printerInfo.model ?: info.deviceName}")
        } catch (t: Throwable) {
            runCatching { connection?.close() }
            _state.value = UsbConnectionState.Error(
                t.message ?: "Gagal terhubung ke USB", info
            )
            log("Gagal terhubung: ${t.message}")
        }
    }

    suspend fun disconnect() = ioMutex.withLock {
        closeInternal(null)
        _state.value = UsbConnectionState.Disconnected
    }

    /** Writes the whole stream to the claimed bulk-OUT endpoint. */
    suspend fun sendStream(
        input: InputStream,
        totalBytes: Long,
        isCancelled: () -> Boolean,
        onProgress: (Float) -> Unit
    ): Long = ioMutex.withLock {
        val session = open ?: throw IOException("Printer USB belum terhubung")
        val buffer = ByteArray(BULK_CHUNK)
        var sent = 0L
        input.use { stream ->
            while (true) {
                if (isCancelled()) throw CancelledPrintException()
                val read = stream.read(buffer)
                if (read <= 0) break
                var offset = 0
                while (offset < read) {
                    val written = session.connection.bulkTransfer(
                        session.outEndpoint, buffer, offset, read - offset, BULK_TIMEOUT_MS
                    )
                    if (written < 0) throw IOException("Transfer USB gagal (kode $written)")
                    offset += written
                    sent += written
                    if (totalBytes > 0) {
                        onProgress((sent.toFloat() / totalBytes).coerceIn(0f, 1f))
                    }
                }
            }
        }
        sent
    }

    fun currentInfo(): PrinterInfo? = open?.printerInfo

    fun readPortStatus(): PortStatus? {
        val session = open ?: return null
        val buffer = ByteArray(1)
        val len = runCatching {
            session.connection.controlTransfer(
                USB_DIR_IN or USB_TYPE_CLASS or USB_RECIP_INTERFACE,
                USB_PRINTER_GET_PORT_STATUS, 0, session.iface.id, buffer, 1, 1000
            )
        }.getOrDefault(-1)
        if (len != 1) return null
        val raw = buffer[0].toInt() and 0xFF
        return PortStatus(
            paperEmpty = (raw and 0x08) != 0,
            selected = (raw and 0x10) != 0,
            notError = (raw and 0x20) != 0,
            raw = raw
        )
    }

    private fun readDeviceId(connection: UsbDeviceConnection, iface: UsbInterface): String? {
        val buffer = ByteArray(512)
        val len = runCatching {
            connection.controlTransfer(
                USB_DIR_IN or USB_TYPE_CLASS or USB_RECIP_INTERFACE,
                USB_PRINTER_GET_DEVICE_ID, 0, iface.id, buffer, buffer.size, 1500
            )
        }.getOrDefault(-1)
        if (len <= 2) return null
        return runCatching {
            String(buffer, 2, len - 2, Charsets.US_ASCII).trim('\u0000', '\r', '\n', ' ')
        }.getOrNull()
    }

    private fun selectInterface(device: UsbDevice): UsbInterface? {
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.interfaceClass == UsbConstants.USB_CLASS_PRINTER &&
                iface.findBulkOut() != null
            ) return iface
        }
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.findBulkOut() != null) return iface
        }
        return null
    }

    private fun closeInternal(reason: String?) {
        open?.let {
            runCatching { it.connection.releaseInterface(it.iface) }
            runCatching { it.connection.close() }
        }
        open = null
        if (reason != null) log(reason)
    }

    private fun getDevice(deviceId: Int): UsbDevice? =
        usbManager.deviceList.values.firstOrNull { it.deviceId == deviceId }

    private fun getDevice(intent: Intent): UsbDevice? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }

    private fun log(message: String) {
        _diagnostics.value = (_diagnostics.value + message).takeLast(80)
    }

    private fun UsbInterface.findBulkOut(): UsbEndpoint? =
        (0 until endpointCount).map { getEndpoint(it) }.firstOrNull {
            it.direction == UsbConstants.USB_DIR_OUT &&
                it.type == UsbConstants.USB_ENDPOINT_XFER_BULK
        }

    private fun UsbInterface.findBulkIn(): UsbEndpoint? =
        (0 until endpointCount).map { getEndpoint(it) }.firstOrNull {
            it.direction == UsbConstants.USB_DIR_IN &&
                it.type == UsbConstants.USB_ENDPOINT_XFER_BULK
        }

    private data class OpenPrinter(
        val device: UsbDevice,
        val connection: UsbDeviceConnection,
        val iface: UsbInterface,
        val outEndpoint: UsbEndpoint,
        val inEndpoint: UsbEndpoint?,
        val printerInfo: PrinterInfo
    )

    class CancelledPrintException : IOException("Pekerjaan cetak dibatalkan")

    companion object {
        const val ACTION_USB_PERMISSION = "com.altomedia.altoprint.USB_PERMISSION"
        private const val USB_DIR_IN = 0x80
        private const val USB_TYPE_CLASS = 0x20
        private const val USB_RECIP_INTERFACE = 0x01
        private const val USB_PRINTER_GET_DEVICE_ID = 0x00
        private const val USB_PRINTER_GET_PORT_STATUS = 0x01
        private const val BULK_CHUNK = 16 * 1024
        private const val BULK_TIMEOUT_MS = 15_000
    }
}
