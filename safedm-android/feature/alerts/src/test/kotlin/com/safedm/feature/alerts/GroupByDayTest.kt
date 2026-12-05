package com.safedm.feature.alerts

import com.safedm.core.model.Alert
import com.safedm.core.model.MessageSource
import com.safedm.core.model.Severity
import com.safedm.core.model.ThreatCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class GroupByDayTest {
    private fun alert(id: String, at: Long) = Alert(id, MessageSource.SMS, Severity.HIGH, ThreatCategory.UNKNOWN, at, "", "", "", "")

    @Test
    fun `alerts are bucketed by local calendar day, newest first`() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 4, 15, 0, 0) }.timeInMillis
        val hour = 3_600_000L
        val groups = AlertsViewModel.groupByDay(
            listOf(alert("old", now - 60 * hour), alert("today", now - hour), alert("yday", now - 20 * hour)),
            now,
        )
        assertEquals(listOf(DayBucket.TODAY, DayBucket.YESTERDAY, DayBucket.EARLIER), groups.map { it.day })
        assertEquals(listOf("today", "yday", "old"), groups.flatMap { g -> g.alerts.map { it.id } })
    }
}
