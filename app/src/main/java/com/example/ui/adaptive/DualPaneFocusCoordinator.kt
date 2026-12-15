package com.example.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

enum class FocusZone {
    NAV_RAIL,
    LEFT_LIST,
    PLAYER_CONTROLS,
    CHAPTERS,
    EMPTY_DETAIL
}

/**
 * Coordinates deterministic D-pad / keyboard focus transitions across:
 * NavigationRail <-> Left Episode List <-> Right Player Controls <-> Chapters List.
 *
 * All programmatic focus requests are wrapped safely so detached nodes can never crash.
 */
@Stable
class DualPaneFocusCoordinator {
    val navHomeRequester = FocusRequester()
    val navBooklistRequester = FocusRequester()

    val listEntryRequester = FocusRequester()
    val selectedListItemRequester = FocusRequester()
    val firstListItemRequester = FocusRequester()
    val listFallbackRequester = FocusRequester()

    val playerPrimaryControlRequester = FocusRequester()
    val playerSleepTimerRequester = FocusRequester()
    val chaptersEntryRequester = FocusRequester()
    val activeChapterRequester = FocusRequester()
    val emptyDetailActionRequester = FocusRequester()

    var activeZone by mutableStateOf(FocusZone.LEFT_LIST)
        private set

    var hasSelectedItemRequesterAttached by mutableStateOf(false)
    var hasFirstItemRequesterAttached by mutableStateOf(false)
    var hasListFallbackAttached by mutableStateOf(false)
    var hasPlayerControlsAttached by mutableStateOf(false)
    var hasEmptyDetailActionAttached by mutableStateOf(false)
    var hasChaptersAttached by mutableStateOf(false)

    var onScrollToSelectedListItem: (() -> Unit)? = null

    fun markZoneFocused(zone: FocusZone) {
        activeZone = zone
    }

    fun navTabRequester(isHome: Boolean): FocusRequester {
        return if (isHome) navHomeRequester else navBooklistRequester
    }

    fun preferredListFocusRequester(): FocusRequester {
        return when {
            hasSelectedItemRequesterAttached -> selectedListItemRequester
            hasFirstItemRequesterAttached -> firstListItemRequester
            hasListFallbackAttached -> listFallbackRequester
            else -> listEntryRequester
        }
    }

    fun preferredRightPaneRequester(): FocusRequester {
        return when {
            hasPlayerControlsAttached -> playerPrimaryControlRequester
            hasEmptyDetailActionAttached -> emptyDetailActionRequester
            else -> FocusRequester.Cancel
        }
    }

    fun requestNavTabFocus(isHome: Boolean): Boolean {
        return navTabRequester(isHome).safeRequestFocus()
    }

    fun requestListFocus(isHomeTab: Boolean): Boolean {
        if (hasSelectedItemRequesterAttached && selectedListItemRequester.safeRequestFocus()) {
            return true
        }
        // If selected item is currently off-screen in LazyColumn, ask the list to scroll to it and focus
        onScrollToSelectedListItem?.let { scrollAndFocus ->
            scrollAndFocus()
            return true
        }
        if (hasFirstItemRequesterAttached && firstListItemRequester.safeRequestFocus()) {
            return true
        }
        if (hasListFallbackAttached && listFallbackRequester.safeRequestFocus()) {
            return true
        }
        if (listEntryRequester.safeRequestFocus()) {
            return true
        }
        return navTabRequester(isHomeTab).safeRequestFocus()
    }

    fun requestRightPaneFocus(): Boolean {
        if (hasPlayerControlsAttached && playerPrimaryControlRequester.safeRequestFocus()) {
            return true
        }
        if (hasEmptyDetailActionAttached && emptyDetailActionRequester.safeRequestFocus()) {
            return true
        }
        return false
    }

    fun requestPlayerControlsFocus(): Boolean {
        return playerPrimaryControlRequester.safeRequestFocus()
    }

    fun requestChaptersFocus(): Boolean {
        if (activeChapterRequester.safeRequestFocus()) return true
        return chaptersEntryRequester.safeRequestFocus()
    }
}

fun FocusRequester.safeRequestFocus(): Boolean {
    return try {
        requestFocus()
        true
    } catch (_: IllegalStateException) {
        false
    }
}

val LocalDualPaneFocus = compositionLocalOf<DualPaneFocusCoordinator?> { null }

@Composable
fun rememberDualPaneFocusCoordinator(): DualPaneFocusCoordinator {
    return remember { DualPaneFocusCoordinator() }
}
