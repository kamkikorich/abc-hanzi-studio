package my.abchanzi.studio.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentGateLogicTest {
    @Test
    fun a9_singleTapNeverUnlocksParentGate() {
        assertFalse(ParentGateLogic.isHoldComplete(0L))
        assertFalse(ParentGateLogic.isHoldComplete(250L))
        assertFalse(ParentGateLogic.isHoldComplete(2999L))
        assertTrue(ParentGateLogic.isHoldComplete(3000L))
        assertEquals(0.5f, ParentGateLogic.holdProgress(1500L), 0.001f)
        assertEquals(1.0f, ParentGateLogic.holdProgress(4000L), 0.001f)
    }

    @Test
    fun additionChallengeValidatesAnswer() {
        val c = ParentGateLogic.AdditionChallenge(7, 5)
        assertFalse(c.isCorrect(11))
        assertTrue(c.isCorrect(12))
    }
}
