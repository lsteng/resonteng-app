package com.example

import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.example.ui.adaptive.AdaptiveLayoutSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutSpecTest {

    @Test
    fun compactPhone_usesBottomBarAndSinglePane() {
        val spec = AdaptiveLayoutSpec(
            widthSizeClass = WindowWidthSizeClass.COMPACT,
            heightSizeClass = WindowHeightSizeClass.EXPANDED,
            availableWidth = 412.dp,
            availableHeight = 915.dp,
            isTv = false
        )

        assertFalse(spec.useNavigationRail)
        assertFalse(spec.showTwoPane)
        assertFalse(spec.isShortWindow)
        assertEquals(0.dp, spec.overscanHorizontalPadding)
        assertEquals(48.dp, spec.minInteractiveSize)
    }

    @Test
    fun narrowSplitScreenMedium_autoCollapsesToSinglePane() {
        // 620dp width minus 80dp NavigationRail = 540dp < 600dp threshold -> collapses safely
        val spec = AdaptiveLayoutSpec(
            widthSizeClass = WindowWidthSizeClass.MEDIUM,
            heightSizeClass = WindowHeightSizeClass.MEDIUM,
            availableWidth = 620.dp,
            availableHeight = 800.dp,
            isTv = false
        )

        assertTrue(spec.useNavigationRail)
        assertFalse(spec.showTwoPane)
    }

    @Test
    fun unfoldedFoldableMedium_showsTwoPaneListDetail() {
        val spec = AdaptiveLayoutSpec(
            widthSizeClass = WindowWidthSizeClass.MEDIUM,
            heightSizeClass = WindowHeightSizeClass.MEDIUM,
            availableWidth = 740.dp,
            availableHeight = 840.dp,
            isTv = false
        )

        assertTrue(spec.useNavigationRail)
        assertTrue(spec.showTwoPane)
        assertEquals(1.0f, spec.listPaneWeight + spec.detailPaneWeight, 0.001f)
    }

    @Test
    fun expandedTabletAndChromebook_showsTwoPaneListDetail() {
        val spec = AdaptiveLayoutSpec(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.MEDIUM,
            availableWidth = 1280.dp,
            availableHeight = 800.dp,
            isTv = false
        )

        assertTrue(spec.useNavigationRail)
        assertTrue(spec.showTwoPane)
        assertFalse(spec.isShortWindow)
    }

    @Test
    fun androidTv16x9_appliesOverscanAndLargerTargets() {
        val spec = AdaptiveLayoutSpec(
            widthSizeClass = WindowWidthSizeClass.EXPANDED,
            heightSizeClass = WindowHeightSizeClass.MEDIUM,
            availableWidth = 960.dp,
            availableHeight = 540.dp,
            isTv = true
        )

        assertTrue(spec.useNavigationRail)
        assertTrue(spec.showTwoPane)
        assertEquals(48.dp, spec.overscanHorizontalPadding)
        assertEquals(27.dp, spec.overscanVerticalPadding)
        assertEquals(56.dp, spec.minInteractiveSize)
    }

    @Test
    fun shortLandscapeWindow_flagsShortWindowForFullScroll() {
        val spec = AdaptiveLayoutSpec(
            widthSizeClass = WindowWidthSizeClass.MEDIUM,
            heightSizeClass = WindowHeightSizeClass.COMPACT,
            availableWidth = 800.dp,
            availableHeight = 380.dp,
            isTv = false
        )

        assertTrue(spec.isShortWindow)
        assertTrue(spec.showTwoPane)
    }
}
