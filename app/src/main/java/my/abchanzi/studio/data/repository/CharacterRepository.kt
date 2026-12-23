package my.abchanzi.studio.data.repository

import android.content.Context
import kotlinx.serialization.json.Json
import my.abchanzi.studio.data.model.HanziIndexEntry
import my.abchanzi.studio.data.model.HanziRawJson
import my.abchanzi.studio.data.model.LatinLetterDto
import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.data.model.TracingItem
import my.abchanzi.studio.tracing.Point2D
import my.abchanzi.studio.tracing.StrokeResampler
import java.io.InputStream

/**
 * Loads all 84 MVP items (26 lowercase + 26 uppercase + 32 Hanzi) once into RAM for 0ms transitions.
 */
class CharacterRepository(
    private val openAsset: (String) -> InputStream
) {
    private val json = Json { ignoreUnknownKeys = true }

    private var cachedLower: List<TracingItem>? = null
    private var cachedUpper: List<TracingItem>? = null
    private var cachedHanzi: List<TracingItem>? = null

    fun loadCategory(category: ScriptCategory): List<TracingItem> = when (category) {
        ScriptCategory.LOWER -> cachedLower ?: loadLatin("latin/lower.json", ScriptCategory.LOWER).also { cachedLower = it }
        ScriptCategory.UPPER -> cachedUpper ?: loadLatin("latin/upper.json", ScriptCategory.UPPER).also { cachedUpper = it }
        ScriptCategory.HANZI -> cachedHanzi ?: loadHanzi().also { cachedHanzi = it }
    }

    fun loadAll(): List<TracingItem> =
        loadCategory(ScriptCategory.LOWER) +
            loadCategory(ScriptCategory.UPPER) +
            loadCategory(ScriptCategory.HANZI)

    fun findById(id: String): TracingItem? = loadAll().firstOrNull { it.id == id }

    fun nextAfter(item: TracingItem): TracingItem? {
        val list = loadCategory(item.category)
        val idx = list.indexOfFirst { it.id == item.id }
        return if (idx in 0 until list.lastIndex) list[idx + 1] else null
    }

    fun readArphicLicense(): String =
        openAsset("licenses/arphic_public_license.txt").bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun loadLatin(assetPath: String, category: ScriptCategory): List<TracingItem> {
        val raw = openAsset(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val dtos = json.decodeFromString<List<LatinLetterDto>>(raw)
        val prefix = if (category == ScriptCategory.LOWER) "lower" else "upper"
        return dtos.map { dto ->
            TracingItem(
                id = "${prefix}_${dto.char.lowercase()}",
                category = category,
                glyph = dto.char,
                strokes = dto.strokes.map { stroke ->
                    stroke.map { pair -> Point2D(pair[0], pair[1]) }
                },
                word = dto.word,
                emoji = dto.emoji
            )
        }
    }

    private fun loadHanzi(): List<TracingItem> {
        val indexRaw = openAsset("hanzi/index.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val entries = json.decodeFromString<List<HanziIndexEntry>>(indexRaw)
        return entries.map { entry ->
            val rawText = openAsset("hanzi/${entry.id}.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val raw = json.decodeFromString<HanziRawJson>(rawText)
            val convertedMedians = raw.medians.map { stroke ->
                stroke.map { pair -> StrokeResampler.convertHanziPoint(pair[0], pair[1]) }
            }
            TracingItem(
                id = entry.id,
                category = ScriptCategory.HANZI,
                glyph = entry.glyph,
                strokes = convertedMedians,
                svgStrokeOutlines = raw.strokes,
                word = entry.word,
                pinyin = entry.pinyin,
                theme = entry.theme,
                emoji = entry.emoji
            )
        }
    }

    companion object {
        fun fromContext(context: Context): CharacterRepository =
            CharacterRepository { path -> context.assets.open(path) }
    }
}
