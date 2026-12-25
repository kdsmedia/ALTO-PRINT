package com.altomedia.altoprint.codes

/** QR payload builders. Content is only ever encoded as text; nothing is executed. */
enum class QrContentType(val label: String) {
    TEXT("Teks"),
    URL("URL"),
    PHONE("Telepon"),
    EMAIL("Email"),
    SMS("SMS"),
    VCARD("Kontak / VCard"),
    WIFI("Wi-Fi (teks)"),
    LOCATION("Lokasi / GPS"),
    PRODUCT("Produk"),
    PAYMENT("Pembayaran (teks)")
}

data class QrPayloadFields(
    val text: String = "",
    val url: String = "",
    val phone: String = "",
    val email: String = "",
    val subject: String = "",
    val message: String = "",
    val name: String = "",
    val organization: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: String = "WPA",
    val latitude: String = "",
    val longitude: String = "",
    val productName: String = "",
    val productCode: String = "",
    val price: String = "",
    val paymentInfo: String = ""
)

object QrPayloadBuilder {

    fun build(type: QrContentType, f: QrPayloadFields): Result<String> {
        val payload = when (type) {
            QrContentType.TEXT -> f.text
            QrContentType.URL -> f.url.ifBlank { "https://" }
            QrContentType.PHONE -> "tel:${f.phone}"
            QrContentType.EMAIL -> buildString {
                append("mailto:${f.email}")
                val params = listOfNotNull(
                    f.subject.takeIf { it.isNotBlank() }?.let { "subject=${encode(it)}" },
                    f.message.takeIf { it.isNotBlank() }?.let { "body=${encode(it)}" }
                )
                if (params.isNotEmpty()) append("?").append(params.joinToString("&"))
            }
            QrContentType.SMS -> "SMSTO:${f.phone}:${f.message}"
            QrContentType.VCARD -> buildString {
                appendLine("BEGIN:VCARD")
                appendLine("VERSION:3.0")
                appendLine("FN:${f.name}")
                if (f.organization.isNotBlank()) appendLine("ORG:${f.organization}")
                if (f.phone.isNotBlank()) appendLine("TEL:${f.phone}")
                if (f.email.isNotBlank()) appendLine("EMAIL:${f.email}")
                if (f.url.isNotBlank()) appendLine("URL:${f.url}")
                append("END:VCARD")
            }
            QrContentType.WIFI -> "WIFI:T:${f.wifiSecurity};S:${escapeWifi(f.wifiSsid)};P:${escapeWifi(f.wifiPassword)};;"
            QrContentType.LOCATION -> "geo:${f.latitude},${f.longitude}"
            QrContentType.PRODUCT -> buildString {
                append(f.productName)
                if (f.productCode.isNotBlank()) append(" | ").append(f.productCode)
                if (f.price.isNotBlank()) append(" | ").append(f.price)
            }
            QrContentType.PAYMENT -> f.paymentInfo
        }.trim()

        val errors = validate(type, f, payload)
        return if (errors.isEmpty()) Result.success(payload) else Result.failure(IllegalArgumentException(errors.joinToString(" ")))
    }

    private fun validate(type: QrContentType, f: QrPayloadFields, payload: String): List<String> {
        val e = mutableListOf<String>()
        if (payload.isEmpty()) e.add("Isi QR tidak boleh kosong.")
        if (payload.toByteArray(Charsets.UTF_8).size > 2953) e.add("Data terlalu besar untuk QR (maks. ~2953 byte).")
        when (type) {
            QrContentType.URL -> if (!f.url.startsWith("http://") && !f.url.startsWith("https://")) {
                e.add("URL harus dimulai dengan http:// atau https://.")
            }
            QrContentType.PHONE, QrContentType.SMS ->
                if (f.phone.isBlank() || f.phone.any { it.isLetter() }) e.add("Nomor telepon tidak valid.")
            QrContentType.EMAIL -> if (!f.email.contains("@") || f.email.startsWith("@")) e.add("Email tidak valid.")
            QrContentType.WIFI -> if (f.wifiSsid.isBlank()) e.add("SSID Wi-Fi wajib diisi.")
            QrContentType.LOCATION -> {
                val lat = f.latitude.toDoubleOrNull()
                val lon = f.longitude.toDoubleOrNull()
                if (lat == null || lat !in -90.0..90.0) e.add("Latitude harus angka -90..90.")
                if (lon == null || lon !in -180.0..180.0) e.add("Longitude harus angka -180..180.")
            }
            QrContentType.VCARD -> if (f.name.isBlank()) e.add("Nama kontak wajib diisi.")
            else -> Unit
        }
        return e
    }

    private fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8")
    private fun escapeWifi(value: String): String =
        value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")
}
