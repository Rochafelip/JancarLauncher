package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class BuiltInProfilesTest {
    @Test fun invalidFilesAreIgnored() {
        val files = mapOf(
            "a.json" to """{"version":1,"id":"a","name":"Carro A","source":"Obd"}""",
            "b.json" to "lixo {{",
        )
        val l = BuiltInProfiles.list({ dir -> if (dir == "profiles") listOf("a.json", "b.json", "x.txt", ".gitkeep") else emptyList() }, { files["${it.removePrefix("profiles/")}"] })
        assertEquals(listOf("a"), l.map { it.id })
    }

    @Test fun listingThatThrows_isEmpty() {
        assertEquals(emptyList<CarProfile>(), BuiltInProfiles.list({ error("sem assets") }, { null }))
    }
}
