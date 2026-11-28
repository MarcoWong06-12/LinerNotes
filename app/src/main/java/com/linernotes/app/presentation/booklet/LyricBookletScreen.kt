package com.linernotes.app.presentation.booklet

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.linernotes.app.core.playback.TrackPlaybackState
import com.linernotes.app.domain.model.LyricDisplayMode
import com.linernotes.app.presentation.booklet.components.CdSyncSheet
import com.linernotes.app.presentation.booklet.components.CdTracklistSheet
import com.linernotes.app.presentation.booklet.components.DigitalBookletSheet
import com.linernotes.app.presentation.booklet.components.DiscogsReleaseDetailSheet
import com.linernotes.app.presentation.booklet.components.DiscogsReleasePickerSheet
import com.linernotes.app.presentation.booklet.components.EditLyricSheet
import com.linernotes.app.presentation.booklet.components.LinerNotesSettingsSheet
import com.linernotes.app.presentation.booklet.components.ManualLyricSearchSheet
import com.linernotes.app.presentation.booklet.components.NowPlayingGeniusSheet
import com.linernotes.app.presentation.booklet.components.NowPlayingLyricsContent
import com.linernotes.app.presentation.booklet.components.NowPlayingSongStorySheet
import com.linernotes.app.presentation.booklet.components.RotatingCdDisc
import com.linernotes.app.presentation.booklet.components.SleekCompanionDock
import com.linernotes.app.presentation.booklet.model.AnnotationLoadState
import com.linernotes.app.presentation.common.AmbientGlowBackground
import com.linernotes.app.presentation.common.FuriganaMode
import com.linernotes.app.presentation.common.GlassIconButton
import com.linernotes.app.presentation.common.LockWindowRefreshRateEffect
import com.linernotes.app.presentation.common.bouncyClickable
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassPillColor
import com.linernotes.app.presentation.common.glassScrimColor
import com.linernotes.app.presentation.common.glassSheetContainerColor
import com.linernotes.app.presentation.common.glassSurfaceColor
import com.linernotes.app.presentation.theme.PaperWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()

    var isCoverViewerOpen by remember { mutableStateOf(false) }
    var cdToolsExpanded by rememberSaveable { mutableStateOf(false) }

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
    val coverUrl = state.albumWithTracks?.album?.coverUrl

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

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryHeaderColor = if (isDark) Color.White.copy(alpha = 0.94f) else Color(0xFF15171E)
    val secondaryHeaderColor = if (isDark) Color.White.copy(alpha = 0.66f) else Color(0xFF525866)
    val geniusAccent = if (isDark) Color(0xFFFFD54F) else Color(0xFFB45309)

    val isAnySheetOpen = state.isSettingsOpen ||
        state.isAnnotationSheetOpen ||
        state.isSongStorySheetOpen ||
        state.isManualSearchSheetOpen ||
        state.isEditingSheetOpen ||
        state.isCdSheetOpen ||
        state.isCdTracklistOpen ||
        state.isCdMatchAlbumOpen ||
        state.isBookletSheetOpen ||
        state.isDiscogsPickerOpen ||
        state.selectedDiscogsDetail != null ||
        isCoverViewerOpen

    val sheetBackdropColor = if (isDark) Color.Black else PaperWhite

    // 1:1 交互式左右划切歌动力学状态
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx().coerceAtLeast(360f) }
    val swipeThresholdPx = (screenWidthPx * 0.24f).coerceIn(135f, 260f)
    val flingVelocityThresholdPx = with(density) { 460.dp.toPx() }
    val swipeOffsetX = remember { Animatable(0f) }
    val swipeContentAlpha = remember { Animatable(1f) }
    var awaitingSkipDirection by remember { mutableIntStateOf(0) }
    var awaitingSkipSeq by remember { mutableIntStateOf(0) }

    val currentTrackKey = remember(state.trackEpoch, state.currentTrackIndex, currentTrack?.id) {
        "${state.trackEpoch}|${state.currentTrackIndex}|${currentTrack?.id ?: -1L}"
    }

    LaunchedEffect(currentTrackKey) {
        val dir = awaitingSkipDirection
        if (dir != 0) {
            awaitingSkipDirection = 0
            swipeOffsetX.snapTo(if (dir < 0) screenWidthPx * 0.34f else -screenWidthPx * 0.34f)
            launch {
                swipeContentAlpha.animateTo(1f, tween(durationMillis = 220, easing = LinearOutSlowInEasing))
            }
            swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 360f))
        }
    }

    // 超时兜底：若目标曲目未发生变更，750ms 后平滑回正，避免界面长期隐身
    LaunchedEffect(awaitingSkipDirection, awaitingSkipSeq) {
        if (awaitingSkipDirection != 0) {
            delay(750L)
            if (awaitingSkipDirection != 0) {
                awaitingSkipDirection = 0
                launch { swipeContentAlpha.animateTo(1f, tween(180)) }
                swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f))
            }
        }
    }

    fun triggerTrackSkip(direction: Int, releaseVelocityX: Float = 0f) {
        val canSkipNext = direction < 0 && state.currentTrackIndex < totalTracks - 1
        val canSkipPrev = direction > 0 && state.currentTrackIndex > 0
        if (!canSkipNext && !canSkipPrev) {
            coroutineScope.launch {
                swipeContentAlpha.animateTo(1f, tween(150))
                swipeOffsetX.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                    initialVelocity = releaseVelocityX
                )
            }
            return
        }

        awaitingSkipDirection = direction
        awaitingSkipSeq++
        if (direction < 0) viewModel.nextTrack() else viewModel.previousTrack()
        coroutineScope.launch {
            val exitTarget = if (direction < 0) -screenWidthPx * 0.88f else screenWidthPx * 0.88f
            val seededVelocity = if (direction < 0) {
                releaseVelocityX.coerceAtMost(-screenWidthPx * 1.4f)
            } else {
                releaseVelocityX.coerceAtLeast(screenWidthPx * 1.4f)
            }
            launch {
                swipeContentAlpha.animateTo(0f, tween(durationMillis = 120, easing = FastOutLinearInEasing))
            }
            swipeOffsetX.animateTo(
                targetValue = exitTarget,
                animationSpec = spring(dampingRatio = 1.0f, stiffness = 560f),
                initialVelocity = seededVelocity
            )
        }
    }

    // iOS 18 抽屉纵深视差栈参数
    val contentParallaxScale by animateFloatAsState(
        targetValue = if (isAnySheetOpen) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "bookletParallaxScale"
    )
    val contentParallaxAlpha by animateFloatAsState(
        targetValue = if (isAnySheetOpen) 0.84f else 1.0f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "bookletParallaxAlpha"
    )
    val contentParallaxOffsetY by animateDpAsState(
        targetValue = if (isAnySheetOpen) 12.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        label = "bookletParallaxOffsetY"
    )
    val contentCornerRadius by animateDpAsState(
        targetValue = if (isAnySheetOpen) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f),
        label = "bookletParallaxCornerRadius"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                if (isAnySheetOpen) {
                    drawRect(sheetBackdropColor)
                }
            }
    ) {
        // 纵深缩放主舞台
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = contentParallaxScale
                    scaleY = contentParallaxScale
                    translationY = contentParallaxOffsetY.toPx()
                    alpha = contentParallaxAlpha
                    transformOrigin = TransformOrigin(0.5f, 0.15f)
                    if (contentCornerRadius > 0.5.dp) {
                        shape = RoundedCornerShape(contentCornerRadius)
                        clip = true
                    }
                }
        ) {
            AmbientGlowBackground(
                coverUrl = coverUrl,
                isDark = isDark,
                isAmoledMode = state.isAmoledMode,
                isDynamicAurora = state.isDynamicAuroraEnabled,
                isPaused = !state.isCompanionPlaying || isAnySheetOpen
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. 极简通透液态玻璃顶栏
                AnimatedVisibility(
                    visible = !state.isImmersiveMode,
                    enter = fadeIn(tween(180)) + slideInVertically(
                        initialOffsetY = { -it / 2 },
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 340f)
                    ),
                    exit = fadeOut(tween(150)) + slideOutVertically(
                        targetOffsetY = { -it / 2 },
                        animationSpec = tween(200)
                    )
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            // 左侧：返回 + 36dp 封面微缩图 + Marquee 标题/歌手（点击搜词版本）
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                GlassIconButton(
                                    onClick = onNavigateBack,
                                    isDark = isDark,
                                    isAmoledMode = state.isAmoledMode,
                                    size = 38.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.back,
                                        tint = primaryHeaderColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // 36dp 封面缩略图（点击放大 CD 旋转视图）
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            BorderStroke(
                                                0.5.dp,
                                                if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.12f)
                                            ),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .bouncyClickable(pressedScale = 0.92f) {
                                            if (!coverUrl.isNullOrBlank()) {
                                                isCoverViewerOpen = true
                                            }
                                        }
                                ) {
                                    if (!coverUrl.isNullOrBlank()) {
                                        val coverRequest = remember(coverUrl) {
                                            ImageRequest.Builder(context)
                                                .data(coverUrl)
                                                .crossfade(true)
                                                .build()
                                        }
                                        AsyncImage(
                                            model = coverRequest,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(glassPillColor(isDark = isDark, isAmoledMode = state.isAmoledMode))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = secondaryHeaderColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // 歌名与歌手（跑马灯不截断 + 轻触搜词版本）
                                val headerTitle = currentTrack?.title?.takeIf { it.isNotBlank() }
                                    ?: state.albumWithTracks?.album?.title.orEmpty()
                                val headerArtist = state.albumWithTracks?.album?.artist.orEmpty()
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .bouncyClickable(pressedScale = 0.97f) {
                                            viewModel.openManualSearchSheet()
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = headerTitle,
                                        color = primaryHeaderColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                    )
                                    if (headerArtist.isNotBlank()) {
                                        Text(
                                            text = headerArtist,
                                            color = secondaryHeaderColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // 右侧动作胶囊群：Story Orb + CD Sync + CD Quick Tools Toggle + More Menu
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                // 琥珀色 Song Story 玻璃球
                                AnimatedVisibility(
                                    visible = state.songStory != null || state.isLoadingAnnotations || state.lineAnnotations.isNotEmpty(),
                                    enter = fadeIn(tween(200)) + scaleIn(
                                        initialScale = 0.86f,
                                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 380f)
                                    ),
                                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.86f)
                                ) {
                                    GlassIconButton(
                                        onClick = {
                                            if (state.songStory != null) {
                                                viewModel.openSongStorySheet(true)
                                            } else {
                                                viewModel.loadAnnotationsForCurrentTrack(forceRefresh = true)
                                            }
                                        },
                                        isDark = isDark,
                                        isAmoledMode = state.isAmoledMode,
                                        isActive = state.songStory != null,
                                        activeContainerColor = geniusAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                                        size = 36.dp
                                    ) {
                                        if (state.isLoadingAnnotations && state.songStory == null) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(15.dp),
                                                strokeWidth = 1.8.dp,
                                                color = geniusAccent
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = strings.storyBadge,
                                                tint = geniusAccent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }

                                // CD 蓝牙连接触钮
                                GlassIconButton(
                                    onClick = { viewModel.openCdSheet(true) },
                                    isDark = isDark,
                                    isAmoledMode = state.isAmoledMode,
                                    isActive = state.cdConnectionState == CdConnectionState.CONNECTED,
                                    activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.16f),
                                    size = 36.dp
                                ) {
                                    if (state.cdConnectionState == CdConnectionState.CONNECTING) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 1.8.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (state.cdConnectionState == CdConnectionState.CONNECTED) {
                                                Icons.Default.BluetoothConnected
                                            } else {
                                                Icons.Default.Bluetooth
                                            },
                                            contentDescription = strings.cdSyncTitle,
                                            tint = if (state.cdConnectionState == CdConnectionState.CONNECTED) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                primaryHeaderColor
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // CD 工具栏折叠切换触钮（默认收起，保持 >85% 纯净歌词视口）
                                GlassIconButton(
                                    onClick = { cdToolsExpanded = !cdToolsExpanded },
                                    isDark = isDark,
                                    isAmoledMode = state.isAmoledMode,
                                    isActive = cdToolsExpanded || state.isDiscViewExpanded,
                                    activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f),
                                    size = 36.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Album,
                                        contentDescription = "CD Tools",
                                        tint = if (cdToolsExpanded || state.isDiscViewExpanded) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            primaryHeaderColor
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Apple 风格三点更多菜单
                                Box {
                                    GlassIconButton(
                                        onClick = { viewModel.setTranslateMenuOpen(!state.isTranslateMenuOpen) },
                                        isDark = isDark,
                                        isAmoledMode = state.isAmoledMode,
                                        size = 36.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreHoriz,
                                            contentDescription = "More",
                                            tint = primaryHeaderColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = state.isTranslateMenuOpen,
                                        onDismissRequest = { viewModel.setTranslateMenuOpen(false) },
                                        shape = RoundedCornerShape(22.dp),
                                        containerColor = glassSheetContainerColor(isDark = isDark, isAmoledMode = state.isAmoledMode),
                                        shadowElevation = 18.dp,
                                        border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode))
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

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                        )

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

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                        )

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

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                        )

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

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                        )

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

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                                        )

                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (state.isTraditionalMode) "預熱全專典故與翻譯" else "预热全专典故与翻译",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            },
                                            onClick = {
                                                viewModel.setTranslateMenuOpen(false)
                                                viewModel.forcePrewarmAlbum()
                                            },
                                            leadingIcon = { Icon(Icons.Default.FlashOn, contentDescription = null, tint = geniusAccent) }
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
                            }
                        }

                        // 可折叠液态玻璃 CD 工具条（默认隐藏，点击顶栏专辑按钮展开）
                        AnimatedVisibility(
                            visible = cdToolsExpanded,
                            enter = expandVertically(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f)
                            ) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode),
                                border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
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
                                            hasAnnotations -> "典故 ($annotCount)"
                                            else -> if (state.isTraditionalMode) "重檢典故" else "重检典故"
                                        }
                                        CapsuleFeatureChip(
                                            icon = Icons.Default.MenuBook,
                                            label = annotLabel,
                                            isActive = hasAnnotations || state.isLoadingAnnotations,
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
                                            onClick = { viewModel.toggleDiscViewExpanded() }
                                        )
                                    }

                                    // 5. 歌词显示模式切换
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
                                            onClick = { viewModel.cycleFuriganaMode() }
                                        )
                                    }

                                    // 7. 繁简切换
                                    item {
                                        CapsuleFeatureChip(
                                            icon = Icons.Default.Spellcheck,
                                            label = if (state.isTraditionalMode) "繁體" else "简体",
                                            isActive = state.isTraditionalMode,
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
                                            onClick = { viewModel.toggleCalibrationBar() }
                                        )
                                    }

                                    // 9. 手动搜词切版本
                                    item {
                                        CapsuleFeatureChip(
                                            icon = Icons.Default.Search,
                                            label = strings.manualSearchLyricsBtn,
                                            isActive = state.hasManualBinding,
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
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
                                            isDark = isDark,
                                            isAmoledMode = state.isAmoledMode,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                viewModel.toggleImmersiveMode()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. 批量翻译 / 全专预热液态玻璃轻量横幅
                if (isBatchTranslatingThisAlbum) {
                    Surface(
                        color = glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode, elevated = true),
                        border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode)),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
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
                                        color = primaryHeaderColor,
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

                AnimatedVisibility(
                    visible = !state.isImmersiveMode && state.isAlbumPrewarming && state.prewarmProgress != null,
                    enter = expandVertically(animationSpec = spring(0.88f, 380f)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                ) {
                    state.prewarmProgress?.let { (ready, total) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode),
                            border = BorderStroke(0.5.dp, geniusAccent.copy(alpha = 0.42f)),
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
                                        text = if (state.isTraditionalMode) {
                                            "正在後台靜默預熱全專典故與翻譯 · 已就緒 $ready/$total 首"
                                        } else {
                                            "正在后台静默预热全专典故与翻译 · 已就绪 $ready/$total 首"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = secondaryHeaderColor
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

                // 3. 折叠式拟物 CD 旋转光盘视窗
                AnimatedVisibility(
                    visible = !state.isImmersiveMode && state.isDiscViewExpanded,
                    enter = expandVertically(animationSpec = spring(0.88f, 360f)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                ) {
                    val discRpm = (500f - (state.currentTrackIndex.toFloat() / maxOf(totalTracks, 1)) * 300f).toInt()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        RotatingCdDisc(
                            coverUrl = coverUrl,
                            isPlaying = state.isCompanionPlaying,
                            currentTrackIndex = state.currentTrackIndex,
                            totalTracks = totalTracks,
                            discSize = 216.dp,
                            onClick = { viewModel.toggleCompanionPlay() }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = CircleShape,
                            color = glassPillColor(isDark = isDark, isAmoledMode = state.isAmoledMode, active = state.isCompanionPlaying),
                            border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode))
                        ) {
                            Text(
                                text = if (state.isCompanionPlaying) {
                                    "物理 CD 伺服转速: ~$discRpm RPM · 点击光盘启停"
                                } else {
                                    "CD 伺服待机中 · 点击光盘启停"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryHeaderColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 4. 主歌词流式视口 (120Hz Domino Wave + 1:1 交互式左右划切歌 + 严格避让 48dp 边缘返回热区)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val swipeModifier = if (totalTracks > 1 && !isAnySheetOpen) {
                        Modifier.pointerInput(screenWidthPx, swipeThresholdPx, state.currentTrackIndex, totalTracks) {
                            val velocityTracker = VelocityTracker()
                            val edgeThresholdPx = with(density) { 48.dp.toPx() }
                            var isEdgeGesture = false
                            var hasTriggeredHaptic = false

                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    val width = size.width.toFloat()
                                    isEdgeGesture = startOffset.x <= edgeThresholdPx || startOffset.x >= width - edgeThresholdPx
                                    if (isEdgeGesture) return@detectHorizontalDragGestures
                                    velocityTracker.resetTracking()
                                    hasTriggeredHaptic = false
                                    awaitingSkipDirection = 0
                                    coroutineScope.launch {
                                        swipeContentAlpha.snapTo(1f)
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (isEdgeGesture) return@detectHorizontalDragGestures
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val current = swipeOffsetX.value
                                    val damping = if (kotlin.math.abs(current) < swipeThresholdPx) 0.85f else 0.42f
                                    val newOffset = current + dragAmount * damping
                                    coroutineScope.launch {
                                        swipeOffsetX.snapTo(newOffset)
                                    }
                                    if (!hasTriggeredHaptic && kotlin.math.abs(newOffset) >= swipeThresholdPx) {
                                        hasTriggeredHaptic = true
                                        try {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        } catch (_: Exception) {}
                                    } else if (hasTriggeredHaptic && kotlin.math.abs(newOffset) < swipeThresholdPx) {
                                        hasTriggeredHaptic = false
                                    }
                                },
                                onDragEnd = {
                                    if (isEdgeGesture) {
                                        isEdgeGesture = false
                                        return@detectHorizontalDragGestures
                                    }
                                    val currentOffset = swipeOffsetX.value
                                    val vx = velocityTracker.calculateVelocity().x
                                    val flickNext = currentOffset <= -swipeThresholdPx ||
                                        (currentOffset < -24f && vx <= -flingVelocityThresholdPx)
                                    val flickPrev = currentOffset >= swipeThresholdPx ||
                                        (currentOffset > 24f && vx >= flingVelocityThresholdPx)

                                    when {
                                        flickNext -> triggerTrackSkip(direction = -1, releaseVelocityX = vx)
                                        flickPrev -> triggerTrackSkip(direction = 1, releaseVelocityX = vx)
                                        else -> coroutineScope.launch {
                                            swipeOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                                initialVelocity = vx
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    if (isEdgeGesture) {
                                        isEdgeGesture = false
                                        return@detectHorizontalDragGestures
                                    }
                                    coroutineScope.launch {
                                        swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 460f))
                                    }
                                }
                            )
                        }
                    } else Modifier

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(swipeModifier)
                            .graphicsLayer {
                                translationX = swipeOffsetX.value
                                val dragRatio = (kotlin.math.abs(swipeOffsetX.value) / screenWidthPx).coerceIn(0f, 1f)
                                alpha = (swipeContentAlpha.value * (1f - dragRatio * 0.45f)).coerceIn(0f, 1f)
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

                    // 左右划切歌悬浮指示微徽标
                    val swipeDirection by remember {
                        derivedStateOf {
                            if (awaitingSkipDirection != 0) 0
                            else when {
                                swipeOffsetX.value < -24f && state.currentTrackIndex < totalTracks - 1 -> -1
                                swipeOffsetX.value > 24f && state.currentTrackIndex > 0 -> 1
                                else -> 0
                            }
                        }
                    }
                    val isThresholdArmed by remember(swipeThresholdPx) {
                        derivedStateOf { kotlin.math.abs(swipeOffsetX.value) >= swipeThresholdPx }
                    }
                    if (swipeDirection != 0) {
                        val armedBonusScale by animateFloatAsState(
                            targetValue = if (isThresholdArmed) 1.16f else 1.0f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
                            label = "bookletSwipeArmedBonusScale"
                        )
                        val indicatorBg = if (isThresholdArmed) {
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.30f else 0.18f)
                        } else {
                            glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode)
                        }
                        val indicatorTint = if (isDark) Color.White else if (isThresholdArmed) MaterialTheme.colorScheme.primary else primaryHeaderColor

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = if (swipeDirection < 0) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                color = indicatorBg,
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (isThresholdArmed) 1.2.dp else 0.5.dp,
                                    brush = glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode)
                                ),
                                shadowElevation = if (isDark) 0.dp else 6.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        val ratio = (kotlin.math.abs(swipeOffsetX.value) / swipeThresholdPx).coerceIn(0f, 1f)
                                        val baseScale = (0.74f + 0.26f * ratio) * armedBonusScale
                                        scaleX = baseScale
                                        scaleY = baseScale
                                        alpha = ratio
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (swipeDirection < 0) Icons.Default.SkipNext else Icons.Default.SkipPrevious,
                                        contentDescription = null,
                                        tint = indicatorTint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. 沉浸式极简液态玻璃退出胶囊
            AnimatedVisibility(
                visible = state.isImmersiveMode,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    shape = CircleShape,
                    color = glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode, elevated = true),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode)),
                    shadowElevation = if (isDark) 10.dp else 6.dp,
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
                            color = primaryHeaderColor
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

            // 6. 全新液态玻璃伴侣播放坞 (SleekCompanionDock)
            AnimatedVisibility(
                visible = !state.isImmersiveMode && state.showPlaybackControls,
                enter = slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                SleekCompanionDock(
                    trackNumber = currentTrack?.trackNumber ?: (state.currentTrackIndex + 1),
                    totalTracks = totalTracks,
                    trackTitle = currentTrack?.title?.takeIf { it.isNotBlank() }
                        ?: if (state.cdConnectionState == CdConnectionState.CONNECTED && totalTracks > 0) {
                            "${strings.cdTrackFallback} ${String.format(java.util.Locale.getDefault(), "%02d", state.currentTrackIndex + 1)}"
                        } else "",
                    translatedTitle = currentTrack?.translatedTitle,
                    durationMs = state.trackDurationMs,
                    playbackClockFlow = viewModel.playbackClockFlow,
                    trackEpoch = state.trackEpoch,
                    isPlaying = state.isCompanionPlaying,
                    hasPrevious = state.currentTrackIndex > 0,
                    hasNext = state.currentTrackIndex < totalTracks - 1,
                    showCalibration = state.showCalibrationBar,
                    currentOffsetMs = state.lyricOffsetMs,
                    cdConnectionState = state.cdConnectionState,
                    cdDeviceName = state.cdDeviceName,
                    isDark = isDark,
                    isAmoledMode = state.isAmoledMode,
                    onPrevious = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerTrackSkip(direction = 1)
                    },
                    onNext = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerTrackSkip(direction = -1)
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

            // 7. 浮动提示条 (SnackbarHost)
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        horizontal = 16.dp,
                        vertical = if (!state.isImmersiveMode && state.showPlaybackControls) 144.dp else 20.dp
                    )
            )
        }

        // 8. 通透液态玻璃专辑封面与旋转 CD 预览浮层（置于视差舞台外层呈现立体弹入）
        AnimatedVisibility(
            visible = isCoverViewerOpen && !coverUrl.isNullOrBlank(),
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f)
        ) {
            val cover = coverUrl.orEmpty()
            val discRpm = (500f - (state.currentTrackIndex.toFloat() / maxOf(totalTracks, 1)) * 300f).toInt()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(glassScrimColor(isDark = isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { isCoverViewerOpen = false }
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode, elevated = true),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode)),
                    shadowElevation = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RotatingCdDisc(
                            coverUrl = cover,
                            isPlaying = state.isCompanionPlaying,
                            currentTrackIndex = state.currentTrackIndex,
                            totalTracks = totalTracks,
                            discSize = 248.dp,
                            onClick = { viewModel.toggleCompanionPlay() }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = state.albumWithTracks?.album?.title ?: "",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = primaryHeaderColor,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.albumWithTracks?.album?.artist ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryHeaderColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = glassPillColor(isDark = isDark, isAmoledMode = state.isAmoledMode, active = state.isCompanionPlaying),
                            border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode))
                        ) {
                            Text(
                                text = if (state.isCompanionPlaying) {
                                    "物理 CD 伺服转速: ~$discRpm RPM · 全息激光反射"
                                } else {
                                    "CD 伺服待机中 · 点击底栏起播"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryHeaderColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // --- 全部 10 个底部功能抽屉与弹窗 ---
    if (state.isEditingSheetOpen && currentTrack != null) {
        EditLyricSheet(
            track = currentTrack,
            isAmoledMode = state.isAmoledMode,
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
            isAmoledMode = state.isAmoledMode,
            onConnect = { device -> requestCdConnect(device) },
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
            isAmoledMode = state.isAmoledMode,
            onSelectTrack = { trackIndex ->
                viewModel.playCdTrack(trackIndex)
                viewModel.openCdTracklist(false)
            },
            onTogglePlay = { viewModel.toggleCompanionPlay() },
            onSwitchAlbum = { targetAlbumId -> viewModel.switchAlbum(targetAlbumId) },
            onSaveMatchedAlbum = { matchedAlbum, matchedTracks ->
                viewModel.saveAndBindMatchedAlbum(matchedAlbum, matchedTracks)
            },
            onDismiss = { viewModel.openCdTracklist(false) }
        )
    }

    if (state.isBookletSheetOpen) {
        DigitalBookletSheet(
            album = state.albumWithTracks?.album,
            tracks = state.albumWithTracks?.tracks ?: emptyList(),
            pages = bookletPages,
            isAmoledMode = state.isAmoledMode,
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
            isAmoledMode = state.isAmoledMode,
            onSearch = { query -> viewModel.searchDiscogs(query) },
            onSelectRelease = { releaseId -> viewModel.applyDiscogsRelease(releaseId) },
            onViewDetail = { releaseId -> viewModel.viewDiscogsReleaseDetail(releaseId) },
            onDismiss = { viewModel.openDiscogsPicker(false) }
        )
    }

    if (state.isDiscogsDetailLoading) {
        Dialog(onDismissRequest = { viewModel.closeDiscogsReleaseDetail() }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = glassSurfaceColor(isDark = isDark, isAmoledMode = state.isAmoledMode, elevated = true),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = state.isAmoledMode)),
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
                        color = primaryHeaderColor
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
            isAmoledMode = state.isAmoledMode,
            onApplyRelease = { releaseId -> viewModel.applyDiscogsRelease(releaseId) },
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

@Composable
private fun CapsuleFeatureChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDark: Boolean,
    isAmoledMode: Boolean = false,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val defaultText = if (isDark) Color.White.copy(alpha = 0.90f) else Color(0xFF15171E)
    val mutedText = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF474D5C)
    val contentColor = tint ?: if (isActive) MaterialTheme.colorScheme.primary else mutedText

    Surface(
        shape = CircleShape,
        color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode, active = isActive),
        border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode)),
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
                color = if (isActive) defaultText else mutedText,
                maxLines = 1
            )
        }
    }
}
