package com.samedtevin.ifx

import androidx.compose.ui.graphics.Color
import com.samedtevin.ifx.home.ui.SparkColors
import com.samedtevin.ifx.home.ui.SparkTopic
import com.samedtevin.ifx.home.ui.colors
import com.samedtevin.ifx.home.ui.defaultPreferenceSparks
import com.samedtevin.ifx.ui.theme.IfxBlack
import com.samedtevin.ifx.ui.theme.IfxLime
import org.junit.Assert.assertEquals
import org.junit.Test

class SparkColorsTest {
    @Test
    fun chosenColor_isUsedInsideToo() {
        listOf("#C8FF2E", "#38BDF8", "#FF6B4A", "#A78BFA", "#FACC15").forEach { hex ->
            val colors = SparkColors.of(SparkTopic.ROUTINE, hex)
            val chosen = Color(0xFF000000 or hex.drop(1).toLong(16))
            assertEquals(hex, listOf(chosen, chosen, chosen), listOf(colors.heroBg, colors.tileIcon, colors.pillAccent))
            assertEquals(hex, IfxBlack, colors.heroContent)
        }
    }

    @Test
    fun black_keepsItsTextAndButtonsVisible() {
        val colors = SparkColors.of(SparkTopic.ROUTINE, "#111412")
        assertEquals(Color(0xFF111412), colors.heroBg)
        assertEquals(listOf(Color.White, IfxLime, IfxLime), listOf(colors.heroContent, colors.tileIcon, colors.pillAccent))
    }

    @Test
    fun withoutAChosenColor_theTopicDecides() {
        listOf(null, "", "blue", "#12").forEach {
            assertEquals(SparkTopic.ROUTINE.heroBg, SparkColors.of(SparkTopic.ROUTINE, it).heroBg)
        }
        defaultPreferenceSparks().forEach { assertEquals(it.id, it.topic.heroBg, it.colors.heroBg) }
    }
}
