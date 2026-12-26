package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBorder

/**
 * Signature 10-foot Android TV focus modifier:
 * - Animated spring lift when D-pad focuses the card
 * - Crisp electric cyan focus border & glow halo
 * - Handles both touch clicks and D-pad Center / Enter key activation
 */
fun Modifier.tvFocusable(
    shape: Shape = RoundedCornerShape(14.dp),
    selected: Boolean = false,
    focusScale: Float = 1.035f,
    borderWidth: Dp = 2.dp,
    focusColor: Color = ElectricCyan,
    idleBorderColor: Color = ObsidianBorder.copy(alpha = 0.6f),
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "tv_focus_scale",
    )
    val activeBorder = when {
        isFocused -> focusColor
        selected -> focusColor.copy(alpha = 0.75f)
        else -> idleBorderColor
    }
    val activeWidth = if (isFocused) borderWidth else if (selected) 1.5.dp else 1.dp
    val interactionSource = remember { MutableInteractionSource() }

    this
        .scale(scale)
        .then(
            if (isFocused) {
                Modifier.shadow(elevation = 14.dp, shape = shape, ambientColor = focusColor, spotColor = focusColor)
            } else {
                Modifier
            }
        )
        .clip(shape)
        .border(width = activeWidth, color = activeBorder, shape = shape)
        .then(
            if (focusRequester != null) {
                Modifier.focusRequester(focusRequester)
            } else {
                Modifier
            }
        )
        .onFocusChanged {
            isFocused = it.isFocused
            if (it.isFocused) {
                onFocused?.invoke()
            }
        }
        .onKeyEvent { event ->
            if (event.type == KeyEventType.KeyUp &&
                (event.key == Key.DirectionCenter || event.key == Key.Enter || event.key == Key.NumPadEnter)
            ) {
                onClick()
                true
            } else {
                false
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(color = focusColor.copy(alpha = 0.35f)),
            onClick = onClick,
        )
        .focusable()
}

@Composable
fun TvFocusRingBox(
    shape: Shape = RoundedCornerShape(14.dp),
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier.tvFocusable(shape = shape, selected = selected, onClick = onClick)) {
        content()
    }
}
