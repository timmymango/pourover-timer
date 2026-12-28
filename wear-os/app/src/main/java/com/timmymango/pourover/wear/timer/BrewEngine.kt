package com.timmymango.pourover.wear.timer

import com.timmymango.pourover.wear.data.Recipe
import com.timmymango.pourover.wear.data.StagePlan
import com.timmymango.pourover.wear.data.formatClock
import com.timmymango.pourover.wear.data.formatCountdown
import com.timmymango.pourover.wear.haptic.HapticCue
import com.timmymango.pourover.wear.haptic.HapticPlanner
import kotlin.math.max

enum class BrewStatus { Idle, Running, Paused, Finished }

enum class PourPhase { Pouring, Resting }

data class StageRuntime(
    val startedAtSec: Double,
    val stopAtSec: Double? = null,
)

data class BrewSnapshot(
    val status: BrewStatus,
    val recipe: Recipe,
    val elapsedSec: Double,
    val stageIndex: Int,
    val phase: PourPhase,
    val stage: StagePlan?,
    val nextStage: StagePlan?,
    val countdownRemainSec: Double?,
    val countdownSpanSec: Double?,
    val countdownProgress: Float,
    val urgent: Boolean,
    val due: Boolean,
    val currentRestSec: Int?,
    val stageRestSec: List<Int?>,
    val keepScreenOn: Boolean,
    val headline: String,
    val subhead: String,
    val countdownLabel: String,
    val elapsedLabel: String,
    val primaryAction: String,
    val hapticCues: List<HapticCue>,
)

/**
 * Deterministic brew timer matching the web app:
 * 悶蒸 / 第N段 labels, cumulative water, scheduled pours, 斷水 count-up.
 */
class BrewEngine(
    val recipe: Recipe,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    var status: BrewStatus = BrewStatus.Idle
        private set
    var stageIndex: Int = -1
        private set
    var phase: PourPhase = PourPhase.Pouring
        private set

    private var startedAtMs: Long = -1L
    private var pausedAccumMs: Long = 0L
    private var pauseStartedMs: Long = 0L
    private var finishedElapsedSec: Double? = null
    private val runtime = mutableListOf<StageRuntime>()
    private var lastRemainSec: Double? = null
    private val firedCountdown = mutableSetOf<String>()
    private var completeHapticSent = false
    private val pendingCues = mutableListOf<HapticCue>()

    fun elapsedSec(nowMs: Long = clockMs()): Double {
        finishedElapsedSec?.let { return it }
        if (status == BrewStatus.Idle || startedAtMs < 0L) return 0.0
        val pausedExtra = if (status == BrewStatus.Paused) nowMs - pauseStartedMs else 0L
        val raw = nowMs - startedAtMs - pausedAccumMs - pausedExtra
        return max(0.0, raw / 1000.0)
    }

    fun start(nowMs: Long = clockMs()) {
        if (status != BrewStatus.Idle) return
        status = BrewStatus.Running
        startedAtMs = nowMs
        pausedAccumMs = 0L
        pauseStartedMs = 0L
        finishedElapsedSec = null
        stageIndex = 0
        phase = PourPhase.Pouring
        runtime.clear()
        runtime += StageRuntime(startedAtSec = 0.0)
        lastRemainSec = null
        firedCountdown.clear()
        completeHapticSent = false
        pendingCues.clear()
        pendingCues += HapticPlanner.stageStartCue(0, 0.0)
    }

    fun pause(nowMs: Long = clockMs()) {
        if (status != BrewStatus.Running) return
        status = BrewStatus.Paused
        pauseStartedMs = nowMs
    }

    fun resume(nowMs: Long = clockMs()) {
        if (status != BrewStatus.Paused) return
        pausedAccumMs += nowMs - pauseStartedMs
        pauseStartedMs = 0L
        status = BrewStatus.Running
    }

    fun togglePause(nowMs: Long = clockMs()) {
        when (status) {
            BrewStatus.Idle -> start(nowMs)
            BrewStatus.Running -> pause(nowMs)
            BrewStatus.Paused -> resume(nowMs)
            BrewStatus.Finished -> Unit
        }
    }

    fun markWaterStop(nowMs: Long = clockMs()) {
        if (status != BrewStatus.Running || stageIndex < 0) return
        if (phase != PourPhase.Pouring) return
        val elapsed = elapsedSec(nowMs)
        val current = runtime.getOrNull(stageIndex) ?: return
        runtime[stageIndex] = current.copy(stopAtSec = elapsed)
        phase = PourPhase.Resting
    }

    fun nextStage(nowMs: Long = clockMs()) {
        if (status != BrewStatus.Running && status != BrewStatus.Paused) return
        if (status == BrewStatus.Paused) resume(nowMs)
        val elapsed = elapsedSec(nowMs)
        if (stageIndex < 0) {
            start(nowMs)
            return
        }
        if (phase == PourPhase.Pouring) {
            markWaterStop(nowMs)
        }
        if (stageIndex + 1 >= recipe.stages.size) {
            finish(nowMs)
            return
        }
        advanceTo(stageIndex + 1, elapsed)
    }

    fun reset() {
        status = BrewStatus.Idle
        stageIndex = -1
        phase = PourPhase.Pouring
        startedAtMs = -1L
        pausedAccumMs = 0L
        pauseStartedMs = 0L
        finishedElapsedSec = null
        runtime.clear()
        lastRemainSec = null
        firedCountdown.clear()
        completeHapticSent = false
        pendingCues.clear()
    }

    fun tick(nowMs: Long = clockMs()): BrewSnapshot {
        if (status == BrewStatus.Running) {
            autoAdvance(nowMs)
            collectCountdownHaptics(nowMs)
        }
        return snapshot(nowMs, drainCues = true)
    }

    fun snapshot(nowMs: Long = clockMs(), drainCues: Boolean = false): BrewSnapshot {
        val elapsed = elapsedSec(nowMs)
        val stage = recipe.stages.getOrNull(stageIndex)
        val next = recipe.stages.getOrNull(stageIndex + 1)
        val countdown = countdownFor(elapsed, stage, next)
        val remain = countdown?.remain
        val span = countdown?.span
        val progress = if (remain != null && span != null && span > 0.0) {
            (remain / span).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        val due = remain != null && remain <= 0.0
        val urgent = remain != null && remain in 0.0..5.0
        val restList = recipe.stages.indices.map { restSecondsFor(it, elapsed) }
        val currentRest = if (stageIndex >= 0) restList.getOrNull(stageIndex) else null
        val cues = if (drainCues) {
            val copy = pendingCues.toList()
            pendingCues.clear()
            copy
        } else {
            pendingCues.toList()
        }
        return BrewSnapshot(
            status = status,
            recipe = recipe,
            elapsedSec = elapsed,
            stageIndex = stageIndex,
            phase = phase,
            stage = stage,
            nextStage = next,
            countdownRemainSec = remain,
            countdownSpanSec = span,
            countdownProgress = progress,
            urgent = urgent,
            due = due,
            currentRestSec = currentRest,
            stageRestSec = restList,
            keepScreenOn = status == BrewStatus.Running,
            headline = headline(stage, next),
            subhead = subhead(stage, next, elapsed),
            countdownLabel = countdownLabel(remain, next),
            elapsedLabel = formatClock(elapsed, tenths = true),
            primaryAction = primaryAction(next),
            hapticCues = cues,
        )
    }

    private fun finish(nowMs: Long) {
        if (status == BrewStatus.Finished) return
        val elapsed = elapsedSec(nowMs)
        if (stageIndex >= 0 && phase == PourPhase.Pouring) {
            val current = runtime.getOrNull(stageIndex)
            if (current != null && current.stopAtSec == null) {
                runtime[stageIndex] = current.copy(stopAtSec = elapsed)
            }
        }
        finishedElapsedSec = elapsed
        status = BrewStatus.Finished
        phase = PourPhase.Resting
        if (!completeHapticSent) {
            pendingCues += HapticPlanner.completeCue(elapsed)
            completeHapticSent = true
        }
    }

    private fun autoAdvance(nowMs: Long) {
        val elapsed = elapsedSec(nowMs)
        while (status == BrewStatus.Running) {
            val next = recipe.stages.getOrNull(stageIndex + 1)
            val nextAt = next?.startAtSec
            if (next != null && nextAt != null && elapsed + 1e-6 >= nextAt) {
                if (phase == PourPhase.Pouring) {
                    val current = runtime.getOrNull(stageIndex)
                    if (current != null && current.stopAtSec == null) {
                        runtime[stageIndex] = current.copy(stopAtSec = nextAt.toDouble())
                    }
                }
                advanceTo(stageIndex + 1, nextAt.toDouble())
                continue
            }
            val last = stageIndex == recipe.stages.lastIndex
            if (last && recipe.targetSec > 0 && elapsed + 1e-6 >= recipe.targetSec) {
                finish(nowMs)
            }
            break
        }
    }

    private fun advanceTo(index: Int, elapsed: Double) {
        stageIndex = index
        phase = PourPhase.Pouring
        runtime += StageRuntime(startedAtSec = elapsed)
        lastRemainSec = null
        pendingCues += HapticPlanner.stageStartCue(index, elapsed)
    }

    private fun collectCountdownHaptics(nowMs: Long) {
        val elapsed = elapsedSec(nowMs)
        val next = recipe.stages.getOrNull(stageIndex + 1) ?: return
        val nextAt = next.startAtSec ?: return
        val remain = nextAt - elapsed
        val marks = HapticPlanner.crossedCountdownMarks(lastRemainSec, remain)
        lastRemainSec = remain
        marks.forEach { mark ->
            val key = "${stageIndex + 1}:$mark"
            if (firedCountdown.add(key)) {
                pendingCues += HapticPlanner.countdownCue(stageIndex + 1, mark, elapsed)
            }
        }
    }

    private data class Countdown(val remain: Double, val span: Double)

    private fun countdownFor(elapsed: Double, stage: StagePlan?, next: StagePlan?): Countdown? {
        if (status == BrewStatus.Idle || status == BrewStatus.Finished || stage == null) return null
        val nextAt = next?.startAtSec
        if (next != null && nextAt != null) {
            val origin = stage.startAtSec?.toDouble() ?: runtime.getOrNull(stageIndex)?.startedAtSec ?: 0.0
            val span = max(0.001, nextAt - origin)
            return Countdown(remain = nextAt - elapsed, span = span)
        }
        if (next != null && next.startAtSec == null) {
            return null
        }
        if (recipe.targetSec > 0) {
            val origin = stage.startAtSec?.toDouble() ?: runtime.getOrNull(stageIndex)?.startedAtSec ?: 0.0
            val span = max(0.001, recipe.targetSec - origin)
            return Countdown(remain = recipe.targetSec - elapsed, span = span)
        }
        return null
    }

    private fun restSecondsFor(index: Int, elapsed: Double): Int? {
        val run = runtime.getOrNull(index) ?: return null
        val stop = run.stopAtSec ?: return null
        val nextStart = runtime.getOrNull(index + 1)?.startedAtSec
        val end = when {
            nextStart != null -> nextStart
            status == BrewStatus.Finished -> finishedElapsedSec ?: elapsed
            index == stageIndex && phase == PourPhase.Resting -> elapsed
            else -> return null
        }
        return max(0.0, end - stop).toInt()
    }

    private fun headline(stage: StagePlan?, next: StagePlan?): String {
        return when (status) {
            BrewStatus.Idle -> "預備"
            BrewStatus.Finished -> "沖煮完成"
            else -> {
                val current = stage ?: return "預備"
                if (phase == PourPhase.Pouring) {
                    "${current.label} ${current.cumulativeMl}g"
                } else if (next != null) {
                    "${next.label} → ${next.cumulativeMl}g"
                } else {
                    "等水滴完"
                }
            }
        }
    }

    private fun subhead(stage: StagePlan?, next: StagePlan?, elapsed: Double): String {
        return when (status) {
            BrewStatus.Idle -> recipe.summary
            BrewStatus.Finished -> "總時間 ${formatClock(elapsed, tenths = true)}"
            else -> when {
                phase == PourPhase.Pouring && stage != null ->
                    "注水中  +${stage.pourMl}g"
                next?.note != null -> next.note
                next != null -> "已斷水  下一段 +${next.pourMl}g"
                else -> "已斷水  等水滴完"
            }
        }
    }

    private fun countdownLabel(remain: Double?, next: StagePlan?): String {
        if (status == BrewStatus.Idle) return "0:00"
        if (status == BrewStatus.Finished) return "0:00"
        if (remain == null) {
            return if (next?.note != null) "—" else "—"
        }
        if (remain <= 0.0) return "0:00"
        return formatCountdown(remain)
    }

    private fun primaryAction(next: StagePlan?): String {
        return when (status) {
            BrewStatus.Idle -> "開始"
            BrewStatus.Paused -> "繼續"
            BrewStatus.Finished -> "完成"
            BrewStatus.Running -> when {
                phase == PourPhase.Pouring -> "斷水"
                next != null -> "注水"
                else -> "結束"
            }
        }
    }
}
