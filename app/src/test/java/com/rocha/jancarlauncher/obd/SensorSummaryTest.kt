package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test

class SensorSummaryTest {
    @Test fun alertPids_onlyOutsideLimits() {
        val v = mapOf(0x05 to 99f, 0x0C to 850f, 0x42 to 14f)
        val l = mapOf(0x05 to Limit(null, 85f), 0x0C to Limit(500f, 6000f), 0x42 to Limit(12f, null))
        assertEquals(setOf(0x05), SensorSummary.alertPids(v, l))
    }

    @Test fun alertPids_nullValueIsNotAlert() {
        assertTrue(SensorSummary.alertPids(mapOf(0x05 to null), mapOf(0x05 to Limit(null, 85f))).isEmpty())
    }

    @Test fun alertPids_noLimitIsNotAlert() {
        assertTrue(SensorSummary.alertPids(mapOf(0x05 to 200f), emptyMap()).isEmpty())
    }

    @Test fun statusLine_disconnected() = assertEquals("Adaptador desconectado", SensorSummary.statusLine(false, 30, 2))

    @Test fun statusLine_withAndWithoutAlerts() {
        assertEquals("Conectado · 30 sensores", SensorSummary.statusLine(true, 30, 0))
        assertEquals("Conectado · 30 sensores · 1 em alerta", SensorSummary.statusLine(true, 30, 1))
        assertEquals("Conectado · 1 sensor · 3 em alerta", SensorSummary.statusLine(true, 1, 3))
        assertEquals("Conectado · nenhum sensor numérico", SensorSummary.statusLine(true, 0, 0))
    }

    @Test fun checklist_expandsOnlyWhenSomethingMissing() {
        assertFalse(SensorSummary.checklistExpanded(listOf(Mark.Yes, Mark.Unknown)))
        assertTrue(SensorSummary.checklistExpanded(listOf(Mark.Yes, Mark.No)))
        assertFalse(SensorSummary.checklistExpanded(emptyList()))
    }

    @Test fun filter_groupGone_backToAll() {
        val f: SensorFilter = SensorFilter.Group(SensorGroup.Escape)
        assertEquals(SensorFilter.All, f.valid(setOf(SensorGroup.Motor), 0))
    }

    @Test fun filter_alertsWithoutAlerts_backToAll() {
        assertEquals(SensorFilter.All, SensorFilter.Alerts.valid(setOf(SensorGroup.Motor), 0))
        assertEquals(SensorFilter.Alerts, SensorFilter.Alerts.valid(setOf(SensorGroup.Motor), 2))
    }

    @Test fun filter_validGroup_stays() {
        val f: SensorFilter = SensorFilter.Group(SensorGroup.Motor)
        assertEquals(f, f.valid(setOf(SensorGroup.Motor, SensorGroup.Ar), 0))
    }
}
