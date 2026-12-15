package com.rocha.jancarlauncher.obd

import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Qualidade da tabela `assets/obd/dtc_pt.json` (formato t/s/c/v + sy/u opcionais) e cobertura mínima por faixa. */
class DtcAssetTest {
    private val o = JSONObject(File("src/main/assets/obd/dtc_pt.json").readText())
    private val codes = o.keys().asSequence().toList()

    @Test fun everyEntryIsWellFormed() {
        val re = Regex("^[PBCU][0-3][0-9A-F]{3}$")
        for (code in codes) {
            assertTrue(code, re.matches(code))
            val e = o.getJSONObject(code)
            assertTrue(code, e.getString("t").isNotBlank())
            assertTrue(code, e.getString("s") in setOf("baixa", "media", "alta"))
            assertTrue(code, e.getJSONArray("c").length() >= 1)
            assertTrue(code, e.getJSONArray("v").length() >= 1)
            assertTrue(code, e.optString("u", "ok") in setOf("ok", "evite"))
            assertTrue(code, !e.has("sy") || e.getString("sy").isNotBlank())
        }
    }

    @Test fun coverage() {
        fun n(prefix: String) = codes.count { it.startsWith(prefix) }
        assertTrue("P0: ${n("P0")}", n("P0") >= 300)
        assertTrue("P2: ${n("P2")}", n("P2") >= 60)
        assertTrue("U: ${n("U")}", n("U") >= 30)
    }
}
