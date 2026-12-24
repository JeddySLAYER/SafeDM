package com.safedm.update

import com.safedm.core.domain.QuizChoice
import com.safedm.core.domain.QuizQuestion
import com.safedm.core.domain.QuizRepository
import com.safedm.core.model.ThreatCategory
import javax.inject.Inject

/**
 * Questions du Défi : celles du paquet signé (arnaques du moment) d'abord, puis les questions
 * embarquées. À identifiant égal, la version du paquet remplace l'embarquée (correction possible
 * sans nouvelle version de l'app).
 */
internal class PackQuizRepository @Inject constructor(private val intel: IntelRepository) : QuizRepository {
    override fun questions(): List<QuizQuestion> {
        intel.current()
        return (intel.quiz + BuiltinQuiz.questions).distinctBy { it.id }
    }
}

private const val N = ' '

/** Fonctionne hors ligne, dès l'installation, avant toute mise à jour. */
internal object BuiltinQuiz {
    private val ScamOrNot = listOf("C’est une arnaque", "C’est normal")

    private fun scamOrNot(scam: Boolean) = listOf(QuizChoice(ScamOrNot[0], scam), QuizChoice(ScamOrNot[1], !scam))

    val questions = listOf(
        QuizQuestion(
            id = "b-receipt",
            category = ThreatCategory.MOBILE_MONEY,
            prompt = "Ce SMS est-il une arnaque${N}?",
            sender = "T-Money",
            message = "Vous avez reçu 25${N}000${N}FCFA. Nouveau solde${N}: 31${N}450${N}FCFA. Réf. 8F2K91.",
            choices = scamOrNot(scam = false),
            explanation = "Il ne demande rien, ne contient aucun lien et donne une référence de transaction. Par prudence, vérifiez quand même votre solde dans l’application officielle.",
        ),
        QuizQuestion(
            id = "b-wrong-transfer",
            category = ThreatCategory.MOBILE_MONEY,
            prompt = "Et celui-ci${N}?",
            sender = "+228 9• •• •• 41",
            message = "Vous avez reçu 50${N}000${N}FCFA par erreur. Merci de les renvoyer au 9• •• •• 41.",
            choices = scamOrNot(scam = true),
            explanation = "Un numéro personnel vous demande de renvoyer de l’argent. Vérifiez votre solde dans l’application officielle${N}: le transfert n’existe pas.",
        ),
        QuizQuestion(
            id = "b-new-number",
            category = ThreatCategory.IMPERSONATION,
            prompt = "Ce message WhatsApp est-il une arnaque${N}?",
            sender = "Maman",
            message = "Bonjour, c’est moi, j’ai changé de numéro. Envoie-moi 10${N}000 vite, je t’explique après.",
            choices = scamOrNot(scam = true),
            explanation = "Nouveau numéro, demande d’argent, urgence${N}: appelez la personne sur son ancien numéro avant de faire quoi que ce soit.",
        ),
        QuizQuestion(
            id = "b-whatsapp-code",
            category = null,
            prompt = "Ce SMS est-il une arnaque${N}?",
            sender = "WhatsApp",
            message = "Votre code WhatsApp${N}: 482-913. Ne le partagez avec personne.",
            choices = scamOrNot(scam = false),
            explanation = "C’est le vrai SMS de WhatsApp. Il devient une arnaque seulement si quelqu’un vous demande ensuite ce code${N}: ne le donnez jamais.",
        ),
        QuizQuestion(
            id = "otp-agent",
            category = ThreatCategory.MOBILE_MONEY,
            prompt = "Un «${N}agent Flooz${N}» vous appelle et demande le code reçu par SMS pour «${N}annuler une erreur${N}». Que faites-vous${N}?",
            choices = listOf(
                QuizChoice("Je donne le code, c’est un agent", false),
                QuizChoice("Je raccroche${N}: aucun agent ne demande ce code", true),
                QuizChoice("Je donne seulement les premiers chiffres", false),
            ),
            explanation = "Le code reçu par SMS valide une opération sur VOTRE compte. Le donner, c’est autoriser l’escroc à le vider.",
        ),
        QuizQuestion(
            id = "fake-contest",
            category = ThreatCategory.FAKE_CONTEST,
            prompt = "Ce message est-il une arnaque${N}?",
            sender = "+228 7• •• •• 08",
            message = "Félicitations${N}! Vous avez gagné 500${N}000${N}F au tirage Togocom. Payez 5${N}000${N}F de frais de dossier pour recevoir votre gain.",
            choices = scamOrNot(scam = true),
            explanation = "Un vrai gain ne se paie jamais. Les «${N}frais de dossier${N}» sont le cœur de l’arnaque${N}: le gain n’existe pas.",
        ),
        QuizQuestion(
            id = "lookalike-link",
            category = ThreatCategory.PHISHING_LINK,
            prompt = "Lequel de ces liens appartient vraiment à Moov Africa${N}?",
            choices = listOf(
                QuizChoice("moov-africa.tg", true),
                QuizChoice("moov-africa-tg.com", false),
                QuizChoice("flooz-moov.verif.com", false),
            ),
            explanation = "Ce qui compte, c’est la fin de l’adresse, juste avant le premier «${N}/${N}». Le début peut contenir n’importe quel nom.",
        ),
        QuizQuestion(
            id = "ussd",
            category = ThreatCategory.MOBILE_MONEY,
            prompt = "On vous demande de taper *155*1*1*91234567*50000# «${N}pour recevoir un bonus${N}». Ce code…",
            choices = listOf(QuizChoice("Active le bonus", false), QuizChoice("Envoie 50${N}000${N}F au 91${N}23${N}45${N}67", true)),
            explanation = "Un code qui contient un numéro et un montant est un transfert. Ne composez jamais un code reçu par message.",
        ),
    )
}
