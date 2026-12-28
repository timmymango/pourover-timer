package com.timmymango.pourover.wear

import com.timmymango.pourover.wear.data.Recipes
import com.timmymango.pourover.wear.data.formatClock
import com.timmymango.pourover.wear.data.formatCountdown
import com.timmymango.pourover.wear.data.parseClock
import com.timmymango.pourover.wear.data.stageLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeAndFormatTest {
    @Test
    fun kenyaPresetMatchesWebApp() {
        val recipe = Recipes.kenyaAa46
        assertEquals("肯亞 AA 4:6（goccio 版）", recipe.name)
        assertEquals(15, recipe.doseG)
        assertEquals(16.0, recipe.ratio, 0.0)
        assertEquals(240, recipe.waterMl)
        assertEquals(210, recipe.targetSec)
        assertEquals(listOf(40, 95, 170, 240), recipe.stages.map { it.cumulativeMl })
        assertEquals(listOf("悶蒸", "第1段", "第2段", "第3段"), recipe.stages.map { it.label })
        assertEquals(listOf(0, 45, 90, 135), recipe.stages.map { it.startAtSec })
        assertEquals(240, recipe.stages.last().cumulativeMl)
    }

    @Test
    fun yunnanPresetKeepsWaterLevelNote() {
        val recipe = Recipes.yunnanThree
        assertEquals("雲南日曬三段式（前街版）", recipe.name)
        assertEquals(225, recipe.waterMl)
        assertEquals(120, recipe.targetSec)
        assertEquals(listOf(30, 125, 225), recipe.stages.map { it.cumulativeMl })
        assertNull(recipe.stages[2].startAtSec)
        assertEquals("看水位開始", recipe.stages[2].note)
        assertEquals(30, recipe.stages[1].startAtSec)
    }

    @Test
    fun classicFourSixSplitsFortySixty() {
        val recipe = Recipes.classic46
        assertEquals("4:6 法", recipe.name)
        assertEquals(300, recipe.waterMl)
        val firstTwo = recipe.pours.take(2).sumOf { it.ml }
        val lastThree = recipe.pours.drop(2).sumOf { it.ml }
        assertEquals(120, firstTwo)
        assertEquals(180, lastThree)
        assertEquals(listOf(0, 45, 90, 135, 180), recipe.stages.map { it.startAtSec })
    }

    @Test
    fun stageLabelsMatchWebApp() {
        assertEquals("悶蒸", stageLabel(0))
        assertEquals("第1段", stageLabel(1))
        assertEquals("第2段", stageLabel(2))
    }

    @Test
    fun parseClockAcceptsWebFormats() {
        assertEquals(0, parseClock("0:00"))
        assertEquals(45, parseClock("0:45"))
        assertEquals(90, parseClock("1:30"))
        assertEquals(30, parseClock("30"))
        assertNull(parseClock(null))
        assertNull(parseClock(""))
    }

    @Test
    fun clockFormatting() {
        assertEquals("0:00.0", formatClock(0.0, tenths = true))
        assertEquals("1:30.0", formatClock(90.0, tenths = true))
        assertEquals("0:45", formatCountdown(44.1))
        assertEquals("0:05", formatCountdown(5.0))
        assertEquals("0:01", formatCountdown(0.2))
    }
}
