package com.safedm.monitoring

import android.app.Notification
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NotificationReaderTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val me = Person.Builder().setName("Moi").build()
    private val stranger = Person.Builder().setName("+228 90 00 00 00").build()

    private fun builder() = NotificationCompat.Builder(context, "x").setSmallIcon(android.R.drawable.ic_dialog_info)

    @Test
    fun `conversation WhatsApp, dernier message et expéditeur`() {
        val n = builder()
            .setStyle(
                NotificationCompat.MessagingStyle(me)
                    .addMessage("Bonjour", 1, stranger)
                    .addMessage("Envoyez 5 000 F de frais pour recevoir votre gain", 2, stranger),
            )
            .build()
        val raw = NotificationReader.read("com.whatsapp", 2, false, n)
        assertEquals("Envoyez 5 000 F de frais pour recevoir votre gain", raw.text)
        assertEquals("+228 90 00 00 00", raw.sender)
        assertFalse(raw.fromSelf)
    }

    @Test
    fun `groupe, le nom du groupe et l'auteur`() {
        val n = builder()
            .setStyle(NotificationCompat.MessagingStyle(me).setConversationTitle("Famille").setGroupConversation(true).addMessage("Cliquez ici", 1, stranger))
            .build()
        assertEquals("Famille : +228 90 00 00 00", NotificationReader.read("com.whatsapp", 1, false, n).sender)
    }

    @Test
    fun `réponse envoyée depuis la notification, reconnue comme la sienne`() {
        val n = builder().setStyle(NotificationCompat.MessagingStyle(me).addMessage("D'accord", 1, me)).build()
        assertTrue(NotificationReader.read("com.whatsapp", 1, false, n).fromSelf)
    }

    @Test
    fun `SMS simple, titre et texte long`() {
        val n = builder()
            .setContentTitle("MoovMoney")
            .setContentText("Votre compte sera…")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Votre compte sera bloqué, composez *155*4# avant ce soir"))
            .build()
        val raw = NotificationReader.read("com.google.android.apps.messaging", 1, false, n)
        assertEquals("MoovMoney", raw.sender)
        assertEquals("Votre compte sera bloqué, composez *155*4# avant ce soir", raw.text)
    }

    @Test
    fun `résumé de groupe repéré`() {
        val n = builder().setGroup("g").setGroupSummary(true).setContentText("3 nouveaux messages").build()
        assertTrue(NotificationReader.read("com.whatsapp", 1, false, n).groupSummary)
        assertEquals(Notification.FLAG_GROUP_SUMMARY, n.flags and Notification.FLAG_GROUP_SUMMARY)
    }
}
