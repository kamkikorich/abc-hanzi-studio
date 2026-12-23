package my.abchanzi.studio.data.model

import kotlinx.serialization.Serializable
import my.abchanzi.studio.tracing.Difficulty
import my.abchanzi.studio.tracing.Point2D

@Serializable
enum class ScriptCategory {
    LOWER,
    UPPER,
    HANZI
}

@Serializable
data class LocalizedWord(
    val ms: String = "",
    val en: String = "",
    val zh: String = ""
) {
    fun forLanguage(languageCode: String): String = when (languageCode) {
        "ms" -> ms
        "zh-CN" -> zh
        else -> en
    }
}

@Serializable
data class LatinLetterDto(
    val char: String,
    val strokes: List<List<List<Float>>>,
    val word: LocalizedWord,
    val emoji: String = ""
)

@Serializable
data class HanziIndexEntry(
    val id: String,
    val glyph: String,
    val pinyin: String,
    val theme: String,
    val word: LocalizedWord,
    val emoji: String = ""
)

@Serializable
data class HanziRawJson(
    val strokes: List<String>,
    val medians: List<List<List<Float>>>
)

data class TracingItem(
    val id: String,
    val category: ScriptCategory,
    val glyph: String,
    val strokes: List<List<Point2D>>,
    val svgStrokeOutlines: List<String> = emptyList(),
    val word: LocalizedWord = LocalizedWord(),
    val pinyin: String = "",
    val theme: String = "",
    val emoji: String = ""
) {
    val audioId: String
        get() = when (category) {
            ScriptCategory.HANZI -> id.lowercase()
            ScriptCategory.LOWER -> "lower_${glyph.lowercase()}"
            ScriptCategory.UPPER -> "upper_${glyph.lowercase()}"
        }

    val pronunciationKey: String
        get() = when (category) {
            ScriptCategory.HANZI -> id.lowercase() // e.g. u4e00
            ScriptCategory.LOWER, ScriptCategory.UPPER -> glyph.lowercase()
        }
}

data class UserSettings(
    val languageCode: String = "en",
    val hasSelectedLanguage: Boolean = false,
    val soundEnabled: Boolean = true,
    val difficulty: Difficulty = Difficulty.NORMAL
)

data class AppProgress(
    val settings: UserSettings = UserSettings(),
    val starsByItemId: Map<String, Int> = emptyMap()
) {
    val totalStars: Int
        get() = starsByItemId.values.sum()

    fun starsFor(itemId: String): Int = starsByItemId[itemId] ?: 0
}
