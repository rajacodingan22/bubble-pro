package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.BubbleProUiState
import com.example.model.IslandBuilderStyle
import com.example.ui.components.BubbiOrbMascot
import com.example.ui.components.BubbleGlassCard
import com.example.ui.components.GlowingWaveform
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.CosmicSurfaceIsland
import com.example.ui.theme.LocalStudioAccent
import com.example.ui.theme.StudioThemeOptions
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StudioScreen(
    state: BubbleProUiState,
    onSelectTheme: (Int) -> Unit,
    onCycleIslandStyle: () -> Unit,
    onSelectIslandStyle: (IslandBuilderStyle) -> Unit,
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
                    text = "Studio",
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 27.sp),
                    color = TextPrimary,
                )
                Text(
                    text = "Customize everything",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
            }
            IconButton(
                onClick = { onOpenModal(ActiveModal.CUSTOM_THEME_PICKER) },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("studio_add_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New Studio Preset",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        // Theme Studio Card
        BubbleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenModal(ActiveModal.CUSTOM_THEME_PICKER) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Create your own theme",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open Theme Studio",
                        tint = TextSecondary,
                    )
                }

                // Generated wave artwork preview with live theme tint
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_theme_wave),
                        contentDescription = "Theme Studio Preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        accent.primary.copy(alpha = 0.25f),
                                        Color.Transparent,
                                        accent.glow.copy(alpha = 0.18f),
                                    )
                                )
                            )
                    )
                }

                // Swatch circles + '+' button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioThemeOptions.forEachIndexed { index, option ->
                        val selected = index == state.selectedThemeIndex
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(option.primary, option.secondary))
                                )
                                .then(
                                    if (selected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                    else Modifier.border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                )
                                .clickable { onSelectTheme(index) }
                                .testTag("theme_swatch_$index"),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable { onOpenModal(ActiveModal.CUSTOM_THEME_PICKER) }
                            .testTag("theme_swatch_add"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "More Theme Presets",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Live Interactive Island Builder Card
        val previewWidth by animateDpAsState(
            targetValue = when (state.islandBuilderStyle) {
                IslandBuilderStyle.MINIMAL_PILL -> 168.dp
                IslandBuilderStyle.MASCOT_LIVE -> 230.dp
                IslandBuilderStyle.DUAL_WIDGET -> 252.dp
                IslandBuilderStyle.MUSIC_WAVE -> 284.dp
            },
            animationSpec = spring(dampingRatio = 0.74f),
            label = "studioIslandPreviewWidth",
        )

        BubbleGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_island_builder_card"),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(14.dp),
            onClick = onCycleIslandStyle,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Island Builder",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "Live Preview • ${state.islandBuilderStyle.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Cycle Island Builder Style",
                        tint = TextSecondary,
                    )
                }

                // Centered Live Interactive Island Capsule Preview
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .width(previewWidth)
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(CosmicSurfaceIsland)
                            .border(
                                1.2.dp,
                                Brush.horizontalGradient(
                                    listOf(accent.primary.copy(alpha = 0.65f), AccentCyan.copy(alpha = 0.65f))
                                ),
                                RoundedCornerShape(25.dp),
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BubbiOrbMascot(
                                mood = state.bubbiMood,
                                tapNonce = state.bubbiTapNonce,
                                isPlayingMusic = state.isPlaying,
                                animationSpeed = state.animationSpeed,
                                size = 30.dp,
                            )
                            AnimatedContent(
                                targetState = when (state.islandBuilderStyle) {
                                    IslandBuilderStyle.MUSIC_WAVE -> if (state.isPlaying) state.currentLyricLine else state.currentTrack.title
                                    IslandBuilderStyle.MASCOT_LIVE -> state.bubbiMood.label
                                    IslandBuilderStyle.MINIMAL_PILL -> "Live"
                                    IslandBuilderStyle.DUAL_WIDGET -> "${state.activeWindows.size} Win"
                                },
                                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                                label = "studioPreviewLabel",
                            ) { previewText ->
                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                    ),
                                    color = if (state.islandBuilderStyle == IslandBuilderStyle.MUSIC_WAVE && state.isPlaying) Color(0xFFE8FAFF) else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        when (state.islandBuilderStyle) {
                            IslandBuilderStyle.MINIMAL_PILL -> {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AccentMint)
                                )
                            }
                            IslandBuilderStyle.MASCOT_LIVE -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.primary.copy(alpha = 0.25f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = AccentCyan,
                                    )
                                }
                            }
                            else -> {
                                GlowingWaveform(
                                    isAnimating = state.isPlaying,
                                    barCount = 6,
                                    maxBarHeight = 20.dp,
                                    modifier = Modifier.width(44.dp),
                                )
                            }
                        }
                    }
                }

                // Direct Style Preset Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IslandBuilderStyle.entries.forEach { style ->
                        val active = state.islandBuilderStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) accent.primary.copy(alpha = 0.34f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    1.dp,
                                    if (active) AccentCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelectIslandStyle(style) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = style.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (active) Color.White else TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // 4 Studio Menu Items
        StudioMenuRow(
            icon = Icons.Rounded.DashboardCustomize,
            iconBg = AccentViolet.copy(alpha = 0.22f),
            iconTint = Color(0xFFA78BFA),
            title = "Bubble Customization",
            onClick = { onOpenModal(ActiveModal.STUDIO_BUBBLE_CUSTOM) },
        )
        StudioMenuRow(
            icon = Icons.Rounded.AutoAwesome,
            iconBg = AccentBlue.copy(alpha = 0.22f),
            iconTint = AccentCyan,
            title = "Animation Studio",
            onClick = { onOpenModal(ActiveModal.STUDIO_ANIMATION) },
        )
        StudioMenuRow(
            icon = Icons.Rounded.Bookmark,
            iconBg = AccentBlue.copy(alpha = 0.20f),
            iconTint = Color(0xFF93C5FD),
            title = "Icon Packs",
            onClick = { onOpenModal(ActiveModal.STUDIO_ICON_PACKS) },
        )
        StudioMenuRow(
            icon = Icons.Rounded.CameraFront,
            iconBg = AccentCyan.copy(alpha = 0.20f),
            iconTint = AccentCyan,
            title = "Camera Cutout & Position",
            onClick = { onOpenModal(ActiveModal.ISLAND_PLACEMENT) },
        )
        StudioMenuRow(
            icon = Icons.Rounded.GridView,
            iconBg = AccentAmber.copy(alpha = 0.20f),
            iconTint = AccentAmber,
            title = "Layout Presets",
            onClick = { onOpenModal(ActiveModal.STUDIO_LAYOUT_PRESETS) },
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun StudioMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    onClick: () -> Unit,
) {
    BubbleGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = TextSecondary,
            )
        }
    }
}
