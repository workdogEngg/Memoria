package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "decks")
data class Deck(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val accentColorHex: String = "#6366F1",
    val coverImageUrl: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class DeckWithStats(
    val deck: Deck,
    val cardCount: Int,
    val masteredCount: Int,
    val previewCards: List<FlashCard> = emptyList()
) {
    val masteryProgress: Float
        get() = if (cardCount > 0) masteredCount.toFloat() / cardCount.toFloat() else 0f
}
