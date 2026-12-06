package com.notara.player.data

import com.notara.player.data.model.LocalTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs

data class LrcLibCandidate(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val durationSec: Int,
    val syncedLyrics: String?,
    val plainLyrics: String?
) {
    val hasSyncedLyrics: Boolean get() = !syncedLyrics.isNullOrBlank()
    val bestLyricsText: String? get() = syncedLyrics?.takeIf { it.isNotBlank() } ?: plainLyrics?.takeIf { it.isNotBlank() }
}

data class CleanedTrackQuery(
    val title: String,
    val artist: String,
    val combinedQuery: String
)

/**
 * Klien resmi & ringan untuk API publik open-source LRCLIB (https://lrclib.net).
 * Tanpa library tambahan: menggunakan HttpURLConnection + org.json bawaan Android.
 */
object LrcLibClient {

    private const val BASE_URL = "https://lrclib.net/api"
    private const val USER_AGENT = "Notara/5.2.0 (https://github.com/NakiriSenpai/Notara-Android)"

    private val fileExtRegex = Regex("\\.(mp3|flac|m4a|aac|wav|ogg|opus|wma)$", RegexOption.IGNORE_CASE)
    private val noiseBracketRegex = Regex(
        "[\\(\\[【「][^\\)\\]】」]*(official|video|music video|mv|audio|lyric|lyrics|hd|hq|4k|320kbps|128kbps|mp3|ver\\.?|full|sub|eng|indo|romaji)[^\\)\\]】」]*[\\)\\]】」]",
        RegexOption.IGNORE_CASE
    )
    private val multiSpaceRegex = Regex("\\s{2,}")
    private val unknownArtistSet = setOf(
        "",
        "<unknown>",
        "unknown",
        "unknown artist",
        "artis tidak diketahui",
        "알 수 없는 아티스트",
        "不明なアーティスト"
    )

    fun buildCleanQuery(track: LocalTrack): CleanedTrackQuery {
        var cleanTitle = cleanString(track.title)
        var cleanArtist = if (track.artist.trim().lowercase() in unknownArtistSet) "" else cleanString(track.artist)

        // Jika tag artis kosong, pecah pola umum "Artis - Judul Lagu" dari nama file
        if (cleanArtist.isEmpty()) {
            val separators = listOf(" - ", " – ", " — ", " ― ")
            for (sep in separators) {
                val idx = cleanTitle.indexOf(sep)
                if (idx > 0 && idx < cleanTitle.length - sep.length) {
                    cleanArtist = cleanTitle.substring(0, idx).trim()
                    cleanTitle = cleanTitle.substring(idx + sep.length).trim()
                    break
                }
            }
        }

        val combined = listOf(cleanArtist, cleanTitle)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { track.title.trim() }

        return CleanedTrackQuery(
            title = cleanTitle.ifBlank { track.title.trim() },
            artist = cleanArtist,
            combinedQuery = combined
        )
    }

    private fun cleanString(raw: String): String {
        return raw
            .replace(fileExtRegex, "")
            .replace(noiseBracketRegex, " ")
            .replace("_", " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    /**
     * Pencarian otomatis 2 tahap untuk file audio lokal:
     * 1) Exact match `/api/get` memakai judul + artis + durasi (paling akurat!)
     * 2) Fallback `/api/search` dengan skoring prioritas syncedLyrics + kedekatan durasi
     */
    suspend fun fetchBestLyricsForTrack(track: LocalTrack): LrcLibCandidate? = withContext(Dispatchers.IO) {
        val cleaned = buildCleanQuery(track)
        val durationSec = (track.durationMs / 1000L).toInt().coerceAtLeast(0)

        // Tahap 1: Exact match jika artis tersedia
        if (cleaned.artist.isNotBlank() && cleaned.title.isNotBlank()) {
            val exact = runCatching {
                val params = buildString {
                    append("track_name=").append(enc(cleaned.title))
                    append("&artist_name=").append(enc(cleaned.artist))
                    if (durationSec > 0) append("&duration=").append(durationSec)
                }
                val body = httpGet("$BASE_URL/get?$params") ?: return@runCatching null
                parseCandidate(JSONObject(body))
            }.getOrNull()

            if (exact != null && exact.hasSyncedLyrics) {
                return@withContext exact
            }
        }

        // Tahap 2: Search cerdas
        val candidates = searchLyrics(cleaned.combinedQuery)
            .ifEmpty {
                if (cleaned.title != cleaned.combinedQuery) searchLyrics(cleaned.title) else emptyList()
            }

        if (candidates.isEmpty()) return@withContext null

        return@withContext candidates
            .filter { it.bestLyricsText != null }
            .maxByOrNull { c -> scoreCandidate(c, cleaned, durationSec) }
    }

    /**
     * Pencarian manual LRCLIB (untuk dialog "Cari Lirik Manual" di tab Lirik).
     */
    suspend fun searchLyrics(query: String): List<LrcLibCandidate> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()

        runCatching {
            val body = httpGet("$BASE_URL/search?q=${enc(q)}") ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            val list = ArrayList<LrcLibCandidate>(arr.length())
            for (i in 0 until minOf(arr.length(), 20)) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseCandidate(obj)
                if (parsed.bestLyricsText != null) {
                    list.add(parsed)
                }
            }
            list.sortedByDescending { it.hasSyncedLyrics }
        }.getOrDefault(emptyList())
    }

    private fun scoreCandidate(candidate: LrcLibCandidate, query: CleanedTrackQuery, targetDurationSec: Int): Int {
        var score = 0
        if (candidate.hasSyncedLyrics) score += 1000
        if (targetDurationSec > 0 && candidate.durationSec > 0) {
            val diff = abs(candidate.durationSec - targetDurationSec)
            score += when {
                diff <= 2 -> 350
                diff <= 5 -> 260
                diff <= 10 -> 140
                diff <= 20 -> 40
                diff >= 40 -> -200
                else -> 0
            }
        }
        val candArtist = candidate.artistName.lowercase()
        val candTitle = candidate.trackName.lowercase()
        if (query.artist.isNotBlank() && candArtist.contains(query.artist.lowercase())) {
            score += 180
        }
        if (query.title.isNotBlank() && candTitle.contains(query.title.lowercase())) {
            score += 160
        }
        return score
    }

    private fun parseCandidate(obj: JSONObject): LrcLibCandidate {
        val synced = obj.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val plain = obj.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        return LrcLibCandidate(
            id = obj.optLong("id", 0L),
            trackName = obj.optString("trackName", "").ifBlank { obj.optString("name", "Unknown") },
            artistName = obj.optString("artistName", "Unknown Artist"),
            albumName = obj.optString("albumName", ""),
            durationSec = obj.optDouble("duration", 0.0).toInt().coerceAtLeast(0),
            syncedLyrics = synced,
            plainLyrics = plain
        )
    }

    private fun httpGet(urlStr: String): String? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            if (code in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
