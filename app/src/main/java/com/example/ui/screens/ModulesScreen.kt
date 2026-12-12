package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GoodLockModule
import com.example.model.ModuleUiItem
import com.example.ui.components.DeviceStatusBanner
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.MainUiState

@Composable
fun ModulesScreen(
    uiState: MainUiState,
    onRefreshClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleCompatibleFilter: (Boolean) -> Unit,
    onClearFilters: () -> Unit,
    onModuleClick: (ModuleUiItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val installed = uiState.installedModules
    val available = uiState.availableModules

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("modules_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "device_banner") {
            DeviceStatusBanner(
                deviceInfo = uiState.deviceInfo,
                shizukuInfo = uiState.shizukuInfo,
                onRefreshClick = onRefreshClick
            )
        }

        item(key = "search_and_filter") {
            SearchAndFilterCard(
                searchQuery = uiState.searchQuery,
                showOnlyCompatible = uiState.showOnlyCompatible,
                onSearchQueryChange = onSearchQueryChange,
                onToggleCompatibleFilter = onToggleCompatibleFilter
            )
        }

        if (installed.isEmpty() && available.isEmpty()) {
            item(key = "empty_state") {
                EmptyModulesCard(
                    isCompatibilityFiltered = uiState.showOnlyCompatible,
                    isNonSamsung = !uiState.deviceInfo.isSamsung,
                    onClearFilters = onClearFilters
                )
            }
        }

        if (installed.isNotEmpty()) {
            item(key = "header_installed") {
                SectionHeader(
                    title = stringResource(R.string.installed_modules_header),
                    count = installed.size,
                    accentColor = StatusSuccess
                )
            }
            items(
                items = installed,
                key = { "installed_${it.module.id}" }
            ) { item ->
                ModuleCard(
                    item = item,
                    androidMajor = uiState.deviceInfo.androidMajorNumber,
                    onClick = { onModuleClick(item) }
                )
            }
        }

        if (available.isNotEmpty()) {
            item(key = "header_available") {
                SectionHeader(
                    title = stringResource(R.string.available_modules_header),
                    count = available.size,
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }
            items(
                items = available,
                key = { "available_${it.module.id}" }
            ) { item ->
                ModuleCard(
                    item = item,
                    androidMajor = uiState.deviceInfo.androidMajorNumber,
                    onClick = { onModuleClick(item) }
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SearchAndFilterCard(
    searchQuery: String,
    showOnlyCompatible: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleCompatibleFilter: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("module_search_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_modules_hint),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleCompatibleFilter(!showOnlyCompatible) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.filter_compatible_only),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = showOnlyCompatible,
                    onCheckedChange = onToggleCompatibleFilter,
                    modifier = Modifier.testTag("compatible_filter_switch")
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ModuleCard(
    item: ModuleUiItem,
    androidMajor: Int,
    onClick: () -> Unit
) {
    val module = item.module
    val accent = Color(module.accentHex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("module_card_${module.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = moduleIcon(module),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = module.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.isInstalled && item.installedVersionName != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusSuccess.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "v${item.installedVersionName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusSuccess,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = module.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (item.isInstalled) {
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("launch_module_${module.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.action_launch))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onClick,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("install_module_${module.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(R.string.action_install))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = module.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (item.isCompatibleWithDevice) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.WarningAmber
                        },
                        contentDescription = null,
                        tint = if (item.isCompatibleWithDevice) StatusSuccess else StatusWarning,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = item.compatibilityReason,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.isCompatibleWithDevice) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            StatusWarning
                        }
                    )
                }

                if (!item.isInstalled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Android $androidMajor+",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyModulesCard(
    isCompatibilityFiltered: Boolean,
    isNonSamsung: Boolean,
    onClearFilters: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.FilterListOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No Matching Modules",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isCompatibilityFiltered && isNonSamsung) {
                    "Good Lock modules target Samsung One UI devices. Disable the compatibility filter to browse all modules and APKMirror links."
                } else {
                    "Try clearing your search query or adjusting the compatibility filter."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onClearFilters) {
                Text("Clear Filters")
            }
        }
    }
}

private fun moduleIcon(module: GoodLockModule): ImageVector = when (module.id) {
    "quickstar" -> Icons.Rounded.Tune
    "themepark" -> Icons.Rounded.Palette
    "homeup" -> Icons.Rounded.Home
    "lockstar" -> Icons.Rounded.Lock
    "wonderland" -> Icons.Rounded.AutoAwesome
    "soundassistant" -> Icons.Rounded.VolumeUp
    "onehand" -> Icons.Rounded.Swipe
    "goodguardians" -> Icons.Rounded.BatteryChargingFull
    else -> Icons.Rounded.Tune
}
