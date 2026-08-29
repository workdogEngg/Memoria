package com.example.data.repository

import android.content.Context
import com.example.data.local.FlashCardDao
import com.example.data.model.FlashCard
import com.example.data.network.UnsplashPhoto
import com.example.data.network.UnsplashService
import com.example.data.preferences.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class FlashCardRepository(
    private val flashCardDao: FlashCardDao,
    private val prefManager: PreferenceManager,
    private val unsplashService: UnsplashService = UnsplashService()
) {

    val allCards: Flow<List<FlashCard>> = flashCardDao.getAllCards()
    val allCategories: Flow<List<String>> = flashCardDao.getAllCategories()

    suspend fun getCardById(id: Long): FlashCard? = flashCardDao.getCardById(id)

    suspend fun insertCard(card: FlashCard): Long = flashCardDao.insertCard(card)

    suspend fun updateCard(card: FlashCard) = flashCardDao.updateCard(card)

    suspend fun deleteCard(card: FlashCard) = flashCardDao.deleteCard(card)

    suspend fun deleteCardById(id: Long) = flashCardDao.deleteCardById(id)

    suspend fun togglePin(card: FlashCard) {
        val updated = card.copy(isPinned = !card.isPinned)
        flashCardDao.updateCard(updated)
    }

    suspend fun markReviewed(card: FlashCard, isMastered: Boolean) {
        val updated = card.copy(
            lastReviewedAt = System.currentTimeMillis(),
            reviewCount = card.reviewCount + 1,
            isMastered = isMastered
        )
        flashCardDao.updateCard(updated)
    }

    // 12-hour Active Widget Deck Rotation Engine (Supports user-defined limit up to 15 cards)
    suspend fun get7ActiveCards(forceReshuffle: Boolean = false): List<FlashCard> = withContext(Dispatchers.IO) {
        val count = flashCardDao.getCardCount()
        if (count == 0) return@withContext emptyList()

        val cardLimit = prefManager.widgetCardLimit.coerceIn(3, 15)
        val savedIds = prefManager.getWidgetCardIds()
        val rotationNeeded = prefManager.isRotationNeeded()

        if (forceReshuffle || rotationNeeded || savedIds.isEmpty() || savedIds.size != cardLimit.coerceAtMost(count)) {
            val randomPicked = flashCardDao.getRandomCards(limit = cardLimit)
            if (randomPicked.isNotEmpty()) {
                val newIds = randomPicked.map { it.id }
                prefManager.setWidgetCardIds(newIds)
                prefManager.widgetLastRotationTime = System.currentTimeMillis()
                prefManager.widgetCurrentIndex = 0
                return@withContext randomPicked
            }
        }

        // Fetch existing cards in order
        val loaded = flashCardDao.getCardsByIds(savedIds)
        if (loaded.isEmpty()) {
            val randomPicked = flashCardDao.getRandomCards(limit = cardLimit)
            if (randomPicked.isNotEmpty()) {
                prefManager.setWidgetCardIds(randomPicked.map { it.id })
                prefManager.widgetLastRotationTime = System.currentTimeMillis()
                return@withContext randomPicked
            }
        }
        // Maintain the stored order
        val idToCard = loaded.associateBy { it.id }
        return@withContext savedIds.mapNotNull { idToCard[it] }
    }

    fun getRemaining12hMillis(): Long = prefManager.getRemainingMillisToNextRotation()

    fun getPreferenceManager(): PreferenceManager = prefManager

    // Background selection
    fun getCurrentBackground(): String = prefManager.backgroundImageUrl
    fun getCurrentBackgroundAuthor(): String = prefManager.backgroundAuthor
    fun getCurrentDimLevel(): Float = prefManager.backgroundDimLevel

    fun setBackground(photo: UnsplashPhoto, dimLevel: Float = prefManager.backgroundDimLevel) {
        prefManager.backgroundImageUrl = photo.regularUrl
        prefManager.backgroundThumbnailUrl = photo.thumbUrl
        prefManager.backgroundAuthor = photo.authorName
        prefManager.backgroundDimLevel = dimLevel
    }

    fun setCustomBackgroundUrl(url: String, author: String = "Custom Image", dimLevel: Float = 0.45f) {
        prefManager.backgroundImageUrl = url
        prefManager.backgroundThumbnailUrl = url
        prefManager.backgroundAuthor = author
        prefManager.backgroundDimLevel = dimLevel
    }

    suspend fun searchUnsplash(query: String): List<UnsplashPhoto> =
        unsplashService.searchPhotos(query)

    fun getCuratedWallpapers(): List<UnsplashPhoto> = unsplashService.curatedPresets
}
