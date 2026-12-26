package com.altomedia.altoprint.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.altomedia.altoprint.codes.BarcodeType
import com.altomedia.altoprint.codes.BarcodeValidation
import com.altomedia.altoprint.codes.CodeGenerator
import com.altomedia.altoprint.codes.CodeStyle
import com.altomedia.altoprint.codes.QrContentType
import com.altomedia.altoprint.codes.QrPayloadBuilder
import com.altomedia.altoprint.codes.QrPayloadFields
import com.altomedia.altoprint.core.model.ColorMode
import com.altomedia.altoprint.core.model.JobKind
import com.altomedia.altoprint.core.model.PrintSettings
import com.altomedia.altoprint.core.model.ScalingMode
import com.altomedia.altoprint.di.PrintDraft
import com.altomedia.altoprint.files.AppFileStore
import com.altomedia.altoprint.files.FileSharing
import com.altomedia.altoprint.pdf.PdfPageSpec
import com.altomedia.altoprint.ui.components.AppScaffold
import com.altomedia.altoprint.ui.components.GlassCard
import com.altomedia.altoprint.ui.components.InfoBanner
import com.altomedia.altoprint.ui.components.LabeledDropdown
import com.altomedia.altoprint.ui.components.LabeledTextField
import com.altomedia.altoprint.ui.components.PillTabs
import com.altomedia.altoprint.ui.components.PrimaryButton
import com.altomedia.altoprint.ui.components.ScreenScroll
import com.altomedia.altoprint.ui.components.SectionTitle
import com.altomedia.altoprint.ui.components.SecondaryButton
import com.altomedia.altoprint.ui.components.SliderRow
import com.altomedia.altoprint.ui.components.StatusPill
import com.altomedia.altoprint.ui.components.Tone
import com.altomedia.altoprint.ui.components.rememberContainer
import com.altomedia.altoprint.ui.theme.CardNavy
import com.altomedia.altoprint.ui.theme.CardNavyDeep
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun CodesScreen(onBack: () -> Unit, onPreview: () -> Unit) {
    val context = LocalContext.current
    val container = rememberContainer()
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(0) }
    var qrType by remember { mutableStateOf(QrContentType.URL) }
    var fields by remember { mutableStateOf(QrPayloadFields()) }
    var barcodeType by remember { mutableStateOf(BarcodeType.CODE_128) }
    var barcodeContent by remember { mutableStateOf("") }
    var size by remember { mutableStateOf(1024f) }
    var margin by remember { mutableStateOf(4f) }
    var ec by remember { mutableStateOf(ErrorCorrectionLevel.M) }
    var barcodeHeight by remember { mutableStateOf(320f) }
    var foreground by remember { mutableStateOf(Color.Black) }
    var background by remember { mutableStateOf(Color.White) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var savedFile by remember { mutableStateOf<File?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var advanced by remember { mutableStateOf(false) }

    fun style() = CodeStyle(
        sizePx = size.roundToInt(),
        marginModules = margin.roundToInt(),
        errorCorrection = ec,
        barcodeHeightPx = barcodeHeight.roundToInt(),
        foreground = foreground.toArgb(),
        background = background.toArgb()
    )

    fun generate() {
        error = null
        message = null
        savedFile = null
        if (tab == 0) {
            val payload = QrPayloadBuilder.build(qrType, fields)
            payload.onFailure { error = it.message }
            payload.onSuccess { content ->
                CodeGenerator.generateQr(content, style()).fold(
                    onSuccess = { bitmap = it },
                    onFailure = { error = "Gagal membuat QR: ${it.message}" }
                )
            }
        } else {
            val errors = BarcodeValidation.validate(barcodeType, barcodeContent)
            if (errors.isNotEmpty()) {
                error = errors.joinToString("\n")
            } else {
                CodeGenerator.generateBarcode(barcodeType, barcodeContent.trim(), style()).fold(
                    onSuccess = { bitmap = it },
                    onFailure = { error = "Gagal membuat barcode: ${it.message}" }
                )
            }
        }
    }

    fun saveImage(png: Boolean): File? {
        val bmp = bitmap ?: return null
        return runCatching {
            container.fileStore.saveBitmap(
                bmp,
                AppFileStore.EXPORTS,
                if (png) "code_${System.currentTimeMillis()}.png" else "code_${System.currentTimeMillis()}.jpg",
                if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                if (png) 100 else 95
            )
        }.getOrNull()
    }

    AppScaffold(
        title = "Barcode & QR",
        subtitle = "Generator kode",
        onBack = onBack,
        actions = {
            StatusPill(
                when {
                    error != null -> "Periksa"
                    bitmap != null -> "Siap"
                    else -> "Draf"
                },
                when {
                    error != null -> Tone.ERROR
                    bitmap != null -> Tone.SUCCESS
                    else -> Tone.NEUTRAL
                }
            )
            Spacer(Modifier.width(10.dp))
        }
    ) {
        Box(Modifier.weight(1f)) {
            ScreenScroll {
            PillTabs(
                labels = listOf("QR Code", "Barcode"),
                selectedIndex = tab,
                onSelect = { tab = it; bitmap = null; error = null; message = null; savedFile = null }
            )

            if (tab == 0) {
                GlassCard {
                    LabeledDropdown(
                        label = "Jenis isi QR",
                        options = QrContentType.entries,
                        selected = qrType,
                        display = { it.label },
                        onSelect = { qrType = it; bitmap = null }
                    )
                    Spacer(Modifier.height(8.dp))
                    when (qrType) {
                        QrContentType.TEXT -> LabeledTextField(
                            "Teks", fields.text, { fields = fields.copy(text = it) },
                            singleLine = false, minLines = 3
                        )
                        QrContentType.URL -> LabeledTextField(
                            "URL", fields.url, { fields = fields.copy(url = it) },
                            placeholder = "https://contoh.com", keyboardType = KeyboardType.Uri
                        )
                        QrContentType.PHONE -> LabeledTextField(
                            "Nomor telepon", fields.phone, { fields = fields.copy(phone = it) },
                            keyboardType = KeyboardType.Phone
                        )
                        QrContentType.EMAIL -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabeledTextField("Email", fields.email, { fields = fields.copy(email = it) }, keyboardType = KeyboardType.Email)
                            LabeledTextField("Subjek", fields.subject, { fields = fields.copy(subject = it) })
                            LabeledTextField("Pesan", fields.message, { fields = fields.copy(message = it) }, singleLine = false, minLines = 2)
                        }
                        QrContentType.SMS -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabeledTextField("Nomor telepon", fields.phone, { fields = fields.copy(phone = it) }, keyboardType = KeyboardType.Phone)
                            LabeledTextField("Pesan", fields.message, { fields = fields.copy(message = it) }, singleLine = false, minLines = 2)
                        }
                        QrContentType.VCARD -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabeledTextField("Nama", fields.name, { fields = fields.copy(name = it) })
                            LabeledTextField("Organisasi", fields.organization, { fields = fields.copy(organization = it) })
                            LabeledTextField("Telepon", fields.phone, { fields = fields.copy(phone = it) }, keyboardType = KeyboardType.Phone)
                            LabeledTextField("Email", fields.email, { fields = fields.copy(email = it) }, keyboardType = KeyboardType.Email)
                            LabeledTextField("URL", fields.url, { fields = fields.copy(url = it) }, keyboardType = KeyboardType.Uri)
                        }
                        QrContentType.WIFI -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabeledTextField("SSID", fields.wifiSsid, { fields = fields.copy(wifiSsid = it) })
                            LabeledTextField("Kata sandi", fields.wifiPassword, { fields = fields.copy(wifiPassword = it) })
                            LabeledDropdown(
                                label = "Keamanan",
                                options = listOf("WPA", "WEP", "nopass"),
                                selected = fields.wifiSecurity,
                                display = { it },
                                onSelect = { fields = fields.copy(wifiSecurity = it) }
                            )
                            Text(
                                "QR Wi-Fi hanya berisi teks konfigurasi. Jangan bagikan ke orang yang tidak dipercaya.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        QrContentType.LOCATION -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabeledTextField("Latitude", fields.latitude, { fields = fields.copy(latitude = it) }, keyboardType = KeyboardType.Decimal)
                            LabeledTextField("Longitude", fields.longitude, { fields = fields.copy(longitude = it) }, keyboardType = KeyboardType.Decimal)
                        }
                        QrContentType.PRODUCT -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LabeledTextField("Nama produk", fields.productName, { fields = fields.copy(productName = it) })
                            LabeledTextField("Kode produk", fields.productCode, { fields = fields.copy(productCode = it) })
                            LabeledTextField("Harga", fields.price, { fields = fields.copy(price = it) })
                        }
                        QrContentType.PAYMENT -> LabeledTextField(
                            "Informasi pembayaran (teks)", fields.paymentInfo,
                            { fields = fields.copy(paymentInfo = it) }, singleLine = false, minLines = 3,
                            supporting = "Aplikasi hanya menyimpan teks. Tidak ada proses pembayaran."
                        )
                    }
                }
            } else {
                GlassCard {
                    LabeledDropdown(
                        label = "Jenis barcode",
                        options = BarcodeType.entries,
                        selected = barcodeType,
                        display = { it.displayName },
                        onSelect = { barcodeType = it; bitmap = null }
                    )
                    Spacer(Modifier.height(8.dp))
                    LabeledTextField(
                        label = "Isi barcode",
                        value = barcodeContent,
                        onValueChange = { barcodeContent = it },
                        supporting = barcodeHint(barcodeType),
                        keyboardType = if (barcodeType == BarcodeType.CODE_128 || barcodeType == BarcodeType.CODE_39)
                            KeyboardType.Text else KeyboardType.Number
                    )
                    val validation = BarcodeValidation.validate(barcodeType, barcodeContent)
                    if (barcodeContent.isNotBlank() && validation.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            validation.joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            SectionTitle("Kustomisasi")
            GlassCard {
                Text("Warna kode", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CodeColorChoice(
                        "Hitam",
                        Color.Black,
                        Color.White,
                        foreground == Color.Black && background == Color.White,
                        Modifier.weight(1f)
                    ) { foreground = Color.Black; background = Color.White }
                    CodeColorChoice(
                        "Biru",
                        Color(0xFF2F6FE4),
                        Color.White,
                        foreground == Color(0xFF2F6FE4) && background == Color.White,
                        Modifier.weight(1f)
                    ) { foreground = Color(0xFF2F6FE4); background = Color.White }
                    CodeColorChoice(
                        "Invert",
                        Color.White,
                        Color.Black,
                        foreground == Color.White && background == Color.Black,
                        Modifier.weight(1f)
                    ) { foreground = Color.White; background = Color.Black }
                }
                Spacer(Modifier.height(6.dp))
                SliderRow(
                    label = "Ukuran",
                    value = size,
                    range = 256f..2048f,
                    steps = 13,
                    valueText = "${size.roundToInt()} px",
                    onValueChange = { size = it }
                )
                SliderRow(
                    label = "Margin modul",
                    value = margin,
                    range = 0f..8f,
                    steps = 7,
                    valueText = margin.roundToInt().toString(),
                    onValueChange = { margin = it }
                )
                if (tab == 0) {
                    LabeledDropdown(
                        label = "Koreksi galat",
                        options = listOf(
                            ErrorCorrectionLevel.L, ErrorCorrectionLevel.M,
                            ErrorCorrectionLevel.Q, ErrorCorrectionLevel.H
                        ),
                        selected = ec,
                        display = { it.toString() },
                        onSelect = { ec = it }
                    )
                } else {
                    SliderRow(
                        label = "Tinggi barcode",
                        value = barcodeHeight,
                        range = 128f..1024f,
                        steps = 13,
                        valueText = "${barcodeHeight.roundToInt()} px",
                        onValueChange = { barcodeHeight = it }
                    )
                }
            }

            val bmp = bitmap
            if (bmp != null) {
                GlassCard(padding = 12) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionTitle("Hasil kode", modifier = Modifier.weight(1f))
                        StatusPill(if (tab == 0) "QR" else "Barcode", Tone.SUCCESS)
                    }
                    Text(
                        if (tab == 0) {
                            "QR · ${size.roundToInt()} px · margin ${margin.roundToInt()} · EC $ec"
                        } else {
                            "Barcode · ${size.roundToInt()} px · tinggi ${barcodeHeight.roundToInt()} px"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    val stageShape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(stageShape)
                            .background(Brush.verticalGradient(listOf(CardNavy, CardNavyDeep)))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), stageShape)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val plateShape = RoundedCornerShape(8.dp)
                        Box(
                            Modifier
                                .fillMaxWidth(0.72f)
                                .aspectRatio(if (tab == 0) 1f else 1.9f)
                                .shadow(8.dp, plateShape, clip = false)
                                .clip(plateShape)
                                .background(background, plateShape)
                                .border(1.dp, Color.White.copy(alpha = 0.35f), plateShape)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Hasil kode",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton("Simpan Gambar", modifier = Modifier.weight(1f), icon = Icons.Outlined.Save) {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) { saveImage(true) }
                                savedFile = file
                                message = if (file != null) "PNG tersimpan: ${file.name}" else "Gagal menyimpan PNG."
                            }
                        }
                        PrimaryButton("Cetak Langsung", modifier = Modifier.weight(1f), icon = Icons.Outlined.Print) {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) { saveImage(true) }
                                if (file == null) {
                                    message = "Gagal menyiapkan berkas cetak."
                                } else {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    container.printDraft.set(
                                        PrintDraft(
                                            title = file.name,
                                            kind = JobKind.CODE,
                                            sourceUris = listOf(uri.toString()),
                                            pageSelection = null,
                                            pageCount = 1,
                                            settings = PrintSettings(
                                                colorMode = ColorMode.BLACK_WHITE,
                                                scaling = ScalingMode.FIT,
                                                marginMm = 6f
                                            )
                                        )
                                    )
                                    onPreview()
                                }
                            }
                        }
                    }
                    SecondaryButton(if (advanced) "Sembunyikan opsi" else "Opsi lain") { advanced = !advanced }
                    if (advanced) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryButton("JPG", modifier = Modifier.weight(1f), icon = Icons.Outlined.Save) {
                                scope.launch {
                                    val file = withContext(Dispatchers.IO) { saveImage(false) }
                                    savedFile = file
                                    message = if (file != null) "JPG tersimpan: ${file.name}" else "Gagal menyimpan JPG."
                                }
                            }
                            SecondaryButton("Bagikan", modifier = Modifier.weight(1f), icon = Icons.Outlined.Share, enabled = savedFile != null) {
                                savedFile?.let { FileSharing.share(context, listOf(it)) }
                            }
                        }
                        SecondaryButton("Ekspor PDF", icon = Icons.Outlined.PictureAsPdf) {
                            scope.launch {
                                val file = withContext(Dispatchers.IO) { saveImage(true) }
                                if (file == null) {
                                    message = "Gagal menyiapkan gambar."
                                } else {
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                    val pdf = withContext(Dispatchers.IO) {
                                        runCatching {
                                            container.fileStore.write(AppFileStore.EXPORTS, "code_${System.currentTimeMillis()}.pdf") { out ->
                                                kotlinx.coroutines.runBlocking {
                                                    container.pdfBuilder.build(
                                                        pages = listOf(PdfPageSpec(uri.toString())),
                                                        output = out,
                                                        targetDpi = 300
                                                    )
                                                }
                                            }
                                        }.getOrNull()
                                    }
                                    message = if (pdf != null) "PDF tersimpan: ${pdf.name}" else "Gagal membuat PDF."
                                }
                            }
                        }
                    }
                }
            }

            if (error != null) {
                InfoBanner(text = error!!, title = "Tidak dapat membuat kode", tone = Tone.ERROR)
            }
            if (message != null) {
                InfoBanner(text = message!!, tone = Tone.INFO)
            }
                Spacer(Modifier.height(6.dp))
            }
        }
        CodeGenerateBar(
            label = if (bitmap != null) "Perbarui Kode" else "Buat Kode",
            detail = if (tab == 0) {
                "QR · ${size.roundToInt()} px · margin ${margin.roundToInt()}"
            } else {
                "Barcode · ${size.roundToInt()} px · tinggi ${barcodeHeight.roundToInt()} px"
            },
            onGenerate = { generate() }
        )
    }
}

@Composable
private fun CodeGenerateBar(
    label: String,
    detail: String,
    onGenerate: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 2.dp, bottom = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Generator",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            PrimaryButton(
                label,
                modifier = Modifier.weight(1.2f),
                icon = Icons.Outlined.QrCode2,
                onClick = onGenerate
            )
        }
    }
}

@Composable
private fun CodeColorChoice(
    label: String,
    codeColor: Color,
    surfaceColor: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        padding = 8,
        outlineColor = if (selected) MaterialTheme.colorScheme.primary else null
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(shape)
                    .background(surfaceColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, shape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.size(12.dp).background(codeColor, RoundedCornerShape(3.dp)))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

private fun barcodeHint(type: BarcodeType): String = when (type) {
    BarcodeType.CODE_128 -> "ASCII yang dapat dicetak, maksimum 80 karakter."
    BarcodeType.CODE_39 -> "Angka dan huruf besar, spasi, - . \$ / + %"
    BarcodeType.EAN_8 -> "Tepat 8 digit termasuk digit cek."
    BarcodeType.EAN_13 -> "Tepat 13 digit termasuk digit cek."
    BarcodeType.UPC_A -> "Tepat 12 digit termasuk digit cek."
    BarcodeType.UPC_E -> "Tepat 8 digit, dimulai 0 atau 1."
    BarcodeType.ITF -> "Jumlah digit genap, 2 sampai 80 digit."
    BarcodeType.CODABAR -> "0-9 dan - \$ : / . +"
}
