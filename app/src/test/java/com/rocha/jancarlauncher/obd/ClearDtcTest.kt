package com.rocha.jancarlauncher.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ClearDtcTest {
    /** Responde por comando; `onClear` diz o que o 04 devolve e muda o estado do "carro". */
    private class Car(
        var clearAnswer: String,
        var confirmed: String = "NO DATA",
        var pending: String = "NO DATA",
        var permanent: String = "NO DATA",
        var mil: String = "410100076500",
        var failOnClear: Boolean = false,
    ) : ElmLink {
        val sent = mutableListOf<String>()
        override fun send(cmd: String, timeoutMs: Long): String {
            sent += cmd
            return when (cmd) {
                "04" -> { if (failOnClear) throw IOException("caiu"); clearAnswer }
                "0101" -> mil
                "03" -> confirmed
                "07" -> pending
                "0A" -> permanent
                else -> "NO DATA"
            }
        }
    }

    private fun run(car: Car) = ClearDtc.run(car, 1L, settleMs = 0, sleep = {})

    @Test fun cleared() {
        val o = run(Car("44"))
        assertTrue(o is ClearOutcome.Cleared)
    }

    @Test fun stillThere() {
        val o = run(Car("44", confirmed = "430101330000", mil = "410181076500"))
        assertEquals(listOf("P0133"), (o as ClearOutcome.StillThere).codes)
    }

    @Test fun notAccepted() = assertEquals(ClearOutcome.NotAccepted, run(Car("7F0422")))

    @Test fun noAnswerIsNeverCleared() {
        listOf("NO DATA", "", "?").forEach { assertEquals(it, ClearOutcome.NoAnswer, run(Car(it))) }
        assertEquals(ClearOutcome.NoAnswer, run(Car("44", failOnClear = true)))
    }

    @Test fun rereadFailureIsNoAnswer() {
        // 04 positivo, mas a releitura não responde ao 0101 (ignição caiu): não dá para afirmar que apagou.
        assertEquals(ClearOutcome.NoAnswer, run(Car("44", mil = "NO DATA")))
    }

    @Test fun permanentCodesAreIgnored() {
        val o = run(Car("44", permanent = "4A0100420000"))
        assertTrue(o is ClearOutcome.Cleared)
    }

    @Test fun gate() {
        assertTrue(ClearGate.check(false, true, 0f, 0f) is ClearGate.Blocked)
        assertTrue(ClearGate.check(true, false, 0f, 0f) is ClearGate.Blocked)
        assertTrue(ClearGate.check(true, true, 20f, 0f) is ClearGate.Blocked)
        assertTrue(ClearGate.check(true, true, 0f, 900f) is ClearGate.Warn)
        assertEquals(ClearGate.Ok, ClearGate.check(true, true, 0f, 0f))
        assertEquals(ClearGate.Ok, ClearGate.check(true, true, null, null))
    }
}
