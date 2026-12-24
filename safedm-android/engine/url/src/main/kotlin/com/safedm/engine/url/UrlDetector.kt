package com.safedm.engine.url

import com.safedm.engine.api.BrandSpec
import com.safedm.engine.api.Detector
import com.safedm.engine.api.FoundUrl
import com.safedm.engine.api.IntelPack
import com.safedm.engine.api.IntelSource
import com.safedm.engine.api.PreparedInput
import com.safedm.engine.api.Signal
import com.safedm.engine.api.SignalType

/**
 * LinkGuard hors ligne : ce que révèle l'adresse elle-même, sans l'ouvrir.
 * Raccourcisseurs, adresses IP, lettres déguisées (punycode), extensions à risque, fichiers
 * d'installation (.apk) et surtout les liens qui imitent une marque connue en Afrique de l'Ouest.
 */
class UrlDetector(private val intel: IntelSource = IntelSource.None) : Detector {
    override fun detect(input: PreparedInput): List<Signal> {
        val pack = intel.current()
        val brands = Brands.with(pack.brands)
        return input.text.urls.flatMap { inspect(it, pack, brands) }
    }

    fun inspect(url: FoundUrl): List<Signal> = inspect(url, IntelPack.Empty, Brands.with(emptyList()))

    private fun inspect(url: FoundUrl, pack: IntelPack, brands: Brands): List<Signal> {
        val out = mutableListOf<Signal>()
        val host = url.host
        val ev = listOf(url.range)
        val official = brands.officialFor(host)
        if (official == null && (host in pack.blockedDomains || url.registrableDomain in pack.blockedDomains)) {
            out += Signal(SignalType.KNOWN_BAD_LINK, 60, ev, detail = url.registrableDomain)
        }
        if (host in Shorteners) out += Signal(SignalType.SHORT_LINK, 20, ev, detail = host)
        if (IpHost.matches(host)) out += Signal(SignalType.IP_LINK, 30, ev, detail = host)
        if (host.split('.').any { it.startsWith("xn--") }) out += Signal(SignalType.PUNYCODE, 30, ev, detail = host)
        val tld = host.substringAfterLast('.')
        if (tld in SuspiciousTlds) out += Signal(SignalType.SUSPICIOUS_TLD, 15, ev, detail = tld)
        if (ApkPath.containsMatchIn(url.path)) out += Signal(SignalType.APK_LINK, 35, ev, detail = url.path.substringAfterLast('/'))
        if (official == null) {
            brands.mentionedIn(host)?.let { brand -> out += Signal(SignalType.BRAND_IN_LINK, 35, ev, detail = "${brand.name}|${url.registrableDomain}") }
                ?: brands.imitatedBy(url.registrableDomain)?.let { brand ->
                    out += Signal(SignalType.LOOKALIKE_DOMAIN, 35, ev, detail = "${brand.name}|${url.registrableDomain}")
                }
        }
        if (official == null) {
            if (UserInfoTrick.containsMatchIn(url.raw)) out += Signal(SignalType.DECEPTIVE_URL, 30, ev, detail = "userinfo")
            val extraLabels = host.split('.').size - url.registrableDomain.split('.').size
            if (extraLabels >= 3 && !IpHost.matches(host)) out += Signal(SignalType.DECEPTIVE_URL, 20, ev, detail = "depth")
            if (FreeHosts.any { host == it || host.endsWith(".$it") }) out += Signal(SignalType.DECEPTIVE_URL, 15, ev, detail = "freehost")
            val bait = BaitWords.filter { w -> host.split('.', '-', '_').contains(w) || url.path.lowercase().split('/', '-', '_', '.', '?', '=', '&').contains(w) }
            val inHost = bait.any { w -> host.split('.', '-', '_').contains(w) }
            if (inHost || bait.size >= 2 || (bait.isNotEmpty() && out.isNotEmpty())) out += Signal(SignalType.CREDENTIAL_BAIT, 15, ev, detail = bait.first())
        }
        if (url.explicitScheme == "http" && official == null && out.isEmpty()) out += Signal(SignalType.INSECURE_LINK, 5, ev, detail = host)
        return out
    }

    private companion object {
        val Shorteners = setOf(
            "bit.ly", "bitly.com", "tinyurl.com", "t.co", "ow.ly", "is.gd", "v.gd", "buff.ly", "rebrand.ly", "cutt.ly",
            "shorturl.at", "rb.gy", "tiny.cc", "goo.gl", "t.ly", "s.id", "shorturl.gg", "bit.do", "tr.im", "qrco.de", "u.to",
            "lnkd.in", "short.gy", "clck.ru",
        )
        val SuspiciousTlds = setOf(
            "tk", "ml", "ga", "cf", "gq", "top", "xyz", "click", "link", "work", "rest", "loan", "buzz", "monster", "icu",
            "zip", "mov", "cfd", "sbs", "bond", "cyou", "win", "vip", "live", "online", "site", "shop", "club",
        )
        val UserInfoTrick = Regex("""^(?:[a-z][a-z0-9+.-]*://)?[^/?#\s]*@""", RegexOption.IGNORE_CASE)
        val FreeHosts = setOf(
            "pages.dev", "workers.dev", "netlify.app", "vercel.app", "github.io", "web.app", "firebaseapp.com", "blogspot.com",
            "weebly.com", "wixsite.com", "glitch.me", "herokuapp.com", "repl.co", "000webhostapp.com", "ngrok-free.app",
            "trycloudflare.com", "godaddysites.com", "square.site", "carrd.co", "webflow.io", "framer.website",
        )
        val BaitWords = setOf("login", "signin", "verify", "verification", "secure", "update", "confirm", "account", "otp", "wallet", "claim", "recover", "unlock", "suspended", "compte", "connexion", "verifier")
        val IpHost = Regex("""\d{1,3}(\.\d{1,3}){3}""")
        val ApkPath = Regex("""\.(apk|xapk|apks|exe|bat|scr|msi)(\?|$)""", RegexOption.IGNORE_CASE)
    }
}

/** Marques souvent imitées : nom affiché, domaines officiels, mots qui les désignent dans une adresse. */
internal typealias Brand = BrandSpec

/** Miroir dans l'extension : `src/links/brands.js`, à modifier ensemble. Marques embarquées, complétées par celles du paquet de détection (même nom : domaines et mots ajoutés). */
internal class Brands private constructor(private val all: List<Brand>) {
    companion object {
        fun with(extra: List<BrandSpec>): Brands {
            if (extra.isEmpty()) return Default
            val merged = Builtin.associateBy { it.name }.toMutableMap()
            extra.forEach { b ->
                val known = merged[b.name]
                merged[b.name] = if (known == null) b else known.copy(domains = (known.domains + b.domains).distinct(), keywords = (known.keywords + b.keywords).distinct())
            }
            return Brands(merged.values.toList())
        }

        private val Builtin = listOf(
        Brand("Flooz (Moov Africa)", listOf("moov-africa.tg", "moov-africa.bj", "moov-africa.ci", "moov-africa.bf", "moov-africa.ml", "moov-africa.ne", "moov.tg"), listOf("flooz", "moov", "moovafrica", "moovmoney")),
        Brand("T-Money (Togocom)", listOf("togocom.tg", "yas.tg", "tmoney.tg"), listOf("tmoney", "togocom", "mixx", "mixxbyyas")),
        Brand("MTN MoMo", listOf("mtn.com", "mtn.bj", "mtn.ci", "mtn.cm", "mtn.ng", "mtn.com.gh", "mtn.co.ug", "mtn.co.za"), listOf("mtn", "momo", "mtnmomo")),
        Brand("Orange Money", listOf("orange.com", "orange.ci", "orange.sn", "orange.ml", "orange.bf", "orange.cm", "orange.fr", "orange-money.com", "orangemoney.com"), listOf("orange", "orangemoney")),
        Brand("Wave", listOf("wave.com"), listOf("wave", "wavemoney")),
        Brand("Ecobank", listOf("ecobank.com"), listOf("ecobank")),
        Brand("Orabank", listOf("orabank.net"), listOf("orabank")),
        Brand("UBA", listOf("ubagroup.com"), listOf("uba", "ubagroup")),
        Brand("Bank of Africa", listOf("bank-of-africa.net", "boaholding.com"), listOf("bankofafrica")),
        Brand("Western Union", listOf("westernunion.com", "wu.com"), listOf("westernunion")),
        Brand("MoneyGram", listOf("moneygram.com"), listOf("moneygram")),
        Brand("WhatsApp", listOf("whatsapp.com", "whatsapp.net", "wa.me"), listOf("whatsapp")),
        Brand("Facebook", listOf("facebook.com", "fb.com", "fb.me", "messenger.com", "meta.com"), listOf("facebook", "fbook")),
        Brand("Telegram", listOf("telegram.org", "t.me", "telegram.me"), listOf("telegram")),
        Brand("Google", listOf("google.com", "google.tg", "youtube.com", "youtu.be", "android.com", "goo.gl", "forms.gle"), listOf("google", "gmail")),
        Brand("Microsoft", listOf("microsoft.com", "live.com", "office.com", "outlook.com", "microsoftonline.com"), listOf("microsoft")),
        Brand("PayPal", listOf("paypal.com", "paypal.me"), listOf("paypal")),
        Brand("Jumia", listOf("jumia.com", "jumia.ci", "jumia.sn", "jumia.com.ng", "jumia.com.gh", "jumia.co.ke"), listOf("jumia")),
        Brand("DHL", listOf("dhl.com"), listOf("dhl")),
        Brand("Amazon", listOf("amazon.com", "amazon.fr"), listOf("amazon")),
        Brand("Netflix", listOf("netflix.com"), listOf("netflix")),
        Brand("Apple", listOf("apple.com", "icloud.com"), listOf("apple", "icloud")),
        )
        private val Default = Brands(Builtin)

        /** Marques qui sont aussi des mots courants : acceptées comme mot entier seulement (« pineapple.com » n'imite pas Apple). */
        private val CommonWords = setOf("orange", "wave", "amazon", "apple")

        /** Mots courants à une lettre d'une marque (« flood » / « flooz », « julia » / « jumia »). */
        private val Ordinary = setOf("flood", "floor", "julia", "goggle")
    }

    fun officialFor(host: String): Brand? = all.firstOrNull { b -> b.domains.any { host == it || host.endsWith(".$it") } }

    /**
     * La marque apparaît dans l'adresse (« flooz-secure.verif-tg.com ») alors que le site ne lui
     * appartient pas. Mot entier pour les noms courts (« mtn »), sous-chaîne pour les longs.
     */
    fun mentionedIn(host: String): Brand? {
        val tokens = host.split('.', '-', '_').filter { it.isNotEmpty() }
        // Sans l'extension : « republicoftogo.com » ne contient pas « togocom ».
        val joined = host.substringBeforeLast('.').replace(Regex("[.\\-_]"), "")
        return all.firstOrNull { b ->
            b.keywords.any { k ->
                k in tokens || (k.length >= 5 && k !in CommonWords && k in joined) || tokens.any { t -> t.length >= 5 && deLeet(t) == k }
            }
        }
    }

    /** Faute de frappe volontaire (« whatsap.com », « jumla-livraison.com ») dans le nom du site : une lettre d'écart. */
    fun imitatedBy(registrable: String): Brand? {
        val tokens = registrable.substringBefore('.').split('-', '_').map(::deLeet).filter { it.length >= 4 && it !in Ordinary }
        return all.firstOrNull { b ->
            b.keywords.any { k -> k.length >= 5 && k !in CommonWords && tokens.any { levenshtein(it, k) == 1 } }
        }
    }

    private fun deLeet(s: String) = s.map { mapOf('0' to 'o', '1' to 'l', '3' to 'e', '4' to 'a', '5' to 's', '7' to 't', '@' to 'a')[it] ?: it }.joinToString("")

    private fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = cur
        }
        return prev[b.length]
    }
}
