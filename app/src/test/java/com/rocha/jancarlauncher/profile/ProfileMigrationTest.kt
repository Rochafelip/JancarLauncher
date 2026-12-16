package com.rocha.jancarlauncher.profile

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import com.rocha.jancarlauncher.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toPath
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProfileMigrationTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var scope: CoroutineScope
    private lateinit var settings: SettingsStore
    private lateinit var store: ProfileStore

    @Before fun setUp() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(tmp.root, "s.preferences_pb").absolutePath.toPath()
        }
        settings = SettingsStore(PreferenceDataStoreFactory.create(storage = storage, scope = scope))
        store = ProfileStore(File(tmp.root, "profile"))
    }

    @After fun tearDown() { scope.cancel() }

    @Test fun foxProfile_keepsCurrentThemes() {
        val f = ProfileMigration.foxProfile()
        assertNull(f.palette)
        assertEquals("fox", f.id)
        assertEquals(DataSource.CanRaisePq, f.source)
        assertTrue(f.hasPaintMask && f.flex)
        assertEquals("asset:home_wallpaper", f.photo)
    }

    @Test fun existingInstall_getsFoxAndActive() = runBlocking {
        settings.setHomeLayout("Grade")
        ProfileMigration.runOnce(store, settings)
        assertEquals("fox", store.load("fox")?.id)
        assertEquals("fox", settings.activeProfileId.first())
    }

    @Test fun secondRun_doesNotOverwriteEdits() = runBlocking {
        settings.setHomeLayout("Grade")
        ProfileMigration.runOnce(store, settings)
        store.save(store.load("fox")!!.copy(name = "Meu Fox"))
        ProfileMigration.runOnce(store, settings)
        assertEquals("Meu Fox", store.load("fox")!!.name)
        assertEquals(1, store.list().size)
    }

    @Test fun existingInstall_safeModeOff_whenNeverChosen() = runBlocking {
        settings.setHomeLayout("Grade")
        ProfileMigration.runOnce(store, settings)
        assertFalse(settings.aaSafeMode.first())
    }

    @Test fun existingInstall_keepsExplicitSafeModeChoice() = runBlocking {
        settings.setHomeLayout("Grade")
        settings.setAaSafeMode(true)
        ProfileMigration.runOnce(store, settings)
        assertTrue(settings.aaSafeMode.first())
    }

    @Test fun cleanInstall_safeModeStaysOn() = runBlocking {
        ProfileMigration.runOnce(store, settings)
        assertTrue(settings.aaSafeMode.first())
    }

    @Test fun cleanInstall_isNotMigrated() = runBlocking {
        ProfileMigration.runOnce(store, settings)
        assertTrue(store.list().isEmpty())
        assertNull(settings.activeProfileId.first())
    }
}
