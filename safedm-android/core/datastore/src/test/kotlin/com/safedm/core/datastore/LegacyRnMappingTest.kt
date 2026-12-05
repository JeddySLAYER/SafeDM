package com.safedm.core.datastore

import com.safedm.core.model.MessageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyRnMappingTest {
    @Test fun `aucune donnée RN`() = assertNull(LegacyRnMapping.map(emptyMap()))

    @Test fun `reprend les réglages et les applications`() {
        val p = LegacyRnMapping.map(
            mapOf(
                "safedm_intro_v3" to "1",
                "safedm_cloud_consent" to "true",
                "safedm_hide_sensitive_preview" to "true",
                "safedm_monitored_packages" to """["com.whatsapp","com.google.android.apps.messaging","com.microsoft.office.outlook"]""",
                "safedm_monitoring_configured" to "1",
            ),
        )!!
        assertTrue(p.onboardingDone)
        assertTrue(p.onlineCheck)
        assertTrue(p.hideAlertText)
        assertEquals(setOf(MessageSource.WHATSAPP, MessageSource.SMS, MessageSource.TELEGRAM), p.monitoredSources)
        // Outlook n'est pas une source recommandée : il passe dans « Autres applications ».
        assertEquals(setOf("com.microsoft.office.outlook"), p.otherApps)
    }

    @Test fun `aucune application choisie reste aucune`() {
        val p = LegacyRnMapping.map(mapOf("safedm_monitored_packages" to "[]", "safedm_monitoring_configured" to "1"))!!
        assertEquals(emptySet<MessageSource>(), p.monitoredSources)
    }

    @Test fun `jamais configuré garde les valeurs par défaut`() {
        assertNull(LegacyRnMapping.map(mapOf("safedm_setup_v2" to "1"))!!.monitoredSources)
    }
}
