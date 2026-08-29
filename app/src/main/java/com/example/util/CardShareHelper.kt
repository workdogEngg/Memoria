package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.FlashCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

enum class ShareDestination {
    SYSTEM_CHOOSER,
    WHATSAPP,
    FACEBOOK,
    COPY_TO_CLIPBOARD
}

object CardShareHelper {

    private val httpClient by lazy { OkHttpClient() }

    /**
     * Converts markdown to clean, readable plain text suitable for WhatsApp / Social comments.
     */
    fun formatCardText(card: FlashCard, authorName: String? = null): String {
        val cleanMarkdown = card.contentMarkdown
            .replace(Regex("(?m)^#{1,6}\\s*"), "") // remove heading hashes
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "*$1*") // bold
            .replace(Regex("```[a-zA-Z]*\n?"), "") // code blocks
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\[([^\\]]+)\\]\\([^\\)]+\\)"), "$1") // links
            .trim()

        val authorTag = if (!authorName.isNullOrBlank()) " • Created by $authorName" else ""

        return buildString {
            append("🎴 *${card.title.trim()}*\n")
            append("📁 Category: *${card.category.trim()}*\n\n")
            append("📝 *Answer / Notes*:\n")
            append(cleanMarkdown)
            append("\n\n— Shared via Memoria$authorTag")
        }
    }

    /**
     * Copies formatted card text directly to the system clipboard.
     */
    fun copyToClipboard(context: Context, card: FlashCard, authorName: String? = null) {
        val text = formatCardText(card, authorName)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Memoria Flashcard", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Card text copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    /**
     * Downloads/caches the card image locally and returns its content URI.
     */
    suspend fun getCardImageUri(context: Context, card: FlashCard): Uri? = withContext(Dispatchers.IO) {
        val imageUrl = card.imageUrl
        if (imageUrl.isNullOrBlank()) return@withContext null

        try {
            val cacheDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val imageFile = File(cacheDir, "card_${card.id}_${System.currentTimeMillis()}.jpg")

            val request = Request.Builder().url(imageUrl).build()
            val response = httpClient.newCall(request).execute()

            if (response.isSuccessful) {
                response.body?.byteStream()?.use { input ->
                    FileOutputStream(imageFile).use { output ->
                        input.copyTo(output)
                    }
                }

                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    imageFile
                )
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Shares a card via WhatsApp, Facebook, or the Android System Share Sheet.
     * If card has an image, it is shared as a photo with caption/comments.
     * Otherwise, it is shared as clean formatted text.
     */
    suspend fun shareCard(
        context: Context,
        card: FlashCard,
        destination: ShareDestination = ShareDestination.SYSTEM_CHOOSER,
        authorName: String? = null
    ) {
        if (destination == ShareDestination.COPY_TO_CLIPBOARD) {
            copyToClipboard(context, card, authorName)
            return
        }

        val textContent = formatCardText(card, authorName)
        val imageUri = if (!card.imageUrl.isNullOrBlank()) {
            getCardImageUri(context, card)
        } else null

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            if (imageUri != null) {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_TEXT, textContent)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, card.title)
                putExtra(Intent.EXTRA_TEXT, textContent)
            }
        }

        when (destination) {
            ShareDestination.WHATSAPP -> {
                shareIntent.setPackage("com.whatsapp")
                try {
                    context.startActivity(shareIntent)
                } catch (e: Exception) {
                    // Fallback to WhatsApp Business or System Chooser
                    try {
                        shareIntent.setPackage("com.whatsapp.w4b")
                        context.startActivity(shareIntent)
                    } catch (e2: Exception) {
                        Toast.makeText(context, "WhatsApp is not installed. Opening share menu...", Toast.LENGTH_SHORT).show()
                        shareIntent.setPackage(null)
                        context.startActivity(Intent.createChooser(shareIntent, "Share card via..."))
                    }
                }
            }

            ShareDestination.FACEBOOK -> {
                shareIntent.setPackage("com.facebook.katana")
                try {
                    context.startActivity(shareIntent)
                } catch (e: Exception) {
                    try {
                        shareIntent.setPackage("com.facebook.lite")
                        context.startActivity(shareIntent)
                    } catch (e2: Exception) {
                        Toast.makeText(context, "Facebook app not found. Opening share menu...", Toast.LENGTH_SHORT).show()
                        shareIntent.setPackage(null)
                        context.startActivity(Intent.createChooser(shareIntent, "Share card via..."))
                    }
                }
            }

            ShareDestination.SYSTEM_CHOOSER -> {
                val chooser = Intent.createChooser(shareIntent, "Share Flashcard (${card.title})")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }

            ShareDestination.COPY_TO_CLIPBOARD -> { /* handled above */ }
        }
    }
}
