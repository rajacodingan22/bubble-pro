package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModal
import com.example.model.AppKind
import com.example.model.BubbleProUiState
import com.example.model.DockShortcutItem
import com.example.model.FloatingWindowItem
import com.example.model.NavTab
import com.example.ui.components.AppShortcutTile
import com.example.ui.components.BubbleGlassCard
import com.example.ui.components.DockShortcutBadge
import com.example.ui.components.FloatingWindowThumbnail
import com.example.ui.components.PackageAppIconBadge
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BubbleScreen(
    state: BubbleProUiState,
    onToggleSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onNavigateSettings: () -> Unit,
    onLaunchApp: (AppKind) -> Unit,
    onOpenWindowPreview: (FloatingWindowItem) -> Unit,
    onCloseWindow: (String) -> Unit,
    onToggleShowAllWindows: () -> Unit,
    onToggleBubbleDock: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onFloatToHome: () -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    modifier: Modifier = Modifier,
    onLaunchDockShortcut: (DockShortcutItem) -> Unit = { it.appKind?.let(onLaunchApp) },
    onToggleAutoStartOnBoot: () -> Unit = {},
    onTogglePreferNativeFloatingApps: () -> Unit = {},
    onOpenDeveloperFreeformSettings: () -> Unit = {},
) {
    val accent = LocalStudioAccent.current
    val scrollState = rememberScrollState()

    val filteredWindows = state.activeWindows.filter {
        state.searchQuery.isBlank() || it.displayTitle.contains(state.searchQuery, ignoreCase = true)
    }
    val displayedWindows = if (state.showAllActiveWindows || state.searchQuery.isNotBlank()) {
        filteredWindows
    } else {
        filteredWindows.take(2)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Bubble",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 27.sp),
                    color = TextPrimary,
                )
                Text(
                    text = "Your floating tasks",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleHeaderButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search floating tasks",
                    onClick = onToggleSearch,
                    testTag = "bubble_search_button",
                )
                CircleHeaderButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Bubble Settings",
                    onClick = onNavigateSettings,
                    testTag = "bubble_settings_button",
                )
            }
        }

        AnimatedVisibility(visible = state.isSearchVisible) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Filter floating windows...", color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // System Overlay Action Strip
        BubbleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            highlighted = !state.overlayPermissionGranted,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            onClick = {
                if (state.overlayPermissionGranted) onFloatToHome() else onRequestOverlayPermission()
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.overlayPermissionGranted) "System Floating Windows Active" else "Overlay Permission Needed",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                        color = Color.White,
                    )
                    Text(
                        text = if (state.overlayPermissionGranted) "Tap to minimize app & float windows over Android" else "Tap to allow drawing floating windows over all apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Text(
                    text = if (state.overlayPermissionGranted) "Float" else "Grant",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = AccentMint,
                )
            }
        }

        // Favorites Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Favorites",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "Edit >",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AccentMint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenModal(ActiveModal.EDIT_FAVORITES) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val favShortcuts = state.customFavoriteShortcuts.ifEmpty {
                    state.favoriteApps.map { DockShortcutItem("app_${it.name}", it.title, it.packageName.ifBlank { null }, it) }
                }
                favShortcuts.take(4).forEach { shortcut ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(66.dp),
                    ) {
                        DockShortcutBadge(
                            shortcut = shortcut,
                            size = 62.dp,
                            cornerRadius = 17.dp,
                            onClick = { onLaunchDockShortcut(shortcut) },
                        )
                        Text(
                            text = shortcut.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Active Floating Windows Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Active Floating Windows",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    if (filteredWindows.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.primary.copy(alpha = 0.22f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${filteredWindows.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AccentMint,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.primary.copy(alpha = 0.24f))
                            .border(1.dp, accent.primary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .clickable { onOpenModal(ActiveModal.ADD_FLOATING_APP) }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("add_floating_window_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Floating Window App",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                    Text(
                        text = if (state.showAllActiveWindows) "Show Less" else "See All >",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accent.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onToggleShowAllWindows)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            if (displayedWindows.isEmpty()) {
                BubbleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (state.searchQuery.isNotBlank()) "No matching windows" else "Workspace clear",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = if (state.searchQuery.isNotBlank()) "Try another filter keyword." else "Pick any phone app to open in Floating Window.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.primary.copy(alpha = 0.28f))
                                .border(1.dp, accent.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .clickable { onOpenModal(ActiveModal.ADD_FLOATING_APP) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "+ Pick App",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                            )
                        }
                    }
                }
            } else {
                displayedWindows.forEach { window ->
                    BubbleGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_window_card_${window.app.name.lowercase()}"),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onOpenWindowPreview(window) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!window.customPackageName.isNullOrBlank()) {
                                PackageAppIconBadge(
                                    packageName = window.customPackageName,
                                    label = window.displayTitle,
                                    size = 52.dp,
                                    cornerRadius = 13.dp,
                                )
                            } else {
                                FloatingWindowThumbnail(app = window.app)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = window.displayTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = window.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onCloseWindow(window.id) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .testTag("close_window_${window.app.name.lowercase()}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close ${window.displayTitle}",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bubble Dock Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bubble Dock",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Swipe screen edge or double-tap empty space",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(
                    checked = state.bubbleDockEnabled,
                    onCheckedChange = { onToggleBubbleDock() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = accent.primary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                    modifier = Modifier.testTag("bubble_dock_switch"),
                )
            }

            BubbleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.customDockShortcuts.take(4).forEach { shortcut ->
                        DockShortcutBadge(
                            shortcut = shortcut,
                            size = 50.dp,
                            cornerRadius = 14.dp,
                            onClick = { onLaunchDockShortcut(shortcut) },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .clickable { onOpenModal(ActiveModal.ADD_DOCK_APP) }
                            .testTag("bubble_dock_add_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add app to Bubble Dock",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            BubbleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Open Installed Phone Apps",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = TextPrimary,
                        )
                        Text(
                            text = "Opens real apps (uses OEM Freeform). Turn off to use Mini Overlay Cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.preferNativeFloatingApps,
                        onCheckedChange = { onTogglePreferNativeFloatingApps() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = accent.primary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                        ),
                    )
                }
            }

            if (state.preferNativeFloatingApps && !state.freeformWindowSupported) {
                BubbleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    highlighted = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = onOpenDeveloperFreeformSettings,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Enable Android Freeform Windows",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                color = Color.White,
                            )
                            Text(
                                text = "Turn on 'Freeform windows' in Developer Options & reboot phone for pop-out support",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                        }
                        Text(
                            text = "Setup",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentMint,
                        )
                    }
                }
            } else if (state.preferNativeFloatingApps) {
                BubbleGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = onTogglePreferNativeFloatingApps,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Still opening fullscreen?",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                color = AccentCyan,
                            )
                            Text(
                                text = "Reboot phone after enabling Freeform, use XOS Smart Panel, or tap to switch to Mini Overlay Cards",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "Use Mini",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentMint,
                        )
                    }
                }
            }

            BubbleGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Start on Boot",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = TextPrimary,
                        )
                        Text(
                            text = "Resume Island & Bubble after phone reboot",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.autoStartOnBoot,
                        onCheckedChange = { onToggleAutoStartOnBoot() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = accent.primary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.14f),
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun CircleHeaderButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = TextPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}
