package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Deck
import com.example.data.model.DeckWithStats
import com.example.data.model.FlashCard
import com.example.data.preferences.PreferenceManager
import com.example.ui.components.CardEditorDialog
import com.example.ui.components.DeckEditorDialog
import com.example.ui.components.DeckStackCard
import com.example.ui.components.FlashCardItem
import com.example.ui.components.FlashcardDeckViewerDialog
import com.example.ui.components.PracticeSetupDialog
import com.example.ui.components.SingleCardShareDialog
import com.example.ui.components.WatchGlassSurface
import com.example.ui.viewmodel.FlashCardUiState

private enum class FeedSortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    ALPHABETICAL("A–Z")
}

private sealed class UnifiedFeedItem {
    abstract val stableKey: String
    abstract val isPinned: Boolean
    abstract val createdAt: Long
    abstract val sortTitle: String

    data class DeckEntry(val deckWithStats: DeckWithStats) : UnifiedFeedItem() {
        override val stableKey: String = "deck_${deckWithStats.deck.id}"
        override val isPinned: Boolean = deckWithStats.deck.isPinned
        override val createdAt: Long = deckWithStats.deck.createdAt
        override val sortTitle: String = deckWithStats.deck.name
    }

    data class CardEntry(val card: FlashCard) : UnifiedFeedItem() {
        override val stableKey: String = "card_${card.id}"
        override val isPinned: Boolean = card.isPinned
        override val createdAt: Long = card.createdAt
        override val sortTitle: String = card.title
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardsTabScreen(
    uiState: FlashCardUiState,
    allCards: List<FlashCard>,
    cards: List<FlashCard>,
    decksWithStats: List<DeckWithStats>,
    allDecks: List<Deck>,
    categories: List<String>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onSelectDeck: (Long?) -> Unit,
    onSaveDeck: (Deck) -> Unit,
    onDeleteDeck: (Deck, Boolean) -> Unit,
    onExportDeck: (List<FlashCard>) -> Unit,
    onSaveCard: (FlashCard) -> Unit,
    onDeleteCard: (FlashCard) -> Unit,
    onTogglePin: (FlashCard) -> Unit,
    onMarkReviewed: (FlashCard, Boolean) -> Unit,
    onOpenMultiShare: () -> Unit,
    onAddCardToDeck: (FlashCard, Deck) -> Unit = { _, _ -> },
    onRemoveCardFromDeck: (FlashCard) -> Unit = {},
    onCreateDeckAndAddCard: (String, FlashCard) -> Unit = { _, _ -> },
    onUpdateCardImage: (FlashCard, String?) -> Unit = { _, _ -> },
    @Suppress("UNUSED_PARAMETER") onOpenProfileSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var editingCard by remember { mutableStateOf<FlashCard?>(null) }
    var sharingCard by remember { mutableStateOf<FlashCard?>(null) }
    var cardForDeckPicker by remember { mutableStateOf<FlashCard?>(null) }
    var showCreateCardDialog by remember { mutableStateOf(false) }

    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var editingDeckWithStats by remember { mutableStateOf<DeckWithStats?>(null) }
    var showPracticeSetupDialog by remember { mutableStateOf(false) }
    var studyingDeckCards by remember { mutableStateOf<List<FlashCard>?>(null) }

    var sortOrder by remember { mutableStateOf(FeedSortOrder.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }

    val activeDeckWithStats = remember(decksWithStats, uiState.selectedDeckId) {
        uiState.selectedDeckId?.let { id -> decksWithStats.firstOrNull { it.deck.id == id } }
    }

    // Hardware Back returns from inside a Deck to the unified feed
    BackHandler(enabled = activeDeckWithStats != null) {
        onSelectDeck(null)
    }

    val hasActiveFilter = uiState.searchQuery.isNotBlank() || uiState.selectedCategory != null

    val feedComparator = remember(sortOrder) {
        when (sortOrder) {
            FeedSortOrder.NEWEST -> compareByDescending<UnifiedFeedItem> { it.isPinned }
                .thenByDescending { it.createdAt }
            FeedSortOrder.OLDEST -> compareByDescending<UnifiedFeedItem> { it.isPinned }
                .thenBy { it.createdAt }
            FeedSortOrder.ALPHABETICAL -> compareByDescending<UnifiedFeedItem> { it.isPinned }
                .thenBy { it.sortTitle.lowercase() }
        }
    }

    // Unified YouTube-style feed: Decks and Cards share the same vertical list & card form factor
    val unifiedItems = remember(
        activeDeckWithStats,
        decksWithStats,
        cards,
        uiState.searchQuery,
        uiState.selectedCategory,
        feedComparator
    ) {
        val list = mutableListOf<UnifiedFeedItem>()
        if (activeDeckWithStats != null) {
            cards.forEach { list.add(UnifiedFeedItem.CardEntry(it)) }
        } else {
            val query = uiState.searchQuery.trim()
            val selectedCat = uiState.selectedCategory

            val matchingDecks = decksWithStats.filter { dws ->
                val matchesSearch = query.isBlank() ||
                    dws.deck.name.contains(query, ignoreCase = true) ||
                    dws.deck.description.contains(query, ignoreCase = true) ||
                    dws.previewCards.any { it.title.contains(query, ignoreCase = true) }
                val matchesCat = selectedCat == null ||
                    dws.previewCards.any { it.category.equals(selectedCat, ignoreCase = true) } ||
                    dws.deck.name.equals(selectedCat, ignoreCase = true)
                matchesSearch && matchesCat
            }
            matchingDecks.forEach { list.add(UnifiedFeedItem.DeckEntry(it)) }

            val visibleCards = if (hasActiveFilter) {
                cards
            } else {
                cards.filter { it.deckId == null }
            }
            visibleCards.forEach { list.add(UnifiedFeedItem.CardEntry(it)) }
        }
        list.sortedWith(feedComparator)
    }

    val solidChipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurface,
        iconColor = MaterialTheme.colorScheme.primary,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("cards_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activeDeckWithStats != null) {
                item(key = "active_deck_header") {
                    ActiveDeckHeaderCard(
                        deckWithStats = activeDeckWithStats,
                        onBack = { onSelectDeck(null) },
                        onStudyDeck = {
                            val deckCards = allCards.filter { it.deckId == activeDeckWithStats.deck.id }
                            if (deckCards.isNotEmpty()) {
                                studyingDeckCards = deckCards
                            }
                        },
                        onExportDeck = {
                            val deckCards = allCards.filter { it.deckId == activeDeckWithStats.deck.id }
                            if (deckCards.isNotEmpty()) {
                                onExportDeck(deckCards)
                            }
                        },
                        onEditDeck = { editingDeckWithStats = activeDeckWithStats }
                    )
                }
            }

            // Search, Solid Sort + Category Chips, and Merged Decks & Cards Bar
            item(key = "search_and_controls") {
                Column {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = if (activeDeckWithStats != null) {
                                    "Search in ${activeDeckWithStats.deck.name}..."
                                } else {
                                    "Search decks, cards, markdown notes..."
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        Icons.Filled.Clear,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cards_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Solid Sort & Category Filter Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            FilterChip(
                                selected = true,
                                onClick = { showSortMenu = true },
                                label = {
                                    Text(
                                        text = sortOrder.label,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Sort,
                                        contentDescription = "Sort",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = true,
                                    selectedBorderColor = MaterialTheme.colorScheme.secondary
                                )
                            )

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                FeedSortOrder.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        trailingIcon = if (option == sortOrder) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            sortOrder = option
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        if (activeDeckWithStats == null) {
                            FilterChip(
                                selected = uiState.selectedCategory == null,
                                onClick = { onCategorySelect(null) },
                                label = {
                                    Text(
                                        text = "All",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                colors = solidChipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = uiState.selectedCategory == null,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            categories.forEach { category ->
                                val isSelected = uiState.selectedCategory.equals(category, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) onCategorySelect(null) else onCategorySelect(category)
                                    },
                                    label = {
                                        Text(
                                            text = category,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    colors = solidChipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Merged Decks & Cards Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.small
                            )
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeDeckWithStats != null) {
                                    "${cards.size} Cards in Deck"
                                } else {
                                    "${decksWithStats.size} Decks • ${allCards.size} Cards"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (activeDeckWithStats == null) {
                                FilledTonalButton(
                                    onClick = { showCreateDeckDialog = true },
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CreateNewFolder,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "New Deck",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (allCards.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        if (activeDeckWithStats != null) {
                                            onExportDeck(cards)
                                        } else {
                                            onOpenMultiShare()
                                        }
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = "Share or export",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (unifiedItems.isEmpty()) {
                item(key = "empty_feed_state") {
                    ElevatedCard(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Filled.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when {
                                    hasActiveFilter -> "No matching decks or cards"
                                    activeDeckWithStats != null -> "No cards in ${activeDeckWithStats.deck.name} yet"
                                    else -> "No decks or flashcards yet"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    hasActiveFilter -> "Try a different keyword or clear your active filters."
                                    activeDeckWithStats != null -> "Tap '+ Flash' below to add a card to this deck."
                                    else -> "Tap '+ Flash' below to create your first card or deck."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            if (hasActiveFilter) {
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = {
                                        onSearchChange("")
                                        onCategorySelect(null)
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text("Clear Filters", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                items(unifiedItems, key = { it.stableKey }) { entry ->
                    when (entry) {
                        is UnifiedFeedItem.DeckEntry -> {
                            val dws = entry.deckWithStats
                            DeckStackCard(
                                deckWithStats = dws,
                                onOpenDeck = { onSelectDeck(dws.deck.id) },
                                onStudyDeck = {
                                    val deckCards = allCards.filter { it.deckId == dws.deck.id }
                                    if (deckCards.isNotEmpty()) {
                                        studyingDeckCards = deckCards
                                    }
                                },
                                onEditDeck = { editingDeckWithStats = dws },
                                onExportDeck = {
                                    val deckCards = allCards.filter { it.deckId == dws.deck.id }
                                    if (deckCards.isNotEmpty()) {
                                        onExportDeck(deckCards)
                                    }
                                }
                            )
                        }

                        is UnifiedFeedItem.CardEntry -> {
                            val card = entry.card
                            FlashCardItem(
                                card = card,
                                onEdit = { editingCard = card },
                                onDelete = { onDeleteCard(card) },
                                onTogglePin = { onTogglePin(card) },
                                onShare = { sharingCard = card },
                                onAddToDeck = { cardForDeckPicker = card },
                                onRemoveFromDeck = {
                                    onRemoveCardFromDeck(card)
                                    Toast.makeText(context, "Removed from deck", Toast.LENGTH_SHORT).show()
                                },
                                onUpdateImage = { newUrl -> onUpdateCardImage(card, newUrl) }
                            )
                        }
                    }
                }
            }
        }

        // M3 Expressive Floating Bottom Dock (+ Flash | New Deck | Separate Play Button)
        val isFrostedDock = uiState.dockStyle != PreferenceManager.DOCK_STYLE_SOLID
        val onPlayClick = {
            if (allCards.isNotEmpty()) {
                showPracticeSetupDialog = true
            } else {
                Toast.makeText(
                    context,
                    "Create a Flash card first to practice",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            val toolbarPill: @Composable () -> Unit = {
                HorizontalFloatingToolbar(
                    expanded = true,
                    shape = CircleShape,
                    colors = if (isFrostedDock) {
                        FloatingToolbarDefaults.standardFloatingToolbarColors(
                            toolbarContainerColor = Color.Transparent,
                            toolbarContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        FloatingToolbarDefaults.standardFloatingToolbarColors()
                    },
                    expandedShadowElevation = if (isFrostedDock) 0.dp else FloatingToolbarDefaults.ContainerExpandedElevation,
                    collapsedShadowElevation = if (isFrostedDock) 0.dp else FloatingToolbarDefaults.ContainerCollapsedElevation
                ) {
                    FilledTonalButton(
                        onClick = { showCreateCardDialog = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isFrostedDock) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.84f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("fab_create_card")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Flash",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = { showCreateDeckDialog = true },
                        modifier = Modifier.testTag("toolbar_new_stack_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LibraryAdd,
                            contentDescription = "New Deck",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (isFrostedDock) {
                WatchGlassSurface(
                    shape = CircleShape,
                    transparency = uiState.dockTransparency
                ) {
                    toolbarPill()
                }

                WatchGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    transparency = uiState.dockTransparency,
                    accentTinted = true,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onPlayClick)
                        .testTag("toolbar_practice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Practice",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                            alpha = if (allCards.isNotEmpty()) 1f else 0.45f
                        ),
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                toolbarPill()

                FloatingActionButton(
                    onClick = onPlayClick,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("toolbar_practice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Practice",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                            alpha = if (allCards.isNotEmpty()) 1f else 0.45f
                        ),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    // Add-to-Deck Picker Bottom Sheet (triggered from card 3-dot menu)
    if (cardForDeckPicker != null) {
        val targetCard = cardForDeckPicker!!
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var newDeckName by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { cardForDeckPicker = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Add to Deck",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = targetCard.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (allDecks.isNotEmpty()) {
                    allDecks.forEach { deck ->
                        val count = decksWithStats.firstOrNull { it.deck.id == deck.id }?.cardCount ?: 0
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    onAddCardToDeck(targetCard, deck)
                                    Toast.makeText(context, "Added to ${deck.name}", Toast.LENGTH_SHORT).show()
                                    cardForDeckPicker = null
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = deck.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "$count cards",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newDeckName,
                        onValueChange = { newDeckName = it },
                        placeholder = { Text("Create new deck...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newDeckName.trim()
                            if (clean.isNotBlank()) {
                                onCreateDeckAndAddCard(clean, targetCard)
                                Toast.makeText(context, "Added to $clean", Toast.LENGTH_SHORT).show()
                                cardForDeckPicker = null
                            }
                        },
                        enabled = newDeckName.isNotBlank(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Practice Scope Chooser
    if (showPracticeSetupDialog) {
        PracticeSetupDialog(
            allCards = allCards,
            decksWithStats = decksWithStats,
            initialDeckId = uiState.selectedDeckId,
            onStartPractice = { selectedCards ->
                showPracticeSetupDialog = false
                if (selectedCards.isNotEmpty()) {
                    studyingDeckCards = selectedCards
                }
            },
            onDismiss = { showPracticeSetupDialog = false }
        )
    }

    // Create / Edit Card Dialog
    if (showCreateCardDialog) {
        CardEditorDialog(
            initialCard = null,
            decks = allDecks,
            defaultDeckId = uiState.selectedDeckId,
            onSaveCard = onSaveCard,
            onDismiss = { showCreateCardDialog = false }
        )
    }

    if (editingCard != null) {
        CardEditorDialog(
            initialCard = editingCard,
            decks = allDecks,
            defaultDeckId = editingCard?.deckId,
            onSaveCard = onSaveCard,
            onDismiss = { editingCard = null }
        )
    }

    // Create / Edit Deck Dialog
    if (showCreateDeckDialog) {
        DeckEditorDialog(
            initialDeck = null,
            onSaveDeck = onSaveDeck,
            onDismiss = { showCreateDeckDialog = false }
        )
    }

    if (editingDeckWithStats != null) {
        val target = editingDeckWithStats!!
        DeckEditorDialog(
            initialDeck = target.deck,
            cardCountInDeck = target.cardCount,
            onSaveDeck = onSaveDeck,
            onDeleteDeck = onDeleteDeck,
            onDismiss = { editingDeckWithStats = null }
        )
    }

    // Practice Session Viewer
    if (studyingDeckCards != null) {
        FlashcardDeckViewerDialog(
            allCards = studyingDeckCards!!,
            onMarkReviewed = onMarkReviewed,
            onDismiss = { studyingDeckCards = null }
        )
    }

    // Single Card Share Dialog
    if (sharingCard != null) {
        SingleCardShareDialog(
            card = sharingCard!!,
            authorName = uiState.userName,
            onDismiss = { sharingCard = null }
        )
    }
}

@Composable
private fun ActiveDeckHeaderCard(
    deckWithStats: DeckWithStats,
    onBack: () -> Unit,
    onStudyDeck: () -> Unit,
    onExportDeck: () -> Unit,
    onEditDeck: () -> Unit
) {
    val deck = deckWithStats.deck
    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val accentColor = remember(deck.accentColorHex, fallbackPrimary) {
        try {
            Color(android.graphics.Color.parseColor(deck.accentColorHex))
        } catch (_: Exception) {
            fallbackPrimary
        }
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.2.dp, accentColor.copy(alpha = 0.55f), MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(accentColor)
            )

            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to all decks",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = deck.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = deck.description.ifBlank {
                                    "${deckWithStats.cardCount} cards in deck"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onEditDeck,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit deck",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStudyDeck,
                        enabled = deckWithStats.cardCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Practice Deck", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    FilledTonalButton(
                        onClick = onExportDeck,
                        enabled = deckWithStats.cardCount > 0,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderZip,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Export ZIP", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
