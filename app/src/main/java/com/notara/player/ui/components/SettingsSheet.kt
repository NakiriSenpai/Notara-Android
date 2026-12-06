package com.notara.player.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.notara.player.data.LibraryFilterConfig
import com.notara.player.ui.formatTimeMs
import com.notara.player.ui.i18n.AppLanguage
import com.notara.player.ui.i18n.LocalNotaraStrings
import com.notara.player.ui.theme.AppThemePreset
import com.notara.player.ui.theme.LocalNotaraColors
import com.notara.player.ui.theme.NotaraMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    themePreset: AppThemePreset,
    language: AppLanguage,
    filterConfig: LibraryFilterConfig,
    allFolders: List<String>,
    sleepTimerRemainingMs: Long?,
    isBackgroundSyncing: Boolean,
    autoFetchLyrics: Boolean,
    romanizeLyrics: Boolean,
    onToggleAutoFetchLyrics: (Boolean) -> Unit,
    onToggleRomanizeLyrics: (Boolean) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onMinDurationSelect: (Int) -> Unit,
    onToggleHideFolder: (String) -> Unit,
    onExportFullBackup: () -> Unit,
    onRestoreFullBackup: () -> Unit,
    onRescanLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalNotaraColors.current
    val strings = LocalNotaraStrings.current
    var showAllFolders by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "NOTARA · v5.4.0",
                        style = NotaraMono.eyebrow,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                // Status pill ala website
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ext.glassSurface,
                    modifier = Modifier.border(1.dp, ext.hairlineBorder, RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isBackgroundSyncing) MaterialTheme.colorScheme.primary else ext.emeraldStatus)
                        )
                        Text(
                            text = if (isBackgroundSyncing) strings.syncingBadge else strings.autoSyncOnBadge,
                            style = NotaraMono.eyebrow,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Tema & Bahasa
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.glassSurface,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, ext.hairlineBorder, RoundedCornerShape(18.dp))
                        .clickable { onDismiss(); onOpenThemePicker() }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.themeCardEyebrow, style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(2.dp))
                            Text(strings.themeName(themePreset), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.glassSurface,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, ext.hairlineBorder, RoundedCornerShape(18.dp))
                        .clickable { onDismiss(); onOpenLanguagePicker() }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.languageCardEyebrow, style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(2.dp))
                            Text(language.nativeName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            // Auto-Lirik Sinkron (LRCLIB) & Konversi Romaji/Alfabet Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ext.glassSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (autoFetchLyrics || romanizeLyrics) ext.accentBorder else ext.hairlineBorder,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleAutoFetchLyrics(!autoFetchLyrics) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Lyrics, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column {
                                Text(strings.autoLyricsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = strings.autoLyricsDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = autoFetchLyrics, onCheckedChange = onToggleAutoFetchLyrics)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleRomanizeLyrics(!romanizeLyrics) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(strings.romanizeLyricsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = strings.romanizeLyricsDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = romanizeLyrics, onCheckedChange = onToggleRomanizeLyrics)
                    }
                }
            }

            // Sleep Timer Card (Fade-out halus 5 detik)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ext.glassSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (sleepTimerRemainingMs != null) ext.accentBorder else ext.hairlineBorder,
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Bedtime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                            Text(strings.sleepTimerTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (sleepTimerRemainingMs != null) {
                            Text(
                                text = formatTimeMs(sleepTimerRemainingMs),
                                style = NotaraMono.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(strings.sleepTimerOff.uppercase(), style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(
                        text = strings.sleepTimerDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to strings.sleepTimerOff, 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                            val selected = if (mins == 0) sleepTimerRemainingMs == null else false
                            FilterChip(
                                selected = selected,
                                onClick = { onSetSleepTimerMinutes(mins) },
                                label = { Text(label, style = NotaraMono.labelMedium) },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // Filter Durasi Minimum & Sembunyikan Folder (semua folder kini tampil!)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ext.glassSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ext.hairlineBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.minDurationTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = strings.minDurationDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 15, 30, 60).forEach { sec ->
                            FilterChip(
                                selected = filterConfig.minDurationSec == sec,
                                onClick = { onMinDurationSelect(sec) },
                                label = { Text(">= ${sec}s", style = NotaraMono.labelMedium) },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    if (allFolders.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        val visibleFolderList = if (showAllFolders) allFolders else allFolders.take(8)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.hideFoldersTitle(filterConfig.hiddenFolders.size, allFolders.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (allFolders.size > 8) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { showAllFolders = !showAllFolders }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (showAllFolders) strings.collapseLabel else strings.showAllLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = if (showAllFolders) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        visibleFolderList.forEach { folder ->
                            val isHidden = folder in filterConfig.hiddenFolders
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleHideFolder(folder) }
                                    .padding(vertical = 3.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.displayFolder(folder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                                Switch(checked = isHidden, onCheckedChange = { onToggleHideFolder(folder) })
                            }
                        }
                    }
                }
            }

            // Backup & Restore Penuh (1 File) + Rescan Manual
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ext.glassSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ext.hairlineBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.backupSectionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = strings.backupSectionDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onDismiss(); onExportFullBackup() },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.backupBtn)
                        }
                        OutlinedButton(
                            onClick = { onDismiss(); onRestoreFullBackup() },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.restoreBtn)
                        }
                    }
                    OutlinedButton(
                        onClick = { onDismiss(); onRescanLibrary() },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.manualRescanBtn)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
