package com.example.data.local

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.LibraryAppearanceSettings
import com.example.data.model.MusicPlayerFace
import com.example.data.model.PageFlipStyle
import com.example.data.model.ReaderFontChoice
import com.example.data.model.ReaderMarginSize
import com.example.data.model.ReaderPaperTheme
import com.example.data.model.ReaderSettings
import com.example.data.model.SavedQuote
import com.example.data.model.ShelfCoverSize
import com.example.data.model.SortOption
import com.example.data.model.TapZoneMode
import com.example.data.model.VocabEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "marginalia_prefs")

data class UserPreferencesState(
    val isDarkMode: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val sortOption: SortOption = SortOption.RECENT,
    val sortAscending: Boolean = false,
    val selectedCategoryId: Long? = null,
    val favoritesOnly: Boolean = false,
    val totalReadingSeconds: Long = 0L,
    val readerSettings: ReaderSettings = ReaderSettings(),
    val libraryAppearance: LibraryAppearanceSettings = LibraryAppearanceSettings(),
    val soundVolumes: Map<String, Float> = emptyMap(),
    val savedQuotes: List<SavedQuote> = emptyList(),
    val vocabVault: List<VocabEntry> = emptyList(),
    val musicPlayerFace: MusicPlayerFace = MusicPlayerFace.VINYL_CD
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val SELECTED_CATEGORY_ID = longPreferencesKey("selected_category_id")
        val FAVORITES_ONLY = booleanPreferencesKey("favorites_only")
        val TOTAL_READING_SECONDS = longPreferencesKey("total_reading_seconds")

        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_HEIGHT = floatPreferencesKey("reader_line_height")
        val READER_LETTER_SPACING = floatPreferencesKey("reader_letter_spacing")
        val READER_PARAGRAPH_SPACING = floatPreferencesKey("reader_paragraph_spacing")
        val READER_FONT_CHOICE = stringPreferencesKey("reader_font_choice")
        val READER_PAPER_THEME = stringPreferencesKey("reader_paper_theme")
        val READER_PDF_BG_THEME = stringPreferencesKey("reader_pdf_bg_theme")
        val READER_MARGIN_SIZE = stringPreferencesKey("reader_margin_size")
        val READER_JUSTIFY_TEXT = booleanPreferencesKey("reader_justify_text")
        val READER_KEEP_SCREEN_ON = booleanPreferencesKey("reader_keep_screen_on")
        val READER_WARM_TINT = floatPreferencesKey("reader_warm_tint")
        val READER_DUAL_PAGE_MODE = booleanPreferencesKey("reader_dual_page_mode")
        val READER_PAGE_FLIP_ANIMATION = booleanPreferencesKey("reader_page_flip_animation")
        val READER_PAGE_FLIP_STYLE = stringPreferencesKey("reader_page_flip_style")
        val READER_BIONIC = booleanPreferencesKey("reader_bionic")
        val READER_RULER = booleanPreferencesKey("reader_ruler")
        val READER_RULER_FRAC = floatPreferencesKey("reader_ruler_frac")
        val READER_RULER_IS_DARK = booleanPreferencesKey("reader_ruler_is_dark")
        val READER_VOLUME_KEYS = booleanPreferencesKey("reader_volume_keys")
        val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
        val READER_EINK = booleanPreferencesKey("reader_eink")
        val READER_INVERT_VISUAL = booleanPreferencesKey("reader_invert_visual")
        val READER_TAP_ZONE = stringPreferencesKey("reader_tap_zone")
        val READER_HAPTIC = booleanPreferencesKey("reader_haptic")
        val READER_SHOW_CHROME = booleanPreferencesKey("reader_show_chrome")
        val READER_VISUAL_ROTATION = intPreferencesKey("reader_visual_rotation")
        val READER_TTS_SPEED = floatPreferencesKey("reader_tts_speed")

        val SHELF_COVER_SIZE = stringPreferencesKey("shelf_cover_size")
        val SHELF_COVER_BADGES = booleanPreferencesKey("shelf_cover_badges")

        val SOUND_VOLUMES_SERIALIZED = stringPreferencesKey("sound_volumes_serialized")
        val SAVED_QUOTES_SERIALIZED = stringPreferencesKey("saved_quotes_serialized")
        val VOCAB_VAULT_SERIALIZED = stringPreferencesKey("vocab_vault_serialized")
        val MUSIC_PLAYER_FACE = stringPreferencesKey("music_player_face")
    }

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        val sortOption = prefs[Keys.SORT_OPTION]?.let {
            runCatching { SortOption.valueOf(it) }.getOrNull()
        } ?: SortOption.RECENT

        val selectedCat = prefs[Keys.SELECTED_CATEGORY_ID]?.takeIf { it > 0L }

        val readerSettings = ReaderSettings(
            fontSizeSp = prefs[Keys.READER_FONT_SIZE] ?: 18f,
            lineHeightMultiplier = prefs[Keys.READER_LINE_HEIGHT] ?: 1.6f,
            letterSpacingEm = prefs[Keys.READER_LETTER_SPACING] ?: 0.0f,
            paragraphSpacingDp = prefs[Keys.READER_PARAGRAPH_SPACING] ?: 10f,
            fontChoice = prefs[Keys.READER_FONT_CHOICE]?.let {
                runCatching { ReaderFontChoice.valueOf(it) }.getOrNull()
            } ?: ReaderFontChoice.LORA_SERIF,
            paperTheme = prefs[Keys.READER_PAPER_THEME]?.let {
                runCatching { ReaderPaperTheme.valueOf(it) }.getOrNull()
            } ?: ReaderPaperTheme.CRISP_DAY,
            pdfBackgroundTheme = prefs[Keys.READER_PDF_BG_THEME]?.let {
                runCatching { ReaderPaperTheme.valueOf(it) }.getOrNull()
            } ?: ReaderPaperTheme.CRISP_DAY,
            marginSize = prefs[Keys.READER_MARGIN_SIZE]?.let {
                runCatching { ReaderMarginSize.valueOf(it) }.getOrNull()
            } ?: ReaderMarginSize.BALANCED,
            justifyText = prefs[Keys.READER_JUSTIFY_TEXT] ?: false,
            keepScreenOn = prefs[Keys.READER_KEEP_SCREEN_ON] ?: true,
            warmNightTint = prefs[Keys.READER_WARM_TINT] ?: 0.0f,
            isDualPageMode = prefs[Keys.READER_DUAL_PAGE_MODE] ?: false,
            pageFlipAnimation = prefs[Keys.READER_PAGE_FLIP_ANIMATION] ?: true,
            pageFlipStyle = prefs[Keys.READER_PAGE_FLIP_STYLE]?.let {
                runCatching { PageFlipStyle.valueOf(it) }.getOrNull()
            } ?: PageFlipStyle.SMOOTH_SLIDE,
            bionicReading = prefs[Keys.READER_BIONIC] ?: false,
            readingRuler = prefs[Keys.READER_RULER] ?: false,
            rulerPositionFraction = prefs[Keys.READER_RULER_FRAC] ?: 0.45f,
            rulerIsDark = prefs[Keys.READER_RULER_IS_DARK] ?: false,
            volumeKeyTurn = prefs[Keys.READER_VOLUME_KEYS] ?: false,
            screenBrightness = prefs[Keys.READER_BRIGHTNESS] ?: -1f,
            eInkGrayscale = prefs[Keys.READER_EINK] ?: false,
            invertVisualColors = prefs[Keys.READER_INVERT_VISUAL] ?: false,
            tapZoneMode = prefs[Keys.READER_TAP_ZONE]?.let {
                runCatching { TapZoneMode.valueOf(it) }.getOrNull()
            } ?: TapZoneMode.LEFT_RIGHT,
            hapticPageTurn = prefs[Keys.READER_HAPTIC] ?: true,
            showPageChrome = prefs[Keys.READER_SHOW_CHROME] ?: true,
            visualRotationDeg = prefs[Keys.READER_VISUAL_ROTATION] ?: 0,
            ttsSpeed = prefs[Keys.READER_TTS_SPEED] ?: 1.0f
        )

        val appearance = LibraryAppearanceSettings(
            shelfCoverSize = prefs[Keys.SHELF_COVER_SIZE]?.let {
                runCatching { ShelfCoverSize.valueOf(it) }.getOrNull()
            } ?: ShelfCoverSize.STANDARD,
            showCoverBadges = prefs[Keys.SHELF_COVER_BADGES] ?: true
        )

        UserPreferencesState(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false,
            appLanguage = prefs[Keys.APP_LANGUAGE]?.let { code ->
                AppLanguage.entries.firstOrNull { it.code == code || it.name == code }
            } ?: AppLanguage.ENGLISH,
            sortOption = sortOption,
            sortAscending = prefs[Keys.SORT_ASCENDING] ?: false,
            selectedCategoryId = selectedCat,
            favoritesOnly = prefs[Keys.FAVORITES_ONLY] ?: false,
            totalReadingSeconds = prefs[Keys.TOTAL_READING_SECONDS] ?: 0L,
            readerSettings = readerSettings,
            libraryAppearance = appearance,
            soundVolumes = decodeVolumes(prefs[Keys.SOUND_VOLUMES_SERIALIZED].orEmpty()),
            savedQuotes = decodeQuotes(prefs[Keys.SAVED_QUOTES_SERIALIZED].orEmpty()),
            vocabVault = decodeVocab(prefs[Keys.VOCAB_VAULT_SERIALIZED].orEmpty()),
            musicPlayerFace = prefs[Keys.MUSIC_PLAYER_FACE]?.let {
                runCatching { MusicPlayerFace.valueOf(it) }.getOrNull()
            } ?: MusicPlayerFace.VINYL_CD
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_MODE] = enabled }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setSort(option: SortOption, ascending: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SORT_OPTION] = option.name
            prefs[Keys.SORT_ASCENDING] = ascending
        }
    }

    suspend fun setMusicPlayerFace(face: MusicPlayerFace) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MUSIC_PLAYER_FACE] = face.name
        }
    }

    suspend fun setSelectedCategory(categoryId: Long?, favoritesOnly: Boolean = false) {
        context.dataStore.edit { prefs ->
            if (categoryId != null) prefs[Keys.SELECTED_CATEGORY_ID] = categoryId else prefs.remove(Keys.SELECTED_CATEGORY_ID)
            prefs[Keys.FAVORITES_ONLY] = favoritesOnly
        }
    }

    suspend fun addReadingSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_READING_SECONDS] ?: 0L
            prefs[Keys.TOTAL_READING_SECONDS] = current + deltaSeconds
        }
    }

    suspend fun updateReaderSettings(settings: ReaderSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.READER_FONT_SIZE] = settings.fontSizeSp
            prefs[Keys.READER_LINE_HEIGHT] = settings.lineHeightMultiplier
            prefs[Keys.READER_LETTER_SPACING] = settings.letterSpacingEm
            prefs[Keys.READER_PARAGRAPH_SPACING] = settings.paragraphSpacingDp
            prefs[Keys.READER_FONT_CHOICE] = settings.fontChoice.name
            prefs[Keys.READER_PAPER_THEME] = settings.paperTheme.name
            prefs[Keys.READER_PDF_BG_THEME] = settings.pdfBackgroundTheme.name
            prefs[Keys.READER_MARGIN_SIZE] = settings.marginSize.name
            prefs[Keys.READER_JUSTIFY_TEXT] = settings.justifyText
            prefs[Keys.READER_KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.READER_WARM_TINT] = settings.warmNightTint
            prefs[Keys.READER_DUAL_PAGE_MODE] = settings.isDualPageMode
            prefs[Keys.READER_PAGE_FLIP_ANIMATION] = settings.pageFlipAnimation
            prefs[Keys.READER_PAGE_FLIP_STYLE] = settings.pageFlipStyle.name
            prefs[Keys.READER_BIONIC] = settings.bionicReading
            prefs[Keys.READER_RULER] = settings.readingRuler
            prefs[Keys.READER_RULER_FRAC] = settings.rulerPositionFraction
            prefs[Keys.READER_RULER_IS_DARK] = settings.rulerIsDark
            prefs[Keys.READER_VOLUME_KEYS] = settings.volumeKeyTurn
            prefs[Keys.READER_BRIGHTNESS] = settings.screenBrightness
            prefs[Keys.READER_EINK] = settings.eInkGrayscale
            prefs[Keys.READER_INVERT_VISUAL] = settings.invertVisualColors
            prefs[Keys.READER_TAP_ZONE] = settings.tapZoneMode.name
            prefs[Keys.READER_HAPTIC] = settings.hapticPageTurn
            prefs[Keys.READER_SHOW_CHROME] = settings.showPageChrome
            prefs[Keys.READER_VISUAL_ROTATION] = settings.visualRotationDeg
            prefs[Keys.READER_TTS_SPEED] = settings.ttsSpeed
        }
    }

    suspend fun updateLibraryAppearance(appearance: LibraryAppearanceSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHELF_COVER_SIZE] = appearance.shelfCoverSize.name
            prefs[Keys.SHELF_COVER_BADGES] = appearance.showCoverBadges
        }
    }

    suspend fun addQuote(quote: SavedQuote) {
        context.dataStore.edit { prefs ->
            val current = decodeQuotes(prefs[Keys.SAVED_QUOTES_SERIALIZED].orEmpty()).toMutableList()
            current.add(0, quote)
            prefs[Keys.SAVED_QUOTES_SERIALIZED] = encodeQuotes(current.take(80))
        }
    }

    suspend fun deleteQuote(quoteId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeQuotes(prefs[Keys.SAVED_QUOTES_SERIALIZED].orEmpty()).filterNot { it.id == quoteId }
            prefs[Keys.SAVED_QUOTES_SERIALIZED] = encodeQuotes(current)
        }
    }

    suspend fun addVocabWord(entry: VocabEntry) {
        context.dataStore.edit { prefs ->
            val current = decodeVocab(prefs[Keys.VOCAB_VAULT_SERIALIZED].orEmpty())
                .filterNot { it.word.equals(entry.word, ignoreCase = true) }
                .toMutableList()
            current.add(0, entry)
            prefs[Keys.VOCAB_VAULT_SERIALIZED] = encodeVocab(current.take(150))
        }
    }

    suspend fun deleteVocabWord(entryId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeVocab(prefs[Keys.VOCAB_VAULT_SERIALIZED].orEmpty()).filterNot { it.id == entryId }
            prefs[Keys.VOCAB_VAULT_SERIALIZED] = encodeVocab(current)
        }
    }

    suspend fun saveSoundVolumes(volumes: Map<String, Float>) {
        val encoded = volumes.entries
            .filter { it.value > 0.001f }
            .joinToString(";") { "${it.key}=${it.value}" }
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND_VOLUMES_SERIALIZED] = encoded
        }
    }

    private fun decodeVolumes(raw: String): Map<String, Float> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val vol = parts[1].toFloatOrNull()?.coerceIn(0f, 1f) ?: return@mapNotNull null
                parts[0] to vol
            } else null
        }.toMap()
    }

    private fun b64(s: String): String = Base64.encodeToString(s.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    private fun unb64(s: String): String = runCatching {
        String(Base64.decode(s, Base64.NO_WRAP), Charsets.UTF_8)
    }.getOrDefault("")

    private fun encodeQuotes(items: List<SavedQuote>): String =
        items.joinToString("\n") {
            listOf(b64(it.id), b64(it.bookTitle), b64(it.author), it.pageNumber.toString(), b64(it.text), it.createdAt.toString()).joinToString("|")
        }

    private fun decodeQuotes(raw: String): List<SavedQuote> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size == 6) {
                SavedQuote(
                    id = unb64(p[0]),
                    bookTitle = unb64(p[1]),
                    author = unb64(p[2]),
                    pageNumber = p[3].toIntOrNull() ?: 1,
                    text = unb64(p[4]),
                    createdAt = p[5].toLongOrNull() ?: 0L
                )
            } else null
        }
    }

    private fun encodeVocab(items: List<VocabEntry>): String =
        items.joinToString("\n") {
            listOf(b64(it.id), b64(it.word), b64(it.bookTitle), b64(it.note), it.createdAt.toString()).joinToString("|")
        }

    private fun decodeVocab(raw: String): List<VocabEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size == 5) {
                VocabEntry(
                    id = unb64(p[0]),
                    word = unb64(p[1]),
                    bookTitle = unb64(p[2]),
                    note = unb64(p[3]),
                    createdAt = p[4].toLongOrNull() ?: 0L
                )
            } else null
        }
    }
}
