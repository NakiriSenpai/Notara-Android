package com.notara.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notara.player.data.TrackSortMode
import com.notara.player.data.db.PlaylistEntity
import com.notara.player.data.model.LocalTrack
import com.notara.player.ui.SmartPlaylistType
import com.notara.player.ui.components.CozyArtwork
import com.notara.player.ui.components.MiniEqualizerBars
import com.notara.player.ui.formatTimeMs
import com.notara.player.ui.i18n.LocalNotaraStrings
import com.notara.player.ui.theme.LocalNotaraColors
import com.notara.player.ui.theme.NotaraMono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SearchLibraryScreen(
    filteredTracks: List<LocalTrack>,
    folders: List<String>,
    selectedFolder: String,
    favoritesOnly: Boolean,
    favoriteHashes: Set<String>,
    sortMode: TrackSortMode,
    searchQuery: String,
    isScanning: Boolean,
    customCovers: Map<String, String>,
    playlists: List<PlaylistEntity>,
    currentTrack: LocalTrack?,
    isPlaying: Boolean,
    listState: LazyListState = rememberLazyListState(),
    folderChipScrollState: ScrollState = rememberScrollState(),
    onSearchChange: (String) -> Unit,
    onFolderSelect: (String) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onSortModeSelect: (TrackSortMode) -> Unit,
    onToggleFavoriteTrack: (String) -> Unit,
    onTrackClick: (LocalTrack, List<LocalTrack>) -> Unit,
    onPlayNext: (LocalTrack) -> Unit,
    onEditTrackMetadata: (LocalTrack) -> Unit,
    onPickTrackCover: (LocalTrack) -> Unit,
    onResetTrackCover: (LocalTrack) -> Unit,
    onAddTrackToPlaylist: (PlaylistEntity, LocalTrack) -> Unit,
    onAddTracksBatchToPlaylist: (PlaylistEntity, List<LocalTrack>) -> Unit = { pl, list -> list.forEach { onAddTrackToPlaylist(pl, it) } },
    onPlayNextBatch: (List<LocalTrack>) -> Unit = { list -> list.forEach(onPlayNext) },
    onBatchEditTracks: (List<LocalTrack>) -> Unit = {},
    onBatchAddFavorites: (List<LocalTrack>) -> Unit = {},
    onDeleteTrack: (LocalTrack) -> Unit = {},
    onBatchDeleteTracks: (List<LocalTrack>) -> Unit = {}
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var showSortMenu by remember { mutableStateOf(false) }
    var tracksForPlaylistPicker by remember { mutableStateOf<List<LocalTrack>?>(null) }
    var selectedHashes by remember { mutableStateOf<Set<String>>(emptySet()) }

    val isSelectionMode = selectedHashes.isNotEmpty()
    val visibleHashSet = remember(filteredTracks) { filteredTracks.mapTo(HashSet(filteredTracks.size)) { it.trackHash } }
    val allVisibleSelected = isSelectionMode && filteredTracks.isNotEmpty() && filteredTracks.all { it.trackHash in selectedHashes }
    val selectedTracks = remember(filteredTracks, selectedHashes) {
        if (selectedHashes.isEmpty()) emptyList()
        else filteredTracks.filter { it.trackHash in selectedHashes }
    }

    fun toggleTrackSelection(hash: String, withHaptic: Boolean = false) {
        if (withHaptic) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedHashes = if (hash in selectedHashes) selectedHashes - hash else selectedHashes + hash
    }

    BackHandler(enabled = isSelectionMode) {
        selectedHashes = emptySet()
    }

    val currentIndexInList = remember(filteredTracks, currentTrack?.trackHash) {
        val curHash = currentTrack?.trackHash ?: return@remember -1
        filteredTracks.indexOfFirst { it.trackHash == curHash }
    }

    val showJumpToCurrent by remember(listState, currentIndexInList) {
        derivedStateOf {
            if (currentIndexInList < 0) return@derivedStateOf false
            val visible = listState.layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) false
            else visible.none { it.index == currentIndexInList }
        }
    }

    val ambientTopGlow = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.14f else 0.10f),
            0.24f to MaterialTheme.colorScheme.background,
            1.00f to MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(ambientTopGlow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
        ) {
            if (isSelectionMode) {
                // Contextual Multi-Select Header Bar + Select All / Clear All
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.glassSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .border(1.dp, ext.accentBorder, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { selectedHashes = emptySet() }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                            }
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.selectedCountLabel(selectedTracks.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (allVisibleSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else ext.glassInset,
                            modifier = Modifier
                                .border(1.dp, if (allVisibleSelected) ext.accentBorder else ext.hairlineBorder, RoundedCornerShape(999.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedHashes = if (allVisibleSelected) emptySet() else visibleHashSet
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (allVisibleSelected) strings.deselectAllBtn else strings.selectAllBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = ext.glassSurface,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedBorderColor = ext.hairlineBorder,
                            focusedBorderColor = ext.accentBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.glassSurface,
                        modifier = Modifier.border(1.dp, ext.hairlineBorder, RoundedCornerShape(16.dp))
                    ) {
                        IconButton(
                            onClick = {
                                if (filteredTracks.isNotEmpty()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedHashes = setOf(filteredTracks.first().trackHash)
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = strings.selectAllBtn, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.glassSurface,
                            modifier = Modifier.border(1.dp, ext.hairlineBorder, RoundedCornerShape(16.dp))
                        ) {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            DropdownMenuItem(text = { Text(strings.sortNewest) }, onClick = { showSortMenu = false; onSortModeSelect(TrackSortMode.DATE_ADDED) })
                            DropdownMenuItem(text = { Text(strings.sortTitleAz) }, onClick = { showSortMenu = false; onSortModeSelect(TrackSortMode.TITLE_AZ) })
                            DropdownMenuItem(text = { Text(strings.sortDurationDesc) }, onClick = { showSortMenu = false; onSortModeSelect(TrackSortMode.DURATION_DESC) })
                            DropdownMenuItem(text = { Text(strings.sortFavoritesFirst) }, onClick = { showSortMenu = false; onSortModeSelect(TrackSortMode.FAVORITES_FIRST) })
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(folderChipScrollState)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    label = { Text(strings.favorites) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                    )
                )
                folders.forEach { folder ->
                    val label = if (folder == "ALL_FOLDER") strings.allFolder else strings.displayFolder(folder)
                    FilterChip(
                        selected = folder == selectedFolder,
                        onClick = { onFolderSelect(folder) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            // Counter bar tipis (monospace)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeLabel = if (selectedFolder == "ALL_FOLDER") strings.allFolder else strings.displayFolder(selectedFolder)
                Text(
                    text = "${activeLabel.uppercase()} · ${strings.tracksUpperCount(filteredTracks.size)}",
                    style = NotaraMono.eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (currentIndexInList >= 0) {
                    Text(
                        text = strings.activeTrackBadge(currentIndexInList + 1),
                        style = NotaraMono.eyebrow,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                scope.launch {
                                    listState.animateScrollToItem((currentIndexInList - 2).coerceAtLeast(0))
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (isScanning) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (filteredTracks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(strings.noAudioFound, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                // True Google Photos Long-Press + Drag Range Multi-Select + Edge Auto-Scroll (60fps)
                val density = LocalDensity.current
                val topEdgeZonePx = with(density) { 88.dp.toPx() }
                val bottomEdgeZonePx = with(density) { 120.dp.toPx() }
                val maxAutoScrollStepPx = with(density) { 26.dp.toPx() }

                var isDragSelecting by remember { mutableStateOf(false) }
                var dragPointerY by remember { mutableFloatStateOf(0f) }
                var dragAnchorIndex by remember { mutableIntStateOf(-1) }
                var dragSelectAddMode by remember { mutableStateOf(true) }
                var dragBaseSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
                var lastRangeEndIndex by remember { mutableIntStateOf(-1) }

                fun resolveHitTrackIndex(pointerY: Float): Int {
                    val info = listState.layoutInfo
                    val visible = info.visibleItemsInfo
                    if (visible.isEmpty()) return -1
                    val contentY = (pointerY - info.beforeContentPadding).toInt()
                    val exact = visible.firstOrNull { item ->
                        contentY in item.offset..(item.offset + item.size)
                    }
                    return when {
                        exact != null -> exact.index
                        contentY < visible.first().offset -> visible.first().index
                        else -> visible.last().index
                    }.coerceIn(0, filteredTracks.lastIndex.coerceAtLeast(0))
                }

                fun applyDragSelectionRange(targetIndex: Int) {
                    if (dragAnchorIndex !in filteredTracks.indices || targetIndex !in filteredTracks.indices) return
                    val start = minOf(dragAnchorIndex, targetIndex)
                    val end = maxOf(dragAnchorIndex, targetIndex)
                    val rangeHashes = HashSet<String>(end - start + 1)
                    for (i in start..end) {
                        rangeHashes.add(filteredTracks[i].trackHash)
                    }
                    selectedHashes = if (dragSelectAddMode) {
                        dragBaseSelection + rangeHashes
                    } else {
                        dragBaseSelection - rangeHashes
                    }
                }

                // Auto-scroll halus 60fps saat jari mentok tepi atas / bawah layar sambil menahan drag!
                LaunchedEffect(isDragSelecting, filteredTracks) {
                    while (isDragSelecting) {
                        val viewportH = listState.layoutInfo.viewportSize.height.toFloat()
                        if (viewportH > 0f) {
                            val scrollDelta = when {
                                dragPointerY > viewportH - bottomEdgeZonePx -> {
                                    val depth = ((dragPointerY - (viewportH - bottomEdgeZonePx)) / bottomEdgeZonePx).coerceIn(0f, 1f)
                                    maxAutoScrollStepPx * (0.22f + 0.78f * depth)
                                }
                                dragPointerY < topEdgeZonePx -> {
                                    val depth = ((topEdgeZonePx - dragPointerY) / topEdgeZonePx).coerceIn(0f, 1f)
                                    -maxAutoScrollStepPx * (0.22f + 0.78f * depth)
                                }
                                else -> 0f
                            }
                            if (scrollDelta != 0f) {
                                listState.scrollBy(scrollDelta)
                                val hit = resolveHitTrackIndex(dragPointerY)
                                if (hit >= 0 && hit != lastRangeEndIndex) {
                                    lastRangeEndIndex = hit
                                    applyDragSelectionRange(hit)
                                }
                            }
                        }
                        delay(16L)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = if (isSelectionMode) 172.dp else 124.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(filteredTracks) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { startOffset ->
                                        val hit = resolveHitTrackIndex(startOffset.y)
                                        if (hit in filteredTracks.indices) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val hitHash = filteredTracks[hit].trackHash
                                            dragBaseSelection = selectedHashes
                                            dragAnchorIndex = hit
                                            lastRangeEndIndex = hit
                                            dragSelectAddMode = hitHash !in dragBaseSelection
                                            dragPointerY = startOffset.y
                                            isDragSelecting = true
                                            applyDragSelectionRange(hit)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        dragPointerY = change.position.y
                                        val hit = resolveHitTrackIndex(dragPointerY)
                                        if (hit >= 0 && hit != lastRangeEndIndex) {
                                            lastRangeEndIndex = hit
                                            applyDragSelectionRange(hit)
                                        }
                                    },
                                    onDragEnd = {
                                        isDragSelecting = false
                                        dragAnchorIndex = -1
                                        lastRangeEndIndex = -1
                                    },
                                    onDragCancel = {
                                        isDragSelecting = false
                                        dragAnchorIndex = -1
                                        lastRangeEndIndex = -1
                                    }
                                )
                            }
                    ) {
                        itemsIndexed(
                            items = filteredTracks,
                            key = { _, item -> item.mediaStoreId },
                            contentType = { _, _ -> "track_row" }
                        ) { index, track ->
                            val isSelected = track.trackHash in selectedHashes
                            TrackListRow(
                                indexNumber = index + 1,
                                track = track,
                                customCoverPath = customCovers[track.trackHash],
                                isCurrent = track.trackHash == currentTrack?.trackHash,
                                isPlaying = isPlaying,
                                isFavorite = track.trackHash in favoriteHashes,
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                onToggleFavorite = { onToggleFavoriteTrack(track.trackHash) },
                                onClick = {
                                    if (isSelectionMode) toggleTrackSelection(track.trackHash)
                                    else onTrackClick(track, filteredTracks)
                                },
                                onPlayNext = { onPlayNext(track) },
                                onEditMetadata = { onEditTrackMetadata(track) },
                                onAddToPlaylist = { tracksForPlaylistPicker = listOf(track) },
                                onPickCover = { onPickTrackCover(track) },
                                onResetCover = { onResetTrackCover(track) },
                                onDeleteTrack = { onDeleteTrack(track) }
                            )
                        }
                    }
                }
            }
        }

        // Floating Multi-Select Batch Action Dock
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = if (currentTrack != null) 96.dp else 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ext.accentBorder, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BatchActionDockButton(
                        icon = Icons.Rounded.PlaylistAdd,
                        label = strings.batchPlaylistAction,
                        highlighted = true,
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                tracksForPlaylistPicker = selectedTracks
                            }
                        }
                    )
                    BatchActionDockButton(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = strings.batchQueueAction,
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                onPlayNextBatch(selectedTracks)
                                selectedHashes = emptySet()
                            }
                        }
                    )
                    BatchActionDockButton(
                        icon = Icons.Rounded.Edit,
                        label = strings.batchTagAction,
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                onBatchEditTracks(selectedTracks)
                                selectedHashes = emptySet()
                            }
                        }
                    )
                    BatchActionDockButton(
                        icon = Icons.Rounded.Favorite,
                        label = strings.batchFavoriteAction,
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                onBatchAddFavorites(selectedTracks)
                                selectedHashes = emptySet()
                            }
                        }
                    )
                    BatchActionDockButton(
                        icon = Icons.Rounded.DeleteForever,
                        label = strings.batchDeleteAction,
                        destructive = true,
                        onClick = {
                            if (selectedTracks.isNotEmpty()) {
                                onBatchDeleteTracks(selectedTracks)
                                selectedHashes = emptySet()
                            }
                        }
                    )
                }
            }
        }

        // Floating Pill "Ke lagu aktif" saat user sedang scroll jauh di folder 100+ lagu
        AnimatedVisibility(
            visible = showJumpToCurrent && !isSelectionMode,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.88f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = if (currentTrack != null) 94.dp else 20.dp)
        ) {
            JumpToCurrentTrackPill(
                trackIndex = currentIndexInList + 1,
                onClick = {
                    if (currentIndexInList >= 0) {
                        scope.launch {
                            listState.animateScrollToItem((currentIndexInList - 2).coerceAtLeast(0))
                        }
                    }
                }
            )
        }
    }

    val targetTracks = tracksForPlaylistPicker
    if (targetTracks != null) {
        AlertDialog(
            onDismissRequest = { tracksForPlaylistPicker = null },
            title = {
                Text(
                    if (targetTracks.size > 1) "${strings.addToPlaylist} (${targetTracks.size})"
                    else strings.addToPlaylist
                )
            },
            text = {
                if (playlists.isEmpty()) Text(strings.noPlaylistYet)
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    playlists.forEach { pl ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.glassSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ext.hairlineBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    onAddTracksBatchToPlaylist(pl, targetTracks)
                                    tracksForPlaylistPicker = null
                                    selectedHashes = emptySet()
                                }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                CozyArtwork(customCoverPath = pl.customCoverPath, albumArtUri = null, seedKey = "pl_${pl.id}_${pl.name}", sizeDp = 36, cornerDp = 8, isPlaylist = true)
                                Spacer(Modifier.width(10.dp))
                                Text(pl.name, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { tracksForPlaylistPicker = null }) { Text(strings.closeBtn) } }
        )
    }
}

@Composable
fun PlaylistsScreen(
    allTracks: List<LocalTrack>,
    playlists: List<PlaylistEntity>,
    playlistTrackMap: Map<Long, List<String>>,
    openedPlaylistId: Long?,
    smartPinnedTracks: List<LocalTrack> = emptyList(),
    smartMostPlayedTracks: List<LocalTrack> = emptyList(),
    smartRecentlyAddedTracks: List<LocalTrack> = emptyList(),
    smartNeverPlayedTracks: List<LocalTrack> = emptyList(),
    customCovers: Map<String, String>,
    currentTrack: LocalTrack?,
    isPlaying: Boolean,
    gridState: LazyGridState = rememberLazyGridState(),
    detailListState: LazyListState = rememberLazyListState(),
    onOpenPlaylist: (Long?) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onCreatePlaylistWithPhoto: (String) -> Unit,
    onRenamePlaylist: (PlaylistEntity, String) -> Unit,
    onPickPlaylistCover: (PlaylistEntity) -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onTrackClick: (LocalTrack, List<LocalTrack>) -> Unit,
    onPlayNext: (LocalTrack) -> Unit,
    onShufflePlaylist: (List<LocalTrack>) -> Unit,
    onRemoveTrackFromPlaylist: (Long, String) -> Unit
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current
    val scope = rememberCoroutineScope()
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var openedSmartType by remember { mutableStateOf<SmartPlaylistType?>(null) }
    var playlistSearch by remember(openedPlaylistId, openedSmartType) { mutableStateOf("") }

    BackHandler(enabled = openedSmartType != null) {
        openedSmartType = null
    }

    val openedPlaylist = playlists.firstOrNull { it.id == openedPlaylistId }

    val ambientTopGlow = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.16f else 0.12f),
            0.28f to MaterialTheme.colorScheme.background,
            1.00f to MaterialTheme.colorScheme.background
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(ambientTopGlow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 12.dp)
        ) {
            if (openedPlaylist != null) {
                // Pertahankan urutan asli lagu saat ditambahkan ke playlist!
                val orderedHashes = playlistTrackMap[openedPlaylist.id].orEmpty()
                val plTracks = remember(allTracks, orderedHashes) {
                    val byHash = allTracks.associateBy { it.trackHash }
                    orderedHashes.mapNotNull { byHash[it] }.distinctBy { it.trackHash }
                }
                val displayedTracks = remember(plTracks, playlistSearch) {
                    val q = playlistSearch.trim().lowercase()
                    if (q.isEmpty()) plTracks
                    else plTracks.filter {
                        it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
                    }
                }

                // Item index 0 di LazyColumn adalah header banner, jadi indeks lagu mulai dari +1 (+1 lagi jika search bar tampil)
                val showInlineSearch = plTracks.size >= 6
                val headerItemOffset = if (showInlineSearch) 2 else 1
                val currentTrackPos = remember(displayedTracks, currentTrack?.trackHash) {
                    val curHash = currentTrack?.trackHash ?: return@remember -1
                    displayedTracks.indexOfFirst { it.trackHash == curHash }
                }
                val currentLazyItemIdx = if (currentTrackPos >= 0) currentTrackPos + headerItemOffset else -1

                val showJumpToCurrent by remember(detailListState, currentLazyItemIdx) {
                    derivedStateOf {
                        if (currentLazyItemIdx < 0) return@derivedStateOf false
                        val visible = detailListState.layoutInfo.visibleItemsInfo
                        if (visible.isEmpty()) false
                        else visible.none { it.index == currentLazyItemIdx }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onOpenPlaylist(null) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                        Column {
                            Text(strings.playlists.uppercase(), style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.primary)
                            Text(openedPlaylist.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (currentTrackPos >= 0) {
                        Text(
                            text = strings.activeTrackBadge(currentTrackPos + 1),
                            style = NotaraMono.eyebrow,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    scope.launch {
                                        detailListState.animateScrollToItem((currentLazyItemIdx - 1).coerceAtLeast(0))
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = detailListState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 124.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Header Bento Banner
                        item(key = "pl_header_${openedPlaylist.id}") {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = ext.glassSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(listOf(ext.accentBorder, ext.hairlineBorder)),
                                        RoundedCornerShape(26.dp)
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CozyArtwork(
                                        customCoverPath = openedPlaylist.customCoverPath,
                                        albumArtUri = null,
                                        seedKey = "pl_${openedPlaylist.id}_${openedPlaylist.name}",
                                        sizeDp = 124,
                                        cornerDp = 24,
                                        isPlaylist = true,
                                        modifier = Modifier.clickable { onPickPlaylistCover(openedPlaylist) }
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(openedPlaylist.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(strings.songsCount(plTracks.size), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (plTracks.isNotEmpty()) ext.primaryButtonBrush else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)))
                                                .clickable(enabled = plTracks.isNotEmpty()) {
                                                    plTracks.firstOrNull()?.let { onTrackClick(it, plTracks) }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(19.dp))
                                                Text(strings.playBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                                            }
                                        }
                                        FilledTonalButton(
                                            onClick = { if (plTracks.isNotEmpty()) onShufflePlaylist(plTracks) },
                                            enabled = plTracks.isNotEmpty(),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).height(42.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(strings.shuffle)
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = ext.glassInset,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .border(1.dp, ext.hairlineBorder, CircleShape)
                                                .clickable { onPickPlaylistCover(openedPlaylist) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Pencarian cepat di dalam playlist panjang (6+ lagu)
                        if (showInlineSearch) {
                            item(key = "pl_search_${openedPlaylist.id}") {
                                OutlinedTextField(
                                    value = playlistSearch,
                                    onValueChange = { playlistSearch = it },
                                    placeholder = { Text(strings.searchInPlaylistHint(openedPlaylist.name), style = MaterialTheme.typography.bodySmall) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                    trailingIcon = {
                                        if (playlistSearch.isNotEmpty()) {
                                            IconButton(onClick = { playlistSearch = "" }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedContainerColor = ext.glassSurface,
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        unfocusedBorderColor = ext.hairlineBorder,
                                        focusedBorderColor = ext.accentBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        if (displayedTracks.isEmpty()) {
                            item(key = "pl_empty") {
                                Text(
                                    text = if (plTracks.isEmpty()) strings.emptyPlaylistDetail else strings.noMatchingSearch,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        } else {
                            itemsIndexed(displayedTracks, key = { _, t -> t.trackHash }) { idx, track ->
                                val isCurrent = track.trackHash == currentTrack?.trackHash
                                var rowMenu by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isCurrent) ext.glassSurface else Color.Transparent)
                                        .then(
                                            if (isCurrent) Modifier.border(1.dp, ext.accentBorder, RoundedCornerShape(16.dp))
                                            else Modifier
                                        )
                                        .clickable { onTrackClick(track, plTracks) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "%02d".format(idx + 1),
                                        style = NotaraMono.labelSmall,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.width(24.dp)
                                    )
                                    CozyArtwork(customCoverPath = customCovers[track.trackHash], albumArtUri = track.albumArtUri, seedKey = track.trackHash, sizeDp = 44, cornerDp = 11)
                                    Spacer(Modifier.width(11.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(strings.displayArtist(track.artist), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            Text("· ${formatTimeMs(track.durationMs)}", style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                                        }
                                    }
                                    if (isCurrent) MiniEqualizerBars(isPlaying = isPlaying, modifier = Modifier.padding(horizontal = 6.dp))
                                    Box {
                                        IconButton(onClick = { rowMenu = true }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        DropdownMenu(expanded = rowMenu, onDismissRequest = { rowMenu = false }) {
                                            DropdownMenuItem(
                                                text = { Text(strings.playNextMenu) },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) },
                                                onClick = { rowMenu = false; onPlayNext(track) }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.removeFromPlaylist) },
                                                leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                                onClick = { rowMenu = false; onRemoveTrackFromPlaylist(openedPlaylist.id, track.trackHash) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showJumpToCurrent,
                        enter = fadeIn() + scaleIn(initialScale = 0.88f),
                        exit = fadeOut() + scaleOut(targetScale = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = if (currentTrack != null) 94.dp else 20.dp)
                    ) {
                        JumpToCurrentTrackPill(
                            trackIndex = currentTrackPos + 1,
                            onClick = {
                                if (currentLazyItemIdx >= 0) {
                                    scope.launch {
                                        detailListState.animateScrollToItem((currentLazyItemIdx - 1).coerceAtLeast(0))
                                    }
                                }
                            }
                        )
                    }
                }
            } else if (openedSmartType != null) {
                val activeSmart = openedSmartType!!
                val smartTitle = when (activeSmart) {
                    SmartPlaylistType.PINNED -> strings.smartPinnedTitle
                    SmartPlaylistType.MOST_PLAYED -> strings.smartMostPlayedTitle
                    SmartPlaylistType.RECENTLY_ADDED -> strings.smartRecentlyAddedTitle
                    SmartPlaylistType.NEVER_PLAYED -> strings.smartNeverPlayedTitle
                }
                val smartIcon = when (activeSmart) {
                    SmartPlaylistType.PINNED -> Icons.Rounded.PushPin
                    SmartPlaylistType.MOST_PLAYED -> Icons.Rounded.Whatshot
                    SmartPlaylistType.RECENTLY_ADDED -> Icons.Rounded.NewReleases
                    SmartPlaylistType.NEVER_PLAYED -> Icons.Rounded.AutoAwesome
                }
                val smartTracks = when (activeSmart) {
                    SmartPlaylistType.PINNED -> smartPinnedTracks
                    SmartPlaylistType.MOST_PLAYED -> smartMostPlayedTracks
                    SmartPlaylistType.RECENTLY_ADDED -> smartRecentlyAddedTracks
                    SmartPlaylistType.NEVER_PLAYED -> smartNeverPlayedTracks
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { openedSmartType = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    }
                    Column {
                        Text(strings.smartPlaylistsEyebrow, style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.primary)
                        Text(smartTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "smart_banner_${activeSmart.name}") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = ext.glassSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ext.accentBorder, RoundedCornerShape(24.dp))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(smartIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(smartTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                                Text(strings.songsCount(smartTracks.size), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(14.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (smartTracks.isNotEmpty()) ext.primaryButtonBrush else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)))
                                            .clickable(enabled = smartTracks.isNotEmpty()) {
                                                smartTracks.firstOrNull()?.let { onTrackClick(it, smartTracks) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(19.dp))
                                            Text(strings.playBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { if (smartTracks.isNotEmpty()) onShufflePlaylist(smartTracks) },
                                        enabled = smartTracks.isNotEmpty(),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(strings.shuffle)
                                    }
                                }
                            }
                        }
                    }

                    if (smartTracks.isEmpty()) {
                        item(key = "smart_empty") {
                            Text(strings.noAudioFound, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                        }
                    } else {
                        itemsIndexed(smartTracks, key = { _, t -> "smart_${activeSmart.name}_${t.trackHash}" }) { idx, track ->
                            val isCurrent = track.trackHash == currentTrack?.trackHash
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isCurrent) ext.glassSurface else Color.Transparent)
                                    .then(if (isCurrent) Modifier.border(1.dp, ext.accentBorder, RoundedCornerShape(16.dp)) else Modifier)
                                    .clickable { onTrackClick(track, smartTracks) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("%02d".format(idx + 1), style = NotaraMono.labelSmall, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f), modifier = Modifier.width(24.dp))
                                CozyArtwork(customCoverPath = customCovers[track.trackHash], albumArtUri = track.albumArtUri, seedKey = track.trackHash, sizeDp = 44, cornerDp = 11)
                                Spacer(Modifier.width(11.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(strings.displayArtist(track.artist), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        Text("· ${formatTimeMs(track.durationMs)}", style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
                                    }
                                }
                                if (isCurrent) MiniEqualizerBars(isPlaying = isPlaying, modifier = Modifier.padding(horizontal = 6.dp))
                            }
                        }
                    }
                }
            } else {
                // Smart Playlists + Grid 2 Kolom Visual Foto Playlist
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.collectionsEyebrow, style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.primary)
                            Text(strings.playlists, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.primaryButtonBrush)
                                .clickable { showCreateDialog = true }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                                Text(strings.createBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }

                    // Offline Smart Playlists Horizontal Carousel
                    Text(
                        text = strings.smartPlaylistsEyebrow,
                        style = NotaraMono.eyebrow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
                    ) {
                        val smartItems = listOf(
                            Triple(SmartPlaylistType.PINNED, Icons.Rounded.PushPin, strings.smartPinnedTitle to smartPinnedTracks.size),
                            Triple(SmartPlaylistType.MOST_PLAYED, Icons.Rounded.Whatshot, strings.smartMostPlayedTitle to smartMostPlayedTracks.size),
                            Triple(SmartPlaylistType.RECENTLY_ADDED, Icons.Rounded.NewReleases, strings.smartRecentlyAddedTitle to smartRecentlyAddedTracks.size),
                            Triple(SmartPlaylistType.NEVER_PLAYED, Icons.Rounded.AutoAwesome, strings.smartNeverPlayedTitle to smartNeverPlayedTracks.size)
                        )
                        items(smartItems, key = { it.first.name }) { (type, icon, info) ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ext.glassSurface,
                                modifier = Modifier
                                    .width(134.dp)
                                    .border(1.dp, ext.hairlineBorder, RoundedCornerShape(18.dp))
                                    .clickable { openedSmartType = type }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(info.first, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(strings.songsCount(info.second), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (playlists.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(strings.emptyPlaylists, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp)
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                val count = playlistTrackMap[pl.id]?.size ?: 0
                                var menuExpanded by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = ext.glassSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, ext.hairlineBorder, RoundedCornerShape(22.dp))
                                        .clickable { onOpenPlaylist(pl.id) }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                                            CozyArtwork(
                                                customCoverPath = pl.customCoverPath,
                                                albumArtUri = null,
                                                seedKey = "pl_${pl.id}_${pl.name}",
                                                sizeDp = 160,
                                                cornerDp = 16,
                                                isPlaylist = true,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    IconButton(onClick = { menuExpanded = true }) {
                                                        Icon(Icons.Rounded.MoreVert, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                                    DropdownMenuItem(text = { Text(strings.changePlaylistPhoto) }, leadingIcon = { Icon(Icons.Rounded.Image, null) }, onClick = { menuExpanded = false; onPickPlaylistCover(pl) })
                                                    DropdownMenuItem(text = { Text(strings.renamePlaylist) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { menuExpanded = false; renamingPlaylist = pl })
                                                    DropdownMenuItem(text = { Text(strings.deletePlaylist) }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menuExpanded = false; onDeletePlaylist(pl) })
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(pl.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(strings.songsCount(count), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.createPlaylistTitle) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.playlistNameLabel) }, placeholder = { Text(strings.playlistNameHint) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { val fn = name.trim().ifBlank { "Playlist" }; showCreateDialog = false; onCreatePlaylistWithPhoto(fn) }) { Text(strings.addPhotoBtn) }
                    Button(onClick = { val fn = name.trim().ifBlank { "Playlist" }; showCreateDialog = false; onCreatePlaylist(fn) }) { Text(strings.createBtn) }
                }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancelBtn) } }
        )
    }

    val toRename = renamingPlaylist
    if (toRename != null) {
        var newName by remember(toRename) { mutableStateOf(toRename.name) }
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            title = { Text(strings.renamePlaylist) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { Button(onClick = { onRenamePlaylist(toRename, newName); renamingPlaylist = null }) { Text(strings.saveBtn) } },
            dismissButton = { TextButton(onClick = { renamingPlaylist = null }) { Text(strings.cancelBtn) } }
        )
    }
}

@Composable
private fun JumpToCurrentTrackPill(
    trackIndex: Int,
    onClick: () -> Unit
) {
    val ext = LocalNotaraColors.current
    val strings = LocalNotaraStrings.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .border(1.dp, ext.accentBorder, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = strings.jumpToTrackPill(trackIndex),
                style = NotaraMono.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BatchActionDockButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val iconTint = when {
        destructive -> MaterialTheme.colorScheme.error
        highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val textTint = when {
        destructive -> MaterialTheme.colorScheme.error
        highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bgTint = when {
        destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
        highlighted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        else -> Color.Transparent
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgTint)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (highlighted || destructive) FontWeight.Bold else FontWeight.Medium,
            color = textTint,
            maxLines = 1
        )
    }
}

@Composable
private fun TrackListRow(
    indexNumber: Int,
    track: LocalTrack,
    customCoverPath: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onEditMetadata: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPickCover: () -> Unit,
    onResetCover: () -> Unit,
    onDeleteTrack: () -> Unit = {}
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    val isHighlighted = isSelected || isCurrent
    val rowBg = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        isCurrent -> ext.glassSurface
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isCurrent -> ext.accentBorder
        else -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .then(if (isHighlighted) Modifier.border(1.dp, borderColor, RoundedCornerShape(16.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
            if (isSelectionMode) {
                Box(
                    modifier = Modifier.width(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Text(
                    text = "%02d".format(indexNumber),
                    style = NotaraMono.labelSmall,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.width(26.dp)
                )
            }
            CozyArtwork(customCoverPath = customCoverPath, albumArtUri = track.albumArtUri, seedKey = track.trackHash, sizeDp = 46, cornerDp = 12)
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrent || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCurrent || isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = strings.displayArtist(track.artist),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "· ${formatTimeMs(track.durationMs)}",
                        style = NotaraMono.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
            if (isCurrent && !isSelectionMode) MiniEqualizerBars(isPlaying = isPlaying, modifier = Modifier.padding(horizontal = 4.dp))
            if (!isSelectionMode) {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text(strings.playNextMenu) }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, null) }, onClick = { menuExpanded = false; onPlayNext() })
                        DropdownMenuItem(text = { Text(strings.editTagTitle) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { menuExpanded = false; onEditMetadata() })
                        DropdownMenuItem(text = { Text(strings.addToPlaylist) }, leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null) }, onClick = { menuExpanded = false; onAddToPlaylist() })
                        DropdownMenuItem(text = { Text(strings.changeTrackPhoto) }, leadingIcon = { Icon(Icons.Rounded.Image, null) }, onClick = { menuExpanded = false; onPickCover() })
                        if (customCoverPath != null) {
                            DropdownMenuItem(text = { Text(strings.resetTrackPhoto) }, leadingIcon = { Icon(Icons.Rounded.Refresh, null) }, onClick = { menuExpanded = false; onResetCover() })
                        }
                        DropdownMenuItem(
                            text = { Text(strings.deleteFromDeviceMenu, color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDeleteTrack() }
                        )
                    }
                }
            }
        }
    }

@Composable
fun CozySegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalNotaraColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (selected) Modifier.background(ext.primaryButtonBrush)
                else Modifier.background(Color.Transparent)
            )
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
