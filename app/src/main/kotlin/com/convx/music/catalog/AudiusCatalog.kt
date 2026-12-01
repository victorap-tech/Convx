package com.convx.music.catalog

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/** Audius REST API: only tracks the provider makes available for public streaming. */
internal object AudiusCatalog {
    private const val BASE = "https://api.audius.co/v1"
    private val validId = Regex("[A-Za-z0-9]{1,64}")
    private val streamPattern = Regex("https://api\\.audius\\.co/v1/tracks/[A-Za-z0-9]{1,64}/stream")
    data class Track(val id: String, val title: String, val artist: String, val duration: Int,
        val artwork: String?, val permalink: String?, val explicit: Boolean) {
        val streamUrl: String get() = "$BASE/tracks/$id/stream"
    }
    fun isStreamUrl(value: String): Boolean = streamPattern.matches(value)
    fun isPublicStream(available: Boolean, streamable: Boolean, gated: Boolean, restricted: Boolean): Boolean =
        available && streamable && !gated && !restricted

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS).build()

    suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        val q = query.trim().take(120)
        val url = (if (q.isEmpty()) "$BASE/tracks/trending" else "$BASE/tracks/search").toHttpUrl()
            .newBuilder().apply {
                if (q.isNotEmpty()) addQueryParameter("query", q)
                addQueryParameter("limit", "40")
            }.build()
        val request = Request.Builder().url(url)
            .header("User-Agent", "ConvxAudius/1.0 (https://github.com/victorap-tech/Convx)")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Audius HTTP ${response.code}" }
            val json = JSONObject(response.body?.string() ?: error("Empty Audius response"))
            val array = json.optJSONArray("data") ?: error("Invalid Audius catalog response")
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    if (!validId.matches(id)) continue
                    val restricted = item.optBoolean("is_unlisted") || item.optBoolean("is_delete") ||
                        item.optBoolean("is_scheduled_release") ||
                        (item.optJSONArray("allowed_api_keys")?.length() ?: 0) > 0 ||
                        (item.optJSONArray("access_authorities")?.length() ?: 0) > 0 ||
                        item.optJSONObject("access")?.optBoolean("stream", true) == false
                    if (!isPublicStream(item.optBoolean("is_available", true),
                        item.optBoolean("is_streamable", true), item.optBoolean("is_stream_gated"), restricted)) continue
                    val title = item.optString("title").trim()
                    if (title.isBlank()) continue
                    val artwork = item.optJSONObject("artwork")?.optString("480x480")
                        ?.takeIf { it.startsWith("https://") }
                    val permalink = item.optString("permalink").takeIf { it.startsWith("/") && !it.startsWith("//") }
                        ?.let { "https://audius.co$it" }
                    add(Track(id, title, item.optJSONObject("user")?.optString("name").orEmpty().ifBlank { "Audius" },
                        item.optInt("duration", -1), artwork, permalink, item.optBoolean("is_explicit")))
                }
            }.distinctBy { it.id }
        }
    }
}
