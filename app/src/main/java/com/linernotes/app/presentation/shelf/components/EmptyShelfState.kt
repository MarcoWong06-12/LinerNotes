package com.linernotes.app.presentation.shelf.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linernotes.app.core.i18n.LocalStrings

@Composable
fun EmptyShelfState(
    modifier: Modifier = Modifier,
    isAmoledMode: Boolean = false
) {
    val strings = LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = MaterialTheme.colorScheme.primary

    val haloTransition = rememberInfiniteTransition(label = "emptyDiscHalo")
    val haloScale by haloTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emptyHaloScale"
    )
    val haloAlpha by haloTransition.animateFloat(
        initialValue = if (isDark && isAmoledMode) 0.10f else 0.16f,
        targetValue = if (isDark && isAmoledMode) 0.22f else 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emptyHaloAlpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle breathing ambient halo
            Canvas(
                modifier = Modifier
                    .size(184.dp)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.55f),
                            accent.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f,
                    center = center
                )
            }

            // Glassmorphic translucent CD disc
            Canvas(modifier = Modifier.size(156.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension / 2f

                val discColors = when {
                    isDark && isAmoledMode -> listOf(
                        Color(0xFF262834).copy(alpha = 0.85f),
                        Color(0xFF14141A).copy(alpha = 0.92f),
                        Color(0xFF0B0B0F).copy(alpha = 0.96f)
                    )
                    isDark -> listOf(
                        Color(0xFF333646).copy(alpha = 0.78f),
                        Color(0xFF1D1F2A).copy(alpha = 0.88f),
                        Color(0xFF13141C).copy(alpha = 0.94f)
                    )
                    else -> listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color(0xFFE7E9F0).copy(alpha = 0.86f),
                        Color(0xFFD5D8E4).copy(alpha = 0.82f)
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = discColors,
                        center = Offset(center.x * 0.85f, center.y * 0.85f),
                        radius = outerRadius
                    ),
                    radius = outerRadius,
                    center = center
                )

                // Iridescent optical disc sheen
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isDark) 0.12f else 0.45f),
                            accent.copy(alpha = if (isDark) 0.16f else 0.20f),
                            Color.Transparent,
                            Color(0xFF8ECAE6).copy(alpha = if (isDark) 0.11f else 0.22f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    radius = outerRadius * 0.98f,
                    center = center
                )

                // Fine concentric data tracks
                val grooveColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                for (r in listOf(0.86f, 0.74f, 0.62f, 0.50f)) {
                    drawCircle(
                        color = grooveColor,
                        radius = outerRadius * r,
                        center = center,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }

                // Translucent frosted outer rim highlight
                drawCircle(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.34f else 0.95f),
                            Color.White.copy(alpha = if (isDark) 0.06f else 0.20f)
                        )
                    ),
                    radius = outerRadius - 0.5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Translucent polycarbonate inner ring
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f),
                    radius = outerRadius * 0.34f,
                    center = center
                )
                drawCircle(
                    color = accent.copy(alpha = if (isDark) 0.45f else 0.35f),
                    radius = outerRadius * 0.34f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Center spindle cutout
                drawCircle(
                    color = if (isDark && isAmoledMode) Color.Black else if (isDark) Color(0xFF12131A) else Color(0xFFF3F4F8),
                    radius = outerRadius * 0.12f,
                    center = center
                )
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.12f),
                    radius = outerRadius * 0.12f,
                    center = center,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = strings.emptyShelfTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = strings.emptyShelfSubtitle,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
