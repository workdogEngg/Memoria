package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.FlashCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class LinkPreviewMetadata(
    val url: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String? = null,
    val isYouTube: Boolean = false,
    val videoId: String? = null
)

object CardMediaHelper {

    const val MEMORIA_IMG_SCHEME = "memoria_img://"
    private const val CARD_IMAGES_DIR = "card_images"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) MemoriaApp/1.0"
    private const val MAX_HTML_BYTES = 96 * 1024

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val metadataCache = ConcurrentHashMap<String, LinkPreviewMetadata>()

    private val YOUTUBE_ID_REGEX = Regex(
        """(?:youtube\.com/(?:watch\?(?:.*&)?v=|embed/|shorts/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})""",
        RegexOption.IGNORE_CASE
    )
    private val INLINE_IMAGE_REGEX = Regex("""!\[[^\]]*]\(([^)\s]+)\)""")
    private val META_TAG_REGEX = Regex("""<meta\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val TITLE_TAG_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val ATTR_REGEX = Regex("""([a-zA-Z0-9_:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""")
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(x?[0-9a-fA-F]+);""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun getCardImagesDir(context: Context): File {
        return File(context.filesDir, CARD_IMAGES_DIR).apply { mkdirs() }
    }

    /**
     * Copies a picked gallery Uri into filesDir/card_images and returns its File.
     */
    private fun copyUriToImagesDir(context: Context, uri: Uri, prefix: String): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val shortId = UUID.randomUUID().toString().take(8)
            val fileName = "${prefix}_${System.currentTimeMillis()}_$shortId.jpg"
            val destFile = File(getCardImagesDir(context), fileName)
            inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Stores a banner image locally and returns its absolute file path for full compatibility
     * with existing screens and widgets.
     */
    fun copyUriToBannerPath(context: Context, uri: Uri): String? {
        return copyUriToImagesDir(context, uri, "banner")?.absolutePath
    }

    /**
     * Stores an inline Markdown image locally and returns a portable memoria_img:// reference.
     */
    fun copyUriToInlineImageRef(context: Context, uri: Uri): String? {
        val file = copyUriToImagesDir(context, uri, "inline") ?: return null
        return "$MEMORIA_IMG_SCHEME${file.name}"
    }

    /**
     * Resolves a memoria_img:// ref, absolute file path, or remote URL into a Coil-compatible model.
     */
    fun resolveImageModel(context: Context, imageRef: String): Any {
        val trimmed = imageRef.trim()
        return when {
            trimmed.startsWith(MEMORIA_IMG_SCHEME) -> {
                val safeName = File(trimmed.removePrefix(MEMORIA_IMG_SCHEME)).name
                val inSubdir = File(getCardImagesDir(context), safeName)
                if (inSubdir.exists()) inSubdir else File(context.filesDir, safeName)
            }
            trimmed.startsWith("/") -> File(trimmed)
            else -> trimmed
        }
    }

    /**
     * Normalizes local banner/inline image references for portable .memoria.zip export and collects
     * all referenced local files to bundle under images/.
     */
    fun prepareCardsForExport(
        context: Context,
        cards: List<FlashCard>
    ): Pair<List<FlashCard>, Map<String, File>> {
        val filesToBundle = LinkedHashMap<String, File>()
        val imagesDir = getCardImagesDir(context)

        val normalizedCards = cards.map { card ->
            // 1. Collect inline memoria_img:// references from Markdown
            INLINE_IMAGE_REGEX.findAll(card.contentMarkdown).forEach { match ->
                val ref = match.groupValues[1].trim()
                if (ref.startsWith(MEMORIA_IMG_SCHEME)) {
                    val safeName = File(ref.removePrefix(MEMORIA_IMG_SCHEME)).name
                    if (safeName.isNotBlank()) {
                        val candidate = File(imagesDir, safeName).takeIf { it.exists() }
                            ?: File(context.filesDir, safeName).takeIf { it.exists() }
                        if (candidate != null) {
                            filesToBundle[safeName] = candidate
                        }
                    }
                }
            }

            // 2. Collect local banner image and normalize its path to memoria_img:// in the ZIP
            val rawBanner = card.imageUrl?.trim()
            val normalizedBanner = when {
                rawBanner.isNullOrBlank() -> rawBanner
                rawBanner.startsWith(MEMORIA_IMG_SCHEME) -> {
                    val safeName = File(rawBanner.removePrefix(MEMORIA_IMG_SCHEME)).name
                    val candidate = File(imagesDir, safeName).takeIf { it.exists() }
                        ?: File(context.filesDir, safeName).takeIf { it.exists() }
                    if (candidate != null && safeName.isNotBlank()) {
                        filesToBundle[safeName] = candidate
                    }
                    rawBanner
                }
                rawBanner.startsWith("/") -> {
                    val localFile = File(rawBanner)
                    if (localFile.exists() && localFile.isFile) {
                        val safeName = localFile.name
                        filesToBundle[safeName] = localFile
                        "$MEMORIA_IMG_SCHEME$safeName"
                    } else {
                        rawBanner
                    }
                }
                else -> rawBanner
            }

            if (normalizedBanner != card.imageUrl) {
                card.copy(imageUrl = normalizedBanner)
            } else {
                card
            }
        }

        return Pair(normalizedCards, filesToBundle)
    }

    /**
     * Converts a memoria_img:// banner reference back to a local absolute path after ZIP import.
     */
    fun resolveImportedBannerUrl(context: Context, rawBanner: String?): String? {
        val trimmed = rawBanner?.trim() ?: return null
        if (!trimmed.startsWith(MEMORIA_IMG_SCHEME)) return trimmed
        val safeName = File(trimmed.removePrefix(MEMORIA_IMG_SCHEME)).name
        if (safeName.isBlank()) return trimmed
        return File(getCardImagesDir(context), safeName).absolutePath
    }

    fun normalizeUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return trimmed
        return if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun extractYouTubeVideoId(rawUrl: String): String? {
        return YOUTUBE_ID_REGEX.find(rawUrl.trim())?.groupValues?.getOrNull(1)
    }

    fun getYouTubeThumbUrl(videoId: String): String {
        return "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
    }

    fun extractDomain(rawUrl: String): String {
        return try {
            val host = Uri.parse(normalizeUrl(rawUrl)).host.orEmpty()
            host.removePrefix("www.").removePrefix("m.").ifBlank { rawUrl }
        } catch (_: Exception) {
            rawUrl
        }
    }

    /**
     * Fetches title, author/domain, and thumbnail for YouTube links (oEmbed) or web pages (OpenGraph).
     */
    suspend fun fetchLinkMetadata(rawUrl: String): LinkPreviewMetadata? = withContext(Dispatchers.IO) {
        val normalized = normalizeUrl(rawUrl)
        if (normalized.isBlank()) return@withContext null

        metadataCache[normalized]?.let { return@withContext it }

        val ytVideoId = extractYouTubeVideoId(normalized)
        val result = if (ytVideoId != null) {
            fetchYouTubeMetadata(normalized, ytVideoId)
        } else {
            fetchOpenGraphMetadata(normalized)
        }

        if (result != null) {
            metadataCache[normalized] = result
        }
        result
    }

    private fun fetchYouTubeMetadata(url: String, videoId: String): LinkPreviewMetadata {
        val fallbackThumb = getYouTubeThumbUrl(videoId)
        val maxResThumb = "https://img.youtube.com/vi/$videoId/maxresdefault.jpg"

        return try {
            val encoded = URLEncoder.encode("https://www.youtube.com/watch?v=$videoId", "UTF-8")
            val oembedUrl = "https://www.youtube.com/oembed?url=$encoded&format=json"
            val request = Request.Builder()
                .url(oembedUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val title = json.optString("title", "").trim().ifBlank { "YouTube Video" }
                    val author = json.optString("author_name", "").trim().ifBlank { "YouTube" }
                    val oembedThumb = json.optString("thumbnail_url", "").trim()

                    val bestThumb = when {
                        urlExists(maxResThumb) -> maxResThumb
                        oembedThumb.startsWith("https://") -> oembedThumb
                        else -> fallbackThumb
                    }

                    return LinkPreviewMetadata(
                        url = url,
                        title = title,
                        subtitle = author,
                        imageUrl = bestThumb,
                        isYouTube = true,
                        videoId = videoId
                    )
                }
            }

            LinkPreviewMetadata(
                url = url,
                title = "YouTube Video",
                subtitle = "youtube.com",
                imageUrl = fallbackThumb,
                isYouTube = true,
                videoId = videoId
            )
        } catch (_: Exception) {
            LinkPreviewMetadata(
                url = url,
                title = "YouTube Video",
                subtitle = "youtube.com",
                imageUrl = fallbackThumb,
                isYouTube = true,
                videoId = videoId
            )
        }
    }

    private fun urlExists(url: String): Boolean {
        return try {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }

    private fun fetchOpenGraphMetadata(url: String): LinkPreviewMetadata? {
        val domain = extractDomain(url)
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return LinkPreviewMetadata(url = url, title = domain, subtitle = domain)
                }
                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.isNotBlank() && !contentType.contains("html", ignoreCase = true)) {
                    return LinkPreviewMetadata(url = url, title = domain, subtitle = domain)
                }

                val html = readLimitedString(response.body?.byteStream())
                val metaMap = extractMetaTags(html)

                val rawTitle = metaMap["og:title"]
                    ?: metaMap["twitter:title"]
                    ?: TITLE_TAG_REGEX.find(html)?.groupValues?.getOrNull(1)
                    ?: domain

                val rawSite = metaMap["og:site_name"] ?: domain
                val rawImage = metaMap["og:image"] ?: metaMap["twitter:image"]

                val cleanTitle = cleanHtmlText(rawTitle).ifBlank { domain }
                val cleanSite = cleanHtmlText(rawSite).ifBlank { domain }
                val resolvedImage = resolveRelativeUrl(url, rawImage?.trim())

                LinkPreviewMetadata(
                    url = url,
                    title = cleanTitle,
                    subtitle = cleanSite,
                    imageUrl = resolvedImage,
                    isYouTube = false,
                    videoId = null
                )
            }
        } catch (_: Exception) {
            LinkPreviewMetadata(url = url, title = domain, subtitle = domain)
        }
    }

    private fun readLimitedString(inputStream: java.io.InputStream?): String {
        if (inputStream == null) return ""
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        inputStream.use { stream ->
            while (total < MAX_HTML_BYTES) {
                val read = stream.read(buffer, 0, minOf(buffer.size, MAX_HTML_BYTES - total))
                if (read <= 0) break
                out.write(buffer, 0, read)
                total += read
                val current = out.toString("UTF-8")
                if (current.contains("</head>", ignoreCase = true)) {
                    return current
                }
            }
        }
        return out.toString("UTF-8")
    }

    private fun extractMetaTags(html: String): Map<String, String> {
        val result = HashMap<String, String>()
        META_TAG_REGEX.findAll(html).forEach { match ->
            val attrs = HashMap<String, String>()
            ATTR_REGEX.findAll(match.value).forEach { attrMatch ->
                val key = attrMatch.groupValues[1].lowercase()
                val value = attrMatch.groupValues[2].ifEmpty {
                    attrMatch.groupValues[3].ifEmpty { attrMatch.groupValues[4] }
                }
                attrs[key] = value
            }
            val metaKey = (attrs["property"] ?: attrs["name"])?.lowercase()
            val metaContent = attrs["content"]
            if (!metaKey.isNullOrBlank() && !metaContent.isNullOrBlank()) {
                result.putIfAbsent(metaKey, metaContent)
            }
        }
        return result
    }

    private fun resolveRelativeUrl(baseUrl: String, candidate: String?): String? {
        if (candidate.isNullOrBlank()) return null
        return try {
            val resolved = URL(URL(baseUrl), candidate).toString()
            if (resolved.startsWith("https://") || resolved.startsWith("http://")) resolved else null
        } catch (_: Exception) {
            null
        }
    }

    private fun cleanHtmlText(raw: String): String {
        val decoded = raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
        val numericDecoded = NUMERIC_ENTITY_REGEX.replace(decoded) { match ->
            val token = match.groupValues[1]
            val codePoint = if (token.startsWith("x", ignoreCase = true)) {
                token.substring(1).toIntOrNull(16)
            } else {
                token.toIntOrNull(10)
            }
            if (codePoint != null && codePoint in 32..65535) codePoint.toChar().toString() else ""
        }
        return numericDecoded.replace(WHITESPACE_REGEX, " ").trim()
    }
}
