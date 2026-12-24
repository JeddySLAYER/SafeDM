package com.safedm.core.data.engine

import com.safedm.core.data.di.EngineModule
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.IncomingMessage
import com.safedm.core.domain.MonitoringActivity
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.engine.api.IntelSource
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ConversationAnalysisTest {
    private val saved = mutableListOf<Alert>()
    private val alerts = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(AlertRepository::class.java)) { _, method, args ->
        if (method.name == "save") saved += args[0] as Alert
        Unit
    } as AlertRepository
    private val activity = object : MonitoringActivityRepository {
        override val activity = flowOf(MonitoringActivity())
        override suspend fun recordChecked(atEpochMillis: Long) = Unit
    }
    private val analyzer = EngineIncomingAnalyzer(EngineModule.threatEngine(IntelSource.None), alerts, activity)

    private fun receive(text: String, vararg previous: String) = runBlocking {
        analyzer.analyze(IncomingMessage(MessageSource.WHATSAPP, "com.whatsapp", text, 0, "Inconnu", "WhatsApp", previous.toList()))
    }

    @Test fun `une arnaque en plusieurs messages est reconnue`() {
        val last = "Envoie-moi 20 000 F stp c'est urgent"
        assertTrue((receive(last)?.severity ?: Severity.SAFE) < Severity.MEDIUM)
        val alert = receive(last, "Bonjour maman", "C'est mon nouveau numéro")!!
        assertTrue(alert.severity >= Severity.MEDIUM)
        assertTrue("nouveau numéro" in alert.message)
    }

    @Test fun `une fois l'alerte donnée, la suite de la conversation ne la répète pas`() {
        val scam = "Service client Flooz : envoyez-moi votre code secret"
        assertTrue(receive(scam)!!.severity >= Severity.MEDIUM)
        assertEquals(null, receive("Vous êtes toujours là ?", scam)?.takeIf { it.severity >= Severity.MEDIUM })
    }

    @Test fun `une conversation ordinaire reste sûre`() {
        assertEquals(null, receive("On se retrouve à 18h devant le marché", "Salut ça va ?", "Tu as fini le travail ?"))
        assertEquals(Severity.SAFE, saved.last().severity)
    }
}
