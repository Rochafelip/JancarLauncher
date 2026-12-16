package com.rocha.jancarlauncher.obd

import org.junit.Assert.*
import org.junit.Test

class SensorGroupsTest {
    private fun known(vararg pids: Int) = pids.map { PidCatalog.find(it)!! }

    @Test fun everyCatalogPid_hasAGroup() {
        PidCatalog.all.forEach { assertNotNull(SensorGroups.groupOf(it.pid)) }
    }

    @Test fun keyPids_areNotRepeatedInGroups() {
        val p = SensorGroups.plan(PidCatalog.all)
        val inGroups = p.groups.values.flatten().map { it.pid }.toSet()
        assertTrue(p.keys.none { it.pid in inGroups })
        assertEquals(PidCatalog.all.size, p.keys.size + inGroups.size)
    }

    @Test fun plan_withAllSensors_hasSixKeysInOrder() {
        val p = SensorGroups.plan(PidCatalog.all)
        assertEquals(listOf(0x0C, 0x0D, 0x05, 0x42, 0x04, 0x49), p.keys.map { it.pid })
    }

    @Test fun plan_withOnlyThree_hasThreeKeysAndNoEmptyGroup() {
        val p = SensorGroups.plan(known(0x0C, 0x0D, 0x5C))
        assertEquals(listOf(0x0C, 0x0D), p.keys.map { it.pid })
        assertEquals(mapOf(SensorGroup.Motor to listOf(0x5C)), p.groups.mapValues { e -> e.value.map { it.pid } })
    }

    @Test fun plan_empty_isEmpty() {
        val p = SensorGroups.plan(emptyList())
        assertTrue(p.keys.isEmpty() && p.groups.isEmpty())
    }

    @Test fun throttle_fallsBackToBodyWhenNoPedal() {
        val p = SensorGroups.plan(known(0x0C, 0x11, 0x45))
        assertEquals(listOf(0x0C, 0x11), p.keys.map { it.pid })
        assertEquals(listOf(0x45), p.groups.getValue(SensorGroup.Acelerador).map { it.pid })
    }

    @Test fun groupsKeepPidOrder() {
        val p = SensorGroups.plan(known(0x10, 0x0B, 0x33, 0x0F))
        assertEquals(listOf(0x0B, 0x0F, 0x10, 0x33), p.groups.getValue(SensorGroup.Ar).map { it.pid })
    }
}
