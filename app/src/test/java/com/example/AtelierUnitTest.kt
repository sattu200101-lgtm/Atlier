package com.example

import com.example.util.FormatUtils
import com.example.util.SearchMatcher
import com.example.util.SecurityUtils
import org.junit.Assert.*
import org.junit.Test

class AtelierUnitTest {
    @Test
    fun `password hashing verifies valid password and rejects invalid`() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword("AtelierSecret99!", salt)
        assertTrue(SecurityUtils.verifyPassword("AtelierSecret99!", salt, hash))
        assertFalse(SecurityUtils.verifyPassword("WrongPass!", salt, hash))
    }

    @Test
    fun `typo tolerant search matches misspelled product names and SKUs`() {
        val score1 = SearchMatcher.scoreMatch("headfones", "BeoSound Studio ANC Headphones", "Nordic Acoustics", "ATL-AUD-001")
        assertTrue("Expected positive typo-tolerant match score", score1 > 0)

        val scoreSku = SearchMatcher.scoreMatch("ATL-AUD-001", "BeoSound Studio ANC Headphones", "Nordic Acoustics", "ATL-AUD-001")
        assertTrue("Expected positive SKU match score", scoreSku > 0)

        val noMatch = SearchMatcher.scoreMatch("refrigerator", "BeoSound Studio ANC Headphones", "Nordic Acoustics", "ATL-AUD-001")
        assertEquals(-1, noMatch)
    }

    @Test
    fun `discount percent and price formatting are accurate`() {
        assertEquals(20, FormatUtils.discountPercent(8000, 10000))
        assertEquals(0, FormatUtils.discountPercent(10000, 10000))
        assertEquals("$349.00", FormatUtils.formatPrice(34900))
    }

    @Test
    fun `validation and tokenized payment reference generation work`() {
        assertTrue(SecurityUtils.isValidEmail("elena@atelier.store"))
        assertFalse(SecurityUtils.isValidEmail("bad-email"))
        assertTrue(SecurityUtils.isValidPhone("+1 (415) 890-3321"))
        assertFalse(SecurityUtils.isValidPhone("123"))

        val ref = SecurityUtils.generateTokenizedPaymentRef("StripeDemo")
        assertTrue(ref.startsWith("tok_stripedemo_"))
    }
}
