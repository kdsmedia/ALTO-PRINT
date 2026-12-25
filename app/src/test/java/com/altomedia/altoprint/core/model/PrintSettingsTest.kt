package com.altomedia.altoprint.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrintSettingsTest {

    @Test
    fun `default settings are valid`() {
        assertTrue(PrintSettings().blockingErrors().isEmpty())
    }

    @Test
    fun `copies outside range are rejected`() {
        assertTrue(PrintSettings(copies = 0).blockingErrors().isNotEmpty())
        assertTrue(PrintSettings(copies = 100).blockingErrors().isNotEmpty())
    }

    @Test
    fun `custom paper wider than printer is rejected`() {
        val settings = PrintSettings(paper = PaperSize.CUSTOM, customWidthMm = 300f, customHeightMm = 200f)
        assertTrue(settings.blockingErrors().any { it.contains("215,9") })
    }

    @Test
    fun `custom paper with zero size is rejected`() {
        val settings = PrintSettings(paper = PaperSize.CUSTOM, customWidthMm = 0f, customHeightMm = 0f)
        assertTrue(settings.blockingErrors().isNotEmpty())
    }

    @Test
    fun `borderless is reported unsupported`() {
        assertTrue(PrintSettings(borderless = true).blockingErrors().any { it.contains("Borderless") })
    }

    @Test
    fun `legal is a warning not a blocker`() {
        val settings = PrintSettings(paper = PaperSize.LEGAL)
        assertTrue(settings.warnings().isNotEmpty())
        assertFalse(settings.blockingErrors().any { it.startsWith("Legal") })
    }

    @Test
    fun `resolved paper swaps dimensions in landscape`() {
        val portrait = PrintSettings(paper = PaperSize.A4).resolvedPaper()
        assertEquals(2976, portrait.widthPx(landscape = false))
        assertEquals(4209, portrait.heightPx(landscape = false))
        assertEquals(4209, portrait.widthPx(landscape = true))
        assertEquals(2976, portrait.heightPx(landscape = true))
    }
}
