package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.data.model.FlashCard
import com.example.util.CardMediaHelper
import kotlinx.coroutines.launch

private val MARKDOWN_IMAGE_REGEX = Regex("""!\[[^]]*]\(([^)]+)\)""")
private val RAW_URL_REGEX = Regex("""https?://[^\s)\]>"]+""")

internal fun resolveCardThumbnailRef(card: FlashCard): String? {
    val explicit = card.imageUrl?.trim()?.takeIf { it.isNotBlank() }
    if (explicit != null) return explicit

    val markdown = card.contentMarkdown
    if (markdown.isBlank()) return null

    RAW_URL_REGEX.findAll(markdown).forEach { match ->
        val ytId = CardMediaHelper.extractYouTubeVideoId(match.value)
        if (ytId != null) return CardMediaHelper.getYouTubeThumbUrl(ytId)
    }

    val mdImg = MARKDOWN_IMAGE_REGEX.find(markdown)?.groupValues?.getOrNull(1)?.trim()
    if (!mdImg.isNullOrBlank()) return mdImg

    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashCardItem(
    card: FlashCard,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onShare: () -> Unit,
    onAddToDeck: () -> Unit = {},
    onRemoveFromDeck: () -> Unit = {},
    onUpdateImage: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isFlipped by remember(card.id) { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showThumbnailEditor by remember { mutableStateOf(false) }
    var showUnsplashPicker by remember { mutableStateOf(false) }

    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_flip"
    )

    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val cardAccentColor = remember(card.colorHex, fallbackPrimary) {
        try {
            Color(android.graphics.Color.parseColor(card.colorHex))
        } catch (_: Exception) {
            fallbackPrimary
        }
    }

    val resolvedThumbRef = remember(card.imageUrl, card.contentMarkdown) {
        resolveCardThumbnailRef(card)
    }
    val cardShape = MaterialTheme.shapes.large
    val isInDeck = card.deckId != null

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val localPath = CardMediaHelper.copyUriToBannerPath(context, uri)
            onUpdateImage(localPath ?: uri.toString())
            showThumbnailEditor = false
        }
    }

    ElevatedCard(
        shape = cardShape,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("flashcard_item_${card.id}")
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .clip(cardShape)
            .border(
                width = 1.dp,
                color = cardAccentColor.copy(alpha = 0.35f),
                shape = cardShape
            )
    ) {
        if (rotation <= 90f) {
            // ==================== FRONT SIDE ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isFlipped = true }
            ) {
                // YouTube-style Banner Thumbnail with Semi-Transparent Category Overlay
                CardBannerHeader(
                    thumbnailRef = resolvedThumbRef,
                    category = card.category,
                    accentColor = cardAccentColor,
                    isPinned = card.isPinned,
                    heightDp = if (resolvedThumbRef != null) 168 else 62,
                    showEditThumbnailButton = false,
                    onEditThumbnailClick = {}
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 2.dp, end = 4.dp)
                        )

                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Card options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            CardActionsDropdown(
                                expanded = showOverflowMenu,
                                isPinned = card.isPinned,
                                isInDeck = isInDeck,
                                onDismiss = { showOverflowMenu = false },
                                onTogglePin = {
                                    showOverflowMenu = false
                                    onTogglePin()
                                },
                                onAddToDeck = {
                                    showOverflowMenu = false
                                    onAddToDeck()
                                },
                                onRemoveFromDeck = {
                                    showOverflowMenu = false
                                    onRemoveFromDeck()
                                },
                                onEdit = {
                                    showOverflowMenu = false
                                    onEdit()
                                },
                                onShare = {
                                    showOverflowMenu = false
                                    onShare()
                                },
                                onRequestDelete = {
                                    showOverflowMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Single Flip Button
                    FilledTonalButton(
                        onClick = { isFlipped = true },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                            .height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FlipCameraAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Flip",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        } else {
            // ==================== BACK / CONTENT VIEW ====================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f }
            ) {
                // Banner inside Content View + Edit Thumbnail Icon
                CardBannerHeader(
                    thumbnailRef = resolvedThumbRef,
                    category = card.category,
                    accentColor = cardAccentColor,
                    isPinned = false,
                    heightDp = if (resolvedThumbRef != null) 140 else 58,
                    showEditThumbnailButton = true,
                    onEditThumbnailClick = { showThumbnailEditor = true }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Card options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            CardActionsDropdown(
                                expanded = showOverflowMenu,
                                isPinned = card.isPinned,
                                isInDeck = isInDeck,
                                onDismiss = { showOverflowMenu = false },
                                onTogglePin = {
                                    showOverflowMenu = false
                                    onTogglePin()
                                },
                                onAddToDeck = {
                                    showOverflowMenu = false
                                    onAddToDeck()
                                },
                                onRemoveFromDeck = {
                                    showOverflowMenu = false
                                    onRemoveFromDeck()
                                },
                                onEdit = {
                                    showOverflowMenu = false
                                    onEdit()
                                },
                                onShare = {
                                    showOverflowMenu = false
                                    onShare()
                                },
                                onRequestDelete = {
                                    showOverflowMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (card.contentMarkdown.isBlank()) {
                        Text(
                            text = "No content added yet. Tap the menu above to edit this card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        MarkdownRenderer(
                            markdown = card.contentMarkdown,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            accentColor = cardAccentColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Single Flip Button
                    FilledTonalButton(
                        onClick = { isFlipped = false },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FlipCameraAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Flip",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    // In-Content Thumbnail Editor Bottom Sheet (Gallery, Different Link/URL, Unsplash, Remove)
    if (showThumbnailEditor) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var linkInput by remember(card.imageUrl) { mutableStateOf("") }
        var isResolvingLink by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showThumbnailEditor = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Edit Card Thumbnail",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pick from your gallery, search photos, or paste any image or video link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = {
                            showThumbnailEditor = false
                            showUnsplashPicker = true
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Search", maxLines = 1, softWrap = false)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    label = { Text("Image or Web / YouTube Link") },
                    placeholder = { Text("https://...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!card.imageUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                onUpdateImage(null)
                                showThumbnailEditor = false
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove", maxLines = 1, softWrap = false)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = {
                            val raw = linkInput.trim()
                            if (raw.isBlank() || isResolvingLink) return@Button
                            val normalized = CardMediaHelper.normalizeUrl(raw)
                            val ytId = CardMediaHelper.extractYouTubeVideoId(normalized)
                            if (ytId != null) {
                                onUpdateImage(CardMediaHelper.getYouTubeThumbUrl(ytId))
                                showThumbnailEditor = false
                                return@Button
                            }
                            val lower = normalized.lowercase().substringBefore("?")
                            val looksLikeDirectImage = lower.endsWith(".jpg") ||
                                lower.endsWith(".jpeg") ||
                                lower.endsWith(".png") ||
                                lower.endsWith(".webp") ||
                                lower.endsWith(".gif")
                            if (looksLikeDirectImage) {
                                onUpdateImage(normalized)
                                showThumbnailEditor = false
                                return@Button
                            }
                            isResolvingLink = true
                            coroutineScope.launch {
                                try {
                                    val meta = CardMediaHelper.fetchLinkMetadata(normalized)
                                    val resolved = meta?.imageUrl?.takeIf { it.isNotBlank() } ?: normalized
                                    onUpdateImage(resolved)
                                    showThumbnailEditor = false
                                } catch (_: Exception) {
                                    onUpdateImage(normalized)
                                    Toast.makeText(context, "Attached direct URL", Toast.LENGTH_SHORT).show()
                                    showThumbnailEditor = false
                                } finally {
                                    isResolvingLink = false
                                }
                            }
                        },
                        enabled = linkInput.isNotBlank() && !isResolvingLink,
                        shape = MaterialTheme.shapes.small
                    ) {
                        if (isResolvingLink) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text("Apply Link", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showUnsplashPicker) {
        UnsplashImagePickerModal(
            title = "Select Thumbnail Photo",
            subtitle = "Choose a thumbnail image for this card",
            onPhotoSelected = { photo ->
                onUpdateImage(photo.regularUrl)
                showUnsplashPicker = false
            },
            onDismiss = { showUnsplashPicker = false }
        )
    }

    // Safe Delete Confirmation Dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = MaterialTheme.shapes.large,
            title = {
                Text(
                    text = "Delete Flashcard?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "\"${card.title}\" will be permanently removed from your vault.",
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CardBannerHeader(
    thumbnailRef: String?,
    category: String,
    accentColor: Color,
    isPinned: Boolean,
    heightDp: Int,
    showEditThumbnailButton: Boolean,
    onEditThumbnailClick: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.85f),
                        accentColor.copy(alpha = 0.45f)
                    )
                )
            )
    ) {
        if (!thumbnailRef.isNullOrBlank()) {
            val imageModel = remember(thumbnailRef) {
                CardMediaHelper.resolveImageModel(context, thumbnailRef)
            }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageModel)
                    .crossfade(true)
                    .build(),
                contentDescription = "Card Thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.30f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.20f)
                            )
                        )
                    )
            )
        }

        // Semi-transparent Category Tag Overlay (YouTube badge style)
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = Color.Black.copy(alpha = 0.54f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (showEditThumbnailButton) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(32.dp)
            ) {
                IconButton(
                    onClick = onEditThumbnailClick,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = if (thumbnailRef != null) Icons.Filled.Edit else Icons.Filled.AddPhotoAlternate,
                        contentDescription = "Edit thumbnail",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else if (isPinned) {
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
                        contentDescription = "Pinned card",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CardActionsDropdown(
    expanded: Boolean,
    isPinned: Boolean,
    isInDeck: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onAddToDeck: () -> Unit,
    onRemoveFromDeck: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        if (isInDeck) {
            DropdownMenuItem(
                text = { Text("Remove from deck") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.RemoveCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = onRemoveFromDeck
            )
        } else {
            DropdownMenuItem(
                text = { Text("Add to deck") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.LibraryAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = onAddToDeck
            )
        }
        DropdownMenuItem(
            text = { Text(if (isPinned) "Unpin Card" else "Pin Card") },
            leadingIcon = {
                Icon(
                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onTogglePin
        )
        DropdownMenuItem(
            text = { Text("Edit Card") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onEdit
        )
        DropdownMenuItem(
            text = { Text("Share Card") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onShare
        )
        HorizontalDivider(thickness = 0.5.dp)
        DropdownMenuItem(
            text = {
                Text(
                    text = "Delete",
                    color = MaterialTheme.colorScheme.error
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            },
            onClick = onRequestDelete
        )
    }
}
