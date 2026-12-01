package com.convx.music.catalog

import org.junit.Assert.*
import org.junit.Test

class CommonsCatalogTest {
    @Test fun onlyCommonsHttpsMediaPaths() {
        assertTrue(CommonsCatalog.isAudioUrl("https://upload.wikimedia.org/wikipedia/commons/a/ab/Example.ogg"))
        assertFalse(CommonsCatalog.isAudioUrl("https://upload.wikimedia.org.evil.invalid/wikipedia/commons/Example.ogg"))
        assertFalse(CommonsCatalog.isAudioUrl("http://upload.wikimedia.org/wikipedia/commons/Example.ogg"))
        assertFalse(CommonsCatalog.isAudioUrl("https://upload.wikimedia.org@evil.invalid/wikipedia/commons/Example.ogg"))
        assertFalse(CommonsCatalog.isAudioUrl("https://upload.wikimedia.org/other/Example.ogg"))
    }
    @Test fun restrictCatalogToPublicDomainOrCC0() {
        assertTrue(CommonsCatalog.isOpenLicense("Public domain"))
        assertTrue(CommonsCatalog.isOpenLicense("CC0 1.0"))
        assertFalse(CommonsCatalog.isOpenLicense("CC BY-SA 4.0"))
        assertFalse(CommonsCatalog.isOpenLicense(""))
    }
}
