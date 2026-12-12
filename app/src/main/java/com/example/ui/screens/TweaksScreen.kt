package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.shizuku.ShizukuConnectionInfo
import com.example.shizuku.ShizukuHelper
import com.example.shizuku.ShizukuStatus
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.MainUiState
import kotlin.math.roundToInt

private val ANIMATION_PRESETS = listOf(0.0f, 0.25f, 0.5f, 0.75f, 1.0f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TweaksScreen(
    uiState: MainUiState,
    onShizukuActionClick: () -> Unit,
    onAnimationScaleSelected: (Float) -> Unit,
    onApplyRefreshRate: (minHz: Float, peakHz: Float, label: String) -> Unit,
    onResetRefreshRate: () -> Unit,
    onToggleStatusBarIcon: (iconKey: String, label: String, hide: Boolean) -> Unit,
    onResetAllTweaks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shizukuReady = uiState.shizukuInfo.isReady
    val tweaks = uiState.tweaksState
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Reset All System Tweaks?") },
            text = {
                Text(
                    "This restores animation scales to 1.0x, clears custom refresh rate bounds, and unhides all status bar icons."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetAllTweaks()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Reset Defaults")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tweaks_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "shizuku_status_card") {
            ShizukuStatusCard(
                shizukuInfo = uiState.shizukuInfo,
                onActionClick = onShizukuActionClick
            )
        }

        if (tweaks.isApplying) {
            item(key = "applying_indicator") {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }

        item(key = "animation_scale_card") {
            AnimationScaleCard(
                currentScale = tweaks.animationScale,
                enabled = shizukuReady && !tweaks.isApplying,
                onScaleSelected = onAnimationScaleSelected
            )
        }

        item(key = "refresh_rate_card") {
            RefreshRateCard(
                minHz = tweaks.minRefreshRate,
                peakHz = tweaks.peakRefreshRate,
                enabled = shizukuReady && !tweaks.isApplying,
                onApplyRefreshRate = onApplyRefreshRate,
                onResetRefreshRate = onResetRefreshRate
            )
        }

        item(key = "status_bar_tuner_card") {
            StatusBarIconsCard(
                hiddenIcons = tweaks.hiddenStatusIcons,
                enabled = shizukuReady && !tweaks.isApplying,
                onToggleIcon = onToggleStatusBarIcon
            )
        }

        item(key = "reset_all_card") {
            OutlinedButton(
                onClick = { showResetConfirmDialog = true },
                enabled = shizukuReady && !tweaks.isApplying,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("reset_all_tweaks_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.reset_all_tweaks),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        item(key = "tweaks_bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ShizukuStatusCard(
    shizukuInfo: ShizukuConnectionInfo,
    onActionClick: () -> Unit
) {
    val (accentColor, icon, title, subtitle, buttonText) = when (shizukuInfo.status) {
        ShizukuStatus.CONNECTED -> Quintuple(
            StatusSuccess,
            Icons.Rounded.CheckCircle,
            "Shizuku Active",
            buildString {
                append("No-root system tweaks unlocked")
                shizukuInfo.privilegeUid?.let { uid ->
                    val mode = if (uid == 0) "Root UID 0" else "ADB Shell UID $uid"
                    append(" • $mode")
                }
            },
            "Refresh"
        )
        ShizukuStatus.PERMISSION_REQUIRED -> Quintuple(
            StatusWarning,
            Icons.Rounded.Lock,
            "Shizuku Permission Required",
            "Shizuku is running. Grant permission to apply animation, refresh rate, and SystemUI tweaks.",
            stringResource(R.string.shizuku_request_permission)
        )
        ShizukuStatus.NOT_RUNNING -> Quintuple(
            StatusWarning,
            Icons.Rounded.WarningAmber,
            "Shizuku Service Not Running",
            "Open Shizuku and start it via Wireless Debugging (no PC/root needed) to unlock tweaks.",
            stringResource(R.string.shizuku_open_app)
        )
        ShizukuStatus.NOT_INSTALLED -> Quintuple(
            StatusError,
            Icons.Rounded.Bolt,
            "Shizuku Not Installed",
            "Install Shizuku from Google Play to run safe, reversible system tweaks without root.",
            stringResource(R.string.shizuku_get_app)
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shizuku_status_card"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = accentColor.copy(alpha = 0.12f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("shizuku_action_button")
            ) {
                Text(text = buttonText, color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimationScaleCard(
    currentScale: Float,
    enabled: Boolean,
    onScaleSelected: (Float) -> Unit
) {
    val initialIndex = remember(currentScale) {
        ANIMATION_PRESETS.indices.minByOrNull { idx ->
            kotlin.math.abs(ANIMATION_PRESETS[idx] - currentScale)
        } ?: 4
    }
    var sliderPos by remember(initialIndex) { mutableFloatStateOf(initialIndex.toFloat()) }
    val previewScale = ANIMATION_PRESETS[sliderPos.roundToInt().coerceIn(0, ANIMATION_PRESETS.lastIndex)]

    TweakSectionCard(
        icon = Icons.Rounded.Animation,
        title = "Custom Animation Scale",
        subtitle = "Adjust window, transition, and animator scales simultaneously.",
        enabled = enabled,
        trailingBadge = "${previewScale}x"
    ) {
        Slider(
            value = sliderPos,
            onValueChange = { sliderPos = it },
            onValueChangeFinished = {
                val snapped = ANIMATION_PRESETS[sliderPos.roundToInt().coerceIn(0, ANIMATION_PRESETS.lastIndex)]
                onScaleSelected(snapped)
            },
            valueRange = 0f..(ANIMATION_PRESETS.lastIndex.toFloat()),
            steps = ANIMATION_PRESETS.size - 2,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("animation_scale_slider")
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ANIMATION_PRESETS.forEach { preset ->
                val selected = kotlin.math.abs(currentScale - preset) < 0.05f
                FilterChip(
                    selected = selected,
                    onClick = {
                        sliderPos = ANIMATION_PRESETS.indexOf(preset).toFloat()
                        onScaleSelected(preset)
                    },
                    enabled = enabled,
                    label = {
                        Text(
                            text = if (preset == 0f) "0.0x" else "${preset}x",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("anim_chip_${preset}")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RefreshRateCard(
    minHz: Float?,
    peakHz: Float?,
    enabled: Boolean,
    onApplyRefreshRate: (minHz: Float, peakHz: Float, label: String) -> Unit,
    onResetRefreshRate: () -> Unit
) {
    val statusText = when {
        minHz != null && peakHz != null -> "${minHz.toInt()}–${peakHz.toInt()} Hz"
        peakHz != null -> "Peak ${peakHz.toInt()} Hz"
        else -> "Default"
    }

    TweakSectionCard(
        icon = Icons.Rounded.Speed,
        title = "Refresh Rate & Smoothness",
        subtitle = "Write min_refresh_rate and peak_refresh_rate to lock 120 Hz or cap at 60 Hz.",
        enabled = enabled,
        trailingBadge = statusText
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val is60 = minHz == 60f && peakHz == 60f
            val isAdaptive = minHz == 24f && peakHz == 120f
            val is96 = minHz == 96f && peakHz == 96f
            val is120 = minHz == 120f && peakHz == 120f

            FilterChip(
                selected = is60,
                onClick = { onApplyRefreshRate(60f, 60f, "60 Hz Battery Saver") },
                enabled = enabled,
                label = { Text("60 Hz Saver") },
                modifier = Modifier.testTag("refresh_chip_60")
            )
            FilterChip(
                selected = isAdaptive,
                onClick = { onApplyRefreshRate(24f, 120f, "Adaptive 24–120 Hz") },
                enabled = enabled,
                label = { Text("Adaptive 120 Hz") },
                modifier = Modifier.testTag("refresh_chip_adaptive")
            )
            FilterChip(
                selected = is96,
                onClick = { onApplyRefreshRate(96f, 96f, "96 Hz Balanced") },
                enabled = enabled,
                label = { Text("96 Hz Lock") },
                modifier = Modifier.testTag("refresh_chip_96")
            )
            FilterChip(
                selected = is120,
                onClick = { onApplyRefreshRate(120f, 120f, "120 Hz Ultra Smooth") },
                enabled = enabled,
                label = { Text("120 Hz Lock") },
                modifier = Modifier.testTag("refresh_chip_120")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextButton(
            onClick = onResetRefreshRate,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("reset_refresh_rate_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.reset_refresh_rate))
        }
    }
}

@Composable
private fun StatusBarIconsCard(
    hiddenIcons: Set<String>,
    enabled: Boolean,
    onToggleIcon: (iconKey: String, label: String, hide: Boolean) -> Unit
) {
    TweakSectionCard(
        icon = Icons.Rounded.VisibilityOff,
        title = "Hide Status Bar Icons",
        subtitle = "Clean up SystemUI status indicators using icon_blacklist.",
        enabled = enabled,
        trailingBadge = "${hiddenIcons.size} hidden"
    ) {
        ShizukuHelper.STATUS_BAR_ICON_OPTIONS.forEachIndexed { index, option ->
            val isHidden = option.key in hiddenIcons
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) {
                        onToggleIcon(option.key, option.label, !isHidden)
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = option.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isHidden,
                    onCheckedChange = { checked ->
                        onToggleIcon(option.key, option.label, checked)
                    },
                    enabled = enabled,
                    modifier = Modifier.testTag("icon_toggle_${option.key}")
                )
            }
        }
    }
}

@Composable
private fun TweakSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    trailingBadge: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.62f),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!enabled) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Authorize Shizuku above to unlock this tweak",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            content()
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
