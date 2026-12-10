package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.FlashCard
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashCardDao {

    @Query("SELECT * FROM flashcards ORDER BY isPinned DESC, createdAt DESC")
    fun getAllCards(): Flow<List<FlashCard>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY isPinned DESC, createdAt DESC")
    fun getCardsByDeck(deckId: Long): Flow<List<FlashCard>>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getCardsByDeckList(deckId: Long): List<FlashCard>

    @Query("SELECT * FROM flashcards WHERE deckId IS NULL")
    suspend fun getUnassignedCards(): List<FlashCard>

    @Query("SELECT * FROM flashcards WHERE id = :id")
    suspend fun getCardById(id: Long): FlashCard?

    @Query("SELECT * FROM flashcards WHERE id IN (:ids)")
    suspend fun getCardsByIds(ids: List<Long>): List<FlashCard>

    @Query("SELECT * FROM flashcards")
    suspend fun getAllCardsList(): List<FlashCard>

    @Query("SELECT * FROM flashcards ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomCards(limit: Int = 7): List<FlashCard>

    @Query("SELECT * FROM flashcards WHERE deckId = :deckId ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomCardsByDeck(deckId: Long, limit: Int = 7): List<FlashCard>

    @Query("SELECT DISTINCT category FROM flashcards")
    fun getAllCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: FlashCard): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCards(cards: List<FlashCard>)

    @Update
    suspend fun updateCard(card: FlashCard)

    @Delete
    suspend fun deleteCard(card: FlashCard)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteCardById(id: Long)

    @Query("UPDATE flashcards SET category = :newCategory WHERE deckId = :deckId")
    suspend fun updateCategoryForDeck(deckId: Long, newCategory: String)

    @Query("UPDATE flashcards SET deckId = :targetDeckId, category = :targetCategory WHERE deckId = :sourceDeckId")
    suspend fun moveCardsToDeck(sourceDeckId: Long, targetDeckId: Long?, targetCategory: String)

    @Query("UPDATE flashcards SET deckId = NULL WHERE deckId = :sourceDeckId")
    suspend fun detachCardsFromDeck(sourceDeckId: Long)

    @Query("DELETE FROM flashcards WHERE deckId = :deckId")
    suspend fun deleteCardsByDeckId(deckId: Long)

    @Query("SELECT COUNT(*) FROM flashcards")
    suspend fun getCardCount(): Int
}
