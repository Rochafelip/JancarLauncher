package com.rocha.jancarlauncher.ui.setup

import org.junit.Assert.*
import org.junit.Test

class SetupFlowTest {
    @Test fun startsAtNome_andNomeCannotBeSkippedOrGoneBackFrom() {
        val f = SetupFlow()
        assertEquals(SetupStep.Nome, f.step)
        assertFalse(f.skip()); assertEquals(SetupStep.Nome, f.step)
        assertFalse(f.back())
    }

    @Test fun skipAdvancesFromFoto() {
        val f = SetupFlow(); f.next()
        assertEquals(SetupStep.Foto, f.step)
        assertTrue(f.skip()); assertEquals(SetupStep.Marcas, f.step)
        assertTrue(f.skip()); assertEquals(SetupStep.Paleta, f.step)
    }

    @Test fun canFinishOnlyAtLastStep() {
        val f = SetupFlow()
        SetupStep.values().dropLast(1).forEach { assertFalse(f.canFinish); assertTrue(f.next()) }
        assertEquals(SetupStep.Permissoes, f.step)
        assertTrue(f.canFinish)
        assertFalse(f.next())
        assertFalse(f.skip())
    }

    @Test fun orderIsNomeFotoMarcasPaleta() {
        assertEquals(
            listOf(SetupStep.Nome, SetupStep.Foto, SetupStep.Marcas, SetupStep.Paleta, SetupStep.Combustivel, SetupStep.Adaptador, SetupStep.Permissoes),
            SetupStep.values().toList(),
        )
    }

    @Test fun canStartAtAnyStep() {
        val f = SetupFlow(SetupStep.Combustivel)
        assertEquals(SetupStep.Combustivel, f.step)
        assertTrue(f.next()); assertEquals(SetupStep.Adaptador, f.step)
    }

    @Test fun backWalksBack() {
        val f = SetupFlow(); f.next(); f.next()
        assertTrue(f.back()); assertEquals(SetupStep.Foto, f.step)
    }
}
