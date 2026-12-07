package com.bestuzheff.foodcounter.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BarcodeUtilsTest {

    @Test
    fun `normalizes EAN-13`() {
        assertEquals("5901234123457", BarcodeUtils.normalize("5901234123457"))
    }

    @Test
    fun `normalizes UPC-A to EAN-13 with leading zero`() {
        assertEquals("0036000291452", BarcodeUtils.normalize("036000291452"))
    }

    @Test
    fun `rejects too short and too long codes`() {
        assertNull(BarcodeUtils.normalize("1234567"))
        assertNull(BarcodeUtils.normalize("123456789012345"))
    }

    @Test
    fun `validates EAN-13 checksum`() {
        assertTrue(BarcodeUtils.hasValidChecksum("5901234123457"))
        assertFalse(BarcodeUtils.hasValidChecksum("5901234123458"))
    }

    @Test
    fun `validates EAN-8 checksum`() {
        assertTrue(BarcodeUtils.hasValidChecksum("96385074"))
        assertFalse(BarcodeUtils.hasValidChecksum("96385075"))
    }

    @Test
    fun `unknown length is not rejected by checksum`() {
        assertTrue(BarcodeUtils.hasValidChecksum("12345678901234"))
    }
}
