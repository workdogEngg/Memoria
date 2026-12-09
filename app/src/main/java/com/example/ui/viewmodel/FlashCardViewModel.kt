package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FlashCardDatabase
import com.example.data.model.Deck
import com.example.data.model.DeckWithStats
import com.example.data.model.FlashCard
import com.example.data.network.UnsplashPhoto
import com.example.data.preferences.PreferenceManager
import com.example.data.repository.FlashCardRepository
import com.example.widget.FlashcardWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FlashCardUiState(
    val currentTab: Int = 0, // 0: Cards & Decks, 1: Study & Backgrounds
    val searchQuery: String = "",
    val selectedCategory: String? = null,
    val selectedDeckId: Long? = null,
    val active7Cards: List<FlashCard> = emptyList(),
    val currentActiveCardIndex: Int = 0,
    val remaining12hMillis: Long = 0L,
    val backgroundImageUrl: String = PreferenceManager.DEFAULT_BG_URL,
    val backgroundAuthor: String = "Benjamin Davies",
    val backgroundDimLevel: Float = 0.45f,
    val unsplashSearchResults: List<UnsplashPhoto> = emptyList(),
    val isSearchingUnsplash: Boolean = false,
    val unsplashSearchQuery: String = "",
    val userName: String = "Flash User",
    val userId: String = "",
    val userAvatarEmoji: String = "🧠",
    val lockType: String = PreferenceManager.LOCK_NONE, // NONE, PIN, BIOMETRIC
    val isPinEnabled: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val securityPin: String = "",
    val isVaultUnlocked: Boolean = true,
    val themeMode: String = PreferenceManager.THEME_SYSTEM,
    val wallpaperSeedArgb: Int = 0,
    val dockStyle: String = PreferenceManager.DOCK_STYLE_FROSTED,
    val dockTransparency: Float = 0.68f
)

class FlashCardViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val database = FlashCardDatabase.getDatabase(context, viewModelScope)
    private val prefManager = PreferenceManager(context)
    private val repository = FlashCardRepository(
        flashCardDao = database.flashCardDao(),
        prefManager = prefManager,
        deckDao = database.deckDao()
    )

    private val _uiState = MutableStateFlow(
        FlashCardUiState(
            backgroundImageUrl = prefManager.backgroundImageUrl,
            backgroundAuthor = prefManager.backgroundAuthor,
            backgroundDimLevel = prefManager.backgroundDimLevel,
            userName = prefManager.userName,
            userId = prefManager.userId,
            userAvatarEmoji = prefManager.userAvatarEmoji,
            lockType = prefManager.lockType,
            isPinEnabled = prefManager.lockType == PreferenceManager.LOCK_PIN,
            isBiometricEnabled = prefManager.lockType == PreferenceManager.LOCK_BIOMETRIC,
            securityPin = prefManager.securityPin,
            isVaultUnlocked = prefManager.lockType == PreferenceManager.LOCK_NONE ||
                (prefManager.lockType == PreferenceManager.LOCK_PIN && prefManager.securityPin.isBlank()),
            themeMode = prefManager.themeMode,
            wallpaperSeedArgb = prefManager.wallpaperSeedArgb,
            dockStyle = prefManager.dockStyle,
            dockTransparency = prefManager.dockTransparency
        )
    )
    val uiState: StateFlow<FlashCardUiState> = _uiState.asStateFlow()

    val allCards: StateFlow<List<FlashCard>> = repository.allCards
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allDecks: StateFlow<List<Deck>> = repository.allDecks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val decksWithStats: StateFlow<List<DeckWithStats>> = combine(
        allDecks,
        allCards
    ) { decks, cards ->
        val cardsByDeckId = cards.groupBy { it.deckId }
        decks.map { deck ->
            val deckCards = cardsByDeckId[deck.id].orEmpty()
            DeckWithStats(
                deck = deck,
                cardCount = deckCards.size,
                masteredCount = deckCards.count { it.isMastered },
                previewCards = deckCards.take(3)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allCategories: StateFlow<List<String>> = repository.allCategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Filtered flashcards based on selected deck, category, and search query
    val filteredCards: StateFlow<List<FlashCard>> = combine(
        allCards,
        _uiState
    ) { cards, state ->
        cards.filter { card ->
            val matchesDeck = state.selectedDeckId == null || card.deckId == state.selectedDeckId
            val matchesCategory = state.selectedCategory == null ||
                card.category.equals(state.selectedCategory, ignoreCase = true)
            val matchesSearch = state.searchQuery.isBlank() ||
                card.title.contains(state.searchQuery, ignoreCase = true) ||
                card.contentMarkdown.contains(state.searchQuery, ignoreCase = true) ||
                card.category.contains(state.searchQuery, ignoreCase = true)
            matchesDeck && matchesCategory && matchesSearch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.syncUnassignedCardsToDecks()
        }
        load7ActiveCards()
        loadCuratedUnsplashPhotos()
        start12hCountdownTicker()
    }

    private fun load7ActiveCards(forceReshuffle: Boolean = false) {
        viewModelScope.launch {
            val cards = repository.get7ActiveCards(forceReshuffle)
            _uiState.update {
                it.copy(
                    active7Cards = cards,
                    currentActiveCardIndex = prefManager.widgetCurrentIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0)),
                    remaining12hMillis = repository.getRemaining12hMillis()
                )
            }
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    private fun start12hCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val remaining = repository.getRemaining12hMillis()
                if (remaining <= 0L && prefManager.isRotationNeeded()) {
                    load7ActiveCards(forceReshuffle = true)
                } else {
                    _uiState.update { it.copy(remaining12hMillis = remaining) }
                }
            }
        }
    }

    fun setTab(tabIndex: Int) {
        _uiState.update { it.copy(currentTab = tabIndex) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String?) {
        _uiState.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun selectDeck(deckId: Long?) {
        _uiState.update {
            it.copy(
                selectedDeckId = deckId,
                selectedCategory = null
            )
        }
    }

    fun saveDeck(deck: Deck) {
        viewModelScope.launch {
            repository.saveDeck(deck)
            load7ActiveCards()
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    fun toggleDeckPin(deck: Deck) {
        viewModelScope.launch {
            repository.toggleDeckPin(deck)
        }
    }

    fun deleteDeck(deck: Deck, deleteCards: Boolean = false) {
        viewModelScope.launch {
            repository.deleteDeck(deck, deleteCards)
            _uiState.update { state ->
                if (state.selectedDeckId == deck.id) state.copy(selectedDeckId = null) else state
            }
            load7ActiveCards()
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    fun moveCardToDeck(card: FlashCard, targetDeck: Deck) {
        viewModelScope.launch {
            repository.moveCardToDeck(card, targetDeck)
            load7ActiveCards()
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    fun saveCard(card: FlashCard) {
        viewModelScope.launch {
            repository.saveCardWithDeckSync(card)
            load7ActiveCards()
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    fun deleteCard(card: FlashCard) {
        viewModelScope.launch {
            repository.deleteCard(card)
            load7ActiveCards()
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    fun togglePin(card: FlashCard) {
        viewModelScope.launch {
            repository.togglePin(card)
        }
    }

    fun markReviewed(card: FlashCard, isMastered: Boolean) {
        viewModelScope.launch {
            repository.markReviewed(card, isMastered)
        }
    }

    fun nextStudyCard() {
        _uiState.update {
            val total = it.active7Cards.size
            if (total > 0) {
                val nextIdx = (it.currentActiveCardIndex + 1).coerceAtMost(total - 1)
                prefManager.widgetCurrentIndex = nextIdx
                FlashcardWidgetUpdater.updateAllWidgets(context)
                it.copy(currentActiveCardIndex = nextIdx)
            } else it
        }
    }

    fun prevStudyCard() {
        _uiState.update {
            val prevIdx = (it.currentActiveCardIndex - 1).coerceAtLeast(0)
            prefManager.widgetCurrentIndex = prevIdx
            FlashcardWidgetUpdater.updateAllWidgets(context)
            it.copy(currentActiveCardIndex = prevIdx)
        }
    }

    fun setStudyCardIndex(index: Int) {
        _uiState.update {
            val clamped = index.coerceIn(0, (it.active7Cards.size - 1).coerceAtLeast(0))
            prefManager.widgetCurrentIndex = clamped
            FlashcardWidgetUpdater.updateAllWidgets(context)
            it.copy(currentActiveCardIndex = clamped)
        }
    }

    fun forceReshuffle7Cards() {
        load7ActiveCards(forceReshuffle = true)
    }

    fun setBackground(photo: UnsplashPhoto) {
        repository.setBackground(photo, _uiState.value.backgroundDimLevel)
        _uiState.update {
            it.copy(
                backgroundImageUrl = photo.regularUrl,
                backgroundAuthor = photo.authorName
            )
        }
        FlashcardWidgetUpdater.updateAllWidgets(context)
    }

    fun setBackgroundDim(dim: Float) {
        prefManager.backgroundDimLevel = dim
        _uiState.update { it.copy(backgroundDimLevel = dim) }
    }

    fun searchUnsplashWallpapers(query: String) {
        _uiState.update { it.copy(isSearchingUnsplash = true, unsplashSearchQuery = query) }
        viewModelScope.launch {
            val results = repository.searchUnsplash(query)
            _uiState.update {
                it.copy(
                    unsplashSearchResults = results,
                    isSearchingUnsplash = false
                )
            }
        }
    }

    fun updateUserProfile(
        name: String,
        avatar: String,
        lockType: String,
        pin: String
    ) {
        prefManager.userName = name
        prefManager.userAvatarEmoji = avatar
        prefManager.lockType = lockType
        prefManager.securityPin = pin
        prefManager.isSecurityPinEnabled = (lockType == PreferenceManager.LOCK_PIN)

        val isPin = lockType == PreferenceManager.LOCK_PIN
        val isBio = lockType == PreferenceManager.LOCK_BIOMETRIC

        _uiState.update {
            it.copy(
                userName = name,
                userAvatarEmoji = avatar,
                lockType = lockType,
                isPinEnabled = isPin,
                isBiometricEnabled = isBio,
                securityPin = pin,
                isVaultUnlocked = lockType == PreferenceManager.LOCK_NONE || (isPin && pin.isBlank())
            )
        }
    }

    fun unlockVault() {
        _uiState.update { it.copy(isVaultUnlocked = true) }
    }

    fun lockVault() {
        if (_uiState.value.lockType != PreferenceManager.LOCK_NONE) {
            _uiState.update { it.copy(isVaultUnlocked = false) }
        }
    }

    fun importSharedCards(cards: List<FlashCard>, targetDeckId: Long? = null) {
        viewModelScope.launch {
            cards.forEach { card ->
                repository.saveCardWithDeckSync(
                    card.copy(
                        id = 0,
                        deckId = targetDeckId
                    )
                )
            }
            load7ActiveCards()
            FlashcardWidgetUpdater.updateAllWidgets(context)
        }
    }

    private fun loadCuratedUnsplashPhotos() {
        val presets = repository.getCuratedWallpapers()
        _uiState.update {
            it.copy(unsplashSearchResults = presets)
        }
    }

    fun setThemeMode(mode: String) {
        prefManager.themeMode = mode
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun updateWallpaperSeedArgb(argb: Int) {
        if (argb == 0 || argb == _uiState.value.wallpaperSeedArgb) return
        prefManager.wallpaperSeedArgb = argb
        _uiState.update { it.copy(wallpaperSeedArgb = argb) }
    }

    fun setDockStyle(style: String) {
        prefManager.dockStyle = style
        _uiState.update { it.copy(dockStyle = style) }
    }

    fun setDockTransparency(transparency: Float) {
        val clamped = transparency.coerceIn(0.15f, 0.90f)
        prefManager.dockTransparency = clamped
        _uiState.update { it.copy(dockTransparency = clamped) }
    }
}
