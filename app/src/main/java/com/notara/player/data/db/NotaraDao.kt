package com.notara.player.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NotaraDao {

    // --- Cached Tracks ---
    @Query("SELECT * FROM cached_tracks ORDER BY sortOrder ASC")
    suspend fun getCachedTracks(): List<CachedTrackEntity>

    @Query("DELETE FROM cached_tracks")
    suspend fun clearCachedTracks()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedTracks(tracks: List<CachedTrackEntity>)

    @Transaction
    suspend fun replaceCachedTracks(tracks: List<CachedTrackEntity>) {
        clearCachedTracks()
        if (tracks.isNotEmpty()) insertCachedTracks(tracks)
    }

    @Query("UPDATE cached_tracks SET title = :title, artist = :artist WHERE mediaStoreId = :mediaStoreId")
    suspend fun updateCachedTrackMetadata(mediaStoreId: Long, title: String, artist: String)

    @Query("UPDATE cached_tracks SET artist = :artist, album = :album WHERE mediaStoreId = :mediaStoreId")
    suspend fun updateCachedTrackArtistAlbum(mediaStoreId: Long, artist: String, album: String)

    @Query("DELETE FROM cached_tracks WHERE mediaStoreId = :mediaStoreId")
    suspend fun deleteCachedTrackById(mediaStoreId: Long)

    @Query("DELETE FROM track_markers WHERE trackHash = :trackHash")
    suspend fun deleteMarkersForTrack(trackHash: String)

    @Query("DELETE FROM track_waveforms WHERE trackHash = :trackHash")
    suspend fun deleteWaveformForTrack(trackHash: String)

    @Query("DELETE FROM playlist_tracks WHERE trackHash = :trackHash")
    suspend fun deleteTrackFromAllPlaylists(trackHash: String)

    @Query("DELETE FROM play_history WHERE trackHash = :trackHash")
    suspend fun deletePlayHistoryForTrack(trackHash: String)

    @Transaction
    suspend fun purgeDeletedTracks(mediaStoreIds: List<Long>, trackHashes: List<String>) {
        mediaStoreIds.distinct().forEach { deleteCachedTrackById(it) }
        trackHashes.distinct().forEach { hash ->
            deleteMarkersForTrack(hash)
            clearTranscript(hash)
            deleteWaveformForTrack(hash)
            deleteTrackFromAllPlaylists(hash)
            deleteTrackCustomCover(hash)
            removeFavorite(hash)
            deletePlayHistoryForTrack(hash)
            deleteTrackAudioProfile(hash)
            deleteResumePosition(hash)
        }
    }

    // --- Markers ---
    @Query("SELECT * FROM track_markers WHERE trackHash = :trackHash ORDER BY timestampMs ASC")
    fun observeMarkers(trackHash: String): Flow<List<TrackMarkerEntity>>

    @Query("SELECT * FROM track_markers WHERE trackHash = :trackHash ORDER BY timestampMs ASC")
    suspend fun getMarkersOnce(trackHash: String): List<TrackMarkerEntity>

    @Query("SELECT * FROM track_markers")
    suspend fun getAllMarkersOnce(): List<TrackMarkerEntity>

    @Query("SELECT DISTINCT trackHash FROM track_markers")
    fun observePinnedTrackHashes(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarker(marker: TrackMarkerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarkers(markers: List<TrackMarkerEntity>)

    @Update
    suspend fun updateMarker(marker: TrackMarkerEntity)

    @Delete
    suspend fun deleteMarker(marker: TrackMarkerEntity)

    // --- Transcripts ---
    @Query("SELECT * FROM track_transcripts WHERE trackHash = :trackHash ORDER BY lineIndex ASC")
    fun observeTranscript(trackHash: String): Flow<List<TrackTranscriptEntity>>

    @Query("SELECT * FROM track_transcripts WHERE trackHash = :trackHash ORDER BY lineIndex ASC")
    suspend fun getTranscriptOnce(trackHash: String): List<TrackTranscriptEntity>

    @Query("SELECT * FROM track_transcripts")
    suspend fun getAllTranscriptsOnce(): List<TrackTranscriptEntity>

    @Query("DELETE FROM track_transcripts WHERE trackHash = :trackHash")
    suspend fun clearTranscript(trackHash: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscriptLines(lines: List<TrackTranscriptEntity>)

    @Query("UPDATE track_transcripts SET startMs = :startMs WHERE id = :id")
    suspend fun updateTranscriptTimestamp(id: Long, startMs: Long)

    @Transaction
    suspend fun replaceTranscript(trackHash: String, lines: List<TrackTranscriptEntity>) {
        clearTranscript(trackHash)
        if (lines.isNotEmpty()) insertTranscriptLines(lines)
    }

    // --- Waveforms ---
    @Query("SELECT * FROM track_waveforms WHERE trackHash = :trackHash LIMIT 1")
    suspend fun getWaveform(trackHash: String): TrackWaveformEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWaveform(entity: TrackWaveformEntity)

    // --- Playlists ---
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists")
    suspend fun getAllPlaylistsOnce(): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :playlistId AND trackHash = :trackHash")
    suspend fun countTrackInPlaylist(playlistId: Long, trackHash: String): Int

    @Query("SELECT trackHash FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getPlaylistTrackHashes(playlistId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTrack(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackHash = :trackHash")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackHash: String)

    @Transaction
    suspend fun addTracksBatchToPlaylist(
        playlistId: Long,
        newHashes: List<String>,
        replaceHashes: List<String>
    ) {
        var tick = System.currentTimeMillis()
        replaceHashes.distinct().forEach { hash ->
            removeTrackFromPlaylist(playlistId, hash)
        }
        (newHashes + replaceHashes).distinct().forEach { hash ->
            upsertPlaylistTrack(PlaylistTrackCrossRef(playlistId = playlistId, trackHash = hash, addedAt = tick))
            tick += 1L
        }
    }

    @Query("SELECT * FROM playlist_tracks ORDER BY addedAt ASC")
    fun observeAllPlaylistRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Query("SELECT * FROM playlist_tracks")
    suspend fun getAllPlaylistRefsOnce(): List<PlaylistTrackCrossRef>

    // --- Custom Track Covers ---
    @Query("SELECT * FROM track_custom_covers")
    fun observeAllCustomCovers(): Flow<List<TrackCustomCoverEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTrackCustomCover(entity: TrackCustomCoverEntity)

    @Query("DELETE FROM track_custom_covers WHERE trackHash = :trackHash")
    suspend fun deleteTrackCustomCover(trackHash: String)

    // --- Favorites ---
    @Query("SELECT trackHash FROM favorite_tracks ORDER BY addedAt DESC")
    fun observeFavoriteHashes(): Flow<List<String>>

    @Query("SELECT * FROM favorite_tracks")
    suspend fun getAllFavoritesOnce(): List<FavoriteTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_tracks WHERE trackHash = :trackHash")
    suspend fun removeFavorite(trackHash: String)

    // --- Play History (Recently Played & Smart Playlists) ---
    @Query("SELECT * FROM play_history ORDER BY lastPlayedAt DESC LIMIT 30")
    fun observeRecentlyPlayed(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history ORDER BY playCount DESC, lastPlayedAt DESC LIMIT 50")
    fun observeMostPlayed(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT trackHash FROM play_history")
    fun observeAllPlayedHashes(): Flow<List<String>>

    @Query("SELECT * FROM play_history WHERE trackHash = :trackHash LIMIT 1")
    suspend fun getHistoryForTrack(trackHash: String): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayHistory(entity: PlayHistoryEntity)

    // --- Per-Track Audio Profiles ---
    @Query("SELECT * FROM track_audio_profiles WHERE trackHash = :trackHash LIMIT 1")
    fun observeTrackAudioProfile(trackHash: String): Flow<TrackAudioProfileEntity?>

    @Query("SELECT * FROM track_audio_profiles WHERE trackHash = :trackHash LIMIT 1")
    suspend fun getTrackAudioProfileOnce(trackHash: String): TrackAudioProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackAudioProfile(entity: TrackAudioProfileEntity)

    @Query("DELETE FROM track_audio_profiles WHERE trackHash = :trackHash")
    suspend fun deleteTrackAudioProfile(trackHash: String)

    // --- Auto-Resume Positions (Long Audio) ---
    @Query("SELECT * FROM track_resume_positions WHERE trackHash = :trackHash LIMIT 1")
    suspend fun getResumePosition(trackHash: String): TrackResumePositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResumePosition(entity: TrackResumePositionEntity)

    @Query("DELETE FROM track_resume_positions WHERE trackHash = :trackHash")
    suspend fun deleteResumePosition(trackHash: String)
}
