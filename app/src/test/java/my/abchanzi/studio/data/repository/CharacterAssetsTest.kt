package my.abchanzi.studio.data.repository

import my.abchanzi.studio.data.model.ScriptCategory
import my.abchanzi.studio.tracing.Difficulty
import my.abchanzi.studio.tracing.StrokeResampler
import my.abchanzi.studio.tracing.SvgPathData
import my.abchanzi.studio.tracing.TracingEngine
import my.abchanzi.studio.tracing.TracingEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileInputStream

class CharacterAssetsTest {

    private fun openAssetFromDisk(relativePath: String): FileInputStream {
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Asset not found: $relativePath (cwd=${File(".").absolutePath})")
        return FileInputStream(file)
    }

    @Test
    fun a10_all84ItemsLoadWithValidStrokesAndOutlines() {
        val repo = CharacterRepository(::openAssetFromDisk)
        val lower = repo.loadCategory(ScriptCategory.LOWER)
        val upper = repo.loadCategory(ScriptCategory.UPPER)
        val hanzi = repo.loadCategory(ScriptCategory.HANZI)

        assertEquals("Expected 26 lowercase letters", 26, lower.size)
        assertEquals("Expected 26 uppercase letters", 26, upper.size)
        assertEquals("Expected 32 Hanzi characters", 32, hanzi.size)

        val all = lower + upper + hanzi
        assertEquals(84, all.size)

        for (item in all) {
            assertTrue("${item.id} must have >= 1 stroke", item.strokes.isNotEmpty())
            item.strokes.forEachIndexed { idx, pts ->
                assertTrue("${item.id} stroke $idx must have >= 2 points", pts.size >= 2)
                for (pt in pts) {
                    assertTrue("${item.id} point X out of sane range: ${pt.x}", pt.x in -100f..1100f)
                    assertTrue("${item.id} point Y out of sane range: ${pt.y}", pt.y in -150f..1150f)
                }
            }
            if (item.category == ScriptCategory.HANZI) {
                assertEquals(
                    "Hanzi ${item.id} stroke outline count must match median count",
                    item.svgStrokeOutlines.size,
                    item.strokes.size
                )
                for (svg in item.svgStrokeOutlines) {
                    val cmds = SvgPathData.parse(svg)
                    assertTrue("Hanzi ${item.id} SVG path must parse non-empty", cmds.isNotEmpty())
                }
            }
        }
    }

    @Test
    fun a6_realAssetLettersIJAndOCompleteCleanly() {
        val repo = CharacterRepository(::openAssetFromDisk)
        for (id in listOf("lower_i", "lower_j", "lower_o")) {
            val item = repo.findById(id) ?: error("Missing $id")
            val engine = TracingEngine(item.strokes, Difficulty.NORMAL)
            var lastEvent: TracingEvent = TracingEvent.Ignored
            for (strokeIdx in engine.strokes.indices) {
                val resampled = engine.strokes[strokeIdx]
                lastEvent = engine.onTouchDown(resampled.checkpoints.first())
                if (!resampled.isShortStroke) {
                    for (k in 1 until resampled.checkpoints.size) {
                        lastEvent = engine.onTouchMove(resampled.checkpoints[k])
                        if (lastEvent is TracingEvent.StrokeCompleted || lastEvent is TracingEvent.ItemCompleted) {
                            break
                        }
                    }
                }
            }
            assertEquals("Failed completing $id", TracingEvent.ItemCompleted(stars = 3, totalMistakes = 0), lastEvent)
        }
    }

    @Test
    fun latinCurvedLettersHaveAtLeast12PointsPerCurve() {
        val repo = CharacterRepository(::openAssetFromDisk)
        val curvedIds = listOf("lower_a", "lower_c", "lower_o", "lower_s", "upper_c", "upper_o", "upper_s")
        for (id in curvedIds) {
            val item = repo.findById(id) ?: error("Missing $id")
            val curvedStroke = item.strokes.maxByOrNull { it.size }!!
            assertTrue("$id curve must have >= 12 points (got ${curvedStroke.size})", curvedStroke.size >= 12)
        }
    }

    @Test
    fun arphicLicenseAssetIsPresentAndNonEmpty() {
        val repo = CharacterRepository(::openAssetFromDisk)
        val license = repo.readArphicLicense()
        assertTrue(license.contains("ARPHIC PUBLIC LICENSE"))
        assertFalse(license.isBlank())
    }
}
