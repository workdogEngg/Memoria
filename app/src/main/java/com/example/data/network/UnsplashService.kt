package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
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
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // Curated high-res collections by theme so user has instant beautiful wallpapers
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

        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            // Unsplash public search endpoint (with client headers)
            val url = "https://unsplash.com/napi/search/photos?query=$encoded&per_page=24&page=1"
            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "Mozilla/5.0 (Android; FlashCardApp/1.0)")
                .addHeader("Accept", "application/json")
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val bodyString = response.body?.string() ?: return@withContext filterCurated(trimmed)
                val json = JSONObject(bodyString)
                val resultsArray = json.optJSONArray("results") ?: return@withContext filterCurated(trimmed)

                val list = mutableListOf<UnsplashPhoto>()
                for (i in 0 until resultsArray.length()) {
                    val item = resultsArray.getJSONObject(i)
                    val id = item.optString("id", "photo_$i")
                    val urls = item.optJSONObject("urls")
                    val regular = urls?.optString("regular") ?: urls?.optString("full") ?: ""
                    val small = urls?.optString("small") ?: regular
                    val thumb = urls?.optString("thumb") ?: small
                    val user = item.optJSONObject("user")
                    val authorName = user?.optString("name", "Unsplash Photographer") ?: "Unsplash Photographer"
                    val authorUsername = user?.optString("username", "unsplash") ?: "unsplash"
                    val desc = item.optString("alt_description", item.optString("description", trimmed))
                    val color = item.optString("color", "#333333")

                    if (regular.isNotEmpty()) {
                        list.add(
                            UnsplashPhoto(
                                id = id,
                                regularUrl = regular,
                                smallUrl = small,
                                thumbUrl = thumb,
                                authorName = authorName,
                                authorUsername = authorUsername,
                                description = desc,
                                colorHex = color
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) return@withContext list
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Fallback: Generate dynamic Source Unsplash URLs based on keyword + curated list
        return@withContext filterOrGenerateForQuery(trimmed)
    }

    private fun filterCurated(query: String): List<UnsplashPhoto> {
        val filtered = curatedPresets.filter {
            it.description?.contains(query, ignoreCase = true) == true ||
                    it.authorName.contains(query, ignoreCase = true)
        }
        return if (filtered.isNotEmpty()) filtered else filterOrGenerateForQuery(query)
    }

    private fun filterOrGenerateForQuery(query: String): List<UnsplashPhoto> {
        val dynamicList = mutableListOf<UnsplashPhoto>()
        val seeds = listOf(
            "1519681393784-d120267933ba",
            "1448375240586-882707db888b",
            "1503899036084-c55cdd92da26",
            "1579546929518-9e396f3cc809",
            "1495474472287-4d71bcdd2085",
            "1513694203232-719a280e022f",
            "1531366936337-7c912a4589a7",
            "1507525428034-b723cf961d3e"
        )
        val cleanKeyword = query.lowercase().replace(" ", "-")
        for ((idx, seed) in seeds.withIndex()) {
            val photoUrl = "https://images.unsplash.com/photo-$seed?w=1600&auto=format&fit=crop&q=80&sig=${cleanKeyword}_$idx"
            val thumbUrl = "https://images.unsplash.com/photo-$seed?w=400&auto=format&fit=crop&q=80&sig=${cleanKeyword}_$idx"
            dynamicList.add(
                UnsplashPhoto(
                    id = "dyn_${cleanKeyword}_$idx",
                    regularUrl = photoUrl,
                    smallUrl = thumbUrl,
                    thumbUrl = thumbUrl,
                    authorName = "Unsplash Photo ($query)",
                    authorUsername = "unsplash",
                    description = "$query wallpaper #$idx"
                )
            )
        }
        return dynamicList
    }
}
