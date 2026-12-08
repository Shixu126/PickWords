package com.shixu.pickwords.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shixu.pickwords.model.AppSettings
import com.shixu.pickwords.model.ColorStyle
import com.shixu.pickwords.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "pickwords_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val dailyNewLimit = intPreferencesKey("daily_new_limit")
        val dailyReviewLimit = intPreferencesKey("daily_review_limit")
        val optionCount = intPreferencesKey("option_count")
        val themeMode = stringPreferencesKey("theme_mode")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val colorStyle = stringPreferencesKey("color_style")
        val currentBookId = longPreferencesKey("current_book_id")
        val autoUpdateCheck = booleanPreferencesKey("auto_update_check")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map(::readSettings)

    val autoUpdateCheck: Flow<Boolean> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw error
        }
        .map { preferences -> preferences[Keys.autoUpdateCheck] ?: false }

    suspend fun snapshot(): AppSettings = settings.first()

    private fun readSettings(preferences: Preferences): AppSettings {
        val rawTheme = preferences[Keys.themeMode]
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        val currentBook = preferences[Keys.currentBookId] ?: -1L
        val colorStyle = ColorStyle.entries.firstOrNull { it.name == preferences[Keys.colorStyle] }
            ?: ColorStyle.FOREST
        return AppSettings(
            dailyNewLimit = (preferences[Keys.dailyNewLimit] ?: 20).coerceIn(0, 500),
            dailyReviewLimit = (preferences[Keys.dailyReviewLimit] ?: 20).coerceIn(0, 500),
            optionCount = (preferences[Keys.optionCount] ?: 4).coerceIn(3, 4),
            themeMode = theme,
            dynamicColor = preferences[Keys.dynamicColor] ?: true,
            colorStyle = colorStyle,
            currentBookId = currentBook.takeIf { it > 0L }
        )
    }

    suspend fun setDailyNewLimit(value: Int) {
        context.settingsDataStore.edit { it[Keys.dailyNewLimit] = value.coerceIn(0, 500) }
    }

    suspend fun setDailyReviewLimit(value: Int) {
        context.settingsDataStore.edit { it[Keys.dailyReviewLimit] = value.coerceIn(0, 500) }
    }

    suspend fun setOptionCount(value: Int) {
        context.settingsDataStore.edit { it[Keys.optionCount] = value.coerceIn(3, 4) }
    }

    suspend fun setThemeMode(value: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.themeMode] = value.name }
    }

    suspend fun setDynamicColor(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.dynamicColor] = value }
    }

    suspend fun setColorStyle(value: ColorStyle) {
        context.settingsDataStore.edit { it[Keys.colorStyle] = value.name }
    }

    suspend fun setAutoUpdateCheck(value: Boolean) {
        context.settingsDataStore.edit { it[Keys.autoUpdateCheck] = value }
    }

    suspend fun setCurrentBookId(bookId: Long?) {
        context.settingsDataStore.edit {
            if (bookId != null && bookId > 0L) it[Keys.currentBookId] = bookId
            else it.remove(Keys.currentBookId)
        }
    }

    /** Used only by a validated full-backup restore. */
    suspend fun restoreSettings(settings: AppSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.dailyNewLimit] = settings.dailyNewLimit.coerceIn(0, 500)
            prefs[Keys.dailyReviewLimit] = settings.dailyReviewLimit.coerceIn(0, 500)
            prefs[Keys.optionCount] = settings.optionCount.coerceIn(3, 4)
            prefs[Keys.themeMode] = settings.themeMode.name
            prefs[Keys.dynamicColor] = settings.dynamicColor
            prefs[Keys.colorStyle] = settings.colorStyle.name
            val bookId = settings.currentBookId
            if (bookId != null && bookId > 0L) prefs[Keys.currentBookId] = bookId
            else prefs.remove(Keys.currentBookId)
        }
    }
}