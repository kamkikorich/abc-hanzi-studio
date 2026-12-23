package my.abchanzi.studio.tracing

import kotlin.math.min

data class TracingState(
    val activeStrokeIndex: Int = 0,
    val completedStrokeIndices: Set<Int> = emptySet(),
    val checkpointIndex: Int = 0,
    val isDrawing: Boolean = false,
    val totalMistakes: Int = 0,
    val currentStrokeMistakes: Int = 0,
    val isItemCompleted: Boolean = false,
    val starsEarned: Int = 0,
    val activeTrail: List<Point2D> = emptyList()
)

sealed interface TracingEvent {
    data object Ignored : TracingEvent
    data class StrokeStarted(val strokeIndex: Int) : TracingEvent
    data class ProgressUpdated(val strokeIndex: Int, val checkpointIndex: Int, val totalCheckpoints: Int) : TracingEvent
    data class StrokeCompleted(val strokeIndex: Int) : TracingEvent
    data class StrokeFailed(val strokeIndex: Int, val shouldReplayDemo: Boolean) : TracingEvent
    data class ItemCompleted(val stars: Int, val totalMistakes: Int) : TracingEvent
}

/**
 * Pure Kotlin tracing engine enforcing PRD Section 7 rules in the 1000x1000 grid.
 */
class TracingEngine(
    rawStrokes: List<List<Point2D>>,
    difficulty: Difficulty = Difficulty.NORMAL
) {
    init {
        require(rawStrokes.isNotEmpty()) { "Item must have at least one stroke" }
    }

    val strokes: List<ResampledStroke> = rawStrokes.map { StrokeResampler.resample(it) }
    var difficulty: Difficulty = difficulty
        private set

    var state: TracingState = TracingState()
        private set

    val tolerance: Float
        get() = difficulty.tolerance

    val maxOffPathDistance: Float
        get() = tolerance * OFF_PATH_MULTIPLIER

    fun updateDifficulty(newDifficulty: Difficulty) {
        difficulty = newDifficulty
    }

    fun reset() {
        state = TracingState()
    }

    fun onTouchDown(point: Point2D): TracingEvent {
        if (state.isItemCompleted) return TracingEvent.Ignored
        val stroke = strokes.getOrNull(state.activeStrokeIndex) ?: return TracingEvent.Ignored
        val startPoint = stroke.checkpoints.first()

        // Rule 2: stroke starts only if first touch is within T of its first checkpoint.
        // This naturally rejects reverse starts (A3) and out-of-order strokes (A4).
        if (point.distanceTo(startPoint) > tolerance) {
            return TracingEvent.Ignored
        }

        // Rule 6: short strokes (< 80 units, e.g. dots on i and j) complete on a single tap within T.
        if (stroke.isShortStroke) {
            return completeActiveStroke()
        }

        state = state.copy(
            isDrawing = true,
            checkpointIndex = 0,
            activeTrail = listOf(point)
        )
        return TracingEvent.StrokeStarted(state.activeStrokeIndex)
    }

    fun onTouchMove(point: Point2D): TracingEvent {
        if (!state.isDrawing || state.isItemCompleted) return TracingEvent.Ignored
        val stroke = strokes.getOrNull(state.activeStrokeIndex) ?: return TracingEvent.Ignored

        // Rule 4: if finger strays farther than 1.8 * T from the stroke path, fail and retry this stroke only.
        if (stroke.minDistanceToPolyline(point) > maxOffPathDistance) {
            return failActiveStroke()
        }

        val updatedTrail = state.activeTrail + point

        // Rule 3: sequential checkpoints with max forward jump of 3 points.
        val lastIdx = stroke.checkpoints.lastIndex
        val searchEnd = min(lastIdx, state.checkpointIndex + MAX_CHECKPOINT_JUMP)
        var advancedIndex = state.checkpointIndex
        for (j in searchEnd downTo state.checkpointIndex + 1) {
            if (point.distanceTo(stroke.checkpoints[j]) <= tolerance) {
                advancedIndex = j
                break
            }
        }

        state = state.copy(
            checkpointIndex = advancedIndex,
            activeTrail = updatedTrail
        )

        // Rule 5: stroke completes once the final checkpoint is reached.
        if (advancedIndex >= lastIdx) {
            return completeActiveStroke()
        }

        return TracingEvent.ProgressUpdated(
            strokeIndex = state.activeStrokeIndex,
            checkpointIndex = advancedIndex,
            totalCheckpoints = stroke.checkpoints.size
        )
    }

    fun onTouchUp(): TracingEvent {
        if (!state.isDrawing || state.isItemCompleted) return TracingEvent.Ignored
        // Rule 4: lifting before reaching the final checkpoint counts as a mistake and retries this stroke only.
        return failActiveStroke()
    }

    private fun completeActiveStroke(): TracingEvent {
        val completedIndex = state.activeStrokeIndex
        val newCompleted = state.completedStrokeIndices + completedIndex
        val nextIndex = completedIndex + 1

        return if (nextIndex >= strokes.size) {
            val stars = computeStars(state.totalMistakes)
            state = state.copy(
                activeStrokeIndex = nextIndex,
                completedStrokeIndices = newCompleted,
                checkpointIndex = 0,
                isDrawing = false,
                currentStrokeMistakes = 0,
                isItemCompleted = true,
                starsEarned = stars,
                activeTrail = emptyList()
            )
            TracingEvent.ItemCompleted(stars = stars, totalMistakes = state.totalMistakes)
        } else {
            state = state.copy(
                activeStrokeIndex = nextIndex,
                completedStrokeIndices = newCompleted,
                checkpointIndex = 0,
                isDrawing = false,
                currentStrokeMistakes = 0,
                activeTrail = emptyList()
            )
            TracingEvent.StrokeCompleted(strokeIndex = completedIndex)
        }
    }

    private fun failActiveStroke(): TracingEvent {
        val failedIndex = state.activeStrokeIndex
        val newTotalMistakes = state.totalMistakes + 1
        val newStrokeMistakes = state.currentStrokeMistakes + 1
        // Rule 10: after 2 mistakes on the same stroke, replay demo for that stroke.
        val replayDemo = newStrokeMistakes >= DEMO_REPLAY_THRESHOLD &&
            newStrokeMistakes % DEMO_REPLAY_THRESHOLD == 0

        state = state.copy(
            checkpointIndex = 0,
            isDrawing = false,
            totalMistakes = newTotalMistakes,
            currentStrokeMistakes = newStrokeMistakes,
            activeTrail = emptyList()
        )
        return TracingEvent.StrokeFailed(
            strokeIndex = failedIndex,
            shouldReplayDemo = replayDemo
        )
    }

    companion object {
        const val OFF_PATH_MULTIPLIER = 1.8f
        const val MAX_CHECKPOINT_JUMP = 3
        const val DEMO_REPLAY_THRESHOLD = 2

        /**
         * Rule 9: 0 mistakes = 3 stars, 1-2 mistakes = 2 stars, 3+ mistakes = 1 star.
         */
        fun computeStars(mistakes: Int): Int = when {
            mistakes <= 0 -> 3
            mistakes <= 2 -> 2
            else -> 1
        }
    }
}
