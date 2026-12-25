package com.altomedia.altoprint.ui.util

import com.altomedia.altoprint.core.model.ColorMode
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.Orientation
import com.altomedia.altoprint.core.model.PaperType
import com.altomedia.altoprint.core.model.PrintJobState
import com.altomedia.altoprint.core.model.PrintQuality
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.usb.UsbConnectionState

fun UsbConnectionState.statusLabel(): String = when (this) {
    is UsbConnectionState.Disconnected -> "Belum terhubung"
    is UsbConnectionState.PermissionRequired -> "Izin USB diperlukan"
    is UsbConnectionState.Connecting -> "Menghubungkan…"
    is UsbConnectionState.Connected -> "Terhubung"
    is UsbConnectionState.Error -> "Galat"
}

fun UsbConnectionState.statusTone(): Tone = when (this) {
    is UsbConnectionState.Disconnected -> Tone.NEUTRAL
    is UsbConnectionState.PermissionRequired -> Tone.WARNING
    is UsbConnectionState.Connecting -> Tone.INFO
    is UsbConnectionState.Connected -> Tone.SUCCESS
    is UsbConnectionState.Error -> Tone.ERROR
}

fun UsbConnectionState.primaryText(): String = when (this) {
    is UsbConnectionState.Connected -> info.model ?: info.manufacturer ?: device.displayName
    is UsbConnectionState.PermissionRequired -> device.displayName
    is UsbConnectionState.Connecting -> device.displayName
    is UsbConnectionState.Error -> message
    is UsbConnectionState.Disconnected -> "Colokkan printer Epson L3210 melalui kabel USB OTG."
}

fun PrintJobState.label(): String = when (this) {
    PrintJobState.QUEUED -> "Menunggu"
    PrintJobState.RENDERING -> "Merender"
    PrintJobState.SENDING -> "Mengirim"
    PrintJobState.SENT_UNCONFIRMED -> "Terkirim (belum terkonfirmasi)"
    PrintJobState.COMPLETED -> "Selesai"
    PrintJobState.PAUSED -> "Dijeda"
    PrintJobState.CANCELLED -> "Dibatalkan"
    PrintJobState.FAILED -> "Gagal"
}

fun PrintJobState.tone(): Tone = when (this) {
    PrintJobState.QUEUED, PrintJobState.PAUSED -> Tone.NEUTRAL
    PrintJobState.RENDERING, PrintJobState.SENDING -> Tone.INFO
    PrintJobState.SENT_UNCONFIRMED, PrintJobState.COMPLETED -> Tone.SUCCESS
    PrintJobState.CANCELLED -> Tone.WARNING
    PrintJobState.FAILED -> Tone.ERROR
}

fun JobKind.label(): String = when (this) {
    JobKind.PHOTO -> "Foto"
    JobKind.DOCUMENT -> "Dokumen"
    JobKind.PDF -> "PDF"
    JobKind.CODE -> "QR / Barcode"
    JobKind.TEST -> "Tes Cetak"
}

fun ColorMode.label(): String = when (this) {
    ColorMode.COLOR -> "Warna"
    ColorMode.GRAYSCALE -> "Grayscale"
    ColorMode.BLACK_WHITE -> "Hitam putih"
}

fun PrintQuality.label(): String = when (this) {
    PrintQuality.DRAFT -> "Draft (cepat)"
    PrintQuality.STANDARD -> "Standar"
    PrintQuality.HIGH -> "Tinggi (lambat)"
}

fun PaperType.label(): String = when (this) {
    PaperType.PLAIN -> "HVS biasa"
    PaperType.MATTE -> "Matte"
    PaperType.PREMIUM_GLOSSY -> "Premium glossy"
    PaperType.PREMIUM_SEMIGLOSS -> "Premium semigloss"
    PaperType.ENVELOPE -> "Amplop"
    PaperType.ULTRA_GLOSSY -> "Ultra glossy"
    PaperType.PHOTO_GLOSSY -> "Foto glossy"
}

fun ScalingMode.label(): String = when (this) {
    ScalingMode.FIT -> "Sesuaikan halaman"
    ScalingMode.FILL -> "Isi penuh (crop)"
    ScalingMode.ACTUAL -> "Ukuran asli (100%)"
}

fun Orientation.label(): String = when (this) {
    Orientation.PORTRAIT -> "Potret"
    Orientation.LANDSCAPE -> "Lanskap"
}

fun Int.hexLabel(): String = "0x%04X".format(this)
