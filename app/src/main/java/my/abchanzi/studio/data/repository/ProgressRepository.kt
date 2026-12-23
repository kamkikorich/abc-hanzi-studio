package my.abchanzi.studio.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import my.abchanzi.studio.data.model.AppProgress
import my.abchanzi.studio.data.model.UserSettings
import my.abchanzi.studio.tracing.Difficulty
import my.abchanzi.studio.util.LocaleHelper
import kotlin.math.max

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "abc_hanzi_progress")

/**
 * Pure best-star retention rule so it can be unit-tested cleanly without Android dependencies.
 */
object ProgressMath {
    fun mergeBestStars(current: Map<String, Int>, itemId: String, earnedStars: Int): Map<String, Int> {
        val clamped = earnedStars.coerceIn(1, 3)
        val best = max(current[itemId] ?: 0, clamped)
        return current + (itemId to best)
    }
}

class ProgressRepository(
    private val context: Context,
    private val dataStore: DataStore<Preferences> = context.studioDataStore
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val HAS_SELECTED_LANGUAGE = booleanPreferencesKey("has_selected_language")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        const val STAR_PREFIX = "star_"
    }

    val progressFlow: Flow<AppProgress> = dataStore.data.map { prefs ->
        val language = prefs[Keys.LANGUAGE] ?: LocaleHelper.getSavedLanguageSync(context)
        val hasSelected = prefs[Keys.HAS_SELECTED_LANGUAGE] ?: false
        val sound = prefs[Keys.SOUND_ENABLED] ?: true
        val difficultyName = prefs[Keys.DIFFICULTY] ?: Difficulty.NORMAL.name
        val difficulty = runCatching { Difficulty.valueOf(difficultyName) }.getOrDefault(Difficulty.NORMAL)

        val stars = buildMap {
            for ((key, value) in prefs.asMap()) {
                if (key.name.startsWith(Keys.STAR_PREFIX) && value is Int && value > 0) {
                    put(key.name.removePrefix(Keys.STAR_PREFIX), value.coerceIn(1, 3))
                }
            }
        }
        AppProgress(
            settings = UserSettings(
                languageCode = language,
                hasSelectedLanguage = hasSelected,
                soundEnabled = sound,
                difficulty = difficulty
            ),
            starsByItemId = stars
        )
    }

    suspend fun setLanguage(languageCode: String, markSelected: Boolean = true) {
        LocaleHelper.saveLanguageSync(context, languageCode)
        dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = languageCode
            if (markSelected) prefs[Keys.HAS_SELECTED_LANGUAGE] = true
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setDifficulty(difficulty: Difficulty) {
        dataStore.edit { prefs ->
            prefs[Keys.DIFFICULTY] = difficulty.name
        }
    }

    suspend fun recordStars(itemId: String, stars: Int) {
        val key = intPreferencesKey(Keys.STAR_PREFIX + itemId)
        val clamped = stars.coerceIn(1, 3)
        dataStore.edit { prefs ->
            val old = prefs[key] ?: 0
            if (clamped > old) {
                prefs[key] = clamped
            }
        }
    }

    suspend fun resetStars() {
        dataStore.edit { prefs ->
            val starKeys = prefs.asMap().keys.filter { it.name.startsWith(Keys.STAR_PREFIX) }
            starKeys.forEach { prefs.remove(it) }
        }
    }
}
