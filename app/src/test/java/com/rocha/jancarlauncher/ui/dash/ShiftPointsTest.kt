package com.rocha.jancarlauncher.ui.dash

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class ShiftPointsTest {
    @After fun restore() { DashModel.DriveMode.entries.forEach { ShiftPoints.reset(it) } }

    @Test fun `padrao e o valor de fabrica`() {
        assertEquals(3000, DashModel.DriveMode.Daily.shiftRpm)
        assertEquals(3850, DashModel.DriveMode.Sport.shiftRpm)
    }
    @Test fun `ajuste vale so para o modo e muda o estagio`() {
        ShiftPoints.set(DashModel.DriveMode.Sport, 4500)
        assertEquals(4500, DashModel.DriveMode.Sport.shiftRpm)
        assertEquals(3000, DashModel.DriveMode.Daily.shiftRpm)
        assertEquals(DashModel.ShiftStage.None, DashModel.shiftStage(3900f, DashModel.DriveMode.Sport))
        assertEquals(DashModel.ShiftStage.Near, DashModel.shiftStage(4100f, DashModel.DriveMode.Sport))
        assertEquals(DashModel.ShiftStage.Shift, DashModel.shiftStage(4500f, DashModel.DriveMode.Sport))
    }
    @Test fun `limita a faixa`() {
        assertEquals(2000, ShiftPoints.clamp(500))
        assertEquals(6500, ShiftPoints.clamp(9000))
        assertEquals(3950, ShiftPoints.step(3850, 100))
        assertEquals(2000, ShiftPoints.step(2000, -100))
        assertEquals(3100, ShiftPoints.step(3000, 100))
    }
    @Test fun `reset volta ao padrao`() {
        ShiftPoints.set(DashModel.DriveMode.Daily, 4000)
        ShiftPoints.reset(DashModel.DriveMode.Daily)
        assertEquals(3000, DashModel.DriveMode.Daily.shiftRpm)
    }
}
