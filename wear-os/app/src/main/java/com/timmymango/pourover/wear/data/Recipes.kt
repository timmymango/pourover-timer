package com.timmymango.pourover.wear.data

/**
 * Recipes copied from the web app `index.html` PRESETS, plus a classic 4:6 法
 * companion so the watch list matches both the site and the common 4:6 split.
 */
data class PourSpec(
    val ml: Int,
    val at: String?,
    val note: String? = null,
)

data class StagePlan(
    val index: Int,
    val label: String,
    val pourMl: Int,
    val cumulativeMl: Int,
    val startAtSec: Int?,
    val note: String?,
)

data class Recipe(
    val id: String,
    val name: String,
    val doseG: Int,
    val ratio: Double,
    val waterMl: Int,
    val tempC: Int,
    val grind: String,
    val dripper: String,
    val target: String,
    val pours: List<PourSpec>,
) {
    val targetSec: Int = parseClock(target) ?: 0

    val stages: List<StagePlan> = pours.mapIndexed { index, pour ->
        StagePlan(
            index = index,
            label = stageLabel(index),
            pourMl = pour.ml,
            cumulativeMl = pours.take(index + 1).sumOf { it.ml },
            startAtSec = parseClock(pour.at),
            note = pour.note,
        )
    }

    val summary: String
        get() = "${doseG}g · 1:${trimRatio(ratio)} · ${waterMl}g · ${tempC}°C"
}

fun stageLabel(index: Int): String = if (index == 0) "悶蒸" else "第${index}段"

fun parseClock(value: String?): Int? {
    if (value.isNullOrBlank()) return null
    val match = Regex("""^(\d+)(?::(\d{1,2}))?$""").matchEntire(value.trim()) ?: return null
    val minutesOrSeconds = match.groupValues[1].toInt()
    val seconds = match.groupValues[2]
    return if (seconds.isNotEmpty()) minutesOrSeconds * 60 + seconds.toInt() else minutesOrSeconds
}

fun formatClock(totalSec: Double, tenths: Boolean = false): String {
    val safe = totalSec.coerceAtLeast(0.0)
    val minutes = (safe / 60.0).toInt()
    return if (tenths) {
        val seconds = safe % 60.0
        "%d:%04.1f".format(minutes, seconds)
    } else {
        val seconds = safe.toInt() % 60
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatCountdown(remainSec: Double): String {
    val ceil = kotlin.math.ceil(remainSec.coerceAtLeast(0.0)).toInt()
    return formatClock(ceil.toDouble())
}

private fun trimRatio(ratio: Double): String {
    return if (ratio % 1.0 == 0.0) ratio.toInt().toString() else ratio.toString()
}

object Recipes {
    val kenyaAa46 = Recipe(
        id = "kenya-aa-46",
        name = "肯亞 AA 4:6（goccio 版）",
        doseG = 15,
        ratio = 16.0,
        waterMl = 240,
        tempC = 89,
        grind = "粗研磨",
        dripper = "V60",
        target = "3:30",
        pours = listOf(
            PourSpec(ml = 40, at = "0:00"),
            PourSpec(ml = 55, at = "0:45"),
            PourSpec(ml = 75, at = "1:30"),
            PourSpec(ml = 70, at = "2:15"),
        ),
    )

    val yunnanThree = Recipe(
        id = "yunnan-three",
        name = "雲南日曬三段式（前街版）",
        doseG = 15,
        ratio = 15.0,
        waterMl = 225,
        tempC = 90,
        grind = "中研磨（白砂糖粗細）",
        dripper = "V60",
        target = "2:00",
        pours = listOf(
            PourSpec(ml = 30, at = "0:00"),
            PourSpec(ml = 95, at = "0:30"),
            PourSpec(ml = 100, at = null, note = "看水位開始"),
        ),
    )

    /** Classic Tetsu Kasuya 4:6: 40% taste / 60% strength, pour every 45s. */
    val classic46 = Recipe(
        id = "classic-46",
        name = "4:6 法",
        doseG = 20,
        ratio = 15.0,
        waterMl = 300,
        tempC = 92,
        grind = "粗研磨",
        dripper = "V60",
        target = "3:30",
        pours = listOf(
            PourSpec(ml = 60, at = "0:00"),
            PourSpec(ml = 60, at = "0:45"),
            PourSpec(ml = 60, at = "1:30"),
            PourSpec(ml = 60, at = "2:15"),
            PourSpec(ml = 60, at = "3:00"),
        ),
    )

    val all: List<Recipe> = listOf(classic46, kenyaAa46, yunnanThree)

    fun byId(id: String): Recipe? = all.find { it.id == id }
}
