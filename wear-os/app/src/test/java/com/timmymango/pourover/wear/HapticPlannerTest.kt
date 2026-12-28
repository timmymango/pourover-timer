package com.timmymango.pourover.wear

import com.timmymango.pourover.wear.haptic.HapticKind
import com.timmymango.pourover.wear.haptic.HapticPatterns
import com.timmymango.pourover.wear.haptic.HapticPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticPlannerTest {
    @Test
    fun countdownMarksAreFiveThreeTwoOne() {
        assertEquals(listOf(5, 3, 2, 1), HapticPlanner.COUNTDOWN_MARKS)
        assertEquals(listOf(5), HapticPlanner.crossedCountdownMarks(5.2, 5.0))
        assertEquals(listOf(3), HapticPlanner.crossedCountdownMarks(3.1, 3.0))
        assertEquals(listOf(2), HapticPlanner.crossedCountdownMarks(2.2, 2.0))
        assertEquals(listOf(1), HapticPlanner.crossedCountdownMarks(1.4, 1.0))
        assertEquals(emptyList<Int>(), HapticPlanner.crossedCountdownMarks(4.2, 4.0))
        assertEquals(listOf(5, 3), HapticPlanner.crossedCountdownMarks(5.4, 3.0))
    }

    @Test
    fun patternsAreDistinct() {
        val tick = HapticPatterns.timings(HapticKind.CountdownTick)
        val stage = HapticPatterns.timings(HapticKind.StageStart)
        val done = HapticPatterns.timings(HapticKind.BrewComplete)
        assertEquals(2, tick.size)
        assertTrue(stage.size > tick.size)
        assertTrue(done.size > stage.size)
        assertEquals(stage.size, HapticPatterns.amplitudes(HapticKind.StageStart).size)
        assertEquals(done.size, HapticPatterns.amplitudes(HapticKind.BrewComplete).size)
    }
}
