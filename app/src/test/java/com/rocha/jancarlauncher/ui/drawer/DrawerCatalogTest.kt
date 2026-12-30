package com.rocha.jancarlauncher.ui.drawer

import com.rocha.jancarlauncher.launch.AppTargets
import com.rocha.jancarlauncher.launch.Kind
import com.rocha.jancarlauncher.launch.PackageGateway
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerCatalogTest {
    private class FakeGateway(
        private val installed: Set<String> = emptySet(),
        private val disabled: Set<String> = emptySet(),
    ) : PackageGateway {
        override fun isInstalled(pkg: String) = pkg in installed
        override fun isEnabled(pkg: String) = pkg !in disabled
    }

    private fun entry(id: String) = DrawerCatalog.entries.first { it.id == id }

    @Test fun hasFifteenEntries_inPreviewOrder() {
        // Vídeo e Chamadas vieram da Home; o bloco deles hoje é o YouTube.
        assertEquals(
            listOf("VLC", "YouTube", "F-Droid", "Lightning", "Galeria", "Vídeo", "Arquivos", "Música BT", "Telefone", "EQ", "Veículo", "Scrcpy", "OBD-II", "Jogos", "NFSU2"),
            DrawerCatalog.entries.map { it.name },
        )
    }

    @Test fun tags_matchPreview() {
        val apps = listOf("vlc", "youtube", "fdroid", "lightning", "scrcpy", "obd", "retroarch")
        val system = listOf("gallery", "video", "files", "bt_music", "calls", "eq", "vehicle")
        assertTrue(apps.all { entry(it).tag == Kind.App })
        assertTrue(system.all { entry(it).tag == Kind.System })
    }

    @Test fun nfsu2_opensTheSiteInTheBrowser_andIsAlwaysAvailable() {
        assertEquals("https://nfsu2.xyz/", entry("nfsu2").url)
        assertTrue(DrawerCatalog.isAvailable(entry("nfsu2"), FakeGateway()))
    }

    @Test fun youtube_withoutNewPipe_opensTheMobileSite() {
        val e = entry("youtube")
        assertTrue(DrawerCatalog.isAvailable(e, FakeGateway()))
        assertEquals("https://m.youtube.com/", DrawerCatalog.resolved(e, FakeGateway()).url)
        // O navegador não conta como app instalado.
        assertEquals(0, DrawerCatalog.installedCount(FakeGateway()))
    }

    @Test fun youtube_disabledNewPipe_opensTheMobileSite() {
        val gateway = FakeGateway(installed = setOf("org.schabi.newpipe"), disabled = setOf("org.schabi.newpipe"))
        assertEquals("https://m.youtube.com/", DrawerCatalog.resolved(entry("youtube"), gateway).url)
    }

    @Test fun youtube_withNewPipe_opensTheApp() {
        val resolved = DrawerCatalog.resolved(entry("youtube"), FakeGateway(installed = setOf("org.schabi.newpipe")))
        assertEquals("org.schabi.newpipe", resolved.target?.pkg)
        assertEquals(null, resolved.url)
    }

    @Test fun factoryEntry_opensTheOriginalCentralLauncher() {
        assertEquals("com.android.launcher3", DrawerCatalog.factory.target?.pkg)
        assertEquals("com.jancar.launcher.act.ActLauncher", DrawerCatalog.factory.target?.activityClass)
    }

    @Test fun idsAreUnique() = assertEquals(15, DrawerCatalog.entries.map { it.id }.toSet().size)

    @Test fun videoEntry_opensJancarVideo() = assertEquals(AppTargets.VIDEO, entry("video").target)

    @Test fun callsEntry_opensTheBluetoothPhone() = assertEquals(AppTargets.CALLS, entry("calls").target)

    @Test fun knownPackages_areConfigured() {
        assertEquals("org.videolan.vlc", entry("vlc").target?.pkg)
        assertEquals("org.schabi.newpipe", entry("youtube").target?.pkg)
        assertEquals("org.fdroid.fdroid", entry("fdroid").target?.pkg)
        assertEquals("acr.browser.lightning", entry("lightning").target?.pkg)
    }

    @Test fun noBluetoothEntry_theHomeAlreadyHasTheShortcut() = assertTrue(DrawerCatalog.entries.none { it.id == "bluetooth" })

    @Test fun unconfiguredEntry_isNotAvailable() {
        assertFalse(DrawerCatalog.isAvailable(entry("scrcpy"), FakeGateway(installed = setOf("anything"))))
    }

    @Test fun installedEntry_isAvailable_missingOrDisabledIsNot() {
        val vlc = entry("vlc")
        assertTrue(DrawerCatalog.isAvailable(vlc, FakeGateway(installed = setOf("org.videolan.vlc"))))
        assertFalse(DrawerCatalog.isAvailable(vlc, FakeGateway()))
        assertFalse(DrawerCatalog.isAvailable(vlc, FakeGateway(installed = setOf("org.videolan.vlc"), disabled = setOf("org.videolan.vlc"))))
    }

    @Test fun installedLabel_usesSingularAndPlural() {
        assertEquals("0 apps instalados", DrawerCatalog.installedLabel(0))
        assertEquals("1 app instalado", DrawerCatalog.installedLabel(1))
        assertEquals("12 apps instalados", DrawerCatalog.installedLabel(12))
    }

    @Test fun installedCount_countsOnlyAvailableEntries() {
        val gateway = FakeGateway(installed = setOf("org.videolan.vlc", "org.schabi.newpipe"))
        // VLC + NewPipe
        assertEquals(2, DrawerCatalog.installedCount(gateway))
    }

    @Test fun retroArch_acceptsThe32BitPackage() {
        val e = entry("retroarch")
        val g = FakeGateway(installed = setOf("com.retroarch.ra32"))
        assertTrue(DrawerCatalog.isAvailable(e, g))
        assertEquals("com.retroarch.ra32", DrawerCatalog.resolved(e, g).target?.pkg)
    }

    @Test fun retroArch_missingStaysOnMainPackage() {
        val e = entry("retroarch")
        assertFalse(DrawerCatalog.isAvailable(e, FakeGateway()))
        assertEquals("com.retroarch", DrawerCatalog.resolved(e, FakeGateway()).target?.pkg)
    }
}
