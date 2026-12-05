package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = Deck::class,
            parentColumns = ["id"],
            childColumns = ["deckId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["deckId"])]
)
data class FlashCard(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val contentMarkdown: String,
    val imageUrl: String? = null,
    val category: String = "General",
    val isPinned: Boolean = false,
    val colorHex: String = "#6366F1",
    val createdAt: Long = System.currentTimeMillis(),
    val lastReviewedAt: Long = 0L,
    val reviewCount: Int = 0,
    val isMastered: Boolean = false,
    val deckId: Long? = null
)
