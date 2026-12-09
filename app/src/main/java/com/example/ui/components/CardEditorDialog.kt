package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.data.model.Deck
import com.example.data.model.FlashCard
import com.example.util.CardMediaHelper
import kotlinx.coroutines.launch

private enum class ImageSearchTarget { NONE, BANNER, INLINE }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CardEditorDialog(
    initialCard: FlashCard? = null,
    decks: List<Deck> = emptyList(),
    defaultDeckId: Long? = null,
    onSaveCard: (FlashCard) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            targetValue != SheetValue.Hidden
        }
    )

    val initialDeck = remember(initialCard, defaultDeckId, decks) {
        val targetId = initialCard?.deckId ?: defaultDeckId
        if (targetId != null) {
            decks.firstOrNull { it.id == targetId }
        } else {
            initialCard?.category?.let { cat ->
                decks.firstOrNull { it.name.equals(cat, ignoreCase = true) }
            }
        }
    }

    var title by remember { mutableStateOf(initialCard?.title ?: "") }
    var lastAutoFilledTitle by remember { mutableStateOf<String?>(null) }
    var markdownValue by remember {
        val initialText = initialCard?.contentMarkdown ?: ""
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(initialText.length)))
    }
    var imageUrl by remember { mutableStateOf<String?>(initialCard?.imageUrl) }
    var selectedDeckId by remember { mutableStateOf<Long?>(initialCard?.deckId ?: initialDeck?.id) }
    var category by remember { mutableStateOf(initialCard?.category ?: initialDeck?.name ?: "General") }
    var isPinned by remember { mutableStateOf(initialCard?.isPinned ?: false) }
    var colorHex by remember {
        mutableStateOf(initialCard?.colorHex ?: initialDeck?.accentColorHex ?: "#6366F1")
    }

    // Quick YouTube / URL auto-fill state
    var quickImportUrl by remember { mutableStateOf("") }
    var isFetchingQuickUrl by remember { mutableStateOf(false) }

    // Editor modals state
    var showLivePreview by remember { mutableStateOf(true) }
    var imageSearchTarget by remember { mutableStateOf(ImageSearchTarget.NONE) }
    var showBannerUrlDialog by remember { mutableStateOf(false) }
    var customBannerUrlInput by remember { mutableStateOf("") }

    // Inline Markdown Image modal state
    var showInlineImageSheet by remember { mutableStateOf(false) }
    var inlineImageUrlInput by remember { mutableStateOf("") }
    var inlineImageCaptionInput by remember { mutableStateOf("") }

    // Inline Markdown Link / YouTube modal state
    var showInlineLinkSheet by remember { mutableStateOf(false) }
    var inlineLinkUrlInput by remember { mutableStateOf("") }
    var inlineLinkLabelInput by remember { mutableStateOf("") }
    var inlineLinkApplyBanner by remember { mutableStateOf(false) }
    var inlineLinkFetchedThumb by remember { mutableStateOf<String?>(null) }
    var isFetchingInlineLink by remember { mutableStateOf(false) }

    // Cursor-aware Markdown helper: wraps selection or places cursor inside tags
    fun insertMarkdown(prefix: String, suffix: String = "", newLineIfNeeded: Boolean = false) {
        val text = markdownValue.text
        val start = markdownValue.selection.min.coerceIn(0, text.length)
        val end = markdownValue.selection.max.coerceIn(0, text.length)

        val before = text.substring(0, start)
        val selected = text.substring(start, end)
        val after = text.substring(end)

        val needsLeadingNewline = newLineIfNeeded && before.isNotEmpty() && !before.endsWith("\n")
        val leading = if (needsLeadingNewline) "\n" else ""

        val inserted = "$leading$prefix$selected$suffix"
        val newText = before + inserted + after

        val newCursor = if (selected.isEmpty() && suffix.isNotEmpty()) {
            start + leading.length + prefix.length
        } else {
            start + inserted.length
        }

        markdownValue = TextFieldValue(
            text = newText,
            selection = TextRange(newCursor)
        )
    }

    fun insertStandaloneMarkdownBlock(blockLine: String) {
        val text = markdownValue.text
        val pos = markdownValue.selection.max.coerceIn(0, text.length)
        val before = text.substring(0, pos)
        val after = text.substring(pos)

        val leading = when {
            before.isEmpty() -> ""
            before.endsWith("\n\n") -> ""
            before.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        val trailing = if (after.isNotEmpty() && !after.startsWith("\n")) "\n\n" else "\n"

        val inserted = "$leading$blockLine$trailing"
        val newText = before + inserted + after
        markdownValue = TextFieldValue(
            text = newText,
            selection = TextRange(before.length + inserted.length)
        )
    }

    // Banner Photo picker launcher
    val bannerPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val localPath = CardMediaHelper.copyUriToBannerPath(context, uri)
            imageUrl = localPath ?: uri.toString()
        }
    }

    // Inline Markdown Photo picker launcher
    val inlinePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val localRef = CardMediaHelper.copyUriToInlineImageRef(context, uri)
            if (localRef != null) {
                val caption = inlineImageCaptionInput.trim()
                insertStandaloneMarkdownBlock("![$caption]($localRef)")
                inlineImageCaptionInput = ""
                showInlineImageSheet = false
            } else {
                Toast.makeText(context, "Could not save selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val availableColors = listOf(
        "#6366F1" to "Indigo",
        "#059669" to "Emerald",
        "#D97706" to "Amber",
        "#DC2626" to "Rose",
        "#2563EB" to "Blue",
        "#7C3AED" to "Violet",
        "#0D9488" to "Teal",
        "#EA580C" to "Orange"
    )

    val standardCategories = listOf(
        "General", "Science", "Coding", "Philosophy",
        "Languages", "Geography", "Lifestyle", "Study", "Art"
    )

    val existingDeckNamesLower = remember(decks) {
        decks.map { it.name.trim().lowercase() }.toSet()
    }
    val extraCategories = remember(existingDeckNamesLower) {
        standardCategories.filter { it.lowercase() !in existingDeckNamesLower }
    }

    val fallbackPrimary = MaterialTheme.colorScheme.primary
    val activeAccentColor = remember(colorHex, fallbackPrimary) {
        try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (_: Exception) {
            fallbackPrimary
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialCard == null) "Create Flashcard" else "Edit Flashcard",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin card",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Unified Scrollable Editor + Live Preview
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Quick Auto-Fill from YouTube / Web URL Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircleOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Auto-Fill from YouTube or Web URL",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = quickImportUrl,
                                onValueChange = { quickImportUrl = it },
                                placeholder = {
                                    Text(
                                        text = "Paste YouTube or article URL...",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )

                            FilledTonalButton(
                                onClick = {
                                    val raw = quickImportUrl.trim()
                                    if (raw.isBlank() || isFetchingQuickUrl) return@FilledTonalButton
                                    isFetchingQuickUrl = true
                                    coroutineScope.launch {
                                        try {
                                            val meta = CardMediaHelper.fetchLinkMetadata(raw)
                                            if (meta != null) {
                                                if (title.isBlank() || title == lastAutoFilledTitle) {
                                                    title = meta.title
                                                    lastAutoFilledTitle = meta.title
                                                }
                                                if (!meta.imageUrl.isNullOrBlank()) {
                                                    imageUrl = meta.imageUrl
                                                }
                                                if (!markdownValue.text.contains(meta.url, ignoreCase = true)) {
                                                    val safeLabel = meta.title
                                                        .replace("[", "(")
                                                        .replace("]", ")")
                                                    insertStandaloneMarkdownBlock("[$safeLabel](${meta.url})")
                                                }
                                                quickImportUrl = ""
                                                Toast.makeText(
                                                    context,
                                                    if (meta.isYouTube) "Loaded YouTube title, banner & preview" else "Loaded URL metadata",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(context, "Could not fetch URL metadata", Toast.LENGTH_SHORT).show()
                                            }
                                        } finally {
                                            isFetchingQuickUrl = false
                                        }
                                    }
                                },
                                enabled = quickImportUrl.isNotBlank() && !isFetchingQuickUrl,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                            ) {
                                if (isFetchingQuickUrl) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Fetch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Card Title / Front Question
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Front Prompt / Card Title *") },
                    placeholder = { Text("e.g., What is Spaced Repetition?") },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Markdown Header + Inline Live Preview Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Markdown Notes & Answer *",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    FilterChip(
                        selected = showLivePreview,
                        onClick = { showLivePreview = !showLivePreview },
                        label = {
                            Text(
                                text = if (showLivePreview) "Preview On" else "Preview Off",
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (showLivePreview) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Formatting + Rich Media Toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MarkdownIconToolButton(
                        icon = Icons.Filled.AddPhotoAlternate,
                        label = "Image",
                        accent = true
                    ) {
                        inlineImageUrlInput = ""
                        inlineImageCaptionInput = ""
                        showInlineImageSheet = true
                    }
                    MarkdownIconToolButton(
                        icon = Icons.Filled.AddLink,
                        label = "Link / YT",
                        accent = true
                    ) {
                        val selectedText = markdownValue.text.substring(
                            markdownValue.selection.min.coerceIn(0, markdownValue.text.length),
                            markdownValue.selection.max.coerceIn(0, markdownValue.text.length)
                        )
                        inlineLinkLabelInput = selectedText
                        inlineLinkUrlInput = ""
                        inlineLinkFetchedThumb = null
                        inlineLinkApplyBanner = imageUrl.isNullOrBlank()
                        showInlineLinkSheet = true
                    }
                    MarkdownToolButton("H1") { insertMarkdown("# ", newLineIfNeeded = true) }
                    MarkdownToolButton("H2") { insertMarkdown("## ", newLineIfNeeded = true) }
                    MarkdownToolButton("B") { insertMarkdown("**", "**") }
                    MarkdownToolButton("I") { insertMarkdown("*", "*") }
                    MarkdownToolButton("Quote") { insertMarkdown("> ", newLineIfNeeded = true) }
                    MarkdownToolButton("List") { insertMarkdown("- ", newLineIfNeeded = true) }
                    MarkdownToolButton("Task") { insertMarkdown("- [ ] ", newLineIfNeeded = true) }
                    MarkdownToolButton("`Code`") { insertMarkdown("`", "`") }
                    MarkdownToolButton("```Block```") {
                        insertMarkdown("```\n", "\n```", newLineIfNeeded = true)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Markdown Text Field
                OutlinedTextField(
                    value = markdownValue,
                    onValueChange = { markdownValue = it },
                    placeholder = {
                        Text(
                            "Type notes, paste a YouTube URL on its own line for a video card, or tap Image / Link above."
                        )
                    },
                    minLines = 5,
                    maxLines = 12,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Merged Inline Live Preview Card
                AnimatedVisibility(visible = showLivePreview) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = activeAccentColor.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .background(activeAccentColor)
                                )

                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "LIVE PREVIEW",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = activeAccentColor
                                        )
                                        Text(
                                            text = category,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = title.ifBlank { "Card Title Preview" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (imageUrl != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        val bannerModel = remember(imageUrl) {
                                            CardMediaHelper.resolveImageModel(context, imageUrl!!)
                                        }
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(bannerModel)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = "Card Image Preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(130.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (markdownValue.text.isBlank()) {
                                        Text(
                                            text = "Formatted Markdown, inline images, and YouTube previews appear here as you type.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        MarkdownRenderer(
                                            markdown = markdownValue.text,
                                            textColor = MaterialTheme.colorScheme.onSurface,
                                            accentColor = activeAccentColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Banner Image Section
                Text(
                    text = "Card Banner Image (Optional)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (imageUrl != null) {
                    val bannerModel = remember(imageUrl) {
                        CardMediaHelper.resolveImageModel(context, imageUrl!!)
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(bannerModel)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Card Image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                IconButton(
                                    onClick = { imageUrl = null },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove Image",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Single-line Banner Source Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { imageSearchTarget = ImageSearchTarget.BANNER },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Search",
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            bannerPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Gallery",
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showBannerUrlDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "URL",
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Deck / Stack Selection
                Text(
                    text = if (decks.isNotEmpty()) "Card Stack / Deck" else "Stack / Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    decks.forEach { deck ->
                        val isSelected = selectedDeckId == deck.id ||
                            (selectedDeckId == null && category.equals(deck.name, ignoreCase = true))
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedDeckId = deck.id
                                category = deck.name
                                if (initialCard == null) {
                                    colorHex = deck.accentColorHex
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Style,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = { Text(deck.name, fontSize = 12.sp, maxLines = 1) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }

                    extraCategories.forEach { cat ->
                        val isSelected = selectedDeckId == null && category.equals(cat, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedDeckId = null
                                category = cat
                            },
                            label = { Text(cat, fontSize = 12.sp, maxLines = 1) },
                            shape = RoundedCornerShape(10.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Color Accent Picker
                Text(
                    text = "Card Accent Color",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    availableColors.forEach { (hex, _) ->
                        val color = try {
                            Color(android.graphics.Color.parseColor(hex))
                        } catch (_: Exception) {
                            MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (colorHex == hex) 3.dp else 1.dp,
                                    color = if (colorHex == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Save / Cancel Bottom Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val card = initialCard?.copy(
                                title = title.trim(),
                                contentMarkdown = markdownValue.text.trim(),
                                imageUrl = imageUrl,
                                category = category,
                                isPinned = isPinned,
                                colorHex = colorHex,
                                deckId = selectedDeckId
                            ) ?: FlashCard(
                                title = title.trim(),
                                contentMarkdown = markdownValue.text.trim(),
                                imageUrl = imageUrl,
                                category = category,
                                isPinned = isPinned,
                                colorHex = colorHex,
                                deckId = selectedDeckId
                            )
                            onSaveCard(card)
                            onDismiss()
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text("Save Card", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Shared Photo Search Modal (for Banner or Inline Markdown Image)
    if (imageSearchTarget != ImageSearchTarget.NONE) {
        val isBanner = imageSearchTarget == ImageSearchTarget.BANNER
        UnsplashImagePickerModal(
            title = if (isBanner) "Select Banner Photo" else "Insert Inline Photo",
            subtitle = if (isBanner) "Choose a banner image for this flashcard" else "Insert a photo directly into your notes",
            onPhotoSelected = { photo ->
                if (isBanner) {
                    imageUrl = photo.regularUrl
                } else {
                    val caption = inlineImageCaptionInput.trim()
                        .ifBlank { photo.description?.take(60).orEmpty() }
                        .replace("[", "(")
                        .replace("]", ")")
                    insertStandaloneMarkdownBlock("![$caption](${photo.regularUrl})")
                    inlineImageCaptionInput = ""
                    showInlineImageSheet = false
                }
                imageSearchTarget = ImageSearchTarget.NONE
            },
            onDismiss = { imageSearchTarget = ImageSearchTarget.NONE }
        )
    }

    // Modal for Banner Image URL Input
    if (showBannerUrlDialog) {
        ModalBottomSheet(
            onDismissRequest = { showBannerUrlDialog = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Enter Banner Image URL",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = customBannerUrlInput,
                    onValueChange = { customBannerUrlInput = it },
                    placeholder = { Text("https://example.com/image.jpg") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = { showBannerUrlDialog = false }) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        if (customBannerUrlInput.isNotBlank()) {
                            imageUrl = CardMediaHelper.normalizeUrl(customBannerUrlInput)
                            showBannerUrlDialog = false
                            customBannerUrlInput = ""
                        }
                    }) {
                        Text("Attach")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Modal for Inserting an Inline Markdown Image
    if (showInlineImageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInlineImageSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Insert Image in Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = inlineImageCaptionInput,
                    onValueChange = { inlineImageCaptionInput = it },
                    label = { Text("Caption (Optional)") },
                    placeholder = { Text("e.g., RC Low-Pass Filter Diagram") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            inlinePhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Gallery", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }

                    OutlinedButton(
                        onClick = { imageSearchTarget = ImageSearchTarget.INLINE },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Search Web", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inlineImageUrlInput,
                    onValueChange = { inlineImageUrlInput = it },
                    label = { Text("Or Paste Direct Image URL") },
                    placeholder = { Text("https://example.com/diagram.png") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = { showInlineImageSheet = false }) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (inlineImageUrlInput.isNotBlank()) {
                                val safeUrl = CardMediaHelper.normalizeUrl(inlineImageUrlInput)
                                val safeCaption = inlineImageCaptionInput.trim()
                                    .replace("[", "(")
                                    .replace("]", ")")
                                insertStandaloneMarkdownBlock("![$safeCaption]($safeUrl)")
                                inlineImageUrlInput = ""
                                inlineImageCaptionInput = ""
                                showInlineImageSheet = false
                            }
                        },
                        enabled = inlineImageUrlInput.isNotBlank()
                    ) {
                        Text("Insert Image")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Modal for Inserting a Clickable Link or YouTube Preview Card
    if (showInlineLinkSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInlineLinkSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Insert Link or YouTube Video",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inlineLinkUrlInput,
                        onValueChange = { inlineLinkUrlInput = it },
                        label = { Text("URL *") },
                        placeholder = { Text("https://youtu.be/... or article URL") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalButton(
                        onClick = {
                            val raw = inlineLinkUrlInput.trim()
                            if (raw.isBlank() || isFetchingInlineLink) return@FilledTonalButton
                            isFetchingInlineLink = true
                            coroutineScope.launch {
                                try {
                                    val meta = CardMediaHelper.fetchLinkMetadata(raw)
                                    if (meta != null) {
                                        inlineLinkLabelInput = meta.title
                                        inlineLinkFetchedThumb = meta.imageUrl
                                        if (title.isBlank()) {
                                            title = meta.title
                                            lastAutoFilledTitle = meta.title
                                        }
                                    } else {
                                        Toast.makeText(context, "Could not fetch title", Toast.LENGTH_SHORT).show()
                                    }
                                } finally {
                                    isFetchingInlineLink = false
                                }
                            }
                        },
                        enabled = inlineLinkUrlInput.isNotBlank() && !isFetchingInlineLink,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        if (isFetchingInlineLink) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Fetch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = inlineLinkLabelInput,
                    onValueChange = { inlineLinkLabelInput = it },
                    label = { Text("Link Label (Optional)") },
                    placeholder = { Text("Auto-filled on Fetch, or type your own") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inlineLinkApplyBanner = !inlineLinkApplyBanner }
                ) {
                    Checkbox(
                        checked = inlineLinkApplyBanner,
                        onCheckedChange = { inlineLinkApplyBanner = it }
                    )
                    Text(
                        text = "Also set video/article thumbnail as Card Banner",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = { showInlineLinkSheet = false }) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (inlineLinkUrlInput.isNotBlank()) {
                                val normalized = CardMediaHelper.normalizeUrl(inlineLinkUrlInput)
                                val safeLabel = inlineLinkLabelInput.trim()
                                    .ifBlank { CardMediaHelper.extractDomain(normalized) }
                                    .replace("[", "(")
                                    .replace("]", ")")

                                if (inlineLinkApplyBanner) {
                                    val ytId = CardMediaHelper.extractYouTubeVideoId(normalized)
                                    val thumb = inlineLinkFetchedThumb
                                        ?: ytId?.let { CardMediaHelper.getYouTubeThumbUrl(it) }
                                    if (!thumb.isNullOrBlank()) {
                                        imageUrl = thumb
                                    }
                                }

                                insertStandaloneMarkdownBlock("[$safeLabel]($normalized)")
                                inlineLinkUrlInput = ""
                                inlineLinkLabelInput = ""
                                inlineLinkFetchedThumb = null
                                showInlineLinkSheet = false
                            }
                        },
                        enabled = inlineLinkUrlInput.isNotBlank()
                    ) {
                        Text("Insert Link")
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MarkdownToolButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MarkdownIconToolButton(
    icon: ImageVector,
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (accent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
