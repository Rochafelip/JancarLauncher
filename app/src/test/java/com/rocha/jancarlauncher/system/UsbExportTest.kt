package com.rocha.jancarlauncher.system

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UsbExportTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun volumes_skipsSelfAndEmulatedAndFiles() {
        val st = tmp.newFolder("storage")
        File(st, "self").mkdir(); File(st, "emulated").mkdir(); File(st, "ABCD-1234").mkdir(); File(st, "arquivo.txt").writeText("x")
        assertEquals(listOf("ABCD-1234"), UsbExport.volumes(st).map { it.name })
    }

    @Test fun volumes_missingStorageIsEmpty() = assertTrue(UsbExport.volumes(File(tmp.root, "nao-existe")).isEmpty())

    @Test fun save_writesInFolderOnFirstWritableTarget() {
        val bad = File(tmp.newFile("arquivo"), "JancarLauncher")           // pai é arquivo: não dá para criar a pasta
        val good = File(tmp.newFolder("usb"), "JancarLauncher")
        val r = UsbExport.save(listOf(bad, good), tmp.newFolder("app"), "a.csv", "conteudo")
        assertTrue(r is Saved.Usb)
        assertEquals("conteudo", File(good, "a.csv").readText())
    }

    @Test fun save_withoutUsbFallsBackToApp() {
        val app = tmp.newFolder("app2")
        val r = UsbExport.save(emptyList(), app, "a.csv", "x")
        assertTrue(r is Saved.App)
        assertEquals("x", File(app, "a.csv").readText())
    }

    @Test fun save_failsWhenNothingWorks() {
        val bad = File(tmp.newFile("f2"), "x")
        assertTrue(UsbExport.save(emptyList(), bad, "a.csv", "x") is Saved.Failed)
    }

    @Test fun message_forEachOutcome() {
        val f = File("/storage/X/JancarLauncher/a.csv")
        assertTrue(UsbExport.message(Saved.Usb(f), true).startsWith("Salvo no pendrive"))
        assertTrue(UsbExport.message(Saved.App(f), false).contains("Nenhum pendrive"))
        assertTrue(UsbExport.message(Saved.App(f), true).contains("Não consegui gravar no pendrive"))
        assertTrue(UsbExport.message(Saved.Failed("sem espaço"), false).contains("sem espaço"))
    }
}
