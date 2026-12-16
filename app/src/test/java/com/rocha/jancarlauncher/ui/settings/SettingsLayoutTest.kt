package com.rocha.jancarlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsLayoutTest {
    @Test fun twoColumnsFrom720dp() {
        assertEquals(1, SettingsLayout.columns(719f))
        assertEquals(2, SettingsLayout.columns(720f))
    }

    @Test fun groupHeadersTakeAWholeRowAndCardsPair() {
        // grupo, 3 cartões, grupo, 1 cartão
        val isGroup = listOf(true, false, false, false, true, false)
        assertEquals(listOf(listOf(0), listOf(1, 2), listOf(3), listOf(4), listOf(5)), SettingsLayout.rows(isGroup, 2))
    }

    @Test fun oneColumnKeepsEveryItemAlone() {
        val isGroup = listOf(true, false, false)
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), SettingsLayout.rows(isGroup, 1))
    }

    @Test fun emptyAndSingle() {
        assertEquals(emptyList<List<Int>>(), SettingsLayout.rows(emptyList(), 2))
        assertEquals(listOf(listOf(0)), SettingsLayout.rows(listOf(false), 2))
    }
}
