package com.venomai.admin

import com.venomai.admin.security.LicenseKeyGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseKeyGeneratorTest {
    @Test
    fun generatesCollisionFreeFormattedBatch() {
        val existing = setOf("VNM-AAAA-BBBB-CCCC")
        val batch = LicenseKeyGenerator.generateBatch(50, existing)
        assertEquals(50, batch.size)
        assertEquals(50, batch.toSet().size)
        val regex = Regex("^VNM-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}$")
        assertTrue(batch.all { regex.matches(it) && it !in existing })
    }

    @Test
    fun lifetimeReturnsZeroExpiryAndTimedAddsDays() {
        val now = 1_700_000_000_000L
        assertEquals(0L, LicenseKeyGenerator.computeExpiryMs(0, now))
        assertEquals(now + 30L * 86_400_000L, LicenseKeyGenerator.computeExpiryMs(30, now))
    }
}
