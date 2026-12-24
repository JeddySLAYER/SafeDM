package com.safedm.core.designsystem

import com.safedm.core.designsystem.component.breakableUrl
import com.safedm.core.designsystem.component.rangesOf
import org.junit.Assert.assertEquals
import org.junit.Test

class TextHelpersTest {
    @Test
    fun `url breaks only after separators`() {
        val out = breakableUrl("a.b/cd")
        assertEquals("a.​b/​cd", out)
        assertEquals("a.b/cd", out.replace("​", ""))
    }

    @Test
    fun `ranges found by phrase, every occurrence`() {
        val text = "code secret puis code secret"
        assertEquals(listOf(0 until 11, 17 until 28), rangesOf(text, listOf("code secret")))
        assertEquals(emptyList<IntRange>(), rangesOf(text, listOf("absent", "")))
    }
}
