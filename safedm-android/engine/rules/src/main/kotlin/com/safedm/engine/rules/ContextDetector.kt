package com.safedm.engine.rules

import com.safedm.engine.api.Detector
import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.Signal
import com.safedm.engine.api.SignalType
import com.safedm.engine.api.spans
import com.safedm.engine.api.words

/**
 * Indices de contexte, en français courant (et un peu d'anglais), tels qu'ils apparaissent dans
 * les arnaques reçues au Togo et en Afrique de l'Ouest. Les mots sont cherchés sur le texte replié
 * (sans accents ni majuscules) ; les positions rendues sont celles du message d'origine.
 */
class ContextDetector(private val intel: IntelSource = IntelSource.None) : Detector {
    override fun detect(input: PreparedInput): List<Signal> {
        val t = input.text
        val f = t.folded
        val out = mutableListOf<Signal>()
        fun add(type: SignalType, weight: Int, regex: Regex) {
            val spans = t.spans(regex)
            if (spans.isNotEmpty()) out += Signal(type, weight, spans)
        }

        // Code secret demandé, ou au contraire code donné avec la consigne de le garder.
        val legit = t.spans(LegitOtp)
        val codeRequest = nearPairs(f, CodeNoun, RequestVerb, maxGap = 60).map { t.originalSpan(it) }
        when {
            codeRequest.isNotEmpty() && legit.isEmpty() -> out += Signal(SignalType.SECRET_CODE_REQUEST, 45, codeRequest)
            legit.isNotEmpty() -> out += Signal(SignalType.LEGIT_OTP, -30, legit)
        }

        // Un code de menu (« *909# ») est normal ; un code qui contient un numéro et un montant
        // (« *155*1*1*90000000*50000# ») envoie de l'argent : c'est lui qui est dangereux.
        val transfers = Ussd.findAll(t.original).filter { m -> m.value.split('*', '#').count { it.isNotEmpty() } >= 3 && Regex("""\d{8,}""").containsMatchIn(m.value) }
            .map { it.range }.toList()
        if (transfers.isNotEmpty()) {
            val instructed = DialVerb.containsMatchIn(f)
            out += Signal(SignalType.USSD_TRANSFER, if (instructed) 60 else 35, transfers)
        }

        val mobileMoney = t.spans(MobileMoney)
        if (mobileMoney.isNotEmpty()) out += Signal(SignalType.MOBILE_MONEY_CONTEXT, 5, mobileMoney)

        val money = t.spans(MoneyVerb)
        if (money.isNotEmpty()) {
            val withAmount = Amount.containsMatchIn(f) || mobileMoney.isNotEmpty()
            out += Signal(SignalType.MONEY_REQUEST, if (withAmount) 25 else 10, money)
        }
        add(SignalType.ADVANCE_FEE, 30, AdvanceFee)
        nearPairs(f, AccountNoun, ThreatWord, maxGap = 50).takeIf { it.isNotEmpty() }?.let { pairs ->
            out += Signal(SignalType.ACCOUNT_THREAT, 25, pairs.map { t.originalSpan(it) })
        }
        add(SignalType.CREDENTIALS, 25, Credentials)
        add(SignalType.PRIZE, 30, Prize)
        add(SignalType.JOB_OFFER, 20, Job)
        add(SignalType.INVESTMENT, 30, Investment)
        add(SignalType.NEW_NUMBER, 25, NewNumber)
        add(SignalType.FAMILY_EMERGENCY, 20, FamilyEmergency)
        add(SignalType.AUTHORITY_CLAIM, 10, Authority)

        val urgency = t.spans(Urgency)
        if (urgency.isNotEmpty()) out += Signal(SignalType.URGENCY, minOf(12 + 4 * (urgency.size - 1), 20), urgency)

        if (t.obfuscated) out += Signal(SignalType.OBFUSCATION, 15)

        // Règles ajoutées par le paquet de détection : un indice de plus, même famille, poids borné.
        intel.current().phrases.forEach { rule ->
            val spans = t.spans(rule.pattern)
            if (spans.isNotEmpty()) out += Signal(rule.type, rule.weight, spans)
        }
        return out
    }

    /**
     * Paires « A près de B » (dans un sens ou dans l'autre), renvoyées comme un seul passage
     * qui couvre les deux : « Confirmez votre code secret ».
     */
    private fun nearPairs(text: String, a: Regex, b: Regex, maxGap: Int): List<IntRange> {
        val bs = b.findAll(text).map { it.range }.toList()
        if (bs.isEmpty()) return emptyList()
        return a.findAll(text).mapNotNull { m ->
            val ra = m.range
            bs.filter { rb -> gap(ra, rb) <= maxGap && !sentenceBreak(text, ra, rb) }
                .minByOrNull { gap(ra, it) }
                ?.let { rb -> minOf(ra.first, rb.first)..maxOf(ra.last, rb.last) }
        }.distinct().toList()
    }

    private fun gap(x: IntRange, y: IntRange) = maxOf(0, maxOf(x.first, y.first) - minOf(x.last, y.last))

    /** Deux mots séparés par une fin de phrase ne vont pas ensemble. */
    private fun sentenceBreak(text: String, x: IntRange, y: IntRange): Boolean {
        val from = minOf(x.last, y.last) + 1
        val to = maxOf(x.first, y.first)
        return from < to && text.substring(from, to).any { it == '.' || it == '!' || it == '?' || it == '\n' }
    }

    private companion object {
        val CodeNoun = words(
            "code secret", "code pin", "pin", "code confidentiel", "otp", "mot de passe", "password",
            "code (de |d')?(confirmation|validation|verification|securite|retrait|transfert|activation)",
            "code (que vous avez|que tu as|qui vous a ete|recu)", "code (a|de) \\d chiffres", "les \\d chiffres",
            "code (envoye|recu) par sms", "code whatsapp", "code a 6 chiffres",
            "code(?! (promo|postal|de reduction|reduction|qr|source|vestimentaire|de la route|du travail))",
        )
        /**
         * Formes qui *demandent* (impératif, « veuillez », « me l'envoyer ») : « nous vous avons envoyé
         * un code » n'est pas une demande, « envoyez-moi le code » en est une.
         */
        val RequestVerb = words(
            "envoyez", "envoie", "envoies", "renvoyez", "renvoie", "transmettez", "transmets", "donnez", "donne", "redonnez",
            "communiquez", "confirmez", "confirme", "saisissez", "saisis", "tapez", "tape", "entrez", "entre", "partagez",
            "partage", "ecrivez", "ecris", "dictez", "dicte", "indiquez", "indique", "fournissez", "lisez( moi| -moi|-moi)?",
            "veuillez (nous |me )?(l'|le |la )?(envoyer|communiquer|confirmer|saisir|entrer|transmettre|donner|fournir)",
            "(me|nous) (l'|le |la )?(envoyer|donner|transmettre|communiquer|renvoyer|lire)",
            "send", "share", "give", "forward", "tell me",
        )
        /** « Ne le partagez jamais » : la consigne des vrais SMS de code. */
        val LegitOtp = words(
            "ne (le |la |les |l')?(communiquez|partagez|donnez|transmettez|divulguez|montrez) (jamais|pas|a personne)",
            "ne (le |la |les |l')?(communiquez|partagez|donnez|transmettez|divulguez)? ?a personne",
            "ne jamais (le |la )?(communiquer|partager|donner|transmettre)",
            "(communiquez|partagez|donnez|transmettez)[- ]?(le|la|les)? ?(avec|a) personne",
            "never share", "do not share", "don't share",
            "(personne|aucun agent|aucun employe)( de \\w+)? ne vous (le |la |l')?demandera",
        )
        /** Codes USSD de transfert à composer (« *145*1*… # »). */
        val Ussd = Regex("""\*\d{2,4}(?:\*[\d*#]+)+#?|\*\d{3}#""")
        val DialVerb = words("compos\\w*", "tape[rz]?", "tapes", "faites (le|ce)", "fais (le|ce)", "dial")
        val MobileMoney = words(
            "flooz", "t-?money", "moov( africa| money)?", "mixx( by yas)?", "togocom", "mtn( mobile)? money", "momo",
            "orange money", "wave", "airtel money", "free money", "e-?money", "mobile money", "wizall", "celtiis cash",
        )
        val MoneyVerb = words(
            "envoie(z|s)?( moi| -moi|-moi)?", "envoyer( moi)?", "envois", "transfere[rz]?", "faites (un )?(depot|transfert)",
            "fais (moi )?(un )?(depot|transfert)", "depose[rz]?", "rechargez", "recharge( moi|-moi)", "payez", "paie[rz]?",
            "reglez", "depanne[rz]?( moi|-moi)?", "prete[rz]?( moi|-moi)", "pretez", "send (me )?money", "send me",
            "versez", "verse[rz]? (moi )?(la somme|le montant)",
        )
        val Amount = Regex("""\d[\d .]*\s?(?:f|fcfa|cfa|xof|francs?|f cfa|mille|k|000)(?![a-z])""")
        val AdvanceFee = words(
            "frais (de |d')?(dossier|inscription|livraison|deblocage|transfert|traitement|activation|validation|retrait|douane|enregistrement|formation)",
            "payer? (les |des )?frais", "regler (les |des )?frais", "taxe (de|d')", "caution", "droits? de (douane|retrait)",
            "fee", "processing fee",
        )
        val AccountNoun = words(
            "compte", "sim", "carte sim", "puce", "ligne", "numero", "carte", "wallet", "portefeuille", "whatsapp", "account",
        )
        val ThreatWord = words(
            "bloque\\w*", "suspendu\\w*", "suspendre", "desactive\\w*", "ferme\\w*", "resilie\\w*", "supprime\\w*",
            "clotur\\w*", "gele\\w*", "restreint\\w*", "pirate\\w*", "debloque\\w*", "reactiv\\w*", "blocked", "suspended",
        )
        val Credentials = words(
            "mot de passe", "identifiants?", "connectez( -|-| )vous", "connecte( -|-| )toi", "verifiez votre (compte|identite)",
            "mettez a jour vos (informations|coordonnees|donnees)", "numero de (carte|compte)", "cvv", "cvc",
            "date d'expiration", "piece d'identite", "photo de (votre|ta) (cni|carte|piece)", "selfie avec",
            "verify your account", "login",
        )
        val Prize = words(
            "felicitations?", "vous avez (ete )?(gagne|selectionne|tire au sort|choisi|remporte)", "tu as (ete )?(gagne|selectionne|remporte)",
            "gagnant(e)?", "grand gagnant", "tirage au sort", "loterie", "heureux (elu|gagnant)", "bonus (de|special|exceptionnel)",
            "cadeau (de|gratuit|offert)", "recompense", "reclamez", "reclame(r|z)? (votre|ton) (gain|lot|prix|cadeau)",
            "you (have )?won", "winner", "prize", "jackpot", "lot (de|d')",
        )
        val Job = words(
            "offre d'emploi", "recrutement", "on recrute", "nous recrutons", "recrutons", "recrute", "travail a domicile",
            "emploi (urgent|disponible|en ligne)", "poste (a pourvoir|disponible)", "job (en ligne|disponible|facile)",
            "gagnez (jusqu'a )?\\d[\\d .]*\\s?(f|fcfa|francs)?\\s*(par|/) ?(jour|semaine|heure)", "revenus? (quotidien|journalier)s?",
            "liker? (des )?(videos|publications|pages)", "work from home", "remuneration (quotidienne|journaliere)",
        )
        val Investment = words(
            "investi\\w*", "doublez", "doubler (votre|ton|vos|tes) (argent|capital|mise)", "multipliez", "rendement",
            "benefices? (garanti|assure)s?", "gains? (garanti|assure)s?", "crypto\\w*", "bitcoin", "usdt", "forex",
            "trading", "placement (sur|garanti|rapide)", "retour sur investissement", "profit (garanti|quotidien)",
        )
        val NewNumber = words(
            "(j'ai|jai|j ai) change (de|mon) (numero|num|tel)", "(c'est )?mon nouveau (numero|num)", "nouveau (numero|num)",
            "enregistre[rz]? (ce|mon|celui|le) (numero|num|-ci)", "enregistre (celui-ci|celui ci)", "mon ancien numero",
            "(mon|ce) (numero|telephone) (ne marche plus|est perdu|a ete vole|est gate)", "telephone (perdu|vole|gate)",
            "new number",
        )
        val FamilyEmergency = words(
            "(maman|papa|tonton|tata|tantie|grand frere|grande soeur|mon fils|ma fille|cousin|cousine|mon frere|ma soeur)[^.!?]{0,60}(urgent|hopital|accident|aide|depanne|envoie|bloque|probleme|police)",
        )
        val Authority = words(
            "service client(ele)?", "agent (de |d')?(moov|togocom|yas|mtn|orange|flooz|t-?money|wave)",
            "equipe (technique|de securite|support)", "support (whatsapp|technique)", "banque", "ecobank", "orabank", "uba",
            "bank of africa", "coris( bank)?", "bceao", "police", "gendarmerie", "douane", "tribunal", "ministere",
            "gouvernement", "presidence", "onu", "unicef", "fondation", "western union", "moneygram",
        )
        val Urgency = words(
            "urgent", "urgence", "immediatement", "tout de suite", "sans delai", "au plus vite", "rapidement", "vite",
            "dernier (delai|rappel|avertissement)", "derniere chance", "aujourd'hui (seulement|meme)",
            "avant (ce soir|demain|minuit|la fin de la journee|\\d{1,2} ?h(\\d{2})?)", "(dans|en|sous) (les )?\\d+ ?(h|heures?|min|minutes?|jours?)",
            "expire\\w*", "delai (de|d')? ?\\d+", "asap", "immediately", "right now",
        )
    }
}
