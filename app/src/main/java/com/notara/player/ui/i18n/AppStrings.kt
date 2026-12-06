package com.notara.player.ui.i18n

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.notara.player.data.model.EqPreset
import com.notara.player.data.model.ReverbOption
import com.notara.player.ui.theme.AppThemePreset

enum class AppLanguage(val code: String, val nativeName: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English"),
    KOREAN("ko", "한국어"),
    JAPANESE("ja", "日本語")
}

object LanguagePreferences {
    private const val PREFS = "notara_lang_prefs"
    private const val KEY = "selected_lang"

    fun load(context: Context): AppLanguage {
        val code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, AppLanguage.INDONESIAN.code)
        return AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.INDONESIAN
    }

    fun save(context: Context, lang: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, lang.code)
            .apply()
    }
}

@Immutable
data class NotaraStrings(
    // Navigation & Common
    val navHome: String,
    val navSearch: String,
    val allSongs: String,
    val playlists: String,
    val allFolder: String,
    val favorites: String,
    val shuffle: String,
    val playBtn: String,
    val exploreLabel: String,
    val collectionsEyebrow: String,
    val recentSessionsEyebrow: String,
    val recentlyPlayedTitle: String,
    val nowPlayingEyebrow: String,
    val resumeSessionEyebrow: String,
    val offlineAudioTracks: (Int) -> String,
    val tracksUpperCount: (Int) -> String,
    val localAudioCount: (Int) -> String,
    val searchPlaceholder: String,
    val noAudioFound: String,
    val activeTrackBadge: (Int) -> String,
    val jumpToTrackPill: (Int) -> String,
    val sortNewest: String,
    val sortTitleAz: String,
    val sortDurationDesc: String,
    val sortFavoritesFirst: String,
    val playNextMenu: String,
    val removeFromPlaylist: String,
    val searchInPlaylistHint: (String) -> String,
    val noMatchingSearch: String,

    // Playlists & Covers
    val createPlaylist: String,
    val createPlaylistTitle: String,
    val playlistNameLabel: String,
    val playlistNameHint: String,
    val addPhotoBtn: String,
    val createBtn: String,
    val cancelBtn: String,
    val saveBtn: String,
    val closeBtn: String,
    val emptyPlaylists: String,
    val songsCount: (Int) -> String,
    val playPlaylist: String,
    val changePlaylistPhoto: String,
    val emptyPlaylistDetail: String,
    val addToPlaylist: String,
    val changeTrackPhoto: String,
    val resetTrackPhoto: String,
    val renamePlaylist: String,
    val deletePlaylist: String,
    val noPlaylistYet: String,
    val duplicateTitle: String,
    val duplicateBody: (String, String) -> String,
    val okBtn: String,

    // Edit ID3 Tag Dialog
    val editTagTitle: String,
    val editTagHint: String,
    val songTitleLabel: String,
    val artistNameLabel: String,
    val writePermissionCancelled: String,

    // Player, Pins, Queue & Lyrics
    val nowPlaying: String,
    val effectsBtn: String,
    val notesTab: String,
    val lyricsTab: String,
    val pinBtn: String,
    val pinsCount: (Int) -> String,
    val noPinsHint: String,
    val noPinDescHint: String,
    val tapCoverReturnNotes: String,
    val addPinDialogTitle: String,
    val editPinDialogTitle: String,
    val pinTitleLabel: String,
    val pinTitleHint: String,
    val pinDescLabel: String,
    val pinDescHint: String,
    val upNextEyebrow: (Int) -> String,
    val queueTitle: String,
    val editBtn: String,
    val importLrcBtn: String,
    val stampTimeBtn: String,
    val noLyricsHint: String,
    val editLyricsTitle: String,
    val editLyricsHint: String,
    val importMarkersJson: String,
    val exportMarkersJson: String,
    val searchBtnShort: String,
    val fetchingLyricsText: String,
    val autoLrcLibBtn: String,
    val manualSearchBtn: String,
    val searchLyricsSheetEyebrow: String,
    val searchLyricsSheetTitle: String,
    val searchLyricsSheetSub: String,
    val searchLyricsPlaceholder: String,
    val searchLyricsEmptyHint: String,
    val badgeSynced: String,
    val badgePlain: String,
    val badgeRomaji: String,
    val badgeAutoAbc: String,
    val originalScriptChip: String,

    // Settings, Theme, Language, Sleep Timer, Backup
    val settingsTitle: String,
    val autoSyncOnBadge: String,
    val syncingBadge: String,
    val themeCardEyebrow: String,
    val languageCardEyebrow: String,
    val chooseThemeTitle: String,
    val chooseThemeSub: String,
    val chooseLanguageTitle: String,
    val autoLyricsTitle: String,
    val autoLyricsDesc: String,
    val romanizeLyricsTitle: String,
    val romanizeLyricsDesc: String,
    val sleepTimerTitle: String,
    val sleepTimerOff: String,
    val sleepTimerDesc: String,
    val minDurationTitle: String,
    val minDurationDesc: String,
    val hideFoldersTitle: (Int, Int) -> String,
    val collapseLabel: String,
    val showAllLabel: String,
    val backupSectionTitle: String,
    val backupSectionDesc: String,
    val backupBtn: String,
    val restoreBtn: String,
    val manualRescanBtn: String,

    // Audio Effects DSP Console
    val dspConsoleEyebrow: String,
    val effectsTitle: String,
    val resetBtn: String,
    val volumeBooster: String,
    val volumeBoostActiveSub: String,
    val volumeNominalSub: String,
    val boostWarning: String,
    val limiterLabel: String,
    val speedLabel: String,
    val pitchLabel: String,
    val skipSilenceLabel: String,
    val eqLabel: String,
    val eqBypassLabel: String,
    val bassBoostLabel: String,
    val reverbLabel: String,

    // Permissions & Metadata fallbacks
    val permissionBody: String,
    val allowAudioBtn: String,
    val unknownArtist: String,
    val mainStorageFolder: String,
    val rescanStarted: String,

    // Status & Toast messages (ViewModel)
    val syncAddedAndRemoved: (Int, Int) -> String,
    val syncAdded: (Int) -> String,
    val syncRemoved: (Int) -> String,
    val syncCompletedCount: (Int) -> String,
    val playNextStatus: (String) -> String,
    val sleepTimerDisabledStatus: String,
    val sleepTimerSetStatus: (Int) -> String,
    val sleepTimerDoneStatus: String,
    val repeatPlaylistStatus: String,
    val repeatOneStatus: String,
    val repeatOffStatus: String,
    val tagSavedToFileStatus: String,
    val tagUpdatedMediaStoreStatus: String,
    val romajiEnabledStatus: String,
    val originalScriptStatus: String,
    val lyricsFoundRomajiSynced: String,
    val lyricsFoundSyncedAutoRomaji: String,
    val lyricsFoundPlain: String,
    val lyricsAutoNotFound: String,
    val lyricsSearchNotFound: (String) -> String,
    val lyricsSearchNetworkError: String,
    val lyricsSavedSyncedOffline: String,
    val lyricsSavedOffline: String,
    val lyricsOffsetShifted: (String) -> String,
    val backupRestoredStatus: String,
    val backupInvalidStatus: String,

    // Localized Enum Labels
    val themeName: (AppThemePreset) -> String,
    val themeSubtitle: (AppThemePreset) -> String,
    val eqPresetLabel: (EqPreset) -> String,
    val reverbOptionLabel: (ReverbOption) -> String
) {
    fun displayArtist(rawArtist: String): String {
        val norm = rawArtist.trim().lowercase()
        return if (norm.isEmpty() || norm == "<unknown>" || norm == "unknown artist" || norm == "artis tidak diketahui") {
            unknownArtist
        } else rawArtist
    }

    fun displayFolder(rawFolder: String): String {
        return if (rawFolder == "Penyimpanan Utama") mainStorageFolder else rawFolder
    }
}

fun stringsFor(lang: AppLanguage): NotaraStrings = when (lang) {
    AppLanguage.INDONESIAN -> NotaraStrings(
        navHome = "Beranda",
        navSearch = "Cari",
        allSongs = "Semua Lagu",
        playlists = "Playlist",
        allFolder = "Semua",
        favorites = "Favorit",
        shuffle = "Acak",
        playBtn = "Putar",
        exploreLabel = "JELAJAHI",
        collectionsEyebrow = "KOLEKSI PILIHAN",
        recentSessionsEyebrow = "BARU DIPUTAR",
        recentlyPlayedTitle = "Terakhir Diputar",
        nowPlayingEyebrow = "SEDANG DIPUTAR",
        resumeSessionEyebrow = "LANJUTKAN SESI",
        offlineAudioTracks = { "AUDIO LOKAL · $it LAGU" },
        tracksUpperCount = { "$it LAGU" },
        localAudioCount = { "$it audio lokal" },
        searchPlaceholder = "Cari judul, artis, atau folder...",
        noAudioFound = "Belum ada file audio lokal ditemukan.",
        activeTrackBadge = { "#$it AKTIF" },
        jumpToTrackPill = { "Ke #$it" },
        sortNewest = "Terbaru",
        sortTitleAz = "Judul A - Z",
        sortDurationDesc = "Durasi Terpanjang",
        sortFavoritesFirst = "Favorit Dulu",
        playNextMenu = "Putar Berikutnya",
        removeFromPlaylist = "Hapus dari Playlist",
        searchInPlaylistHint = { "Cari dalam $it..." },
        noMatchingSearch = "Tidak ada lagu yang cocok dengan pencarian.",
        createPlaylist = "Buat Playlist Baru",
        createPlaylistTitle = "Buat Playlist Baru",
        playlistNameLabel = "Nama playlist",
        playlistNameHint = "Misal: Belajar Malam / Lo-Fi",
        addPhotoBtn = "+ Foto",
        createBtn = "Buat",
        cancelBtn = "Batal",
        saveBtn = "Simpan",
        closeBtn = "Tutup",
        emptyPlaylists = "Belum ada playlist. Buat playlist pertamamu dan pasang foto ikon favorit!",
        songsCount = { "$it lagu" },
        playPlaylist = "Putar Playlist",
        changePlaylistPhoto = "Ubah Foto",
        emptyPlaylistDetail = "Playlist masih kosong. Ketuk titik tiga pada lagu di Semua Lagu untuk menambahkannya.",
        addToPlaylist = "Tambah ke Playlist",
        changeTrackPhoto = "Ubah Foto Icon Musik",
        resetTrackPhoto = "Reset Foto Bawaan",
        renamePlaylist = "Ganti Nama",
        deletePlaylist = "Hapus Playlist",
        noPlaylistYet = "Belum ada playlist. Buat dulu di tab Playlist.",
        duplicateTitle = "Lagu Sudah Ada",
        duplicateBody = { song, pl -> "'$song' sudah ada di dalam playlist '$pl'." },
        okBtn = "Mengerti",
        editTagTitle = "Edit Judul & Artis (File Asli)",
        editTagHint = "Perubahan akan ditulis langsung ke tag file audio asli dan MediaStore Android.",
        songTitleLabel = "Judul Lagu",
        artistNameLabel = "Nama Artis",
        writePermissionCancelled = "Izin ubah file asli dibatalkan",
        nowPlaying = "Sedang Diputar",
        effectsBtn = "Efek",
        notesTab = "Catatan",
        lyricsTab = "Lirik",
        pinBtn = "Pin",
        pinsCount = { "$it pin" },
        noPinsHint = "Belum ada pin. Ketuk '+ Pin' untuk menandai detik penting.",
        noPinDescHint = "Belum ada deskripsi untuk pin ini. Ketuk ikon pensil untuk menambahkan catatan.",
        tapCoverReturnNotes = "Ketuk sampul untuk kembali ke deskripsi pin",
        addPinDialogTitle = "Tambah Pin Detik",
        editPinDialogTitle = "Edit Pin",
        pinTitleLabel = "Judul Pin (muncul di daftar bawah)",
        pinTitleHint = "Misal: Bagian Reff / Dialog 1",
        pinDescLabel = "Deskripsi Pin (muncul di kotak atas)",
        pinDescHint = "Tulis catatan atau penjelasan bagian ini...",
        upNextEyebrow = { "BERIKUTNYA · $it LAGU" },
        queueTitle = "Antrean Putar",
        editBtn = "Edit",
        importLrcBtn = "Impor LRC",
        stampTimeBtn = "Cap Detik",
        noLyricsHint = "Belum ada lirik. Ketuk 'Auto LRCLIB', 'Cari Manual', atau 'Edit'.",
        editLyricsTitle = "Edit / Tempel Lirik",
        editLyricsHint = "Tempel teks biasa atau format LRC/SRT. Aktifkan ikon Sync untuk menyinkronkan detik.",
        importMarkersJson = "Impor Penanda JSON",
        exportMarkersJson = "Ekspor Penanda JSON",
        searchBtnShort = "Cari",
        fetchingLyricsText = "Mencari lirik sinkron di LRCLIB...",
        autoLrcLibBtn = "Auto LRCLIB",
        manualSearchBtn = "Cari Manual",
        searchLyricsSheetEyebrow = "LRCLIB · PENCARIAN ROMAJI & MULTIBAHASA",
        searchLyricsSheetTitle = "Cari Lirik Sinkron",
        searchLyricsSheetSub = "Bebas huruf besar/kecil · mendukung Jepang, Korea, Mandarin & otomatis konversi ke Romaji.",
        searchLyricsPlaceholder = "Ketik judul / artis (mis. back number Happy End)",
        searchLyricsEmptyHint = "Ketik judul lagu atau artis lalu tekan ikon cari.",
        badgeSynced = "SINKRON",
        badgePlain = "TEKS",
        badgeRomaji = "ROMAJI",
        badgeAutoAbc = "AUTO→ABC",
        originalScriptChip = "ASLI",
        settingsTitle = "Pengaturan Notara",
        autoSyncOnBadge = "AUTO-SYNC AKTIF",
        syncingBadge = "MENYINKRONKAN...",
        themeCardEyebrow = "TEMA",
        languageCardEyebrow = "BAHASA",
        chooseThemeTitle = "Pilih Tema Notara",
        chooseThemeSub = "Ringan 60fps tanpa efek blur berat.",
        chooseLanguageTitle = "Pilih Bahasa",
        autoLyricsTitle = "Auto-Lirik Sinkron (LRCLIB)",
        autoLyricsDesc = "Otomatis ambil lirik berjalan (.lrc) dengan prioritas Romaji lalu simpan offline.",
        romanizeLyricsTitle = "Konversi Lirik ke Alfabet (Romaji)",
        romanizeLyricsDesc = "Otomatis ubah lirik Jepang (Kanji/Kana → Romaji), Korea, & Mandarin ke alfabet.",
        sleepTimerTitle = "Sleep Timer",
        sleepTimerOff = "Mati",
        sleepTimerDesc = "Otomatis mengecilkan volume halus (fade-out) lalu menjeda musik.",
        minDurationTitle = "Filter Durasi Minimum Audio",
        minDurationDesc = "Sembunyikan rekaman pendek atau nada notifikasi di bawah durasi ini.",
        hideFoldersTitle = { hidden, total -> "Sembunyikan Folder ($hidden/$total)" },
        collapseLabel = "Ringkas",
        showAllLabel = "Lihat semua",
        backupSectionTitle = "Backup & Restore Penuh (1 File)",
        backupSectionDesc = "Simpan seluruh playlist, favorit, pin + deskripsi, transkrip, dan filter folder ke 1 file JSON.",
        backupBtn = "Backup",
        restoreBtn = "Restore",
        manualRescanBtn = "Pindai Ulang Manual",
        dspConsoleEyebrow = "MESIN DSP · KONSOL STUDIO",
        effectsTitle = "Efek Audio & Volume Boost",
        resetBtn = "Reset",
        volumeBooster = "Volume Booster (0% - 200%)",
        volumeBoostActiveSub = "LoudnessEnhancer + Limiter Aktif",
        volumeNominalSub = "Output Standar",
        boostWarning = "Boost di atas 130% aktif. Pastikan Limiter menyala agar suara tidak pecah.",
        limiterLabel = "Limiter Anti-Clipping (Android 9+)",
        speedLabel = "Kecepatan Putar (Speed)",
        pitchLabel = "Nada Suara (Pitch)",
        skipSilenceLabel = "Lewati Bagian Hening",
        eqLabel = "Equalizer 5-Band",
        eqBypassLabel = "NONAKTIF",
        bassBoostLabel = "Bass Boost",
        reverbLabel = "Efek Ruang (Reverb)",
        permissionBody = "Notara memerlukan izin akses audio lokal untuk memindai dan memutar musik di perangkat Anda.",
        allowAudioBtn = "Izinkan Akses Audio",
        unknownArtist = "Artis Tidak Diketahui",
        mainStorageFolder = "Penyimpanan Utama",
        rescanStarted = "Memindai audio baru di latar belakang...",
        syncAddedAndRemoved = { a, r -> "+$a baru, -$r dihapus" },
        syncAdded = { "+$it lagu baru disinkronkan" },
        syncRemoved = { "$it file dihapus disinkronkan" },
        syncCompletedCount = { "$it audio lokal disinkronkan" },
        playNextStatus = { "Putar berikutnya: $it" },
        sleepTimerDisabledStatus = "Sleep Timer dimatikan",
        sleepTimerSetStatus = { "Sleep Timer: $it menit" },
        sleepTimerDoneStatus = "Sleep Timer selesai — audio dijeda",
        repeatPlaylistStatus = "Ulangi Playlist",
        repeatOneStatus = "Ulangi 1 Lagu",
        repeatOffStatus = "Ulangi Mati",
        tagSavedToFileStatus = "Judul & artis disimpan ke file asli",
        tagUpdatedMediaStoreStatus = "Judul & artis diperbarui di MediaStore",
        romajiEnabledStatus = "Lirik Romaji / Alfabet aktif",
        originalScriptStatus = "Menampilkan aksara asli",
        lyricsFoundRomajiSynced = "Lirik Romaji sinkron ditemukan",
        lyricsFoundSyncedAutoRomaji = "Lirik sinkron ditemukan (auto-Romaji)",
        lyricsFoundPlain = "Lirik teks ditemukan (LRCLIB)",
        lyricsAutoNotFound = "Lirik otomatis belum ketemu — coba Cari Manual",
        lyricsSearchNotFound = { "Lirik tidak ditemukan untuk \"$it\". Coba ketik judul saja atau versi Romaji/Inggris." },
        lyricsSearchNetworkError = "Gagal terhubung ke LRCLIB. Periksa koneksi internet.",
        lyricsSavedSyncedOffline = "Lirik sinkron tersimpan offline",
        lyricsSavedOffline = "Lirik tersimpan offline",
        lyricsOffsetShifted = { "Timing lirik digeser $it" },
        backupRestoredStatus = "Backup berhasil dipulihkan!",
        backupInvalidStatus = "File backup tidak valid",
        themeName = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "Tokyo Midnight"
                AppThemePreset.SEOUL_CREAM -> "Seoul Cream"
                AppThemePreset.MATCHA_MILK -> "Matcha Milk"
                AppThemePreset.SAKURA_DUSK -> "Sakura Dusk"
                AppThemePreset.PURE_OLED -> "Pure OLED"
                AppThemePreset.DYNAMIC_COVER -> "Dinamis Sampul"
            }
        },
        themeSubtitle = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "Obsidian akustik & amber hangat"
                AppThemePreset.SEOUL_CREAM -> "Kertas krem, matcha & terakota"
                AppThemePreset.MATCHA_MILK -> "Hijau sage lembut & menenangkan"
                AppThemePreset.SAKURA_DUSK -> "Obsidian hangat & aksen sakura"
                AppThemePreset.PURE_OLED -> "Hitam pekat hemat baterai"
                AppThemePreset.DYNAMIC_COVER -> "Mengikuti warna sampul lagu"
            }
        },
        eqPresetLabel = { preset ->
            when (preset) {
                EqPreset.FLAT -> "Flat"
                EqPreset.VOCAL -> "Vokal Jernih"
                EqPreset.PODCAST -> "Podcast / Belajar"
                EqPreset.BASS_BOOST -> "Bass Mantap"
                EqPreset.TREBLE -> "Treble Cerah"
                EqPreset.CUSTOM -> "Kustom"
            }
        },
        reverbOptionLabel = { opt ->
            when (opt) {
                ReverbOption.NONE -> "Mati"
                ReverbOption.SMALL_ROOM -> "Ruang Kecil"
                ReverbOption.MEDIUM_ROOM -> "Ruang Sedang"
                ReverbOption.LARGE_HALL -> "Aula Besar"
                ReverbOption.PLATE -> "Studio Plate"
            }
        }
    )

    AppLanguage.ENGLISH -> NotaraStrings(
        navHome = "Home",
        navSearch = "Search",
        allSongs = "All Songs",
        playlists = "Playlists",
        allFolder = "All",
        favorites = "Favorites",
        shuffle = "Shuffle",
        playBtn = "Play",
        exploreLabel = "EXPLORE",
        collectionsEyebrow = "CURATED COLLECTIONS",
        recentSessionsEyebrow = "RECENT SESSIONS",
        recentlyPlayedTitle = "Recently Played",
        nowPlayingEyebrow = "NOW PLAYING",
        resumeSessionEyebrow = "RESUME SESSION",
        offlineAudioTracks = { "LOCAL AUDIO · $it TRACKS" },
        tracksUpperCount = { "$it TRACKS" },
        localAudioCount = { "$it local tracks" },
        searchPlaceholder = "Search title, artist, or folder...",
        noAudioFound = "No local audio files found.",
        activeTrackBadge = { "#$it ACTIVE" },
        jumpToTrackPill = { "Go to #$it" },
        sortNewest = "Newest",
        sortTitleAz = "Title A - Z",
        sortDurationDesc = "Longest Duration",
        sortFavoritesFirst = "Favorites First",
        playNextMenu = "Play Next",
        removeFromPlaylist = "Remove from Playlist",
        searchInPlaylistHint = { "Search in $it..." },
        noMatchingSearch = "No tracks match your search.",
        createPlaylist = "Create New Playlist",
        createPlaylistTitle = "Create New Playlist",
        playlistNameLabel = "Playlist name",
        playlistNameHint = "e.g. Late Night Lo-Fi",
        addPhotoBtn = "+ Photo",
        createBtn = "Create",
        cancelBtn = "Cancel",
        saveBtn = "Save",
        closeBtn = "Close",
        emptyPlaylists = "No playlists yet. Create your first playlist and add a custom cover photo!",
        songsCount = { "$it tracks" },
        playPlaylist = "Play Playlist",
        changePlaylistPhoto = "Change Photo",
        emptyPlaylistDetail = "This playlist is empty. Tap the menu on any song in All Songs to add it here.",
        addToPlaylist = "Add to Playlist",
        changeTrackPhoto = "Change Track Cover",
        resetTrackPhoto = "Reset Default Cover",
        renamePlaylist = "Rename",
        deletePlaylist = "Delete Playlist",
        noPlaylistYet = "No playlists yet. Create one in the Playlists tab first.",
        duplicateTitle = "Already in Playlist",
        duplicateBody = { song, pl -> "'$song' is already in '$pl'." },
        okBtn = "OK",
        editTagTitle = "Edit Title & Artist (Original File)",
        editTagHint = "Changes are written directly to the original audio file tags and Android MediaStore.",
        songTitleLabel = "Track Title",
        artistNameLabel = "Artist Name",
        writePermissionCancelled = "File edit permission cancelled",
        nowPlaying = "Now Playing",
        effectsBtn = "FX",
        notesTab = "Notes",
        lyricsTab = "Lyrics",
        pinBtn = "Pin",
        pinsCount = { "$it pins" },
        noPinsHint = "No pins yet. Tap '+ Pin' to mark important timestamps.",
        noPinDescHint = "No description yet. Tap the edit icon to write notes for this pin.",
        tapCoverReturnNotes = "Tap cover to return to pin notes",
        addPinDialogTitle = "Add Timestamp Pin",
        editPinDialogTitle = "Edit Pin",
        pinTitleLabel = "Pin Title (shown in list below)",
        pinTitleHint = "e.g. Chorus / Key Phrase",
        pinDescLabel = "Pin Description (shown in top card)",
        pinDescHint = "Write notes or details for this timestamp...",
        upNextEyebrow = { "UP NEXT · $it TRACKS" },
        queueTitle = "Play Queue",
        editBtn = "Edit",
        importLrcBtn = "Import LRC",
        stampTimeBtn = "Stamp",
        noLyricsHint = "No lyrics yet. Tap 'Auto LRCLIB', 'Manual Search', or 'Edit'.",
        editLyricsTitle = "Edit / Paste Lyrics",
        editLyricsHint = "Paste plain text or LRC/SRT. Toggle Sync icon to stamp timestamps while playing.",
        importMarkersJson = "Import Pins JSON",
        exportMarkersJson = "Export Pins JSON",
        searchBtnShort = "Search",
        fetchingLyricsText = "Searching synced lyrics on LRCLIB...",
        autoLrcLibBtn = "Auto LRCLIB",
        manualSearchBtn = "Manual Search",
        searchLyricsSheetEyebrow = "LRCLIB · ROMAJI & MULTI-LANGUAGE SEARCH",
        searchLyricsSheetTitle = "Search Synced Lyrics",
        searchLyricsSheetSub = "Case-insensitive · supports Japanese, Korean, Chinese & auto-converts to Romaji.",
        searchLyricsPlaceholder = "Type title / artist (e.g. back number Happy End)",
        searchLyricsEmptyHint = "Enter a song title or artist and tap the search button.",
        badgeSynced = "SYNCED",
        badgePlain = "PLAIN",
        badgeRomaji = "ROMAJI",
        badgeAutoAbc = "AUTO→ABC",
        originalScriptChip = "ORIG",
        settingsTitle = "Notara Settings",
        autoSyncOnBadge = "AUTO-SYNC ON",
        syncingBadge = "SYNCING...",
        themeCardEyebrow = "THEME",
        languageCardEyebrow = "LANGUAGE",
        chooseThemeTitle = "Choose Notara Theme",
        chooseThemeSub = "Lightweight 60fps themes with zero heavy blur.",
        chooseLanguageTitle = "Choose Language",
        autoLyricsTitle = "Auto-Synced Lyrics (LRCLIB)",
        autoLyricsDesc = "Automatically fetch synced (.lrc) lyrics prioritizing Romaji and cache offline.",
        romanizeLyricsTitle = "Convert Lyrics to Alphabet (Romaji)",
        romanizeLyricsDesc = "Automatically convert Japanese (Kanji/Kana → Romaji), Korean, & Chinese to Latin.",
        sleepTimerTitle = "Sleep Timer",
        sleepTimerOff = "Off",
        sleepTimerDesc = "Smoothly fades out volume and pauses playback automatically.",
        minDurationTitle = "Minimum Audio Duration Filter",
        minDurationDesc = "Hide short voice clips or notification tones below this duration.",
        hideFoldersTitle = { hidden, total -> "Hide Folders ($hidden/$total)" },
        collapseLabel = "Collapse",
        showAllLabel = "Show all",
        backupSectionTitle = "Full Backup & Restore (1 File)",
        backupSectionDesc = "Save all playlists, favorites, pins + notes, lyrics, and folder filters to 1 JSON file.",
        backupBtn = "Backup",
        restoreBtn = "Restore",
        manualRescanBtn = "Manual Rescan",
        dspConsoleEyebrow = "DSP ENGINE · STUDIO CONSOLE",
        effectsTitle = "Audio FX & Volume Boost",
        resetBtn = "Reset",
        volumeBooster = "Volume Booster (0% - 200%)",
        volumeBoostActiveSub = "LoudnessEnhancer + Limiter Active",
        volumeNominalSub = "Nominal Output",
        boostWarning = "Boost above 130% active. Keep Limiter enabled to prevent clipping.",
        limiterLabel = "Anti-Clipping Limiter (Android 9+)",
        speedLabel = "Playback Speed",
        pitchLabel = "Pitch",
        skipSilenceLabel = "Skip Silence",
        eqLabel = "5-Band Equalizer",
        eqBypassLabel = "BYPASS",
        bassBoostLabel = "Bass Boost",
        reverbLabel = "Reverb",
        permissionBody = "Notara needs local audio permission to scan and play music on your device.",
        allowAudioBtn = "Allow Audio Access",
        unknownArtist = "Unknown Artist",
        mainStorageFolder = "Main Storage",
        rescanStarted = "Scanning for new local audio...",
        syncAddedAndRemoved = { a, r -> "+$a added, -$r removed" },
        syncAdded = { "+$it new tracks synced" },
        syncRemoved = { "$it removed tracks synced" },
        syncCompletedCount = { "$it local tracks synced" },
        playNextStatus = { "Playing next: $it" },
        sleepTimerDisabledStatus = "Sleep Timer turned off",
        sleepTimerSetStatus = { "Sleep Timer: $it min" },
        sleepTimerDoneStatus = "Sleep Timer ended — playback paused",
        repeatPlaylistStatus = "Repeat Playlist",
        repeatOneStatus = "Repeat One Track",
        repeatOffStatus = "Repeat Off",
        tagSavedToFileStatus = "Title & artist saved to original file",
        tagUpdatedMediaStoreStatus = "Title & artist updated in MediaStore",
        romajiEnabledStatus = "Romaji / Alphabet lyrics enabled",
        originalScriptStatus = "Showing original script",
        lyricsFoundRomajiSynced = "Synced Romaji lyrics found",
        lyricsFoundSyncedAutoRomaji = "Synced lyrics found (auto-Romaji)",
        lyricsFoundPlain = "Plain lyrics found (LRCLIB)",
        lyricsAutoNotFound = "Auto lyrics not found — try Manual Search",
        lyricsSearchNotFound = { "No lyrics found for \"$it\". Try searching the title only or Romaji/English." },
        lyricsSearchNetworkError = "Failed to connect to LRCLIB. Check your internet connection.",
        lyricsSavedSyncedOffline = "Synced lyrics saved offline",
        lyricsSavedOffline = "Lyrics saved offline",
        lyricsOffsetShifted = { "Lyrics timing shifted $it" },
        backupRestoredStatus = "Backup restored!",
        backupInvalidStatus = "Invalid backup file",
        themeName = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "Tokyo Midnight"
                AppThemePreset.SEOUL_CREAM -> "Seoul Cream"
                AppThemePreset.MATCHA_MILK -> "Matcha Milk"
                AppThemePreset.SAKURA_DUSK -> "Sakura Dusk"
                AppThemePreset.PURE_OLED -> "Pure OLED"
                AppThemePreset.DYNAMIC_COVER -> "Dynamic Cover"
            }
        },
        themeSubtitle = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "Acoustic obsidian & liquid amber"
                AppThemePreset.SEOUL_CREAM -> "Warm cream paper, matcha & terracotta"
                AppThemePreset.MATCHA_MILK -> "Soft calming sage green"
                AppThemePreset.SAKURA_DUSK -> "Warm dark obsidian & sakura accents"
                AppThemePreset.PURE_OLED -> "True pitch black battery saver"
                AppThemePreset.DYNAMIC_COVER -> "Adapts to album artwork colors"
            }
        },
        eqPresetLabel = { preset ->
            when (preset) {
                EqPreset.FLAT -> "Flat"
                EqPreset.VOCAL -> "Clear Vocal"
                EqPreset.PODCAST -> "Podcast / Study"
                EqPreset.BASS_BOOST -> "Deep Bass"
                EqPreset.TREBLE -> "Crisp Treble"
                EqPreset.CUSTOM -> "Custom"
            }
        },
        reverbOptionLabel = { opt ->
            when (opt) {
                ReverbOption.NONE -> "Off"
                ReverbOption.SMALL_ROOM -> "Small Room"
                ReverbOption.MEDIUM_ROOM -> "Medium Room"
                ReverbOption.LARGE_HALL -> "Large Hall"
                ReverbOption.PLATE -> "Studio Plate"
            }
        }
    )

    AppLanguage.KOREAN -> NotaraStrings(
        navHome = "홈",
        navSearch = "검색",
        allSongs = "전체 곡",
        playlists = "플레이리스트",
        allFolder = "전체",
        favorites = "즐겨찾기",
        shuffle = "셔플",
        playBtn = "재생",
        exploreLabel = "탐색",
        collectionsEyebrow = "컬렉션",
        recentSessionsEyebrow = "최근 재생",
        recentlyPlayedTitle = "최근 들은 곡",
        nowPlayingEyebrow = "재생 중",
        resumeSessionEyebrow = "이어서 듣기",
        offlineAudioTracks = { "로컬 오디오 · ${it}곡" },
        tracksUpperCount = { "${it}곡" },
        localAudioCount = { "로컬 오디오 ${it}곡" },
        searchPlaceholder = "제목, 아티스트, 폴더 검색...",
        noAudioFound = "로컬 오디오 파일을 찾을 수 없습니다.",
        activeTrackBadge = { "#${it} 재생 중" },
        jumpToTrackPill = { "#${it}로 이동" },
        sortNewest = "최신순",
        sortTitleAz = "제목순 (A-Z)",
        sortDurationDesc = "재생 시간 긴 순",
        sortFavoritesFirst = "즐겨찾기 우선",
        playNextMenu = "다음에 재생",
        removeFromPlaylist = "플레이리스트에서 제거",
        searchInPlaylistHint = { "$it 내 검색..." },
        noMatchingSearch = "검색 결과가 없습니다.",
        createPlaylist = "새 플레이리스트 만들기",
        createPlaylistTitle = "새 플레이리스트",
        playlistNameLabel = "플레이리스트 이름",
        playlistNameHint = "예: 밤 공부 / 로파이",
        addPhotoBtn = "+ 사진",
        createBtn = "만들기",
        cancelBtn = "취소",
        saveBtn = "저장",
        closeBtn = "닫기",
        emptyPlaylists = "플레이리스트가 없습니다. 새 플레이리스트를 만들고 커버 사진을 추가해 보세요!",
        songsCount = { "${it}곡" },
        playPlaylist = "전체 재생",
        changePlaylistPhoto = "사진 변경",
        emptyPlaylistDetail = "플레이리스트가 비어 있습니다. 전체 곡에서 메뉴를 눌러 곡을 추가하세요.",
        addToPlaylist = "플레이리스트에 추가",
        changeTrackPhoto = "곡 커버 사진 변경",
        resetTrackPhoto = "기본 커버로 복원",
        renamePlaylist = "이름 변경",
        deletePlaylist = "삭제",
        noPlaylistYet = "먼저 플레이리스트 탭에서 새 플레이리스트를 만들어 주세요.",
        duplicateTitle = "중복된 곡",
        duplicateBody = { song, pl -> "'$song'은(는) 이미 '$pl' 플레이리스트에 있습니다." },
        okBtn = "확인",
        editTagTitle = "제목 및 아티스트 편집 (원본 파일)",
        editTagHint = "변경 사항은 원본 오디오 파일 태그와 Android MediaStore에 직접 저장됩니다.",
        songTitleLabel = "곡 제목",
        artistNameLabel = "아티스트 이름",
        writePermissionCancelled = "원본 파일 수정 권한이 취소되었습니다",
        nowPlaying = "재생 중",
        effectsBtn = "효과",
        notesTab = "메모",
        lyricsTab = "가사",
        pinBtn = "핀",
        pinsCount = { "핀 ${it}개" },
        noPinsHint = "핀이 없습니다. '+ 핀'을 눌러 중요한 구간을 표시하세요.",
        noPinDescHint = "설명이 없습니다. 편집 아이콘을 눌러 메모를 작성하세요.",
        tapCoverReturnNotes = "커버를 탭하여 핀 메모로 돌아가기",
        addPinDialogTitle = "타임스탬프 핀 추가",
        editPinDialogTitle = "핀 편집",
        pinTitleLabel = "핀 제목 (하단 목록 표시)",
        pinTitleHint = "예: 후렴구 / 핵심 표현",
        pinDescLabel = "핀 설명 (상단 카드 표시)",
        pinDescHint = "이 구간의 메모나 해석을 입력하세요...",
        upNextEyebrow = { "재생 대기열 · ${it}곡" },
        queueTitle = "재생 목록",
        editBtn = "편집",
        importLrcBtn = "LRC 불러오기",
        stampTimeBtn = "시간 찍기",
        noLyricsHint = "가사가 없습니다. '자동 LRCLIB', '수동 검색' 또는 '편집'을 눌러 추가하세요.",
        editLyricsTitle = "가사 / 대본 편집",
        editLyricsHint = "일반 텍스트 또는 LRC/SRT를 붙여넣으세요. Sync 아이콘으로 실시간 동기화가 가능합니다.",
        importMarkersJson = "핀 JSON 불러오기",
        exportMarkersJson = "핀 JSON 내보내기",
        searchBtnShort = "검색",
        fetchingLyricsText = "LRCLIB에서 싱크 가사를 찾는 중...",
        autoLrcLibBtn = "자동 LRCLIB",
        manualSearchBtn = "수동 검색",
        searchLyricsSheetEyebrow = "LRCLIB · 로마자 & 다국어 가사 검색",
        searchLyricsSheetTitle = "싱크 가사 검색",
        searchLyricsSheetSub = "대소문자 구분 없음 · 일본어, 한국어, 중국어 지원 및 자동 로마자 변환.",
        searchLyricsPlaceholder = "곡 제목 / 아티스트 입력 (예: back number Happy End)",
        searchLyricsEmptyHint = "곡 제목이나 아티스트를 입력하고 검색 아이콘을 누르세요.",
        badgeSynced = "싱크",
        badgePlain = "일반",
        badgeRomaji = "로마자",
        badgeAutoAbc = "자동→ABC",
        originalScriptChip = "원문",
        settingsTitle = "Notara 설정",
        autoSyncOnBadge = "자동 동기화 켜짐",
        syncingBadge = "동기화 중...",
        themeCardEyebrow = "테마",
        languageCardEyebrow = "언어",
        chooseThemeTitle = "테마 선택",
        chooseThemeSub = "모든 기기에서 부드러운 60fps 테마.",
        chooseLanguageTitle = "언어 선택",
        autoLyricsTitle = "자동 싱크 가사 (LRCLIB)",
        autoLyricsDesc = "로마자 우선으로 싱크 가사(.lrc)를 자동 검색해 오프라인에 영구 저장합니다.",
        romanizeLyricsTitle = "가사 알파벳(로마자) 자동 변환",
        romanizeLyricsDesc = "일본어(한자/가나 → 로마자), 한국어, 중국어 가사를 알파벳으로 자동 변환합니다.",
        sleepTimerTitle = "취침 타이머",
        sleepTimerOff = "꺼짐",
        sleepTimerDesc = "볼륨을 부드럽게 줄인 뒤 자동으로 재생을 일시 중지합니다.",
        minDurationTitle = "최소 오디오 길이 필터",
        minDurationDesc = "설정한 길이보다 짧은 알림음이나 짧은 녹음을 숨깁니다.",
        hideFoldersTitle = { hidden, total -> "폴더 숨기기 ($hidden/$total)" },
        collapseLabel = "접기",
        showAllLabel = "모두 보기",
        backupSectionTitle = "전체 백업 및 복원 (1개 파일)",
        backupSectionDesc = "모든 플레이리스트, 즐겨찾기, 핀/메모, 가사, 폴더 필터를 1개의 JSON 파일로 저장합니다.",
        backupBtn = "백업",
        restoreBtn = "복원",
        manualRescanBtn = "로컬 오디오 수동 재스캔",
        dspConsoleEyebrow = "DSP 엔진 · 스튜디오 콘솔",
        effectsTitle = "오디오 효과 & 200% 부스트",
        resetBtn = "초기화",
        volumeBooster = "볼륨 부스터 (0% - 200%)",
        volumeBoostActiveSub = "LoudnessEnhancer + 리미터 활성",
        volumeNominalSub = "표준 출력",
        boostWarning = "130% 이상 부스트 중입니다. 음 깨짐 방지를 위해 리미터를 켜 두세요.",
        limiterLabel = "클리핑 방지 리미터 (Android 9+)",
        speedLabel = "재생 속도",
        pitchLabel = "음높이 (Pitch)",
        skipSilenceLabel = "무음 구간 건너뛰기",
        eqLabel = "5밴드 이퀄라이저",
        eqBypassLabel = "꺼짐",
        bassBoostLabel = "베이스 부스트",
        reverbLabel = "리버브 (공간감)",
        permissionBody = "기기의 로컬 오디오 파일을 스캔하고 재생하려면 오디오 권한이 필요합니다.",
        allowAudioBtn = "오디오 권한 허용",
        unknownArtist = "알 수 없는 아티스트",
        mainStorageFolder = "내부 저장소",
        rescanStarted = "새 오디오 파일 스캔 중...",
        syncAddedAndRemoved = { a, r -> "+${a}곡 추가, -${r}곡 삭제됨" },
        syncAdded = { "새 곡 ${it}개 동기화됨" },
        syncRemoved = { "삭제된 파일 ${it}개 동기화됨" },
        syncCompletedCount = { "로컬 오디오 ${it}곡 동기화 완료" },
        playNextStatus = { "다음에 재생: $it" },
        sleepTimerDisabledStatus = "취침 타이머가 꺼졌습니다",
        sleepTimerSetStatus = { "취침 타이머: ${it}분" },
        sleepTimerDoneStatus = "취침 타이머 종료 — 재생 일시 중지됨",
        repeatPlaylistStatus = "전체 반복",
        repeatOneStatus = "한 곡 반복",
        repeatOffStatus = "반복 끄기",
        tagSavedToFileStatus = "제목과 아티스트가 원본 파일에 저장되었습니다",
        tagUpdatedMediaStoreStatus = "MediaStore에 제목과 아티스트가 업데이트되었습니다",
        romajiEnabledStatus = "로마자 / 알파벳 가사 켜짐",
        originalScriptStatus = "원문 가사 표시 중",
        lyricsFoundRomajiSynced = "싱크 로마자 가사를 찾았습니다",
        lyricsFoundSyncedAutoRomaji = "싱크 가사를 찾았습니다 (자동 로마자)",
        lyricsFoundPlain = "일반 가사를 찾았습니다 (LRCLIB)",
        lyricsAutoNotFound = "자동 가사를 찾지 못했습니다 — 수동 검색을 사용해 보세요",
        lyricsSearchNotFound = { "\"$it\"에 대한 가사를 찾지 못했습니다. 곡 제목만 또는 로마자로 검색해 보세요." },
        lyricsSearchNetworkError = "LRCLIB에 연결할 수 없습니다. 인터넷 연결을 확인하세요.",
        lyricsSavedSyncedOffline = "싱크 가사가 오프라인에 저장되었습니다",
        lyricsSavedOffline = "가사가 오프라인에 저장되었습니다",
        lyricsOffsetShifted = { "가사 타이밍이 ${it} 이동되었습니다" },
        backupRestoredStatus = "백업이 복원되었습니다!",
        backupInvalidStatus = "유효하지 않은 백업 파일입니다",
        themeName = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "도쿄 미드나잇"
                AppThemePreset.SEOUL_CREAM -> "서울 크림"
                AppThemePreset.MATCHA_MILK -> "말차 밀크"
                AppThemePreset.SAKURA_DUSK -> "사쿠라 더스크"
                AppThemePreset.PURE_OLED -> "퓨어 OLED"
                AppThemePreset.DYNAMIC_COVER -> "다이나믹 커버"
            }
        },
        themeSubtitle = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "어쿠스틱 옵시디언 & 따뜻한 앰버"
                AppThemePreset.SEOUL_CREAM -> "크림 페이퍼, 말차 & 테라코타"
                AppThemePreset.MATCHA_MILK -> "부드럽고 편안한 세이지 그린"
                AppThemePreset.SAKURA_DUSK -> "따뜻한 다크 톤 & 벚꽃 포인트"
                AppThemePreset.PURE_OLED -> "배터리 절약형 리얼 블랙"
                AppThemePreset.DYNAMIC_COVER -> "앨범 커버 색상에 자동 맞춤"
            }
        },
        eqPresetLabel = { preset ->
            when (preset) {
                EqPreset.FLAT -> "플랫"
                EqPreset.VOCAL -> "선명한 보컬"
                EqPreset.PODCAST -> "팟캐스트 / 학습"
                EqPreset.BASS_BOOST -> "강력한 베이스"
                EqPreset.TREBLE -> "맑은 고음"
                EqPreset.CUSTOM -> "사용자 지정"
            }
        },
        reverbOptionLabel = { opt ->
            when (opt) {
                ReverbOption.NONE -> "꺼짐"
                ReverbOption.SMALL_ROOM -> "작은 방"
                ReverbOption.MEDIUM_ROOM -> "중간 방"
                ReverbOption.LARGE_HALL -> "대형 홀"
                ReverbOption.PLATE -> "스튜디오 플레이트"
            }
        }
    )

    AppLanguage.JAPANESE -> NotaraStrings(
        navHome = "ホーム",
        navSearch = "検索",
        allSongs = "すべての曲",
        playlists = "プレイリスト",
        allFolder = "すべて",
        favorites = "お気に入り",
        shuffle = "シャッフル",
        playBtn = "再生",
        exploreLabel = "ライブラリ",
        collectionsEyebrow = "コレクション",
        recentSessionsEyebrow = "最近の再生",
        recentlyPlayedTitle = "最近聴いた曲",
        nowPlayingEyebrow = "再生中",
        resumeSessionEyebrow = "前回の続き",
        offlineAudioTracks = { "ローカル音声 · ${it}曲" },
        tracksUpperCount = { "${it}曲" },
        localAudioCount = { "ローカル音声 ${it}曲" },
        searchPlaceholder = "曲名・アーティスト・フォルダを検索...",
        noAudioFound = "ローカル音声ファイルが見つかりません。",
        activeTrackBadge = { "#${it} 再生中" },
        jumpToTrackPill = { "#${it}へ移動" },
        sortNewest = "追加日順",
        sortTitleAz = "曲名順 (A-Z)",
        sortDurationDesc = "再生時間が長い順",
        sortFavoritesFirst = "お気に入り優先",
        playNextMenu = "次に再生",
        removeFromPlaylist = "プレイリストから削除",
        searchInPlaylistHint = { "${it}内を検索..." },
        noMatchingSearch = "検索に一致する曲がありません。",
        createPlaylist = "新しいプレイリストを作成",
        createPlaylistTitle = "新規プレイリスト",
        playlistNameLabel = "プレイリスト名",
        playlistNameHint = "例: 夜更かしLo-Fi",
        addPhotoBtn = "+ 写真",
        createBtn = "作成",
        cancelBtn = "キャンセル",
        saveBtn = "保存",
        closeBtn = "閉じる",
        emptyPlaylists = "プレイリストがありません。お気に入りの写真アイコンで作成しましょう！",
        songsCount = { "${it}曲" },
        playPlaylist = "再生",
        changePlaylistPhoto = "写真を変更",
        emptyPlaylistDetail = "曲がまだありません。「すべての曲」のメニューから追加してください。",
        addToPlaylist = "プレイリストに追加",
        changeTrackPhoto = "曲のアイコン写真を変更",
        resetTrackPhoto = "デフォルトに戻す",
        renamePlaylist = "名前を変更",
        deletePlaylist = "削除",
        noPlaylistYet = "先にプレイリストタブで作成してください。",
        duplicateTitle = "すでに追加済み",
        duplicateBody = { song, pl -> "「$song」はすでにプレイリスト「$pl」に含まれています。" },
        okBtn = "OK",
        editTagTitle = "曲名・アーティスト編集（元ファイル）",
        editTagHint = "変更内容は元の音声ファイルタグとAndroid MediaStoreに直接書き込まれます。",
        songTitleLabel = "曲名",
        artistNameLabel = "アーティスト名",
        writePermissionCancelled = "元ファイルの編集許可がキャンセルされました",
        nowPlaying = "再生中",
        effectsBtn = "効果",
        notesTab = "メモ",
        lyricsTab = "歌詞",
        pinBtn = "ピン",
        pinsCount = { "${it}件" },
        noPinsHint = "ピンがありません。「+ ピン」で重要な秒数を記録しましょう。",
        noPinDescHint = "説明がまだありません。鉛筆アイコンからメモを入力できます。",
        tapCoverReturnNotes = "ジャケットをタップしてピンメモに戻る",
        addPinDialogTitle = "タイムスタンプピンを追加",
        editPinDialogTitle = "ピンを編集",
        pinTitleLabel = "ピンタイトル（下のリストに表示）",
        pinTitleHint = "例: サビ / 重要なフレーズ",
        pinDescLabel = "ピンの説明（上のボックスに表示）",
        pinDescHint = "この部分のメモや解説を入力...",
        upNextEyebrow = { "再生キュー · ${it}曲" },
        queueTitle = "再生キュー",
        editBtn = "編集",
        importLrcBtn = "LRC読込",
        stampTimeBtn = "秒数を記録",
        noLyricsHint = "歌詞がありません。「自動LRCLIB」「手動検索」または「編集」をタップしてください。",
        editLyricsTitle = "歌詞・文字起こしを編集",
        editLyricsHint = "テキストまたはLRC/SRTを貼り付けてください。Syncアイコンで再生しながら同期できます。",
        importMarkersJson = "ピンJSONをインポート",
        exportMarkersJson = "ピンJSONをエクスポート",
        searchBtnShort = "検索",
        fetchingLyricsText = "LRCLIBで同期歌詞を検索中...",
        autoLrcLibBtn = "自動LRCLIB",
        manualSearchBtn = "手動検索",
        searchLyricsSheetEyebrow = "LRCLIB · ローマ字＆多言語歌詞検索",
        searchLyricsSheetTitle = "同期歌詞を検索",
        searchLyricsSheetSub = "大文字・小文字を区別せず検索 · 日本語・韓国語・中国語に対応し自動でローマ字変換。",
        searchLyricsPlaceholder = "曲名・アーティスト名を入力（例: back number ハッピーエンド）",
        searchLyricsEmptyHint = "曲名またはアーティスト名を入力して検索アイコンを押してください。",
        badgeSynced = "同期",
        badgePlain = "テキスト",
        badgeRomaji = "ローマ字",
        badgeAutoAbc = "自動→ABC",
        originalScriptChip = "原文",
        settingsTitle = "Notara 設定",
        autoSyncOnBadge = "自動同期オン",
        syncingBadge = "同期中...",
        themeCardEyebrow = "テーマ",
        languageCardEyebrow = "言語",
        chooseThemeTitle = "テーマを選択",
        chooseThemeSub = "軽量60fpsでどの端末でもスムーズに動作します。",
        chooseLanguageTitle = "言語を選択",
        autoLyricsTitle = "自動同期歌詞 (LRCLIB)",
        autoLyricsDesc = "ローマ字優先で同期歌詞(.lrc)を自動取得し、オフラインに保存します。",
        romanizeLyricsTitle = "歌詞をアルファベット(ローマ字)変換",
        romanizeLyricsDesc = "日本語（漢字・かな→ローマ字）、韓国語、中国語の歌詞を自動でアルファベット変換します。",
        sleepTimerTitle = "スリープタイマー",
        sleepTimerOff = "オフ",
        sleepTimerDesc = "音量をなめらかにフェードアウトして自動一時停止します。",
        minDurationTitle = "最小再生時間フィルタ",
        minDurationDesc = "指定した秒数未満の通知音や短い録音を非表示にします。",
        hideFoldersTitle = { hidden, total -> "フォルダを非表示 ($hidden/$total)" },
        collapseLabel = "折りたたむ",
        showAllLabel = "すべて表示",
        backupSectionTitle = "完全バックアップ＆復元（1ファイル）",
        backupSectionDesc = "すべてのプレイリスト、お気に入り、ピン/メモ、歌詞、フォルダ設定を1つのJSONファイルに保存します。",
        backupBtn = "バックアップ",
        restoreBtn = "復元",
        manualRescanBtn = "ローカル音声を手動再スキャン",
        dspConsoleEyebrow = "DSPエンジン · スタジオコンソール",
        effectsTitle = "オーディオ効果 & 200%ブースト",
        resetBtn = "リセット",
        volumeBooster = "音量ブースター (0% - 200%)",
        volumeBoostActiveSub = "LoudnessEnhancer + リミッター有効",
        volumeNominalSub = "標準出力",
        boostWarning = "130%以上のブースト中です。音割れ防止のためリミッターを有効にしてください。",
        limiterLabel = "音割れ防止リミッター (Android 9+)",
        speedLabel = "再生速度",
        pitchLabel = "ピッチ",
        skipSilenceLabel = "無音スキップ",
        eqLabel = "5バンド イコライザー",
        eqBypassLabel = "オフ",
        bassBoostLabel = "バスブースト",
        reverbLabel = "リバーブ",
        permissionBody = "端末内のローカル音楽をスキャンして再生するため、音声ファイルへのアクセス許可が必要です。",
        allowAudioBtn = "アクセスを許可",
        unknownArtist = "不明なアーティスト",
        mainStorageFolder = "内部ストレージ",
        rescanStarted = "ローカル音声を再スキャン中...",
        syncAddedAndRemoved = { a, r -> "+${a}曲追加、-${r}曲削除" },
        syncAdded = { "新しい曲 ${it}件を同期しました" },
        syncRemoved = { "削除されたファイル ${it}件を同期しました" },
        syncCompletedCount = { "ローカル音声 ${it}曲を同期しました" },
        playNextStatus = { "次に再生: $it" },
        sleepTimerDisabledStatus = "スリープタイマーをオフにしました",
        sleepTimerSetStatus = { "スリープタイマー: ${it}分" },
        sleepTimerDoneStatus = "スリープタイマー終了 — 一時停止しました",
        repeatPlaylistStatus = "プレイリストをリピート",
        repeatOneStatus = "1曲リピート",
        repeatOffStatus = "リピートオフ",
        tagSavedToFileStatus = "曲名とアーティストを元ファイルに保存しました",
        tagUpdatedMediaStoreStatus = "MediaStoreの曲名とアーティストを更新しました",
        romajiEnabledStatus = "ローマ字・アルファベット表示オン",
        originalScriptStatus = "原文を表示中",
        lyricsFoundRomajiSynced = "同期ローマ字歌詞が見つかりました",
        lyricsFoundSyncedAutoRomaji = "同期歌詞が見つかりました（自動ローマ字）",
        lyricsFoundPlain = "テキスト歌詞が見つかりました (LRCLIB)",
        lyricsAutoNotFound = "自動取得で見つかりませんでした — 手動検索をお試しください",
        lyricsSearchNotFound = { "「$it」の歌詞が見つかりませんでした。曲名のみやローマ字で検索してみてください。" },
        lyricsSearchNetworkError = "LRCLIBに接続できませんでした。通信環境を確認してください。",
        lyricsSavedSyncedOffline = "同期歌詞をオフライン保存しました",
        lyricsSavedOffline = "歌詞をオフライン保存しました",
        lyricsOffsetShifted = { "歌詞タイミングを ${it} 調整しました" },
        backupRestoredStatus = "バックアップを復元しました！",
        backupInvalidStatus = "無効なバックアップファイルです",
        themeName = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "東京ミッドナイト"
                AppThemePreset.SEOUL_CREAM -> "ソウルクリーム"
                AppThemePreset.MATCHA_MILK -> "抹茶ミルク"
                AppThemePreset.SAKURA_DUSK -> "桜ダスク"
                AppThemePreset.PURE_OLED -> "ピュアOLED"
                AppThemePreset.DYNAMIC_COVER -> "ダイナミックカバー"
            }
        },
        themeSubtitle = { preset ->
            when (preset) {
                AppThemePreset.TOKYO_MIDNIGHT -> "オブシディアン＆温かなアンバー"
                AppThemePreset.SEOUL_CREAM -> "クリーム紙・抹茶＆テラコッタ"
                AppThemePreset.MATCHA_MILK -> "やわらかく落ち着くセージグリーン"
                AppThemePreset.SAKURA_DUSK -> "温かみのあるダーク＆桜アクセント"
                AppThemePreset.PURE_OLED -> "省電力の漆黒ブラック"
                AppThemePreset.DYNAMIC_COVER -> "ジャケットの色に合わせて変化"
            }
        },
        eqPresetLabel = { preset ->
            when (preset) {
                EqPreset.FLAT -> "フラット"
                EqPreset.VOCAL -> "クリアボーカル"
                EqPreset.PODCAST -> "ポッドキャスト / 学習"
                EqPreset.BASS_BOOST -> "重低音ブースト"
                EqPreset.TREBLE -> "クリア高音"
                EqPreset.CUSTOM -> "カスタム"
            }
        },
        reverbOptionLabel = { opt ->
            when (opt) {
                ReverbOption.NONE -> "オフ"
                ReverbOption.SMALL_ROOM -> "小部屋"
                ReverbOption.MEDIUM_ROOM -> "中部屋"
                ReverbOption.LARGE_HALL -> "大ホール"
                ReverbOption.PLATE -> "スタジオプレート"
            }
        }
    )
}

val LocalNotaraStrings = staticCompositionLocalOf { stringsFor(AppLanguage.INDONESIAN) }
