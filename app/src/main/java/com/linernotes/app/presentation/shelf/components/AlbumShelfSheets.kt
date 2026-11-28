package com.linernotes.app.presentation.shelf.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.data.local.relation.AlbumWithTracks
import com.linernotes.app.presentation.common.BouncyButton
import com.linernotes.app.presentation.common.BouncyTonalButton
import com.linernotes.app.presentation.common.GlassIconButton
import com.linernotes.app.presentation.common.GlassSheetDragHandle
import com.linernotes.app.presentation.common.LockWindowRefreshRateEffect
import com.linernotes.app.presentation.common.bouncyClickable
import com.linernotes.app.presentation.common.bouncyItemClickable
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassPillColor
import com.linernotes.app.presentation.common.glassScrimColor
import com.linernotes.app.presentation.common.glassSheetContainerColor
import com.linernotes.app.presentation.common.glassSurfaceColor

private val ALBUM_LYRIC_SOURCES = listOf(
    "auto" to "Auto",
    "lrclib" to "LRCLIB",
    "netease" to "NetEase",
    "qq" to "QQ",
    "kugou" to "KuGou"
)

private val EDIT_MEDIA_TYPES = listOf("CD", "SACD", "VINYL", "CASSETTE", "XRCD")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumActionsSheet(
    album: AlbumEntity,
    isAmoledMode: Boolean = false,
    onOpenBooklet: () -> Unit,
    onOpenLyricsManager: () -> Unit,
    onRetranslateAlbum: () -> Unit,
    onOpenEditAlbum: () -> Unit,
    onRemoveAlbum: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassSheetContainerColor(isDark = isDark, isAmoledMode = isAmoledMode),
        scrimColor = glassScrimColor(isDark = isDark),
        dragHandle = { GlassSheetDragHandle(isDark = isDark) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp
    ) {
        LockWindowRefreshRateEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            // Album header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(album.coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                        border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode))
                    ) {
                        val badge = "${album.releaseYear} · ${album.mediaType.ifBlank { "CD" }.uppercase()}"
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassIconButton(
                    onClick = onDismiss,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 34.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.closeBtn,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AlbumActionRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    label = strings.viewBooklet,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    onClick = onOpenBooklet
                )
                AlbumActionRow(
                    icon = Icons.Default.Lyrics,
                    label = strings.changeLyricsVersionAction,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    onClick = onOpenLyricsManager
                )
                AlbumActionRow(
                    icon = Icons.Default.Translate,
                    label = strings.retranslateAlbumAction,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    onClick = onRetranslateAlbum
                )
                AlbumActionRow(
                    icon = Icons.Default.Edit,
                    label = strings.editAlbumInfoAction,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    onClick = onOpenEditAlbum
                )
                AlbumActionRow(
                    icon = Icons.Default.DeleteOutline,
                    label = strings.removeFromShelf,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    isDestructive = true,
                    onClick = onRemoveAlbum
                )
            }
        }
    }
}

@Composable
private fun AlbumActionRow(
    icon: ImageVector,
    label: String,
    isDark: Boolean,
    isAmoledMode: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val contentColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val iconTint = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode),
        border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .bouncyItemClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            if (!isDestructive) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumLyricsVersionSheet(
    albumWithTracks: AlbumWithTracks,
    isRefreshingAlbumLyrics: Boolean,
    isAmoledMode: Boolean = false,
    onReFetchAlbumLyrics: (sourcePref: String) -> Unit,
    onToggleAlbumTraditional: (toTraditional: Boolean) -> Unit,
    onRetranslateAlbum: () -> Unit,
    onSelectTrack: (TrackEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val album = albumWithTracks.album
    val sortedTracks = remember(albumWithTracks.tracks) {
        albumWithTracks.tracks.sortedBy { it.trackNumber }
    }
    val maxListHeight = (LocalConfiguration.current.screenHeightDp * 0.42f).dp.coerceAtLeast(180.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassSheetContainerColor(isDark = isDark, isAmoledMode = isAmoledMode),
        scrimColor = glassScrimColor(isDark = isDark),
        dragHandle = { GlassSheetDragHandle(isDark = isDark) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp
    ) {
        LockWindowRefreshRateEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(album.coverUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = album.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.changeLyricsVersionAction,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${album.title} · ${album.artist}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlassIconButton(
                    onClick = onDismiss,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 34.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.closeBtn,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = strings.albumLyricsSourceTitle,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ALBUM_LYRIC_SOURCES.forEach { (key, label) ->
                    Surface(
                        shape = CircleShape,
                        color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                        border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .bouncyClickable(
                                enabled = !isRefreshingAlbumLyrics,
                                pressedScale = 0.95f
                            ) {
                                onReFetchAlbumLyrics(key)
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isRefreshingAlbumLyrics) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isRefreshingAlbumLyrics,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode, elevated = true),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.albumLyricsRefetching,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Traditional / Simplified & Retranslate controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassActionPill(
                    label = strings.convertToSimplified,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    enabled = !isRefreshingAlbumLyrics,
                    onClick = { onToggleAlbumTraditional(false) }
                )
                GlassActionPill(
                    label = strings.convertToTraditional,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    enabled = !isRefreshingAlbumLyrics,
                    onClick = { onToggleAlbumTraditional(true) }
                )
                GlassActionPill(
                    label = strings.retranslateAlbumAction,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    enabled = !isRefreshingAlbumLyrics,
                    accent = true,
                    onClick = onRetranslateAlbum
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = strings.trackLyricsVersionHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 4.dp)
            ) {
                items(sortedTracks, key = { it.id }) { track ->
                    val hasOriginal = !track.originalLyrics.isNullOrBlank()
                    val hasTranslation = !track.translatedLyrics.isNullOrBlank()
                    val statusLabel = when {
                        hasOriginal && hasTranslation -> strings.trackStatusBilingual
                        hasOriginal -> strings.trackStatusOriginalOnly
                        else -> strings.trackStatusNoLyrics
                    }
                    val statusColor = when {
                        hasOriginal && hasTranslation -> if (isDark) Color(0xFF81C784) else Color(0xFF1B5E20)
                        hasOriginal -> if (isDark) Color(0xFFFFD54F) else Color(0xFFB45309)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode),
                        border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .bouncyItemClickable { onSelectTrack(track) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format("%02d", track.trackNumber),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!track.translatedTitle.isNullOrBlank()) {
                                    Text(
                                        text = track.translatedTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode))
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassActionPill(
    label: String,
    isDark: Boolean,
    isAmoledMode: Boolean,
    enabled: Boolean = true,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode, active = accent),
        border = BorderStroke(
            width = 0.5.dp,
            brush = if (accent) SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
            else glassBorderBrush(isDark, isAmoledMode)
        ),
        modifier = Modifier
            .clip(CircleShape)
            .bouncyClickable(enabled = enabled, pressedScale = 0.95f, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditAlbumSheet(
    album: AlbumEntity,
    isAmoledMode: Boolean = false,
    onSave: (
        title: String,
        translatedTitle: String?,
        artist: String,
        releaseYear: Int?,
        mediaType: String,
        coverUrl: String?,
        barcode: String?,
        notes: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var title by remember(album.id) { mutableStateOf(album.title) }
    var translatedTitle by remember(album.id) { mutableStateOf(album.translatedTitle ?: "") }
    var artist by remember(album.id) { mutableStateOf(album.artist) }
    var releaseYear by remember(album.id) {
        mutableStateOf(if (album.releaseYear.equals("N/A", ignoreCase = true)) "" else album.releaseYear)
    }
    var mediaType by remember(album.id) { mutableStateOf(album.mediaType.ifBlank { "CD" }.uppercase()) }
    var coverUrl by remember(album.id) { mutableStateOf(album.coverUrl) }
    var barcode by remember(album.id) { mutableStateOf(album.barcode ?: "") }
    var notes by remember(album.id) { mutableStateOf(album.notes ?: "") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverUrl = uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassSheetContainerColor(isDark = isDark, isAmoledMode = isAmoledMode),
        scrimColor = glassScrimColor(isDark = isDark),
        dragHandle = { GlassSheetDragHandle(isDark = isDark) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp
    ) {
        LockWindowRefreshRateEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.editAlbumInfoAction,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                GlassIconButton(
                    onClick = onDismiss,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 34.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.cancel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(coverUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = strings.albumCover,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                BouncyTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                    elevation = ButtonDefaults.filledTonalButtonElevation(0.dp, 0.dp, 0.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.pickFromGallery)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.albumTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = translatedTitle,
                onValueChange = { translatedTitle = it },
                label = { Text(strings.albumTranslatedTitleLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(strings.artistLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = releaseYear,
                    onValueChange = { releaseYear = it },
                    label = { Text(strings.releaseYearLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(114.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = strings.mediaTypeLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EDIT_MEDIA_TYPES.forEach { type ->
                    val selected = mediaType.equals(type, ignoreCase = true)
                    Surface(
                        shape = CircleShape,
                        color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode, active = selected),
                        border = BorderStroke(
                            width = if (selected) 1.dp else 0.5.dp,
                            brush = if (selected) SolidColor(MaterialTheme.colorScheme.primary)
                            else glassBorderBrush(isDark, isAmoledMode)
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .bouncyClickable(pressedScale = 0.95f) {
                                mediaType = type
                            }
                    ) {
                        Text(
                            text = type,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = coverUrl,
                onValueChange = { coverUrl = it },
                label = { Text(strings.coverUrlLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = barcode,
                onValueChange = { barcode = it },
                label = { Text(strings.barcodeLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(strings.notesLabel) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BouncyTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                    elevation = ButtonDefaults.filledTonalButtonElevation(0.dp, 0.dp, 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(strings.cancel)
                }

                BouncyButton(
                    onClick = {
                        val cleanTitle = title.trim()
                        val cleanArtist = artist.trim()
                        if (cleanTitle.isNotEmpty() && cleanArtist.isNotEmpty()) {
                            onSave(
                                cleanTitle,
                                translatedTitle.trim().ifBlank { null },
                                cleanArtist,
                                releaseYear.trim().toIntOrNull(),
                                mediaType,
                                coverUrl.trim().ifBlank { null },
                                barcode.trim().ifBlank { null },
                                notes.trim().ifBlank { null }
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    enabled = title.isNotBlank() && artist.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(strings.saveChanges, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
