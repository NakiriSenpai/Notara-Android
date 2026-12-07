package com.notara.player.data

import android.net.Uri
import com.notara.player.data.db.CachedTrackEntity
import com.notara.player.data.db.FavoriteTrackEntity
import com.notara.player.data.db.NotaraDao
import com.notara.player.data.db.PlayHistoryEntity
import com.notara.player.data.db.PlaylistEntity
import com.notara.player.data.db.PlaylistTrackCrossRef
import com.notara.player.data.db.TrackAudioProfileEntity
import com.notara.player.data.db.TrackCustomCoverEntity
import com.notara.player.data.db.TrackMarkerEntity
import com.notara.player.data.db.TrackResumePositionEntity
import com.notara.player.data.db.TrackTranscriptEntity
import com.notara.player.data.db.TrackWaveformEntity
import com.notara.player.data.model.LocalTrack
import kotlinx.coroutines.flow.Flow

sealed interface LibrarySyncResult {
    data class Unchanged(val mediaStoreVersion: String) : LibrarySyncResult
    data class Updated(
        val tracks: List<LocalTrack>,
        val addedCount: Int,
        val removedCount: Int,
        val mediaStoreVersion: String
    ) : LibrarySyncResult
}

class NotaraRepository(
    private val scanner: LocalAudioScanner,
    private val dao: NotaraDao
) {
    fun currentMediaStoreVersion(): String = scanner.getMediaStoreVersion()

    /**
     * Auto-sync ultra ringan:
     * 1. Cek versi MediaStore (<1ms pada Android 10+). Jika identik & cache terisi, langsung berhenti.
     * 2. Jika versi berubah (mis. foto baru diambil), cek peta (ID -> Size) audio saja (~5-12ms).
     *    Jika audio tidak berubah, 0 tulis DB dan 0 recompose UI!
     * 3. Hanya scan penuh + perbarui cache jika benar-benar ada file audio baru/berubah/terhapus.
     */
    suspend fun syncLocalTracksIfChanged(
        cachedTracks: List<LocalTrack>,
        savedVersion: String?,
        forceFingerprintCheck: Boolean = false
    ): LibrarySyncResult {
        val currentVersion = scanner.getMediaStoreVersion()

        if (!forceFingerprintCheck &&
            cachedTracks.isNotEmpty() &&
            savedVersion != null &&
            currentVersion != "legacy" &&
            currentVersion != "unknown" &&
            savedVersion == currentVersion
        ) {
            return LibrarySyncResult.Unchanged(currentVersion)
        }

        if (cachedTracks.isNotEmpty()) {
            val currentMap = scanner.readAudioIdSizeMap()
            val cachedMap = cachedTracks.associate { it.mediaStoreId to it.sizeBytes }
            if (currentMap == cachedMap) {
                return LibrarySyncResult.Unchanged(currentVersion)
            }
        }

        val fresh = scanAndCacheLocalTracks()
        val oldIds = cachedTracks.mapTo(HashSet(cachedTracks.size)) { it.mediaStoreId }
        val newIds = fresh.mapTo(HashSet(fresh.size)) { it.mediaStoreId }
        val addedCount = newIds.count { it !in oldIds }
        val removedCount = oldIds.count { it !in newIds }

        return LibrarySyncResult.Updated(
            tracks = fresh,
            addedCount = addedCount,
            removedCount = removedCount,
            mediaStoreVersion = currentVersion
        )
    }

    suspend fun loadCachedTracks(): List<LocalTrack> {
        return dao.getCachedTracks().map { e ->
            LocalTrack(
                mediaStoreId = e.mediaStoreId,
                trackHash = e.trackHash,
                contentUri = Uri.parse(e.contentUriString),
                albumArtUri = e.albumArtUriString?.let { Uri.parse(it) },
                title = e.title,
                artist = e.artist,
                album = e.album,
                durationMs = e.durationMs,
                folderName = e.folderName,
                sizeBytes = e.sizeBytes
            )
        }
    }

    suspend fun scanAndCacheLocalTracks(): List<LocalTrack> {
        val scanned = scanner.scanAllAudio()
        val entities = scanned.mapIndexed { idx, t ->
            CachedTrackEntity(
                mediaStoreId = t.mediaStoreId,
                trackHash = t.trackHash,
                contentUriString = t.contentUri.toString(),
                albumArtUriString = t.albumArtUri?.toString(),
                title = t.title,
                artist = t.artist,
                album = t.album,
                durationMs = t.durationMs,
                folderName = t.folderName,
                sizeBytes = t.sizeBytes,
                sortOrder = idx
            )
        }
        dao.replaceCachedTracks(entities)
        return scanned
    }

    suspend fun updateTrackMetadataInCache(mediaStoreId: Long, title: String, artist: String) {
        dao.updateCachedTrackMetadata(mediaStoreId, title, artist)
    }

    suspend fun updateTrackArtistAlbumInCache(mediaStoreId: Long, artist: String, album: String) {
        dao.updateCachedTrackArtistAlbum(mediaStoreId, artist, album)
    }

    // --- Markers ---
    fun observeMarkers(trackHash: String): Flow<List<TrackMarkerEntity>> = dao.observeMarkers(trackHash)
    fun observePinnedTrackHashes(): Flow<List<String>> = dao.observePinnedTrackHashes()
    suspend fun getMarkersOnce(trackHash: String): List<TrackMarkerEntity> = dao.getMarkersOnce(trackHash)

    suspend fun addMarker(trackHash: String, timestampMs: Long, title: String, description: String, colorHex: String) {
        dao.insertMarker(
            TrackMarkerEntity(
                trackHash = trackHash,
                timestampMs = timestampMs,
                title = title.trim().ifBlank { "Pin" },
                description = description.trim(),
                colorHex = colorHex
            )
        )
    }

    suspend fun importMarkers(markers: List<TrackMarkerEntity>) {
        if (markers.isNotEmpty()) dao.insertMarkers(markers)
    }

    suspend fun updateMarker(marker: TrackMarkerEntity) = dao.updateMarker(marker)
    suspend fun deleteMarker(marker: TrackMarkerEntity) = dao.deleteMarker(marker)

    // --- Transcripts ---
    fun observeTranscript(trackHash: String): Flow<List<TrackTranscriptEntity>> = dao.observeTranscript(trackHash)
    suspend fun getTranscriptOnce(trackHash: String): List<TrackTranscriptEntity> = dao.getTranscriptOnce(trackHash)

    suspend fun saveTranscriptFromRaw(trackHash: String, rawText: String) {
        dao.replaceTranscript(trackHash, TranscriptParser.parse(rawText, trackHash))
    }

    suspend fun syncTranscriptLine(lineId: Long, timestampMs: Long) {
        dao.updateTranscriptTimestamp(lineId, timestampMs)
    }

    suspend fun shiftTranscriptTimestamps(trackHash: String, deltaMs: Long): Boolean {
        val current = dao.getTranscriptOnce(trackHash)
        if (current.none { it.startMs != null }) return false
        val shifted = current.map { line ->
            val ts = line.startMs
            if (ts != null) line.copy(id = 0, startMs = (ts + deltaMs).coerceAtLeast(0L))
            else line.copy(id = 0)
        }
        dao.replaceTranscript(trackHash, shifted)
        return true
    }

    // --- Waveforms (versi v2: otomatis menyegarkan cache waveform lama yang kurang akurat) ---
    suspend fun getCachedWaveform(trackHash: String): List<Float>? {
        val entity = dao.getWaveform(trackHash) ?: return null
        if (!entity.amplitudesCsv.startsWith("v2:")) return null
        val payload = entity.amplitudesCsv.removePrefix("v2:")
        return payload.split(",").mapNotNull { it.toFloatOrNull() }.takeIf { it.size >= 32 }
    }

    suspend fun saveCachedWaveform(trackHash: String, amplitudes: List<Float>) {
        if (amplitudes.isEmpty()) return
        val csv = "v2:" + amplitudes.joinToString(",") { "%.3f".format(it) }
        dao.saveWaveform(TrackWaveformEntity(trackHash, csv))
    }

    // --- Playlists ---
    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()
    fun observeAllPlaylistRefs(): Flow<List<PlaylistTrackCrossRef>> = dao.observeAllPlaylistRefs()

    suspend fun createPlaylist(name: String, coverPath: String?): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim().ifBlank { "Playlist" }, customCoverPath = coverPath))

    suspend fun updatePlaylist(playlist: PlaylistEntity) = dao.updatePlaylist(playlist)

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addTrackToPlaylistIfAbsent(playlistId: Long, trackHash: String): Boolean {
        if (dao.countTrackInPlaylist(playlistId, trackHash) > 0) return false
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = playlistId, trackHash = trackHash))
        return true
    }

    suspend fun getPlaylistTrackHashes(playlistId: Long): Set<String> {
        return dao.getPlaylistTrackHashes(playlistId).toSet()
    }

    suspend fun addTracksBatchToPlaylist(
        playlistId: Long,
        newHashes: List<String>,
        replaceHashes: List<String>
    ) {
        dao.addTracksBatchToPlaylist(playlistId, newHashes, replaceHashes)
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackHash: String) {
        dao.removeTrackFromPlaylist(playlistId, trackHash)
    }

    // --- Custom Covers ---
    fun observeAllCustomCovers(): Flow<List<TrackCustomCoverEntity>> = dao.observeAllCustomCovers()
    suspend fun setTrackCustomCover(trackHash: String, coverPath: String) = dao.saveTrackCustomCover(TrackCustomCoverEntity(trackHash, coverPath))
    suspend fun clearTrackCustomCover(trackHash: String) = dao.deleteTrackCustomCover(trackHash)

    // --- Favorites ---
    fun observeFavoriteHashes(): Flow<List<String>> = dao.observeFavoriteHashes()

    suspend fun toggleFavorite(trackHash: String, currentlyFav: Boolean) {
        if (currentlyFav) dao.removeFavorite(trackHash)
        else dao.addFavorite(FavoriteTrackEntity(trackHash))
    }

    // --- Play History & Smart Playlists ---
    fun observeRecentlyPlayed(): Flow<List<PlayHistoryEntity>> = dao.observeRecentlyPlayed()
    fun observeMostPlayed(): Flow<List<PlayHistoryEntity>> = dao.observeMostPlayed()
    fun observeAllPlayedHashes(): Flow<List<String>> = dao.observeAllPlayedHashes()

    suspend fun recordPlay(trackHash: String) {
        val prev = dao.getHistoryForTrack(trackHash)
        dao.upsertPlayHistory(
            PlayHistoryEntity(
                trackHash = trackHash,
                lastPlayedAt = System.currentTimeMillis(),
                playCount = (prev?.playCount ?: 0) + 1
            )
        )
    }

    // --- Per-Track Audio Profiles ---
    fun observeTrackAudioProfile(trackHash: String): Flow<TrackAudioProfileEntity?> =
        dao.observeTrackAudioProfile(trackHash)

    suspend fun getTrackAudioProfileOnce(trackHash: String): TrackAudioProfileEntity? =
        dao.getTrackAudioProfileOnce(trackHash)

    suspend fun saveTrackAudioProfile(profile: TrackAudioProfileEntity) =
        dao.upsertTrackAudioProfile(profile)

    suspend fun clearTrackAudioProfile(trackHash: String) =
        dao.deleteTrackAudioProfile(trackHash)

    // --- Auto-Resume Positions (Long Audio) ---
    suspend fun getResumePositionMs(trackHash: String): Long? =
        dao.getResumePosition(trackHash)?.positionMs

    suspend fun saveResumePositionMs(trackHash: String, positionMs: Long) {
        dao.upsertResumePosition(
            TrackResumePositionEntity(
                trackHash = trackHash,
                positionMs = positionMs.coerceAtLeast(0L),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearResumePosition(trackHash: String) {
        dao.deleteResumePosition(trackHash)
    }

    // --- Full 1-File Backup & Restore ---
    suspend fun buildFullBackupJson(filterConfig: LibraryFilterConfig): String {
        return BackupExporter.exportFullBackup(
            favorites = dao.getAllFavoritesOnce(),
            playlists = dao.getAllPlaylistsOnce(),
            refs = dao.getAllPlaylistRefsOnce(),
            markers = dao.getAllMarkersOnce(),
            transcripts = dao.getAllTranscriptsOnce(),
            filterConfig = filterConfig
        )
    }

    suspend fun restoreFullBackup(backup: FullNotaraBackup) {
        backup.favoriteHashes.forEach { dao.addFavorite(FavoriteTrackEntity(it)) }
        backup.playlists.forEach { pl ->
            val newId = dao.insertPlaylist(PlaylistEntity(name = pl.name))
            pl.trackHashes.distinct().forEach { hash ->
                dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId = newId, trackHash = hash))
            }
        }
        if (backup.markers.isNotEmpty()) {
            dao.insertMarkers(backup.markers.map { it.copy(id = 0) })
        }
        if (backup.transcripts.isNotEmpty()) {
            val grouped = backup.transcripts.groupBy { it.trackHash }
            grouped.forEach { (hash, lines) ->
                dao.replaceTranscript(hash, lines.map { it.copy(id = 0) })
            }
        }
    }
}
