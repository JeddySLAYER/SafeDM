package com.safedm.feature.guide

import com.safedm.core.model.ReasonKind

/**
 * Leçons embarquées. Les questions du Défi viennent de QuizRepository (embarquées + paquet signé).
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
        Lesson(
            id = "contest",
            title = "Faux concours et cadeaux",
            meta = "3 min · «${N}vous avez gagné${N}»",
            minutes = 3,
            icon = LessonIcon.CONTEST,
            intro = "On vous annonce un gain à un tirage auquel vous n’avez jamais participé. Pour le «${N}débloquer${N}», il faut payer des frais, donner un code ou ouvrir un lien.",
            example = "Félicitations${N}! Votre numéro a gagné 500${N}000${N}F au grand tirage. Envoyez 5${N}000${N}F de frais de dossier pour recevoir votre lot avant ce soir.",
            signs = listOf(
                Sign(ReasonKind.MONEY_REQUEST, "Payer pour recevoir", "Un vrai gain ne coûte jamais rien. Les frais sont l’arnaque."),
                Sign(ReasonKind.URGENCY, "Un délai très court", "«${N}Avant ce soir${N}» : pour que vous ne preniez pas le temps de vérifier."),
                Sign(ReasonKind.SHORT_LINK, "Un lien pour «${N}réclamer${N}»", "Il mène vers une page qui demande vos codes ou votre argent."),
            ),
        ),
        Lesson(
            id = "new-number",
            title = "Le proche qui a «${N}changé de numéro${N}»",
            meta = "3 min · usurpation",
            minutes = 3,
            icon = LessonIcon.PERSON,
            intro = "Un message se présente comme un parent, un ami ou un collègue, depuis un nouveau numéro. Très vite, il demande de l’argent, toujours pour une urgence.",
            example = "Tonton c’est moi, mon téléphone est gâté, c’est mon nouveau numéro. Envoie-moi 20${N}000 par Flooz, je te rembourse demain.",
            signs = listOf(
                Sign(ReasonKind.PERSONAL_NUMBER, "Un numéro inconnu", "La photo et le nom se copient facilement. Le numéro, lui, est nouveau."),
                Sign(ReasonKind.MONEY_REQUEST, "De l’argent, vite", "Un transfert ou un code, «${N}je t’explique après${N}»."),
                Sign(ReasonKind.CHECK_OK, "Le bon réflexe", "Appelez la personne sur son ancien numéro, ou posez une question que seul le vrai proche connaît."),
            ),
        ),
        Lesson(
            id = "fake-link",
            title = "Reconnaître un faux lien",
            meta = "5 min · adresses trompeuses",
            minutes = 5,
            icon = LessonIcon.LINK,
            intro = "Un lien peut afficher le nom d’une marque sans lui appartenir. Ce qui compte, c’est la fin de l’adresse, juste avant le premier «${N}/${N}».",
            example = "Votre compte Flooz sera suspendu. Confirmez vos informations ici${N}: flooz-secure.verif-tg.com/login",
            signs = listOf(
                Sign(ReasonKind.LOOKALIKE_LINK, "La marque au début, un autre site à la fin", "Dans «${N}flooz-secure.verif-tg.com${N}», le vrai site est «${N}verif-tg.com${N}»."),
                Sign(ReasonKind.SHORT_LINK, "Un lien raccourci", "bit.ly, tinyurl… cachent la vraie destination."),
                Sign(ReasonKind.SECRET_CODE, "Une page qui demande vos codes", "Aucun service ne vous demande votre code secret sur une page web."),
                Sign(ReasonKind.CHECK_OK, "Le bon réflexe", "Ouvrez l’application officielle vous-même, sans passer par le lien. Ou collez le lien dans SafeDM."),
            ),
        ),
    )

    /** Après une arnaque : quoi faire, dans l'ordre. Ouverte depuis « J'ai été arnaqué·e ». */
    val scammed = Lesson(
        id = "scammed",
        title = "Vous avez été arnaqué·e",
        meta = "2 min · les bons gestes, tout de suite",
        minutes = 2,
        icon = LessonIcon.PERSON,
        intro = "Ce n’est pas votre faute : ces arnaques sont faites par des professionnels. Agissez vite, chaque minute compte pour bloquer l’argent.",
        signs = listOf(
            Sign(ReasonKind.PERSONAL_NUMBER, "1. Appelez votre opérateur ou votre banque", "Avec le numéro officiel (au dos de la carte, dans l’application), jamais celui du message. Demandez à bloquer la transaction et votre compte."),
            Sign(ReasonKind.SECRET_CODE, "2. Changez vos codes", "Code secret Mobile Money, mot de passe, code WhatsApp (vérification en deux étapes)."),
            Sign(ReasonKind.URGENCY, "3. Gardez les preuves", "Captures du message, numéro, références de transaction. Ne supprimez rien."),
            Sign(ReasonKind.ALREADY_REPORTED, "4. Portez plainte et signalez", "Au commissariat le plus proche, puis dans SafeDM : votre signalement protège les autres."),
        ),
    )

    fun lesson(id: String): Lesson? = if (id == scammed.id) scammed else lessons.firstOrNull { it.id == id }
}
