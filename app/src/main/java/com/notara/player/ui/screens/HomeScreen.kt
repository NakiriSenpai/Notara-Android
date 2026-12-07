package com.notara.player.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notara.player.data.db.PlaylistEntity
import com.notara.player.data.model.LocalTrack
import com.notara.player.ui.components.CozyArtwork
import com.notara.player.ui.components.MiniWaveformProgressBar
import com.notara.player.ui.components.NotaraBrandIcon
import com.notara.player.ui.formatTimeMs
import com.notara.player.ui.i18n.LocalNotaraStrings
import com.notara.player.ui.theme.LocalNotaraColors
import com.notara.player.ui.theme.NotaraMono
import kotlinx.coroutines.flow.StateFlow

@Composable
fun HomeScreen(
    heroTrack: LocalTrack?,
    waveformBars: List<Float>,
    isPlaying: Boolean,
    isHeroCurrentlyPlaying: Boolean,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    favoriteCount: Int,
    totalTrackCount: Int,
    sleepTimerRemainingMs: Long?,
    sleepStopAfterCurrentTrack: Boolean = false,
    recentlyPlayed: List<LocalTrack>,
    fallbackTracks: List<LocalTrack>,
    playlists: List<PlaylistEntity>,
    playlistTrackMap: Map<Long, List<String>>,
    customCovers: Map<String, String>,
    listState: LazyListState = rememberLazyListState(),
    onOpenSettings: () -> Unit,
    onHeroCardClick: (LocalTrack) -> Unit,
    onHeroPlayPause: (LocalTrack) -> Unit,
    onHeroSeek: (Long) -> Unit,
    onQuickShuffleAll: () -> Unit,
    onQuickOpenFavorites: () -> Unit,
    onQuickOpenLibrary: () -> Unit,
    onTrackClick: (LocalTrack, List<LocalTrack>) -> Unit,
    onPlaylistClick: (PlaylistEntity) -> Unit,
    onCreatePlaylistClick: () -> Unit
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current
    val recentList = if (recentlyPlayed.isNotEmpty()) recentlyPlayed else fallbackTracks.take(10)

    // Pendar ambient Liquid Amber & Rose halus khas website Notara
    val ambientTopGlow = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
            0.26f to MaterialTheme.colorScheme.secondary.copy(alpha = if (ext.isDark) 0.05f else 0.03f),
            0.52f to MaterialTheme.colorScheme.background,
            1.00f to MaterialTheme.colorScheme.background
        )
    )

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(ambientTopGlow),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Top Header selaras website: [Logo N-Waveform] Notara ●   |   [Sleep / Settings]
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotaraBrandIcon(size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Notara",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            text = strings.offlineAudioTracks(totalTrackCount),
                            style = NotaraMono.eyebrow,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (sleepTimerRemainingMs != null || sleepStopAfterCurrentTrack) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier
                                .border(1.dp, ext.accentBorder, RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenSettings)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Bedtime, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (sleepStopAfterCurrentTrack) strings.sleepEndOfTrackBadge else formatTimeMs(sleepTimerRemainingMs ?: 0L),
                                    style = NotaraMono.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ext.glassSurface,
                        modifier = Modifier.border(1.dp, ext.hairlineBorder, CircleShape)
                    ) {
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 2. Acoustic Obsidian Hero Card (Smoked Glass + Specular Border + Liquid Amber Squircle CTA)
        if (heroTrack != null) {
            item {
                val cardGradient = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.16f else 0.14f),
                        ext.glassSurface,
                        MaterialTheme.colorScheme.secondary.copy(alpha = if (ext.isDark) 0.10f else 0.08f)
                    )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(ext.glassSurface)
                        .background(cardGradient)
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(ext.accentBorder, ext.hairlineBorder)),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable { onHeroCardClick(heroTrack) }
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isHeroCurrentlyPlaying && isPlaying) ext.emeraldStatus else MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = if (isHeroCurrentlyPlaying && isPlaying) strings.nowPlayingEyebrow else strings.resumeSessionEyebrow,
                                    style = NotaraMono.eyebrow,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = strings.displayFolder(heroTrack.folderName).uppercase(),
                                style = NotaraMono.eyebrow,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            CozyArtwork(
                                customCoverPath = customCovers[heroTrack.trackHash],
                                albumArtUri = heroTrack.albumArtUri,
                                seedKey = heroTrack.trackHash,
                                sizeDp = 60,
                                cornerDp = 16
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = heroTrack.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = strings.displayArtist(heroTrack.artist),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            // Liquid Amber Gradient Squircle CTA ala website mockup
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ext.primaryButtonBrush)
                                    .clickable { onHeroPlayPause(heroTrack) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isHeroCurrentlyPlaying && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        MiniWaveformProgressBar(
                            amplitudes = waveformBars,
                            positionMsFlow = positionMsFlow,
                            durationMs = if (isHeroCurrentlyPlaying) durationMs else heroTrack.durationMs,
                            isActiveTrack = isHeroCurrentlyPlaying,
                            isPlaying = isPlaying,
                            onSeek = if (isHeroCurrentlyPlaying) onHeroSeek else null
                        )
                    }
                }
            }
        }

        // 3. Bento Quick Action Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HomeQuickTile(
                    icon = Icons.Rounded.Shuffle,
                    title = strings.shuffle,
                    subtitle = strings.tracksUpperCount(totalTrackCount),
                    onClick = onQuickShuffleAll,
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = Icons.Rounded.Favorite,
                    title = strings.favorites,
                    subtitle = strings.tracksUpperCount(favoriteCount),
                    onClick = onQuickOpenFavorites,
                    modifier = Modifier.weight(1f)
                )
                HomeQuickTile(
                    icon = Icons.Rounded.LibraryMusic,
                    title = strings.allSongs,
                    subtitle = strings.exploreLabel,
                    onClick = onQuickOpenLibrary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Recently Played Horizontal Carousel
        if (recentList.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = strings.recentSessionsEyebrow,
                                style = NotaraMono.eyebrow,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.recentlyPlayedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${recentList.size}",
                            style = NotaraMono.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentList, key = { it.trackHash }) { track ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ext.glassSurface,
                                modifier = Modifier
                                    .width(118.dp)
                                    .border(1.dp, ext.hairlineBorder, RoundedCornerShape(18.dp))
                                    .clickable { onTrackClick(track, recentList) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    CozyArtwork(
                                        customCoverPath = customCovers[track.trackHash],
                                        albumArtUri = track.albumArtUri,
                                        seedKey = track.trackHash,
                                        sizeDp = 102,
                                        cornerDp = 13
                                    )
                                    Spacer(Modifier.height(7.dp))
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.displayArtist(track.artist),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Playlists Horizontal Photo Bento Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        text = strings.collectionsEyebrow,
                        style = NotaraMono.eyebrow,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.playlists,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        val count = playlistTrackMap[pl.id]?.size ?: 0
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ext.glassSurface,
                            modifier = Modifier
                                .width(128.dp)
                                .border(1.dp, ext.hairlineBorder, RoundedCornerShape(20.dp))
                                .clickable { onPlaylistClick(pl) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                CozyArtwork(
                                    customCoverPath = pl.customCoverPath,
                                    albumArtUri = null,
                                    seedKey = "pl_${pl.id}_${pl.name}",
                                    sizeDp = 108,
                                    cornerDp = 14,
                                    isPlaylist = true
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(pl.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(strings.songsCount(count), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ext.glassSurface.copy(alpha = 0.55f),
                            modifier = Modifier
                                .width(116.dp)
                                .height(168.dp)
                                .border(1.dp, ext.accentBorder, RoundedCornerShape(20.dp))
                                .clickable(onClick = onCreatePlaylistClick)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(strings.createBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalNotaraColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ext.glassSurface,
        modifier = modifier
            .border(1.dp, ext.hairlineBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
