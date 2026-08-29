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

    @Query("SELECT * FROM flashcards WHERE id = :id")
    suspend fun getCardById(id: Long): FlashCard?

    @Query("SELECT * FROM flashcards WHERE id IN (:ids)")
    suspend fun getCardsByIds(ids: List<Long>): List<FlashCard>

    @Query("SELECT * FROM flashcards")
    suspend fun getAllCardsList(): List<FlashCard>

    @Query("SELECT * FROM flashcards ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomCards(limit: Int = 7): List<FlashCard>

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

    @Query("SELECT COUNT(*) FROM flashcards")
    suspend fun getCardCount(): Int
}
