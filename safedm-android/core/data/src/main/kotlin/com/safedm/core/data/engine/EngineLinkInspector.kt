package com.safedm.core.data.engine

import com.safedm.core.domain.LinkCheck
import com.safedm.core.domain.LinkInspector
import com.safedm.core.model.MessageSource
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.engine.api.AnalysisInput
import com.safedm.engine.api.SignalType
import com.safedm.engine.api.ThreatEngine
import com.safedm.engine.preprocessing.Preprocessor
import javax.inject.Inject

/** Analyse d'un lien seul par le moteur (LinkGuard hors ligne). */
internal class EngineLinkInspector @Inject constructor(private val engine: ThreatEngine) : LinkInspector {
    override fun inspect(url: String): LinkCheck {
        val found = Preprocessor.findUrls(url).firstOrNull()
        val host = found?.host ?: url.substringAfter("://").substringBefore('/').lowercase()
        val a = engine.analyze(AnalysisInput(url, MessageSource.MANUAL))
        val linkSignals = a.signals.filter { it.type in LinkTypes && it.weight > 0 }
        // Un indice net, ou plusieurs petits (hébergement gratuit + « connexion »), suffisent pour prévenir avant d'ouvrir.
        val dangerous = a.severity >= Severity.MEDIUM || linkSignals.any { it.weight >= 20 } || linkSignals.sumOf { it.weight } >= 30
        return LinkCheck(
            host = host,
            deceptivePart = a.urlEmphasis?.takeIf { it in host } ?: found?.registrableDomain?.takeIf { dangerous },
            path = found?.path.orEmpty().ifEmpty { "/" },
            shortened = linkSignals.any { it.type == SignalType.SHORT_LINK },
            dangerous = dangerous,
            summary = if (dangerous) a.summary else "SafeDM n’a repéré aucun piège dans cette adresse. Restez prudent sur la page qui s’ouvre.",
            reasons = if (dangerous) a.reasons.filter { it.kind != ReasonKind.CHECK_OK } else a.reasons,
        )
    }

    private companion object {
        val LinkTypes = setOf(
            SignalType.SHORT_LINK, SignalType.LOOKALIKE_DOMAIN, SignalType.BRAND_IN_LINK, SignalType.IP_LINK,
            SignalType.PUNYCODE, SignalType.SUSPICIOUS_TLD, SignalType.APK_LINK, SignalType.KNOWN_BAD_LINK,
            SignalType.DECEPTIVE_URL, SignalType.CREDENTIAL_BAIT,
        )
    }
}
