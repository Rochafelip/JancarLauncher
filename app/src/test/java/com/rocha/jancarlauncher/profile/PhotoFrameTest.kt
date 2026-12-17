package com.rocha.jancarlauncher.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFrameTest {
    @Test fun transparentPng_isCutout() = assertEquals(PhotoFrame.Frame.Cutout, PhotoFrame.of(true))
    @Test fun opaquePhoto_isCard() = assertEquals(PhotoFrame.Frame.Card, PhotoFrame.of(false))
    @Test fun portraitPhoto_isPortrait() = assertEquals(true, PhotoFrame.isPortrait(1080, 1440))
    @Test fun landscapePhoto_isNotPortrait() = assertEquals(false, PhotoFrame.isPortrait(1024, 576))
    @Test fun nearlySquarePhoto_isNotPortrait() = assertEquals(false, PhotoFrame.isPortrait(1000, 1050))
    @Test fun emptyPhoto_isNotPortrait() = assertEquals(false, PhotoFrame.isPortrait(0, 0))
}
