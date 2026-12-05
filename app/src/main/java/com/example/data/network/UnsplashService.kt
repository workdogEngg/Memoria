package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class UnsplashPhoto(
    val id: String,
    val regularUrl: String,
    val smallUrl: String,
    val thumbUrl: String,
    val authorName: String,
    val authorUsername: String,
    val description: String?,
    val colorHex: String = "#333333"
)

class UnsplashService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val userAgent = "MemoriaAndroidApp/1.0 (https://github.com/workdogEngg/Memoria)"
    private val searchCache = ConcurrentHashMap<String, List<UnsplashPhoto>>()

    // Curated high-res collections by theme so user has instant wallpapers on empty search
    val curatedPresets = listOf(
        UnsplashPhoto(
            id = "curated_mountains_stars",
            regularUrl = "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1519681393784-d120267933ba?w=300&auto=format&fit=crop&q=80",
            authorName = "Benjamin Davies",
            authorUsername = "bendavies",
            description = "Starlight Night Mountains",
            colorHex = "#1a1e29"
        ),
        UnsplashPhoto(
            id = "curated_deep_forest",
            regularUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1448375240586-882707db888b?w=300&auto=format&fit=crop&q=80",
            authorName = "Sebastian Unrau",
            authorUsername = "sebastian_unrau",
            description = "Misty Pine Forest",
            colorHex = "#17231c"
        ),
        UnsplashPhoto(
            id = "curated_tokyo_cyberpunk",
            regularUrl = "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?w=300&auto=format&fit=crop&q=80",
            authorName = "Jezael Melgoza",
            authorUsername = "jezael",
            description = "Tokyo Neon Night",
            colorHex = "#211a2f"
        ),
        UnsplashPhoto(
            id = "curated_minimal_gradient",
            regularUrl = "https://images.unsplash.com/photo-1579546929518-9e396f3cc809?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1579546929518-9e396f3cc809?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1579546929518-9e396f3cc809?w=300&auto=format&fit=crop&q=80",
            authorName = "Pawel Czerwinski",
            authorUsername = "pawel_czerwinski",
            description = "Modern Abstract Wave",
            colorHex = "#312e81"
        ),
        UnsplashPhoto(
            id = "curated_warm_coffee_study",
            regularUrl = "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=300&auto=format&fit=crop&q=80",
            authorName = "Nathan Dumlao",
            authorUsername = "nate_dumlao",
            description = "Cozy Coffee & Study",
            colorHex = "#3e2723"
        ),
        UnsplashPhoto(
            id = "curated_nordic_architecture",
            regularUrl = "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=300&auto=format&fit=crop&q=80",
            authorName = "Grant Lemons",
            authorUsername = "grantlemons",
            description = "Minimalist Interior Room",
            colorHex = "#262626"
        ),
        UnsplashPhoto(
            id = "curated_aurora_borealis",
            regularUrl = "https://images.unsplash.com/photo-1531366936337-7c912a4589a7?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1531366936337-7c912a4589a7?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1531366936337-7c912a4589a7?w=300&auto=format&fit=crop&q=80",
            authorName = "Jonatan Pie",
            authorUsername = "jonatanpie",
            description = "Emerald Aurora Sky",
            colorHex = "#0a191e"
        ),
        UnsplashPhoto(
            id = "curated_sunset_ocean",
            regularUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=300&auto=format&fit=crop&q=80",
            authorName = "Sean Oulashin",
            authorUsername = "oulashin",
            description = "Calm Ocean Sunset",
            colorHex = "#1e293b"
        ),
        UnsplashPhoto(
            id = "curated_library_books",
            regularUrl = "https://images.unsplash.com/photo-1521587760476-6c12a4b040da?w=1600&auto=format&fit=crop&q=80",
            smallUrl = "https://images.unsplash.com/photo-1521587760476-6c12a4b040da?w=800&auto=format&fit=crop&q=80",
            thumbUrl = "https://images.unsplash.com/photo-1521587760476-6c12a4b040da?w=300&auto=format&fit=crop&q=80",
            authorName = "Giammarco Boscaro",
            authorUsername = "giammarco",
            description = "Grand Study Library",
            colorHex = "#2d1a0e"
        )
    )

    suspend fun searchPhotos(query: String): List<UnsplashPhoto> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return@withContext curatedPresets
        }

        val cacheKey = trimmed.lowercase()
        searchCache[cacheKey]?.let { cached ->
            if (cached.isNotEmpty()) return@withContext cached
        }

        val combined = LinkedHashMap<String, UnsplashPhoto>()

        // 1. Primary: Openverse zero-key API (CC photography & illustrations)
        searchOpenverse(trimmed).forEach { photo ->
            combined.putIfAbsent(photo.regularUrl, photo)
        }

        // 2. Fallback / Supplement: Wikimedia Commons zero-key API (great for technical & study topics)
        if (combined.size < 10) {
            searchWikimediaCommons(trimmed).forEach { photo ->
                combined.putIfAbsent(photo.regularUrl, photo)
            }
        }

        val results = combined.values.toList()
        if (results.isNotEmpty()) {
            searchCache[cacheKey] = results
            return@withContext results
        }

        // Only if offline or zero matches across both providers
        return@withContext curatedPresets.filter {
            it.description?.contains(trimmed, ignoreCase = true) == true ||
                it.authorName.contains(trimmed, ignoreCase = true)
        }
    }

    private fun searchOpenverse(query: String): List<UnsplashPhoto> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.openverse.org/v1/images/?q=$encoded&page_size=20&mature=false"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string() ?: return emptyList()
                val json = JSONObject(body)
                val resultsArray = json.optJSONArray("results") ?: return emptyList()

                val list = mutableListOf<UnsplashPhoto>()
                for (i in 0 until resultsArray.length()) {
                    val item = resultsArray.getJSONObject(i)
                    val id = item.optString("id", "ov_$i")
                    val rawUrl = item.optString("url", "")
                    val thumbUrl = item.optString("thumbnail", "")

                    val safeThumb = if (thumbUrl.startsWith("https://")) thumbUrl else ""
                    val safeRegular = when {
                        isRasterHttpsUrl(rawUrl) -> rawUrl
                        safeThumb.isNotEmpty() -> safeThumb
                        else -> ""
                    }
                    if (safeRegular.isEmpty()) continue

                    val creator = item.optString("creator", "").trim()
                    val source = item.optString("source", "openverse").trim()
                    val title = item.optString("title", "").trim().ifEmpty { query }

                    list.add(
                        UnsplashPhoto(
                            id = "ov_$id",
                            regularUrl = safeRegular,
                            smallUrl = safeThumb.ifEmpty { safeRegular },
                            thumbUrl = safeThumb.ifEmpty { safeRegular },
                            authorName = creator.ifEmpty { source.replaceFirstChar { it.uppercase() } },
                            authorUsername = source,
                            description = title
                        )
                    )
                }
                list
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun searchWikimediaCommons(query: String): List<UnsplashPhoto> {
        return try {
            val encoded = URLEncoder.encode("$query filetype:bitmap", "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php" +
                "?action=query&format=json&generator=search&gsrnamespace=6" +
                "&gsrsearch=$encoded&gsrlimit=20" +
                "&prop=imageinfo&iiprop=url|mime|extmetadata&iiurlwidth=1200"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Api-User-Agent", userAgent)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string() ?: return emptyList()
                val queryObj = JSONObject(body).optJSONObject("query") ?: return emptyList()
                val pages = queryObj.optJSONObject("pages") ?: return emptyList()

                val indexed = mutableListOf<Pair<Int, UnsplashPhoto>>()
                val keys = pages.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val page = pages.optJSONObject(key) ?: continue
                    val rank = page.optInt("index", Int.MAX_VALUE)
                    val infoArray = page.optJSONArray("imageinfo") ?: continue
                    if (infoArray.length() == 0) continue

                    val info = infoArray.getJSONObject(0)
                    val mime = info.optString("mime", "")
                    if (mime !in SUPPORTED_MIMES) continue

                    val thumbUrl = info.optString("thumburl", "")
                    val origUrl = info.optString("url", "")
                    val bestUrl = when {
                        thumbUrl.startsWith("https://") -> thumbUrl
                        origUrl.startsWith("https://") -> origUrl
                        else -> ""
                    }
                    if (bestUrl.isEmpty()) continue

                    val rawTitle = page.optString("title", query)
                        .removePrefix("File:")
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .trim()

                    val artistRaw = info.optJSONObject("extmetadata")
                        ?.optJSONObject("Artist")
                        ?.optString("value", "")
                        .orEmpty()
                    val cleanArtist = HTML_TAG_REGEX.replace(artistRaw, "")
                        .replace(WHITESPACE_REGEX, " ")
                        .trim()
                        .ifEmpty { "Wikimedia Commons" }

                    indexed.add(
                        rank to UnsplashPhoto(
                            id = "wm_$key",
                            regularUrl = bestUrl,
                            smallUrl = bestUrl,
                            thumbUrl = bestUrl,
                            authorName = cleanArtist.take(40),
                            authorUsername = "wikimedia",
                            description = rawTitle.ifEmpty { query }
                        )
                    )
                }

                indexed.sortedBy { it.first }.map { it.second }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun isRasterHttpsUrl(url: String): Boolean {
        if (!url.startsWith("https://")) return false
        val path = url.substringBefore('?').lowercase()
        return path.endsWith(".jpg") ||
            path.endsWith(".jpeg") ||
            path.endsWith(".png") ||
            path.endsWith(".webp")
    }

    companion object {
        private val SUPPORTED_MIMES = setOf("image/jpeg", "image/png", "image/webp")
        private val HTML_TAG_REGEX = Regex("<[^>]*>")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
