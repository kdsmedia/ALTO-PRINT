package com.altomedia.altoprint.print.escpr

import com.altomedia.altoprint.core.model.ColorMode
import com.altomedia.altoprint.core.model.PrintSettings
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.roundToInt

/**
 * Clean-room ESC/P-R (ESC/P Raster) raster job encoder.
 *
 * Command framing and the job prefix layout follow the publicly documented
 * behaviour of the MIT-licensed github.com/rya112/epson-l3150-plus project
 * (docs/PROTOCOL.md). No GPL driver source is used. See NOTICE.
 *
 * Call order: [startJob], then per page [startPage], [writeRow]* [endPage],
 * finally [endJob].
 */
class EscprEncoder(
    private val out: OutputStream,
    private val settings: PrintSettings
) {
    private enum class State { NEW, IN_JOB, IN_PAGE, DONE }

    private val marginPx: Int = (settings.marginMm / 25.4f * DPI).roundToInt().coerceAtLeast(0)
    private val paper = settings.resolvedPaper()
    val printableWidth: Int =
        (paper.widthPx(settings.isLandscape) - 2 * marginPx).coerceAtLeast(1)
    val printableHeight: Int =
        (paper.heightPx(settings.isLandscape) - 2 * marginPx).coerceAtLeast(1)

    private var state = State.NEW
    private var lastRow = -1
    private val rowRgb = ByteArray(printableWidth * 3)
    private val packed = ByteArray(printableWidth * 4 + 8)
    private val rowBuffer = IntArray(printableWidth)

    fun startJob() {
        expect(State.NEW)
        out.write(JOB_PREFIX)
        command('q', "setq") {
            u8(settings.paperType.escprCode)
            u8(settings.quality.escprCode)
            u8(if (settings.colorMode != ColorMode.COLOR) 1 else 0)
            u8(0); u8(0); u8(0)
            u8(0); u16(0)
        }
        command('j', "setj") {
            u32(paper.widthPx(settings.isLandscape))
            u32(paper.heightPx(settings.isLandscape))
            u16(marginPx)
            u16(marginPx)
            u32(printableWidth)
            u32(printableHeight)
            u8(0) // 360 dpi
            u8(if (settings.slowBidirectional) 1 else 0)
        }
        state = State.IN_JOB
    }

    fun startPage(morePagesFollow: Boolean) {
        expect(State.IN_JOB)
        command('p', "sttp") {}
        command('p', "setn") { u8(if (morePagesFollow) 1 else 0) }
        lastRow = -1
        state = State.IN_PAGE
    }

    fun writeRow(y: Int, source: RowSource) {
        expect(State.IN_PAGE)
        require(source.width == printableWidth) {
            "Row width ${source.width} != printable width $printableWidth"
        }
        require(y in 0 until printableHeight) { "Row $y outside page" }
        require(y > lastRow) { "Rows must be written in ascending order" }
        lastRow = y
        if (!fillRow(source, y)) return

        val packedSize = packRow()
        val useRaw = packedSize >= rowRgb.size
        val data = if (useRaw) rowRgb else packed
        val length = if (useRaw) rowRgb.size else packedSize
        header('d', "dsnd", 7 + length)
        out.write(
            byteArrayOf(
                0, 0,
                (y ushr 8).toByte(), y.toByte(),
                if (useRaw) 0 else 1,
                (length ushr 8).toByte(), length.toByte()
            )
        )
        out.write(data, 0, length)
    }

    fun endPage() {
        expect(State.IN_PAGE)
        command('p', "endp") { u8(0) }
        state = State.IN_JOB
    }

    fun endJob() {
        expect(State.IN_JOB)
        command('j', "endj") {}
        out.write(JOB_SUFFIX)
        out.flush()
        state = State.DONE
    }

    /** Returns false when the row is entirely white and can be skipped. */
    private fun fillRow(source: RowSource, y: Int): Boolean {
        source.readRow(y, rowBuffer)
        var hasInk = false
        var o = 0
        for (i in 0 until printableWidth) {
            val p = rowBuffer[i]
            var r = (p ushr 16) and 0xFF
            var g = (p ushr 8) and 0xFF
            var b = p and 0xFF
            if (settings.colorMode == ColorMode.GRAYSCALE) {
                val luma = (r * 299 + g * 587 + b * 114 + 500) / 1000
                r = luma; g = luma; b = luma
            } else if (settings.colorMode == ColorMode.BLACK_WHITE) {
                val luma = (r * 299 + g * 587 + b * 114 + 500) / 1000
                val bw = if (luma < 128) 0 else 255
                r = bw; g = bw; b = bw
            }
            if (r and g and b != 0xFF) hasInk = true
            rowRgb[o++] = r.toByte()
            rowRgb[o++] = g.toByte()
            rowRgb[o++] = b.toByte()
        }
        return hasInk
    }

    private fun packRow(): Int {
        var n = 0
        var i = 0
        while (i < printableWidth) {
            val run = runLength(i, MAX_RUN)
            if (run >= 2) {
                packed[n++] = (257 - run).toByte()
                n = copyPixels(i, 1, n)
                i += run
            } else {
                val start = i
                i++
                while (i < printableWidth && i - start < MAX_LITERAL && runLength(i, 2) < 2) i++
                packed[n++] = (i - start - 1).toByte()
                n = copyPixels(start, i - start, n)
            }
        }
        return n
    }

    private fun runLength(start: Int, max: Int): Int {
        val a = start * 3
        var count = 1
        while (count < max && start + count < printableWidth) {
            val b = (start + count) * 3
            if (rowRgb[a] != rowRgb[b] || rowRgb[a + 1] != rowRgb[b + 1] ||
                rowRgb[a + 2] != rowRgb[b + 2]
            ) break
            count++
        }
        return count
    }

    private fun copyPixels(start: Int, count: Int, at: Int): Int {
        System.arraycopy(rowRgb, start * 3, packed, at, count * 3)
        return at + count * 3
    }

    private fun expect(expected: State) = check(state == expected) {
        "Expected $expected but was $state"
    }

    private fun header(group: Char, name: String, length: Int) {
        out.write(0x1B)
        out.write(group.code)
        for (shift in 0..24 step 8) out.write((length ushr shift) and 0xFF)
        out.write(name.toByteArray(Charsets.US_ASCII))
    }

    private fun command(group: Char, name: String, body: Payload.() -> Unit) {
        val payload = Payload().apply(body).bytes.toByteArray()
        header(group, name, payload.size)
        out.write(payload)
    }

    private class Payload {
        val bytes = ByteArrayOutputStream()
        fun u8(v: Int) = bytes.write(v and 0xFF)
        fun u16(v: Int) { u8(v ushr 8); u8(v) }
        fun u32(v: Int) { u16(v ushr 16); u16(v) }
    }

    companion object {
        const val DPI = 360
        private const val MAX_RUN = 129
        private const val MAX_LITERAL = 128

        private fun remote(name: String, vararg data: Int): ByteArray =
            name.toByteArray(Charsets.US_ASCII) +
                byteArrayOf(data.size.toByte(), (data.size ushr 8).toByte()) +
                data.map { it.toByte() }.toByteArray()

        private val RESET = byteArrayOf(0x1B, '@'.code.toByte())
        private val ENTER_REMOTE =
            "\u001B(R".toByteArray(Charsets.US_ASCII) + byteArrayOf(8, 0, 0) +
                "REMOTE1".toByteArray(Charsets.US_ASCII)
        private val EXIT_REMOTE = byteArrayOf(0x1B, 0, 0, 0)
        private val ENTER_ESCPR =
            "\u001B(R".toByteArray(Charsets.US_ASCII) + byteArrayOf(6, 0, 0) +
                "ESCPR".toByteArray(Charsets.US_ASCII)

        val JOB_PREFIX: ByteArray =
            byteArrayOf(0, 0, 0, 0x1B, 1) +
                "@EJL 1284.4\n@EJL     \n".toByteArray(Charsets.US_ASCII) +
                RESET + ENTER_REMOTE +
                remote("TI", 0, 0x07, 0x6C, 1, 1, 1, 1, 1) +
                remote("JS", 0, 0, 0, 0) +
                remote(
                    "JH", 0, 0, 0, 0, 0, 0,
                    *"ESCPRLib".map { it.code }.toIntArray()
                ) +
                remote("HD", 0, 3, 4) +
                remote("PP", 0, 1, 0xFF) +
                EXIT_REMOTE + ENTER_ESCPR

        val JOB_SUFFIX: ByteArray = RESET + ENTER_REMOTE + remote("JE", 0) + EXIT_REMOTE
    }
}
