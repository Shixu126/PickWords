package com.shixu.pickwords.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZhongkaoMeaningFixesTest {
    @Test
    fun allFixesAreUniqueAndNonEmpty() {
        assertEquals(56, ZhongkaoMeaningFixes.entries.size)
        assertEquals(
            ZhongkaoMeaningFixes.entries.size,
            ZhongkaoMeaningFixes.entries.map { it.first }.toSet().size
        )
        assertTrue(ZhongkaoMeaningFixes.entries.all { it.second.isNotBlank() })
        assertFalse(ZhongkaoMeaningFixes.entries.any { it.second == "无" })
    }
}
