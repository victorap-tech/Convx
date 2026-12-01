package com.convx.music.utils

import java.io.IOException

/** A provider has explicitly asked the listener to verify their session. */
internal class ProviderPlaybackDenied : IOException("Provider requires account verification in the official service.") {
    companion object {
        fun isVerificationRequired(reason: String?): Boolean {
            if (reason.isNullOrBlank()) return false
            return listOf(
                "confirm you're not a bot",
                "confirm you’re not a bot",
                "confirm you are not a bot",
                "confirmar que no eres un bot",
                "confirmar que no sos un bot",
                "confirma que no eres un bot",
            ).any { reason.contains(it, ignoreCase = true) }
        }

        fun find(error: Throwable?): ProviderPlaybackDenied? =
            generateSequence(error) { it.cause }.take(16).filterIsInstance<ProviderPlaybackDenied>().firstOrNull()
    }
}
