package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModal
import com.example.model.AppPairItem
import com.example.model.BubbleProUiState
import com.example.model.LayoutPresetKind
import com.example.model.NavTab
import com.example.model.WorkspaceIconType
import com.example.model.WorkspaceProfile
import com.example.ui.components.AppShortcutTile
import com.example.ui.components.BubbleGlassCard
import com.example.ui.theme.AccentMint
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorkspaceScreen(
    state: BubbleProUiState,
    onSelectWorkspace: (String) -> Unit,
    onLaunchAppPair: (AppPairItem) -> Unit,
    onSelectLayoutPreset: (LayoutPresetKind) -> Unit,
    onNavigateTab: (NavTab) -> Unit,
    onOpenModal: (ActiveModal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalStudioAccent.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Workspace",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 27.sp),
                    color = TextPrimary,
                )
                Text(
                    text = "Organize your worlds",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
            IconButton(
                onClick = { onOpenModal(ActiveModal.ADD_WORKSPACE) },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("workspace_add_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Workspace",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Workspace Profiles List
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.workspaces.forEach { profile ->
                val isSelected = profile.id == state.selectedWorkspaceId
                WorkspaceProfileCard(
                    profile = profile,
                    selected = isSelected,
                    onClick = { onSelectWorkspace(profile.id) },
                )
            }
        }

        // App Pairs Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "App Pairs",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Text(
                    text = "See All >",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AccentMint,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateTab(NavTab.BUBBLE) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.appPairs.forEach { pair ->
                    BubbleGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("app_pair_${pair.id}"),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        onClick = { onLaunchAppPair(pair) },
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppShortcutTile(app = pair.first, size = 40.dp, cornerRadius = 11.dp)
                                AppShortcutTile(app = pair.second, size = 40.dp, cornerRadius = 11.dp)
                            }
                            Text(
                                text = pair.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Layout Presets Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Layout Presets",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LayoutPresetKind.entries.forEach { preset ->
                    val selected = state.selectedLayoutPreset == preset
                    LayoutPresetWireframeCard(
                        preset = preset,
                        selected = selected,
                        accentColor = accent.primary,
                        onClick = { onSelectLayoutPreset(preset) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun WorkspaceProfileCard(
    profile: WorkspaceProfile,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val iconVector = when (profile.iconType) {
        WorkspaceIconType.SUN -> Icons.Rounded.WbSunny
        WorkspaceIconType.GAMEPAD -> Icons.Rounded.SportsEsports
        WorkspaceIconType.BOOK -> Icons.AutoMirrored.Rounded.MenuBook
        WorkspaceIconType.BRIEFCASE -> Icons.Rounded.Work
        WorkspaceIconType.SPARKLES -> Icons.Rounded.AutoAwesome
    }

    BubbleGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workspace_card_${profile.id}"),
        cornerRadius = 20.dp,
        highlighted = selected,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(profile.badgeGradientStart, profile.badgeGradientEnd)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = profile.name,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = if (selected) Color.White else TextPrimary,
                )
                Text(
                    text = profile.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) Color.White.copy(alpha = 0.85f) else TextSecondary,
                )
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color(0xFF4F46E5),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun LayoutPresetWireframeCard(
    preset: LayoutPresetKind,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(shape)
            .background(
                if (selected) accentColor.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else Color.White.copy(alpha = 0.14f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("layout_preset_${preset.name.lowercase()}"),
    ) {
        val blockColor = if (selected) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.18f)
        when (preset) {
            LayoutPresetKind.SPLIT_50_50 -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockColor))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockColor))
                }
            }
            LayoutPresetKind.STACK_TOP_BOTTOM -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(blockColor))
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(5.dp)).background(blockColor))
                }
            }
            LayoutPresetKind.FOCUS_70_30 -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.weight(1.7f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockColor))
                    Box(modifier = Modifier.weight(0.9f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockColor))
                }
            }
            LayoutPresetKind.TRIPLE_PANE -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(blockColor))
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(blockColor))
                        Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(4.dp)).background(blockColor))
                    }
                }
            }
        }
    }
}
