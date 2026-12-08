package com.notara.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notara.player.data.LrcLibCandidate
import com.notara.player.data.LrcLibClient
import com.notara.player.data.db.PlaylistEntity
import com.notara.player.data.db.TrackMarkerEntity
import com.notara.player.data.db.TrackTranscriptEntity
import com.notara.player.data.model.AudioEffectsState
import com.notara.player.data.model.LocalTrack
import com.notara.player.ui.AbLoopState
import com.notara.player.ui.NotaraRepeatMode
import com.notara.player.ui.components.CozyArtwork
import com.notara.player.ui.components.WaveformSeekBar
import com.notara.player.ui.components.parseHexColor
import com.notara.player.ui.formatTimeMs
import com.notara.player.ui.i18n.LocalNotaraStrings
import com.notara.player.ui.theme.LocalNotaraColors
import com.notara.player.ui.theme.NotaraMono
import kotlinx.coroutines.flow.StateFlow

private val pinColors = listOf("#E8A864", "#D99AA4", "#6B9E78", "#60A5FA", "#C084FC")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    track: LocalTrack,
    customCoverPath: String?,
    customCovers: Map<String, String>,
    isFavorite: Boolean,
    queue: List<LocalTrack>,
    playlists: List<PlaylistEntity>,
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: NotaraRepeatMode,
    abLoop: AbLoopState,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    waveformBars: List<Float>,
    markers: List<TrackMarkerEntity>,
    selectedMarker: TrackMarkerEntity?,
    transcriptLines: List<TrackTranscriptEntity>,
    romanizeLyrics: Boolean,
    romanizedLyricsMap: Map<Long, String>,
    isFetchingLyrics: Boolean,
    lyricsSearchResults: List<LrcLibCandidate>,
    isSearchingLyrics: Boolean,
    lyricsSearchError: String?,
    effectsState: AudioEffectsState,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSeekDelta: (Long) -> Unit,
    onEditTrackMetadata: () -> Unit,
    onCycleAbLoop: () -> Unit,
    onJumpQueueIndex: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onMarkerTap: (TrackMarkerEntity) -> Unit,
    onClearSelectedMarker: () -> Unit,
    onAddMarker: (Long, String, String, String) -> Unit,
    onUpdateMarker: (TrackMarkerEntity, String, String, Long, String) -> Unit,
    onDeleteMarker: (TrackMarkerEntity) -> Unit,
    onOpenEffects: () -> Unit,
    onPickTrackCover: () -> Unit,
    onAddTrackToPlaylist: (PlaylistEntity) -> Unit,
    onSaveTranscriptRaw: (String) -> Unit,
    onSyncTranscriptLine: (TrackTranscriptEntity) -> Unit,
    onToggleRomanizeLyrics: () -> Unit,
    onFetchOnlineLyrics: () -> Unit,
    onSearchOnlineLyrics: (String) -> Unit,
    onApplyOnlineLyrics: (LrcLibCandidate) -> Unit,
    onClearLyricsSearch: () -> Unit,
    onShiftLyricsOffset: (Long) -> Unit,
    onImportTranscriptFile: () -> Unit,
    onExportTranscriptLrc: () -> Unit,
    onExportMarkersJson: () -> Unit,
    onImportMarkersJson: () -> Unit,
    onCopyMarkersText: () -> Unit = {},
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    onRemoveQueueItem: (Int) -> Unit = {},
    onSaveQueueAsPlaylist: (String) -> Unit = {}
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current

    var isLyricsMode by remember { mutableStateOf(false) }
    var forceShowCover by remember { mutableStateOf(false) }
    var tapToSyncMode by remember { mutableStateOf(false) }
    var showAddMarkerDialog by remember { mutableStateOf(false) }
    var editingMarker by remember { mutableStateOf<TrackMarkerEntity?>(null) }
    var showEditTranscriptDialog by remember { mutableStateOf(false) }
    var showOnlineLyricsSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSaveQueueDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedMarker?.id) {
        if (selectedMarker != null) {
            forceShowCover = false
            isLyricsMode = false
        }
    }

    val warmLampGradient = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to MaterialTheme.colorScheme.primary.copy(alpha = if (ext.isDark) 0.28f else 0.22f),
            0.30f to MaterialTheme.colorScheme.secondary.copy(alpha = if (ext.isDark) 0.10f else 0.08f),
            0.58f to MaterialTheme.colorScheme.background,
            1.00f to MaterialTheme.colorScheme.background
        )
    )

    val playButtonRadius by animateDpAsState(
        targetValue = if (isPlaying) 18.dp else 28.dp,
        animationSpec = tween(200),
        label = "play_morph"
    )
    val coverScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = tween(240),
        label = "cover_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(warmLampGradient)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    modifier = Modifier.pointerInput(onBack) {
                        var dragTotal = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragTotal = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragTotal += dragAmount
                                if (dragTotal > 110f) {
                                    dragTotal = 0f
                                    onBack()
                                }
                            }
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(30.dp))
                        }
                    },
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(strings.displayArtist(track.artist), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    actions = {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", modifier = Modifier.size(21.dp))
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = null)
                            }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(strings.effectsTitle) },
                                    leadingIcon = { Icon(Icons.Rounded.Tune, null) },
                                    onClick = { showMoreMenu = false; onOpenEffects() }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.editTagTitle) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                    onClick = { showMoreMenu = false; onEditTrackMetadata() }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.changeTrackPhoto) },
                                    leadingIcon = { Icon(Icons.Rounded.Image, null) },
                                    onClick = { showMoreMenu = false; onPickTrackCover() }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.addToPlaylist) },
                                    leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null) },
                                    onClick = { showMoreMenu = false; showPlaylistPicker = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.importMarkersJson) },
                                    leadingIcon = { Icon(Icons.Rounded.FileUpload, null) },
                                    onClick = { showMoreMenu = false; onImportMarkersJson() }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.exportMarkersJson) },
                                    leadingIcon = { Icon(Icons.Rounded.FileDownload, null) },
                                    onClick = { showMoreMenu = false; onExportMarkersJson() }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.copyPinsTextMenu) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = { showMoreMenu = false; onCopyMarkersText() }
                                )
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Stage (Cover / Pin Description <-> Auto-Scrolling Lyrics)
                Box(
                    modifier = Modifier.fillMaxWidth().height(216.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isLyricsMode,
                        transitionSpec = {
                            (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 14 }) togetherWith fadeOut(tween(150))
                        },
                        label = "hero_stage"
                    ) { lyricsActive ->
                        if (lyricsActive) {
                            InlineLyricsStage(
                                lines = transcriptLines,
                                romanizeLyrics = romanizeLyrics,
                                romanizedLyricsMap = romanizedLyricsMap,
                                positionMsFlow = positionMsFlow,
                                isFetchingLyrics = isFetchingLyrics,
                                tapToSyncMode = tapToSyncMode,
                                onToggleTapToSync = { tapToSyncMode = !tapToSyncMode },
                                onToggleRomanize = onToggleRomanizeLyrics,
                                onSeek = onSeek,
                                onSyncLine = onSyncTranscriptLine,
                                onAutoFetchOnline = onFetchOnlineLyrics,
                                onOpenOnlineSearch = {
                                    val initialQ = LrcLibClient.buildCleanQuery(track).combinedQuery
                                    showOnlineLyricsSheet = true
                                    onSearchOnlineLyrics(initialQ)
                                },
                                onShiftOffset = onShiftLyricsOffset,
                                onOpenEdit = { showEditTranscriptDialog = true },
                                onImportFile = onImportTranscriptFile,
                                onExportLrc = onExportTranscriptLrc
                            )
                        } else {
                            PinDescriptionOrCoverStage(
                                track = track,
                                customCoverPath = customCoverPath,
                                markers = markers,
                                selectedMarker = selectedMarker,
                                positionMsFlow = positionMsFlow,
                                coverScale = coverScale,
                                forceShowCover = forceShowCover,
                                onToggleCover = { forceShowCover = !forceShowCover },
                                onEditPin = { editingMarker = it }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Baris Pill: [ Catatan | Lirik ] + Efek cepat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tombol A-B Loop
                    val abLabel = when {
                        abLoop.isActive -> "A-B"
                        abLoop.startMs != null -> "A: ${formatTimeMs(abLoop.startMs)}"
                        else -> "A-B"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (abLoop.startMs != null) MaterialTheme.colorScheme.primary else ext.glassSurface,
                        modifier = Modifier
                            .border(1.dp, if (abLoop.startMs != null) MaterialTheme.colorScheme.primary else ext.hairlineBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onCycleAbLoop)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Loop,
                                contentDescription = "A-B Loop",
                                modifier = Modifier.size(14.dp),
                                tint = if (abLoop.startMs != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = abLabel,
                                style = NotaraMono.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (abLoop.startMs != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.glassSurface)
                            .border(1.dp, ext.hairlineBorder, RoundedCornerShape(999.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CozySegmentPill(
                            label = strings.notesTab,
                            selected = !isLyricsMode,
                            onClick = { isLyricsMode = false },
                            modifier = Modifier.width(84.dp)
                        )
                        CozySegmentPill(
                            label = strings.lyricsTab,
                            selected = isLyricsMode,
                            onClick = { isLyricsMode = true },
                            modifier = Modifier.width(84.dp)
                        )
                    }

                    val fxActive = effectsState.volumePercent > 100 || effectsState.eqEnabled || effectsState.speed != 1.0f || effectsState.bassBoostStrength > 0
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (fxActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else ext.glassSurface,
                        modifier = Modifier
                            .border(1.dp, if (fxActive) ext.accentBorder else ext.hairlineBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenEffects)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            val badge = when {
                                effectsState.volumePercent > 100 && effectsState.eqEnabled -> "${effectsState.volumePercent}%·EQ"
                                effectsState.volumePercent > 100 -> "${effectsState.volumePercent}%"
                                effectsState.eqEnabled -> "EQ"
                                effectsState.speed != 1.0f -> "%.1fx".format(effectsState.speed)
                                else -> strings.effectsBtn
                            }
                            Text(badge, style = NotaraMono.labelSmall, color = if (fxActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Waveform Real PCM + A-B Loop Highlight + Pin Comment Pill
                PlayerWaveformSection(
                    amplitudes = waveformBars,
                    positionMsFlow = positionMsFlow,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    markers = markers,
                    selectedMarker = selectedMarker,
                    abLoop = abLoop,
                    onSeek = { onClearSelectedMarker(); onSeek(it) },
                    onMarkerTap = { marker ->
                        forceShowCover = false
                        isLyricsMode = false
                        onMarkerTap(marker)
                    }
                )

                Spacer(Modifier.height(6.dp))

                // Kontrol Pemutar Pro: Shuffle | Prev | Play/Pause Squircle | Next | RepeatOne
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = onSkipPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = null, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(playButtonRadius))
                            .background(ext.primaryButtonBrush)
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(onClick = onSkipNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(30.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = onCycleRepeatMode, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = if (repeatMode == NotaraRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat",
                                tint = if (repeatMode != NotaraRepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (repeatMode != NotaraRepeatMode.OFF) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }

                // Baris Cepat: -10s | +10s | Jumlah Pin | + Pin
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.clickable { onSeekDelta(-10_000L) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Replay10, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("-10s", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.clickable { onSeekDelta(10_000L) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Forward10, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("+10s", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.pinsCount(markers.size), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.clickable { showAddMarkerDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(strings.pinBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Daftar Judul Pin di Bawah
                if (markers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                                .clickable { showAddMarkerDialog = true }
                        ) {
                            Text(
                                text = strings.noPinsHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(markers, key = { it.id }) { marker ->
                            val isSelected = selectedMarker?.id == marker.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                                    .clickable {
                                        forceShowCover = false
                                        isLyricsMode = false
                                        onMarkerTap(marker)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(marker.colorHex)))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = formatTimeMs(marker.timestampMs),
                                    style = NotaraMono.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(50.dp)
                                )
                                Text(
                                    text = marker.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { editingMarker = marker }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteMarker(marker) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Queue (Up Next) Sheet — langsung scroll ke posisi lagu yang sedang diputar!
    if (showQueueSheet) {
        val queueListState = rememberLazyListState()
        val activeQueueIndex = remember(queue, track.trackHash) {
            queue.indexOfFirst { it.trackHash == track.trackHash }
        }
        LaunchedEffect(showQueueSheet, activeQueueIndex) {
            if (activeQueueIndex > 0) {
                queueListState.scrollToItem((activeQueueIndex - 1).coerceAtLeast(0))
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(strings.upNextEyebrow(queue.size), style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(2.dp))
                        Text(strings.queueTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    }
                    if (queue.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier
                                .border(1.dp, ext.accentBorder, RoundedCornerShape(999.dp))
                                .clickable { showSaveQueueDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Rounded.PlaylistAdd, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(strings.saveQueueAsPlaylistBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    state = queueListState,
                    modifier = Modifier.fillMaxWidth().height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    itemsIndexed(queue, key = { idx, item -> "${idx}_${item.trackHash}" }) { idx, item ->
                        val isCur = item.trackHash == track.trackHash
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCur) ext.glassSurface else Color.Transparent)
                                .then(if (isCur) Modifier.border(1.dp, ext.accentBorder, RoundedCornerShape(14.dp)) else Modifier)
                                .clickable {
                                    onJumpQueueIndex(idx)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "%02d".format(idx + 1),
                                style = NotaraMono.labelSmall,
                                color = if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.width(22.dp)
                            )
                            CozyArtwork(
                                customCoverPath = customCovers[item.trackHash],
                                albumArtUri = item.albumArtUri,
                                seedKey = item.trackHash,
                                sizeDp = 40,
                                cornerDp = 10
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(strings.displayArtist(item.artist), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < queue.lastIndex) {
                                IconButton(onClick = { onMoveQueueItem(idx, idx + 1) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (queue.size > 1 && !isCur) {
                                IconButton(onClick = { onRemoveQueueItem(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveQueueDialog) {
        var queuePlName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveQueueDialog = false },
            title = { Text(strings.saveQueueDialogTitle) },
            text = {
                OutlinedTextField(
                    value = queuePlName,
                    onValueChange = { queuePlName = it },
                    label = { Text(strings.playlistNameLabel) },
                    placeholder = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = queuePlName.trim().ifBlank { "Queue Playlist" }
                    onSaveQueueAsPlaylist(clean)
                    showSaveQueueDialog = false
                }) { Text(strings.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveQueueDialog = false }) { Text(strings.cancelBtn) }
            }
        )
    }

    if (showAddMarkerDialog) {
        MarkerEditorDialog(
            dialogTitle = strings.addPinDialogTitle,
            initialTimestampMs = positionMsFlow.value,
            initialTitle = "",
            initialDescription = "",
            initialColorHex = pinColors.first(),
            durationMs = durationMs,
            onDismiss = { showAddMarkerDialog = false },
            onSave = { ts, title, desc, color -> onAddMarker(ts, title, desc, color); showAddMarkerDialog = false }
        )
    }

    val toEdit = editingMarker
    if (toEdit != null) {
        MarkerEditorDialog(
            dialogTitle = strings.editPinDialogTitle,
            initialTimestampMs = toEdit.timestampMs,
            initialTitle = toEdit.title,
            initialDescription = toEdit.description,
            initialColorHex = toEdit.colorHex,
            durationMs = durationMs,
            onDismiss = { editingMarker = null },
            onSave = { ts, title, desc, color -> onUpdateMarker(toEdit, title, desc, ts, color); editingMarker = null }
        )
    }

    if (showEditTranscriptDialog) {
        var rawText by remember(transcriptLines) {
            mutableStateOf(
                transcriptLines.joinToString("\n") { line ->
                    val ms = line.startMs
                    if (ms != null) "[%02d:%02d.%02d]%s".format(ms / 60_000L, (ms % 60_000L) / 1_000L, (ms % 1_000L) / 10L, line.text)
                    else line.text
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showEditTranscriptDialog = false },
            title = { Text(strings.editLyricsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.editLyricsHint, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = rawText, onValueChange = { rawText = it }, minLines = 6, maxLines = 12, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onSaveTranscriptRaw(rawText); showEditTranscriptDialog = false }) { Text(strings.saveBtn) } },
            dismissButton = { TextButton(onClick = { showEditTranscriptDialog = false }) { Text(strings.cancelBtn) } }
        )
    }

    if (showOnlineLyricsSheet) {
        OnlineLyricsSearchSheet(
            initialQuery = remember(track.trackHash) { LrcLibClient.buildCleanQuery(track).combinedQuery },
            results = lyricsSearchResults,
            isSearching = isSearchingLyrics,
            errorMessage = lyricsSearchError,
            onSearch = onSearchOnlineLyrics,
            onSelectCandidate = { candidate ->
                onApplyOnlineLyrics(candidate)
                showOnlineLyricsSheet = false
                onClearLyricsSearch()
            },
            onDismiss = {
                showOnlineLyricsSheet = false
                onClearLyricsSearch()
            }
        )
    }

    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            title = { Text(strings.addToPlaylist) },
            text = {
                if (playlists.isEmpty()) Text(strings.noPlaylistYet)
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    playlists.forEach { pl ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable { onAddTrackToPlaylist(pl); showPlaylistPicker = false }
                        ) { Text(pl.name, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPlaylistPicker = false }) { Text(strings.closeBtn) } }
        )
    }
}

private fun findActiveMarkerAt(markers: List<TrackMarkerEntity>, positionMs: Long): TrackMarkerEntity? {
    if (markers.isEmpty()) return null
    var lo = 0
    var hi = markers.lastIndex
    var bestIdx = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (markers[mid].timestampMs <= positionMs) {
            bestIdx = mid
            lo = mid + 1
        } else {
            hi = mid - 1
        }
    }
    return if (bestIdx >= 0) markers[bestIdx] else null
}

@Composable
private fun PlayerWaveformSection(
    amplitudes: List<Float>,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    markers: List<TrackMarkerEntity>,
    selectedMarker: TrackMarkerEntity?,
    abLoop: AbLoopState,
    onSeek: (Long) -> Unit,
    onMarkerTap: (TrackMarkerEntity) -> Unit
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val activePin = remember(selectedMarker, markers, positionMs) {
        selectedMarker ?: findActiveMarkerAt(markers, positionMs)
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (activePin != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                modifier = Modifier.padding(bottom = 3.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(activePin.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        WaveformSeekBar(
            amplitudes = amplitudes,
            positionMs = positionMs,
            durationMs = durationMs,
            markers = markers,
            selectedMarkerId = activePin?.id,
            isPlaying = isPlaying,
            abLoop = abLoop,
            onSeek = onSeek,
            onMarkerTap = onMarkerTap
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTimeMs(positionMs), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(formatTimeMs(durationMs), style = NotaraMono.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PinDescriptionOrCoverStage(
    track: LocalTrack,
    customCoverPath: String?,
    markers: List<TrackMarkerEntity>,
    selectedMarker: TrackMarkerEntity?,
    positionMsFlow: StateFlow<Long>,
    coverScale: Float,
    forceShowCover: Boolean,
    onToggleCover: () -> Unit,
    onEditPin: (TrackMarkerEntity) -> Unit
) {
    val strings = LocalNotaraStrings.current
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val resolvedPin = remember(selectedMarker, markers, positionMs) {
        selectedMarker ?: findActiveMarkerAt(markers, positionMs)
    }
    val displayPin = if (forceShowCover) null else resolvedPin

    if (displayPin != null) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.fillMaxSize().border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CozyArtwork(
                        customCoverPath = customCoverPath,
                        albumArtUri = track.albumArtUri,
                        seedKey = track.trackHash,
                        sizeDp = 40,
                        cornerDp = 10,
                        modifier = Modifier.clickable(onClick = onToggleCover)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(parseHexColor(displayPin.colorHex)))
                            Spacer(Modifier.width(6.dp))
                            Text(formatTimeMs(displayPin.timestampMs), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(displayPin.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onEditPin(displayPin) }) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                    val descText = displayPin.description.ifBlank { strings.noPinDescHint }
                    Text(
                        text = descText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (displayPin.description.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .scale(coverScale)
                    .size(194.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f), RoundedCornerShape(28.dp))
                    .padding(6.dp)
                    .clickable { if (resolvedPin != null && forceShowCover) onToggleCover() },
                contentAlignment = Alignment.Center
            ) {
                CozyArtwork(
                    customCoverPath = customCoverPath,
                    albumArtUri = track.albumArtUri,
                    seedKey = track.trackHash,
                    sizeDp = 182,
                    cornerDp = 22
                )
            }
            if (resolvedPin != null && forceShowCover) {
                Spacer(Modifier.height(4.dp))
                Text(strings.tapCoverReturnNotes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun InlineLyricsStage(
    lines: List<TrackTranscriptEntity>,
    romanizeLyrics: Boolean,
    romanizedLyricsMap: Map<Long, String>,
    positionMsFlow: StateFlow<Long>,
    isFetchingLyrics: Boolean,
    tapToSyncMode: Boolean,
    onToggleTapToSync: () -> Unit,
    onToggleRomanize: () -> Unit,
    onSeek: (Long) -> Unit,
    onSyncLine: (TrackTranscriptEntity) -> Unit,
    onAutoFetchOnline: () -> Unit,
    onOpenOnlineSearch: () -> Unit,
    onShiftOffset: (Long) -> Unit,
    onOpenEdit: () -> Unit,
    onImportFile: () -> Unit,
    onExportLrc: () -> Unit
) {
    val strings = LocalNotaraStrings.current
    val ext = LocalNotaraColors.current
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val hasSyncedLines = remember(lines) { lines.any { it.startMs != null } }
    val activeIndex = remember(positionMs, lines) { lines.indexOfLast { it.startMs != null && it.startMs <= positionMs } }

    LaunchedEffect(activeIndex, tapToSyncMode) {
        if (!tapToSyncMode && activeIndex >= 0 && activeIndex < lines.size) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ext.glassSurface,
        modifier = Modifier
            .fillMaxSize()
            .border(
                1.dp,
                Brush.verticalGradient(listOf(ext.accentBorder, ext.hairlineBorder)),
                RoundedCornerShape(24.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header bar ala studio LRCLIB (horizontal scroll aman di semua ukuran layar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isFetchingLyrics) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("LRCLIB...", style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text(
                            text = if (hasSyncedLines) "SYNCED · LRCLIB" else "LYRICS",
                            style = NotaraMono.eyebrow,
                            color = if (hasSyncedLines) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (hasSyncedLines && !tapToSyncMode) {
                        Text(
                            text = "-0.5s",
                            style = NotaraMono.eyebrow,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.glassInset)
                                .border(1.dp, ext.hairlineBorder, RoundedCornerShape(999.dp))
                                .clickable { onShiftOffset(-500L) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                        Text(
                            text = "+0.5s",
                            style = NotaraMono.eyebrow,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.glassInset)
                                .border(1.dp, ext.hairlineBorder, RoundedCornerShape(999.dp))
                                .clickable { onShiftOffset(500L) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (tapToSyncMode && lines.isNotEmpty()) {
                        val nextLine = lines.firstOrNull { it.startMs == null } ?: lines.last()
                        Text(
                            text = strings.stampTimeBtn,
                            style = NotaraMono.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ext.primaryButtonBrush)
                                .clickable { onSyncLine(nextLine) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    // Tombol cepat Romaji/Alfabet (ABC) <-> Aksara Asli
                    Text(
                        text = if (romanizeLyrics) "ABC" else strings.originalScriptChip,
                        style = NotaraMono.eyebrow,
                        color = if (romanizeLyrics) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (romanizeLyrics) MaterialTheme.colorScheme.primary else ext.glassInset)
                            .border(1.dp, if (romanizeLyrics) MaterialTheme.colorScheme.primary else ext.hairlineBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleRomanize)
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier
                            .border(1.dp, ext.accentBorder, RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenOnlineSearch)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            Text(strings.searchBtnShort, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = onOpenEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onToggleTapToSync, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.Sync,
                            null,
                            tint = if (tapToSyncMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onImportFile, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (lines.isNotEmpty()) {
                        IconButton(onClick = onExportLrc, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (isFetchingLyrics && lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.4.dp, color = MaterialTheme.colorScheme.primary)
                        Text(strings.fetchingLyricsText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (lines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.noLyricsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ext.primaryButtonBrush)
                                    .clickable(onClick = onAutoFetchOnline)
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                                    Text(strings.autoLrcLibBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = ext.glassInset,
                                modifier = Modifier
                                    .border(1.dp, ext.hairlineBorder, RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenOnlineSearch)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(strings.manualSearchBtn, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(lines, key = { _, item -> item.id }) { idx, line ->
                        val isActive = idx == activeIndex
                        val romanized = if (romanizeLyrics) romanizedLyricsMap[line.id] else null
                        val mainText = romanized ?: line.text
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent)
                                .clickable {
                                    if (tapToSyncMode) onSyncLine(line)
                                    else if (line.startMs != null) onSeek(line.startMs)
                                }
                                .padding(vertical = 5.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = mainText,
                                style = if (isActive) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Normal,
                                color = if (isActive) ext.accentBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                            if (romanized != null && romanized != line.text) {
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineLyricsSearchSheet(
    initialQuery: String,
    results: List<LrcLibCandidate>,
    isSearching: Boolean,
    errorMessage: String?,
    onSearch: (String) -> Unit,
    onSelectCandidate: (LrcLibCandidate) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalNotaraColors.current
    val strings = LocalNotaraStrings.current
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(strings.searchLyricsSheetEyebrow, style = NotaraMono.eyebrow, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(2.dp))
                Text(strings.searchLyricsSheetTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = strings.searchLyricsSheetSub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchLyricsPlaceholder) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ext.primaryButtonBrush)
                        .clickable { onSearch(query) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = strings.searchBtnShort, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                when {
                    isSearching -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    errorMessage != null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(errorMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                    results.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(strings.searchLyricsEmptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(results, key = { "${it.id}_${it.trackName}_${it.durationSec}" }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ext.glassSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (item.hasSyncedLyrics) ext.accentBorder else ext.hairlineBorder,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onSelectCandidate(item) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.trackName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(item.artistName)
                                                    if (item.albumName.isNotBlank()) append(" · ${item.albumName}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (item.isRomajiOrLatin) ext.emeraldStatus.copy(alpha = 0.16f) else ext.glassInset
                                                ) {
                                                    Text(
                                                        text = if (item.isRomajiOrLatin) strings.badgeRomaji else strings.badgeAutoAbc,
                                                        style = NotaraMono.eyebrow,
                                                        color = if (item.isRomajiOrLatin) ext.emeraldStatus else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (item.hasSyncedLyrics) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else ext.glassInset
                                                ) {
                                                    Text(
                                                        text = if (item.hasSyncedLyrics) strings.badgeSynced else strings.badgePlain,
                                                        style = NotaraMono.eyebrow,
                                                        color = if (item.hasSyncedLyrics) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            if (item.durationSec > 0) {
                                                Text(
                                                    text = formatTimeMs(item.durationSec * 1000L),
                                                    style = NotaraMono.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkerEditorDialog(
    dialogTitle: String,
    initialTimestampMs: Long,
    initialTitle: String,
    initialDescription: String,
    initialColorHex: String,
    durationMs: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String) -> Unit
) {
    val strings = LocalNotaraStrings.current
    var timestampMs by remember { mutableLongStateOf(initialTimestampMs) }
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDescription) }
    var colorHex by remember { mutableStateOf(initialColorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { timestampMs = (timestampMs - 1000L).coerceAtLeast(0L) }) { Text("-1s") }
                    Text(formatTimeMs(timestampMs), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { timestampMs = (timestampMs + 1000L).coerceAtMost(durationMs) }) { Text("+1s") }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.pinTitleLabel) }, placeholder = { Text(strings.pinTitleHint) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(strings.pinDescLabel) }, placeholder = { Text(strings.pinDescHint) }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pinColors.forEach { hex ->
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .then(if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(timestampMs, title, description, colorHex) }) { Text(strings.saveBtn) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelBtn) } }
    )
}
