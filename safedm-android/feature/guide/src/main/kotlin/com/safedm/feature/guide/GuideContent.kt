package com.safedm.feature.guide

import com.safedm.core.model.ReasonKind

/**
 * Contenu pédagogique. Repris des maquettes ; le contenu complet (guideContent.js de l'app RN)
 * et les défis du jour viendront d'une source de données à l'étape 8.
 */
internal data class Sign(val kind: ReasonKind, val title: String, val text: String)

internal data class Lesson(
    val id: String,
    val title: String,
    val meta: String,
    val minutes: Int,
    val icon: LessonIcon,
    val intro: String = "",
    val example: String = "",
    val signs: List<Sign> = emptyList(),
)

internal enum class LessonIcon { MONEY, CONTEST, PERSON, LINK }

internal enum class Answer { SCAM, NORMAL, UNSURE }

internal data class Question(val prompt: String, val sender: String, val message: String, val answer: Answer, val explanation: String)

private const val N = ' '

internal object GuideContent {
    val lessons = listOf(
        Lesson(
            id = "mobile-money",
            title = "Les faux messages Mobile Money",
            meta = "4 min · code secret, faux transferts",
            minutes = 4,
            icon = LessonIcon.MONEY,
            intro = "Le piège le plus courant${N}: un faux message de votre opérateur vous demande votre code secret, ou vous annonce un transfert que vous n’avez jamais reçu.",
            example = "Vous avez reçu 50${N}000${N}FCFA par erreur. Merci de les renvoyer au 9• •• •• 41.",
            signs = listOf(
                Sign(ReasonKind.PERSONAL_NUMBER, "Un numéro personnel", "Un message officiel arrive en général sous le nom de l’opérateur."),
                Sign(ReasonKind.MONEY_REQUEST, "On vous demande d’agir sur votre argent", "Renvoyer, confirmer, donner un code."),
                Sign(ReasonKind.URGENCY, "Une urgence", "«${N}Avant ce soir${N}», «${N}sinon bloqué${N}»."),
            ),
        ),
        Lesson("contest", "Faux concours et cadeaux", "3 min · «${N}vous avez gagné${N}»", 3, LessonIcon.CONTEST),
        Lesson("new-number", "Le proche qui a «${N}changé de numéro${N}»", "3 min · usurpation", 3, LessonIcon.PERSON),
        Lesson("fake-link", "Reconnaître un faux lien", "5 min · adresses trompeuses", 5, LessonIcon.LINK),
    )

    val dailyChallenge = listOf(
        Question(
            "Ce SMS est-il une arnaque${N}?",
            "T-Money",
            "Vous avez reçu 25${N}000${N}FCFA. Nouveau solde${N}: 31${N}450${N}FCFA. Réf. 8F2K91.",
            Answer.NORMAL,
            "Il ne demande rien, ne contient aucun lien et donne une référence de transaction. Par prudence, vérifiez quand même votre solde dans l’application officielle.",
        ),
        Question(
            "Et celui-ci${N}?",
            "+228 9• •• •• 41",
            "Vous avez reçu 50${N}000${N}FCFA par erreur. Merci de les renvoyer au 9• •• •• 41.",
            Answer.SCAM,
            "Un numéro personnel vous demande de renvoyer de l’argent. Vérifiez votre solde dans l’application officielle${N}: le transfert n’existe pas.",
        ),
        Question(
            "Ce message WhatsApp est-il une arnaque${N}?",
            "Maman",
            "Bonjour, c’est moi, j’ai changé de numéro. Envoie-moi 10${N}000 vite, je t’explique après.",
            Answer.SCAM,
            "Nouveau numéro, demande d’argent, urgence${N}: appelez la personne sur son ancien numéro avant de faire quoi que ce soit.",
        ),
    )
}
