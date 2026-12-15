package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.theme.CandleAmberBright

/**
 * Single-node interactive modifier for cards, chapters, and tiles.
 *
 * IMPORTANT: Uses only `clickable(interactionSource = ...)` (which already creates a single
 * focusable node internally) instead of stacking `.focusable()` + `.clickable()`, preventing
 * double-focus stops when navigating with a TV D-pad or keyboard.
 */
fun Modifier.adaptiveInteractiveCard(
    shape: Shape,
    onClick: () -> Unit,
    selected: Boolean = false,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onFocused: (() -> Unit)? = null
): Modifier = composed {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused?.invoke()
        }
    }

    val targetScale = when {
        isFocused && adaptiveSpec.isTv -> 1.03f
        isFocused && adaptiveSpec.showTwoPane -> 1.015f
        isFocused -> 1.008f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(stiffness = 480f),
        label = "adaptive_focus_scale"
    )

    val borderStroke: BorderStroke? = when {
        isFocused -> BorderStroke(
            width = if (adaptiveSpec.isTv) 3.5.dp else 2.5.dp,
            color = CandleAmberBright
        )
        selected -> BorderStroke(
            width = 1.5.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        )
        isHovered -> BorderStroke(
            width = 1.25.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        else -> null
    }

    val highlightOverlay = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = if (adaptiveSpec.isTv) 0.16f else 0.12f)
        isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
        else -> Color.Transparent
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .then(
            if (borderStroke != null) {
                Modifier.border(borderStroke, shape)
            } else {
                Modifier
            }
        )
        .background(highlightOverlay, shape)
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .onPreviewKeyEvent { keyEvent ->
            if (!enabled) return@onPreviewKeyEvent false
            val isActivationKey = keyEvent.key == Key.Enter ||
                keyEvent.key == Key.NumPadEnter ||
                keyEvent.key == Key.Spacebar ||
                keyEvent.key == Key.DirectionCenter
            if (isActivationKey) {
                if (keyEvent.type == KeyEventType.KeyUp) {
                    onClick()
                }
                true
            } else {
                false
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * Adds a high-contrast warm amber focus border, gentle scale, and hover ring to standard
 * Material 3 controls (Buttons, IconButtons, Surfaces, NavigationRailItems).
 */
fun Modifier.adaptiveFocusRing(
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    onFocused: (() -> Unit)? = null
): Modifier = composed {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by resolvedInteractionSource.collectIsFocusedAsState()
    val isHovered by resolvedInteractionSource.collectIsHoveredAsState()

    LaunchedEffect(isFocused) {
        if (isFocused) {
            onFocused?.invoke()
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) {
            if (adaptiveSpec.isTv) 1.06f else 1.03f
        } else {
            1f
        },
        animationSpec = spring(stiffness = 480f),
        label = "adaptive_ring_scale"
    )

    val ringColor = when {
        isFocused -> CandleAmberBright
        isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val ringWidth = when {
        isFocused -> if (adaptiveSpec.isTv) 3.5.dp else 2.5.dp
        isHovered -> 1.25.dp
        else -> 0.dp
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .hoverable(resolvedInteractionSource)
        .then(
            if (ringWidth > 0.dp) {
                Modifier.border(ringWidth, ringColor, shape)
            } else {
                Modifier
            }
        )
}
