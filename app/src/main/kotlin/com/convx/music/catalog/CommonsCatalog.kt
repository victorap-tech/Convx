package com.convx.music.catalog

import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/** Independent, public-domain/CC0 audio catalog; no account or YouTube dependency. */
internal object CommonsCatalog {
    data class Track(val url: String, val title: String, val author: String, val license: String, val source: String)

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    fun isAudioUrl(value: String): Boolean = runCatching {
        val uri = URI(value)
        uri.scheme == "https" && uri.host.equals("upload.wikimedia.org", ignoreCase = true) &&
            uri.userInfo == null && uri.port == -1 && uri.path.startsWith("/wikipedia/commons/")
    }.getOrDefault(false)

    fun isOpenLicense(value: String): Boolean {
        val label = value.trim()
        return label.equals("Public domain", true) || label.equals("CC0", true) ||
            label.equals("CC0 1.0", true)
    }

    suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        val url = "https://commons.wikimedia.org/w/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("generator", "search")
            .addQueryParameter("gsrsearch", query.trim().take(120) + " filetype:audio")
            .addQueryParameter("gsrnamespace", "6")
            .addQueryParameter("gsrlimit", "40")
            .addQueryParameter("prop", "imageinfo")
            .addQueryParameter("iiprop", "url|mime|extmetadata")
            .addQueryParameter("iiextmetadatafilter", "LicenseShortName|Artist")
            .addQueryParameter("format", "json")
            .addQueryParameter("formatversion", "2")
            .build()
        val request = Request.Builder().url(url)
            .header("User-Agent", "ConvxFreeMusic/1.0 (https://github.com/victorap-tech/Convx)")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Catalog HTTP ${response.code}" }
            val json = JSONObject(response.body?.string() ?: error("Empty catalog response"))
            check(!json.has("error")) { "Catalog request failed" }
            val pages = json.optJSONObject("query")?.optJSONArray("pages") ?: return@use emptyList()
            buildList {
                for (i in 0 until pages.length()) {
                    val page = pages.optJSONObject(i) ?: continue
                    val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                    val metadata = info.optJSONObject("extmetadata") ?: continue
                    val license = metadata.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
                    if (!isOpenLicense(license)) continue
                    val mediaUrl = info.optString("url")
                    if (!info.optString("mime").startsWith("audio/") || !isAudioUrl(mediaUrl)) continue
                    val source = info.optString("descriptionurl")
                    if (!source.startsWith("https://commons.wikimedia.org/wiki/File:")) continue
                    val title = page.optString("title").removePrefix("File:").substringBeforeLast('.').replace('_', ' ')
                    val authorHtml = metadata.optJSONObject("Artist")?.optString("value").orEmpty()
                    val author = android.text.Html.fromHtml(authorHtml, android.text.Html.FROM_HTML_MODE_LEGACY)
                        .toString().trim().take(160).ifBlank { "Wikimedia Commons" }
                    add(Track(mediaUrl, title, author, license, source))
                }
            }.distinctBy { it.url }
        }
    }
}
