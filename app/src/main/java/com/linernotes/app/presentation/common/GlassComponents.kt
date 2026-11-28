package com.linernotes.app.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun glassSheetContainerColor(isDark: Boolean, isAmoledMode: Boolean = false): Color = when {
    isDark && isAmoledMode -> Color(0xFF0A0A0E).copy(alpha = 0.94f)
    isDark -> Color(0xFF12141D).copy(alpha = 0.88f)
    else -> Color(0xFFF6F7FB).copy(alpha = 0.92f)
}

fun glassScrimColor(isDark: Boolean): Color =
    if (isDark) Color.Black.copy(alpha = 0.44f) else Color.Black.copy(alpha = 0.24f)

fun glassSurfaceColor(
    isDark: Boolean,
    isAmoledMode: Boolean = false,
    elevated: Boolean = false
): Color = when {
    isDark && isAmoledMode -> Color(0xFF141418).copy(alpha = 0.80f)
    isDark -> if (elevated) Color(0xFF1A1D28).copy(alpha = 0.68f) else Color.White.copy(alpha = 0.08f)
    else -> if (elevated) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.60f)
}

fun glassPillColor(
    isDark: Boolean,
    isAmoledMode: Boolean = false,
    active: Boolean = false
): Color = when {
    isDark && isAmoledMode -> Color.White.copy(alpha = if (active) 0.19f else 0.11f)
    isDark -> Color.White.copy(alpha = if (active) 0.22f else 0.13f)
    else -> Color.White.copy(alpha = if (active) 0.90f else 0.72f)
}

fun glassBorderBrush(isDark: Boolean, isAmoledMode: Boolean = false): Brush = when {
    isDark && isAmoledMode -> Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
    )
    isDark -> Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f))
    )
    else -> Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.08f))
    )
}

@Composable
fun GlassSheetDragHandle(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.18f)
                )
        )
    }
}

@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isAmoledMode: Boolean = false,
    isActive: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 38.dp,
    activeContainerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val containerColor = if (isActive && activeContainerColor != null) {
        activeContainerColor
    } else {
        glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode, active = isActive)
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(CircleShape)
            .background(containerColor)
            .border(BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)), CircleShape)
            .bouncyIconClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}
