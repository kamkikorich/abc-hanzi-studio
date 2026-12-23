package my.abchanzi.studio.tracing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class TracingEngineTest {

    private fun strokeL(): List<List<Point2D>> = listOf(
        listOf(Point2D(500f, 150f), Point2D(500f, 850f))
    )

    private fun strokeT(): List<List<Point2D>> = listOf(
        listOf(Point2D(500f, 150f), Point2D(500f, 850f)),
        listOf(Point2D(350f, 400f), Point2D(650f, 400f))
    )

    private fun strokeI(): List<List<Point2D>> = listOf(
        listOf(Point2D(500f, 380f), Point2D(500f, 850f)),
        listOf(Point2D(500f, 220f), Point2D(500f, 240f)) // dot < 80 units
    )

    private fun strokeJ(): List<List<Point2D>> = listOf(
        buildList {
            add(Point2D(560f, 360f))
            add(Point2D(560f, 700f))
            for (k in 0..12) {
                val angle = (k / 12f) * PI
                add(Point2D(440f + 120f * cos(angle).toFloat(), 700f + 120f * sin(angle).toFloat()))
            }
        },
        listOf(Point2D(560f, 210f), Point2D(560f, 225f)) // dot < 80 units
    )

    private fun strokeO(): List<List<Point2D>> = listOf(
        buildList {
            for (k in 0..24) {
                val angle = -PI / 2.0 - (k / 24f) * (2.0 * PI)
                add(Point2D(500f + 220f * cos(angle).toFloat(), 550f + 250f * sin(angle).toFloat()))
            }
        }
    )

    private fun traceStrokePerfectly(engine: TracingEngine, strokeIndex: Int): TracingEvent {
        val checkpoints = engine.strokes[strokeIndex].checkpoints
        var lastEvent = engine.onTouchDown(checkpoints.first())
        if (engine.strokes[strokeIndex].isShortStroke) return lastEvent
        for (i in 1 until checkpoints.size) {
            lastEvent = engine.onTouchMove(checkpoints[i])
            if (lastEvent is TracingEvent.StrokeCompleted || lastEvent is TracingEvent.ItemCompleted) {
                return lastEvent
            }
        }
        return lastEvent
    }

    @Test
    fun a2_validTraceProducesThreeStars() {
        val engine = TracingEngine(strokeT(), Difficulty.NORMAL)
        assertEquals(TracingEvent.StrokeCompleted(0), traceStrokePerfectly(engine, 0))
        assertEquals(TracingEvent.ItemCompleted(stars = 3, totalMistakes = 0), traceStrokePerfectly(engine, 1))
        assertTrue(engine.state.isItemCompleted)
        assertEquals(3, engine.state.starsEarned)
    }

    @Test
    fun a2_starsDecreaseByMistakeBuckets() {
        assertEquals(3, TracingEngine.computeStars(0))
        assertEquals(2, TracingEngine.computeStars(1))
        assertEquals(2, TracingEngine.computeStars(2))
        assertEquals(1, TracingEngine.computeStars(3))
        assertEquals(1, TracingEngine.computeStars(8))
    }

    @Test
    fun a3_reverseStartIsRejected() {
        val engine = TracingEngine(strokeL(), Difficulty.NORMAL)
        val event = engine.onTouchDown(Point2D(500f, 850f)) // bottom end instead of top start
        assertEquals(TracingEvent.Ignored, event)
        assertFalse(engine.state.isDrawing)
        assertEquals(0, engine.state.completedStrokeIndices.size)
    }

    @Test
    fun a4_secondStrokeStartedFirstIsRejected() {
        val engine = TracingEngine(strokeT(), Difficulty.NORMAL)
        val event = engine.onTouchDown(Point2D(350f, 400f)) // start of stroke 2
        assertEquals(TracingEvent.Ignored, event)
        assertEquals(0, engine.state.activeStrokeIndex)
        assertFalse(engine.state.isDrawing)
    }

    @Test
    fun a5_strayBeyondThresholdResetsActiveStrokeOnly() {
        val engine = TracingEngine(strokeT(), Difficulty.NORMAL)
        traceStrokePerfectly(engine, 0)
        assertEquals(setOf(0), engine.state.completedStrokeIndices)

        // Start stroke 2 validly, then stray > 1.8 * 90 = 162 units off path
        assertEquals(TracingEvent.StrokeStarted(1), engine.onTouchDown(Point2D(350f, 400f)))
        val strayEvent = engine.onTouchMove(Point2D(400f, 650f)) // 250 units away > 162
        assertTrue(strayEvent is TracingEvent.StrokeFailed)
        assertEquals(setOf(0), engine.state.completedStrokeIndices)
        assertEquals(1, engine.state.activeStrokeIndex)
        assertEquals(0, engine.state.checkpointIndex)
        assertEquals(1, engine.state.totalMistakes)
        assertFalse(engine.state.isDrawing)
    }

    @Test
    fun earlyLiftCountsMistakeAndTriggersDemoOnSecondMistake() {
        val engine = TracingEngine(strokeL(), Difficulty.NORMAL)

        engine.onTouchDown(Point2D(500f, 150f))
        val fail1 = engine.onTouchUp() as TracingEvent.StrokeFailed
        assertFalse(fail1.shouldReplayDemo)

        engine.onTouchDown(Point2D(500f, 150f))
        val fail2 = engine.onTouchUp() as TracingEvent.StrokeFailed
        assertTrue(fail2.shouldReplayDemo)
        assertEquals(2, engine.state.totalMistakes)

        // Complete cleanly afterwards -> 2 stars
        val done = traceStrokePerfectly(engine, 0)
        assertEquals(TracingEvent.ItemCompleted(stars = 2, totalMistakes = 2), done)
    }

    @Test
    fun a6_shortStrokesIAndJAndLoopOCanComplete() {
        val engineI = TracingEngine(strokeI(), Difficulty.NORMAL)
        assertEquals(TracingEvent.StrokeCompleted(0), traceStrokePerfectly(engineI, 0))
        // Single tap near dot completes short stroke immediately
        val dotEventI = engineI.onTouchDown(Point2D(520f, 230f))
        assertEquals(TracingEvent.ItemCompleted(stars = 3, totalMistakes = 0), dotEventI)

        val engineJ = TracingEngine(strokeJ(), Difficulty.NORMAL)
        assertEquals(TracingEvent.StrokeCompleted(0), traceStrokePerfectly(engineJ, 0))
        val dotEventJ = engineJ.onTouchDown(Point2D(550f, 215f))
        assertEquals(TracingEvent.ItemCompleted(stars = 3, totalMistakes = 0), dotEventJ)

        val engineO = TracingEngine(strokeO(), Difficulty.NORMAL)
        val first = engineO.strokes[0].checkpoints.first()
        val last = engineO.strokes[0].checkpoints.last()
        // Touching near start/end of closed loop must NOT instantly complete stroke
        assertEquals(TracingEvent.StrokeStarted(0), engineO.onTouchDown(first))
        val jumpAttempt = engineO.onTouchMove(last)
        assertFalse(jumpAttempt is TracingEvent.ItemCompleted)
        // Full trace around loop completes cleanly
        engineO.reset()
        assertEquals(TracingEvent.ItemCompleted(stars = 3, totalMistakes = 0), traceStrokePerfectly(engineO, 0))
    }

    @Test
    fun difficultyTolerancesMatchSpec() {
        assertEquals(120f, Difficulty.EASY.tolerance, 0.001f)
        assertEquals(90f, Difficulty.NORMAL.tolerance, 0.001f)
        assertEquals(60f, Difficulty.HARD.tolerance, 0.001f)

        val hardEngine = TracingEngine(strokeL(), Difficulty.HARD)
        assertEquals(TracingEvent.Ignored, hardEngine.onTouchDown(Point2D(575f, 150f))) // 75 > 60

        val easyEngine = TracingEngine(strokeL(), Difficulty.EASY)
        assertEquals(TracingEvent.StrokeStarted(0), easyEngine.onTouchDown(Point2D(610f, 150f))) // 110 <= 120
    }

    @Test
    fun hanziCoordinateConversionMatchesFormula() {
        val converted = StrokeResampler.convertHanziPoint(512f, 900f)
        assertEquals(500f, converted.x, 0.01f)
        assertEquals(0f, converted.y, 0.01f)

        val low = StrokeResampler.convertHanziPoint(0f, 0f)
        assertEquals(0f, low.x, 0.01f)
        assertEquals(900f * (1000f / 1024f), low.y, 0.01f)
    }

    @Test
    fun svgPathParserParsesHanziPathCommands() {
        val cmds = SvgPathData.parse("M 100 800 L 500 800 Q 600 750 650 700 Z")
        assertEquals(4, cmds.size)
        assertTrue(cmds[0] is SvgCommand.MoveTo)
        assertTrue(cmds[1] is SvgCommand.LineTo)
        assertTrue(cmds[2] is SvgCommand.QuadTo)
        assertTrue(cmds[3] is SvgCommand.Close)
    }
}
