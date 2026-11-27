package com.linernotes.app.presentation.booklet

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.bluetooth.CdConnectionState
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.core.i18n.resolveAppMessage
import com.linernotes.app.core.playback.MediaSourceApp
import com.linernotes.app.core.playback.PlaybackClockState
import com.linernotes.app.core.playback.TrackPlaybackState
import com.linernotes.app.domain.model.LyricDisplayMode
import com.linernotes.app.presentation.booklet.components.*
import com.linernotes.app.presentation.booklet.model.AnnotationLoadState
import com.linernotes.app.presentation.common.*
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricBookletScreen(
    albumId: String,
    onNavigateBack: () -> Unit,
    viewModel: LyricBookletViewModel = hiltViewModel()
) {
    LockWindowRefreshRateEffect()

    LaunchedEffect(albumId) {
        viewModel.setAlbumId(albumId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackClockState = viewModel.playbackClockFlow.collectAsStateWithLifecycle()
    val batchState by viewModel.batchTranslationState.collectAsStateWithLifecycle()
    val isBatchTranslatingThisAlbum = batchState.isTranslating && batchState.albumId == state.albumWithTracks?.album?.id
    val shelfAlbums by viewModel.allShelfAlbums.collectAsStateWithLifecycle()
    val bookletPages by viewModel.bookletPages.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val strings = LocalStrings.current
    var isCoverViewerOpen by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current

    val handleBackAction: () -> Unit = {
        when {
            state.expandedAnnotationLineIndex != null -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.collapseInlineAnnotation()
            }
            state.isImmersiveMode -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.setImmersiveMode(false)
            }
            state.selectedDiscogsDetail != null -> viewModel.closeDiscogsReleaseDetail()
            state.isDiscogsDetailLoading -> viewModel.closeDiscogsReleaseDetail()
            state.isDiscogsPickerOpen -> viewModel.openDiscogsPicker(false)
            state.isAnnotationSheetOpen -> viewModel.dismissAnnotationSheet()
            state.isSongStorySheetOpen -> viewModel.openSongStorySheet(false)
            state.isManualSearchSheetOpen -> viewModel.closeManualSearchSheet()
            isCoverViewerOpen -> isCoverViewerOpen = false
            state.isEditingSheetOpen -> viewModel.openEditSheet(false)
            state.isSettingsOpen -> viewModel.openSettings(false)
            state.isCdMatchAlbumOpen -> viewModel.openCdMatchAlbum(false)
            state.isCdTracklistOpen -> viewModel.openCdTracklist(false)
            state.isCdSheetOpen -> viewModel.openCdSheet(false)
            state.isBookletSheetOpen -> viewModel.openBookletSheet(false)
            else -> onNavigateBack()
        }
    }

    // 适配 Android 系统手势导航 (全面屏边缘侧滑返回上一级)
    BackHandler(enabled = true) {
        handleBackAction()
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.connectCdPlayer()
        }
    }

    val requestCdConnect: (android.bluetooth.BluetoothDevice?) -> Unit = { targetDevice ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                viewModel.connectCdPlayer(targetDevice)
            } else {
                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            viewModel.connectCdPlayer(targetDevice)
        }
    }

    val currentTrack = viewModel.getCurrentTrack()
    val bookletTracksCount = state.albumWithTracks?.tracks?.size ?: 0
    val totalTracks = if (bookletTracksCount > 0) bookletTracksCount else state.cdTotalTracks

    LaunchedEffect(state.userMessage, strings) {
        val rawMsg = state.userMessage ?: return@LaunchedEffect
        val resolved = resolveAppMessage(rawMsg, strings)
        if (!resolved.isNullOrBlank()) {
            snackbarHostState.showSnackbar(resolved)
        }
        viewModel.clearUserMessage()
    }

    val currentTrackState = remember(
        state.trackEpoch,
        currentTrack,
        state.albumWithTracks?.album,
        state.trackDurationMs,
        playbackClockState.value.currentPositionMs,
        playbackClockState.value.isPlaying,
        playbackClockState.value.lastUpdateTimeMs
    ) {
        val album = state.albumWithTracks?.album
        TrackPlaybackState(
            trackEpoch = state.trackEpoch,
            title = currentTrack?.title ?: album?.title.orEmpty(),
            artist = album?.artist.orEmpty(),
            album = album?.title.orEmpty(),
            durationMs = state.trackDurationMs,
            currentPositionMs = playbackClockState.value.currentPositionMs,
            isPlaying = playbackClockState.value.isPlaying,
            lastUpdateTimeMs = playbackClockState.value.lastUpdateTimeMs,
            coverUrl = album?.coverUrl,
            packageName = "com.linernotes.app",
            trackId = currentTrack?.id?.toString(),
            sourceApp = MediaSourceApp.CD_PLAYER
        )
    }

    val positionProvider = remember(viewModel) {
        { viewModel.playbackClockFlow.value.getEstimatedPositionMs() }
    }

    val isAnySheetOpen = state.isSettingsOpen ||
        state.isAnnotationSheetOpen ||
        state.isSongStorySheetOpen ||
        state.isManualSearchSheetOpen ||
        state.isEditingSheetOpen ||
        state.isCdSheetOpen ||
        state.isCdTracklistOpen ||
        state.isBookletSheetOpen ||
        state.isDiscogsPickerOpen ||
        state.selectedDiscogsDetail != null ||
        isCoverViewerOpen

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedVisibility(
                visible = !state.isImmersiveMode,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 2.dp)
                        ) {
                            val coverUrl = state.albumWithTracks?.album?.coverUrl
                            if (!coverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(coverUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClickable(pressedScale = 0.92f) { isCoverViewerOpen = true }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = currentTrack?.title ?: (state.albumWithTracks?.album?.title ?: ""),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.albumWithTracks?.album?.artist ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        BouncyIconButton(
                            onClick = onNavigateBack,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            modifier = Modifier.padding(start = 8.dp).size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    actions = {
                        // CD 蓝牙同步状态触钮
                        BouncyIconButton(
                            onClick = { viewModel.openCdSheet(true) },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (state.cdConnectionState == CdConnectionState.CONNECTED)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = if (state.cdConnectionState == CdConnectionState.CONNECTED)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(38.dp)
                        ) {
                            if (state.cdConnectionState == CdConnectionState.CONNECTING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = if (state.cdConnectionState == CdConnectionState.CONNECTED)
                                        Icons.Default.BluetoothConnected
                                    else Icons.Default.Bluetooth,
                                    contentDescription = strings.cdSyncTitle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 沉浸模式全屏切换 (Zen Immersive Mode)
                        BouncyIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleImmersiveMode()
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isImmersiveMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = "Immersive Mode",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Apple Music 风格三点更多按钮
                        Box {
                            BouncyIconButton(
                                onClick = { viewModel.setTranslateMenuOpen(!state.isTranslateMenuOpen) },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    contentColor = MaterialTheme.colorScheme.onBackground
                                ),
                                modifier = Modifier.padding(end = 8.dp).size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreHoriz,
                                    contentDescription = "More",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = state.isTranslateMenuOpen,
                                onDismissRequest = { viewModel.setTranslateMenuOpen(false) }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                strings.modeBilingual,
                                                fontWeight = if (state.displayMode == LyricDisplayMode.BILINGUAL) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (state.displayMode == LyricDisplayMode.BILINGUAL) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.setDisplayMode(LyricDisplayMode.BILINGUAL)
                                        viewModel.setTranslateMenuOpen(false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                strings.modeOriginal,
                                                fontWeight = if (state.displayMode == LyricDisplayMode.ORIGINAL_ONLY) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (state.displayMode == LyricDisplayMode.ORIGINAL_ONLY) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.setDisplayMode(LyricDisplayMode.ORIGINAL_ONLY)
                                        viewModel.setTranslateMenuOpen(false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                strings.modeTranslated,
                                                fontWeight = if (state.displayMode == LyricDisplayMode.TRANSLATED_ONLY) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (state.displayMode == LyricDisplayMode.TRANSLATED_ONLY) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.setDisplayMode(LyricDisplayMode.TRANSLATED_ONLY)
                                        viewModel.setTranslateMenuOpen(false)
                                    }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(strings.manualSearchLyricsBtn, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(strings.searchLyricVersionTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = { viewModel.openManualSearchSheet() },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(strings.fetchOfficialLyrics, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(strings.fetchOfficialLyricsDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.fetchOfficialLyricsCurrentTrack()
                                    },
                                    leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(strings.batchFetchOfficialAlbum, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(strings.batchFetchOfficialAlbumDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.batchFetchOfficialLyricsAlbum()
                                    },
                                    leadingIcon = { Icon(Icons.Default.Album, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text(strings.translateCurrentTrack, style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.retranslateCurrentTrack()
                                    },
                                    leadingIcon = { Icon(Icons.Default.FlashOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text(strings.batchTranslateAlbum, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(strings.batchTranslateAlbumDesc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.startBatchAlbumTranslation()
                                    },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = { Text(strings.convertCurrentTrackToTraditional, style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.convertCurrentTrackTranslation(toTraditional = true)
                                    },
                                    leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.convertCurrentTrackToSimplified, style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.convertCurrentTrackTranslation(toTraditional = false)
                                    },
                                    leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("日文发音标注 (Furigana)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                when (state.furiganaMode) {
                                                    FuriganaMode.OFF -> "当前: 关闭 · 点击开启假名"
                                                    FuriganaMode.HIRAGANA -> "当前: 振假名 (Hiragana) · 点击切换罗马音"
                                                    FuriganaMode.ROMAJI -> "当前: 罗马音 (Romaji) · 点击关闭"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        viewModel.cycleFuriganaMode()
                                        viewModel.setTranslateMenuOpen(false)
                                    },
                                    leadingIcon = { Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                                Text("拟物 CD 光盘转盘", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text("全息反射与物理 RPM 转速动效", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (state.isDiscViewExpanded) {
                                                Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    },
                                    onClick = {
                                        viewModel.toggleDiscViewExpanded()
                                        viewModel.setTranslateMenuOpen(false)
                                    },
                                    leadingIcon = { Icon(Icons.Default.DiscFull, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("实体画册 & 演职员表", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("翻阅 CD 扫描切页与官方 Credits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.openBookletSheet(true)
                                    },
                                    leadingIcon = { Icon(Icons.Default.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("切换实体 CD 版本 (Discogs)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("日版SHM-CD/美版/SACD/首版压盘与内页", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.openDiscogsPicker(true)
                                    },
                                    leadingIcon = { Icon(Icons.Default.DiscFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("重新检索 Genius 歌词典故", style = MaterialTheme.typography.bodyMedium)
                                            Text("重新抓取认证背景与内页故事", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.loadAnnotationsForCurrentTrack(forceRefresh = true)
                                    },
                                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                DropdownMenuItem(
                                    text = {
                                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("导出校准 LRC 歌词", style = MaterialTheme.typography.bodyMedium)
                                            Text("含时间轴偏移与双语对照", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        val lrcText = viewModel.getExportableLrc()
                                        val track = viewModel.getCurrentTrack()
                                        val fileName = "${track?.title ?: "lyrics"}.lrc"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, fileName)
                                            putExtra(Intent.EXTRA_TEXT, lrcText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "导出 LRC 歌词"))
                                    },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                                val menuIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                val menuGoldTint = if (menuIsDark) Color(0xFFFFD54F) else Color(0xFFB45309)
                                DropdownMenuItem(
                                    text = { Text(if (state.isTraditionalMode) "預熱全專典故與翻譯" else "预热全专典故与翻译", style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.forcePrewarmAlbum()
                                    },
                                    leadingIcon = { Icon(Icons.Default.FlashOn, contentDescription = null, tint = menuGoldTint) }
                                )

                                DropdownMenuItem(
                                    text = { Text(strings.editLyricsAction, style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.openEditSheet(true)
                                    },
                                    leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.settingsTitle, style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        viewModel.setTranslateMenuOpen(false)
                                        viewModel.openSettings(true)
                                    },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            val coverUrl = state.albumWithTracks?.album?.coverUrl
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

            AmbientGlowBackground(
                coverUrl = coverUrl,
                isDark = isDark,
                isAmoledMode = state.isAmoledMode,
                isDynamicAurora = state.isDynamicAuroraEnabled,
                isPaused = !state.isCompanionPlaying || isAnySheetOpen
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (isBatchTranslatingThisAlbum) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${strings.batchTranslatingBanner} [${batchState.currentTrackIndex}/${batchState.totalTracks}] ${batchState.currentTrackTitle ?: ""}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = { viewModel.cancelBatchAlbumTranslation() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            strings.cancel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                val progress = if (batchState.totalTracks > 0) {
                                    batchState.currentTrackIndex.toFloat() / batchState.totalTracks.toFloat()
                                } else 0f
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                )
                            }
                        }
                    }

                    val geniusAccent = if (isDark) Color(0xFFFFD54F) else Color(0xFFB45309)
                    AnimatedVisibility(
                        visible = state.isAlbumPrewarming && state.prewarmProgress != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        state.prewarmProgress?.let { (ready, total) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, geniusAccent.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 2.dp,
                                            color = geniusAccent
                                        )
                                        Text(
                                            text = if (state.isTraditionalMode)
                                                "正在後台靜默預熱全專典故與翻譯 · 已就緒 $ready/$total 首"
                                            else "正在后台静默预热全专典故与翻译 · 已就绪 $ready/$total 首",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                    Text(
                                        text = "0秒秒开",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = geniusAccent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 顶部控制与功能胶囊区 (沉浸模式下自动平滑收起)
                    AnimatedVisibility(
                        visible = !state.isImmersiveMode,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            AnimatedVisibility(
                                visible = state.isDiscViewExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                val discRpm = (500f - (state.currentTrackIndex.toFloat() / maxOf(totalTracks, 1)) * 300f).toInt()
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                ) {
                                    RotatingCdDisc(
                                        coverUrl = coverUrl,
                                        isPlaying = state.isCompanionPlaying,
                                        currentTrackIndex = state.currentTrackIndex,
                                        totalTracks = totalTracks,
                                        discSize = 220.dp,
                                        onClick = { viewModel.toggleCompanionPlay() }
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = if (state.isCompanionPlaying) "物理 CD 伺服转速: ~$discRpm RPM · 点击光盘启停" else "CD 伺服待机中 · 点击光盘启停",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. 实体内页画册
                                item {
                                    val pageCount = bookletPages.size
                                    val bookletLabel = if (pageCount > 0) {
                                        if (state.isTraditionalMode) "實體內頁 (${pageCount}P)" else "实体内页 (${pageCount}P)"
                                    } else {
                                        if (state.isTraditionalMode) "實體內頁" else "实体内页"
                                    }
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Book,
                                        label = bookletLabel,
                                        isActive = pageCount > 0,
                                        onClick = { viewModel.openBookletSheet(true) }
                                    )
                                }

                                // 2. Genius 歌词典故与创作背景故事
                                item {
                                    val hasAnnotations = state.lineAnnotations.isNotEmpty() || state.songStory != null
                                    val annotCount = state.lineAnnotations.values.distinctBy {
                                        if (it.id > 0L) it.id else "${it.lyricFragment}_${it.explanationText.take(20)}"
                                    }.size + (if (state.songStory != null) 1 else 0)
                                    val annotLabel = when {
                                        state.isLoadingAnnotations -> if (state.isTraditionalMode) "典故檢索中..." else "典故检索中..."
                                        state.songStory != null -> "${strings.storyBadge} ($annotCount)"
                                        hasAnnotations -> if (state.isTraditionalMode) "典故 ($annotCount)" else "典故 ($annotCount)"
                                        else -> if (state.isTraditionalMode) "重檢典故" else "重检典故"
                                    }
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.MenuBook,
                                        label = annotLabel,
                                        isActive = hasAnnotations || state.isLoadingAnnotations,
                                        tint = geniusAccent,
                                        onClick = {
                                            if (state.songStory != null) {
                                                viewModel.openSongStorySheet(true)
                                            } else {
                                                viewModel.loadAnnotationsForCurrentTrack(forceRefresh = true)
                                            }
                                        }
                                    )
                                }

                                // 3. 实体 CD 压盘版本库 (Discogs)
                                item {
                                    val editionLabel = state.selectedDiscogsDetail?.let {
                                        "CD · ${it.country ?: "首版"}"
                                    } ?: if (state.isTraditionalMode) "實體版本庫" else "实体版本库"
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Album,
                                        label = editionLabel,
                                        isActive = state.selectedDiscogsDetail != null,
                                        onClick = { viewModel.openDiscogsPicker(true) }
                                    )
                                }

                                // 4. 拟物 CD 旋转光盘视窗切换
                                item {
                                    val cdLabel = if (state.isDiscViewExpanded) {
                                        if (state.isTraditionalMode) "收起轉盤" else "收起转盘"
                                    } else {
                                        if (state.isTraditionalMode) "CD 轉盤" else "CD 转盘"
                                    }
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.DiscFull,
                                        label = cdLabel,
                                        isActive = state.isDiscViewExpanded,
                                        onClick = { viewModel.toggleDiscViewExpanded() }
                                    )
                                }

                                // 5. 歌词显示模式切换 (双语 / 原文 / 译文)
                                item {
                                    val modeLabel = when (state.displayMode) {
                                        LyricDisplayMode.BILINGUAL -> if (state.isTraditionalMode) "雙語對照" else "双语对照"
                                        LyricDisplayMode.ORIGINAL_ONLY -> if (state.isTraditionalMode) "純原文" else "纯原文"
                                        LyricDisplayMode.TRANSLATED_ONLY -> if (state.isTraditionalMode) "純譯文" else "纯译文"
                                    }
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Translate,
                                        label = modeLabel,
                                        isActive = state.displayMode == LyricDisplayMode.BILINGUAL,
                                        onClick = { viewModel.cycleDisplayMode() }
                                    )
                                }

                                // 6. 日文注音
                                item {
                                    val furiganaLabel = when (state.furiganaMode) {
                                        FuriganaMode.OFF -> if (state.isTraditionalMode) "注音: 關" else "注音: 关"
                                        FuriganaMode.HIRAGANA -> "注音: 假名"
                                        FuriganaMode.ROMAJI -> if (state.isTraditionalMode) "注音: 羅馬音" else "注音: 罗马音"
                                    }
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Language,
                                        label = furiganaLabel,
                                        isActive = state.furiganaMode != FuriganaMode.OFF,
                                        onClick = { viewModel.cycleFuriganaMode() }
                                    )
                                }

                                // 7. 繁简切换
                                item {
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Spellcheck,
                                        label = if (state.isTraditionalMode) "繁體" else "简体",
                                        isActive = state.isTraditionalMode,
                                        onClick = { viewModel.toggleTraditionalMode() }
                                    )
                                }

                                // 8. 时间轴校准
                                item {
                                    val offsetLabel = if (state.lyricOffsetMs != 0L) {
                                        "${if (state.lyricOffsetMs > 0) "+" else ""}${state.lyricOffsetMs}ms"
                                    } else {
                                        if (state.isTraditionalMode) "校準微調" else "校准微调"
                                    }
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Tune,
                                        label = offsetLabel,
                                        isActive = state.showCalibrationBar || state.lyricOffsetMs != 0L,
                                        onClick = { viewModel.toggleCalibrationBar() }
                                    )
                                }

                                // 9. 手动搜词切版本
                                item {
                                    CapsuleFeatureChip(
                                        icon = Icons.Default.Search,
                                        label = strings.manualSearchLyricsBtn,
                                        isActive = state.hasManualBinding,
                                        onClick = { viewModel.openManualSearchSheet() }
                                    )
                                }

                                // 10. 沉浸模式切换
                                item {
                                    val immersiveLabel = if (state.isImmersiveMode) "退出沉浸" else "沉浸模式"
                                    CapsuleFeatureChip(
                                        icon = if (state.isImmersiveMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        label = immersiveLabel,
                                        isActive = state.isImmersiveMode,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.toggleImmersiveMode()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // 主歌词流式视口 (Flagship 120Hz Domino Wave + Word-by-Word Karaoke)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .pointerInput(state.currentTrackIndex, totalTracks, isAnySheetOpen) {
                                if (isAnySheetOpen || totalTracks <= 1) return@pointerInput
                                var totalDragX = 0f
                                var startX = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        startX = offset.x
                                        totalDragX = 0f
                                    },
                                    onDragEnd = {
                                        val width = size.width
                                        val edgeThreshold = 48.dp.toPx()
                                        // 避让系统全面屏边缘返回手势热区，仅在中心内容区触发横向切歌
                                        if (startX > edgeThreshold && startX < width - edgeThreshold) {
                                            if (totalDragX > 150f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.previousTrack()
                                            } else if (totalDragX < -150f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.nextTrack()
                                            }
                                        }
                                        totalDragX = 0f
                                    },
                                    onDragCancel = { totalDragX = 0f },
                                    onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount }
                                )
                            }
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                        } else {
                            NowPlayingLyricsContent(
                                lyrics = state.alignedLyrics,
                                currentLineIndex = state.activeLineIndex,
                                annotatedLines = state.lineAnnotations,
                                isPlaying = state.isCompanionPlaying,
                                isTraditional = state.isTraditionalMode,
                                isLoadingLyrics = state.isLoadingLyrics,
                                isDark = isDark,
                                isAmoledMode = state.isAmoledMode,
                                trackState = currentTrackState,
                                positionProvider = positionProvider,
                                lyricOffsetMs = state.lyricOffsetMs,
                                isWordByWordEnabled = state.isWordByWordEnabled,
                                lyricAlignment = state.lyricAlignment,
                                lyricTextSize = state.lyricTextSize,
                                showPlaybackControls = !state.isImmersiveMode && state.showPlaybackControls,
                                furiganaMode = state.furiganaMode,
                                displayMode = state.displayMode,
                                missingTranslationNotice = state.missingTranslationNotice,
                                isRetryingTranslation = state.isRetryingTranslation,
                                onRetryTranslation = { viewModel.retryMissingTranslation() },
                                onSwitchToChineseTarget = { viewModel.switchToChineseTarget() },
                                onLineClicked = { line ->
                                    if (line.startTimeMs != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    viewModel.onLyricLineClicked(line)
                                },
                                onAnnotationClicked = { annotation ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.openAnnotation(annotation)
                                },
                                onRetryLyrics = { viewModel.reloadLyrics() },
                                onOpenManualSearch = { viewModel.openManualSearchSheet() }
                            )
                        }
                    }
                }

                // 沉浸式模式下极简浮动退出胶囊
                AnimatedVisibility(
                    visible = state.isImmersiveMode,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 20.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.setImmersiveMode(false)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleCompanionPlay()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.isCompanionPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (state.isTraditionalMode) "沉浸模式 · 點擊退出" else "沉浸模式 · 点击退出",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Default.FullscreenExit,
                                contentDescription = "Exit immersive",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 悬浮胶囊伴侣控制岛 (Floating Pill Island)
                AnimatedVisibility(
                    visible = !state.isImmersiveMode && state.showPlaybackControls,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    FloatingCompanionCapsule(
                        trackNumber = currentTrack?.trackNumber ?: (state.currentTrackIndex + 1),
                        totalTracks = totalTracks,
                        trackTitle = currentTrack?.title?.takeIf { it.isNotBlank() }
                            ?: if (state.cdConnectionState == CdConnectionState.CONNECTED && totalTracks > 0) {
                                "${strings.cdTrackFallback} ${String.format(java.util.Locale.getDefault(), "%02d", state.currentTrackIndex + 1)}"
                            } else "",
                        translatedTitle = currentTrack?.translatedTitle,
                        playbackClockFlow = viewModel.playbackClockFlow,
                        durationMs = state.trackDurationMs,
                        isPlaying = state.isCompanionPlaying,
                        hasPrevious = state.currentTrackIndex > 0,
                        hasNext = state.currentTrackIndex < totalTracks - 1,
                        showCalibration = state.showCalibrationBar,
                        currentOffsetMs = state.lyricOffsetMs,
                        cdConnectionState = state.cdConnectionState,
                        cdDeviceName = state.cdDeviceName,
                        onPrevious = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.previousTrack()
                        },
                        onNext = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.nextTrack()
                        },
                        onTogglePlay = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleCompanionPlay()
                        },
                        onSeek = { viewModel.seekCompanion(it) },
                        onAdjustOffset = { viewModel.adjustCompanionOffset(it) },
                        onResetOffset = { viewModel.resetCompanionOffset() },
                        onToggleCalibration = { viewModel.toggleCalibrationBar() },
                        onOpenCdSheet = { viewModel.openCdSheet(true) },
                        onOpenCdTracklist = { viewModel.openCdTracklist(true) }
                    )
                }
            }
        }
    }

    if (state.isEditingSheetOpen && currentTrack != null) {
        EditLyricSheet(
            track = currentTrack,
            onDismiss = { viewModel.openEditSheet(false) },
            onSave = { zhTitle, origLyrics, transLyrics ->
                viewModel.saveManualEdits(currentTrack.id, zhTitle, origLyrics, transLyrics)
            }
        )
    }

    if (state.isSettingsOpen) {
        LinerNotesSettingsSheet(
            isTrackContext = true,
            trackState = currentTrackState,
            hasSongStory = state.songStory != null,
            geniusNotice = if (state.annotationLoadState == AnnotationLoadState.FAILED) "Genius 典故检索失败" else null,
            isLoadingGenius = state.isLoadingAnnotations,
            furiganaMode = state.furiganaMode,
            isTraditionalChinese = state.isTraditionalMode,
            themeMode = state.themeMode,
            appLanguage = state.appLanguage,
            targetLanguage = state.targetLanguage,
            lyricsSource = state.lyricsSource,
            geniusToken = state.geniusToken,
            discogsToken = state.discogsToken,
            musixmatchToken = state.musixmatchToken,
            isAmoledMode = state.isAmoledMode,
            lyricAlignment = state.lyricAlignment,
            lyricTextSize = state.lyricTextSize,
            isDynamicAuroraEnabled = state.isDynamicAuroraEnabled,
            isWordByWordEnabled = state.isWordByWordEnabled,
            isDeCensorEnabled = state.isDeCensorEnabled,
            showPlaybackControls = state.showPlaybackControls,
            songOffsetMs = state.songOffsetMs,
            globalOffsetMs = state.globalOffsetMs,
            lyricOffsetMs = state.lyricOffsetMs,
            onOpenSongStory = {
                viewModel.openSettings(false)
                viewModel.openSongStorySheet(true)
            },
            onReloadGenius = { viewModel.loadAnnotationsForCurrentTrack(forceRefresh = true) },
            onAdjustSongOffset = viewModel::adjustSongOffset,
            onResetSongOffset = viewModel::resetSongOffset,
            onAdjustGlobalOffset = viewModel::adjustGlobalOffset,
            onResetGlobalOffset = viewModel::resetGlobalOffset,
            onAdjustOffset = viewModel::adjustSongOffset,
            onResetOffset = viewModel::resetSongOffset,
            onSetFuriganaMode = viewModel::setFuriganaMode,
            onToggleTraditionalChinese = viewModel::toggleTraditionalMode,
            onSetThemeMode = viewModel::setThemeMode,
            onSetAppLanguage = viewModel::setAppLanguage,
            onSetTargetLanguage = viewModel::setTargetLanguage,
            onSetLyricsSource = viewModel::setLyricsSource,
            onSetGeniusToken = viewModel::setGeniusToken,
            onSetDiscogsToken = viewModel::setDiscogsToken,
            onSetMusixmatchToken = viewModel::setMusixmatchToken,
            onSetAmoledMode = viewModel::setAmoledMode,
            onSetLyricAlignment = viewModel::setLyricAlignment,
            onSetLyricTextSize = viewModel::setLyricTextSize,
            onSetDynamicAuroraEnabled = viewModel::setDynamicAuroraEnabled,
            onSetWordByWordEnabled = viewModel::setWordByWordEnabled,
            onToggleDeCensor = viewModel::toggleDeCensor,
            onTogglePlaybackControls = viewModel::togglePlaybackControls,
            onReloadLyrics = viewModel::reloadLyrics,
            onOpenManualSearch = viewModel::openManualSearchSheet,
            onDismiss = { viewModel.openSettings(false) }
        )
    }

    if (state.isManualSearchSheetOpen) {
        ManualLyricSearchSheet(
            trackTitle = currentTrack?.title ?: state.albumWithTracks?.album?.title.orEmpty(),
            artistName = state.albumWithTracks?.album?.artist.orEmpty(),
            targetDurationMs = state.trackDurationMs,
            candidates = state.manualCandidates,
            isSearching = state.isSearchingCandidates,
            isApplying = state.isApplyingCandidate,
            hasManualBinding = state.hasManualBinding,
            errorMessage = state.candidateSearchError,
            isTraditional = state.isTraditionalMode,
            isAmoledMode = state.isAmoledMode,
            onSearch = viewModel::searchManualCandidates,
            onSelectCandidate = viewModel::applyManualLyricCandidate,
            onResetToAutoMatch = viewModel::resetManualLyricToAuto,
            onDismiss = { viewModel.closeManualSearchSheet() }
        )
    }

    if (state.isCdSheetOpen) {
        val pairedDevices = remember { viewModel.getPairedBluetoothDevices() }
        CdSyncSheet(
            connectionState = state.cdConnectionState,
            connectedDeviceName = state.cdDeviceName,
            pairedDevices = pairedDevices,
            onConnect = { device ->
                requestCdConnect(device)
            },
            onDisconnect = { viewModel.disconnectCdPlayer() },
            onDismiss = { viewModel.openCdSheet(false) },
            onOpenTracklist = {
                viewModel.openCdSheet(false)
                viewModel.openCdTracklist(true)
            }
        )
    }

    if (state.isCdTracklistOpen) {
        CdTracklistSheet(
            deviceName = state.cdDeviceName,
            connectionState = state.cdConnectionState,
            totalTracks = state.cdTotalTracks,
            currentTrackIndex = state.currentTrackIndex,
            cdPlaying = state.isCompanionPlaying,
            tracks = state.albumWithTracks?.tracks ?: emptyList(),
            album = state.albumWithTracks?.album,
            shelfAlbums = shelfAlbums,
            onSelectTrack = { trackIndex ->
                viewModel.playCdTrack(trackIndex)
                viewModel.openCdTracklist(false)
            },
            onTogglePlay = {
                viewModel.toggleCompanionPlay()
            },
            onSwitchAlbum = { targetAlbumId ->
                viewModel.switchAlbum(targetAlbumId)
            },
            onSaveMatchedAlbum = { matchedAlbum, matchedTracks ->
                viewModel.saveAndBindMatchedAlbum(matchedAlbum, matchedTracks)
            },
            onDismiss = { viewModel.openCdTracklist(false) }
        )
    }

    if (isCoverViewerOpen && !state.albumWithTracks?.album?.coverUrl.isNullOrBlank()) {
        val cover = state.albumWithTracks?.album?.coverUrl!!
        val discRpm = (500f - (state.currentTrackIndex.toFloat() / maxOf(totalTracks, 1)) * 300f).toInt()
        Dialog(onDismissRequest = { isCoverViewerOpen = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .shadow(elevation = 24.dp, shape = RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RotatingCdDisc(
                        coverUrl = cover,
                        isPlaying = state.isCompanionPlaying,
                        currentTrackIndex = state.currentTrackIndex,
                        totalTracks = totalTracks,
                        discSize = 250.dp,
                        onClick = { viewModel.toggleCompanionPlay() }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.albumWithTracks?.album?.title ?: "",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.albumWithTracks?.album?.artist ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = if (state.isCompanionPlaying) "物理 CD 伺服转速: ~$discRpm RPM · 全息激光反射" else "CD 伺服待机中 · 点击底栏起播",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (state.isBookletSheetOpen) {
        DigitalBookletSheet(
            album = state.albumWithTracks?.album,
            tracks = state.albumWithTracks?.tracks ?: emptyList(),
            pages = bookletPages,
            onAddPages = { uris -> viewModel.addBookletPages(uris) },
            onDeletePage = { pageId -> viewModel.deleteBookletPage(pageId) },
            onOpenDiscogsPicker = {
                viewModel.openBookletSheet(false)
                viewModel.openDiscogsPicker(true)
            },
            onDismiss = { viewModel.openBookletSheet(false) }
        )
    }

    if (state.isDiscogsPickerOpen) {
        val initialQuery = state.albumWithTracks?.album?.let { "${it.title} ${it.artist}" } ?: ""
        DiscogsReleasePickerSheet(
            initialQuery = initialQuery,
            results = state.discogsResults,
            isLoading = state.isDiscogsLoading,
            currentAlbumCover = state.albumWithTracks?.album?.coverUrl,
            discogsToken = viewModel.aiPreferences.discogsToken,
            onSearch = { query -> viewModel.searchDiscogs(query) },
            onSelectRelease = { releaseId -> viewModel.applyDiscogsRelease(releaseId) },
            onViewDetail = { releaseId -> viewModel.viewDiscogsReleaseDetail(releaseId) },
            onDismiss = { viewModel.openDiscogsPicker(false) }
        )
    }

    if (state.isDiscogsDetailLoading) {
        Dialog(onDismissRequest = { viewModel.closeDiscogsReleaseDetail() }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp
                    )
                    Text(
                        text = "正在拉取 Discogs 压盘详细档案...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (state.selectedDiscogsDetail != null) {
        DiscogsReleaseDetailSheet(
            detail = state.selectedDiscogsDetail!!,
            currentAlbumCover = state.albumWithTracks?.album?.coverUrl,
            discogsToken = viewModel.aiPreferences.discogsToken,
            onApplyRelease = { releaseId ->
                viewModel.applyDiscogsRelease(releaseId)
            },
            onDismiss = { viewModel.closeDiscogsReleaseDetail() }
        )
    }

    if (state.isSongStorySheetOpen) {
        NowPlayingSongStorySheet(
            story = state.songStory,
            isTranslating = state.isTranslatingSongStory,
            isTraditional = state.isTraditionalMode,
            isAmoledMode = state.isAmoledMode,
            onRetryTranslation = { viewModel.retrySongStoryTranslation() },
            onDismiss = { viewModel.openSongStorySheet(false) }
        )
    }

    if (state.isAnnotationSheetOpen && state.selectedAnnotation != null) {
        val matchedTranslation = remember(state.selectedAnnotation, state.alignedLyrics) {
            val annot = state.selectedAnnotation ?: return@remember null
            if (!annot.lyricTranslation.isNullOrBlank()) {
                return@remember annot.lyricTranslation
            }
            val frag = annot.lyricFragment.trim().lowercase()
            if (frag.isNotBlank()) {
                val matched = state.alignedLyrics.filter { line ->
                    val orig = line.original.trim().lowercase()
                    orig.isNotBlank() && (frag.contains(orig) || orig.contains(frag)) && line.translation.isNotBlank()
                }
                if (matched.isNotEmpty()) {
                    matched.joinToString("\n") { it.translation }
                } else null
            } else null
        }

        NowPlayingGeniusSheet(
            annotation = state.selectedAnnotation,
            lyricTranslation = matchedTranslation,
            isTranslating = state.isTranslatingAnnotation,
            isTraditional = state.isTraditionalMode,
            isAmoledMode = state.isAmoledMode,
            onRetryTranslation = { viewModel.retryAnnotationTranslation() },
            onDismiss = { viewModel.dismissAnnotationSheet() }
        )
    }
}

/**
 * Gemini 风格悬浮胶囊控制岛 (Floating Pill Island)
 */
@Composable
private fun FloatingCompanionCapsule(
    trackNumber: Int,
    totalTracks: Int,
    trackTitle: String,
    translatedTitle: String?,
    playbackClockFlow: StateFlow<PlaybackClockState>,
    durationMs: Long,
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    showCalibration: Boolean,
    currentOffsetMs: Long = 0L,
    cdConnectionState: CdConnectionState = CdConnectionState.DISCONNECTED,
    cdDeviceName: String? = null,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit = {},
    onToggleCalibration: () -> Unit,
    onOpenCdSheet: () -> Unit = {},
    onOpenCdTracklist: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = when (cdConnectionState) {
                CdConnectionState.CONNECTED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                CdConnectionState.CONNECTING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.90f)
                CdConnectionState.FAILED -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                CdConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            },
            border = BorderStroke(
                1.dp,
                if (cdConnectionState == CdConnectionState.CONNECTED) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .bouncyClickable(pressedScale = 0.94f) { onOpenCdSheet() }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                if (cdConnectionState == CdConnectionState.CONNECTING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when (cdConnectionState) {
                                    CdConnectionState.CONNECTED -> Color(0xFF4CAF50)
                                    CdConnectionState.FAILED -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                }
                            )
                    )
                }
                Text(
                    text = when (cdConnectionState) {
                        CdConnectionState.CONNECTED -> "已同步 CD: ${cdDeviceName ?: "山灵 EC Mini"}"
                        CdConnectionState.CONNECTING -> strings.cdSyncConnecting
                        CdConnectionState.FAILED -> "CD 连接失败 · 点击重试"
                        CdConnectionState.DISCONNECTED -> "未连接 CD 机 · 点击连接"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (cdConnectionState == CdConnectionState.CONNECTED) FontWeight.Bold else FontWeight.Medium,
                    color = when (cdConnectionState) {
                        CdConnectionState.CONNECTED -> MaterialTheme.colorScheme.onPrimaryContainer
                        CdConnectionState.FAILED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showCalibration,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .shadow(10.dp, RoundedCornerShape(20.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "时间轴微调: ${if (currentOffsetMs >= 0) "+$currentOffsetMs" else "$currentOffsetMs"} ms",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (currentOffsetMs != 0L) {
                            Text(
                                text = "· 重置 (0ms)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.bouncyClickable { onResetOffset() }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BouncyTonalButton(
                            onClick = { onAdjustOffset(-500L) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("-500ms", style = MaterialTheme.typography.labelSmall)
                        }
                        BouncyTonalButton(
                            onClick = { onAdjustOffset(-100L) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("-100ms", style = MaterialTheme.typography.labelSmall)
                        }
                        BouncyTonalButton(
                            onClick = { onAdjustOffset(100L) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("+100ms", style = MaterialTheme.typography.labelSmall)
                        }
                        BouncyTonalButton(
                            onClick = { onAdjustOffset(500L) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("+500ms", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 10.dp,
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.15f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(32.dp),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                CompanionProgressSlot(
                    playbackClockFlow = playbackClockFlow,
                    fallbackDurationMs = durationMs,
                    onSeek = onSeek
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .bouncyClickable(pressedScale = 0.96f) { onOpenCdTracklist() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            if (cdConnectionState == CdConnectionState.CONNECTED) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    modifier = Modifier.padding(end = 5.dp)
                                ) {
                                    Text(
                                        text = "CD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (trackTitle.isNotBlank()) "$trackNumber. $trackTitle" else "Track $trackNumber",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!translatedTitle.isNullOrBlank()) {
                            Text(
                                text = translatedTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        BouncyIconButton(
                            onClick = onPrevious,
                            enabled = hasPrevious,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = strings.prevTrack,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        val playInteractionSource = remember { MutableInteractionSource() }
                        val isPlayPressed by playInteractionSource.collectIsPressedAsState()
                        val heroScale by animateFloatAsState(
                            targetValue = if (isPlayPressed) 0.88f else if (isPlaying) 1.04f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "heroScale"
                        )
                        val heroAlpha by animateFloatAsState(
                            targetValue = if (isPlayPressed) 0.85f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "heroAlpha"
                        )

                        Surface(
                            onClick = onTogglePlay,
                            interactionSource = playInteractionSource,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(44.dp)
                                .scale(heroScale)
                                .graphicsLayer { alpha = heroAlpha }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = isPlaying,
                                    transitionSpec = {
                                        (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                                            scaleIn(initialScale = 0.8f))
                                            .togetherWith(
                                                fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                                                    scaleOut(targetScale = 0.8f)
                                            )
                                    },
                                    label = "playPause"
                                ) { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playing) strings.cdCompanionPause else strings.cdCompanionPlay,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }

                        BouncyIconButton(
                            onClick = onNext,
                            enabled = hasNext,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = strings.nextTrack,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        BouncyIconButton(
                            onClick = onOpenCdTracklist,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = strings.cdTracklistTitle,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        BouncyIconButton(
                            onClick = onToggleCalibration,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (showCalibration) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                contentColor = if (showCalibration) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Tune",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanionProgressSlot(
    playbackClockFlow: StateFlow<PlaybackClockState>,
    fallbackDurationMs: Long,
    onSeek: (Long) -> Unit
) {
    val playbackClock by playbackClockFlow.collectAsStateWithLifecycle()
    var isDragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableLongStateOf(0L) }
    var livePositionMs by remember { mutableLongStateOf(playbackClock.getEstimatedPositionMs()) }

    LaunchedEffect(
        playbackClock.trackEpoch,
        playbackClock.isPlaying,
        playbackClock.currentPositionMs,
        playbackClock.lastUpdateTimeMs,
        playbackClock.playbackSpeed,
        isDragging
    ) {
        livePositionMs = playbackClock.getEstimatedPositionMs()
        if (playbackClock.isPlaying && !isDragging) {
            while (isActive) {
                withFrameMillis {
                    livePositionMs = playbackClock.getEstimatedPositionMs()
                }
            }
        }
    }

    val effectiveDurationMs = playbackClock.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
    val maxDuration = effectiveDurationMs.coerceAtLeast(1L)
    val displayPosMs = if (isDragging) dragPositionMs else livePositionMs
    val sliderPos = (displayPosMs.toFloat() / maxDuration.toFloat()).coerceIn(0f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = formatTime(displayPosMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(38.dp)
        )
        Slider(
            value = sliderPos,
            onValueChange = { frac ->
                isDragging = true
                dragPositionMs = (frac * maxDuration).toLong()
            },
            onValueChangeFinished = {
                onSeek(dragPositionMs)
                isDragging = false
            },
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .padding(horizontal = 4.dp)
        )
        Text(
            text = formatTime(effectiveDurationMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(java.util.Locale.US, "%02d:%02d", min, sec)
}

@Composable
private fun CapsuleFeatureChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val activeBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val inactiveBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val activeBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val inactiveBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
    val contentColor = tint ?: if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = CircleShape,
        color = if (isActive) activeBg else inactiveBg,
        border = BorderStroke(0.5.dp, if (isActive) activeBorder else inactiveBorder),
        modifier = modifier
            .height(32.dp)
            .bouncyClickable(
                pressedScale = 0.93f,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = 0.2.sp
                ),
                color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
