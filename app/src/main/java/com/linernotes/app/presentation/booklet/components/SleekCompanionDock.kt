package com.linernotes.app.presentation.booklet.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linernotes.app.core.bluetooth.CdConnectionState
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.core.playback.PlaybackClockState
import com.linernotes.app.presentation.common.BouncyTonalButton
import com.linernotes.app.presentation.common.GlassIconButton
import com.linernotes.app.presentation.common.bouncyClickable
import com.linernotes.app.presentation.common.bouncyIconClickable
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassPillColor
import com.linernotes.app.presentation.common.glassSurfaceColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun SleekCompanionDock(
    trackNumber: Int,
    totalTracks: Int,
    trackTitle: String,
    translatedTitle: String?,
    durationMs: Long,
    playbackClockFlow: StateFlow<PlaybackClockState>,
    trackEpoch: Long,
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    showCalibration: Boolean,
    currentOffsetMs: Long = 0L,
    cdConnectionState: CdConnectionState = CdConnectionState.DISCONNECTED,
    cdDeviceName: String? = null,
    isDark: Boolean,
    isAmoledMode: Boolean = false,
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
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val primaryTextColor = if (isDark) Color.White.copy(alpha = 0.94f) else Color(0xFF15171E)
    val secondaryTextColor = if (isDark) Color.White.copy(alpha = 0.64f) else Color(0xFF525866)
    val glassBorder = glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode)
    val dockSurface = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode, elevated = true)

    val prevNudgeX = remember { Animatable(0f) }
    val nextNudgeX = remember { Animatable(0f) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // 1. 轻盈可点击 CD 同步状态胶囊
        Surface(
            shape = CircleShape,
            color = glassPillColor(
                isDark = isDark,
                isAmoledMode = isAmoledMode,
                active = cdConnectionState == CdConnectionState.CONNECTED
            ),
            border = BorderStroke(0.5.dp, glassBorder),
            shadowElevation = if (isDark) 8.dp else 4.dp,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .bouncyClickable(pressedScale = 0.94f) { onOpenCdSheet() }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                if (cdConnectionState == CdConnectionState.CONNECTING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.8.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(
                                when (cdConnectionState) {
                                    CdConnectionState.CONNECTED -> Color(0xFF34C759)
                                    CdConnectionState.FAILED -> MaterialTheme.colorScheme.error
                                    else -> secondaryTextColor.copy(alpha = 0.65f)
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
                    fontWeight = if (cdConnectionState == CdConnectionState.CONNECTED) FontWeight.SemiBold else FontWeight.Medium,
                    color = when (cdConnectionState) {
                        CdConnectionState.CONNECTED -> if (isDark) Color(0xFF8BE29E) else Color(0xFF157A34)
                        CdConnectionState.FAILED -> MaterialTheme.colorScheme.error
                        else -> secondaryTextColor
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2. 悬浮液态玻璃时间轴校准条
        AnimatedVisibility(
            visible = showCalibration,
            enter = fadeIn(tween(180)) +
                slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                ) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                ),
            exit = fadeOut(tween(150)) +
                slideOutVertically(targetOffsetY = { it / 3 }) +
                scaleOut(targetScale = 0.94f)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = dockSurface,
                border = BorderStroke(0.5.dp, glassBorder),
                shadowElevation = if (isDark) 12.dp else 6.dp,
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "时间轴微调: ${if (currentOffsetMs >= 0) "+$currentOffsetMs" else "$currentOffsetMs"} ms",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (currentOffsetMs != 0L) {
                            Text(
                                text = "· 重置 (0ms)",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor,
                                modifier = Modifier.bouncyClickable { onResetOffset() }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val chipColors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                            contentColor = primaryTextColor
                        )
                        listOf(-500L, -100L, 100L, 500L).forEach { delta ->
                            val label = if (delta > 0) "+${delta}ms" else "${delta}ms"
                            BouncyTonalButton(
                                onClick = { onAdjustOffset(delta) },
                                shape = CircleShape,
                                colors = chipColors,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }

        // 3. 主液态玻璃播放坞 (Draw-phase 16Hz Scrubber + Momentum Transport Controls)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = dockSurface,
            border = BorderStroke(0.5.dp, glassBorder),
            shadowElevation = if (isDark) 14.dp else 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                CompanionProgressSlot(
                    playbackClockFlow = playbackClockFlow,
                    fallbackTrackEpoch = trackEpoch,
                    fallbackDurationMs = durationMs,
                    fallbackIsPlaying = isPlaying,
                    isDark = isDark,
                    onPlayerTextSec = secondaryTextColor,
                    onSeek = onSeek
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // 左侧曲目信息（点击呼出 CD 曲目列表）
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .bouncyClickable(pressedScale = 0.97f) { onOpenCdTracklist() }
                            .padding(end = 8.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            if (cdConnectionState == CdConnectionState.CONNECTED) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    modifier = Modifier.padding(end = 5.dp)
                                ) {
                                    Text(
                                        text = "CD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (trackTitle.isNotBlank()) {
                                    if (totalTracks > 0) "$trackNumber. $trackTitle" else trackTitle
                                } else {
                                    "Track $trackNumber"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = primaryTextColor
                            )
                        }
                        if (!translatedTitle.isNullOrBlank()) {
                            Text(
                                text = translatedTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = secondaryTextColor
                            )
                        }
                    }

                    // 右侧弹性传输控制组
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // 上一曲（向左方向动量回弹）
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .graphicsLayer {
                                    translationX = prevNudgeX.value
                                    alpha = if (hasPrevious) 1f else 0.34f
                                }
                                .clip(CircleShape)
                                .background(glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode))
                                .border(0.5.dp, glassBorder, CircleShape)
                                .bouncyIconClickable(enabled = hasPrevious, pressedScale = 0.84f) {
                                    try {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } catch (_: Exception) {}
                                    scope.launch {
                                        prevNudgeX.snapTo(-14f)
                                        prevNudgeX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f)
                                        )
                                    }
                                    onPrevious()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = strings.prevTrack,
                                tint = primaryTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // 核心播放/暂停按钮（Hero Morph）
                        val playInteractionSource = remember { MutableInteractionSource() }
                        val isPlayPressed by playInteractionSource.collectIsPressedAsState()
                        val heroScale by animateFloatAsState(
                            targetValue = if (isPlayPressed) 0.88f else if (isPlaying) 1.04f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "dockHeroPlayScale"
                        )
                        val iconRotation by animateFloatAsState(
                            targetValue = if (isPlaying) 0f else -8f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "dockHeroIconRotation"
                        )

                        Surface(
                            onClick = {
                                try {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } catch (_: Exception) {}
                                onTogglePlay()
                            },
                            interactionSource = playInteractionSource,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = if (isDark) 8.dp else 5.dp,
                            modifier = Modifier
                                .padding(horizontal = 1.dp)
                                .size(44.dp)
                                .graphicsLayer {
                                    scaleX = heroScale
                                    scaleY = heroScale
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = isPlaying,
                                    transitionSpec = {
                                        (fadeIn(tween(150)) +
                                            scaleIn(
                                                initialScale = 0.68f,
                                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                                            )) togetherWith
                                            (fadeOut(tween(110)) + scaleOut(targetScale = 0.68f))
                                    },
                                    label = "dockPlayPauseMorph"
                                ) { playing ->
                                    Icon(
                                        imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playing) strings.cdCompanionPause else strings.cdCompanionPlay,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .size(23.dp)
                                            .graphicsLayer { rotationZ = iconRotation }
                                    )
                                }
                            }
                        }

                        // 下一曲（向右方向动量回弹）
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .graphicsLayer {
                                    translationX = nextNudgeX.value
                                    alpha = if (hasNext) 1f else 0.34f
                                }
                                .clip(CircleShape)
                                .background(glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode))
                                .border(0.5.dp, glassBorder, CircleShape)
                                .bouncyIconClickable(enabled = hasNext, pressedScale = 0.84f) {
                                    try {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } catch (_: Exception) {}
                                    scope.launch {
                                        nextNudgeX.snapTo(14f)
                                        nextNudgeX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f)
                                        )
                                    }
                                    onNext()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = strings.nextTrack,
                                tint = primaryTextColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // 曲目列表按钮
                        GlassIconButton(
                            onClick = onOpenCdTracklist,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            size = 34.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.QueueMusic,
                                contentDescription = strings.cdTracklistTitle,
                                tint = primaryTextColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        // 时间轴微调按钮
                        GlassIconButton(
                            onClick = onToggleCalibration,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            isActive = showCalibration,
                            activeContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                            size = 34.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Tune",
                                tint = if (showCalibration) MaterialTheme.colorScheme.primary else primaryTextColor,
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
    fallbackTrackEpoch: Long,
    fallbackDurationMs: Long,
    fallbackIsPlaying: Boolean,
    isDark: Boolean,
    onPlayerTextSec: Color,
    onSeek: (Long) -> Unit
) {
    val clock by playbackClockFlow.collectAsStateWithLifecycle()
    val effectiveEpoch = if (clock.trackEpoch > 0L) clock.trackEpoch else fallbackTrackEpoch
    val effectiveDurationMs = clock.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
    val effectivePlaying = clock.isPlaying || fallbackIsPlaying
    val resolvedClock = remember(
        effectiveEpoch,
        clock.currentPositionMs,
        effectivePlaying,
        clock.playbackSpeed,
        clock.lastUpdateTimeMs,
        effectiveDurationMs
    ) {
        PlaybackClockState(
            trackEpoch = effectiveEpoch,
            currentPositionMs = clock.currentPositionMs,
            isPlaying = effectivePlaying,
            playbackSpeed = clock.playbackSpeed,
            lastUpdateTimeMs = clock.lastUpdateTimeMs,
            durationMs = effectiveDurationMs
        )
    }

    CompanionProgressSection(
        clockState = resolvedClock,
        isDark = isDark,
        onPlayerTextSec = onPlayerTextSec,
        onSeekTo = onSeek
    )
}

@Composable
private fun CompanionProgressSection(
    clockState: PlaybackClockState,
    isDark: Boolean,
    onPlayerTextSec: Color,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasValidDuration = clockState.durationMs > 0L
    val duration = if (hasValidDuration) clockState.durationMs else 1L
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    // 乐观进度锁定：松手 Seek 后短暂锁定目标位置 850ms，避免滑块回弹闪跳
    var seekLockTargetMs by remember(clockState.trackEpoch) { mutableStateOf<Long?>(null) }
    var seekLockDeadlineMs by remember(clockState.trackEpoch) { mutableLongStateOf(0L) }

    fun resolveCurrentPositionMs(): Long {
        if (isScrubbing && hasValidDuration) {
            return (scrubFraction * duration).toLong().coerceIn(0L, duration)
        }
        val lockTarget = seekLockTargetMs
        val systemEst = clockState.getEstimatedPositionMs()
        if (lockTarget != null) {
            val withinTolerance = kotlin.math.abs(systemEst - lockTarget) <= 1800L
            if (!withinTolerance && SystemClock.elapsedRealtime() < seekLockDeadlineMs) {
                return lockTarget.coerceIn(0L, duration)
            }
        }
        return systemEst
    }

    var displayedSecondMs by remember(clockState.trackEpoch) {
        mutableLongStateOf((resolveCurrentPositionMs() / 1000L) * 1000L)
    }

    // ~1Hz 整秒边界刷新时间戳文本，暂停态零唤醒
    LaunchedEffect(clockState, hasValidDuration, isScrubbing, seekLockTargetMs) {
        val currentMs = resolveCurrentPositionMs()
        displayedSecondMs = (currentMs / 1000L) * 1000L
        if (!clockState.isPlaying || !hasValidDuration || isScrubbing) {
            if (seekLockTargetMs != null && kotlin.math.abs(clockState.getEstimatedPositionMs() - seekLockTargetMs!!) <= 1800L) {
                seekLockTargetMs = null
            }
            return@LaunchedEffect
        }
        while (isActive) {
            val est = resolveCurrentPositionMs()
            if (seekLockTargetMs != null &&
                (SystemClock.elapsedRealtime() >= seekLockDeadlineMs || kotlin.math.abs(clockState.getEstimatedPositionMs() - seekLockTargetMs!!) <= 1800L)
            ) {
                seekLockTargetMs = null
            }
            displayedSecondMs = (est / 1000L) * 1000L
            val delayToNextSec = 1000L - (est % 1000L)
            delay(delayToNextSec.coerceIn(100L, 1000L))
        }
    }

    val textPositionMs = if (isScrubbing && hasValidDuration) {
        (scrubFraction * duration).toLong().coerceIn(0L, duration)
    } else {
        displayedSecondMs
    }
    val remainingMs = if (hasValidDuration) {
        (duration - textPositionMs).coerceAtLeast(0L)
    } else {
        0L
    }

    val timeScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 450f),
        label = "companionScrubTimeScale"
    )
    val activeTimeColor = if (isScrubbing) {
        if (isDark) Color.White else Color.Black
    } else {
        onPlayerTextSec
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatProgressMs(textPositionMs),
            color = activeTimeColor,
            fontSize = 11.sp,
            fontWeight = if (isScrubbing) FontWeight.Bold else FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .widthIn(min = 38.dp)
                .graphicsLayer {
                    scaleX = timeScale
                    scaleY = timeScale
                },
            textAlign = TextAlign.Start
        )

        SleekTrackScrubber(
            hasValidDuration = hasValidDuration,
            durationMs = duration,
            isPlaying = clockState.isPlaying,
            progressProvider = {
                if (hasValidDuration) (resolveCurrentPositionMs().toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
            },
            isDark = isDark,
            onScrubStateChange = { dragging, frac ->
                isScrubbing = dragging
                scrubFraction = frac
            },
            onSeekToFraction = { frac ->
                if (hasValidDuration) {
                    val targetMs = (frac * duration).toLong().coerceIn(0L, duration)
                    seekLockTargetMs = targetMs
                    seekLockDeadlineMs = SystemClock.elapsedRealtime() + 850L
                    displayedSecondMs = (targetMs / 1000L) * 1000L
                    onSeekTo(targetMs)
                }
            },
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
        )

        Text(
            text = if (hasValidDuration) "-${formatProgressMs(remainingMs)}" else "--:--",
            color = if (isScrubbing) activeTimeColor else onPlayerTextSec.copy(alpha = 0.75f),
            fontSize = 11.sp,
            fontWeight = if (isScrubbing) FontWeight.Bold else FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .widthIn(min = 44.dp)
                .graphicsLayer {
                    scaleX = timeScale
                    scaleY = timeScale
                },
            textAlign = TextAlign.End
        )
    }
}

private fun formatProgressMs(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

/**
 * 极简平滑声学进度轨 (48dp 无障碍热区 + 3dp->6dp 触感绽放 + 指尖悬浮时间预演气泡 + Draw 阶段 ~16Hz 零重组推演)
 */
@Composable
fun SleekTrackScrubber(
    hasValidDuration: Boolean,
    durationMs: Long,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    isDark: Boolean,
    onScrubStateChange: (Boolean, Float) -> Unit = { _, _ -> },
    onSeekToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val frameClock = remember { mutableLongStateOf(0L) }
    LaunchedEffect(isPlaying, hasValidDuration, isDragging) {
        if (isPlaying && hasValidDuration && !isDragging) {
            while (isActive) {
                frameClock.longValue = SystemClock.elapsedRealtime()
                delay(64L)
            }
        }
    }

    fun resolveFraction(): Float {
        return if (isDragging) dragFraction.coerceIn(0f, 1f) else progressProvider().coerceIn(0f, 1f)
    }

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f),
        label = "companionScrubberTrackHeight"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 14.dp else 7.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "companionScrubberThumbSize"
    )
    val haloScale by animateFloatAsState(
        targetValue = if (isDragging) 1.0f else 0.0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "companionScrubberHaloScale"
    )

    val trackBaseColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.14f)
    val trackActiveColor = if (isDark) Color.White else Color(0xFF19191C)
    val thumbColor = if (isDark) Color.White else Color(0xFF19191C)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(hasValidDuration) {
                if (!hasValidDuration) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    var frac = (down.position.x / width).coerceIn(0f, 1f)
                    isDragging = true
                    dragFraction = frac
                    onScrubStateChange(true, frac)
                    try {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } catch (_: Exception) {}

                    var committed = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            committed = change.changedToUpIgnoreConsumed()
                            change.consume()
                            break
                        }
                        if (change.positionChanged()) {
                            change.consume()
                            frac = (change.position.x / width).coerceIn(0f, 1f)
                            dragFraction = frac
                            onScrubStateChange(true, frac)
                        }
                    }

                    isDragging = false
                    onScrubStateChange(false, frac)
                    if (committed) {
                        try {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } catch (_: Exception) {}
                        onSeekToFraction(frac)
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val density = LocalDensity.current

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
        ) {
            frameClock.longValue
            val frac = resolveFraction()
            val h = size.height
            val radius = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(
                color = trackBaseColor,
                size = size,
                cornerRadius = radius
            )
            val activeWidth = size.width * frac
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = trackActiveColor,
                    size = Size(activeWidth, h),
                    cornerRadius = radius
                )
            }
        }

        if (haloScale > 0.02f && hasValidDuration) {
            var bubbleWidthPx by remember { mutableIntStateOf(0) }
            val previewMs = (dragFraction * durationMs).toLong().coerceIn(0L, durationMs)
            val liftPx = with(density) { 36.dp.toPx() }
            Surface(
                color = if (isDark) Color(0xF01C1E28) else Color(0xF519191C),
                shape = RoundedCornerShape(10.dp),
                shadowElevation = 6.dp,
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = if (isDark) 0.22f else 0.14f)),
                modifier = Modifier
                    .onSizeChanged { bubbleWidthPx = it.width }
                    .graphicsLayer {
                        val halfW = (bubbleWidthPx / 2f).coerceAtLeast(with(density) { 24.dp.toPx() })
                        val centerX = widthPx * dragFraction.coerceIn(0f, 1f)
                        translationX = (centerX - halfW).coerceIn(0f, (widthPx - bubbleWidthPx).coerceAtLeast(0f))
                        translationY = -liftPx
                        val s = 0.86f + 0.14f * haloScale
                        scaleX = s
                        scaleY = s
                        alpha = haloScale
                    }
            ) {
                Text(
                    text = formatProgressMs(previewMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                )
            }
        }

        if (haloScale > 0.01f) {
            val haloSize = 24.dp
            val haloRadiusPx = with(density) { (haloSize / 2).toPx() }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        frameClock.longValue
                        val frac = resolveFraction()
                        val haloOffsetPx = ((widthPx * frac) - haloRadiusPx)
                            .coerceIn(-haloRadiusPx, (widthPx - haloRadiusPx).coerceAtLeast(0f))
                        translationX = haloOffsetPx
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloScale * 0.28f
                    }
                    .size(haloSize)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }

        val thumbRadiusPx = with(density) { (thumbSize / 2).toPx() }
        Box(
            modifier = Modifier
                .graphicsLayer {
                    frameClock.longValue
                    val frac = resolveFraction()
                    val thumbOffsetPx = ((widthPx * frac) - thumbRadiusPx)
                        .coerceIn(0f, (widthPx - thumbRadiusPx * 2).coerceAtLeast(0f))
                    translationX = thumbOffsetPx
                }
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor)
                .border(
                    BorderStroke(
                        0.5.dp,
                        if (isDark) Color.White.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.20f)
                    ),
                    CircleShape
                )
        )
    }
}
