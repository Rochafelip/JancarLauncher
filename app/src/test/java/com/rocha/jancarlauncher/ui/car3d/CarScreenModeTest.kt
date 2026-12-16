package com.rocha.jancarlauncher.ui.car3d

import com.rocha.jancarlauncher.profile.CarProfile
import com.rocha.jancarlauncher.profile.DataSource
import com.rocha.jancarlauncher.profile.ProfileMigration
import org.junit.Assert.assertEquals
import org.junit.Test

class CarScreenModeTest {
    private fun p(name: String) = CarProfile("x", name, null, null, null, null, null, null, null, false, DataSource.Obd, false)

    @Test fun foxProfile_isFox() = assertEquals(CarScreenMode.Fox, CarScreenMode.of(ProfileMigration.foxProfile()))
    @Test fun otherProfile_isGeneric() = assertEquals(CarScreenMode.Generic, CarScreenMode.of(p("Meu Gol")))
    @Test fun noProfile_isGeneric() = assertEquals(CarScreenMode.Generic, CarScreenMode.of(null))
    @Test fun title_usesProfileNameUppercase() = assertEquals("MEU GOL", CarScreenMode.title(p("Meu Gol")))
    @Test fun title_foxStaysFox() = assertEquals("FOX", CarScreenMode.title(ProfileMigration.foxProfile()))
    @Test fun title_noProfile() = assertEquals("CARRO", CarScreenMode.title(null))
}
