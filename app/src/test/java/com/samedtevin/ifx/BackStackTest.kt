package com.samedtevin.ifx

import com.samedtevin.ifx.home.ui.HomeNavTab
import com.samedtevin.ifx.home.ui.HomeOverlay
import com.samedtevin.ifx.home.ui.HomePage
import com.samedtevin.ifx.ui.navigation.BackStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackStackTest {

    private val home = HomePage()
    private val notebook = HomePage(tab = HomeNavTab.NOTEBOOK)
    private val profile = HomePage(tab = HomeNavTab.PROFILE)

    /** The stack after the user opened these [pages] one after the other. */
    private fun stackAfter(vararg pages: HomePage): List<HomePage> =
        pages.toList().zipWithNext().fold(emptyList()) { stack, (from, to) ->
            BackStack.afterMove(stack, from, to, toRoot = to.isRoot)
        }

    @Test
    fun `back goes through the pages in the opposite order`() {
        assertEquals(listOf(home, notebook), stackAfter(home, notebook, profile))
        assertEquals(listOf(home, notebook, profile), stackAfter(home, notebook, profile, notebook))
    }

    @Test
    fun `nothing is left to go back to on the start page`() {
        assertEquals(emptyList<HomePage>(), stackAfter(home, notebook, home))
        assertTrue(home.isRoot)
        assertTrue(home.copy(editingSparkId = "a").isRoot)
        assertFalse(notebook.isRoot)
        assertFalse(home.copy(detailSparkId = "a").isRoot)
        assertFalse(home.copy(overlay = HomeOverlay.ASSISTANT).isRoot)
    }

    @Test
    fun `a page that is already open is returned to when asked for`() {
        val stack = listOf("welcome", "login")
        assertEquals(listOf("welcome"), BackStack.afterMove(stack, from = "forgot", to = "login", toRoot = false, reuse = true))
        assertEquals(listOf("welcome", "login", "forgot"), BackStack.afterMove(stack, from = "forgot", to = "register", toRoot = false, reuse = true))
    }

    @Test
    fun `the stack does not grow without end`() {
        val many = Array(60) { if (it % 2 == 0) notebook else profile }
        assertEquals(20, stackAfter(*many).size)
    }

    @Test
    fun `another Spark in the Builder is the same page and a deleted Spark is skipped`() {
        val builder = HomePage(tab = HomeNavTab.BUILDER, editingSparkId = "a")
        assertTrue(builder.isSamePageAs(builder.copy(editingSparkId = "b")))
        assertFalse(builder.isSamePageAs(notebook))
        assertFalse(home.copy(detailSparkId = "gone").canBeShown(setOf("a")))
        assertTrue(home.copy(detailSparkId = "a").canBeShown(setOf("a")))
        assertTrue(notebook.canBeShown(emptySet()))
    }
}
