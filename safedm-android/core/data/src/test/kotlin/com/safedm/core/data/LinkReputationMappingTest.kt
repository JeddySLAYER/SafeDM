package com.safedm.core.data

import com.safedm.core.data.repository.toDomain
import com.safedm.core.domain.OnlineVerdict
import com.safedm.core.domain.SourceState
import com.safedm.core.network.dto.LinkCheckDto
import com.safedm.core.network.dto.LinkSourceDto
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkReputationMappingTest {
    private fun dto(verdict: String, status: String = "CLEAN") = LinkCheckDto(
        url = "https://x.example", verdict = verdict, headline = "h", confidence = 150,
        sources = listOf(LinkSourceDto("VirusTotal", status)),
    )

    @Test fun `un verdict inconnu du serveur ne devient jamais sur`() {
        assertEquals(OnlineVerdict.UNKNOWN, dto("SAFE_FOR_SURE").toDomain().verdict)
    }

    @Test fun `un état de source inconnu devient indisponible`() {
        assertEquals(SourceState.UNAVAILABLE, dto("NO_SIGNAL", "WEIRD").toDomain().sources.single().state)
    }

    @Test fun `la confiance reste entre 0 et 100`() {
        assertEquals(100, dto("DANGEROUS").toDomain().confidence)
    }
}
