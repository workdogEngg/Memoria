package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.data.model.DeckWithStats
import com.example.util.CardMediaHelper

@Composable
fun DeckStackCard(
    deckWithStats: DeckWithStats,
    onOpenDeck: () -> Unit,
    onStudyDeck: () -> Unit,
    onEditDeck: () -> Unit,
    onExportDeck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val deck = deckWithStats.deck
    val firstCard = deckWithStats.previewCards.firstOrNull()
    var showOverflowMenu by remember { mutableStateOf(false) }

    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val accentColor = remember(deck.accentColorHex, firstCard?.colorHex, fallbackPrimary) {
        val hex = deck.accentColorHex.ifBlank { firstCard?.colorHex ?: "" }
        try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallbackPrimary
        }
    }

    val faceImageRef = remember(deck.coverImageUrl, firstCard) {
        deck.coverImageUrl?.takeIf { it.isNotBlank() }
            ?: firstCard?.let { resolveCardThumbnailRef(it) }
    }
    val cardShape = MaterialTheme.shapes.large

    // Layered stack silhouette with physical shadows peeking along the RIGHT and BOTTOM edges
    Box(modifier = modifier.fillMaxWidth()) {
        // Back stack shadow layer #2 (bottom-right)
        Surface(
            shape = cardShape,
            color = accentColor.copy(alpha = 0.24f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
            modifier = Modifier
                .matchParentSize()
                .padding(start = 10.dp, top = 10.dp)
        ) {}

        // Middle stack shadow layer #1 (bottom-right)
        Surface(
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.52f)),
            modifier = Modifier
                .matchParentSize()
                .padding(start = 5.dp, top = 5.dp, end = 5.dp, bottom = 5.dp)
        ) {}

        // Front Deck Card (matches FlashCardItem full-width YouTube-style form factor)
        ElevatedCard(
            shape = cardShape,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp, bottom = 10.dp)
                .clip(cardShape)
                .clickable(onClick = onOpenDeck)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Banner / First Card Face Thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.90f),
                                    accentColor.copy(alpha = 0.52f)
                                )
                            )
                        )
                ) {
                    if (!faceImageRef.isNullOrBlank()) {
                        val coverModel = remember(faceImageRef) {
                            CardMediaHelper.resolveImageModel(context, faceImageRef)
                        }
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(coverModel)
                                .crossfade(true)
                                .build(),
                            contentDescription = deck.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.24f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.52f)
                                        )
                                    )
                                )
                        )
                    } else if (firstCard != null) {
                        // First card's title face when no thumbnail image exists yet
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 40.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = firstCard.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Style,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    // Top-left semi-transparent tag badge (YouTube-style overlay)
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = Color.Black.copy(alpha = 0.54f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = (firstCard?.category ?: "DECK").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Top-right pinned badge
                    if (deck.isPinned) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.54f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = "Pinned Deck",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Bottom-right YouTube playlist-style count badge
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Style,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (deckWithStats.cardCount == 1) "1 card" else "${deckWithStats.cardCount} cards",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Bottom Metadata Row (YouTube Playlist style: Title + Subtitle + 3-dot Menu)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deck.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = deck.description.ifBlank {
                                if (firstCard != null) {
                                    "Deck • ${firstCard.title}"
                                } else {
                                    "Empty deck • Tap to open"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Deck options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            if (deckWithStats.cardCount > 0) {
                                DropdownMenuItem(
                                    text = { Text("Practice Deck") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onStudyDeck()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Edit Deck") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    onEditDeck()
                                }
                            )
                            if (deckWithStats.cardCount > 0) {
                                HorizontalDivider(thickness = 0.5.dp)
                                DropdownMenuItem(
                                    text = { Text("Export ZIP") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.FolderZip,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onExportDeck()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
