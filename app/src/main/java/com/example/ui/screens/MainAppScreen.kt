package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.data.model.FlashCard
import com.example.data.preferences.PreferenceManager
import com.example.ui.components.AppVaultLockOverlay
import com.example.ui.components.MultiCardShareDialog
import com.example.ui.components.UserSettingsDialog
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalFlashDarkTheme
import com.example.ui.viewmodel.FlashCardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: FlashCardViewModel = viewModel()
) {
    val context = LocalContext.current
    val isDarkTheme = LocalFlashDarkTheme.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredCards by viewModel.filteredCards.collectAsStateWithLifecycle()
    val allCards by viewModel.allCards.collectAsStateWithLifecycle()
    val allDecks by viewModel.allDecks.collectAsStateWithLifecycle()
    val decksWithStats by viewModel.decksWithStats.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()

    var showUserSettingsDialog by remember { mutableStateOf(false) }
    var showMultiShareDialog by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var exportCardsOverride by remember { mutableStateOf<List<FlashCard>?>(null) }

    val isLocked = !uiState.isVaultUnlocked && uiState.lockType != PreferenceManager.LOCK_NONE
    val activeThemeMode = AppThemeMode.fromPref(uiState.themeMode)

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic Background Layer
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uiState.backgroundImageUrl)
                .crossfade(true)
                .build(),
            contentDescription = "App Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Adaptive Atmospheric Scrim (tinted by the wallpaper-derived surface color)
        val surfaceTone = MaterialTheme.colorScheme.surface
        val scrimColors = if (isDarkTheme) {
            listOf(
                surfaceTone.copy(alpha = 0.68f),
                surfaceTone.copy(alpha = uiState.backgroundDimLevel.coerceIn(0.25f, 0.85f)),
                surfaceTone.copy(alpha = 0.86f)
            )
        } else {
            listOf(
                surfaceTone.copy(alpha = 0.78f),
                surfaceTone.copy(alpha = (uiState.backgroundDimLevel + 0.18f).coerceIn(0.45f, 0.88f)),
                surfaceTone.copy(alpha = 0.88f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colors = scrimColors))
        )

        // Main Scaffold (Blurred when vault lock is active)
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = if (isLocked) Modifier.blur(20.dp) else Modifier,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        // Top-left Profile & Settings Pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .widthIn(max = 128.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (!isLocked) {
                                        showUserSettingsDialog = true
                                    }
                                }
                                .testTag("topbar_user_profile_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = uiState.userAvatarEmoji, fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = uiState.userName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = "Flash",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    },
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            // 3-Way Theme Mode Switcher (System / Light / Dark)
                            Box {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (!isLocked) showThemeMenu = true },
                                        modifier = Modifier.testTag("topbar_theme_mode_button")
                                    ) {
                                        Icon(
                                            imageVector = when (activeThemeMode) {
                                                AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                                            },
                                            contentDescription = "Theme Mode",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showThemeMenu,
                                    onDismissRequest = { showThemeMenu = false }
                                ) {
                                    AppThemeMode.entries.forEach { mode ->
                                        val isSelected = mode == activeThemeMode
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = mode.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = when (mode) {
                                                        AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                                        AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                                        AppThemeMode.DARK -> Icons.Filled.DarkMode
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                viewModel.setThemeMode(mode.prefValue)
                                                showThemeMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Top-right Share / Export Decks button
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.size(36.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (!isLocked) {
                                            exportCardsOverride = null
                                            showMultiShareDialog = true
                                        }
                                    },
                                    modifier = Modifier.testTag("topbar_share_decks_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Share Decks",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Instant Vault Lock button (when a lock mode is configured)
                            if (uiState.lockType != PreferenceManager.LOCK_NONE) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    IconButton(onClick = { viewModel.lockVault() }) {
                                        Icon(
                                            imageVector = if (uiState.lockType == PreferenceManager.LOCK_BIOMETRIC) {
                                                Icons.Filled.Fingerprint
                                            } else {
                                                Icons.Filled.Lock
                                            },
                                            contentDescription = "Lock Vault",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Compact Segmented Pill Switcher
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentedTabPill(
                            label = "Decks & Cards",
                            icon = if (uiState.currentTab == 0) Icons.Filled.Style else Icons.Outlined.Style,
                            selected = uiState.currentTab == 0,
                            onClick = { viewModel.setTab(0) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedTabPill(
                            label = "Study & Themes",
                            icon = if (uiState.currentTab == 1) Icons.Filled.School else Icons.Outlined.School,
                            selected = uiState.currentTab == 1,
                            onClick = { viewModel.setTab(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                AnimatedContent(
                    targetState = uiState.currentTab,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "tab_transition",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        0 -> CardsTabScreen(
                            uiState = uiState,
                            allCards = allCards,
                            cards = filteredCards,
                            decksWithStats = decksWithStats,
                            allDecks = allDecks,
                            categories = categories,
                            onSearchChange = viewModel::setSearchQuery,
                            onCategorySelect = viewModel::selectCategory,
                            onSelectDeck = viewModel::selectDeck,
                            onSaveDeck = viewModel::saveDeck,
                            onDeleteDeck = viewModel::deleteDeck,
                            onExportDeck = { deckCards ->
                                exportCardsOverride = deckCards
                                showMultiShareDialog = true
                            },
                            onSaveCard = viewModel::saveCard,
                            onDeleteCard = viewModel::deleteCard,
                            onTogglePin = viewModel::togglePin,
                            onMarkReviewed = viewModel::markReviewed,
                            onOpenMultiShare = {
                                exportCardsOverride = null
                                showMultiShareDialog = true
                            },
                            onOpenProfileSettings = { showUserSettingsDialog = true }
                        )

                        1 -> StudyAndBackgroundTabScreen(
                            uiState = uiState,
                            onNextCard = viewModel::nextStudyCard,
                            onPrevCard = viewModel::prevStudyCard,
                            onSelectCardIndex = viewModel::setStudyCardIndex,
                            onReshuffle7Cards = viewModel::forceReshuffle7Cards,
                            onMarkReviewed = viewModel::markReviewed,
                            onSearchUnsplash = viewModel::searchUnsplashWallpapers,
                            onSelectBackground = viewModel::setBackground,
                            onDimLevelChange = viewModel::setBackgroundDim
                        )
                    }
                }
            }
        }

        // User Settings Dialog (hidden if vault locks)
        if (showUserSettingsDialog && !isLocked) {
            UserSettingsDialog(
                currentUserName = uiState.userName,
                currentUserId = uiState.userId,
                currentAvatarEmoji = uiState.userAvatarEmoji,
                lockType = uiState.lockType,
                currentPin = uiState.securityPin,
                allCards = allCards,
                onSaveProfile = { name, avatar, lockType, pin ->
                    viewModel.updateUserProfile(name, avatar, lockType, pin)
                },
                onImportCards = { importedCards, _ ->
                    viewModel.importSharedCards(importedCards)
                },
                onOpenMultiShare = {
                    showUserSettingsDialog = false
                    exportCardsOverride = null
                    showMultiShareDialog = true
                },
                onDismiss = { showUserSettingsDialog = false }
            )
        }

        // Multi-card or Single-Deck Transfer / Export Dialog (hidden if vault locks)
        if (showMultiShareDialog && !isLocked) {
            val cardsToExport = exportCardsOverride ?: allCards
            val exportCategories = remember(cardsToExport, categories, exportCardsOverride) {
                if (exportCardsOverride != null) {
                    cardsToExport.map { it.category }.distinct()
                } else {
                    categories
                }
            }
            MultiCardShareDialog(
                allCards = cardsToExport,
                categories = exportCategories,
                userName = uiState.userName,
                userId = uiState.userId,
                onDismiss = {
                    showMultiShareDialog = false
                    exportCardsOverride = null
                }
            )
        }

        // App Vault Lock Screen (PIN or Biometric Lock)
        if (isLocked) {
            AppVaultLockOverlay(
                userName = uiState.userName,
                avatarEmoji = uiState.userAvatarEmoji,
                lockType = uiState.lockType,
                expectedPin = uiState.securityPin,
                onUnlocked = { viewModel.unlockVault() }
            )
        }
    }
}

@Composable
private fun SegmentedTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "tab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "tab_fg"
    )

    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
