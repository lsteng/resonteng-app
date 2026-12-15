package com.example

import androidx.compose.ui.focus.FocusRequester
import com.example.ui.adaptive.DualPaneFocusCoordinator
import com.example.ui.adaptive.FocusZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class DualPaneFocusCoordinatorTest {

    @Test
    fun preferredListFocusRequester_followsStrictPriorityOrder() {
        val coordinator = DualPaneFocusCoordinator()

        // Default fallback when nothing is attached yet
        assertSame(coordinator.listEntryRequester, coordinator.preferredListFocusRequester())

        // Fallback button (retry / empty) takes precedence over raw container entry
        coordinator.hasListFallbackAttached = true
        assertSame(coordinator.listFallbackRequester, coordinator.preferredListFocusRequester())

        // First book card takes precedence over fallback button
        coordinator.hasFirstItemRequesterAttached = true
        assertSame(coordinator.firstListItemRequester, coordinator.preferredListFocusRequester())

        // Currently selected book card always takes top precedence
        coordinator.hasSelectedItemRequesterAttached = true
        assertSame(coordinator.selectedListItemRequester, coordinator.preferredListFocusRequester())
    }

    @Test
    fun preferredRightPaneRequester_routesToPlayerOrEmptyOrCancelsSafely() {
        val coordinator = DualPaneFocusCoordinator()

        // Never allow focus to escape into void if right pane has no focusable target
        assertSame(FocusRequester.Cancel, coordinator.preferredRightPaneRequester())

        coordinator.hasEmptyDetailActionAttached = true
        assertSame(coordinator.emptyDetailActionRequester, coordinator.preferredRightPaneRequester())

        coordinator.hasPlayerControlsAttached = true
        assertSame(coordinator.playerPrimaryControlRequester, coordinator.preferredRightPaneRequester())
    }

    @Test
    fun navTabRequester_andZoneTracking_areDeterministic() {
        val coordinator = DualPaneFocusCoordinator()

        assertSame(coordinator.navHomeRequester, coordinator.navTabRequester(isHome = true))
        assertSame(coordinator.navBooklistRequester, coordinator.navTabRequester(isHome = false))

        assertEquals(FocusZone.LEFT_LIST, coordinator.activeZone)
        coordinator.markZoneFocused(FocusZone.PLAYER_CONTROLS)
        assertEquals(FocusZone.PLAYER_CONTROLS, coordinator.activeZone)
        coordinator.markZoneFocused(FocusZone.CHAPTERS)
        assertEquals(FocusZone.CHAPTERS, coordinator.activeZone)
        coordinator.markZoneFocused(FocusZone.NAV_RAIL)
        assertEquals(FocusZone.NAV_RAIL, coordinator.activeZone)
    }
}
