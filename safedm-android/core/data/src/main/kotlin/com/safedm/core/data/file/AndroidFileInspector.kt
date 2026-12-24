package com.safedm.core.data.file

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import com.safedm.core.domain.AlertRepository
import com.safedm.core.domain.FileInspection
import com.safedm.core.domain.FileInspector
import com.safedm.core.domain.FileReport
import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Reason
import com.safedm.core.model.ReasonKind
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipFile
import javax.inject.Inject

/**
 * Lit un fichier choisi par la personne : empreinte SHA-256, vrai type d'après le contenu, puis les règles
 * de [FileHeuristics]. Rien ne quitte le téléphone ; le verdict rejoint l'historique chiffré.
 */
internal class AndroidFileInspector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alerts: AlertRepository,
) : FileInspector {
    override suspend fun inspect(uri: String): FileInspection = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(uri)
        val resolver = context.contentResolver
        var name = "fichier"
        var size = -1L
        runCatching {
            resolver.query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    c.getString(0)?.let { name = it }
                    if (!c.isNull(1)) size = c.getLong(1)
                }
            }
        }
        if (size > MAX_BYTES) return@withContext FileInspection.TooLarge(MAX_BYTES)

        val digest = MessageDigest.getInstance("SHA-256")
        val header = ByteArray(HEADER_BYTES)
        var headerLen = 0
        var total = 0L
        val tokens = mutableSetOf<String>()
        var copy: File? = null
        try {
            val input = runCatching { resolver.openInputStream(parsed) }.getOrNull() ?: return@withContext FileInspection.Unreadable
            input.use { stream ->
                val buffer = ByteArray(BUFFER)
                var tail = ""
                var isPdf = false
                while (true) {
                    val n = stream.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                    if (headerLen < HEADER_BYTES) {
                        val take = minOf(n, HEADER_BYTES - headerLen)
                        System.arraycopy(buffer, 0, header, headerLen, take)
                        headerLen += take
                        isPdf = FileHeuristics.detectType(header.copyOf(headerLen)) == FileType.PDF
                    }
                    total += n
                    if (total > MAX_BYTES) return@withContext FileInspection.TooLarge(MAX_BYTES)
                    if (isPdf && total <= PDF_SCAN_BYTES) {
                        val text = tail + String(buffer, 0, n, Charsets.ISO_8859_1)
                        PdfTokens.filterTo(tokens) { it in text }
                        tail = text.takeLast(PdfTokens.maxOf { it.length })
                    }
                }
            }
            val bytesRead = header.copyOf(headerLen)
            var zipEntries = emptyList<String>()
            var permissions = emptyList<String>()
            // Archives, documents Office et applications sont des ZIP : on lit l'index sans rien décompresser.
            if (bytesRead.startsWithZip() && total <= ZIP_COPY_MAX) {
                val file = File.createTempFile("inspect", ".zip", context.cacheDir).also { copy = it }
                resolver.openInputStream(parsed)?.use { src -> file.outputStream().use { src.copyTo(it) } }
                zipEntries = runCatching { ZipFile(file).use { z -> z.entries().asSequence().take(MAX_ENTRIES).map { it.name }.toList() } }.getOrDefault(emptyList())
                if (FileHeuristics.detectType(bytesRead, zipEntries) == FileType.APK) {
                    val pm = context.packageManager
                    val requested = runCatching { pm.getPackageArchiveInfo(file.path, PackageManager.GET_PERMISSIONS)?.requestedPermissions?.toList() }.getOrNull().orEmpty()
                    // Services protégés par une permission (écoute des notifications, accessibilité).
                    val services = runCatching { pm.getPackageArchiveInfo(file.path, PackageManager.GET_SERVICES)?.services?.mapNotNull { it.permission } }.getOrNull().orEmpty()
                    permissions = requested + services
                }
            }

            val facts = FileFacts(name, bytesRead, zipEntries, tokens, permissions)
            val type = FileHeuristics.detectType(bytesRead, zipEntries)
            val findings = FileHeuristics.analyze(facts)
            val severity = FileHeuristics.severity(findings)
            val sha = digest.digest().joinToString("") { "%02x".format(it) }
            val reasons = if (findings.isEmpty()) {
                listOf(Reason(ReasonKind.CHECK_OK, "Aucun piège repéré dans ce fichier", "Son contenu correspond à son nom et ne contient rien d'actif."))
            } else {
                findings.sortedByDescending { it.weight }.map { Reason(it.kind, it.title, it.detail) }
            }
            val advice = adviceFor(severity)
            val summary = when (severity) {
                Severity.SAFE -> "Ce fichier ressemble à un ${type.label.lowercase()} ordinaire."
                Severity.UNCERTAIN -> "Quelques indices, mais pas assez pour conclure."
                else -> "Ce fichier peut installer un programme ou voler vos informations."
            }
            val alert = Alert(
                id = UUID.randomUUID().toString(),
                source = MessageSource.MANUAL,
                severity = severity,
                category = if (severity == Severity.SAFE) ThreatCategory.NONE else ThreatCategory.RISKY_FILE,
                receivedAtEpochMillis = System.currentTimeMillis(),
                preview = "Fichier : $name".take(140),
                message = "Fichier : $name\nType : ${type.label}\nEmpreinte SHA-256 : $sha",
                decision = summary,
                summary = summary,
                reasons = reasons,
                advice = advice,
                riskScore = findings.sumOf { it.weight }.coerceAtMost(100),
            )
            alerts.save(alert)
            FileInspection.Done(FileReport(alert.id, name, if (size >= 0) size else total, type.label, sha, severity, summary, reasons, advice))
        } catch (e: java.io.IOException) {
            FileInspection.Unreadable
        } finally {
            copy?.delete()
        }
    }

    private fun adviceFor(severity: Severity): List<String> = when (severity) {
        Severity.SAFE -> listOf("Si quelqu'un vous demande ensuite un code ou de l'argent, vérifiez à nouveau.")
        Severity.UNCERTAIN -> listOf("Ouvrez-le seulement si vous connaissez la personne qui vous l'a envoyé.")
        else -> listOf("Ne l'ouvrez pas et ne l'installez pas.", "Supprimez le fichier et le message qui l'accompagnait.", "Si vous l'avez déjà ouvert, changez vos codes et prévenez votre opérateur.")
    }

    private fun ByteArray.startsWithZip() = size >= 4 && this[0] == 'P'.code.toByte() && this[1] == 'K'.code.toByte() && this[2] == 3.toByte() && this[3] == 4.toByte()

    private companion object {
        const val MAX_BYTES = 1L shl 30
        const val ZIP_COPY_MAX = 200L shl 20
        const val PDF_SCAN_BYTES = 8L shl 20
        const val HEADER_BYTES = 512
        const val BUFFER = 64 * 1024
        const val MAX_ENTRIES = 5000
        val PdfTokens = listOf("/JavaScript", "/JS", "/Launch", "/EmbeddedFile", "/OpenAction")
    }
}
