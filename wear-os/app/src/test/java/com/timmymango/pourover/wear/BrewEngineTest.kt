package com.timmymango.pourover.wear

import com.timmymango.pourover.wear.data.Recipes
import com.timmymango.pourover.wear.haptic.HapticKind
import com.timmymango.pourover.wear.timer.BrewEngine
import com.timmymango.pourover.wear.timer.BrewStatus
import com.timmymango.pourover.wear.timer.PourPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrewEngineTest {
    private class FakeClock(var now: Long = 0L) {
        fun ms(): Long = now
        fun advance(seconds: Double) {
            now += (seconds * 1000.0).toLong()
        }
    }

    private fun engine(clock: FakeClock) = BrewEngine(Recipes.kenyaAa46, clock::ms)

    @Test
    fun startBeginsBloomAndKeepsScreenOn() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        val snap = brew.tick()
        assertEquals(BrewStatus.Running, snap.status)
        assertEquals(0, snap.stageIndex)
        assertEquals("悶蒸 40g", snap.headline)
        assertEquals(PourPhase.Pouring, snap.phase)
        assertTrue(snap.keepScreenOn)
        assertEquals(45.0, snap.countdownRemainSec!!, 0.05)
        assertTrue(snap.hapticCues.any { it.kind == HapticKind.StageStart && it.stageIndex == 0 })
    }

    @Test
    fun pauseClearsKeepScreenOnAndFreezesElapsed() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        clock.advance(10.0)
        brew.tick()
        brew.pause()
        clock.advance(8.0)
        val paused = brew.tick()
        assertEquals(BrewStatus.Paused, paused.status)
        assertEquals(10.0, paused.elapsedSec, 0.05)
        assertFalse(paused.keepScreenOn)
        brew.resume()
        clock.advance(2.0)
        val resumed = brew.tick()
        assertEquals(12.0, resumed.elapsedSec, 0.05)
        assertTrue(resumed.keepScreenOn)
    }

    @Test
    fun waterStopStartsIntegerRestCountUpWithoutSuffix() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        clock.advance(12.0)
        brew.tick()
        brew.markWaterStop()
        clock.advance(7.4)
        val snap = brew.tick()
        assertEquals(PourPhase.Resting, snap.phase)
        assertEquals(7, snap.currentRestSec)
        assertEquals("第1段 → 95g", snap.headline)
        assertEquals(7, snap.stageRestSec[0])
    }

    @Test
    fun countdownTurnsUrgentInFinalFiveSeconds() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        clock.advance(40.2)
        val snap = brew.tick()
        assertTrue(snap.urgent)
        assertEquals(4.8, snap.countdownRemainSec!!, 0.05)
        assertTrue(snap.countdownProgress < 0.12f)
    }

    @Test
    fun autoAdvancesAtScheduledPourTimes() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        brew.tick()
        clock.advance(45.0)
        val snap = brew.tick()
        assertEquals(1, snap.stageIndex)
        assertEquals("第1段 95g", snap.headline)
        assertEquals(PourPhase.Pouring, snap.phase)
        assertTrue(snap.hapticCues.any { it.kind == HapticKind.StageStart && it.stageIndex == 1 })
    }

    @Test
    fun hapticCountdownFiresAtFiveThreeTwoOne() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        brew.tick()
        val marks = mutableListOf<Int>()
        listOf(40.0, 42.0, 43.0, 44.0).forEach { at ->
            clock.now = (at * 1000).toLong()
            val snap = brew.tick()
            snap.hapticCues
                .filter { it.kind == HapticKind.CountdownTick }
                .mapNotNull { it.remainSec }
                .forEach { marks += it }
        }
        assertEquals(listOf(5, 3, 2, 1), marks)
    }

    @Test
    fun skipStageAndReset() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        clock.advance(10.0)
        brew.nextStage()
        val skipped = brew.tick()
        assertEquals(1, skipped.stageIndex)
        brew.reset()
        val idle = brew.snapshot()
        assertEquals(BrewStatus.Idle, idle.status)
        assertEquals(-1, idle.stageIndex)
        assertFalse(idle.keepScreenOn)
        assertEquals(0.0, idle.elapsedSec, 0.0)
    }

    @Test
    fun finishAtTargetTimeWithCompletionHaptic() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.start()
        brew.tick()
        clock.advance(210.0)
        val snap = brew.tick()
        assertEquals(BrewStatus.Finished, snap.status)
        assertEquals("沖煮完成", snap.headline)
        assertFalse(snap.keepScreenOn)
        assertTrue(snap.hapticCues.any { it.kind == HapticKind.BrewComplete })
    }

    @Test
    fun yunnanLastStageWaitsForWaterLevel() {
        val clock = FakeClock()
        val brew = BrewEngine(Recipes.yunnanThree, clock::ms)
        brew.start()
        brew.tick()
        clock.advance(30.0)
        val second = brew.tick()
        assertEquals(1, second.stageIndex)
        clock.advance(20.0)
        val waiting = brew.tick()
        assertEquals(1, waiting.stageIndex)
        assertNull(waiting.countdownRemainSec)
        brew.nextStage()
        val last = brew.tick()
        assertEquals(2, last.stageIndex)
        assertEquals("第2段 225g", last.headline)
    }

    @Test
    fun playPauseFromIdleStartsBrew() {
        val clock = FakeClock()
        val brew = engine(clock)
        brew.togglePause()
        assertEquals(BrewStatus.Running, brew.status)
        brew.togglePause()
        assertEquals(BrewStatus.Paused, brew.status)
        brew.togglePause()
        assertEquals(BrewStatus.Running, brew.status)
    }
}
