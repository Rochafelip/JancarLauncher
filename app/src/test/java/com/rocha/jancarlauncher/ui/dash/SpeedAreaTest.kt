package com.rocha.jancarlauncher.ui.dash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedAreaTest {
    @Test fun roomy_keepsFullSizeAndGearBelow() {
        val a = SpeedArea.of(areaDp = 284f, cards = false)
        assertEquals(156, a.speedSp)
        assertFalse(a.gearBeside)
    }

    @Test fun grande_noStrip_keepsFullSize() {
        // Grande sem faixa: a faixa do meio mede ~219 dp (emulador); 156 sp + 64 dp da marcha cortavam a marcha embaixo,
        // então o número cede a folga de 8 dp: 219 - 64 - 8 = 147 (e com folga de sobra segue 156).
        assertEquals(147, SpeedArea.of(areaDp = 219f, cards = false).speedSp)
        assertEquals(156, SpeedArea.of(areaDp = 240f, cards = false).speedSp)
    }

    @Test fun cards_reserveTheCardMargin() {
        assertEquals(135, SpeedArea.of(areaDp = 227f, cards = true).speedSp)
    }

    @Test fun extraWithStrip_putsKmhAndGearBesideTheNumber() {
        // Extra com faixa de aviso/SHIFT: ~73 dp. km/h e marcha ao lado do número, nunca sob a faixa.
        val a = SpeedArea.of(areaDp = 73f, cards = false)
        assertTrue(a.gearBeside)
        assertEquals(65, a.speedSp)
    }

    @Test fun cards_besideAlsoReservesTheCardMargin() {
        // Extra em cartões (tema claro de Tocando e Carro): sem descontar a margem, o número era cortado pelo cartão.
        val a = SpeedArea.of(areaDp = 100f, cards = true)
        assertTrue(a.gearBeside)
        assertEquals(72, a.speedSp)
    }

    @Test fun neverBelowTheFloor() {
        assertEquals(56, SpeedArea.of(areaDp = 20f, cards = false).speedSp)
    }
}

class RpmAreaTest {
    @Test fun heightLimitsWhenColumnIsWide() {
        assertEquals(84, RpmArea.sp(areaDp = 207f, colWidthDp = 300f, cards = false))   // 207 - 44 = 163 → teto de 84
        assertEquals(60, RpmArea.sp(areaDp = 104f, colWidthDp = 300f, cards = false))   // 104 - 44
    }

    @Test fun widthLimitsWhenColumnIsNarrow() {
        assertEquals(72, RpmArea.sp(areaDp = 207f, colWidthDp = 198f, cards = false))   // 198 / 2.75
        assertEquals(40, RpmArea.sp(areaDp = 207f, colWidthDp = 110f, cards = false))   // 110 / 2.75 = 40
    }

    @Test fun neverBelowFloorAndCardsCostMargin() {
        assertEquals(32, RpmArea.sp(areaDp = 30f, colWidthDp = 50f, cards = false))
        assertEquals(40, RpmArea.sp(areaDp = 90f, colWidthDp = 300f, cards = true))     // 90 - 44 - 20 = 26 → piso 40 pela altura, largura folgada
    }
}

class ConsumptionSizeTest {
    @Test fun compactBelow200() {
        assertTrue(ConsumptionSize.compact(199f))
        assertFalse(ConsumptionSize.compact(200f))
    }
}
