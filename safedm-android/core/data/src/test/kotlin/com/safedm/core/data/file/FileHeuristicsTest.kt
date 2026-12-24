package com.safedm.core.data.file

import com.safedm.core.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileHeuristicsTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() } + ByteArray(32)
    private val pdf = bytes('%'.code, 'P'.code, 'D'.code, 'F'.code, '-'.code)
    private val zip = bytes('P'.code, 'K'.code, 3, 4)
    private val png = bytes(0x89, 'P'.code, 'N'.code, 'G'.code)
    private val exe = bytes('M'.code, 'Z'.code)

    private fun severity(f: FileFacts) = FileHeuristics.severity(FileHeuristics.analyze(f))

    @Test fun `un pdf ordinaire est sur`() {
        assertEquals(Severity.SAFE, severity(FileFacts("facture.pdf", pdf)))
    }

    @Test fun `un programme Windows deguise en pdf est critique`() {
        val f = FileHeuristics.analyze(FileFacts("facture.pdf", exe))
        assertTrue(f.any { "prétend" in it.title })
        assertEquals(Severity.CRITICAL, FileHeuristics.severity(f))
    }

    @Test fun `double extension`() {
        assertTrue(FileHeuristics.analyze(FileFacts("photo.jpg.exe", exe)).any { "truqué" in it.title })
    }

    @Test fun `une photo reste sure`() {
        assertEquals(Severity.SAFE, severity(FileFacts("IMG_2031.png", png)))
    }

    @Test fun `un apk est detecte par son contenu et pas par son nom`() {
        val entries = listOf("AndroidManifest.xml", "classes.dex")
        assertEquals(FileType.APK, FileHeuristics.detectType(zip, entries))
        assertTrue(severity(FileFacts("photo.jpg", zip, zipEntries = entries)) >= Severity.HIGH)
    }

    @Test fun `un apk qui lit les sms et les notifications monte en gravite`() {
        val facts = FileFacts("update.apk", zip, listOf("AndroidManifest.xml", "classes.dex"), permissions = listOf("android.permission.READ_SMS", "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"))
        val findings = FileHeuristics.analyze(facts)
        assertTrue(findings.any { "accès sensibles" in it.title && "SMS" in it.detail && "notifications" in it.detail })
        assertEquals(Severity.CRITICAL, FileHeuristics.severity(findings))
    }

    @Test fun `un document office avec macros`() {
        val entries = listOf("[Content_Types].xml", "word/vbaProject.bin")
        assertTrue(FileHeuristics.analyze(FileFacts("cv.docx", zip, entries)).any { "macros" in it.title })
    }

    @Test fun `un pdf qui lance un programme`() {
        val f = FileHeuristics.analyze(FileFacts("a.pdf", pdf, pdfTokens = setOf("/Launch", "/JavaScript")))
        assertTrue(FileHeuristics.severity(f) >= Severity.HIGH)
    }

    @Test fun `un zip de documents est neutre mais un zip avec un exe ne l est pas`() {
        assertEquals(Severity.SAFE, severity(FileFacts("photos.zip", zip, listOf("a.jpg", "b.jpg"))))
        assertTrue(severity(FileFacts("photos.zip", zip, listOf("a.jpg", "installer.exe"))) >= Severity.MEDIUM)
    }

    @Test fun `un fichier texte`() {
        assertEquals(FileType.TEXT, FileHeuristics.detectType("Bonjour, voici la liste.\n".toByteArray()))
    }
}
