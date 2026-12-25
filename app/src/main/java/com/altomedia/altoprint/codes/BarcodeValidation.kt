package com.altomedia.altoprint.codes

import com.google.zxing.BarcodeFormat as ZxingFormat

enum class BarcodeType(val displayName: String, val zxing: ZxingFormat) {
    CODE_128("CODE 128", ZxingFormat.CODE_128),
    CODE_39("CODE 39", ZxingFormat.CODE_39),
    EAN_8("EAN-8", ZxingFormat.EAN_8),
    EAN_13("EAN-13", ZxingFormat.EAN_13),
    UPC_A("UPC-A", ZxingFormat.UPC_A),
    UPC_E("UPC-E", ZxingFormat.UPC_E),
    ITF("ITF", ZxingFormat.ITF),
    CODABAR("Codabar", ZxingFormat.CODABAR)
}

/** Pure validation so it can be unit-tested without Android. */
object BarcodeValidation {

    private const val CODE39_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%"
    private const val CODABAR_CHARS = "0123456789-\$:/.+"

    fun validate(type: BarcodeType, raw: String): List<String> {
        val value = raw.trim()
        val errors = mutableListOf<String>()
        if (value.isEmpty()) {
            errors.add("Isi barcode tidak boleh kosong.")
            return errors
        }
        when (type) {
            BarcodeType.CODE_128 -> {
                if (value.length > 80) errors.add("CODE 128 maksimum 80 karakter.")
                if (value.any { it.code !in 32..126 }) errors.add("CODE 128 hanya menerima karakter ASCII yang dapat dicetak.")
            }
            BarcodeType.CODE_39 -> {
                val bad = value.uppercase().filter { it !in CODE39_CHARS }
                if (bad.isNotEmpty()) errors.add("CODE 39 tidak mendukung karakter: ${bad.toSet().joinToString(" ")}")
                if (value.length > 43) errors.add("CODE 39 maksimum 43 karakter.")
            }
            BarcodeType.EAN_8 -> errors += validateFixedNumeric(value, 8, "EAN-8")
            BarcodeType.EAN_13 -> errors += validateFixedNumeric(value, 13, "EAN-13")
            BarcodeType.UPC_A -> errors += validateFixedNumeric(value, 12, "UPC-A")
            BarcodeType.UPC_E -> {
                errors += validateFixedNumeric(value, 8, "UPC-E")
                if (value.length == 8 && value.all { it.isDigit() } && !value.startsWith("0") && !value.startsWith("1")) {
                    errors.add("UPC-E harus dimulai dengan 0 atau 1.")
                }
            }
            BarcodeType.ITF -> {
                if (!value.all { it.isDigit() }) errors.add("ITF hanya menerima angka.")
                if (value.length % 2 != 0) errors.add("ITF memerlukan jumlah digit genap.")
                if (value.length !in 2..80) errors.add("ITF panjang 2 sampai 80 digit.")
            }
            BarcodeType.CODABAR -> {
                val body = value.removePrefix("A").removePrefix("B").removePrefix("C").removePrefix("D")
                    .removeSuffix("A").removeSuffix("B").removeSuffix("C").removeSuffix("D")
                val bad = body.filter { it !in CODABAR_CHARS }
                if (bad.isNotEmpty()) errors.add("Codabar tidak mendukung karakter: ${bad.toSet().joinToString(" ")}")
                if (value.length > 60) errors.add("Codabar maksimum 60 karakter.")
            }
        }
        return errors
    }

    private fun validateFixedNumeric(value: String, length: Int, label: String): List<String> {
        val errors = mutableListOf<String>()
        if (value.length != length) {
            errors.add("$label harus $length digit (saat ini ${value.length}).")
            return errors
        }
        if (!value.all { it.isDigit() }) {
            errors.add("$label hanya menerima angka.")
            return errors
        }
        val expected = checksumDigit(value.dropLast(1))
        if (value.last() - '0' != expected) {
            errors.add("Digit cek $label tidak valid (seharusnya $expected).")
        }
        return errors
    }

    /** EAN-8/EAN-13/UPC-A check digit. Input is the payload without the check digit. */
    fun checksumDigit(payload: String): Int {
        require(payload.isNotEmpty())
        var sum = 0
        var weight = 3
        for (i in payload.indices.reversed()) {
            val d = payload[i] - '0'
            require(d in 0..9) { "Payload must be numeric" }
            sum += d * weight
            weight = 4 - weight
        }
        return (10 - sum % 10) % 10
    }

    /** Expands a UPC-E payload (7 digits, no check) to UPC-A (11 payload digits). */
    fun expandUpceToUpca(payload: String): String {
        require(payload.length == 7 && payload.all { it.isDigit() }) { "UPC-E payload must be 7 digits" }
        val ns = payload[0]
        val d1 = payload[1]; val d2 = payload[2]; val d3 = payload[3]
        val d4 = payload[4]; val d5 = payload[5]; val d6 = payload[6]
        return when (d6) {
            '0', '1', '2' -> "$ns$d1$d2$d6" + "0000" + "$d3$d4$d5"
            '3' -> "$ns$d1$d2$d3" + "00000" + "$d4$d5"
            '4' -> "$ns$d1$d2$d3$d4" + "00000" + d5
            else -> "$ns$d1$d2$d3$d4$d5" + "0000" + d6
        }
    }
}
