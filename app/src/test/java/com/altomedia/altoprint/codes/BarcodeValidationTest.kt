package com.altomedia.altoprint.codes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeValidationTest {

    @Test
    fun `empty content is rejected`() {
        assertTrue(BarcodeValidation.validate(BarcodeType.CODE_128, "   ").isNotEmpty())
    }

    @Test
    fun `code 128 accepts printable ascii`() {
        assertTrue(BarcodeValidation.validate(BarcodeType.CODE_128, "ALTO-123").isEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.CODE_128, "bad\nline").isNotEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.CODE_128, "x".repeat(81)).isNotEmpty())
    }

    @Test
    fun `code 39 rejects unsupported characters`() {
        assertTrue(BarcodeValidation.validate(BarcodeType.CODE_39, "ALTO PRINT").isEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.CODE_39, "ALTO@PRINT").isNotEmpty())
    }

    @Test
    fun `ean13 checksum is validated`() {
        assertEquals(1, BarcodeValidation.checksumDigit("400638133393"))
        assertTrue(BarcodeValidation.validate(BarcodeType.EAN_13, "4006381333931").isEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.EAN_13, "4006381333932").isNotEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.EAN_13, "1234").isNotEmpty())
    }

    @Test
    fun `ean8 generated check digit is accepted`() {
        val payload = "9638507"
        val value = payload + BarcodeValidation.checksumDigit(payload)
        assertTrue(BarcodeValidation.validate(BarcodeType.EAN_8, value).isEmpty())
    }

    @Test
    fun `upc e must start with zero or one`() {
        val payload = "2345678"
        val value = payload + BarcodeValidation.checksumDigit(payload)
        assertTrue(BarcodeValidation.validate(BarcodeType.UPC_E, value).isNotEmpty())
    }

    @Test
    fun `itf requires even digit count`() {
        assertTrue(BarcodeValidation.validate(BarcodeType.ITF, "1234").isEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.ITF, "123").isNotEmpty())
        assertTrue(BarcodeValidation.validate(BarcodeType.ITF, "12A4").isNotEmpty())
    }

    @Test
    fun `upce expansion produces eleven digit payload`() {
        val expanded = BarcodeValidation.expandUpceToUpca("1234567")
        assertEquals(11, expanded.length)
        assertTrue(expanded.all { it.isDigit() })
    }
}
