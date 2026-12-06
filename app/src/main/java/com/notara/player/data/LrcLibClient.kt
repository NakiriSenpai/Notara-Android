package com.notara.player.data

import com.notara.player.data.model.LocalTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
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
    val isRomajiOrLatin: Boolean get() = bestLyricsText?.let { LyricsRomanizer.isMostlyLatinLyrics(it) } ?: false
}

data class CleanedTrackQuery(
    val title: String,
    val artist: String,
    val combinedQuery: String
)

/**
 * Klien resmi & tangguh untuk API publik open-source LRCLIB (https://lrclib.net).
 * - Case-insensitive penuh & normalisasi Unicode NFKC (mendukung Jepang, Korea, Mandarin, simbol fullwidth).
 * - Multi-strategi pencarian (exact /get -> fuzzy /search?q= -> structured track_name -> jembatan Romaji).
 * - Memprioritaskan lirik tersinkronisasi (.lrc) & versi Romaji/Alfabet bila tersedia.
 */
object LrcLibClient {

    private const val BASE_URL = "https://lrclib.net/api"
    private const val USER_AGENT = "Notara/5.3.0 (https://github.com/NakiriSenpai/Notara-Android)"

    private val fileExtRegex = Regex("\\.(mp3|flac|m4a|aac|wav|ogg|opus|wma)$", RegexOption.IGNORE_CASE)
    private val noiseBracketRegex = Regex(
        "[\\(\\[【「『][^\\)\\]】」』]*(official|video|music video|mv|pv|audio|lyric|lyrics|hd|hq|4k|320kbps|128kbps|mp3|ver\\.?|full|sub|eng|indo|romaji|tv size|short)[^\\)\\]】」』]*[\\)\\]】」』]",
        RegexOption.IGNORE_CASE
    )
    private val featRegex = Regex("\\b(feat\\.?|ft\\.?|featuring)\\b.*$", RegexOption.IGNORE_CASE)
    private val cjkSymbolsRegex = Regex("[『』「」【】《》〈〉（）()\\[\\]{}・〜~♪♫★☆♥♡!?！？.,;:\"'/\\\\|]+")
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
            .ifBlank { normalizeSearchText(track.title) }

        return CleanedTrackQuery(
            title = cleanTitle.ifBlank { normalizeSearchText(track.title) },
            artist = cleanArtist,
            combinedQuery = combined
        )
    }

    /**
     * Normalisasi ramah CJK & case-insensitive:
     * NFKC mengubah karakter fullwidth (ＡＢＣ　！？) & halfwidth katakana (ﾊｯﾋﾟｰ) ke bentuk standar,
     * lalu membersihkan tanda kurung/simbol CJK agar SQLite FTS di LRCLIB tidak gagal match.
     */
    fun normalizeSearchText(raw: String): String {
        val nfkc = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        return nfkc
            .replace(fileExtRegex, "")
            .replace(noiseBracketRegex, " ")
            .replace(cjkSymbolsRegex, " ")
            .replace("_", " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    private fun cleanString(raw: String): String {
        val nfkc = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        return nfkc
            .replace(fileExtRegex, "")
            .replace(noiseBracketRegex, " ")
            .replace(featRegex, "")
            .replace(cjkSymbolsRegex, " ")
            .replace("_", " ")
            .replace(multiSpaceRegex, " ")
            .trim()
    }

    /**
     * Pencarian otomatis multi-tahap untuk file lokal.
     * Memprioritaskan lirik tersinkronisasi (.lrc) dan versi Romaji/Alfabet bila preferRomaji = true.
     */
    suspend fun fetchBestLyricsForTrack(
        track: LocalTrack,
        preferRomaji: Boolean = true
    ): LrcLibCandidate? = withContext(Dispatchers.IO) {
        val cleaned = buildCleanQuery(track)
        val durationSec = (track.durationMs / 1000L).toInt().coerceAtLeast(0)
        val collected = LinkedHashMap<Long, LrcLibCandidate>()

        // Tahap 1: Exact match /api/get (jika artis tersedia)
        if (cleaned.artist.isNotBlank() && cleaned.title.isNotBlank()) {
            queryExactGet(cleaned.title, cleaned.artist, durationSec)?.let { exact ->
                collected[exact.id] = exact
                // Jika sudah dapat synced + (tidak butuh Romaji atau memang sudah Romaji/Latin), langsung return cepat!
                if (exact.hasSyncedLyrics && (!preferRomaji || exact.isRomajiOrLatin)) {
                    return@withContext exact
                }
            }
        }

        // Tahap 2: Structured search (track_name + artist_name) — sangat efektif untuk judul JP/KR/CN!
        if (cleaned.title.isNotBlank()) {
            val structParams = buildString {
                append("track_name=").append(enc(cleaned.title))
                if (cleaned.artist.isNotBlank()) append("&artist_name=").append(enc(cleaned.artist))
            }
            querySearchEndpoint("$BASE_URL/search?$structParams").forEach { collected[it.id] = it }
        }

        // Tahap 3: Fuzzy search gabungan (lowercase / normalized)
        if (collected.values.none { it.hasSyncedLyrics && (!preferRomaji || it.isRomajiOrLatin) }) {
            querySearchEndpoint("$BASE_URL/search?q=${enc(cleaned.combinedQuery.lowercase())}")
                .forEach { collected[it.id] = it }
        }

        // Tahap 4: Pencarian judul saja (sering berhasil jika nama artis beda ejaan Romaji vs Kanji/Hangul!)
        if (cleaned.title.isNotBlank() && cleaned.title != cleaned.combinedQuery) {
            if (collected.values.none { it.hasSyncedLyrics }) {
                querySearchEndpoint("$BASE_URL/search?track_name=${enc(cleaned.title)}")
                    .forEach { collected[it.id] = it }
                querySearchEndpoint("$BASE_URL/search?q=${enc(cleaned.title.lowercase())}")
                    .forEach { collected[it.id] = it }
            }
        }

        // Tahap 5: Jembatan CJK -> Romaji (bila judul lokal berhuruf Jepang/Korea/Mandarin)
        val hasCjk = LyricsRomanizer.containsNonLatinScript(cleaned.combinedQuery)
        if (hasCjk && collected.values.none { it.hasSyncedLyrics && (!preferRomaji || it.isRomajiOrLatin) }) {
            val romajiTitle = normalizeSearchText(LyricsRomanizer.romanizeForSearch(cleaned.title))
            val romajiCombined = normalizeSearchText(LyricsRomanizer.romanizeForSearch(cleaned.combinedQuery))
            if (romajiCombined.isNotBlank() && romajiCombined != cleaned.combinedQuery) {
                querySearchEndpoint("$BASE_URL/search?q=${enc(romajiCombined.lowercase())}")
                    .forEach { collected[it.id] = it }
            }
            if (romajiTitle.isNotBlank() && romajiTitle != romajiCombined && collected.values.none { it.hasSyncedLyrics && it.isRomajiOrLatin }) {
                querySearchEndpoint("$BASE_URL/search?q=${enc(romajiTitle.lowercase())}")
                    .forEach { collected[it.id] = it }
            }
        }

        // Tahap 6: Cari varian "romaji" secara eksplisit jika preferRomaji aktif & hasil belum ada yang Romaji
        if (preferRomaji && collected.values.none { it.hasSyncedLyrics && it.isRomajiOrLatin }) {
            val baseForRomaji = if (hasCjk) {
                normalizeSearchText(LyricsRomanizer.romanizeForSearch(cleaned.title))
            } else {
                cleaned.title
            }
            if (baseForRomaji.isNotBlank()) {
                querySearchEndpoint("$BASE_URL/search?q=${enc("${baseForRomaji.lowercase()} romaji")}")
                    .forEach { collected[it.id] = it }
            }
        }

        if (collected.isEmpty()) return@withContext null

        return@withContext collected.values
            .filter { it.bestLyricsText != null }
            .maxByOrNull { c -> scoreCandidate(c, cleaned, durationSec, preferRomaji) }
    }

    /**
     * Pencarian manual LRCLIB yang tidak sensitif huruf besar/kecil dan ramah judul Jepang/Korea/Mandarin.
     */
    suspend fun searchLyrics(
        query: String,
        preferRomaji: Boolean = true
    ): List<LrcLibCandidate> = withContext(Dispatchers.IO) {
        val raw = query.trim()
        if (raw.isEmpty()) return@withContext emptyList()

        val normalized = normalizeSearchText(raw)
        val lowerNormalized = normalized.lowercase()
        val collected = LinkedHashMap<Long, LrcLibCandidate>()

        // 1) Pencarian fuzzy utama (case-insensitive / normalized)
        querySearchEndpoint("$BASE_URL/search?q=${enc(lowerNormalized)}")
            .forEach { collected[it.id] = it }

        // 2) Structured track_name (sangat membantu untuk judul JP/KR/CN yang sering miss di ?q=)
        if (collected.size < 6) {
            querySearchEndpoint("$BASE_URL/search?track_name=${enc(normalized)}")
                .forEach { collected[it.id] = it }
        }

        // 3) Jika user mengetik "Artis - Judul", coba split menjadi track_name & artist_name (dua arah)
        val dashSep = listOf(" - ", " – ", " — ").firstOrNull { raw.contains(it) }
        if (dashSep != null) {
            val parts = raw.split(dashSep, limit = 2).map { normalizeSearchText(it) }
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                querySearchEndpoint("$BASE_URL/search?artist_name=${enc(parts[0])}&track_name=${enc(parts[1])}")
                    .forEach { collected[it.id] = it }
                querySearchEndpoint("$BASE_URL/search?track_name=${enc(parts[0])}&artist_name=${enc(parts[1])}")
                    .forEach { collected[it.id] = it }
            }
        }

        // 4) Jembatan CJK -> Romaji jika query berisi huruf Jepang / Korea / Mandarin
        if (LyricsRomanizer.containsNonLatinScript(normalized)) {
            val romajiQuery = normalizeSearchText(LyricsRomanizer.romanizeForSearch(normalized)).lowercase()
            if (romajiQuery.isNotBlank() && romajiQuery != lowerNormalized) {
                querySearchEndpoint("$BASE_URL/search?q=${enc(romajiQuery)}")
                    .forEach { collected[it.id] = it }
            }
        }

        // 5) Fallback kata kunci pendek jika query panjang (> 2 kata) belum memberi hasil
        if (collected.isEmpty()) {
            val words = lowerNormalized.split(" ").filter { it.length >= 2 }
            if (words.size >= 3) {
                val firstTwo = words.take(2).joinToString(" ")
                val lastTwo = words.takeLast(2).joinToString(" ")
                querySearchEndpoint("$BASE_URL/search?q=${enc(firstTwo)}").forEach { collected[it.id] = it }
                if (lastTwo != firstTwo) {
                    querySearchEndpoint("$BASE_URL/search?q=${enc(lastTwo)}").forEach { collected[it.id] = it }
                }
            }
        }

        // 6) Jika preferRomaji aktif dan belum ada versi Romaji, tambahkan query "... romaji"
        if (preferRomaji && collected.values.none { it.hasSyncedLyrics && it.isRomajiOrLatin } && !lowerNormalized.contains("romaji")) {
            val base = if (LyricsRomanizer.containsNonLatinScript(normalized)) {
                normalizeSearchText(LyricsRomanizer.romanizeForSearch(normalized)).lowercase()
            } else {
                lowerNormalized
            }
            if (base.isNotBlank()) {
                querySearchEndpoint("$BASE_URL/search?q=${enc("$base romaji")}")
                    .forEach { collected[it.id] = it }
            }
        }

        val cleanedQuery = CleanedTrackQuery(title = normalized, artist = "", combinedQuery = normalized)
        return@withContext collected.values
            .filter { it.bestLyricsText != null }
            .sortedByDescending { c -> scoreCandidate(c, cleanedQuery, 0, preferRomaji) }
            .take(25)
    }

    private fun queryExactGet(title: String, artist: String, durationSec: Int): LrcLibCandidate? {
        return runCatching {
            val params = buildString {
                append("track_name=").append(enc(title))
                append("&artist_name=").append(enc(artist))
                if (durationSec > 0) append("&duration=").append(durationSec)
            }
            val body = httpGet("$BASE_URL/get?$params") ?: return@runCatching null
            parseCandidate(JSONObject(body))
        }.getOrNull()
    }

    private fun querySearchEndpoint(url: String): List<LrcLibCandidate> {
        return runCatching {
            val body = httpGet(url) ?: return@runCatching emptyList()
            val arr = JSONArray(body)
            val list = ArrayList<LrcLibCandidate>(minOf(arr.length(), 15))
            for (i in 0 until minOf(arr.length(), 15)) {
                val obj = arr.optJSONObject(i) ?: continue
                val parsed = parseCandidate(obj)
                if (parsed.bestLyricsText != null) list.add(parsed)
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun scoreCandidate(
        candidate: LrcLibCandidate,
        query: CleanedTrackQuery,
        targetDurationSec: Int,
        preferRomaji: Boolean
    ): Int {
        var score = 0
        if (candidate.hasSyncedLyrics) score += 1000
        if (preferRomaji && candidate.isRomajiOrLatin) score += 450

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

        val candArtist = normalizeSearchText(candidate.artistName).lowercase()
        val candTitle = normalizeSearchText(candidate.trackName).lowercase()
        val qArtist = normalizeSearchText(query.artist).lowercase()
        val qTitle = normalizeSearchText(query.title).lowercase()

        if (qArtist.isNotBlank() && candArtist.contains(qArtist)) score += 180
        if (qTitle.isNotBlank() && candTitle.contains(qTitle)) score += 200
        else if (qTitle.isNotBlank() && qTitle.contains(candTitle) && candTitle.length >= 2) score += 120

        // Cocokkan juga token individu (case-insensitive)
        val tokens = normalizeSearchText(query.combinedQuery).lowercase().split(" ").filter { it.length >= 2 }
        if (tokens.isNotEmpty()) {
            val combinedCand = "$candTitle $candArtist"
            val matchedTokens = tokens.count { combinedCand.contains(it) }
            score += matchedTokens * 35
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
            connectTimeout = 7000
            readTimeout = 7000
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
