package com.convx.music.catalog
import org.junit.Assert.*
import org.junit.Test

class AudiusCatalogTest {
    @Test fun strictStreamEndpoint() {
        assertTrue(AudiusCatalog.isStreamUrl("https://api.audius.co/v1/tracks/Ab12/stream"))
        assertFalse(AudiusCatalog.isStreamUrl("https://api.audius.co.evil.invalid/v1/tracks/Ab12/stream"))
        assertFalse(AudiusCatalog.isStreamUrl("https://api.audius.co/v1/tracks/Ab12/download"))
        assertFalse(AudiusCatalog.isStreamUrl("https://api.audius.co/v1/tracks/../stream"))
    }
    @Test fun publicTracksOnly() {
        assertTrue(AudiusCatalog.isPublicStream(true,true,false,false))
        assertFalse(AudiusCatalog.isPublicStream(false,true,false,false))
        assertFalse(AudiusCatalog.isPublicStream(true,false,false,false))
        assertFalse(AudiusCatalog.isPublicStream(true,true,true,false))
        assertFalse(AudiusCatalog.isPublicStream(true,true,false,true))
    }
}
