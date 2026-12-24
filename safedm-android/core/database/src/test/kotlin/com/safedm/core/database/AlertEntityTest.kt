package com.safedm.core.database

import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertEntityTest {
    private val alert = Alert("1", MessageSource.SMS, Severity.HIGH, ThreatCategory.JOB_OFFER, 0, "p", "m", "d", "s", highlights = listOf("bon 😂"))

    @Test fun `aller et retour`() = assertEquals(alert, alert.toEntity().toModel())

    @Test fun `un caractère coupé en deux n'est pas enregistré`() =
        assertEquals(listOf("bon "), alert.copy(highlights = listOf("bon \uD83D")).toEntity().toModel().highlights)

    @Test fun `une ligne abîmée reste lisible au lieu de faire planter l'app`() {
        val broken = alert.toEntity().copy(highlights = "[\"bon]", reasons = "{", facts = "")
        assertEquals(alert.copy(highlights = emptyList()), broken.toModel())
    }
}
