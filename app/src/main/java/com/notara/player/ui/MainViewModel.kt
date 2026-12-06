package com.notara.player.ui

import android.app.Application
import android.content.ComponentName
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.notara.player.NotaraApp
import com.notara.player.data.BackupExporter
import com.notara.player.data.Id3TagWriter
import com.notara.player.data.LibraryFilterConfig
import com.notara.player.data.LibraryFilterPreferences
import com.notara.player.data.LibrarySyncResult
import com.notara.player.data.LrcLibCandidate
import com.notara.player.data.LrcLibClient
import com.notara.player.data.LyricsRomanizer
import com.notara.player.data.PlaybackPreferences
import com.notara.player.data.TagWriteResult
import com.notara.player.data.TrackSortMode
import com.notara.player.data.TranscriptParser
import com.notara.player.data.db.PlaylistEntity
import com.notara.player.data.db.TrackMarkerEntity
import com.notara.player.data.db.TrackTranscriptEntity
import com.notara.player.data.model.AudioEffectsState
import com.notara.player.data.model.EqPreset
import com.notara.player.data.model.LocalTrack
import com.notara.player.data.model.ReverbOption
import com.notara.player.playback.NotaraPlaybackService
import com.notara.player.ui.i18n.AppLanguage
import com.notara.player.ui.i18n.LanguagePreferences
import com.notara.player.ui.i18n.NotaraStrings
import com.notara.player.ui.i18n.stringsFor
import com.notara.player.ui.theme.AppThemePreset
import com.notara.player.ui.theme.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class DuplicatePlaylistAlert(
    val trackTitle: String,
    val playlistName: String
)

enum class NotaraRepeatMode { OFF, ALL, ONE }

data class AbLoopState(
    val startMs: Long? = null,
    val endMs: Long? = null
) {
    val isActive: Boolean get() = startMs != null && endMs != null && endMs > startMs
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NotaraApp
    private val repository = app.repository
    private val waveformExtractor = app.waveformExtractor
    private val coverStorage = app.coverStorage

    private var controller: MediaController? = null
    private var hasInitializedLibrary = false
    private val isSyncInProgress = AtomicBoolean(false)
    private var lastAutoSyncCheckMs = 0L
    private var observerDebounceJob: Job? = null
    private var mediaStoreObserver: ContentObserver? = null
    private var sleepTimerJob: Job? = null
    private var autoLyricsJob: Job? = null
    private var lyricsSearchJob: Job? = null
    private var lastSavedPosTickMs = 0L
    private val attemptedAutoLyricsHashes = mutableSetOf<String>()

    private val savedPlayback = PlaybackPreferences.loadPlaybackState(application)
    private var pendingResumeTrackHash: String? = savedPlayback.lastTrackHash
    private var pendingResumePositionMs: Long = savedPlayback.lastPositionMs

    private val _themePreset = MutableStateFlow(ThemePreferences.loadTheme(application))
    val themePreset: StateFlow<AppThemePreset> = _themePreset.asStateFlow()

    private val _language = MutableStateFlow(LanguagePreferences.load(application))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val currentStrings: NotaraStrings get() = stringsFor(_language.value)

    private val _filterConfig = MutableStateFlow(LibraryFilterPreferences.load(application))
    val filterConfig: StateFlow<LibraryFilterConfig> = _filterConfig.asStateFlow()

    private val _rawTracks = MutableStateFlow<List<LocalTrack>>(emptyList())
    val rawTracks: StateFlow<List<LocalTrack>> = _rawTracks.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isBackgroundSyncing = MutableStateFlow(false)
    val isBackgroundSyncing: StateFlow<Boolean> = _isBackgroundSyncing.asStateFlow()

    private val _selectedFolder = MutableStateFlow("ALL_FOLDER")
    val selectedFolder: StateFlow<String> = _selectedFolder.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val favoriteHashes: StateFlow<Set<String>> = repository.observeFavoriteHashes()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val customCovers: StateFlow<Map<String, String>> = repository.observeAllCustomCovers()
        .map { list -> list.associate { it.trackHash to it.coverPath } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playlists: StateFlow<List<PlaylistEntity>> = repository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlistTrackMap: StateFlow<Map<Long, List<String>>> = repository.observeAllPlaylistRefs()
        .map { refs -> refs.groupBy({ it.playlistId }, { it.trackHash }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Semua folder yang terdeteksi (untuk layar Hide Folder di Settings)
    val allAvailableFolders: StateFlow<List<String>> = _rawTracks
        .map { list -> list.map { it.folderName }.distinct().sorted() }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Lagu yang terlihat setelah menerapkan Hide Folders & Min Duration
    val visibleTracks: StateFlow<List<LocalTrack>> = combine(_rawTracks, _filterConfig) { raw, cfg ->
        val minMs = cfg.minDurationSec * 1000L
        raw.filter { t ->
            t.durationMs >= minMs && t.folderName !in cfg.hiddenFolders
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleFolders: StateFlow<List<String>> = visibleTracks
        .map { list -> listOf("ALL_FOLDER") + list.map { it.folderName }.distinct().sorted() }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("ALL_FOLDER"))

    // Recently Played tracks untuk Home screen
    val recentlyPlayedTracks: StateFlow<List<LocalTrack>> = combine(
        repository.observeRecentlyPlayed(),
        _rawTracks
    ) { history, all ->
        val byHash = all.associateBy { it.trackHash }
        history.mapNotNull { byHash[it.trackHash] }.distinctBy { it.trackHash }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTracks: StateFlow<List<LocalTrack>> = combine(
        visibleTracks,
        _selectedFolder,
        _searchQuery,
        _favoritesOnly,
        favoriteHashes,
        _filterConfig
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val all = values[0] as List<LocalTrack>
        val folder = values[1] as String
        val query = (values[2] as String).trim().lowercase()
        val favOnly = values[3] as Boolean
        @Suppress("UNCHECKED_CAST")
        val favs = values[4] as Set<String>
        val cfg = values[5] as LibraryFilterConfig

        val filtered = all.filter { track ->
            val matchFolder = folder == "ALL_FOLDER" || track.folderName == folder
            val matchFav = !favOnly || track.trackHash in favs
            val matchQuery = query.isEmpty() ||
                track.title.lowercase().contains(query) ||
                track.artist.lowercase().contains(query) ||
                track.album.lowercase().contains(query)
            matchFolder && matchFav && matchQuery
        }

        when (cfg.sortMode) {
            TrackSortMode.DATE_ADDED -> filtered
            TrackSortMode.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
            TrackSortMode.DURATION_DESC -> filtered.sortedByDescending { it.durationMs }
            TrackSortMode.FAVORITES_FIRST -> filtered.sortedByDescending { it.trackHash in favs }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentQueue = MutableStateFlow<List<LocalTrack>>(emptyList())
    val currentQueue: StateFlow<List<LocalTrack>> = _currentQueue.asStateFlow()

    private val _currentTrack = MutableStateFlow<LocalTrack?>(null)
    val currentTrack: StateFlow<LocalTrack?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(savedPlayback.shuffleEnabled)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(savedPlayback.repeatMode)
    val repeatMode: StateFlow<NotaraRepeatMode> = _repeatMode.asStateFlow()

    private val _abLoop = MutableStateFlow(AbLoopState())
    val abLoop: StateFlow<AbLoopState> = _abLoop.asStateFlow()

    private val _sleepTimerRemainingMs = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingMs: StateFlow<Long?> = _sleepTimerRemainingMs.asStateFlow()

    private val _autoFetchLyrics = MutableStateFlow(PlaybackPreferences.loadAutoFetchLyrics(application))
    val autoFetchLyrics: StateFlow<Boolean> = _autoFetchLyrics.asStateFlow()

    private val _romanizeLyrics = MutableStateFlow(PlaybackPreferences.loadRomanizeLyrics(application))
    val romanizeLyrics: StateFlow<Boolean> = _romanizeLyrics.asStateFlow()

    private val _isFetchingLyrics = MutableStateFlow(false)
    val isFetchingLyrics: StateFlow<Boolean> = _isFetchingLyrics.asStateFlow()

    private val _lyricsSearchResults = MutableStateFlow<List<LrcLibCandidate>>(emptyList())
    val lyricsSearchResults: StateFlow<List<LrcLibCandidate>> = _lyricsSearchResults.asStateFlow()

    private val _isSearchingLyrics = MutableStateFlow(false)
    val isSearchingLyrics: StateFlow<Boolean> = _isSearchingLyrics.asStateFlow()

    private val _lyricsSearchError = MutableStateFlow<String?>(null)
    val lyricsSearchError: StateFlow<String?> = _lyricsSearchError.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(savedPlayback.lastPositionMs)
    val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _waveformBars = MutableStateFlow<List<Float>>(emptyList())
    val waveformBars: StateFlow<List<Float>> = _waveformBars.asStateFlow()

    private val _selectedMarker = MutableStateFlow<TrackMarkerEntity?>(null)
    val selectedMarker: StateFlow<TrackMarkerEntity?> = _selectedMarker.asStateFlow()

    private val _effectsState = MutableStateFlow(PlaybackPreferences.loadAudioEffects(application))
    val effectsState: StateFlow<AudioEffectsState> = _effectsState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _duplicatePlaylistAlert = MutableStateFlow<DuplicatePlaylistAlert?>(null)
    val duplicatePlaylistAlert: StateFlow<DuplicatePlaylistAlert?> = _duplicatePlaylistAlert.asStateFlow()

    val markers: StateFlow<List<TrackMarkerEntity>> = _currentTrack
        .flatMapLatest { track ->
            if (track == null) flowOf(emptyList()) else repository.observeMarkers(track.trackHash)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transcriptLines: StateFlow<List<TrackTranscriptEntity>> = _currentTrack
        .flatMapLatest { track ->
            if (track == null) flowOf(emptyList()) else repository.observeTranscript(track.trackHash)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Konversi lirik Jepang (Kanji/Kana) -> Romaji, Korea -> Latin, Mandarin -> Pinyin di background (0 lag!)
    val romanizedLyricsMap: StateFlow<Map<Long, String>> = combine(transcriptLines, _romanizeLyrics) { lines, enabled ->
        if (!enabled || lines.isEmpty()) return@combine emptyMap()
        val combinedSample = lines.joinToString("\n") { it.text }
        if (!LyricsRomanizer.containsNonLatinScript(combinedSample)) return@combine emptyMap()
        val songScript = LyricsRomanizer.detectScript(combinedSample)
        buildMap(lines.size) {
            for (line in lines) {
                if (LyricsRomanizer.containsNonLatinScript(line.text)) {
                    put(line.id, LyricsRomanizer.romanizeLine(line.text, songScript))
                }
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        connectMediaController()
        startPositionTicker()
        registerMediaStoreObserver()
    }

    private fun registerMediaStoreObserver() {
        runCatching {
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    if (!hasInitializedLibrary) return
                    observerDebounceJob?.cancel()
                    observerDebounceJob = viewModelScope.launch {
                        delay(1500L)
                        syncLibrarySilently(forceCheck = true)
                    }
                }
            }
            app.contentResolver.registerContentObserver(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer
            )
            mediaStoreObserver = observer
        }
    }

    fun selectTheme(preset: AppThemePreset) {
        _themePreset.value = preset
        ThemePreferences.saveTheme(app, preset)
    }

    fun selectLanguage(lang: AppLanguage) {
        _language.value = lang
        LanguagePreferences.save(app, lang)
    }

    private fun updateFilterConfig(transform: (LibraryFilterConfig) -> LibraryFilterConfig) {
        val updated = transform(_filterConfig.value)
        _filterConfig.value = updated
        LibraryFilterPreferences.save(app, updated)
    }

    fun toggleHiddenFolder(folderName: String) = updateFilterConfig { cfg ->
        val next = cfg.hiddenFolders.toMutableSet()
        if (!next.add(folderName)) next.remove(folderName)
        cfg.copy(hiddenFolders = next)
    }

    fun setMinDurationSec(sec: Int) = updateFilterConfig { it.copy(minDurationSec = sec.coerceIn(0, 120)) }

    fun setSortMode(mode: TrackSortMode) = updateFilterConfig { it.copy(sortMode = mode) }

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    fun toggleFavoriteTrack(trackHash: String) {
        val isFav = trackHash in favoriteHashes.value
        viewModelScope.launch { repository.toggleFavorite(trackHash, isFav) }
    }

    private fun connectMediaController() {
        viewModelScope.launch {
            runCatching {
                val token = SessionToken(app, ComponentName(app, NotaraPlaybackService::class.java))
                val mc = MediaController.Builder(app, token).buildAsync().await()
                mc.repeatMode = toPlayerRepeatMode(_repeatMode.value)
                mc.shuffleModeEnabled = _shuffleEnabled.value
                controller = mc
                mc.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _isPlaying.value = isPlaying
                        if (!isPlaying) {
                            PlaybackPreferences.saveLastPosition(app, _currentPositionMs.value)
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val mediaId = mediaItem?.mediaId ?: return
                        val matched = _rawTracks.value.firstOrNull { it.trackHash == mediaId }
                        if (matched != null && matched.trackHash != _currentTrack.value?.trackHash) {
                            _currentTrack.value = matched
                            _durationMs.value = matched.durationMs
                            _selectedMarker.value = null
                            _abLoop.value = AbLoopState()
                            loadWaveformForTrack(matched)
                            maybeAutoFetchLyrics(matched, force = false)
                            PlaybackPreferences.saveLastTrack(app, matched.trackHash, 0L)
                            viewModelScope.launch { repository.recordPlay(matched.trackHash) }
                        }
                    }
                })
                NotaraPlaybackService.updateAudioEffects(_effectsState.value)
            }
        }
    }

    private fun startPositionTicker() {
        viewModelScope.launch {
            while (true) {
                val mc = controller
                if (mc != null && mc.playbackState != Player.STATE_IDLE && mc.isPlaying) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    _currentPositionMs.value = pos
                    val dur = mc.duration
                    if (dur > 0) _durationMs.value = dur

                    // A-B Loop enforcement
                    val loop = _abLoop.value
                    if (loop.isActive && pos >= loop.endMs!!) {
                        mc.seekTo(loop.startMs!!)
                        _currentPositionMs.value = loop.startMs
                    }

                    // Simpan posisi terakhir setiap ~5 detik agar hemat I/O
                    val nowElapsed = SystemClock.elapsedRealtime()
                    if (nowElapsed - lastSavedPosTickMs >= 5000L) {
                        lastSavedPosTickMs = nowElapsed
                        PlaybackPreferences.saveLastPosition(app, pos)
                    }
                }
                delay(180L)
            }
        }
    }

    fun loadLibraryIfNeeded() {
        if (hasInitializedLibrary) return
        hasInitializedLibrary = true
        viewModelScope.launch(Dispatchers.IO) {
            val cached = repository.loadCachedTracks()
            if (cached.isNotEmpty()) {
                _rawTracks.value = cached
                restoreLastPlayedTrackIfIdle(cached)
                // Jalankan pengecekan file baru/terhapus secara diam-diam di background tanpa spinner!
                syncLibrarySilently(forceCheck = false)
            } else {
                _isScanning.value = true
                val scanned = repository.scanAndCacheLocalTracks()
                _rawTracks.value = scanned
                PlaybackPreferences.saveMediaStoreVersion(app, repository.currentMediaStoreVersion())
                restoreLastPlayedTrackIfIdle(scanned)
                _isScanning.value = false
            }
        }
    }

    /**
     * Dipanggil otomatis setiap kali user membuka / kembali ke aplikasi (ON_START).
     * Dibatasi cooldown 4 detik & memakai MediaStore version + lightweight ID/size diff
     * sehingga 0 lag / 0 frame drop saat tidak ada file musik baru.
     */
    fun checkLibraryOnForeground() {
        if (!hasInitializedLibrary) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastAutoSyncCheckMs < 4000L) return
        viewModelScope.launch(Dispatchers.IO) {
            syncLibrarySilently(forceCheck = false)
        }
    }

    private suspend fun syncLibrarySilently(forceCheck: Boolean) {
        if (!isSyncInProgress.compareAndSet(false, true)) return
        lastAutoSyncCheckMs = SystemClock.elapsedRealtime()
        _isBackgroundSyncing.value = true
        try {
            val currentTracks = _rawTracks.value
            val savedVer = PlaybackPreferences.loadMediaStoreVersion(app)
            when (val res = repository.syncLocalTracksIfChanged(currentTracks, savedVer, forceFingerprintCheck = forceCheck)) {
                is LibrarySyncResult.Unchanged -> {
                    if (savedVer != res.mediaStoreVersion) {
                        PlaybackPreferences.saveMediaStoreVersion(app, res.mediaStoreVersion)
                    }
                }
                is LibrarySyncResult.Updated -> {
                    _rawTracks.value = res.tracks
                    PlaybackPreferences.saveMediaStoreVersion(app, res.mediaStoreVersion)
                    restoreLastPlayedTrackIfIdle(res.tracks)
                    when {
                        res.addedCount > 0 && res.removedCount > 0 ->
                            _statusMessage.value = currentStrings.syncAddedAndRemoved(res.addedCount, res.removedCount)
                        res.addedCount > 0 ->
                            _statusMessage.value = currentStrings.syncAdded(res.addedCount)
                        res.removedCount > 0 ->
                            _statusMessage.value = currentStrings.syncRemoved(res.removedCount)
                    }
                }
            }
        } finally {
            _isBackgroundSyncing.value = false
            isSyncInProgress.set(false)
        }
    }

    private fun restoreLastPlayedTrackIfIdle(tracks: List<LocalTrack>) {
        if (_currentTrack.value != null) return
        val hash = pendingResumeTrackHash ?: return
        val matched = tracks.firstOrNull { it.trackHash == hash } ?: return
        _currentTrack.value = matched
        _durationMs.value = matched.durationMs
        _currentPositionMs.value = pendingResumePositionMs.coerceIn(0L, matched.durationMs.coerceAtLeast(1L))
        loadWaveformForTrack(matched)
    }

    fun rescanLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!isSyncInProgress.compareAndSet(false, true)) return@launch
            try {
                if (_rawTracks.value.isEmpty()) _isScanning.value = true
                _isBackgroundSyncing.value = true
                val scanned = repository.scanAndCacheLocalTracks()
                _rawTracks.value = scanned
                PlaybackPreferences.saveMediaStoreVersion(app, repository.currentMediaStoreVersion())
                _statusMessage.value = currentStrings.syncCompletedCount(scanned.size)
            } finally {
                _isScanning.value = false
                _isBackgroundSyncing.value = false
                isSyncInProgress.set(false)
            }
        }
    }

    fun selectFolder(folder: String) {
        _selectedFolder.value = folder
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playTrack(track: LocalTrack, queue: List<LocalTrack> = filteredTracks.value, startPositionMs: Long = 0L) {
        val activeQueue = if (queue.any { it.trackHash == track.trackHash }) queue else listOf(track)
        val startIndex = activeQueue.indexOfFirst { it.trackHash == track.trackHash }.coerceAtLeast(0)
        val safeStartPos = startPositionMs.coerceIn(0L, track.durationMs.coerceAtLeast(1L))

        pendingResumeTrackHash = null
        pendingResumePositionMs = 0L

        _currentQueue.value = activeQueue
        _currentTrack.value = track
        _durationMs.value = track.durationMs
        _currentPositionMs.value = safeStartPos
        _selectedMarker.value = null
        _abLoop.value = AbLoopState()
        loadWaveformForTrack(track)
        maybeAutoFetchLyrics(track, force = false)
        PlaybackPreferences.saveLastTrack(app, track.trackHash, safeStartPos)
        viewModelScope.launch { repository.recordPlay(track.trackHash) }

        val mc = controller ?: return
        val mediaItems = activeQueue.map { toMediaItem(it) }
        mc.volume = 1f
        mc.repeatMode = toPlayerRepeatMode(_repeatMode.value)
        mc.shuffleModeEnabled = _shuffleEnabled.value
        mc.setMediaItems(mediaItems, startIndex, safeStartPos)
        mc.prepare()
        mc.play()
        NotaraPlaybackService.updateAudioEffects(_effectsState.value)
    }

    private fun toMediaItem(item: LocalTrack): MediaItem = MediaItem.Builder()
        .setMediaId(item.trackHash)
        .setUri(item.contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(item.title)
                .setArtist(item.artist)
                .setAlbumTitle(item.album)
                .setArtworkUri(item.albumArtUri)
                .build()
        )
        .build()

    fun playNextInQueue(track: LocalTrack) {
        val mc = controller
        val currentQ = _currentQueue.value
        if (mc == null || mc.mediaItemCount == 0 || currentQ.isEmpty()) {
            playTrack(track, listOf(track))
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceIn(0, currentQ.size)
        val updatedQueue = currentQ.toMutableList().apply { add(insertIndex, track) }
        _currentQueue.value = updatedQueue
        mc.addMediaItem(insertIndex, toMediaItem(track))
        _statusMessage.value = currentStrings.playNextStatus(track.title)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemainingMs.value = null
            controller?.volume = 1f
            _statusMessage.value = currentStrings.sleepTimerDisabledStatus
            return
        }
        val totalMs = minutes * 60_000L
        _sleepTimerRemainingMs.value = totalMs
        _statusMessage.value = currentStrings.sleepTimerSetStatus(minutes)
        sleepTimerJob = viewModelScope.launch {
            val endElapsed = SystemClock.elapsedRealtime() + totalMs
            while (true) {
                val remaining = (endElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _sleepTimerRemainingMs.value = remaining
                if (remaining in 1L..5000L) {
                    val fadeVol = (remaining.toFloat() / 5000f).coerceIn(0.05f, 1f)
                    controller?.volume = fadeVol
                }
                if (remaining <= 0L) {
                    controller?.pause()
                    controller?.volume = 1f
                    _sleepTimerRemainingMs.value = null
                    _statusMessage.value = currentStrings.sleepTimerDoneStatus
                    break
                }
                delay(500L)
            }
        }
    }

    fun cancelSleepTimer() = setSleepTimerMinutes(0)

    fun jumpToQueueIndex(index: Int) {
        val mc = controller ?: return
        val q = _currentQueue.value
        if (index !in q.indices) return
        mc.seekTo(index, 0L)
        mc.play()
    }

    fun toggleShuffle() {
        val next = !_shuffleEnabled.value
        _shuffleEnabled.value = next
        PlaybackPreferences.saveShuffle(app, next)
        controller?.shuffleModeEnabled = next
    }

    private fun toPlayerRepeatMode(mode: NotaraRepeatMode): Int = when (mode) {
        NotaraRepeatMode.OFF -> Player.REPEAT_MODE_OFF
        NotaraRepeatMode.ALL -> Player.REPEAT_MODE_ALL
        NotaraRepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }

    /**
     * Klik 1x = Repeat Playlist (ALL), Klik 2x = Repeat 1 Lagu (ONE), Klik 3x = Repeat Off.
     */
    fun cycleRepeatMode() {
        val next = when (_repeatMode.value) {
            NotaraRepeatMode.OFF -> NotaraRepeatMode.ALL
            NotaraRepeatMode.ALL -> NotaraRepeatMode.ONE
            NotaraRepeatMode.ONE -> NotaraRepeatMode.OFF
        }
        _repeatMode.value = next
        PlaybackPreferences.saveRepeatMode(app, next)
        controller?.repeatMode = toPlayerRepeatMode(next)
        _statusMessage.value = when (next) {
            NotaraRepeatMode.ALL -> currentStrings.repeatPlaylistStatus
            NotaraRepeatMode.ONE -> currentStrings.repeatOneStatus
            NotaraRepeatMode.OFF -> currentStrings.repeatOffStatus
        }
    }

    fun seekByDelta(deltaMs: Long) {
        val target = (_currentPositionMs.value + deltaMs).coerceIn(0L, _durationMs.value.coerceAtLeast(1L))
        seekTo(target)
    }

    fun saveEditedTrackMetadata(track: LocalTrack, newTitle: String, newArtist: String) {
        viewModelScope.launch {
            val cleanTitle = newTitle.trim().ifBlank { track.title }
            val cleanArtist = newArtist.trim().ifBlank { track.artist }
            when (val res = Id3TagWriter.writeTitleAndArtist(app, track.contentUri, cleanTitle, cleanArtist)) {
                is TagWriteResult.Success -> {
                    repository.updateTrackMetadataInCache(track.mediaStoreId, cleanTitle, cleanArtist)
                    _rawTracks.value = _rawTracks.value.map { item ->
                        if (item.mediaStoreId == track.mediaStoreId) {
                            item.copy(title = cleanTitle, artist = cleanArtist)
                        } else item
                    }
                    if (_currentTrack.value?.mediaStoreId == track.mediaStoreId) {
                        _currentTrack.value = _currentTrack.value?.copy(title = cleanTitle, artist = cleanArtist)
                    }
                    _statusMessage.value = if (res.wroteFileTag) {
                        currentStrings.tagSavedToFileStatus
                    } else {
                        currentStrings.tagUpdatedMediaStoreStatus
                    }
                }
                is TagWriteResult.Error -> {
                    _statusMessage.value = res.message
                }
            }
        }
    }

    /**
     * A-B Loop 3-tahap: (1) Set A -> (2) Set B & Aktifkan Loop -> (3) Matikan Loop.
     */
    fun cycleAbLoop() {
        val now = _currentPositionMs.value
        val cur = _abLoop.value
        _abLoop.value = when {
            cur.startMs == null -> AbLoopState(startMs = now, endMs = null)
            cur.endMs == null -> {
                if (now > cur.startMs + 500L) {
                    AbLoopState(startMs = cur.startMs, endMs = now)
                } else {
                    AbLoopState(startMs = now, endMs = null)
                }
            }
            else -> AbLoopState()
        }
    }

    fun clearAbLoop() {
        _abLoop.value = AbLoopState()
    }

    private fun loadWaveformForTrack(track: LocalTrack) {
        viewModelScope.launch {
            val cached = repository.getCachedWaveform(track.trackHash)
            if (cached != null) {
                _waveformBars.value = cached
            } else {
                _waveformBars.value = List(72) { 0.16f }
                val extracted = waveformExtractor.extractBars(track.contentUri, track.trackHash)
                if (_currentTrack.value?.trackHash == track.trackHash) {
                    _waveformBars.value = extracted
                }
                repository.saveCachedWaveform(track.trackHash, extracted)
            }
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            val restored = _currentTrack.value
            if (restored != null) {
                playTrack(restored, visibleTracks.value.ifEmpty { listOf(restored) }, startPositionMs = _currentPositionMs.value)
            }
            return
        }
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun seekTo(positionMs: Long) {
        val dur = _durationMs.value.coerceAtLeast(1L)
        val target = positionMs.coerceIn(0L, dur)
        controller?.seekTo(target)
        _currentPositionMs.value = target
    }

    fun skipNext() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (count <= 0) return
        if (mc.shuffleModeEnabled) {
            mc.seekToNextMediaItem()
        } else {
            val nextIndex = (mc.currentMediaItemIndex + 1) % count
            mc.seekTo(nextIndex, 0L)
        }
        mc.play()
    }

    fun skipPrevious() {
        val mc = controller ?: return
        val count = mc.mediaItemCount
        if (count <= 0) return
        if (mc.currentPosition > 3000L) {
            mc.seekTo(0L)
        } else {
            val prevIndex = if (mc.currentMediaItemIndex <= 0) count - 1 else mc.currentMediaItemIndex - 1
            mc.seekTo(prevIndex, 0L)
            mc.play()
        }
    }

    // --- Markers ---
    fun jumpToMarker(marker: TrackMarkerEntity) {
        _selectedMarker.value = marker
        seekTo(marker.timestampMs)
        val mc = controller
        if (mc != null && !mc.isPlaying) mc.play()
    }

    fun clearSelectedMarker() {
        _selectedMarker.value = null
    }

    fun addMarker(timestampMs: Long, title: String, description: String, colorHex: String) {
        val track = _currentTrack.value ?: return
        viewModelScope.launch {
            repository.addMarker(track.trackHash, timestampMs, title, description, colorHex)
            _statusMessage.value = "Pin @ ${formatTimeMs(timestampMs)}"
        }
    }

    fun updateMarker(marker: TrackMarkerEntity, newTitle: String, newDescription: String, newTimestampMs: Long, newColorHex: String) {
        viewModelScope.launch {
            val updated = marker.copy(
                title = newTitle.trim().ifBlank { "Pin" },
                description = newDescription.trim(),
                timestampMs = newTimestampMs,
                colorHex = newColorHex
            )
            repository.updateMarker(updated)
            if (_selectedMarker.value?.id == marker.id) _selectedMarker.value = updated
        }
    }

    fun deleteMarker(marker: TrackMarkerEntity) {
        viewModelScope.launch {
            repository.deleteMarker(marker)
            if (_selectedMarker.value?.id == marker.id) _selectedMarker.value = null
        }
    }

    // --- Playlists ---
    fun createPlaylist(name: String, coverUri: Uri?) {
        viewModelScope.launch {
            val savedPath = coverUri?.let { coverStorage.saveCustomCover(it, "pl") }
            repository.createPlaylist(name, savedPath)
        }
    }

    fun updatePlaylist(playlist: PlaylistEntity, newName: String, newCoverUri: Uri?) {
        viewModelScope.launch {
            val savedPath = if (newCoverUri != null) coverStorage.saveCustomCover(newCoverUri, "pl_${playlist.id}")
            else playlist.customCoverPath
            repository.updatePlaylist(playlist.copy(name = newName.trim().ifBlank { playlist.name }, customCoverPath = savedPath))
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch { repository.deletePlaylist(playlist.id) }
    }

    fun addTrackToPlaylist(playlist: PlaylistEntity, track: LocalTrack) {
        viewModelScope.launch {
            val added = repository.addTrackToPlaylistIfAbsent(playlist.id, track.trackHash)
            if (added) {
                _statusMessage.value = "+ ${playlist.name}"
            } else {
                _duplicatePlaylistAlert.value = DuplicatePlaylistAlert(track.title, playlist.name)
            }
        }
    }

    fun dismissDuplicateAlert() {
        _duplicatePlaylistAlert.value = null
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackHash: String) {
        viewModelScope.launch { repository.removeTrackFromPlaylist(playlistId, trackHash) }
    }

    // --- Custom Covers ---
    fun updateTrackCustomCover(trackHash: String, sourceUri: Uri) {
        viewModelScope.launch {
            val savedPath = coverStorage.saveCustomCover(sourceUri, "trk_$trackHash")
            if (savedPath != null) repository.setTrackCustomCover(trackHash, savedPath)
        }
    }

    fun resetTrackCustomCover(trackHash: String) {
        viewModelScope.launch { repository.clearTrackCustomCover(trackHash) }
    }

    // --- Transcripts, LRCLIB Auto-Lyrics & Full Backup ---
    fun setAutoFetchLyrics(enabled: Boolean) {
        _autoFetchLyrics.value = enabled
        PlaybackPreferences.saveAutoFetchLyrics(app, enabled)
        if (enabled) {
            _currentTrack.value?.let { maybeAutoFetchLyrics(it, force = false) }
        }
    }

    fun setRomanizeLyrics(enabled: Boolean) {
        _romanizeLyrics.value = enabled
        PlaybackPreferences.saveRomanizeLyrics(app, enabled)
    }

    fun toggleRomanizeLyrics() {
        val next = !_romanizeLyrics.value
        setRomanizeLyrics(next)
        _statusMessage.value = if (next) currentStrings.romajiEnabledStatus else currentStrings.originalScriptStatus
    }

    private fun maybeAutoFetchLyrics(track: LocalTrack, force: Boolean) {
        if (!force && !_autoFetchLyrics.value) return
        if (!force && track.trackHash in attemptedAutoLyricsHashes) return
        autoLyricsJob?.cancel()
        autoLyricsJob = viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getTranscriptOnce(track.trackHash)
            if (existing.isNotEmpty() && !force) return@launch
            attemptedAutoLyricsHashes.add(track.trackHash)
            _isFetchingLyrics.value = true
            try {
                val candidate = LrcLibClient.fetchBestLyricsForTrack(track, preferRomaji = _romanizeLyrics.value)
                val lyricsText = candidate?.bestLyricsText
                if (lyricsText != null) {
                    repository.saveTranscriptFromRaw(track.trackHash, lyricsText)
                    if (_currentTrack.value?.trackHash == track.trackHash) {
                        _statusMessage.value = when {
                            candidate.hasSyncedLyrics && candidate.isRomajiOrLatin -> currentStrings.lyricsFoundRomajiSynced
                            candidate.hasSyncedLyrics -> currentStrings.lyricsFoundSyncedAutoRomaji
                            else -> currentStrings.lyricsFoundPlain
                        }
                    }
                } else if (force) {
                    _statusMessage.value = currentStrings.lyricsAutoNotFound
                }
            } finally {
                _isFetchingLyrics.value = false
            }
        }
    }

    fun fetchOnlineLyricsNow() {
        val track = _currentTrack.value ?: return
        maybeAutoFetchLyrics(track, force = true)
    }

    fun searchOnlineLyrics(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        lyricsSearchJob?.cancel()
        lyricsSearchJob = viewModelScope.launch(Dispatchers.IO) {
            _isSearchingLyrics.value = true
            _lyricsSearchError.value = null
            try {
                val results = LrcLibClient.searchLyrics(clean, preferRomaji = _romanizeLyrics.value)
                _lyricsSearchResults.value = results
                if (results.isEmpty()) {
                    _lyricsSearchError.value = currentStrings.lyricsSearchNotFound(clean)
                }
            } catch (_: Exception) {
                _lyricsSearchError.value = currentStrings.lyricsSearchNetworkError
            } finally {
                _isSearchingLyrics.value = false
            }
        }
    }

    fun applyOnlineLyricsCandidate(candidate: LrcLibCandidate) {
        val track = _currentTrack.value ?: return
        val text = candidate.bestLyricsText ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveTranscriptFromRaw(track.trackHash, text)
            _statusMessage.value = if (candidate.hasSyncedLyrics) {
                currentStrings.lyricsSavedSyncedOffline
            } else {
                currentStrings.lyricsSavedOffline
            }
        }
    }

    fun clearLyricsSearch() {
        lyricsSearchJob?.cancel()
        _lyricsSearchResults.value = emptyList()
        _lyricsSearchError.value = null
        _isSearchingLyrics.value = false
    }

    fun shiftLyricsOffset(deltaMs: Long) {
        val track = _currentTrack.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val shifted = repository.shiftTranscriptTimestamps(track.trackHash, deltaMs)
            if (shifted) {
                val secLabel = if (deltaMs > 0) "+%.1fs".format(deltaMs / 1000f) else "%.1fs".format(deltaMs / 1000f)
                _statusMessage.value = currentStrings.lyricsOffsetShifted(secLabel)
            }
        }
    }

    fun saveTranscriptText(rawText: String) {
        val track = _currentTrack.value ?: return
        viewModelScope.launch { repository.saveTranscriptFromRaw(track.trackHash, rawText) }
    }

    fun syncTranscriptLineToCurrentTime(line: TrackTranscriptEntity) {
        val nowMs = _currentPositionMs.value
        viewModelScope.launch { repository.syncTranscriptLine(line.id, nowMs) }
    }

    suspend fun buildMarkersExportJson(): String? {
        val track = _currentTrack.value ?: return null
        return BackupExporter.exportMarkersToJson(track.title, track.trackHash, repository.getMarkersOnce(track.trackHash))
    }

    fun importMarkersJson(json: String) {
        val track = _currentTrack.value ?: return
        viewModelScope.launch {
            runCatching {
                val parsed = BackupExporter.importMarkersFromJson(json, track.trackHash)
                repository.importMarkers(parsed)
                _statusMessage.value = "+${parsed.size} pins"
            }
        }
    }

    suspend fun buildTranscriptExportLrc(): String? {
        val track = _currentTrack.value ?: return null
        return TranscriptParser.exportToLrc(repository.getTranscriptOnce(track.trackHash))
    }

    suspend fun buildFullBackupJson(): String {
        return repository.buildFullBackupJson(_filterConfig.value)
    }

    fun restoreFullBackupJson(json: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = BackupExporter.parseFullBackup(json)
            if (parsed != null) {
                repository.restoreFullBackup(parsed)
                updateFilterConfig {
                    it.copy(
                        hiddenFolders = parsed.hiddenFolders.toSet(),
                        minDurationSec = parsed.minDurationSec
                    )
                }
                _statusMessage.value = currentStrings.backupRestoredStatus
            } else {
                _statusMessage.value = currentStrings.backupInvalidStatus
            }
        }
    }

    // --- Audio Effects ---
    private fun updateEffects(transform: (AudioEffectsState) -> AudioEffectsState) {
        val updated = transform(_effectsState.value)
        _effectsState.value = updated
        PlaybackPreferences.saveAudioEffects(app, updated)
        NotaraPlaybackService.updateAudioEffects(updated)
    }

    fun setVolumePercent(percent: Int) = updateEffects { it.copy(volumePercent = percent.coerceIn(0, 200)) }
    fun setLimiterEnabled(enabled: Boolean) = updateEffects { it.copy(limiterEnabled = enabled) }
    fun setSpeed(speed: Float) = updateEffects { it.copy(speed = speed.coerceIn(0.5f, 2.0f)) }
    fun setPitch(pitch: Float) = updateEffects { it.copy(pitch = pitch.coerceIn(0.5f, 2.0f)) }
    fun setSkipSilence(enabled: Boolean) = updateEffects { it.copy(skipSilence = enabled) }
    fun setEqEnabled(enabled: Boolean) = updateEffects { it.copy(eqEnabled = enabled) }
    fun selectEqPreset(preset: EqPreset) = updateEffects { it.copy(eqEnabled = true, eqPreset = preset, eqBandLevelsDb = preset.bandsDb) }

    fun setEqBand(index: Int, db: Int) = updateEffects { state ->
        val mutable = state.eqBandLevelsDb.toMutableList()
        if (index in mutable.indices) mutable[index] = db.coerceIn(-10, 10)
        state.copy(eqEnabled = true, eqPreset = EqPreset.CUSTOM, eqBandLevelsDb = mutable)
    }

    fun setBassBoost(strength: Int) = updateEffects { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    fun setReverb(reverb: ReverbOption) = updateEffects { it.copy(reverb = reverb) }
    fun resetAudioEffects() = updateEffects { AudioEffectsState() }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        autoLyricsJob?.cancel()
        lyricsSearchJob?.cancel()
        observerDebounceJob?.cancel()
        mediaStoreObserver?.let { obs ->
            runCatching { app.contentResolver.unregisterContentObserver(obs) }
        }
        mediaStoreObserver = null
        PlaybackPreferences.saveLastPosition(app, _currentPositionMs.value)
        controller?.release()
        controller = null
        super.onCleared()
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
