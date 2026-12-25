package com.altomedia.altoprint.print.escpr

import com.altomedia.altoprint.core.model.PrintSettings
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

class EscprEncoderTest {

    private fun marginPx(settings: PrintSettings) =
        (settings.marginMm / 25.4f * EscprEncoder.DPI).roundToInt().coerceAtLeast(0)

    @Test
    fun `printable geometry follows paper and margins`() {
        val settings = PrintSettings()
        val paper = settings.resolvedPaper()
        val encoder = EscprEncoder(ByteArrayOutputStream(), settings)
        val margin = marginPx(settings)
        assertEquals(paper.widthPx(false) - 2 * margin, encoder.printableWidth)
        assertEquals(paper.heightPx(false) - 2 * margin, encoder.printableHeight)
    }

    @Test
    fun `job prefix and suffix frame the job`() {
        val out = ByteArrayOutputStream()
        val encoder = EscprEncoder(out, PrintSettings())
        encoder.startJob()
        val afterStart = out.toByteArray()
        assertTrue(afterStart.size > EscprEncoder.JOB_PREFIX.size)
        assertArrayEquals(
            EscprEncoder.JOB_PREFIX,
            afterStart.copyOfRange(0, EscprEncoder.JOB_PREFIX.size)
        )
        encoder.startPage(false)
        encoder.endPage()
        encoder.endJob()
        val bytes = out.toByteArray()
        assertTrue(bytes.size > EscprEncoder.JOB_PREFIX.size + EscprEncoder.JOB_SUFFIX.size)
        assertArrayEquals(
            EscprEncoder.JOB_SUFFIX,
            bytes.copyOfRange(bytes.size - EscprEncoder.JOB_SUFFIX.size, bytes.size)
        )
    }

    @Test
    fun `white rows are skipped`() {
        val out = ByteArrayOutputStream()
        val encoder = EscprEncoder(out, PrintSettings())
        encoder.startJob()
        encoder.startPage(false)
        val before = out.size()
        val white = object : RowSource {
            override val width = encoder.printableWidth
            override val height = encoder.printableHeight
            override fun readRow(y: Int, out: IntArray) = out.fill(-1)
        }
        encoder.writeRow(0, white)
        assertEquals(before, out.size())
        encoder.endPage()
        encoder.endJob()
    }

    @Test
    fun `rows must be written in ascending order`() {
        val encoder = EscprEncoder(ByteArrayOutputStream(), PrintSettings())
        encoder.startJob()
        encoder.startPage(false)
        val source = object : RowSource {
            override val width = encoder.printableWidth
            override val height = encoder.printableHeight
            override fun readRow(y: Int, out: IntArray) = out.fill(-0x1000000)
        }
        encoder.writeRow(5, source)
        assertThrows(IllegalArgumentException::class.java) { encoder.writeRow(4, source) }
    }

    @Test
    fun `row width must match printable width`() {
        val encoder = EscprEncoder(ByteArrayOutputStream(), PrintSettings())
        encoder.startJob()
        encoder.startPage(false)
        val wrong = object : RowSource {
            override val width = 10
            override val height = 10
            override fun readRow(y: Int, out: IntArray) = Unit
        }
        assertThrows(IllegalArgumentException::class.java) { encoder.writeRow(0, wrong) }
    }
}
