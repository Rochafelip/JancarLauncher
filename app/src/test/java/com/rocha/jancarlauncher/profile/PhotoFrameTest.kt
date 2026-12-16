package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFrameTest {
    @Test fun transparentPng_isCutout() = assertEquals(PhotoFrame.Frame.Cutout, PhotoFrame.of(true))
    @Test fun opaquePhoto_isCard() = assertEquals(PhotoFrame.Frame.Card, PhotoFrame.of(false))
}
