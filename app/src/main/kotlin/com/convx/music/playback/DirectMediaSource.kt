package com.convx.music.playback

import com.convx.storage.domain.NetworkMediaUri
import com.convx.music.catalog.CommonsCatalog
import com.convx.music.catalog.AudiusCatalog

/** Media that can reach the data-source chain without resolving a YouTube video ID. */
internal fun isDirectMediaSource(mediaId: String): Boolean =
    mediaId.startsWith("content://") || mediaId.startsWith("file://") || mediaId.startsWith("/storage/") ||
        mediaId.startsWith(NetworkMediaUri.Scheme + "://") || CommonsCatalog.isAudioUrl(mediaId) || AudiusCatalog.isStreamUrl(mediaId)
