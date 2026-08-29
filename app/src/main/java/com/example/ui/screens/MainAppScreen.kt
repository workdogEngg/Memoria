package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.preferences.PreferenceManager
import com.example.ui.components.AppVaultLockOverlay
import com.example.ui.components.MultiCardShareDialog
import com.example.ui.components.UserSettingsDialog
import com.example.ui.viewmodel.FlashCardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(
    viewModel: FlashCardViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredCards by viewModel.filteredCards.collectAsStateWithLifecycle()
    val allCards by viewModel.allCards.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()

    var showUserSettingsDialog by remember { mutableStateOf(false) }
    var showMultiShareDialog by remember { mutableStateOf(false) }

    val isLocked = !uiState.isVaultUnlocked && uiState.lockType != PreferenceManager.LOCK_NONE

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic Unsplash Background Layer
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(uiState.backgroundImageUrl)
                .crossfade(true)
                .build(),
            contentDescription = "App Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dimming & Tint Overlay with atmospheric gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x991C1B1F),
                            Color.Black.copy(alpha = uiState.backgroundDimLevel),
                            Color(0xCC131116)
                        )
                    )
                )
        )

        // Main Scaffold Content (Blurred when lock is active)
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = if (isLocked) Modifier.blur(20.dp) else Modifier,
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        // User Profile & Settings Pill Button in top-left corner
                        // The user name and icon view is preserved, and clicking opens the full settings
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .padding(start = 12.dp)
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
                                Text(text = uiState.userAvatarEmoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = uiState.userName.take(14),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = "Memoria",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    actions = {
                        // Single top-right Share Decks button (Only top right one remains)
                        IconButton(
                            onClick = {
                                if (!isLocked) {
                                    showMultiShareDialog = true
                                }
                            },
                            modifier = Modifier.testTag("topbar_share_decks_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NearMe,
                                contentDescription = "Share Decks",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Lock vault button (if Lock is configured)
                        if (uiState.lockType != PreferenceManager.LOCK_NONE) {
                            IconButton(onClick = { viewModel.lockVault() }) {
                                Icon(
                                    imageVector = if (uiState.lockType == PreferenceManager.LOCK_BIOMETRIC)
                                        Icons.Filled.Fingerprint
                                    else
                                        Icons.Filled.Lock,
                                    contentDescription = "Lock Vault",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Top Tab selector inside the screen header for seamless navigation without bottom tab
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        TabRow(
                            selectedTabIndex = uiState.currentTab,
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            Tab(
                                selected = uiState.currentTab == 0,
                                onClick = { viewModel.setTab(0) },
                                icon = {
                                    Icon(
                                        imageVector = if (uiState.currentTab == 0) Icons.Filled.Style else Icons.Outlined.Style,
                                        contentDescription = "Cards & Notes"
                                    )
                                },
                                text = { Text("Cards & Notes", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                            )

                            Tab(
                                selected = uiState.currentTab == 1,
                                onClick = { viewModel.setTab(1) },
                                icon = {
                                    Icon(
                                        imageVector = if (uiState.currentTab == 1) Icons.Filled.School else Icons.Outlined.School,
                                        contentDescription = "12H Study & Themes"
                                    )
                                },
                                text = { Text("Study & Themes", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.currentTab,
                        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                        label = "tab_transition",
                        modifier = Modifier.weight(1f)
                    ) { tab ->
                        when (tab) {
                            0 -> CardsTabScreen(
                                uiState = uiState,
                                cards = filteredCards,
                                categories = categories,
                                onSearchChange = viewModel::setSearchQuery,
                                onCategorySelect = viewModel::selectCategory,
                                onSaveCard = viewModel::saveCard,
                                onDeleteCard = viewModel::deleteCard,
                                onTogglePin = viewModel::togglePin,
                                onMarkReviewed = viewModel::markReviewed,
                                onOpenMultiShare = { showMultiShareDialog = true },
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
        }

        // User Settings Dialog (Silently moved into the top-left user name/icon menu)
        if (showUserSettingsDialog) {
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
                onImportCards = { importedCards, sender ->
                    viewModel.importSharedCards(importedCards)
                },
                onOpenMultiShare = {
                    showUserSettingsDialog = false
                    showMultiShareDialog = true
                },
                onDismiss = { showUserSettingsDialog = false }
            )
        }

        // Multi-card Transfer / Export Dialog (Bluetooth / Wi-Fi Quick Share / Export ZIP)
        if (showMultiShareDialog) {
            MultiCardShareDialog(
                allCards = allCards,
                categories = categories,
                userName = uiState.userName,
                userId = uiState.userId,
                onDismiss = { showMultiShareDialog = false }
            )
        }

        // App Vault Lock Screen (PIN or Biometric Lock with background blur)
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
