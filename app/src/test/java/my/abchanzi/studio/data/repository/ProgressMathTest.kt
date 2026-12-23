package my.abchanzi.studio.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressMathTest {
    @Test
    fun a8_keepsBestStarScoreOnly() {
        var map = emptyMap<String, Int>()
        map = ProgressMath.mergeBestStars(map, "lower_a", 2)
        assertEquals(2, map["lower_a"])

        // Lower replay score must NOT overwrite higher best score
        map = ProgressMath.mergeBestStars(map, "lower_a", 1)
        assertEquals(2, map["lower_a"])

        // Higher score updates best score
        map = ProgressMath.mergeBestStars(map, "lower_a", 3)
        assertEquals(3, map["lower_a"])
    }
}
