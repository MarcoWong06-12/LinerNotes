package com.linernotes.app.presentation.shelf.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassSheetContainerColor

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CdCard(
    album: AlbumEntity,
    onClick: () -> Unit,
    onViewBooklet: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isAmoledMode: Boolean = false
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardInteractionSource = remember { MutableInteractionSource() }
    val isCardPressed by cardInteractionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = 850f
        ),
        label = "cardScale"
    )
    val cardShape = remember { RoundedCornerShape(8.dp) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(6.dp)
    ) {
        val strings = LocalStrings.current

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.0f)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .shadow(
                    elevation = 10.dp,
                    shape = cardShape,
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.52f else 0.22f),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f)
                )
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .drawWithContent {
                    drawContent()

                    // 左侧透明塑料铰链脊光泽
                    val spineWidth = size.width * 0.062f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = spineWidth * 1.5f
                        ),
                        topLeft = Offset.Zero,
                        size = Size(spineWidth * 1.5f, size.height)
                    )

                    drawLine(
                        color = Color.Black.copy(alpha = 0.35f),
                        start = Offset(spineWidth, 0f),
                        end = Offset(spineWidth, size.height),
                        strokeWidth = 0.8.dp.toPx()
                    )

                    // 45 度斜切亚克力塑料反光
                    drawRect(
                        brush = Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = 0.14f),
                            0.16f to Color.White.copy(alpha = 0.05f),
                            0.42f to Color.Transparent,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        )
                    )

                    // 外圈亚克力微高光描边
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.05f),
                                Color.White.copy(alpha = 0.22f)
                            )
                        ),
                        topLeft = Offset.Zero,
                        size = size,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }
                .combinedClickable(
                    interactionSource = cardInteractionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = { isMenuExpanded = true }
                )
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(album.coverUrl)
                    .crossfade(300)
                    .build(),
                contentDescription = album.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // 实体唱片介质角标 (CD / SACD / VINYL / CASSETTE)
            val mediaType = (album.mediaType.ifBlank { "CD" }).uppercase()
            Surface(
                shape = RoundedCornerShape(bottomStart = 8.dp),
                color = Color.Black.copy(alpha = 0.52f),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark = true, isAmoledMode = isAmoledMode)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Text(
                    text = mediaType,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            DropdownMenu(
                expanded = isMenuExpanded,
                onDismissRequest = { isMenuExpanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = glassSheetContainerColor(isDark = isDark, isAmoledMode = isAmoledMode),
                tonalElevation = 0.dp,
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode))
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = strings.viewBooklet,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        isMenuExpanded = false
                        onViewBooklet()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = strings.removeFromShelf,
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = {
                        isMenuExpanded = false
                        onRemove()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = album.title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = "${album.artist} • ${album.releaseYear}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
