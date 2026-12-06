package com.notara.player.data

import android.icu.text.Transliterator
import android.os.Build
import com.atilika.kuromoji.ipadic.Tokenizer
import java.text.Normalizer

enum class LyricsScriptType {
    LATIN,
    JAPANESE,
    KOREAN,
    CHINESE,
    OTHER_NON_LATIN
}

/**
 * Mesin konversi lirik non-alfabet (Jepang Kanji/Kana -> Romaji Hepburn akurat via Kuromoji,
 * Korea Hangul -> Romanisasi, Mandarin/Cina -> Pinyin, aksara lain -> Latin) secara 100% offline.
 * Kuromoji di-inisialisasi secara lazy (hanya saat ada lirik Jepang) agar startup aplikasi tetap 0ms.
 */
object LyricsRomanizer {

    private val kuromojiTokenizer: Tokenizer? by lazy {
        runCatching { Tokenizer() }.getOrNull()
    }

    private val icuHangulLatin: Transliterator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { Transliterator.getInstance("Hangul-Latin; Latin-ASCII") }.getOrNull()
        } else null
    }

    private val icuHanLatin: Transliterator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { Transliterator.getInstance("Han-Latin; Latin-ASCII") }.getOrNull()
        } else null
    }

    private val icuAnyLatin: Transliterator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { Transliterator.getInstance("Any-Latin; Latin-ASCII") }.getOrNull()
        } else null
    }

    private val multiSpaceRegex = Regex("\\s{2,}")
    private val diacriticRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun containsNonLatinScript(text: String): Boolean {
        for (ch in text) {
            if (isHiragana(ch) || isKatakana(ch) || isHangul(ch) || isCjkIdeograph(ch)) return true
            if (ch.code > 0x024F && Character.isLetter(ch)) return true
        }
        return false
    }

    /**
     * Mengecek apakah sebagian besar teks lirik sudah dalam huruf alfabet / Romaji.
     * Dipakai untuk memprioritaskan hasil Romaji di pencarian & auto-sync LRCLIB.
     */
    fun isMostlyLatinLyrics(lyricsText: String): Boolean {
        var latinCount = 0
        var nonLatinCount = 0
        for (ch in lyricsText) {
            if (!Character.isLetter(ch)) continue
            if (ch.code <= 0x024F) latinCount++ else nonLatinCount++
        }
        val total = latinCount + nonLatinCount
        if (total == 0) return false
        return latinCount.toFloat() / total.toFloat() >= 0.78f
    }

    fun detectScript(text: String): LyricsScriptType {
        var hasKana = false
        var hasHangul = false
        var hasHan = false
        var hasOtherNonLatin = false

        for (ch in text) {
            when {
                isHiragana(ch) || isKatakana(ch) -> hasKana = true
                isHangul(ch) -> hasHangul = true
                isCjkIdeograph(ch) -> hasHan = true
                ch.code > 0x024F && Character.isLetter(ch) -> hasOtherNonLatin = true
            }
        }

        return when {
            hasKana -> LyricsScriptType.JAPANESE
            hasHangul -> LyricsScriptType.KOREAN
            hasHan -> LyricsScriptType.CHINESE
            hasOtherNonLatin -> LyricsScriptType.OTHER_NON_LATIN
            else -> LyricsScriptType.LATIN
        }
    }

    /**
     * Mengonversi 1 baris lirik ke huruf alfabet (Romaji untuk Jepang, Romanisasi untuk Korea,
     * Pinyin untuk Mandarin). Mengembalikan string asli jika memang sudah alfabet.
     */
    fun romanizeLine(line: String, scriptHint: LyricsScriptType? = null): String {
        val trimmed = line.trim()
        if (trimmed.isEmpty() || !containsNonLatinScript(trimmed)) return trimmed

        val detected = scriptHint ?: detectScript(trimmed)
        val raw = when (detected) {
            LyricsScriptType.JAPANESE -> japaneseToRomaji(trimmed)
            LyricsScriptType.KOREAN -> koreanToLatin(trimmed)
            LyricsScriptType.CHINESE -> chineseToPinyin(trimmed)
            LyricsScriptType.OTHER_NON_LATIN -> anyToLatin(trimmed)
            LyricsScriptType.LATIN -> trimmed
        }

        return postCleanAscii(raw).ifBlank { trimmed }
    }

    /**
     * Helper untuk mengubah kata kunci pencarian CJK (mis. "ハッピーエンド" atau "밤양갱")
     * menjadi versi alfabet/Romaji agar bisa ikut dicari di LRCLIB.
     */
    fun romanizeForSearch(query: String): String {
        if (!containsNonLatinScript(query)) return query
        return romanizeLine(query)
    }

    private fun japaneseToRomaji(text: String): String {
        val tokenizer = kuromojiTokenizer
        if (tokenizer != null) {
            val tokens = runCatching { tokenizer.tokenize(text) }.getOrNull()
            if (!tokens.isNullOrEmpty()) {
                val sb = StringBuilder()
                for (token in tokens) {
                    val surface = token.surface ?: ""
                    if (surface.isBlank()) continue

                    val pos = token.partOfSpeechLevel1 ?: ""
                    // Penyesuaian partikel bahasa Jepang yang bunyinya khas (は -> wa, へ -> e, を -> o)
                    val kanaSource = when {
                        surface == "は" && pos == "助詞" -> "ワ"
                        surface == "へ" && pos == "助詞" -> "エ"
                        surface == "を" && pos == "助詞" -> "オ"
                        else -> {
                            val reading = token.reading?.takeIf { it.isNotBlank() && it != "*" }
                            reading ?: surface
                        }
                    }

                    val piece = if (containsNonLatinScript(kanaSource)) {
                        val converted = kanaToHepburnRomaji(kanaSource)
                        if (containsNonLatinScript(converted)) anyToLatin(converted) else converted
                    } else {
                        kanaSource
                    }

                    val cleanPiece = piece.trim()
                    if (cleanPiece.isNotEmpty()) {
                        val isPunct = cleanPiece.length == 1 && !cleanPiece[0].isLetterOrDigit()
                        if (sb.isNotEmpty() && !isPunct && sb.last() != ' ') {
                            sb.append(' ')
                        }
                        sb.append(cleanPiece)
                    }
                }
                val result = sb.toString().trim()
                if (result.isNotEmpty()) return result
            }
        }

        // Fallback jika Kuromoji tidak tersedia
        val kanaPass = kanaToHepburnRomaji(text)
        return if (containsNonLatinScript(kanaPass)) anyToLatin(kanaPass) else kanaPass
    }

    private fun koreanToLatin(text: String): String {
        val icu = icuHangulLatin
        if (icu != null) {
            val out = runCatching { icu.transliterate(text) }.getOrNull()
            if (!out.isNullOrBlank()) return out
        }
        return hangulAlgorithmicRomanize(text)
    }

    private fun chineseToPinyin(text: String): String {
        val icu = icuHanLatin
        if (icu != null) {
            val out = runCatching { icu.transliterate(text) }.getOrNull()
            if (!out.isNullOrBlank()) return out
        }
        return anyToLatin(text)
    }

    private fun anyToLatin(text: String): String {
        val icu = icuAnyLatin
        if (icu != null) {
            val out = runCatching { icu.transliterate(text) }.getOrNull()
            if (!out.isNullOrBlank()) return out
        }
        return text
    }

    private fun postCleanAscii(raw: String): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(diacriticRegex, "")
            .replace("　", " ")
            .replace("、", ", ")
            .replace("。", ". ")
            .replace("「", "\"")
            .replace("」", "\"")
            .replace("『", "\"")
            .replace("』", "\"")
            .replace(multiSpaceRegex, " ")
            .replace(" ,", ",")
            .replace(" .", ".")
            .replace(" !", "!")
            .replace(" ?", "?")
            .trim()
        return normalized
    }

    /**
     * Konverter lengkap Hiragana & Katakana -> Romaji Hepburn (termasuk sokuon っ/ッ,
     * vokal panjang ー, dan gabungan yoon seperti キャ/シュ/チョ/ティ/ファ).
     */
    private fun kanaToHepburnRomaji(input: String): String {
        // Normalisasi seluruh Hiragana ke Katakana agar satu tabel lengkap menangani keduanya
        val kata = buildString(input.length) {
            for (ch in input) {
                if (ch in '\u3041'..'\u3096') {
                    append((ch.code + 0x60).toChar())
                } else {
                    append(ch)
                }
            }
        }

        val out = StringBuilder(kata.length * 2)
        var i = 0
        var doubleNextConsonant = false

        while (i < kata.length) {
            val ch = kata[i]

            // Sokuon (ッ): menggandakan konsonan berikutnya
            if (ch == 'ッ') {
                doubleNextConsonant = true
                i++
                continue
            }

            // Vokal panjang (ー): perpanjang huruf vokal terakhir
            if (ch == 'ー') {
                if (out.isNotEmpty()) {
                    val last = out.last().lowercaseChar()
                    if (last in "aeiou") out.append(last)
                }
                i++
                continue
            }

            // Cek 2-karakter (digraph / yoon) terlebih dahulu
            val two = if (i + 1 < kata.length) kata.substring(i, i + 2) else null
            val mappedTwo = if (two != null) KATA_DIGRAPHS[two] else null

            val romaji = if (mappedTwo != null) {
                i += 2
                mappedTwo
            } else {
                i += 1
                KATA_SINGLE[ch] ?: ch.toString()
            }

            if (doubleNextConsonant && romaji.isNotEmpty()) {
                val first = romaji[0].lowercaseChar()
                if (first in 'a'..'z' && first !in "aeiou") {
                    out.append(if (romaji.startsWith("ch")) 't' else first)
                }
                doubleNextConsonant = false
            }

            out.append(romaji)
        }

        return out.toString()
    }

    /**
     * Fallback Romanisasi Hangul berbasis dekomposisi Unicode (dipakai di Android 9 / API 28).
     */
    private fun hangulAlgorithmicRomanize(input: String): String {
        val initials = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
        val medials = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
        val finals = arrayOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "p", "l", "t", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")

        val sb = StringBuilder(input.length * 3)
        for (ch in input) {
            val code = ch.code
            if (code in 0xAC00..0xD7A3) {
                val idx = code - 0xAC00
                val lead = idx / 588
                val vowel = (idx % 588) / 28
                val tail = idx % 28
                sb.append(initials[lead]).append(medials[vowel]).append(finals[tail])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isHiragana(ch: Char): Boolean = ch in '\u3040'..'\u309F'
    private fun isKatakana(ch: Char): Boolean = ch in '\u30A0'..'\u30FF' || ch in '\uFF66'..'\uFF9F'
    private fun isHangul(ch: Char): Boolean = ch in '\uAC00'..'\uD7A3' || ch in '\u1100'..'\u11FF' || ch in '\u3130'..'\u318F'
    private fun isCjkIdeograph(ch: Char): Boolean = ch in '\u4E00'..'\u9FFF' || ch in '\u3400'..'\u4DBF'

    private val KATA_DIGRAPHS = mapOf(
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo",
        "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "シャ" to "sha", "シュ" to "shu", "ショ" to "sho", "シェ" to "she",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo", "ジェ" to "je",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho", "チェ" to "che",
        "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo",
        "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo",
        "ファ" to "fa", "フィ" to "fi", "フェ" to "fe", "フォ" to "fo",
        "ティ" to "ti", "ディ" to "di", "トゥ" to "tu", "ドゥ" to "du",
        "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo",
        "ヴァ" to "va", "ヴィ" to "vi", "ヴェ" to "ve", "ヴォ" to "vo",
        "ツァ" to "tsa", "ツィ" to "tsi", "ツェ" to "tse", "ツォ" to "tso"
    )

    private val KATA_SINGLE = mapOf(
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o",
        'ァ' to "a", 'ィ' to "i", 'ゥ' to "u", 'ェ' to "e", 'ォ' to "o",
        'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go",
        'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so",
        'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo",
        'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ダ' to "da", 'ヂ' to "ji", 'ヅ' to "zu", 'デ' to "de", 'ド' to "do",
        'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no",
        'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho",
        'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po",
        'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo",
        'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo",
        'ャ' to "ya", 'ュ' to "yu", 'ョ' to "yo",
        'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro",
        'ワ' to "wa", 'ヰ' to "i", 'ヱ' to "e", 'ヲ' to "o", 'ン' to "n",
        'ヴ' to "vu"
    )
}
