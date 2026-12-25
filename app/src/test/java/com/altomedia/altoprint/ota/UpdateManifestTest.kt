package com.altomedia.altoprint.ota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestTest {

    private val valid = UpdateManifest(
        versionCode = 2,
        versionName = "1.0.1",
        changelog = "Perbaikan",
        apkUrl = "https://example.com/app.apk",
        sizeBytes = 1024,
        sha256 = "a".repeat(64),
        minSupportedVersionCode = 1,
        mandatory = false
    )

    @Test
    fun `json round trip keeps fields`() {
        val text = kotlinx.serialization.json.Json.encodeToString(UpdateManifest.serializer(), valid)
        val parsed = UpdateManifestParser.parse(text)
        assertEquals(valid, parsed)
    }

    @Test
    fun `valid manifest has no errors`() {
        assertTrue(UpdateManifestParser.validate(valid).isEmpty())
    }

    @Test
    fun `non https url is rejected`() {
        val bad = valid.copy(apkUrl = "http://example.com/app.apk")
        assertTrue(UpdateManifestParser.validate(bad).any { it.contains("HTTPS") })
    }

    @Test
    fun `invalid hash is rejected`() {
        assertTrue(UpdateManifestParser.validate(valid.copy(sha256 = "xyz")).isNotEmpty())
    }

    @Test
    fun `version comparison`() {
        assertTrue(UpdateManifestParser.isNewer(valid, 1))
        assertFalse(UpdateManifestParser.isNewer(valid, 2))
        assertFalse(UpdateManifestParser.isNewer(valid, 3))
    }

    @Test
    fun `mandatory when below minimum supported`() {
        assertTrue(UpdateManifestParser.isMandatory(valid.copy(minSupportedVersionCode = 2), 1))
        assertFalse(UpdateManifestParser.isMandatory(valid, 2))
    }
}
