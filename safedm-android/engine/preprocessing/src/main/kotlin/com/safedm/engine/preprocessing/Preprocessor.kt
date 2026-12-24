package com.safedm.engine.preprocessing

import com.safedm.engine.api.FoundUrl
import com.safedm.engine.api.PreparedText
import java.text.Normalizer

/**
 * Prépare le texte une fois pour tous les détecteurs :
 *  - minuscules, accents retirés, apostrophes et espaces unifiés ;
 *  - caractères invisibles retirés et sosies cyrilliques ramenés au latin (camouflage courant) ;
 *  - liens extraits, avec ou sans « https:// » (« bit.ly/x », « flooz-secure.verif-tg.com »).
 */
object Preprocessor {
    private val ZeroWidth = setOf('​', '‌', '‍', '⁠', '﻿', '­')
    private val Homoglyphs = mapOf(
        'а' to 'a', 'е' to 'e', 'о' to 'o', 'р' to 'p', 'с' to 'c', 'у' to 'y', 'х' to 'x', 'і' to 'i', 'ј' to 'j',
        'ѕ' to 's', 'ԁ' to 'd', 'ӏ' to 'l', 'ο' to 'o', 'α' to 'a', 'ν' to 'v',
    )
    /** Lettres « mathématiques » (𝑻𝒓𝒂𝒗𝒂𝒊𝒍, 𝐅𝐥𝐨𝐨𝐳) : lisibles pour l'œil, invisibles pour un filtre naïf. */
    private val StyledLetters = 0x1D400..0x1D7FF
    private val Apostrophes = setOf('’', '‘', 'ʼ', '`', '´')
    private val Spaces = setOf(' ', ' ', ' ', ' ', '\t', '\n', '\r')

    fun prepare(text: String): PreparedText {
        val folded = StringBuilder(text.length)
        val index = ArrayList<Int>(text.length)
        var obfuscated = false
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            val width = Character.charCount(cp)
            val ch = text[i]
            when {
                ch in ZeroWidth -> obfuscated = true
                ch in Homoglyphs -> {
                    // Un sosie au milieu de lettres latines est suspect ; un texte entièrement cyrillique ne l'est pas.
                    if (isLatinNeighbour(text, i)) obfuscated = true
                    folded.append(Homoglyphs.getValue(ch)); index.add(i)
                }
                ch in Apostrophes -> { folded.append('\''); index.add(i) }
                ch in Spaces -> { folded.append(' '); index.add(i) }
                else -> {
                    if (cp in StyledLetters) obfuscated = true
                    val decomposed = Normalizer.normalize(String(Character.toChars(cp)), Normalizer.Form.NFKD)
                    for (d in decomposed) {
                        if (Character.getType(d) == Character.NON_SPACING_MARK.toInt()) continue
                        folded.append(d.lowercaseChar()); index.add(i)
                    }
                }
            }
            i += width
        }
        val urls = findUrls(text)
        return PreparedText(text, folded.toString(), index.toIntArray(), urls, obfuscated)
    }

    private fun isLatinNeighbour(text: String, i: Int): Boolean {
        val before = text.getOrNull(i - 1)
        val after = text.getOrNull(i + 1)
        return (before != null && before in 'A'..'z') || (after != null && after in 'A'..'z')
    }

    /** Extensions reconnues sans « https:// » : évite de prendre « M.Koffi » pour un lien. */
    private val KnownTlds = setOf(
        "com", "net", "org", "info", "biz", "io", "co", "me", "app", "dev", "site", "online", "live", "shop", "store",
        "xyz", "top", "club", "click", "link", "icu", "buzz", "vip", "win", "work", "rest", "loan", "monster", "cc", "ws",
        "tk", "ml", "ga", "cf", "gq", "ly", "gl", "gd", "at", "to", "africa", "tg", "bj", "ci", "sn", "bf", "ne", "gh",
        "ng", "cm", "ga", "cd", "fr", "be", "ch", "us", "uk", "eu", "de", "online", "zip", "mov", "pro", "tv",
    )

    private val UrlPattern = Regex(
        """(?:(https?)://(?:[^\s/@<>"']{1,120}@)?)?((?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)+(xn--[a-z0-9-]+|[a-z]{2,24})|\d{1,3}(?:\.\d{1,3}){3})(:\d{1,5})?(/[^\s<>"']*)?""",
        RegexOption.IGNORE_CASE,
    )

    fun findUrls(text: String): List<FoundUrl> = UrlPattern.findAll(text).mapNotNull { m ->
        val scheme = m.groupValues[1].ifEmpty { null }
        val host = m.groupValues[2].lowercase()
        val tld = m.groupValues[3].lowercase()
        val isIp = tld.isEmpty() || tld.all { it.isDigit() }
        // Sans schéma, seul un domaine à extension connue (ou une adresse IP) compte comme lien.
        if (scheme == null && !isIp && tld !in KnownTlds && !tld.startsWith("xn--")) return@mapNotNull null
        // Pas une adresse e-mail (« moi@exemple.com ») : le domaine d'un e-mail n'est pas un lien.
        if (m.range.first > 0 && text[m.range.first - 1] == '@') return@mapNotNull null
        val raw = m.value.trimEnd('.', ',', ';', ':', ')', '!', '?', '"', '\'', '»')
        val path = m.groupValues[5].trimEnd('.', ',', ';', ':', ')', '!', '?', '"', '\'', '»')
        FoundUrl(raw = raw, range = m.range.first until m.range.first + raw.length, host = host, path = path, explicitScheme = scheme?.lowercase())
    }.toList()
}
