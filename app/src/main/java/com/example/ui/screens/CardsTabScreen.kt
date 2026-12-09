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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.components.CardEditorDialog
import com.example.ui.components.DeckEditorDialog
import com.example.ui.components.DeckStackCard
import com.example.ui.components.FlashCardItem
import com.example.ui.components.FlashcardDeckViewerDialog
import com.example.ui.components.PracticeSetupDialog
import com.example.data.preferences.PreferenceManager
import com.example.ui.components.SingleCardShareDialog
import com.example.ui.components.WatchGlassSurface
import com.example.ui.viewmodel.FlashCardUiState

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
    @Suppress("UNUSED_PARAMETER") onOpenProfileSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var editingCard by remember { mutableStateOf<FlashCard?>(null) }
    var sharingCard by remember { mutableStateOf<FlashCard?>(null) }
    var showCreateCardDialog by remember { mutableStateOf(false) }

    var showCreateDeckDialog by remember { mutableStateOf(false) }
    var editingDeckWithStats by remember { mutableStateOf<DeckWithStats?>(null) }
    var showPracticeSetupDialog by remember { mutableStateOf(false) }
    var studyingDeckCards by remember { mutableStateOf<List<FlashCard>?>(null) }

    val activeDeckWithStats = remember(decksWithStats, uiState.selectedDeckId) {
        uiState.selectedDeckId?.let { id -> decksWithStats.firstOrNull { it.deck.id == id } }
    }

    // Hardware Back returns from inside a Deck to All Decks
    BackHandler(enabled = activeDeckWithStats != null) {
        onSelectDeck(null)
    }

    val pinnedCount = cards.count { it.isPinned }
    val masteredCount = cards.count { it.isMastered }
    val hasActiveFilter = uiState.searchQuery.isNotBlank() || uiState.selectedCategory != null

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("cards_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Deck Detail Header OR Stacks Carousel Overview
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
            } else {
                item(key = "decks_carousel_section") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Style,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Card Stacks (${decksWithStats.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            FilledTonalButton(
                                onClick = { showCreateDeckDialog = true },
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CreateNewFolder,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "New Stack",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (decksWithStats.isEmpty()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Group notes into Card Stacks",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Create decks by subject to track mastery and study one stack at a time.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = { showCreateDeckDialog = true },
                                        shape = MaterialTheme.shapes.small,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text("Create", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 4.dp)
                            ) {
                                items(decksWithStats, key = { it.deck.id }) { item ->
                                    DeckStackCard(
                                        deckWithStats = item,
                                        onOpenDeck = { onSelectDeck(item.deck.id) },
                                        onStudyDeck = {
                                            val deckCards = allCards.filter { it.deckId == item.deck.id }
                                            if (deckCards.isNotEmpty()) {
                                                studyingDeckCards = deckCards
                                            }
                                        },
                                        onEditDeck = { editingDeckWithStats = item },
                                        onExportDeck = {
                                            val deckCards = allCards.filter { it.deckId == item.deck.id }
                                            if (deckCards.isNotEmpty()) {
                                                onExportDeck(deckCards)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search Bar, Optional Category Strip & Stats
            item(key = "search_and_stats") {
                Column {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = if (activeDeckWithStats != null) {
                                    "Search in ${activeDeckWithStats.deck.name}..."
                                } else {
                                    "Search title, markdown notes, stacks..."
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
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cards_search_input")
                    )

                    if (activeDeckWithStats == null && categories.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = uiState.selectedCategory == null,
                                onClick = { onCategorySelect(null) },
                                label = {
                                    Text(
                                        text = if (uiState.selectedCategory == null) "All (${cards.size})" else "All",
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )

                            categories.forEach { category ->
                                val isSelected = uiState.selectedCategory.equals(category, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) onCategorySelect(null) else onCategorySelect(category)
                                    },
                                    label = { Text(category, maxLines = 1) },
                                    shape = MaterialTheme.shapes.small,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Stats Bar with Quick Share/Export Action
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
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
                                text = "${cards.size} Cards",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )

                            if (pinnedCount > 0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "• $pinnedCount Pinned",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1
                                )
                            }

                            if (masteredCount > 0) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "• $masteredCount Mastered",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (cards.isNotEmpty()) {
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
                                    contentDescription = "Share or export deck",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (cards.isEmpty()) {
                item {
                    ElevatedCard(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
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
                                    hasActiveFilter -> "No matching flashcards"
                                    activeDeckWithStats != null -> "No cards in ${activeDeckWithStats.deck.name} yet"
                                    else -> "No flashcards yet"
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
                                    activeDeckWithStats != null -> "Tap '+' below to add the first card to this stack."
                                    else -> "Tap '+' below to create your first markdown flashcard."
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
                items(cards, key = { it.id }) { card ->
                    FlashCardItem(
                        card = card,
                        onEdit = { editingCard = card },
                        onDelete = { onDeleteCard(card) },
                        onTogglePin = { onTogglePin(card) },
                        onMarkReviewed = { isMastered -> onMarkReviewed(card, isMastered) },
                        onShare = { sharingCard = card }
                    )
                }
            }
        }

        // M3 Expressive Floating Bottom Dock (+ Flash | Stacked Cards+ | Separate Play Button)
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
                            contentDescription = "New Stack",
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

    // Practice Scope Chooser (All Decks & Cards vs Choose Decks & Cards)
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

    // Create / Edit Card Dialog (auto-scoped to active deck when inside one)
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val masteryPercent = (deckWithStats.masteryProgress * 100f).toInt().coerceIn(0, 100)

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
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
                                contentDescription = "Back to all stacks",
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
                                    "${deckWithStats.cardCount} cards • ${deckWithStats.masteredCount} mastered"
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
                            contentDescription = "Edit stack",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${deckWithStats.masteredCount} of ${deckWithStats.cardCount} mastered",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$masteryPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LinearWavyProgressIndicator(
                    progress = { deckWithStats.masteryProgress.coerceIn(0f, 1f) },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                )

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
                        Text("Practice Stack", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
