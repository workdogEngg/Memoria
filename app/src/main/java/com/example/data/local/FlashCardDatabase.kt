package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.FlashCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [FlashCard::class], version = 1, exportSchema = false)
abstract class FlashCardDatabase : RoomDatabase() {

    abstract fun flashCardDao(): FlashCardDao

    companion object {
        @Volatile
        private var INSTANCE: FlashCardDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)): FlashCardDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FlashCardDatabase::class.java,
                    "flashcard_database"
                )
                    .addCallback(DatabaseCallback(scope))
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialCards(database.flashCardDao())
                    }
                }
            }
        }

        suspend fun populateInitialCards(dao: FlashCardDao) {
            val initialCards = listOf(
                FlashCard(
                    title = "🪐 What is the James Webb Space Telescope?",
                    contentMarkdown = """
                        # James Webb Space Telescope (JWST)
                        The premier observatory of the next decade, studying every phase in the history of our Universe.
                        
                        ### Key Features:
                        - **Primary Mirror:** 6.5 meters diameter gold-coated beryllium
                        - **Orbit:** Second Lagrange point (L2), ~1.5 million km from Earth
                        - **Wavelength:** Infrared (0.6 to 28.3 μm)
                        
                        > *"Somewhere, something incredible is waiting to be known."* — Carl Sagan
                        
                        - [x] Launch completed
                        - [x] Sunshield deployment
                        - [ ] Discover atmosphere of exoplanets
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1614728894747-a83421e2b9c9?w=800&auto=format&fit=crop&q=80",
                    category = "Science",
                    isPinned = true,
                    colorHex = "#4F46E5"
                ),
                FlashCard(
                    title = "⚡ Kotlin Coroutines Cheat Sheet",
                    contentMarkdown = """
                        ### Core Concepts
                        Coroutines are lightweight threads for asynchronous programming.
                        
                        ```kotlin
                        // Launch a background task
                        viewModelScope.launch {
                            val result = repository.fetchData()
                            _uiState.update { it.copy(data = result) }
                        }
                        ```
                        
                        * **Dispatchers.Main:** UI updates
                        * **Dispatchers.IO:** Disk & Network calls
                        * **Dispatchers.Default:** CPU-intensive computations
                        
                        `Flow<T>` provides cold asynchronous data streams with backpressure support!
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=800&auto=format&fit=crop&q=80",
                    category = "Coding",
                    isPinned = true,
                    colorHex = "#059669"
                ),
                FlashCard(
                    title = "🌸 Ikigai: The Japanese Secret to Long Life",
                    contentMarkdown = """
                        # 生き甲斐 (Ikigai)
                        The intersection of **passion**, **mission**, **vocation**, and **profession**.
                        
                        1. **What you love** (Passion)
                        2. **What you are good at** (Skill)
                        3. **What the world needs** (Purpose)
                        4. **What you can get paid for** (Vocation)
                        
                        > "Only staying active will make you want to live a hundred years."
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1503899036084-c55cdd92da26?w=800&auto=format&fit=crop&q=80",
                    category = "Philosophy",
                    colorHex = "#D97706"
                ),
                FlashCard(
                    title = "🏔️ Mount Fuji Facts & Photography",
                    contentMarkdown = """
                        ### Mount Fuji (富士山)
                        An active stratovolcano and Japan's highest peak at **3,776.24 m (12,389 ft)**.
                        
                        * **UNESCO World Heritage** cultural site since 2013
                        * Best viewed from **Lake Kawaguchiko** or **Chureito Pagoda**
                        * Famous "Diamond Fuji" occurs when sun sets precisely atop the summit
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1493976040374-85c8e12f0c0e?w=800&auto=format&fit=crop&q=80",
                    category = "Geography",
                    colorHex = "#2563EB"
                ),
                FlashCard(
                    title = "☕ The Art of Pour-Over Coffee",
                    contentMarkdown = """
                        # Perfect V60 Recipe
                        
                        * **Ratio:** 1:16 (15g coffee to 240g water)
                        * **Grind:** Medium-fine (sea salt consistency)
                        * **Water Temp:** 93°C (200°F)
                        
                        ### Pour Sequence:
                        1. **0:00 - 0:45:** Bloom with 45g water, gentle swirl
                        2. **0:45 - 1:15:** Pour steadily up to 150g in concentric circles
                        3. **1:15 - 1:45:** Final pour up to 240g
                        4. **Drawdown:** Finish by 2:45
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=800&auto=format&fit=crop&q=80",
                    category = "Lifestyle",
                    colorHex = "#7C3AED"
                ),
                FlashCard(
                    title = "🧠 Spaced Repetition (SM-2 Algorithm)",
                    contentMarkdown = """
                        ### Why Spaced Repetition Works
                        Combating the **Ebbinghaus Forgetting Curve** by scheduling reviews right before you forget.
                        
                        - **Interval 1:** 1 day
                        - **Interval 2:** 3 days
                        - **Interval 3:** 7 days
                        - **Interval 4:** 16 days
                        - **Interval 5:** 35 days
                        
                        > Repetition with increasing intervals creates durable synaptic connections.
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1456513080510-7bf3a84b82f8?w=800&auto=format&fit=crop&q=80",
                    category = "Study",
                    colorHex = "#DC2626"
                ),
                FlashCard(
                    title = "🌿 Photosynthesis Equation & Cycles",
                    contentMarkdown = """
                        # Photosynthesis
                        
                        $$\text{6CO}_2 + \text{6H}_2\text{O} \xrightarrow{\text{Light}} \text{C}_6\text{H}_{12}\text{O}_6 + \text{6O}_2$$
                        
                        ### Two Key Phases:
                        1. **Light-dependent reactions:** Occur in thylakoid membranes; generate ATP and NADPH.
                        2. **Calvin cycle (Light-independent):** Occurs in stroma; fixes carbon into glucose.
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1518531933037-91b2f5f229cc?w=800&auto=format&fit=crop&q=80",
                    category = "Science",
                    colorHex = "#0D9488"
                ),
                FlashCard(
                    title = "🎨 Golden Ratio in Design & Art",
                    contentMarkdown = """
                        ### The Golden Ratio: $\phi \approx 1.618$
                        Used by classical masters and modern UI designers for aesthetically pleasing proportions.
                        
                        - **Rule of Thirds:** Simplified grid derived from the golden spiral
                        - **Typography Scale:** Multiply base size by 1.618 for harmonious hierarchy
                        - **Grid Layouts:** Ideal aspect ratios for cards and viewports
                    """.trimIndent(),
                    imageUrl = "https://images.unsplash.com/photo-1579783902614-a3fb3927b675?w=800&auto=format&fit=crop&q=80",
                    category = "Art",
                    colorHex = "#EA580C"
                )
            )
            dao.insertCards(initialCards)
        }
    }
}
