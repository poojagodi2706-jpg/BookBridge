package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bookBridgeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bookbridge_preferences"
)

enum class AppThemeMode(val storageKey: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    EYE_PROTECT("eye_protect", "Eye Protect");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: LIGHT
    }
}

data class ReaderComfortSettings(
    val fontSizeSp: Float = 18f,
    val lineSpacingMultiplier: Float = 1.65f,
    val wideMargins: Boolean = true,
    val forceWarmReadingPaper: Boolean = false
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SESSION_USER_ID = longPreferencesKey("session_user_id")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size")
        val READER_LINE_SPACING = floatPreferencesKey("reader_line_spacing")
        val READER_WIDE_MARGINS = booleanPreferencesKey("reader_wide_margins")
        val READER_WARM_PAPER = booleanPreferencesKey("reader_warm_paper")
    }

    val themeMode: Flow<AppThemeMode> = context.bookBridgeDataStore.data.map { prefs ->
        AppThemeMode.fromKey(prefs[Keys.THEME_MODE])
    }

    val sessionUserId: Flow<Long?> = context.bookBridgeDataStore.data.map { prefs ->
        prefs[Keys.SESSION_USER_ID]?.takeIf { it > 0L }
    }

    val readerSettings: Flow<ReaderComfortSettings> = context.bookBridgeDataStore.data.map { prefs ->
        ReaderComfortSettings(
            fontSizeSp = (prefs[Keys.READER_FONT_SIZE] ?: 18f).coerceIn(14f, 26f),
            lineSpacingMultiplier = (prefs[Keys.READER_LINE_SPACING] ?: 1.65f).coerceIn(1.3f, 2.2f),
            wideMargins = prefs[Keys.READER_WIDE_MARGINS] ?: true,
            forceWarmReadingPaper = prefs[Keys.READER_WARM_PAPER] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.bookBridgeDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun setSessionUserId(userId: Long?) {
        context.bookBridgeDataStore.edit { prefs ->
            if (userId != null && userId > 0L) {
                prefs[Keys.SESSION_USER_ID] = userId
            } else {
                prefs.remove(Keys.SESSION_USER_ID)
            }
        }
    }

    suspend fun updateReaderSettings(transform: (ReaderComfortSettings) -> ReaderComfortSettings) {
        context.bookBridgeDataStore.edit { prefs ->
            val current = ReaderComfortSettings(
                fontSizeSp = (prefs[Keys.READER_FONT_SIZE] ?: 18f).coerceIn(14f, 26f),
                lineSpacingMultiplier = (prefs[Keys.READER_LINE_SPACING] ?: 1.65f).coerceIn(1.3f, 2.2f),
                wideMargins = prefs[Keys.READER_WIDE_MARGINS] ?: true,
                forceWarmReadingPaper = prefs[Keys.READER_WARM_PAPER] ?: false
            )
            val updated = transform(current)
            prefs[Keys.READER_FONT_SIZE] = updated.fontSizeSp.coerceIn(14f, 26f)
            prefs[Keys.READER_LINE_SPACING] = updated.lineSpacingMultiplier.coerceIn(1.3f, 2.2f)
            prefs[Keys.READER_WIDE_MARGINS] = updated.wideMargins
            prefs[Keys.READER_WARM_PAPER] = updated.forceWarmReadingPaper
        }
    }
}
