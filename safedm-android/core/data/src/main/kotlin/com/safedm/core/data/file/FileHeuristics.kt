package com.safedm.core.data.file

import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity

internal enum class FileType(val label: String, val executable: Boolean = false) {
    PDF("Document PDF"),
    IMAGE("Image"),
    MEDIA("Audio ou vidéo"),
    OFFICE("Document Office"),
    APK("Application Android", executable = true),
    JAR("Programme Java", executable = true),
    EXE("Programme Windows", executable = true),
    ELF("Programme Linux", executable = true),
    SCRIPT("Script", executable = true),
    ARCHIVE("Archive compressée"),
    HTML("Page web"),
    TEXT("Texte"),
    UNKNOWN("Type inconnu"),
}

/** Ce que l'inspection a pu lire du fichier. Tout est facultatif : un fichier illisible donne moins d'indices, pas une erreur. */
internal class FileFacts(
    val name: String,
    val header: ByteArray,
    val zipEntries: List<String> = emptyList(),
    val pdfTokens: Set<String> = emptySet(),
    val permissions: List<String> = emptyList(),
)

internal data class FileFinding(val kind: ReasonKind, val weight: Int, val title: String, val detail: String)

/** Règles d'analyse d'un fichier. Pures (pas d'Android) : testables sans téléphone. */
internal object FileHeuristics {
    fun detectType(header: ByteArray, zipEntries: List<String> = emptyList()): FileType {
        fun starts(vararg b: Int) = header.size >= b.size && b.indices.all { (header[it].toInt() and 0xFF) == b[it] }
        return when {
            starts('%'.code, 'P'.code, 'D'.code, 'F'.code) -> FileType.PDF
            starts(0x89, 'P'.code, 'N'.code, 'G'.code) || starts(0xFF, 0xD8, 0xFF) || starts('G'.code, 'I'.code, 'F'.code, '8'.code) -> FileType.IMAGE
            starts('R'.code, 'I'.code, 'F'.code, 'F'.code) && header.size >= 12 && String(header, 8, 4, Charsets.ISO_8859_1) == "WEBP" -> FileType.IMAGE
            starts('P'.code, 'K'.code, 3, 4) -> when {
                zipEntries.any { it == "AndroidManifest.xml" } && zipEntries.any { it.endsWith(".dex") } -> FileType.APK
                zipEntries.any { it == "[Content_Types].xml" } -> FileType.OFFICE
                zipEntries.any { it.endsWith(".class") } -> FileType.JAR
                else -> FileType.ARCHIVE
            }
            starts('M'.code, 'Z'.code) -> FileType.EXE
            starts(0x7F, 'E'.code, 'L'.code, 'F'.code) -> FileType.ELF
            starts('R'.code, 'a'.code, 'r'.code, '!'.code) || starts('7'.code, 'z'.code, 0xBC, 0xAF) || starts(0x1F, 0x8B) -> FileType.ARCHIVE
            starts('#'.code, '!'.code) -> FileType.SCRIPT
            header.size >= 8 && String(header, 4, 4, Charsets.ISO_8859_1) == "ftyp" -> FileType.MEDIA
            starts('I'.code, 'D'.code, '3'.code) || starts(0xFF, 0xFB) || starts('O'.code, 'g'.code, 'g'.code, 'S'.code) -> FileType.MEDIA
            looksLikeText(header) -> {
                val head = String(header, Charsets.ISO_8859_1).lowercase()
                if ("<html" in head || "<!doctype html" in head || "<script" in head) FileType.HTML else FileType.TEXT
            }
            else -> FileType.UNKNOWN
        }
    }

    private fun looksLikeText(header: ByteArray): Boolean =
        header.isNotEmpty() && header.count { b -> val c = b.toInt() and 0xFF; c == 9 || c == 10 || c == 13 || c in 32..126 || c >= 0xC2 } >= header.size * 0.95

    private val ExecutableExtensions = setOf("apk", "xapk", "apks", "exe", "msi", "bat", "cmd", "scr", "js", "vbs", "jar", "lnk", "hta", "ps1", "sh", "com", "iso", "img", "dmg", "pif")
    private val BenignExtensions = mapOf(
        "pdf" to setOf(FileType.PDF),
        "jpg" to setOf(FileType.IMAGE), "jpeg" to setOf(FileType.IMAGE), "png" to setOf(FileType.IMAGE), "gif" to setOf(FileType.IMAGE), "webp" to setOf(FileType.IMAGE),
        "mp3" to setOf(FileType.MEDIA), "mp4" to setOf(FileType.MEDIA), "m4a" to setOf(FileType.MEDIA), "ogg" to setOf(FileType.MEDIA), "3gp" to setOf(FileType.MEDIA),
        "docx" to setOf(FileType.OFFICE), "xlsx" to setOf(FileType.OFFICE), "pptx" to setOf(FileType.OFFICE),
        "txt" to setOf(FileType.TEXT), "csv" to setOf(FileType.TEXT),
    )
    private val DoubleExtension = Regex("""\.(pdf|docx?|xlsx?|pptx?|jpe?g|png|gif|txt|mp[34]|zip)\.(apk|exe|scr|bat|cmd|js|vbs|jar|lnk|com|hta|pif|msi)$""", RegexOption.IGNORE_CASE)

    private val Permissions = listOf(
        Triple("READ_SMS", 25, "lire vos SMS"),
        Triple("RECEIVE_SMS", 25, "intercepter vos SMS"),
        Triple("SEND_SMS", 20, "envoyer des SMS à votre place"),
        Triple("BIND_NOTIFICATION_LISTENER_SERVICE", 25, "lire vos notifications"),
        Triple("BIND_ACCESSIBILITY_SERVICE", 30, "lire et contrôler votre écran"),
        Triple("BIND_DEVICE_ADMIN", 25, "se protéger contre sa désinstallation"),
        Triple("SYSTEM_ALERT_WINDOW", 15, "s'afficher par-dessus d'autres applications"),
        Triple("REQUEST_INSTALL_PACKAGES", 10, "installer d'autres applications"),
        Triple("RECORD_AUDIO", 10, "enregistrer le son"),
        Triple("READ_CONTACTS", 8, "lire vos contacts"),
    )

    fun analyze(facts: FileFacts): List<FileFinding> {
        val type = detectType(facts.header, facts.zipEntries)
        val name = facts.name
        val ext = name.substringAfterLast('.', "").lowercase()
        val out = mutableListOf<FileFinding>()

        if (DoubleExtension.containsMatchIn(name)) {
            out += FileFinding(ReasonKind.RISKY_FILE, 50, "Le nom du fichier est truqué", "« ${name.takeLast(40)} » se termine par deux extensions : la dernière est celle qui compte, et elle lance un programme.")
        }
        if (type.executable) {
            val weight = if (type == FileType.APK) 40 else 45
            out += FileFinding(ReasonKind.RISKY_FILE, weight, "Ce fichier est un programme", "${type.label} : l'ouvrir peut installer ou lancer quelque chose sur votre appareil. Un fichier reçu par message ne devrait jamais être un programme.")
        } else if (ext in ExecutableExtensions) {
            out += FileFinding(ReasonKind.RISKY_FILE, 35, "Ce type de fichier s'exécute", "Les fichiers en « .$ext » peuvent lancer un programme.")
        }
        BenignExtensions[ext]?.let { expected ->
            val dangerous = type.executable || (type == FileType.ARCHIVE && FileType.ARCHIVE !in expected) || type == FileType.HTML
            if (dangerous && type !in expected) {
                out += FileFinding(ReasonKind.RISKY_FILE, 60, "Le fichier n'est pas ce qu'il prétend être", "Il se présente comme « .$ext » mais son contenu est : ${type.label.lowercase()}.")
            }
        }
        if (type == FileType.HTML && ext !in setOf("html", "htm")) {
            out += FileFinding(ReasonKind.LOOKALIKE_LINK, 30, "Une page web déguisée en fichier", "Elle s'ouvre dans le navigateur et peut imiter un site pour vous voler des codes.")
        }
        if (type == FileType.OFFICE && facts.zipEntries.any { it.endsWith("vbaProject.bin", ignoreCase = true) }) {
            out += FileFinding(ReasonKind.RISKY_FILE, 45, "Le document contient des macros", "Les macros sont des petits programmes cachés dans le document. Ne les activez jamais pour un fichier reçu.")
        } else if (ext in setOf("docm", "xlsm", "pptm")) {
            out += FileFinding(ReasonKind.RISKY_FILE, 30, "Document avec macros", "Ce format est fait pour contenir des macros (de petits programmes).")
        }
        if (type == FileType.PDF) {
            val t = facts.pdfTokens
            if ("/Launch" in t) out += FileFinding(ReasonKind.RISKY_FILE, 45, "Le PDF peut lancer un programme", "Il contient une commande de lancement : un PDF normal n'en a pas besoin.")
            if ("/JavaScript" in t || "/JS" in t) out += FileFinding(ReasonKind.RISKY_FILE, 25, "Le PDF contient du code", "Il exécute du code à l'ouverture, ce que fait rarement un document ordinaire.")
            if ("/EmbeddedFile" in t) out += FileFinding(ReasonKind.RISKY_FILE, 20, "Le PDF cache un autre fichier", "Un fichier est incorporé dans le document.")
        }
        if (type == FileType.ARCHIVE && facts.zipEntries.any { entry -> entry.substringAfterLast('.', "").lowercase() in ExecutableExtensions }) {
            out += FileFinding(ReasonKind.RISKY_FILE, 40, "L'archive contient un programme", "Un des fichiers à l'intérieur s'exécute.")
        }
        if (type == FileType.APK) {
            var total = 0
            val found = Permissions.filter { (perm, _, _) -> facts.permissions.any { it.endsWith(perm) } }
            found.forEach { (_, w, what) -> total += w }
            if (found.isNotEmpty()) {
                out += FileFinding(
                    ReasonKind.RISKY_FILE,
                    total.coerceAtMost(60),
                    "L'application demande des accès sensibles",
                    "Elle pourrait " + found.joinToString(", ") { it.third }.replaceFirst(Regex(", ([^,]*)$"), " et $1") + ".",
                )
            }
        }
        return out
    }

    fun severity(findings: List<FileFinding>): Severity {
        val score = findings.sumOf { it.weight }
        return when {
            score >= 70 -> Severity.CRITICAL
            score >= 50 -> Severity.HIGH
            score >= 30 -> Severity.MEDIUM
            score >= 15 -> Severity.UNCERTAIN
            else -> Severity.SAFE
        }
    }
}
