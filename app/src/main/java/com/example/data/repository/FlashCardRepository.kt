package com.example.data.repository

import com.example.data.local.DeckDao
import com.example.data.local.FlashCardDao
import com.example.data.model.Deck
import com.example.data.model.FlashCard
import com.example.data.network.UnsplashPhoto
import com.example.data.network.UnsplashService
import com.example.data.preferences.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

class FlashCardRepository(
    private val flashCardDao: FlashCardDao,
    private val prefManager: PreferenceManager,
    private val unsplashService: UnsplashService = UnsplashService(),
    private val deckDao: DeckDao? = null
) {

    val allCards: Flow<List<FlashCard>> = flashCardDao.getAllCards()
    val allCategories: Flow<List<String>> = flashCardDao.getAllCategories()
    val allDecks: Flow<List<Deck>> = deckDao?.getAllDecks() ?: flowOf(emptyList())

    suspend fun getCardById(id: Long): FlashCard? = flashCardDao.getCardById(id)

    fun getCardsByDeck(deckId: Long): Flow<List<FlashCard>> = flashCardDao.getCardsByDeck(deckId)

    suspend fun getCardsByDeckList(deckId: Long): List<FlashCard> = flashCardDao.getCardsByDeckList(deckId)

    suspend fun insertCard(card: FlashCard): Long = flashCardDao.insertCard(card)

    suspend fun updateCard(card: FlashCard) = flashCardDao.updateCard(card)

    suspend fun deleteCard(card: FlashCard) = flashCardDao.deleteCard(card)

    suspend fun deleteCardById(id: Long) = flashCardDao.deleteCardById(id)

    suspend fun ensureDeckForCategory(
        categoryName: String,
        accentColorHex: String = "#6366F1"
    ): Deck? {
        val dao = deckDao ?: return null
        val cleanName = categoryName.trim().ifBlank { "General" }
        val existing = dao.getDeckByNameIgnoreCase(cleanName)
        if (existing != null) return existing

        val newDeck = Deck(
            name = cleanName,
            accentColorHex = accentColorHex.ifBlank { "#6366F1" }
        )
        val insertedId = dao.insertDeck(newDeck)
        return newDeck.copy(id = insertedId)
    }

    /**
     * Inserts or updates a flashcard while keeping deckId and category synchronized.
     */
    suspend fun saveCardWithDeckSync(card: FlashCard): Long {
        val syncedCard = if (deckDao != null) {
            val linkedDeck = card.deckId?.let { deckDao.getDeckById(it) }
                ?: ensureDeckForCategory(card.category, card.colorHex)

            if (linkedDeck != null) {
                card.copy(
                    deckId = linkedDeck.id,
                    category = linkedDeck.name
                )
            } else {
                card
            }
        } else {
            card
        }

        return if (syncedCard.id == 0L) {
            flashCardDao.insertCard(syncedCard)
        } else {
            flashCardDao.updateCard(syncedCard)
            syncedCard.id
        }
    }

    /**
     * Links any legacy or imported unassigned cards to matching decks.
     */
    suspend fun syncUnassignedCardsToDecks() = withContext(Dispatchers.IO) {
        if (deckDao == null) return@withContext
        val unassigned = flashCardDao.getUnassignedCards()
        for (card in unassigned) {
            val deck = ensureDeckForCategory(card.category, card.colorHex) ?: continue
            flashCardDao.updateCard(
                card.copy(
                    deckId = deck.id,
                    category = deck.name
                )
            )
        }
    }

    suspend fun saveDeck(deck: Deck): Long {
        val dao = deckDao ?: return 0L
        val cleanDeck = deck.copy(
            name = deck.name.trim().ifBlank { "Untitled Deck" },
            description = deck.description.trim()
        )
        return if (cleanDeck.id == 0L) {
            dao.insertDeck(cleanDeck)
        } else {
            dao.updateDeck(cleanDeck)
            flashCardDao.updateCategoryForDeck(cleanDeck.id, cleanDeck.name)
            cleanDeck.id
        }
    }

    suspend fun toggleDeckPin(deck: Deck) {
        deckDao?.updateDeck(deck.copy(isPinned = !deck.isPinned))
    }

    suspend fun deleteDeck(deck: Deck, deleteCards: Boolean = false) {
        val dao = deckDao ?: return
        if (deleteCards) {
            flashCardDao.deleteCardsByDeckId(deck.id)
        } else {
            val fallbackDeck = if (deck.name.equals("General", ignoreCase = true)) {
                null
            } else {
                ensureDeckForCategory("General")
            }
            flashCardDao.moveCardsToDeck(
                sourceDeckId = deck.id,
                targetDeckId = fallbackDeck?.id,
                targetCategory = fallbackDeck?.name ?: "General"
            )
        }
        dao.deleteDeck(deck)
    }

    suspend fun moveCardToDeck(card: FlashCard, targetDeck: Deck) {
        flashCardDao.updateCard(
            card.copy(
                deckId = targetDeck.id,
                category = targetDeck.name
            )
        )
    }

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

        val loaded = flashCardDao.getCardsByIds(savedIds)
        if (loaded.isEmpty()) {
            val randomPicked = flashCardDao.getRandomCards(limit = cardLimit)
            if (randomPicked.isNotEmpty()) {
                prefManager.setWidgetCardIds(randomPicked.map { it.id })
                prefManager.widgetLastRotationTime = System.currentTimeMillis()
                return@withContext randomPicked
            }
        }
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
