package com.altomedia.altoprint.codes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadBuilderTest {

    @Test
    fun `text payload is trimmed`() {
        val result = QrPayloadBuilder.build(QrContentType.TEXT, QrPayloadFields(text = "  Halo  "))
        assertEquals("Halo", result.getOrNull())
    }

    @Test
    fun `url requires http scheme`() {
        assertEquals(
            "https://example.com",
            QrPayloadBuilder.build(QrContentType.URL, QrPayloadFields(url = "https://example.com")).getOrNull()
        )
        assertTrue(QrPayloadBuilder.build(QrContentType.URL, QrPayloadFields(url = "example.com")).isFailure)
    }

    @Test
    fun `phone and sms validate digits`() {
        assertEquals("tel:+628123", QrPayloadBuilder.build(QrContentType.PHONE, QrPayloadFields(phone = "+628123")).getOrNull())
        assertTrue(QrPayloadBuilder.build(QrContentType.PHONE, QrPayloadFields(phone = "abc")).isFailure)
        assertEquals(
            "SMSTO:+628123:Halo",
            QrPayloadBuilder.build(QrContentType.SMS, QrPayloadFields(phone = "+628123", message = "Halo")).getOrNull()
        )
    }

    @Test
    fun `email encodes subject and body`() {
        val payload = QrPayloadBuilder.build(
            QrContentType.EMAIL,
            QrPayloadFields(email = "a@b.com", subject = "Halo dunia", message = "Isi")
        ).getOrNull()
        assertTrue(payload!!.startsWith("mailto:a@b.com?"))
        assertTrue(payload.contains("subject=Halo+dunia"))
        assertTrue(payload.contains("body=Isi"))
    }

    @Test
    fun `wifi escapes reserved characters`() {
        val payload = QrPayloadBuilder.build(
            QrContentType.WIFI,
            QrPayloadFields(wifiSsid = "My;Net", wifiPassword = "p:a,s", wifiSecurity = "WPA")
        ).getOrNull()
        assertEquals("WIFI:T:WPA;S:My\\;Net;P:p\\:a\\,s;;", payload)
    }

    @Test
    fun `vcard contains required fields`() {
        val payload = QrPayloadBuilder.build(
            QrContentType.VCARD,
            QrPayloadFields(name = "Budi", organization = "ALTOMEDIA", phone = "0812", email = "b@x.com")
        ).getOrNull()!!
        assertTrue(payload.startsWith("BEGIN:VCARD"))
        assertTrue(payload.endsWith("END:VCARD"))
        assertTrue(payload.contains("FN:Budi"))
        assertTrue(payload.contains("ORG:ALTOMEDIA"))
    }

    @Test
    fun `location validates coordinate range`() {
        assertEquals(
            "geo:-6.3,107.1",
            QrPayloadBuilder.build(QrContentType.LOCATION, QrPayloadFields(latitude = "-6.3", longitude = "107.1")).getOrNull()
        )
        assertTrue(QrPayloadBuilder.build(QrContentType.LOCATION, QrPayloadFields(latitude = "95", longitude = "0")).isFailure)
    }

    @Test
    fun `empty content fails`() {
        assertTrue(QrPayloadBuilder.build(QrContentType.TEXT, QrPayloadFields()).isFailure)
    }
}
