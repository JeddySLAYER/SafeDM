package com.safedm.feature.verify.qr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrPayloadTest {
    @Test fun `un lien part tel quel à l'analyse`() {
        val p = QrPayload.classify(" https://example.com/login ")!!
        assertEquals(QrPayloadType.URL, p.type)
        assertEquals("https://example.com/login", p.content)
    }

    @Test fun `www est complété en https`() {
        assertEquals("https://www.flooz.tg", QrPayload.classify("www.flooz.tg")!!.content)
    }

    @Test fun `reconnaît les contenus qui ne sont pas des liens sans les exécuter`() {
        assertEquals(QrPayloadType.WIFI, QrPayload.classify("WIFI:T:WPA;S:Home;P:secret;;")!!.type)
        assertEquals(QrPayloadType.SMS, QrPayload.classify("SMSTO:+22890000000:code")!!.type)
        assertEquals(QrPayloadType.PHONE, QrPayload.classify("tel:+22890000000")!!.type)
        assertEquals(QrPayloadType.TEXT, QrPayload.classify("hello SafeDM")!!.type)
    }

    @Test fun `un QR vide n'est pas analysé`() {
        assertNull(QrPayload.classify("   "))
    }
}
