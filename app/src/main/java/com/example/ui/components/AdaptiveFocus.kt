package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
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
import androidx.compose.material3.MaterialTheme
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.theme.CandleAmberBright

/**
 * Adds consistent touch, mouse/trackpad hover, keyboard Tab/Enter/Space, and Android TV D-pad
 * focus ring + activation feedback across all form factors.
 */
fun Modifier.adaptiveInteractiveCard(
    shape: Shape,
    onClick: () -> Unit,
    selected: Boolean = false,
    enabled: Boolean = true,
    role: Role = Role.Button
): Modifier = composed {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val targetScale = when {
        isFocused && adaptiveSpec.isTv -> 1.025f
        isFocused -> 1.008f
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(stiffness = 450f),
        label = "adaptive_focus_scale"
    )

    val borderStroke: BorderStroke? = when {
        isFocused -> BorderStroke(
            width = if (adaptiveSpec.isTv) 3.dp else 2.5.dp,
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

    val hoverOverlayColor = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
        isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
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
        .background(hoverOverlayColor, shape)
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .focusable(enabled = enabled, interactionSource = interactionSource)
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
 * Adds a high-visibility warm amber focus ring & hover border to standard Material 3 controls
 * (IconButtons, Buttons, Chips, Navigation items) for keyboard, mouse, and TV D-pad ergonomics.
 */
fun Modifier.adaptiveFocusRing(
    shape: Shape,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by resolvedInteractionSource.collectIsFocusedAsState()
    val isHovered by resolvedInteractionSource.collectIsHoveredAsState()

    val ringColor = when {
        isFocused -> CandleAmberBright
        isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val ringWidth = if (isFocused) {
        if (adaptiveSpec.isTv) 3.dp else 2.dp
    } else if (isHovered) {
        1.dp
    } else {
        0.dp
    }

    this
        .hoverable(resolvedInteractionSource)
        .then(
            if (ringWidth > 0.dp) {
                Modifier.border(ringWidth, ringColor, shape)
            } else {
                Modifier
            }
        )
}
