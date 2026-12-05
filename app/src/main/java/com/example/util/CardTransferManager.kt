package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.FlashCard
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class TransferManifest(
    val app: String = "Memoria",
    val version: Int = 2,
    val exportedBy: String,
    val userId: String,
    val exportDate: Long = System.currentTimeMillis(),
    val cardCount: Int,
    val isEncrypted: Boolean = false,
    val description: String = "Memoria unencrypted deck transfer package"
)

data class ImportResult(
    val success: Boolean,
    val importedCount: Int = 0,
    val senderName: String = "Unknown",
    val exportDate: Long = 0L,
    val message: String = ""
)

object CardTransferManager {

    private val moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val manifestAdapter by lazy {
        moshi.adapter(TransferManifest::class.java)
    }

    private val cardListAdapter by lazy {
        val listType = Types.newParameterizedType(List::class.java, FlashCard::class.java)
        moshi.adapter<List<FlashCard>>(listType)
    }

    fun buildSuggestedZipFileName(cardCount: Int, userName: String): String {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val cleanName = userName.replace(Regex("[^a-zA-Z0-9_]"), "_").take(15).ifBlank { "User" }
        return "Memoria_${cleanName}_${cardCount}Cards_$timeStamp.memoria.zip"
    }

    private fun writeCardsZipToStream(
        context: Context,
        outputStream: OutputStream,
        cards: List<FlashCard>,
        userName: String,
        userId: String
    ) {
        val (normalizedCards, localImageFiles) = CardMediaHelper.prepareCardsForExport(context, cards)

        val manifest = TransferManifest(
            exportedBy = userName,
            userId = userId,
            exportDate = System.currentTimeMillis(),
            cardCount = normalizedCards.size,
            isEncrypted = false
        )

        val manifestJson = manifestAdapter.toJson(manifest)
        val cardsJson = cardListAdapter.toJson(normalizedCards)

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("cards.json"))
            zos.write(cardsJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            localImageFiles.forEach { (fileName, file) ->
                if (file.exists() && file.isFile) {
                    zos.putNextEntry(ZipEntry("images/$fileName"))
                    FileInputStream(file).use { fis ->
                        fis.copyTo(zos)
                    }
                    zos.closeEntry()
                }
            }
        }
    }

    /**
     * Packages selected cards and their local images into a .memoria.zip file inside cacheDir.
     */
    suspend fun exportCardsToZip(
        context: Context,
        cards: List<FlashCard>,
        userName: String,
        userId: String
    ): File = withContext(Dispatchers.IO) {
        val transfersDir = File(context.cacheDir, "transfers").apply { mkdirs() }
        val zipFile = File(transfersDir, buildSuggestedZipFileName(cards.size, userName))
        FileOutputStream(zipFile).use { fos ->
            writeCardsZipToStream(context, fos, cards, userName, userId)
        }
        zipFile
    }

    /**
     * Writes selected cards and their local images directly to a user-chosen SAF Uri.
     */
    suspend fun exportCardsToUri(
        context: Context,
        destinationUri: Uri,
        cards: List<FlashCard>,
        userName: String,
        userId: String
    ) = withContext(Dispatchers.IO) {
        val outputStream = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("Unable to open destination file for writing")
        outputStream.use { stream ->
            writeCardsZipToStream(context, stream, cards, userName, userId)
        }
    }

    /**
     * Shares the exported unencrypted ZIP file through Bluetooth, Wi-Fi Direct / Nearby Share, or any app.
     */
    suspend fun shareCardsViaBluetoothOrWifi(
        context: Context,
        cards: List<FlashCard>,
        userName: String,
        userId: String
    ) {
        if (cards.isEmpty()) {
            Toast.makeText(context, "No cards selected to share", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val zipFile = exportCardsToZip(context, cards, userName, userId)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                zipFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Memoria Deck Transfer (${cards.size} Cards from $userName)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Sharing ${cards.size} Memoria flashcards exported by $userName. Open with Memoria app to import!"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(
                shareIntent,
                "Share Cards via Bluetooth, Quick Share (Wi-Fi), or Apps"
            )
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Export error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Imports cards (and any bundled images/) from a selected .zip or .json Uri.
     */
    suspend fun importCardsFromUri(
        context: Context,
        uri: Uri
    ): Pair<TransferManifest?, List<FlashCard>> = withContext(Dispatchers.IO) {
        var manifest: TransferManifest? = null
        var cards: List<FlashCard> = emptyList()

        try {
            val contentResolver = context.contentResolver
            val rawStream = contentResolver.openInputStream(uri)
                ?: return@withContext Pair(null, emptyList())

            BufferedInputStream(rawStream).use { bufferedInput ->
                val headerBytes = ByteArray(4)
                bufferedInput.mark(8)
                val readBytes = bufferedInput.read(headerBytes)
                bufferedInput.reset()

                val isZip = readBytes >= 4 &&
                    headerBytes[0] == 0x50.toByte() &&
                    headerBytes[1] == 0x4B.toByte() &&
                    headerBytes[2] == 0x03.toByte() &&
                    headerBytes[3] == 0x04.toByte()

                if (isZip) {
                    val imagesDir = CardMediaHelper.getCardImagesDir(context)
                    ZipInputStream(bufferedInput).use { zis ->
                        var entry: ZipEntry? = zis.nextEntry
                        while (entry != null) {
                            val name = entry.name
                            when {
                                name == "manifest.json" -> {
                                    val json = zis.readBytes().toString(Charsets.UTF_8)
                                    manifest = manifestAdapter.fromJson(json)
                                }
                                name == "cards.json" -> {
                                    val json = zis.readBytes().toString(Charsets.UTF_8)
                                    cards = cardListAdapter.fromJson(json) ?: emptyList()
                                }
                                !entry.isDirectory && name.startsWith("images/") -> {
                                    val safeFileName = File(name.removePrefix("images/")).name
                                    if (safeFileName.isNotBlank() && safeFileName != "." && safeFileName != "..") {
                                        val outFile = File(imagesDir, safeFileName)
                                        FileOutputStream(outFile).use { fos ->
                                            zis.copyTo(fos)
                                        }
                                    }
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                } else {
                    val json = bufferedInput.bufferedReader(Charsets.UTF_8).readText()
                    try {
                        cards = cardListAdapter.fromJson(json) ?: emptyList()
                        manifest = TransferManifest(
                            exportedBy = "Shared User",
                            userId = "UNKNOWN",
                            cardCount = cards.size,
                            isEncrypted = false
                        )
                    } catch (_: Exception) {
                        val singleCard = moshi.adapter(FlashCard::class.java).fromJson(json)
                        if (singleCard != null) {
                            cards = listOf(singleCard)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val sanitizedCards = cards.map { card ->
            card.copy(
                id = 0,
                imageUrl = CardMediaHelper.resolveImportedBannerUrl(context, card.imageUrl)
            )
        }
        Pair(manifest, sanitizedCards)
    }
}
