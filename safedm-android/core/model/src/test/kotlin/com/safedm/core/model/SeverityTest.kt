package com.safedm.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeverityTest {
    @Test
    fun `uncertain is never a threat`() {
        assertFalse(Severity.UNCERTAIN.isThreat)
        assertFalse(Severity.SAFE.isThreat)
    }

    @Test
    fun `medium and above are threats`() {
        assertTrue(Severity.MEDIUM.isThreat)
        assertTrue(Severity.CRITICAL.isThreat)
    }
}
