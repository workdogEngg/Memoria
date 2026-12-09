package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DeckWithStats
import com.example.data.model.FlashCard

private enum class PracticeMode { ALL, CUSTOM }

@Composable
fun PracticeSetupDialog(
    allCards: List<FlashCard>,
    decksWithStats: List<DeckWithStats>,
    initialDeckId: Long? = null,
    onStartPractice: (List<FlashCard>) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember {
        mutableStateOf(if (initialDeckId != null) PracticeMode.CUSTOM else PracticeMode.ALL)
    }
    // 0 = Stacks, 1 = Individual Cards
    var customSubTab by remember { mutableIntStateOf(0) }
    var selectedDeckIds by remember {
        mutableStateOf(if (initialDeckId != null) setOf(initialDeckId) else emptySet())
    }
    var includeUnassigned by remember { mutableStateOf(false) }
    var selectedCardIds by remember { mutableStateOf(emptySet<Long>()) }
    var unmasteredOnly by remember { mutableStateOf(false) }
    var cardFilterQuery by remember { mutableStateOf("") }

    val unassignedCards = remember(allCards) { allCards.filter { it.deckId == null } }
    val deckNameById = remember(decksWithStats) {
        decksWithStats.associate { it.deck.id to it.deck.name }
    }

    val baseSelectedCards = remember(
        mode,
        allCards,
        selectedDeckIds,
        includeUnassigned,
        selectedCardIds
    ) {
        when (mode) {
            PracticeMode.ALL -> allCards
            PracticeMode.CUSTOM -> allCards.filter { card ->
                val inDeck = card.deckId != null && card.deckId in selectedDeckIds
                val inUnassigned = card.deckId == null && includeUnassigned
                val pickedDirectly = card.id in selectedCardIds
                inDeck || inUnassigned || pickedDirectly
            }
        }
    }

    val finalPracticeCards = remember(baseSelectedCards, unmasteredOnly) {
        if (unmasteredOnly) baseSelectedCards.filter { !it.isMastered } else baseSelectedCards
    }

    val filteredCardsForPicker = remember(allCards, cardFilterQuery, deckNameById) {
        val q = cardFilterQuery.trim()
        if (q.isBlank()) {
            allCards
        } else {
            allCards.filter { card ->
                card.title.contains(q, ignoreCase = true) ||
                    card.category.contains(q, ignoreCase = true) ||
                    (card.deckId?.let { deckNameById[it]?.contains(q, ignoreCase = true) } == true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("practice_setup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Practice Session",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Choose what you want to review",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Mode Switcher: All Decks & Cards vs Choose Decks & Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PracticeModeOptionCard(
                        title = "All Decks & Cards",
                        subtitle = "${allCards.size} total cards",
                        selected = mode == PracticeMode.ALL,
                        onClick = { mode = PracticeMode.ALL },
                        modifier = Modifier.weight(1f)
                    )
                    PracticeModeOptionCard(
                        title = "Choose Decks & Cards",
                        subtitle = if (mode == PracticeMode.CUSTOM) {
                            "${baseSelectedCards.size} selected"
                        } else {
                            "Pick stacks or cards"
                        },
                        selected = mode == PracticeMode.CUSTOM,
                        onClick = { mode = PracticeMode.CUSTOM },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Custom Picker Area
                if (mode == PracticeMode.CUSTOM) {
                    Spacer(modifier = Modifier.height(14.dp))

                    // Sub-tabs: Stacks vs Individual Cards + Quick Clear
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val stackSelCount = selectedDeckIds.size + if (includeUnassigned) 1 else 0
                            FilterChip(
                                selected = customSubTab == 0,
                                onClick = { customSubTab = 0 },
                                label = {
                                    Text(
                                        text = if (stackSelCount > 0) "Stacks ($stackSelCount)" else "Stacks",
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Style,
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
                            FilterChip(
                                selected = customSubTab == 1,
                                onClick = { customSubTab = 1 },
                                label = {
                                    Text(
                                        text = if (selectedCardIds.isNotEmpty()) {
                                            "Cards (${selectedCardIds.size})"
                                        } else {
                                            "Cards"
                                        },
                                        maxLines = 1
                                    )
                                },
                                shape = MaterialTheme.shapes.small,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }

                        if (selectedDeckIds.isNotEmpty() || includeUnassigned || selectedCardIds.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    selectedDeckIds = emptySet()
                                    includeUnassigned = false
                                    selectedCardIds = emptySet()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (customSubTab == 0) {
                        // Stacks Selector
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                        ) {
                            if (decksWithStats.isEmpty() && unassignedCards.isEmpty()) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp)
                                ) {
                                    Text(
                                        text = "No stacks available yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                    items(decksWithStats, key = { it.deck.id }) { item ->
                                        val isChecked = item.deck.id in selectedDeckIds
                                        val fallbackPrimary = MaterialTheme.colorScheme.primary
                                        val accent = remember(item.deck.accentColorHex, fallbackPrimary) {
                                            try {
                                                Color(android.graphics.Color.parseColor(item.deck.accentColorHex))
                                            } catch (_: Exception) {
                                                fallbackPrimary
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedDeckIds = if (isChecked) {
                                                        selectedDeckIds - item.deck.id
                                                    } else {
                                                        selectedDeckIds + item.deck.id
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedDeckIds = if (checked) {
                                                        selectedDeckIds + item.deck.id
                                                    } else {
                                                        selectedDeckIds - item.deck.id
                                                    }
                                                }
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.deck.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.cardCount} cards • ${item.masteredCount} mastered",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    }

                                    if (unassignedCards.isNotEmpty()) {
                                        item(key = "unassigned_cards_row") {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { includeUnassigned = !includeUnassigned }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Checkbox(
                                                    checked = includeUnassigned,
                                                    onCheckedChange = { includeUnassigned = it }
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.outline)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Unassigned Cards",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = "${unassignedCards.size} cards not in any stack",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Individual Cards Selector
                        OutlinedTextField(
                            value = cardFilterQuery,
                            onValueChange = { cardFilterQuery = it },
                            placeholder = { Text("Filter cards...", maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (cardFilterQuery.isNotEmpty()) {
                                    IconButton(onClick = { cardFilterQuery = "" }) {
                                        Icon(
                                            Icons.Filled.Clear,
                                            contentDescription = "Clear",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                items(filteredCardsForPicker, key = { it.id }) { card ->
                                    val includedByDeck = (card.deckId != null && card.deckId in selectedDeckIds) ||
                                        (card.deckId == null && includeUnassigned)
                                    val isChecked = card.id in selectedCardIds || includedByDeck
                                    val subtitle = buildString {
                                        val deckName = card.deckId?.let { deckNameById[it] }
                                        append(deckName ?: card.category)
                                        if (card.isMastered) append(" • Mastered")
                                        if (includedByDeck) append(" • via Stack")
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (!includedByDeck) {
                                                    selectedCardIds = if (card.id in selectedCardIds) {
                                                        selectedCardIds - card.id
                                                    } else {
                                                        selectedCardIds + card.id
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            enabled = !includedByDeck,
                                            onCheckedChange = { checked ->
                                                selectedCardIds = if (checked) {
                                                    selectedCardIds + card.id
                                                } else {
                                                    selectedCardIds - card.id
                                                }
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = card.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Optional Unmastered Filter
                val unmasteredCount = baseSelectedCards.count { !it.isMastered }
                FilterChip(
                    selected = unmasteredOnly,
                    onClick = { unmasteredOnly = !unmasteredOnly },
                    label = {
                        Text("Unmastered only ($unmasteredCount)")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (unmasteredOnly) Icons.Filled.Check else Icons.Filled.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Start Practice CTA
                Button(
                    onClick = { onStartPractice(finalPracticeCards) },
                    enabled = finalPracticeCards.isNotEmpty(),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_start_practice")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (finalPracticeCards.isEmpty()) {
                            "Select at least 1 card"
                        } else {
                            "Start Practice (${finalPracticeCards.size})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PracticeModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
