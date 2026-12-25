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

class SettingsPagesTest {
    @org.junit.Test fun umaAbaPorGrupo() {
        val pages = SettingsLayout.pages(listOf(true, false, false, true, false, true, false, false))
        org.junit.Assert.assertEquals(
            listOf(SettingsPage(0, listOf(1, 2)), SettingsPage(3, listOf(4)), SettingsPage(5, listOf(6, 7))),
            pages,
        )
    }

    @org.junit.Test fun cartoesAntesDoPrimeiroGrupoViramAbaSemTitulo() {
        org.junit.Assert.assertEquals(listOf(SettingsPage(null, listOf(0)), SettingsPage(1, listOf(2))), SettingsLayout.pages(listOf(false, true, false)))
    }

    @org.junit.Test fun grupoVazioNaoViraAba() = org.junit.Assert.assertEquals(listOf(SettingsPage(1, listOf(2))), SettingsLayout.pages(listOf(true, true, false)))

    @org.junit.Test fun umCartaoUsaALarguraToda() {
        org.junit.Assert.assertEquals(1, SettingsLayout.columnsFor(900f, 1))
        org.junit.Assert.assertEquals(2, SettingsLayout.columnsFor(900f, 3))
        org.junit.Assert.assertEquals(1, SettingsLayout.columnsFor(600f, 3))
    }
}
