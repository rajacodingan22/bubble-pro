package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.ui.components.BubbleGlassCard
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    onOpenModal: (ActiveModal, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 27.sp),
                color = TextPrimary,
            )
            Text(
                text = "Manage your app",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
            )
        }

        // Top Grouped Settings Card
        BubbleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            Column {
                SettingsListRow(
                    icon = Icons.Rounded.Security,
                    iconBg = AccentViolet.copy(alpha = 0.24f),
                    iconTint = Color(0xFFA78BFA),
                    title = "Compatibility",
                    subtitle = "Check device support",
                    trailingCheck = true,
                    onClick = { onOpenModal(ActiveModal.COMPATIBILITY, "Compatibility") },
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    iconBg = AccentViolet.copy(alpha = 0.20f),
                    iconTint = Color(0xFFC4B5FD),
                    title = "Permissions",
                    subtitle = "Manage permissions",
                    onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "Permissions") },
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    iconBg = AccentBlue.copy(alpha = 0.22f),
                    iconTint = Color(0xFF60A5FA),
                    title = "Battery",
                    subtitle = "Optimize battery usage",
                    onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "Battery") },
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.Lock,
                    iconBg = Color.White.copy(alpha = 0.12f),
                    iconTint = Color(0xFF93C5FD),
                    title = "Privacy",
                    subtitle = "Your privacy matters",
                    onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "Privacy") },
                )
            }
        }

        // Bottom Grouped Settings Card
        BubbleGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            Column {
                SettingsListRow(
                    icon = Icons.Rounded.FolderCopy,
                    iconBg = AccentAmber.copy(alpha = 0.22f),
                    iconTint = AccentAmber,
                    title = "Backup & Restore",
                    subtitle = "Save and restore data",
                    onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "Backup & Restore") },
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.AccessibilityNew,
                    iconBg = AccentViolet.copy(alpha = 0.22f),
                    iconTint = Color(0xFFA78BFA),
                    title = "Accessibility",
                    subtitle = "Make it yours",
                    onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "Accessibility") },
                )
                SettingsDivider()
                SettingsListRow(
                    icon = Icons.Rounded.Info,
                    iconBg = AccentViolet.copy(alpha = 0.20f),
                    iconTint = AccentCyan,
                    title = "About",
                    subtitle = "Version 1.0.0",
                    onClick = { onOpenModal(ActiveModal.SETTINGS_DETAIL, "About Bubble Pro") },
                )
            }
        }

        // BUBBLE PRO Premium Experience Banner Card
        BubbleGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_bubble_pro_card"),
            cornerRadius = 22.dp,
            highlighted = true,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            onClick = { onOpenModal(ActiveModal.BUBBLE_PRO_PREMIUM, "BUBBLE PRO") },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bubbi_mascot),
                    contentDescription = "BUBBLE PRO Mascot",
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, AccentCyan.copy(alpha = 0.55f), CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BUBBLE PRO",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = "Premium Experience",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Bubble Pro Premium",
                    tint = Color.White,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsListRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingCheck: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
        if (trailingCheck) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(AccentMint, Color(0xFF10B981)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Supported",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open $title",
                tint = TextSecondary,
            )
        }
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.06f))
    )
}
