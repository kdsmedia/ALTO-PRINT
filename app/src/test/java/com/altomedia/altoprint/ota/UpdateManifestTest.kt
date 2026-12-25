package com.altomedia.altoprint.ota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestTest {

    private val apkName = "AltoPrint-1.0.2-release.apk"
    private val valid = UpdateManifest(
        appName = "AltoPrint",
        versionName = "1.0.2",
        versionCode = 3,
        minimumVersionCode = 2,
        mandatory = false,
        apkFile = apkName,
        apkUrl = UpdatePolicy.APK_PREFIX + "apk/$apkName",
        sha256 = "a".repeat(64),
        releaseDate = "2026-12-25",
        title = "Pembaruan AltoPrint",
        description = "Pembaruan sistem OTA.",
        changelog = listOf("Perbaikan OTA.", "Peningkatan stabilitas."),
        sizeBytes = 1024
    )

    @Test
    fun `json round trip keeps fields`() {
        val text = kotlinx.serialization.json.Json.encodeToString(UpdateManifest.serializer(), valid)
        val parsed = UpdateManifestParser.parse(text)
        assertEquals(valid, parsed)
    }

    @Test
    fun `version json snake case schema is parsed`() {
        val text = """
            {
              "app_name": "AltoPrint",
              "version_name": "1.0.2",
              "version_code": 3,
              "minimum_version_code": 1,
              "mandatory": false,
              "apk_file": "AltoPrint-1.0.2-release.apk",
              "apk_url": "https://raw.githubusercontent.com/kdsmedia/ALTO-PRINT/main/ALTOMEDIA/apk/AltoPrint-1.0.2-release.apk",
              "sha256": "${"a".repeat(64)}",
              "release_date": "2026-12-25",
              "title": "Pembaruan AltoPrint",
              "description": "Pembaruan sistem OTA.",
              "changelog": ["Perbaikan OTA.", "Peningkatan stabilitas."]
            }
        """.trimIndent()

        val parsed = UpdateManifestParser.parse(text)
        assertEquals("AltoPrint", parsed.appName)
        assertEquals(3, parsed.versionCode)
        assertEquals(1, parsed.minimumVersionCode)
        assertEquals(2, parsed.changelog.size)
        assertEquals(0L, parsed.sizeBytes)
        assertTrue(UpdateManifestParser.validate(parsed).isEmpty())
    }

    @Test
    fun `valid manifest has no errors`() {
        assertTrue(UpdateManifestParser.validate(valid).isEmpty())
    }

    @Test
    fun `apk url outside the ALTOMEDIA repository is rejected`() {
        val bad = valid.copy(apkUrl = "http://example.com/app.apk")
        assertTrue(UpdateManifestParser.validate(bad).any { it.contains("URL APK") })
        val otherRepo = valid.copy(
            apkUrl = "https://raw.githubusercontent.com/other/repo/main/ALTOMEDIA/app.apk"
        )
        assertTrue(UpdateManifestParser.validate(otherRepo).any { it.contains("URL APK") })
    }

    @Test
    fun `apk file must match url basename`() {
        val bad = valid.copy(apkFile = "different.apk")
        assertTrue(UpdateManifestParser.validate(bad).any { it.contains("apk_file") })
    }

    @Test
    fun `invalid hash is rejected`() {
        assertTrue(UpdateManifestParser.validate(valid.copy(sha256 = "xyz")).isNotEmpty())
    }

    @Test
    fun `wrong app name is rejected`() {
        assertTrue(UpdateManifestParser.validate(valid.copy(appName = "ALTOMAGIC")).isNotEmpty())
    }

    @Test
    fun `version comparison`() {
        assertTrue(UpdateManifestParser.isNewer(valid, 2))
        assertFalse(UpdateManifestParser.isNewer(valid, 3))
        assertFalse(UpdateManifestParser.isNewer(valid, 4))
    }

    @Test
    fun `mandatory when below minimum supported`() {
        assertTrue(UpdateManifestParser.isMandatory(valid.copy(minimumVersionCode = 3), 2))
        assertFalse(UpdateManifestParser.isMandatory(valid, 3))
        assertTrue(UpdateManifestParser.isMandatory(valid.copy(mandatory = true), 3))
    }
}
