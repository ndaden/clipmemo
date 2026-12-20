package com.danstudios.reelnotes.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingBottomBarTabTest {
    @Test
    fun testBottomBarTabValues() {
        val tabs = BottomBarTab.entries
        assertEquals(4, tabs.size)
        assertEquals(BottomBarTab.NOTES, tabs[0])
        assertEquals(BottomBarTab.FAVORITES, tabs[1])
        assertEquals(BottomBarTab.SHOPPING, tabs[2])
        assertEquals(BottomBarTab.SETTINGS, tabs[3])
    }
}
