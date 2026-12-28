package com.timmymango.pourover.wear.haptic

enum class HapticKind {
    CountdownTick,
    StageStart,
    BrewComplete,
}

data class HapticCue(
    val kind: HapticKind,
    val atElapsedSec: Double,
    val stageIndex: Int,
    val remainSec: Int? = null,
)

/**
 * Pure haptic planner so unit tests can assert trigger points without a Vibrator.
 *
 * Countdown pulses fire when remaining whole seconds first hit 5, 3, 2, then 1.
 * Stage-start double pulse fires when a pour stage begins (including bloom).
 * Completion pattern fires once when the brew finishes.
 */
object HapticPlanner {
    val COUNTDOWN_MARKS = listOf(5, 3, 2, 1)

    fun countdownRemainWhole(remainSec: Double): Int =
        kotlin.math.ceil(remainSec.coerceAtLeast(0.0)).toInt()

    fun crossedCountdownMarks(previousRemain: Double?, currentRemain: Double): List<Int> {
        if (currentRemain <= 0.0 && (previousRemain == null || previousRemain <= 0.0)) {
            return emptyList()
        }
        val now = if (currentRemain <= 0.0) 0 else countdownRemainWhole(currentRemain)
        val prev = previousRemain?.let {
            if (it <= 0.0) 0 else countdownRemainWhole(it)
        } ?: Int.MAX_VALUE
        if (prev <= now) return emptyList()
        return COUNTDOWN_MARKS.filter { mark -> mark < prev && mark >= now && currentRemain > 0.0 }
            .ifEmpty {
                COUNTDOWN_MARKS.filter { mark -> mark < prev && mark > now }
            }
    }

    fun shouldFireCountdown(previousRemain: Double?, currentRemain: Double): Int? =
        crossedCountdownMarks(previousRemain, currentRemain).firstOrNull()

    fun countdownCue(stageIndex: Int, remainWhole: Int, elapsedSec: Double): HapticCue =
        HapticCue(
            kind = HapticKind.CountdownTick,
            atElapsedSec = elapsedSec,
            stageIndex = stageIndex,
            remainSec = remainWhole,
        )

    fun stageStartCue(stageIndex: Int, elapsedSec: Double): HapticCue =
        HapticCue(
            kind = HapticKind.StageStart,
            atElapsedSec = elapsedSec,
            stageIndex = stageIndex,
        )

    fun completeCue(elapsedSec: Double): HapticCue =
        HapticCue(
            kind = HapticKind.BrewComplete,
            atElapsedSec = elapsedSec,
            stageIndex = -1,
        )
}

/** Waveform timings in milliseconds: [delay, on, off, on, ...]. */
object HapticPatterns {
    fun timings(kind: HapticKind): LongArray = when (kind) {
        HapticKind.CountdownTick -> longArrayOf(0, 42)
        HapticKind.StageStart -> longArrayOf(0, 90, 70, 140)
        HapticKind.BrewComplete -> longArrayOf(0, 180, 80, 180, 80, 360)
    }

    fun amplitudes(kind: HapticKind): IntArray = when (kind) {
        HapticKind.CountdownTick -> intArrayOf(0, 180)
        HapticKind.StageStart -> intArrayOf(0, 255, 0, 255)
        HapticKind.BrewComplete -> intArrayOf(0, 255, 0, 220, 0, 255)
    }
}
