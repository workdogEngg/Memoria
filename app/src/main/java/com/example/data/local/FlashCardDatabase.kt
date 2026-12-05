package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Deck
import com.example.data.model.FlashCard
import kotlinx.coroutines.CoroutineScope

@Database(entities = [FlashCard::class, Deck::class], version = 2, exportSchema = false)
abstract class FlashCardDatabase : RoomDatabase() {

    abstract fun flashCardDao(): FlashCardDao
    abstract fun deckDao(): DeckDao

    companion object {
        @Volatile
        private var INSTANCE: FlashCardDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Create decks table matching Deck entity schema
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `decks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `accentColorHex` TEXT NOT NULL,
                        `coverImageUrl` TEXT,
                        `isPinned` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // 2. Add nullable deckId foreign key column + index to flashcards
                db.execSQL(
                    """
                    ALTER TABLE `flashcards`
                    ADD COLUMN `deckId` INTEGER REFERENCES `decks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_flashcards_deckId` ON `flashcards` (`deckId`)"
                )

                // 3. Auto-create decks from existing flashcard categories
                db.execSQL(
                    """
                    INSERT INTO `decks` (`name`, `description`, `accentColorHex`, `coverImageUrl`, `isPinned`, `createdAt`)
                    SELECT
                        TRIM(`category`),
                        '',
                        COALESCE(MAX(`colorHex`), '#6366F1'),
                        NULL,
                        0,
                        COALESCE(MIN(`createdAt`), strftime('%s','now') * 1000)
                    FROM `flashcards`
                    WHERE TRIM(`category`) != ''
                    GROUP BY LOWER(TRIM(`category`))
                    """.trimIndent()
                )

                // 4. Link existing flashcards to their matching deck
                db.execSQL(
                    """
                    UPDATE `flashcards`
                    SET `deckId` = (
                        SELECT `id` FROM `decks`
                        WHERE LOWER(TRIM(`decks`.`name`)) = LOWER(TRIM(`flashcards`.`category`))
                        LIMIT 1
                    )
                    WHERE TRIM(`category`) != ''
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(
            context: Context,
            @Suppress("UNUSED_PARAMETER") scope: CoroutineScope? = null
        ): FlashCardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FlashCardDatabase::class.java,
                    "flashcard_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
