package com.example.ui.adaptive

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowWidthSizeClass

@Immutable
data class AdaptiveLayoutSpec(
    val widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.COMPACT,
    val heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.MEDIUM,
    val availableWidth: Dp = 412.dp,
    val availableHeight: Dp = 915.dp,
    val isTv: Boolean = false
) {
    /**
     * Use NavigationRail on Medium/Expanded windows or TV; keep bottom NavigationBar on Compact phones.
     */
    val useNavigationRail: Boolean
        get() = isTv || widthSizeClass != WindowWidthSizeClass.COMPACT

    /**
     * Width remaining for main content after NavigationRail and TV overscan padding.
     */
    val contentAreaWidth: Dp
        get() {
            val railWidth = if (useNavigationRail) 80.dp else 0.dp
            val overscanTotal = overscanHorizontalPadding * 2
            return (availableWidth - railWidth - overscanTotal).coerceAtLeast(0.dp)
        }

    /**
     * Show side-by-side List-Detail layout only when the window is Medium/Expanded (or TV)
     * AND the usable content width is comfortably wide enough (>= 600.dp) so neither pane
     * clips text, truncates controls, or feels cramped. Narrower split-screen windows
     * automatically collapse to single-pane.
     */
    val showTwoPane: Boolean
        get() = (isTv && contentAreaWidth >= 560.dp) ||
            (widthSizeClass != WindowWidthSizeClass.COMPACT && contentAreaWidth >= 600.dp)

    /**
     * True in phone landscape or short multi-window/split-screen frames where vertical space is tight.
     */
    val isShortWindow: Boolean
        get() = heightSizeClass == WindowHeightSizeClass.COMPACT || availableHeight < 520.dp

    /**
     * Compact horizontal list item layout inside the narrow left pane of a dual-pane view.
     */
    val useCompactListCards: Boolean
        get() = showTwoPane && contentAreaWidth < 1040.dp

    /**
     * Android TV overscan-safe margins (48dp horizontal, 27dp vertical per Android TV guidelines).
     */
    val overscanHorizontalPadding: Dp
        get() = if (isTv) 48.dp else 0.dp

    val overscanVerticalPadding: Dp
        get() = if (isTv) 27.dp else 0.dp

    val minInteractiveSize: Dp
        get() = if (isTv) 56.dp else 48.dp

    val listPaneWeight: Float
        get() = when {
            isTv -> 0.42f
            contentAreaWidth >= 1000.dp -> 0.40f
            else -> 0.46f
        }

    val detailPaneWeight: Float
        get() = 1f - listPaneWeight
}

val LocalAdaptiveSpec = compositionLocalOf { AdaptiveLayoutSpec() }

fun detectTvDevice(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    val hasTouchscreen = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    return isTvMode || (hasLeanback && !hasTouchscreen)
}

@Composable
fun rememberAdaptiveLayoutSpec(
    availableWidth: Dp,
    availableHeight: Dp,
    windowSizeClassOverride: WindowSizeClass? = null,
    isTvOverride: Boolean? = null
): AdaptiveLayoutSpec {
    val context = LocalContext.current
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val sizeClass = windowSizeClassOverride ?: adaptiveInfo.windowSizeClass
    val isTv = isTvOverride ?: remember(context) { detectTvDevice(context) }

    return remember(sizeClass, availableWidth, availableHeight, isTv) {
        AdaptiveLayoutSpec(
            widthSizeClass = sizeClass.windowWidthSizeClass,
            heightSizeClass = sizeClass.windowHeightSizeClass,
            availableWidth = availableWidth,
            availableHeight = availableHeight,
            isTv = isTv
        )
    }
}
