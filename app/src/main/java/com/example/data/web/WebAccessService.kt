package com.example.data.web

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

private const val TAG = "WebAccessService"
private const val CONNECT_TIMEOUT_MS = 5500
private const val READ_TIMEOUT_MS = 6500
private const val USER_AGENT = "LunarAI/1.0 (Android; Mobile Assistant)"

data class WebSearchResult(
    val title: String,
    val snippet: String,
    val url: String,
)

data class WebImageResult(
    val title: String,
    val imageUrl: String,
    val sourceUrl: String,
)

data class WebPageSummary(
    val url: String,
    val title: String,
    val textPreview: String,
)

/**
 * Live internet lookup & verified online image search helper using public HTTPS endpoints
 * (DuckDuckGo, Wikipedia, Wikimedia Commons, Openverse, and direct URL text extraction).
 */
class WebAccessService {

    private val urlRegex = Regex("https?://[^\\s\\)\\]>\"']+")
    private val imageIntentRegex = Regex(
        pattern = "(?i)\\b(?:send|show|give|find|get|pull\\s+up|search|fetch|display)\\b[^.?!\\n]{0,36}\\b(?:a\\s+|an\\s+|some\\s+|me\\s+)?(?:pic|pics|picture|pictures|photo|photos|image|images|wallpaper|gif)\\b(?:\\s+(?:of|for|about|showing|with))?\\s*(.+)"
    )
    private val directImagePrefixRegex = Regex(
        pattern = "(?i)^(?:pic|pics|picture|pictures|photo|photos|image|images)\\s+(?:of|for)\\s+(.+)"
    )
    private val webSearchKeywords = listOf(
        "search", "look up", "lookup", "google", "online", "internet", "web",
        "latest", "news", "today", "yesterday", "right now", "current", "currently",
        "weather", "forecast", "price", "stock", "score", "who won", "release date",
        "2025", "2026", "website", "link", "url", "trending", "live",
    )

    fun extractUrls(text: String): List<String> = urlRegex.findAll(text)
        .map { it.value.trimEnd('.', ',', ';', '!', '?') }
        .distinct()
        .take(2)
        .toList()

    fun shouldAutoWebSearch(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return webSearchKeywords.any { kw -> kw in lower }
    }

    fun extractAutoImageQuery(prompt: String): String? {
        val trimmed = prompt.trim()
        val m1 = imageIntentRegex.find(trimmed)
        val raw = m1?.groupValues?.getOrNull(1)
            ?: directImagePrefixRegex.find(trimmed)?.groupValues?.getOrNull(1)
            ?: return null
        val cleaned = raw
            .replace(Regex("(?i)\\b(from\\s+(the\\s+)?(online|internet|web)|online|please|pls|right\\s+now|for\\s+me)\\b"), "")
            .trim(' ', '.', '?', '!', ',', '"', '\'')
        return cleaned.takeIf { it.length >= 2 }
    }

    suspend fun searchWeb(query: String, limit: Int = 5): List<WebSearchResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().take(160)
        if (cleanQuery.isBlank()) return@withContext emptyList()

        coroutineScope {
            val ddgDeferred = async { fetchDuckDuckGoHtml(cleanQuery, limit) }
            val wikiDeferred = async { fetchWikipediaSummaries(cleanQuery, 3) }
            val instantDeferred = async { fetchDuckDuckGoInstant(cleanQuery) }

            val combined = mutableListOf<WebSearchResult>()
            instantDeferred.await()?.let { combined.add(it) }
            combined.addAll(ddgDeferred.await())
            combined.addAll(wikiDeferred.await())

            combined
                .distinctBy { it.url.ifBlank { it.title } }
                .take(limit)
        }
    }

    suspend fun searchImages(query: String, limit: Int = 3): List<WebImageResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().take(120)
        if (cleanQuery.isBlank()) return@withContext emptyList()

        coroutineScope {
            val wikiDeferred = async { fetchWikipediaImages(cleanQuery, limit + 1) }
            val commonsDeferred = async { fetchWikimediaCommonsImages(cleanQuery, limit + 2) }
            val openverseDeferred = async { fetchOpenverseImages(cleanQuery, limit + 1) }

            val merged = mutableListOf<WebImageResult>()
            merged.addAll(wikiDeferred.await())
            merged.addAll(openverseDeferred.await())
            merged.addAll(commonsDeferred.await())

            merged
                .filter { it.imageUrl.startsWith("https://", ignoreCase = true) }
                .distinctBy { it.imageUrl }
                .take(limit)
        }
    }

    suspend fun fetchUrlSummary(rawUrl: String): WebPageSummary? = withContext(Dispatchers.IO) {
        try {
            val html = httpGet(rawUrl, maxBytes = 180_000) ?: return@withContext null
            val titleMatch = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)
            val title = decodeHtmlEntities(titleMatch?.groupValues?.getOrNull(1).orEmpty())
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { rawUrl }

            val stripped = html
                .replace(Regex("(?is)<(script|style|noscript|svg|head)[^>]*>.*?</\\1>"), " ")
                .replace(Regex("(?is)<[^>]+>"), " ")
            val plain = decodeHtmlEntities(stripped)
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(1800)

            if (plain.isBlank()) null else WebPageSummary(url = rawUrl, title = title, textPreview = plain)
        } catch (e: Exception) {
            Log.w(TAG, "Failed fetching URL summary: $rawUrl", e)
            null
        }
    }

    private fun fetchDuckDuckGoInstant(query: String): WebSearchResult? {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val body = httpGet("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
                ?: return null
            val json = JSONObject(body)
            val abstractText = json.optString("AbstractText").trim()
            val heading = json.optString("Heading").trim()
            val abstractUrl = json.optString("AbstractURL").trim()
            if (abstractText.isNotBlank()) {
                WebSearchResult(
                    title = heading.ifBlank { query },
                    snippet = abstractText.take(420),
                    url = abstractUrl.ifBlank { "https://duckduckgo.com/?q=$encoded" },
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "DuckDuckGo instant failed", e)
            null
        }
    }

    private fun fetchDuckDuckGoHtml(query: String, limit: Int): List<WebSearchResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val html = httpGet("https://html.duckduckgo.com/html/?q=$encoded", maxBytes = 220_000)
                ?: return emptyList()

            val linkRegex = Regex("(?is)<a[^>]*class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>")
            val snippetRegex = Regex("(?is)<a[^>]*class=\"result__snippet\"[^>]*>(.*?)</a>|<div[^>]*class=\"result__snippet\"[^>]*>(.*?)</div>")

            val links = linkRegex.findAll(html).toList()
            val snippets = snippetRegex.findAll(html).toList()
            val out = mutableListOf<WebSearchResult>()

            for (i in links.indices) {
                if (out.size >= limit) break
                val rawHref = decodeHtmlEntities(links[i].groupValues[1])
                val resolvedUrl = resolveDdgRedirect(rawHref)
                val title = stripHtml(links[i].groupValues[2])
                val snippetRaw = snippets.getOrNull(i)?.let { m ->
                    m.groupValues[1].ifBlank { m.groupValues[2] }
                }.orEmpty()
                val snippet = stripHtml(snippetRaw)
                if (title.isNotBlank() && resolvedUrl.startsWith("http")) {
                    out.add(WebSearchResult(title = title, snippet = snippet.take(320), url = resolvedUrl))
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "DuckDuckGo HTML search failed", e)
            emptyList()
        }
    }

    private fun resolveDdgRedirect(rawHref: String): String {
        val uddgMarker = "uddg="
        val idx = rawHref.indexOf(uddgMarker)
        if (idx >= 0) {
            val sub = rawHref.substring(idx + uddgMarker.length).substringBefore('&')
            return try {
                URLDecoder.decode(sub, "UTF-8")
            } catch (_: Exception) {
                rawHref
            }
        }
        return if (rawHref.startsWith("//")) "https:$rawHref" else rawHref
    }

    private fun fetchWikipediaSummaries(query: String, limit: Int): List<WebSearchResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded" +
                "&gsrlimit=$limit&prop=extracts|info&exintro=1&explaintext=1&exsentences=3&inprop=url&format=json"
            val body = httpGet(url) ?: return emptyList()
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val out = mutableListOf<WebSearchResult>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").trim()
                val extract = page.optString("extract").trim()
                val fullUrl = page.optString("fullurl").trim()
                if (title.isNotBlank() && extract.isNotBlank()) {
                    out.add(
                        WebSearchResult(
                            title = "$title — Wikipedia",
                            snippet = extract.take(400),
                            url = fullUrl.ifBlank { "https://en.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8")}" },
                        )
                    )
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia summary search failed", e)
            emptyList()
        }
    }

    private fun fetchWikipediaImages(query: String, limit: Int): List<WebImageResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded" +
                "&gsrlimit=$limit&prop=pageimages|info&piprop=thumbnail|original&pithumbsize=960&inprop=url&format=json"
            val body = httpGet(url) ?: return emptyList()
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val out = mutableListOf<WebImageResult>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val title = page.optString("title").trim()
                val pageUrl = page.optString("fullurl").trim()
                val thumb = page.optJSONObject("thumbnail")?.optString("source").orEmpty().trim()
                val orig = page.optJSONObject("original")?.optString("source").orEmpty().trim()
                val chosen = thumb.ifBlank { orig }
                if (isSupportedRasterImageUrl(chosen)) {
                    out.add(
                        WebImageResult(
                            title = title.ifBlank { query },
                            imageUrl = chosen,
                            sourceUrl = pageUrl.ifBlank { chosen },
                        )
                    )
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia image search failed", e)
            emptyList()
        }
    }

    private fun fetchWikimediaCommonsImages(query: String, limit: Int): List<WebImageResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6" +
                "&gsrsearch=$encoded&gsrlimit=$limit&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=960&format=json"
            val body = httpGet(url) ?: return emptyList()
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
            val out = mutableListOf<WebImageResult>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val rawTitle = page.optString("title").removePrefix("File:").substringBeforeLast('.').replace('_', ' ').trim()
                val infoArr = page.optJSONArray("imageinfo") ?: continue
                val info = infoArr.optJSONObject(0) ?: continue
                val mime = info.optString("mime").lowercase()
                if (mime !in setOf("image/jpeg", "image/png", "image/webp")) continue
                val thumbUrl = info.optString("thumburl").trim()
                val fullUrl = info.optString("url").trim()
                val chosen = thumbUrl.ifBlank { fullUrl }
                val descUrl = info.optString("descriptionurl").trim()
                if (isSupportedRasterImageUrl(chosen)) {
                    out.add(
                        WebImageResult(
                            title = rawTitle.ifBlank { query },
                            imageUrl = chosen,
                            sourceUrl = descUrl.ifBlank { chosen },
                        )
                    )
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "Wikimedia Commons image search failed", e)
            emptyList()
        }
    }

    private fun fetchOpenverseImages(query: String, limit: Int): List<WebImageResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.openverse.org/v1/images/?q=$encoded&page_size=$limit&format=json"
            val body = httpGet(url) ?: return emptyList()
            val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
            val out = mutableListOf<WebImageResult>()
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val thumb = item.optString("thumbnail").trim()
                val direct = item.optString("url").trim()
                val landing = item.optString("foreign_landing_url").trim()
                val chosen = when {
                    isSupportedRasterImageUrl(direct) -> direct
                    thumb.startsWith("https://", ignoreCase = true) -> thumb
                    else -> ""
                }
                if (chosen.isNotBlank()) {
                    out.add(
                        WebImageResult(
                            title = title.ifBlank { query },
                            imageUrl = chosen,
                            sourceUrl = landing.ifBlank { chosen },
                        )
                    )
                }
            }
            out
        } catch (e: Exception) {
            Log.w(TAG, "Openverse image search failed", e)
            emptyList()
        }
    }

    private fun isSupportedRasterImageUrl(url: String): Boolean {
        if (!url.startsWith("https://", ignoreCase = true)) return false
        val clean = url.substringBefore('?').lowercase()
        return clean.endsWith(".jpg") || clean.endsWith(".jpeg") ||
            clean.endsWith(".png") || clean.endsWith(".webp")
    }

    private fun httpGet(urlString: String, maxBytes: Int = 140_000): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json,text/html,*/*")
            }
            val code = conn.responseCode
            if (code !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                while (sb.length < maxBytes) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    sb.append(buf, 0, read)
                }
                sb.toString()
            }
        } catch (e: Exception) {
            Log.w(TAG, "HTTP GET failed for $urlString: ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun stripHtml(raw: String): String = decodeHtmlEntities(
        raw.replace(Regex("(?is)<[^>]+>"), " ")
    ).replace(Regex("\\s+"), " ").trim()

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .replace("&#x27;", "'")
        .replace("&#x2F;", "/")
}
