package com.safedm.core.data.repository

import com.safedm.core.model.BulletinLevel
import com.safedm.core.network.dto.BulletinDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BulletinMappingTest {
    @Test
    fun `dates du serveur avec ou sans fuseau`() {
        val utc = 1_796_465_730_123L // 2026-12-05T10:15:30.123Z
        assertEquals(utc, parseIso("2026-12-05T10:15:30.123456Z"))
        assertEquals(utc, parseIso("2026-12-05T10:15:30.123+00:00"))
        assertEquals(utc, parseIso("2026-12-05T11:15:30.123+01:00"))
        assertEquals(utc - 123, parseIso("2026-12-05T10:15:30"))
        assertNull(parseIso("hier"))
        assertNull(parseIso("2026-13-45T10:15:30Z"))
    }

    @Test
    fun `niveau inconnu en info, lien non https ecarte, date illisible ecarte le bulletin`() {
        val dto = BulletinDto(1, "Titre", "Texte", "nouveau-niveau", sourceUrl = "http://exemple.tg", publishedAt = "2026-12-05T10:15:30Z")
        val model = dto.toModel()!!
        assertEquals(BulletinLevel.INFO, model.level)
        assertNull(model.sourceUrl)
        assertEquals(BulletinLevel.URGENT, dto.copy(level = "urgent").toModel()!!.level)
        assertNull(dto.copy(publishedAt = "n'importe quoi").toModel())
    }
}
