package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.FlashCard
import com.example.data.network.UnsplashPhoto
import com.example.data.preferences.PreferenceManager
import com.example.util.BiometricAuthHelper
import com.example.ui.theme.AppThemeMode
import com.example.util.CardTransferManager
import kotlinx.coroutines.launch

val AVATAR_EMOJI_OPTIONS = listOf("🧠", "📚", "🎓", "✨", "🚀", "🔬", "🌟", "💡", "🎨", "🏆")

@Composable
fun UserSettingsDialog(
    currentUserName: String,
    currentUserId: String,
    currentAvatarEmoji: String,
    lockType: String,
    currentPin: String,
    allCards: List<FlashCard>,
    onSaveProfile: (userName: String, avatarEmoji: String, lockType: String, pin: String) -> Unit,
    onImportCards: (List<FlashCard>, senderName: String) -> Unit,
    onOpenMultiShare: () -> Unit,
    themeMode: String = PreferenceManager.THEME_SYSTEM,
    backgroundImageUrl: String = PreferenceManager.DEFAULT_BG_URL,
    backgroundAuthor: String = "Benjamin Davies",
    backgroundDimLevel: Float = 0.45f,
    dockStyle: String = PreferenceManager.DOCK_STYLE_FROSTED,
    dockTransparency: Float = 0.68f,
    unsplashResults: List<UnsplashPhoto> = emptyList(),
    isSearchingUnsplash: Boolean = false,
    onThemeModeChange: (String) -> Unit = {},
    onDimLevelChange: (Float) -> Unit = {},
    onDockStyleChange: (String) -> Unit = {},
    onDockTransparencyChange: (Float) -> Unit = {},
    onSearchUnsplash: (String) -> Unit = {},
    onSelectBackground: (UnsplashPhoto) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var userNameInput by remember { mutableStateOf(currentUserName) }
    var selectedAvatar by remember { mutableStateOf(currentAvatarEmoji) }
    var selectedLockType by remember { mutableStateOf(lockType) }
    var pinInput by remember { mutableStateOf(currentPin) }
    var isProcessingFile by remember { mutableStateOf(false) }

    // Sub-dialog states
    var showAppearanceEditor by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var showLockEditor by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingFile = true
            scope.launch {
                val (manifest, importedCards) = CardTransferManager.importCardsFromUri(context, uri)
                isProcessingFile = false
                if (importedCards.isNotEmpty()) {
                    val sender = manifest?.exportedBy ?: "Shared User"
                    onImportCards(importedCards, sender)
                    Toast.makeText(
                        context,
                        "Imported ${importedCards.size} cards from $sender!",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "Could not find any cards in selected file",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val lockSummary = when (selectedLockType) {
        PreferenceManager.LOCK_PIN -> "Security PIN active"
        PreferenceManager.LOCK_BIOMETRIC -> "Biometric lock active"
        else -> "Disabled (Open access)"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("user_settings_dialog")
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(24.dp)
                )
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
                                Text(text = selectedAvatar, fontSize = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Appearance, Profile, Vault & Backup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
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

                // 6-Row Hub Container
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            shape = MaterialTheme.shapes.medium
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Row 1: Appearance & Wallpaper
                        SettingsHubRow(
                            title = "Appearance & Wallpaper",
                            subtitle = "${AppThemeMode.fromPref(themeMode).label} • ${if (dockStyle == PreferenceManager.DOCK_STYLE_SOLID) "Solid dock" else "Frosted dock"}",
                            leadingIcon = Icons.Filled.Wallpaper,
                            modifier = Modifier.testTag("btn_open_appearance_settings"),
                            onClick = { showAppearanceEditor = true }
                        )

                        HubDivider()

                        // Row 2: Profile & Identity
                        SettingsHubRow(
                            title = "Profile & Avatar",
                            subtitle = userNameInput,
                            leadingEmoji = selectedAvatar,
                            onClick = { showProfileEditor = true }
                        )

                        HubDivider()

                        // Row 2: Vault Privacy Lock
                        SettingsHubRow(
                            title = "Vault Privacy Lock",
                            subtitle = lockSummary,
                            leadingIcon = if (selectedLockType != PreferenceManager.LOCK_NONE) {
                                Icons.Filled.Lock
                            } else {
                                Icons.Filled.LockOpen
                            },
                            iconTint = if (selectedLockType != PreferenceManager.LOCK_NONE) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            onClick = { showLockEditor = true }
                        )

                        HubDivider()

                        // Row 3: Export ZIP & Share
                        SettingsHubRow(
                            title = "Export ZIP & Share",
                            subtitle = "${allCards.size} cards ready to export",
                            leadingIcon = Icons.Filled.FolderZip,
                            modifier = Modifier.testTag("btn_open_deck_share"),
                            onClick = {
                                onDismiss()
                                onOpenMultiShare()
                            }
                        )

                        HubDivider()

                        // Row 4: Import Deck
                        SettingsHubRow(
                            title = "Import Deck",
                            subtitle = if (isProcessingFile) "Reading deck file..." else "Restore from .zip or .json",
                            leadingIcon = Icons.Filled.Download,
                            isLoading = isProcessingFile,
                            enabled = !isProcessingFile,
                            modifier = Modifier.testTag("btn_import_deck_file"),
                            onClick = { filePickerLauncher.launch("*/*") }
                        )

                        HubDivider()

                        // Row 5: Device Vault ID
                        SettingsHubRow(
                            title = "Device Vault ID",
                            subtitle = currentUserId,
                            leadingIcon = Icons.Filled.Shield,
                            trailingIcon = Icons.Filled.ContentCopy,
                            onClick = {
                                clipboardManager.setText(AnnotatedString(currentUserId))
                                Toast.makeText(context, "Vault ID copied", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Done Action
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_save_user_settings")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Sub-Dialog 0: Appearance & Wallpaper
    if (showAppearanceEditor) {
        AppearanceSettingsDialog(
            currentThemeMode = themeMode,
            backgroundImageUrl = backgroundImageUrl,
            backgroundAuthor = backgroundAuthor,
            backgroundDimLevel = backgroundDimLevel,
            dockStyle = dockStyle,
            dockTransparency = dockTransparency,
            unsplashResults = unsplashResults,
            isSearchingUnsplash = isSearchingUnsplash,
            onThemeModeChange = onThemeModeChange,
            onDimLevelChange = onDimLevelChange,
            onDockStyleChange = onDockStyleChange,
            onDockTransparencyChange = onDockTransparencyChange,
            onSearchUnsplash = onSearchUnsplash,
            onSelectBackground = onSelectBackground,
            onDismiss = { showAppearanceEditor = false }
        )
    }

    // Sub-Dialog 1: Profile & Avatar Editor
    if (showProfileEditor) {
        ProfileEditorDialog(
            initialName = userNameInput,
            initialAvatar = selectedAvatar,
            onSave = { newName, newAvatar ->
                userNameInput = newName
                selectedAvatar = newAvatar
                onSaveProfile(newName, newAvatar, selectedLockType, pinInput)
                Toast.makeText(context, "Profile updated", Toast.LENGTH_SHORT).show()
                showProfileEditor = false
            },
            onDismiss = { showProfileEditor = false }
        )
    }

    // Sub-Dialog 2: Vault Privacy Lock Editor
    if (showLockEditor) {
        VaultLockEditorDialog(
            initialLockType = selectedLockType,
            initialPin = pinInput,
            onSave = { newLockType, newPin ->
                selectedLockType = newLockType
                pinInput = newPin
                onSaveProfile(userNameInput, selectedAvatar, newLockType, newPin)
                Toast.makeText(context, "Vault lock updated", Toast.LENGTH_SHORT).show()
                showLockEditor = false
            },
            onDismiss = { showLockEditor = false }
        )
    }
}

@Composable
private fun SettingsHubRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingEmoji: String? = null,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    trailingIcon: ImageVector = Icons.Filled.ChevronRight,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when {
                    isLoading -> CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    leadingEmoji != null -> Text(text = leadingEmoji, fontSize = 17.sp)
                    leadingIcon != null -> Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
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

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun HubDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun ProfileEditorDialog(
    initialName: String,
    initialAvatar: String,
    onSave: (name: String, avatar: String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember { mutableStateOf(initialName) }
    var avatarInput by remember { mutableStateOf(initialAvatar) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Edit Profile & Avatar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your name tags created cards and exported decks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AVATAR_EMOJI_OPTIONS.forEach { emoji ->
                        val isSelected = avatarInput == emoji
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { avatarInput = emoji }
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    },
                                    shape = CircleShape
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_user_name")
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val cleanName = nameInput.trim().ifBlank { "Flash User" }
                            onSave(cleanName, avatarInput)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultLockEditorDialog(
    initialLockType: String,
    initialPin: String,
    onSave: (lockType: String, pin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var lockChoice by remember { mutableStateOf(initialLockType) }
    var pinChoice by remember { mutableStateOf(initialPin) }
    val isBioSupported = remember { BiometricAuthHelper.isBiometricAvailable(context) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Vault Privacy Lock",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Select one authentication mode to protect your vault.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockOptionCard(
                        title = "Disabled (No Lock)",
                        subtitle = "Open access without authentication",
                        selected = lockChoice == PreferenceManager.LOCK_NONE,
                        onClick = { lockChoice = PreferenceManager.LOCK_NONE }
                    )

                    LockOptionCard(
                        title = "Security PIN Lock",
                        subtitle = "4–6 digit passcode lock",
                        selected = lockChoice == PreferenceManager.LOCK_PIN,
                        onClick = { lockChoice = PreferenceManager.LOCK_PIN }
                    )

                    if (lockChoice == PreferenceManager.LOCK_PIN) {
                        OutlinedTextField(
                            value = pinChoice,
                            onValueChange = { if (it.length <= 6) pinChoice = it },
                            label = { Text("Enter 4–6 Digit PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_security_pin")
                        )
                    }

                    LockOptionCard(
                        title = "Biometric Lock",
                        subtitle = if (isBioSupported) {
                            "Uses fingerprint or face sensor"
                        } else {
                            "Hardware check performed at unlock"
                        },
                        trailingIcon = Icons.Filled.Fingerprint,
                        selected = lockChoice == PreferenceManager.LOCK_BIOMETRIC,
                        onClick = { lockChoice = PreferenceManager.LOCK_BIOMETRIC }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (lockChoice == PreferenceManager.LOCK_PIN && pinChoice.length < 4) {
                                Toast.makeText(
                                    context,
                                    "PIN must be at least 4 digits",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            onSave(lockChoice, pinChoice)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LockOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onClick)
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
