package com.safedm.monitoring

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidCrashReportsTest {
    @Test
    fun `le rapport dit où, jamais le texte de l'erreur`() {
        val report = AndroidCrashReports.format(IllegalStateException("Maman envoie le code 1234", RuntimeException("secret")), "2.0.0", "now")
        assertTrue("IllegalStateException" in report && "RuntimeException" in report && "AndroidCrashReportsTest" in report)
        assertFalse("1234" in report || "secret" in report)
    }
}
