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
import com.notara.player.data.db.TrackAudioProfileEntity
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

data class PlaylistDuplicateConflict(
    val playlist: PlaylistEntity,
    val newTracks: List<LocalTrack>,
    val duplicateTracks: List<LocalTrack>
)

enum class SmartPlaylistType {
    PINNED, MOST_PLAYED, RECENTLY_ADDED, NEVER_PLAYED
}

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
    private var globalEffectsBaseline: AudioEffectsState = PlaybackPreferences.loadAudioEffects(application)
    private var isApplyingTrackProfile = false
    private var justAutoTransitioned = false
    private val longAudioThresholdMs = 15L * 60L * 1000L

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

    // Smart Playlists 100% Offline (Room Queries)
    val smartPinnedTracks: StateFlow<List<LocalTrack>> = combine(
        repository.observePinnedTrackHashes(),
        visibleTracks
    ) { pinnedHashes, visible ->
        val pinnedSet = pinnedHashes.toSet()
        visible.filter { it.trackHash in pinnedSet }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartMostPlayedTracks: StateFlow<List<LocalTrack>> = combine(
        repository.observeMostPlayed(),
        visibleTracks
    ) { history, visible ->
        val byHash = visible.associateBy { it.trackHash }
        history.mapNotNull { byHash[it.trackHash] }.distinctBy { it.trackHash }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartRecentlyAddedTracks: StateFlow<List<LocalTrack>> = visibleTracks
        .map { it.take(40) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val smartNeverPlayedTracks: StateFlow<List<LocalTrack>> = combine(
        repository.observeAllPlayedHashes(),
        visibleTracks
    ) { playedHashes, visible ->
        val playedSet = playedHashes.toSet()
        visible.filter { it.trackHash !in playedSet }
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

    private val _sleepStopAfterCurrentTrack = MutableStateFlow(false)
    val sleepStopAfterCurrentTrack: StateFlow<Boolean> = _sleepStopAfterCurrentTrack.asStateFlow()

    private val _crossfadeSec = MutableStateFlow(PlaybackPreferences.loadCrossfadeSec(application))
    val crossfadeSec: StateFlow<Int> = _crossfadeSec.asStateFlow()

    private val _autoResumeLongAudio = MutableStateFlow(PlaybackPreferences.loadAutoResumeLongAudio(application))
    val autoResumeLongAudio: StateFlow<Boolean> = _autoResumeLongAudio.asStateFlow()

    private val _perTrackDspEnabled = MutableStateFlow(PlaybackPreferences.loadPerTrackDspEnabled(application))
    val perTrackDspEnabled: StateFlow<Boolean> = _perTrackDspEnabled.asStateFlow()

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

    private val _playlistDuplicateConflict = MutableStateFlow<PlaylistDuplicateConflict?>(null)
    val playlistDuplicateConflict: StateFlow<PlaylistDuplicateConflict?> = _playlistDuplicateConflict.asStateFlow()

    val currentTrackHasCustomProfile: StateFlow<Boolean> = _currentTrack
        .flatMapLatest { track ->
            if (track == null) flowOf(false)
            else repository.observeTrackAudioProfile(track.trackHash).map { it != null }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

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
                            persistLongAudioResumeIfNeeded(_currentTrack.value, _currentPositionMs.value)
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        val prevTrack = _currentTrack.value
                        if (prevTrack != null) {
                            persistLongAudioResumeIfNeeded(prevTrack, _currentPositionMs.value)
                        }
                        if (_sleepStopAfterCurrentTrack.value &&
                            reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
                        ) {
                            _sleepStopAfterCurrentTrack.value = false
                            mc.pause()
                            mc.volume = 1f
                            _statusMessage.value = currentStrings.sleepTimerDoneStatus
                        }
                        justAutoTransitioned = (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
                        val mediaId = mediaItem?.mediaId ?: return
                        val matched = _rawTracks.value.firstOrNull { it.trackHash == mediaId }
                        if (matched != null && matched.trackHash != _currentTrack.value?.trackHash) {
                            _currentTrack.value = matched
                            _durationMs.value = matched.durationMs
                            _selectedMarker.value = null
                            _abLoop.value = AbLoopState()
                            loadWaveformForTrack(matched)
                            maybeAutoFetchLyrics(matched, force = false)
                            applyPerTrackProfileIfAvailable(matched.trackHash)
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

                    // Smooth Crossfade volume envelope (HANYA saat transisi otomatis, TIDAK PERNAH potong suara saat pause/play atau lompat pin!)
                    val cfSec = _crossfadeSec.value
                    val sleepRem = _sleepTimerRemainingMs.value
                    val isSleepFading = sleepRem != null && sleepRem in 1L..10_000L
                    if (!isSleepFading && cfSec > 0 && dur > (cfSec * 2500L) && !loop.isActive) {
                        val cfMs = cfSec * 1000L
                        val fadeInMs = (cfMs / 2L).coerceAtLeast(800L)
                        val remainingMs = (dur - pos).coerceAtLeast(0L)
                        if (justAutoTransitioned && pos > fadeInMs) {
                            justAutoTransitioned = false
                        }
                        val targetVol = when {
                            remainingMs in 0L..cfMs -> (remainingMs.toFloat() / cfMs.toFloat()).coerceIn(0.08f, 1f)
                            justAutoTransitioned && pos in 0L..fadeInMs -> (pos.toFloat() / fadeInMs.toFloat()).coerceIn(0.18f, 1f)
                            else -> 1f
                        }
                        if (kotlin.math.abs(mc.volume - targetVol) > 0.02f) {
                            mc.volume = targetVol
                        }
                    } else if (!isSleepFading && mc.volume < 0.99f) {
                        mc.volume = 1f
                    }

                    // Simpan posisi terakhir setiap ~5 detik agar hemat I/O (+ Auto-Resume Audio Panjang)
                    val nowElapsed = SystemClock.elapsedRealtime()
                    if (nowElapsed - lastSavedPosTickMs >= 5000L) {
                        lastSavedPosTickMs = nowElapsed
                        PlaybackPreferences.saveLastPosition(app, pos)
                        persistLongAudioResumeIfNeeded(_currentTrack.value, pos)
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
                // Selalu periksa file baru/terhapus secara diam-diam di background tanpa spinner!
                syncLibrarySilently(forceCheck = true)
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
        if (now - lastAutoSyncCheckMs < 1200L) return
        viewModelScope.launch(Dispatchers.IO) {
            syncLibrarySilently(forceCheck = true)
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
        val prevTrack = _currentTrack.value
        if (prevTrack != null && prevTrack.trackHash != track.trackHash) {
            persistLongAudioResumeIfNeeded(prevTrack, _currentPositionMs.value)
        }

        val activeQueue = if (queue.any { it.trackHash == track.trackHash }) queue else listOf(track)
        val startIndex = activeQueue.indexOfFirst { it.trackHash == track.trackHash }.coerceAtLeast(0)
        val safeStartPos = startPositionMs.coerceIn(0L, track.durationMs.coerceAtLeast(1L))

        pendingResumeTrackHash = null
        pendingResumePositionMs = 0L
        justAutoTransitioned = false

        _currentQueue.value = activeQueue
        _currentTrack.value = track
        _durationMs.value = track.durationMs
        _currentPositionMs.value = safeStartPos
        _selectedMarker.value = null
        _abLoop.value = AbLoopState()
        loadWaveformForTrack(track)
        maybeAutoFetchLyrics(track, force = false)
        applyPerTrackProfileIfAvailable(track.trackHash)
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

        // Auto-Resume untuk audio panjang (>= 15 menit) bila dimulai dari awal
        if (startPositionMs == 0L && _autoResumeLongAudio.value && track.durationMs >= longAudioThresholdMs) {
            viewModelScope.launch(Dispatchers.IO) {
                val savedMs = repository.getResumePositionMs(track.trackHash) ?: return@launch
                if (savedMs in 10_000L..((track.durationMs * 0.96).toLong())) {
                    kotlinx.coroutines.withContext(Dispatchers.Main) {
                        if (_currentTrack.value?.trackHash == track.trackHash) {
                            controller?.seekTo(savedMs)
                            _currentPositionMs.value = savedMs
                            _statusMessage.value = currentStrings.autoResumedStatus(formatTimeMs(savedMs))
                        }
                    }
                }
            }
        }
    }

    private fun persistLongAudioResumeIfNeeded(track: LocalTrack?, positionMs: Long) {
        if (track == null || !_autoResumeLongAudio.value || track.durationMs < longAudioThresholdMs) return
        viewModelScope.launch(Dispatchers.IO) {
            val nearEnd = track.durationMs > 0L && positionMs >= (track.durationMs * 0.96).toLong()
            if (nearEnd || positionMs < 10_000L) {
                repository.clearResumePosition(track.trackHash)
            } else {
                repository.saveResumePositionMs(track.trackHash, positionMs)
            }
        }
    }

    private fun applyPerTrackProfileIfAvailable(trackHash: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = if (_perTrackDspEnabled.value) repository.getTrackAudioProfileOnce(trackHash) else null
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                if (_currentTrack.value?.trackHash != trackHash) return@withContext
                isApplyingTrackProfile = true
                try {
                    if (profile != null) {
                        val applied = globalEffectsBaseline.copy(
                            volumePercent = profile.volumePercent.coerceIn(0, 200),
                            speed = profile.speed.coerceIn(0.5f, 2.0f),
                            pitch = profile.pitch.coerceIn(0.5f, 2.0f)
                        )
                        _effectsState.value = applied
                        NotaraPlaybackService.updateAudioEffects(applied)
                        if (profile.abStartMs != null && profile.abEndMs != null && profile.abEndMs > profile.abStartMs) {
                            _abLoop.value = AbLoopState(profile.abStartMs, profile.abEndMs)
                        }
                    } else if (_effectsState.value != globalEffectsBaseline) {
                        _effectsState.value = globalEffectsBaseline
                        NotaraPlaybackService.updateAudioEffects(globalEffectsBaseline)
                    }
                } finally {
                    isApplyingTrackProfile = false
                }
            }
        }
    }

    fun saveCurrentTrackAudioProfile() {
        val track = _currentTrack.value ?: return
        val fx = _effectsState.value
        val loop = _abLoop.value
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveTrackAudioProfile(
                TrackAudioProfileEntity(
                    trackHash = track.trackHash,
                    volumePercent = fx.volumePercent,
                    speed = fx.speed,
                    pitch = fx.pitch,
                    abStartMs = if (loop.isActive) loop.startMs else null,
                    abEndMs = if (loop.isActive) loop.endMs else null
                )
            )
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                _statusMessage.value = currentStrings.trackProfileSavedStatus
            }
        }
    }

    fun clearCurrentTrackAudioProfile() {
        val track = _currentTrack.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearTrackAudioProfile(track.trackHash)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                isApplyingTrackProfile = true
                try {
                    _effectsState.value = globalEffectsBaseline
                    NotaraPlaybackService.updateAudioEffects(globalEffectsBaseline)
                    _abLoop.value = AbLoopState()
                } finally {
                    isApplyingTrackProfile = false
                }
                _statusMessage.value = currentStrings.trackProfileClearedStatus
            }
        }
    }

    fun setCrossfadeSec(seconds: Int) {
        val clean = seconds.coerceIn(0, 10)
        _crossfadeSec.value = clean
        PlaybackPreferences.saveCrossfadeSec(app, clean)
        if (clean == 0) controller?.volume = 1f
    }

    fun setAutoResumeLongAudio(enabled: Boolean) {
        _autoResumeLongAudio.value = enabled
        PlaybackPreferences.saveAutoResumeLongAudio(app, enabled)
    }

    fun setPerTrackDspEnabled(enabled: Boolean) {
        _perTrackDspEnabled.value = enabled
        PlaybackPreferences.savePerTrackDspEnabled(app, enabled)
        _currentTrack.value?.let { applyPerTrackProfileIfAvailable(it.trackHash) }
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

    fun playNextBatchInQueue(tracks: List<LocalTrack>) {
        if (tracks.isEmpty()) return
        val mc = controller
        val currentQ = _currentQueue.value
        if (mc == null || mc.mediaItemCount == 0 || currentQ.isEmpty()) {
            playTrack(tracks.first(), tracks)
            return
        }
        val insertIndex = (mc.currentMediaItemIndex + 1).coerceIn(0, currentQ.size)
        val updatedQueue = currentQ.toMutableList().apply { addAll(insertIndex, tracks) }
        _currentQueue.value = updatedQueue
        mc.addMediaItems(insertIndex, tracks.map { toMediaItem(it) })
        _statusMessage.value = currentStrings.batchAddedToQueueStatus(tracks.size)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val q = _currentQueue.value
        if (fromIndex !in q.indices || toIndex !in q.indices || fromIndex == toIndex) return
        val mutable = q.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        _currentQueue.value = mutable
        controller?.moveMediaItem(fromIndex, toIndex)
    }

    fun removeQueueItem(index: Int) {
        val q = _currentQueue.value
        if (index !in q.indices || q.size <= 1) return
        val mutable = q.toMutableList().apply { removeAt(index) }
        _currentQueue.value = mutable
        controller?.removeMediaItem(index)
        _statusMessage.value = currentStrings.queueItemRemovedStatus
    }

    fun saveCurrentQueueAsPlaylist(name: String) {
        val queue = _currentQueue.value
        if (queue.isEmpty()) return
        val cleanName = name.trim().ifBlank { "Queue Playlist" }
        viewModelScope.launch(Dispatchers.IO) {
            val newId = repository.createPlaylist(cleanName, null)
            repository.addTracksBatchToPlaylist(
                playlistId = newId,
                newHashes = queue.map { it.trackHash }.distinct(),
                replaceHashes = emptyList()
            )
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                _statusMessage.value = currentStrings.queueSavedAsPlaylistStatus(cleanName, queue.size)
            }
        }
    }

    fun setSleepEndOfTrack() {
        sleepTimerJob?.cancel()
        _sleepTimerRemainingMs.value = null
        controller?.volume = 1f
        _sleepStopAfterCurrentTrack.value = true
        _statusMessage.value = currentStrings.sleepEndOfTrackSetStatus
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        _sleepStopAfterCurrentTrack.value = false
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
                if (remaining in 1L..10_000L) {
                    val fadeVol = (remaining.toFloat() / 10_000f).coerceIn(0.05f, 1f)
                    controller?.volume = fadeVol
                }
                if (remaining <= 0L) {
                    controller?.pause()
                    controller?.volume = 1f
                    _sleepTimerRemainingMs.value = null
                    _statusMessage.value = currentStrings.sleepTimerDoneStatus
                    break
                }
                delay(400L)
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
        justAutoTransitioned = false
        val mc = controller ?: return
        if (mc.mediaItemCount == 0) {
            val restored = _currentTrack.value
            if (restored != null) {
                playTrack(restored, visibleTracks.value.ifEmpty { listOf(restored) }, startPositionMs = _currentPositionMs.value)
            }
            return
        }
        val targetVol = (_effectsState.value.volumePercent.coerceIn(0, 100) / 100f)
        if (!mc.isPlaying && mc.volume < targetVol) {
            mc.volume = targetVol
        }
        if (mc.isPlaying) mc.pause() else mc.play()
    }

    fun seekTo(positionMs: Long) {
        justAutoTransitioned = false
        val dur = _durationMs.value.coerceAtLeast(1L)
        val target = positionMs.coerceIn(0L, dur)
        controller?.seekTo(target)
        _currentPositionMs.value = target
    }

    /**
     * Dipanggil setelah sistem Android menghapus file audio dari penyimpanan lokal.
     * Langsung menyinkronkan antrean pemutar, daftar lagu, dan seluruh tabel Room terkait.
     */
    fun onTracksDeletedFromDevice(deletedTracks: List<LocalTrack>) {
        if (deletedTracks.isEmpty()) return
        val deletedIds = deletedTracks.mapTo(HashSet(deletedTracks.size)) { it.mediaStoreId }
        val deletedHashes = deletedTracks.mapTo(HashSet(deletedTracks.size)) { it.trackHash }

        // 1. Perbarui pemutar & antrean jika ada lagu terhapus di antrean / sedang diputar
        val mc = controller
        val oldQueue = _currentQueue.value
        val newQueue = oldQueue.filterNot { it.mediaStoreId in deletedIds || it.trackHash in deletedHashes }
        val currentWasDeleted = _currentTrack.value?.let { it.mediaStoreId in deletedIds || it.trackHash in deletedHashes } == true

        if (mc != null && oldQueue.size != newQueue.size) {
            for (i in oldQueue.lastIndex downTo 0) {
                val item = oldQueue[i]
                if ((item.mediaStoreId in deletedIds || item.trackHash in deletedHashes) && i < mc.mediaItemCount) {
                    runCatching { mc.removeMediaItem(i) }
                }
            }
        }
        _currentQueue.value = newQueue

        if (currentWasDeleted) {
            val replacement = newQueue.firstOrNull()
            if (replacement != null) {
                _currentTrack.value = replacement
                _durationMs.value = replacement.durationMs
                _currentPositionMs.value = 0L
                _selectedMarker.value = null
                _abLoop.value = AbLoopState()
                loadWaveformForTrack(replacement)
            } else {
                mc?.stop()
                mc?.clearMediaItems()
                _currentTrack.value = null
                _isPlaying.value = false
                _durationMs.value = 0L
                _currentPositionMs.value = 0L
                _waveformBars.value = emptyList()
                _selectedMarker.value = null
                _abLoop.value = AbLoopState()
            }
        }

        // 2. Perbarui daftar lagu di memori seketika
        _rawTracks.value = _rawTracks.value.filterNot { it.mediaStoreId in deletedIds }
        _statusMessage.value = currentStrings.deleteSuccessStatus(deletedTracks.size)

        // 3. Bersihkan cache Room & catat generasi MediaStore terbaru di background
        viewModelScope.launch(Dispatchers.IO) {
            repository.purgeDeletedTracks(deletedTracks)
            PlaybackPreferences.saveMediaStoreVersion(app, repository.currentMediaStoreVersion())
        }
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

    fun saveBatchTrackMetadata(tracks: List<LocalTrack>, newArtist: String?, newAlbum: String?) {
        if (tracks.isEmpty()) return
        val cleanArtist = newArtist?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAlbum = newAlbum?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanArtist == null && cleanAlbum == null) return

        viewModelScope.launch(Dispatchers.IO) {
            var successCount = 0
            val updatedIds = mutableMapOf<Long, Pair<String, String>>()
            tracks.forEach { track ->
                val targetArtist = cleanArtist ?: track.artist
                val targetAlbum = cleanAlbum ?: track.album
                val res = Id3TagWriter.writeBatchArtistAndAlbum(app, track.contentUri, cleanArtist, cleanAlbum)
                if (res is TagWriteResult.Success) {
                    repository.updateTrackArtistAlbumInCache(track.mediaStoreId, targetArtist, targetAlbum)
                    updatedIds[track.mediaStoreId] = targetArtist to targetAlbum
                    successCount++
                }
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                if (updatedIds.isNotEmpty()) {
                    _rawTracks.value = _rawTracks.value.map { item ->
                        val pair = updatedIds[item.mediaStoreId]
                        if (pair != null) item.copy(artist = pair.first, album = pair.second) else item
                    }
                    _currentTrack.value?.let { cur ->
                        val pair = updatedIds[cur.mediaStoreId]
                        if (pair != null) _currentTrack.value = cur.copy(artist = pair.first, album = pair.second)
                    }
                    _statusMessage.value = currentStrings.batchTagUpdatedStatus(successCount)
                }
            }
        }
    }

    fun updateBatchTrackCustomCover(trackHashes: List<String>, sourceUri: Uri) {
        if (trackHashes.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = coverStorage.saveCustomCover(sourceUri, "batch_${System.currentTimeMillis()}")
            if (savedPath != null) {
                trackHashes.distinct().forEach { hash ->
                    repository.setTrackCustomCover(hash, savedPath)
                }
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    _statusMessage.value = currentStrings.batchCoverUpdatedStatus(trackHashes.size)
                }
            }
        }
    }

    fun addFavoritesBatch(tracks: List<LocalTrack>) {
        if (tracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            tracks.distinctBy { it.trackHash }.forEach { track ->
                if (track.trackHash !in favoriteHashes.value) {
                    repository.toggleFavorite(track.trackHash, currentlyFav = false)
                }
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                _statusMessage.value = currentStrings.batchFavoritesUpdatedStatus(tracks.size)
            }
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistEntity, track: LocalTrack) {
        addTracksToPlaylist(playlist, listOf(track))
    }

    fun addTracksToPlaylist(playlist: PlaylistEntity, tracks: List<LocalTrack>) {
        val uniqueTracks = tracks.distinctBy { it.trackHash }
        if (uniqueTracks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repository.getPlaylistTrackHashes(playlist.id)
            val (duplicates, fresh) = uniqueTracks.partition { it.trackHash in existing }
            if (duplicates.isEmpty()) {
                repository.addTracksBatchToPlaylist(
                    playlistId = playlist.id,
                    newHashes = fresh.map { it.trackHash },
                    replaceHashes = emptyList()
                )
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    _statusMessage.value = currentStrings.batchAddedToPlaylistStatus(fresh.size, playlist.name)
                }
            } else {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    _playlistDuplicateConflict.value = PlaylistDuplicateConflict(
                        playlist = playlist,
                        newTracks = fresh,
                        duplicateTracks = duplicates
                    )
                }
            }
        }
    }

    fun resolveDuplicateConflictSkip() {
        val conflict = _playlistDuplicateConflict.value ?: return
        _playlistDuplicateConflict.value = null
        viewModelScope.launch(Dispatchers.IO) {
            if (conflict.newTracks.isNotEmpty()) {
                repository.addTracksBatchToPlaylist(
                    playlistId = conflict.playlist.id,
                    newHashes = conflict.newTracks.map { it.trackHash },
                    replaceHashes = emptyList()
                )
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    _statusMessage.value = currentStrings.batchAddedToPlaylistStatus(conflict.newTracks.size, conflict.playlist.name)
                }
            } else {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    _statusMessage.value = currentStrings.batchSkippedDuplicatesStatus(conflict.duplicateTracks.size, conflict.playlist.name)
                }
            }
        }
    }

    fun resolveDuplicateConflictReplace() {
        val conflict = _playlistDuplicateConflict.value ?: return
        _playlistDuplicateConflict.value = null
        viewModelScope.launch(Dispatchers.IO) {
            repository.addTracksBatchToPlaylist(
                playlistId = conflict.playlist.id,
                newHashes = conflict.newTracks.map { it.trackHash },
                replaceHashes = conflict.duplicateTracks.map { it.trackHash }
            )
            val total = conflict.newTracks.size + conflict.duplicateTracks.size
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                _statusMessage.value = currentStrings.batchAddedToPlaylistStatus(total, conflict.playlist.name)
            }
        }
    }

    fun dismissDuplicateConflict() {
        _playlistDuplicateConflict.value = null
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

    suspend fun buildMarkersPlainText(): String? {
        val track = _currentTrack.value ?: return null
        val list = repository.getMarkersOnce(track.trackHash)
        if (list.isEmpty()) return null
        return buildString {
            appendLine("${track.title} — ${currentStrings.displayArtist(track.artist)}")
            appendLine("Notara Timestamp Pins (${list.size}):")
            list.forEach { m ->
                append("[${formatTimeMs(m.timestampMs)}] ${m.title}")
                if (m.description.isNotBlank()) append(" — ${m.description}")
                appendLine()
            }
        }.trim()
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
        if (!isApplyingTrackProfile) {
            globalEffectsBaseline = updated
            PlaybackPreferences.saveAudioEffects(app, updated)
        }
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
