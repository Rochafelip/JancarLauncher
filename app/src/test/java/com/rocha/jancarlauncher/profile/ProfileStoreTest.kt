package com.rocha.jancarlauncher.profile

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProfileStoreTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun store() = ProfileStore(File(tmp.root, "profile"))

    private val full = CarProfile(
        id = "fox", name = "Fox", brand = "VW", model = "Fox", year = 2012,
        photo = "file:foto.jpg", palette = Palette(0xFF112233.toInt(), 0xFF000000.toInt(), 0xFFFF8800.toInt()),
        tankLiters = 55f, displacementL = 1.6f, flex = true, source = DataSource.CanRaisePq, hasPaintMask = true,
    )

    @Test fun roundTrip_full() {
        val s = store(); s.save(full)
        assertEquals(full, s.load("fox"))
    }

    @Test fun roundTrip_keepsCluster() {
        val p = full.copy(cluster = com.rocha.jancarlauncher.ui.car3d.ClusterScale(9, 7f, 240))
        val s = store(); s.save(p)
        assertEquals(p, s.load("fox"))
    }

    @Test fun oldFile_withoutCluster_isFox() {
        val s = store()
        val p = s.parse("""{"id":"old","name":"Velho","source":"Obd","version":1}""")!!
        assertEquals(com.rocha.jancarlauncher.ui.car3d.ClusterScale.FOX, p.cluster)
    }

    @Test fun roundTrip_keepsMarkers() {
        val m = com.rocha.jancarlauncher.ui.car3d.CarMarkers(
            head = androidx.compose.ui.geometry.Offset(0.2f, 0.5f), fog = null, turnLeft = null, turnRight = null,
            doors = mapOf(com.rocha.jancarlauncher.ui.car3d.CarPhoto.Door.Trunk to androidx.compose.ui.geometry.Offset(0.9f, 0.4f)),
        )
        val p = full.copy(markers = m)
        val s = store(); s.save(p)
        assertEquals(p, s.load("fox"))
    }

    @Test fun oldFile_withoutMarkers_isNull() {
        val p = store().parse("""{"id":"old","name":"Velho","source":"Obd","version":1}""")!!
        assertNull(p.markers)
    }

    @Test fun roundTrip_minimal() {
        val p = CarProfile("a", "A", null, null, null, null, null, null, null, false, DataSource.Obd, false)
        val s = store(); s.save(p)
        assertEquals(p, s.load("a"))
    }

    @Test fun badFiles_areNullAndListIgnoresThem() {
        val s = store(); s.save(full)
        val dir = File(tmp.root, "profile")
        File(dir, "profile-bad.json").writeText("{nao é json")
        File(dir, "profile-empty.json").writeText("")
        File(dir, "profile-future.json").writeText("""{"id":"future","name":"F","source":"Obd","version":99}""")
        assertNull(s.load("bad")); assertNull(s.load("empty")); assertNull(s.load("future"))
        assertEquals(listOf("fox"), s.list().map { it.id })
    }

    @Test fun missing_isNull_andListOnMissingDirIsEmpty() {
        assertNull(store().load("nada"))
        assertTrue(store().list().isEmpty())
    }

    @Test fun idWithDotDot_doesNotEscape() {
        val s = store()
        s.save(full.copy(id = "../evil"))
        assertFalse(File(tmp.root, "evil.json").exists())
        assertFalse(tmp.root.walkTopDown().any { it.name.contains("evil") && it.parentFile?.name != "profile" })
        assertNull(s.load("../../etc"))
    }
}
