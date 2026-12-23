package my.abchanzi.studio.util

object ParentGateLogic {
    const val REQUIRED_HOLD_MS = 3000L

    fun holdProgress(elapsedMs: Long): Float =
        (elapsedMs.coerceAtLeast(0L).toFloat() / REQUIRED_HOLD_MS.toFloat()).coerceIn(0f, 1f)

    fun isHoldComplete(elapsedMs: Long): Boolean = elapsedMs >= REQUIRED_HOLD_MS

    data class AdditionChallenge(val a: Int, val b: Int) {
        val answer: Int get() = a + b
        fun isCorrect(candidate: Int): Boolean = candidate == answer
    }
}
