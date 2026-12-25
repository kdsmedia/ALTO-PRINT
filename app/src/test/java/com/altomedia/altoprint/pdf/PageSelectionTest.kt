package com.altomedia.altoprint.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PageSelectionTest {

    @Test
    fun `all selects every page`() {
        assertEquals(listOf(0, 1, 2), PageSelection.parse("all", 3))
        assertEquals(listOf(0, 1, 2), PageSelection.parse(null, 3))
        assertEquals(listOf(0, 1, 2), PageSelection.parse("  ", 3))
    }

    @Test
    fun `single pages and ranges are sorted and deduplicated`() {
        assertEquals(listOf(0, 1, 2, 3), PageSelection.parse("3,1-2,2,4", 4))
    }

    @Test
    fun `open ended ranges clamp to document`() {
        assertEquals(listOf(2, 3, 4), PageSelection.parse("3-", 5))
        assertEquals(listOf(0, 1, 2, 3), PageSelection.parse("-4", 5))
    }

    @Test
    fun `range beyond last page is clamped`() {
        assertEquals(listOf(3, 4), PageSelection.parse("4-99", 5))
    }

    @Test
    fun `invalid page throws`() {
        assertThrows(IllegalArgumentException::class.java) { PageSelection.parse("0", 5) }
        assertThrows(IllegalArgumentException::class.java) { PageSelection.parse("9", 5) }
        assertThrows(IllegalArgumentException::class.java) { PageSelection.parse("4-2", 5) }
        assertThrows(IllegalArgumentException::class.java) { PageSelection.parse("abc", 5) }
    }

    @Test
    fun `empty document returns empty list`() {
        assertEquals(emptyList<Int>(), PageSelection.parse("all", 0))
    }

    @Test
    fun `describe converts to one based text`() {
        assertEquals("1,3,4", PageSelection.describe(listOf(0, 2, 3)))
        assertEquals("-", PageSelection.describe(emptyList()))
    }
}
