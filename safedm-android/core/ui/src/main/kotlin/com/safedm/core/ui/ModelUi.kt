package com.safedm.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.model.MessageSource
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.ThreatCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@get:StringRes
val MessageSource.labelRes: Int
    get() = when (this) {
        MessageSource.WHATSAPP -> R.string.source_whatsapp
        MessageSource.WHATSAPP_BUSINESS -> R.string.source_whatsapp_business
        MessageSource.SMS -> R.string.source_sms
        MessageSource.TELEGRAM -> R.string.source_telegram
        MessageSource.GMAIL -> R.string.source_gmail
        MessageSource.OTHER -> R.string.source_other
        MessageSource.MANUAL -> R.string.source_manual
    }

/** Initiale et teinte de l'avatar de source (W vert pâle, M/T ciel, G ambre). */
val MessageSource.initial: String
    get() = when (this) {
        MessageSource.WHATSAPP, MessageSource.WHATSAPP_BUSINESS -> "W"
        MessageSource.SMS -> "M"
        MessageSource.TELEGRAM -> "T"
        MessageSource.GMAIL -> "G"
        MessageSource.OTHER -> "A"
        MessageSource.MANUAL -> "S"
    }

val MessageSource.tone: Tone
    get() = when (this) {
        MessageSource.WHATSAPP, MessageSource.WHATSAPP_BUSINESS -> Tone.Safe
        MessageSource.GMAIL -> Tone.Caution
        else -> Tone.Brand
    }

@get:StringRes
val ThreatCategory.labelRes: Int
    get() = when (this) {
        ThreatCategory.MOBILE_MONEY -> R.string.category_mobile_money
        ThreatCategory.FAKE_CONTEST -> R.string.category_fake_contest
        ThreatCategory.JOB_OFFER -> R.string.category_job_offer
        ThreatCategory.INVESTMENT -> R.string.category_investment
        ThreatCategory.IMPERSONATION -> R.string.category_impersonation
        ThreatCategory.SHORT_LINK -> R.string.category_short_link
        ThreatCategory.PHISHING_LINK -> R.string.category_phishing_link
        ThreatCategory.RISKY_FILE -> R.string.category_risky_file
        ThreatCategory.UNKNOWN -> R.string.category_unknown
        ThreatCategory.NONE -> R.string.category_none
    }

/** Leçon du Guide qui apprend à reconnaître ce piège (identifiant de leçon), ou null. */
val ThreatCategory.lessonId: String?
    get() = when (this) {
        ThreatCategory.MOBILE_MONEY -> "mobile-money"
        ThreatCategory.FAKE_CONTEST -> "contest"
        ThreatCategory.IMPERSONATION -> "new-number"
        ThreatCategory.PHISHING_LINK, ThreatCategory.SHORT_LINK -> "fake-link"
        else -> null
    }

val ReasonKind.icon: ImageVector
    get() = when (this) {
        ReasonKind.SECRET_CODE, ReasonKind.MONEY_REQUEST -> SafeDmIcons.Money
        ReasonKind.LOOKALIKE_LINK, ReasonKind.SHORT_LINK -> SafeDmIcons.Link
        ReasonKind.URGENCY -> SafeDmIcons.Clock
        ReasonKind.PERSONAL_NUMBER -> SafeDmIcons.Phone
        ReasonKind.ALREADY_REPORTED -> SafeDmIcons.Community
        ReasonKind.CHECK_OK -> SafeDmIcons.Check
        ReasonKind.RISKY_FILE -> SafeDmIcons.File
    }

/** L'urgence est un signal d'alerte (ambre) ; les autres indices d'un verdict menaçant sont rouges. */
val ReasonKind.tone: Tone
    get() = when (this) {
        ReasonKind.URGENCY -> Tone.Caution
        ReasonKind.CHECK_OK -> Tone.Safe
        else -> Tone.Critical
    }

/** « il y a 12 min » sous une heure, sinon l'heure locale (« 14:02 »). */
@Composable
fun relativeTime(epochMillis: Long, now: Long = System.currentTimeMillis()): String {
    val minutes = ((now - epochMillis) / 60_000L).toInt()
    return when {
        minutes < 1 -> stringResource(R.string.time_just_now)
        minutes < 60 -> pluralStringResource(R.plurals.time_minutes_ago, minutes, minutes)
        // L'app est en français : heure sur 24 h quelle que soit la langue du téléphone.
        else -> SimpleDateFormat("HH:mm", Locale.FRANCE).format(Date(epochMillis))
    }
}

/** Nom de la source ; pour une autre application, son vrai nom (« Facebook »). */
@Composable
fun sourceName(source: MessageSource, label: String? = null): String =
    if (source == MessageSource.OTHER && label != null) label else stringResource(source.labelRes)

/** « WhatsApp · 14:02 » */
@Composable
fun sourceMeta(source: MessageSource, epochMillis: Long, label: String? = null): String =
    stringResource(R.string.meta_source_time, sourceName(source, label), relativeTime(epochMillis))
