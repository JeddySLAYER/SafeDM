package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.engine.api.IntelSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineLinkInspectorTest {
    private val inspector = EngineLinkInspector(EngineModule.threatEngine(IntelSource.None))

    @Test fun `lien qui imite Flooz`() {
        val c = inspector.inspect("https://flooz-secure.verif-tg.com/login")
        assertTrue(c.dangerous)
        assertEquals("flooz-secure.verif-tg.com", c.host)
        assertEquals("verif-tg.com", c.deceptivePart)
        assertEquals("/login", c.path)
        assertTrue(c.reasons.any { "Flooz" in it.title })
    }

    @Test fun `lien raccourci`() {
        val c = inspector.inspect("bit.ly/3xMoov")
        assertTrue(c.dangerous)
        assertTrue(c.shortened)
    }

    @Test fun `lien officiel sans piège`() {
        val c = inspector.inspect("https://www.youtube.com/watch?v=abc")
        assertFalse(c.dangerous)
        assertTrue(c.reasons.isNotEmpty())
    }
}
