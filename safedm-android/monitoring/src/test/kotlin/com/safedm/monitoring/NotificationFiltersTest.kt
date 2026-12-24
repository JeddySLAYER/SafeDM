package com.safedm.monitoring

import com.safedm.core.model.MessageSource
import com.safedm.monitoring.filter.NotificationGate
import com.safedm.monitoring.filter.RawNotification
import com.safedm.monitoring.filter.RecentMessages
import com.safedm.monitoring.filter.SourceResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFiltersTest {
    private fun raw(text: String?, pkg: String = "com.whatsapp", ongoing: Boolean = false, summary: Boolean = false, self: Boolean = false) =
        RawNotification(pkg, 0, ongoing, summary, "Inconnu", text, self)

    @Test
    fun `un vrai message passe`() {
        assertTrue(NotificationGate.accept(raw("Vous avez gagné 500 000 F, envoyez 5 000 F de frais"), "com.safedmmobile"))
    }

    @Test
    fun `résumés, appels, contenus masqués, réponses et messages trop courts sont ignorés`() {
        listOf(
            "5593 messages from 79 chats",
            "12 nouveaux messages",
            "3 messages de 2 discussions",
            "Checking for new messages",
            "Appel vocal entrant",
            "Missed call",
            "Contenu sensible masqué",
            "Sensitive notification content hidden",
            "Ok 👍",
            "",
        ).forEach { assertFalse(it, NotificationGate.accept(raw(it), "com.safedmmobile")) }
        val long = "Bonjour, voici le lien de la réunion de demain"
        assertFalse(NotificationGate.accept(raw(long, ongoing = true), "x"))
        assertFalse(NotificationGate.accept(raw(long, summary = true), "x"))
        assertFalse(NotificationGate.accept(raw(long, self = true), "x"))
        assertFalse(NotificationGate.accept(raw(long, pkg = "com.safedmmobile"), "com.safedmmobile"))
    }

    @Test
    fun `un même message republié n'est analysé qu'une fois dans la fenêtre`() {
        val recent = RecentMessages(windowMillis = 1000)
        assertTrue(recent.firstTime("com.whatsapp", "Ami", "Salut", 0))
        assertFalse(recent.firstTime("com.whatsapp", "Ami", "Salut", 500))
        assertTrue(recent.firstTime("com.whatsapp", "Autre", "Salut", 600))
        assertTrue(recent.firstTime("com.whatsapp", "Ami", "Salut", 5000))
    }

    @Test
    fun `le même texte envoyé deux fois est vérifié deux fois, pas une notification republiée`() {
        val recent = RecentMessages()
        assertTrue(recent.firstTime("com.whatsapp", "Ami", "Salut", 0, messageTime = 1))
        assertFalse(recent.firstTime("com.whatsapp", "Ami", "Salut", 60_000, messageTime = 1))
        assertTrue(recent.firstTime("com.whatsapp", "Ami", "Salut", 120_000, messageTime = 119_000))
        assertFalse("republiée avec une autre heure", recent.firstTime("com.whatsapp", "Ami", "Salut", 121_000, messageTime = 121_000))
    }

    @Test
    fun `une arnaque qui commence par Appel n'est pas prise pour un appel`() {
        assertTrue(NotificationGate.accept(raw("Appel à tous, gagnez 50 000 F par jour"), "x"))
        assertTrue(NotificationGate.accept(raw("Call 90000000 now to claim your prize"), "x"))
        assertFalse(NotificationGate.accept(raw("Missed voice call"), "x"))
    }

    @Test
    fun `seules les sources choisies sont surveillées`() {
        val sms = setOf("com.google.android.apps.messaging")
        val monitored = setOf(MessageSource.WHATSAPP, MessageSource.SMS)
        assertEquals(MessageSource.WHATSAPP, SourceResolver.resolve("com.whatsapp", monitored, emptySet(), sms))
        assertEquals(MessageSource.SMS, SourceResolver.resolve("com.google.android.apps.messaging", monitored, emptySet(), sms))
        assertNull(SourceResolver.resolve("org.telegram.messenger", monitored, emptySet(), sms))
        assertNull(SourceResolver.resolve("com.google.android.apps.messaging", setOf(MessageSource.WHATSAPP), emptySet(), sms))
        assertEquals(MessageSource.OTHER, SourceResolver.resolve("com.facebook.orca", monitored, setOf("com.facebook.orca"), sms))
    }
}
