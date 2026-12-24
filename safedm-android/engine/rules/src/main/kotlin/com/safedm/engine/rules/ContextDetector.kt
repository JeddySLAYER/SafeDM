package com.safedm.engine.rules

import com.safedm.engine.api.Detector
import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.PreparedText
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

        /** Promesse typique : 30 ; répétée ou confirmée par un mot du même thème : 40 ; mot du thème seul (« trading », « cadeau ») : 10. */
        fun addGraded(type: SignalType, promise: Regex, hint: Regex) {
            val promises = t.spans(promise)
            val hints = t.spans(hint)
            val weight = when {
                promises.size >= 2 || (promises.isNotEmpty() && hints.isNotEmpty()) -> 40
                promises.isNotEmpty() -> 30
                hints.isNotEmpty() -> 10
                else -> return
            }
            out += Signal(type, weight, promises + hints)
        }

        // Code secret demandé, ou au contraire code donné avec la consigne de le garder.
        // « Renvoyez-moi le code, ne le partagez avec personne d'autre » reste une demande : la consigne
        // n'excuse que son propre verbe (« partagez ») et ceux d'un vrai SMS (« saisissez ce code »).
        val legit = LegitOtp.findAll(f).map { it.range }.toList()
        val verb = if (legit.isEmpty()) RequestVerb else HandOverVerb
        val codeRequest = nearPairs(f, CodeNoun, verb, maxGap = 60) { v -> legit.none { v.first <= it.last && it.first <= v.last } }
            .map { t.originalSpan(it) }
        when {
            codeRequest.isNotEmpty() -> {
                // « Donne-moi le code reçu par SMS » : aucun service ni proche n'en a besoin, cela suffit pour alerter.
                val handOver = nearPairs(f, PrivateCode, HandOverVerb, maxGap = 60) { v -> legit.none { v.first <= it.last && it.first <= v.last } }
                out += Signal(SignalType.SECRET_CODE_REQUEST, if (handOver.isEmpty()) 45 else 60, codeRequest)
            }
            legit.isNotEmpty() -> out += Signal(SignalType.LEGIT_OTP, -30, legit.map { t.originalSpan(it) })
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

        moneyRequest(t, mobileMoney.isNotEmpty())?.let { out += it }
        val fee = t.spans(AdvanceFee)
        if (fee.isNotEmpty()) out += Signal(SignalType.ADVANCE_FEE, if (FeeLure.containsMatchIn(f)) 45 else 30, fee)
        nearPairs(f, AccountNoun, ThreatWord, maxGap = 50).takeIf { it.isNotEmpty() }?.let { pairs ->
            out += Signal(SignalType.ACCOUNT_THREAT, 25, pairs.map { t.originalSpan(it) })
        }
        // « Gardez votre code PIN confidentiel » n'est pas une demande.
        if (legit.isEmpty()) add(SignalType.CREDENTIALS, 25, Credentials)
        nearPairs(f, ServiceNoun, ServiceProblem, maxGap = 60).takeIf { it.isNotEmpty() }?.let { pairs ->
            out += Signal(SignalType.SERVICE_LURE, if (CallToAction.containsMatchIn(f)) 30 else 10, pairs.map { t.originalSpan(it) })
        }
        addGraded(SignalType.PRIZE, Prize, PrizeHint)
        addGraded(SignalType.JOB_OFFER, Job, JobHint)
        addGraded(SignalType.INVESTMENT, Investment, InvestmentHint)
        add(SignalType.NEW_NUMBER, 25, NewNumber)
        add(SignalType.FAMILY_EMERGENCY, 15, FamilyEmergency)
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

    /** « Envoie » seul est banal : il faut un montant, un opérateur ou le mot « argent » à côté. */
    private fun moneyRequest(t: PreparedText, mobileMoney: Boolean): Signal? {
        val f = t.folded
        val refund = nearPairs(f, ByMistake, GiveBack, maxGap = 80, sameSentence = false)
        if (refund.isNotEmpty()) return Signal(SignalType.MONEY_REQUEST, 45, refund.map { t.originalSpan(it) })
        val asked = t.spans(MoneyVerb)
        val amount = Amount.containsMatchIn(f)
        val threats = t.spans(Blackmail)
        if (threats.isNotEmpty() && (amount || asked.isNotEmpty() && mobileMoney)) return Signal(SignalType.MONEY_REQUEST, 45, threats)
        if (asked.isEmpty()) return null
        val weight = when {
            // Vouvoiement + numéro personnel : un vrai service n'encaisse pas ainsi.
            (amount || mobileMoney) && FormalPay.containsMatchIn(f) && PhoneNumber.containsMatchIn(f) -> 35
            amount || mobileMoney -> 25
            MoneyWord.containsMatchIn(f) -> 15
            else -> return null
        }
        return Signal(SignalType.MONEY_REQUEST, weight, asked)
    }

    /**
     * Paires « A près de B » (dans un sens ou dans l'autre), renvoyées comme un seul passage
     * qui couvre les deux : « Confirmez votre code secret ».
     */
    private fun nearPairs(
        text: String,
        a: Regex,
        b: Regex,
        maxGap: Int,
        sameSentence: Boolean = true,
        keep: (IntRange) -> Boolean = { true },
    ): List<IntRange> {
        val bs = b.findAll(text).map { it.range }.filter(keep).toList()
        if (bs.isEmpty()) return emptyList()
        return a.findAll(text).mapNotNull { m ->
            val ra = m.range
            bs.filter { rb -> gap(ra, rb) <= maxGap && !(sameSentence && sentenceBreak(text, ra, rb)) }
                .minByOrNull { gap(ra, it) }
                ?.let { rb -> minOf(ra.first, rb.first)..maxOf(ra.last, rb.last) }
        }.distinct().toList()
    }

    private fun gap(x: IntRange, y: IntRange) = maxOf(0, maxOf(x.first, y.first) - minOf(x.last, y.last))

    /** Deux mots séparés par une fin de phrase ne vont pas ensemble. */
    private fun sentenceBreak(text: String, x: IntRange, y: IntRange): Boolean {
        val from = minOf(x.last, y.last) + 1
        val to = maxOf(x.first, y.first)
        return from < to && text.substring(from, to).any { it == '.' || it == '!' || it == '?' }
    }

    private companion object {
        val CodeNoun = words(
            "code secret", "code pin", "pin", "code confidentiel", "otp", "mot de passe", "password",
            "code (de |d')?(confirmation|validation|verification|securite|retrait|transfert|activation)",
            "code (que vous avez|que tu as|qui vous a ete|recu)", "code (a|de) \\d chiffres", "les \\d chiffres",
            "code (envoye|recu) par sms", "codes? de (la |ta |votre )?(carte|recharge|vote)", "code whatsapp", "code a 6 chiffres",
            "code(?! (promo|postal|de reduction|reduction|qr|source|vestimentaire|de la route|du travail|wifi|du (wifi|portail|portillon|cours|batiment|garage|cadenas)|de (la porte|l'immeuble|l'entree)|d'entree))",
        )
        /** Codes qui ouvrent un compte, par opposition au code d'une porte ou d'un cours. */
        val PrivateCode = words(
            "code secret", "code pin", "code confidentiel", "otp", "mot de passe", "code whatsapp",
            "code (de |d')?(confirmation|validation|verification|securite|retrait|transfert)",
            "code( \\d{4,8})? (que (vous avez|tu as|t'as|vous venez de|tu viens de)|qui (vous|t)'? ?a ete|recu|envoye)[^.!?]{0,20}(sms|recu|recevoir|envoye)",
            "code( \\d{4,8})? (recu|envoye) par (sms|message)", "code (a|de) \\d chiffres",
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
        /** Demander de *transmettre* le code, par opposition à le saisir quelque part. */
        val HandOverVerb = words(
            "(r?envoye[rz]|r?envoies?|transmett(ez|re)|transmets|communique[rz]|donne[rz]?|redonne[rz]?|dicte[rz]?|partage[rz]?|ecri(s|vez)|lisez|fournissez)[- ]?(le |la |les )?(moi|nous)",
            "(me|nous) (l'|le |la )?(envoyer|donner|transmettre|communiquer|renvoyer|lire)", "send me", "tell me", "give me", "forward it",
        )
        /** « Ne le partagez jamais » : la consigne des vrais SMS de code. */
        val LegitOtp = words(
            "ne (le |la |les |l')?(communiquez|partagez|donnez|transmettez|divulguez|montrez) (jamais|pas|a personne)",
            "ne (le |la |les |l')?(communiquez|partagez|donnez|transmettez|divulguez)? ?a personne",
            "ne jamais (le |la )?(communiquer|partager|donner|transmettre)",
            "(communiquez|partagez|donnez|transmettez)[- ]?(le|la|les)? ?(avec|a) personne",
            "never share", "do not share", "don'?t share",
            "gardez (votre|vos) (mots? de passe|codes?)[^.!?]{0,40}(confidentiel|secret)s?",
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
            "r?envo(ie|ies|i|is|ye[rz])([- ](moi|nous|lui))?", "transfere[rz]?", "(faites|faire|fais)( moi|-moi)? (un )?(depot|transfert)",
            "depose[rz]?", "recharge[rz]?([- ]moi)?", "payez", "paye (moi|le|la)", "paie[rz]?", "regle[rz]", "depanne[rz]?([- ]moi)?",
            "prete[rz]?[- ]moi", "pretez", "send (me|us|money|the money)", "pay (me|us|the fee|the fees|registration|a fee)", "versez", "verse (moi|la|le)", "versement (de|d')", "aide[rz]?[- ]moi", "envoyiez", "me (depanner|preter)",
        )
        val FormalPay = words("envoyez", "payez", "versez", "transferez", "deposez", "reglez", "rechargez", "faites (un )?(depot|transfert)")
        val MoneyWord = words("argent", "sous", "somme", "montant", "unites", "money")
        /** Numéro togolais ou international écrit dans le message. */
        val PhoneNumber = Regex("""(?<![\d*])(?:\+?\d{3}[ .-]?)?[79]\d(?:[ .-]?\d{2}){3}(?![\d*])""")
        val ByMistake = words("par erreur", "par megarde", "trompe de numero", "by mistake")
        val GiveBack = words("renvo\\w+", "rembours(ez|e|er)( moi|-moi)?", "retourne[rz]?", "rend(ez|s|re)( moi|-moi)?", "send (it )?back", "return it")
        /** Chantage et fausses poursuites : payer pour éviter une publication ou une arrestation. */
        val Blackmail = words(
            "(je|on) (vais )?(publie\\w*|diffuse\\w*|envoie(rai)? (tout )?a (tous )?(tes|vos) (contacts|proches|amis))",
            "(tes|vos) (photos|videos) (intimes?|nues?)", "i (will )?publish", "recorded you", "hacked your (device|phone|account)",
            "arrestation", "mandat d'(arret|amener)", "poursuites? judiciaires?", "plainte (contre|a votre)", "vise par une (plainte|enquete)",
        )
        val Amount = Regex("""\d[\d .]*\s?(?:f|fcfa|cfa|xof|francs?|f cfa|mille|k|000|usd|usdt|euros?|dollars?|€|\$)(?![a-z])""")
        val AdvanceFee = words(
            "frais (de |d')?(dossier|inscription|livraison|deblocage|transfert|traitement|activation|validation|retrait|douane|enregistrement|formation)",
            "payer? (les |des )?frais", "regler (les |des )?frais", "taxe (de|d')", "droits? de (douane|retrait)",
            "avance (de|d') ?\\d[\\d .]*", "caution (avant|pour) (la )?(visite|reserver|reservation)", "(processing|delivery|transfer) fee",
        )
        /** Ce que l'on fait miroiter pour justifier des frais à payer d'avance. */
        val FeeLure = words(
            "(pret|credit)s? (rapide|urgent|en ligne|personnel|sans garantie|entre particuliers?)", "sans garantie", "visa", "passeport",
            "bourse", "heritage", "residence", "green card", "travail(ler)? (au canada|en europe|en france)",
        )
        /** « Votre compte », « compte Flooz » : pas n'importe quelle carte ou ligne dont on parle. */
        val AccountNoun = words(
            "(votre|vos|ton|ta|tes|your) (compte|comptes|solde|abonnement|adhesion|espace client|sim|carte|puce|ligne|numero|wallet|portefeuille|whatsapp|account|profil)",
            "compte (flooz|t-?money|moov|togocom|yas|mixx|momo|mtn|orange|wave|whatsapp|facebook|bancaire|mobile money|client)",
            "carte sim",
        )
        val ServiceNoun = words(
            "colis", "livraisons?", "paiements?", "paiment", "prelevements?", "mensualite", "abonnement", "adhesion", "factures?", "amendes?",
            "contraventions?", "infractions?", "dossier", "carte vitale", "remboursements?", "indemnisation", "e-?sim", "droits d'importation", "parcel", "package",
        )
        val ServiceProblem = words(
            "retards?", "impaye\\w*", "echec", "echoue\\w*", "refuse\\w*", "rejet\\w*", "suspendu\\w*", "interrompu\\w*", "en attente", "affranchissement",
            "expir\\w*", "renouvel\\w*", "commandee", "n'a pas pu", "pas pu etre", "emis", "eligible", "disponible", "mettre a jour", "regularis\\w*",
            "erronee?", "restitue", "essaye de livrer", "pour terminer", "failed", "held",
        )
        val CallToAction = words(
            "cliquez", "cliquant", "clique", "rendez-vous sur", "rendre sur", "rendant sur", "suivez les instructions", "ci-dessous", "ci dessous",
            "veuillez", "formulaire", "via", "sur notre site", "le lien", "ce lien", "regularisez", "click",
        )
        val ThreatWord = words(
            "bloque\\w*", "suspendu\\w*", "suspendre", "desactive\\w*", "ferme\\w*", "resilie\\w*", "supprime\\w*",
            "clotur\\w*", "gele\\w*", "restreint\\w*", "pirate\\w*", "debloque\\w*", "reactiv\\w*", "blocked", "suspended",
        )
        val Credentials = words(
            "(votre|vos|ton|tes|your) (mot de passe|identifiants?|password|login|full name)", "avec (votre|ton|vos) [^.!?]{0,30}(code pin|code secret|pin)", "connectez( -|-| )vous", "connecte( -|-| )toi", "verifiez votre (compte|identite)",
            "(mettez|mettre|remettre) a jour (vos|votre|l') ?(informations|coordonnee?s|donnees|moyen de paiement|adresse)", "(actualise[rz]|confirme[rz]|verifie[rz]) (vos|votre) (informations|coordonnee?s|donnees)", "vous (identifie[rz]|connecter)", "identifiez-vous", "numero de (votre |ta )?(carte( bancaire| bleue| visa)|compte)", "account number", "cvv", "cvc",
            "date d'expiration", "piece d'identite", "photo de (votre|ta) (cni|carte|piece)", "selfie avec",
            "verify your account",
        )
        val Prize = words(
            "(vous avez|tu as|t'as) (ete )?(gagne|selectionne|tire au sort|choisi|remporte)", "(numero|contact|ligne) (a ete |est )?(gagnant|tire au sort|selectionne)",
            "vous gagnez", "tu gagnes", "tirage au sort", "loterie", "(grand|heureux) (gagnant|elu)", "retirer (votre|ton) (lot|gain|prix|cadeau)",
            "reclame[rz]? (votre|ton) (gain|lot|prix|cadeau)", "you (have )?won", "jackpot", "claim your (prize|gift|reward)",
            // Fortune tombée du ciel : héritage, « business proposal », don d'un inconnu.
            "business proposal", "next of kin", "(million|millions) (de |d')?(usd|dollars?|euros?)", "(leguer|heriter de|don de) (ma |mes |la )?(fortune|biens|somme)",
        )
        val PrizeHint = words("felicitations?", "congratulations", "gagnant(e|s)?", "bonus", "cadeaux?", "recompense", "reclamez", "winner", "prize", "banker", "lot (de|d')")
        val Job = words(
            "travail a domicile", "job (en ligne|facile)", "emploi en ligne", "gagnez (jusqu'a )?\\d[\\d .]*\\s?(f|fcfa|francs|euros?)?",
            "\\d[\\d .]*\\s?(f|fcfa|francs?|euros?|usd) ?(par|/) ?(jour|semaine|heure)", "revenus? (quotidien|journalier)s?",
            "like[rz]? (des |nos )?(videos|publications|pages)", "work from home", "remuneration (quotidienne|journaliere)", "sans (diplome|experience)",
        )
        val JobHint = words(
            "offres? d'emploi", "recrut\\w*", "emploi", "poste", "job", "temps partiel", "part[- ]time", "mission", "rh chez",
        )
        val Investment = words(
            "doublez", "(doubl|tripl|multipli)(er?|ez|ons) (votre|ton|vos|tes|l'|de l'|son) ?(argent|capital|mise)", "multipliez",
            "(benefice|gain|profit|rendement)s? (sont )?(garanti|assure|quotidien|journalier)s?", "depot minimum", "retour sur investissement",
            "\\d+ ?% (de (profits?|benefices?|gains?) )?(par|/) ?(jour|semaine)", "investissez", "placement (garanti|rapide)", "portefeuille magique",
            "guaranteed (profit|return)s?",
        )
        val InvestmentHint = words(
            "investi\\w*", "crypto\\w*", "bitcoin", "usdt", "forex", "trading", "trader", "rendement", "placement", "groupe vip", "marabout", "voyant",
            "resultats? garantis?",
        )
        val NewNumber = words(
            "(j'ai|jai|j ai|g) change (de|mon) (numero|num|tel)", "(c'est )?mon nouveau (numero|num)", "nouveau (numero|num)",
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
