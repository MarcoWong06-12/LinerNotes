package com.linernotes.app.presentation.booklet.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linernotes.app.core.bluetooth.CdConnectionState
import com.linernotes.app.core.floating.FloatingLyricsService
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.domain.model.LyricDisplayMode
import com.linernotes.app.presentation.common.AppleSegmentedControl
import com.linernotes.app.presentation.common.FuriganaMode
import com.linernotes.app.presentation.common.GlassIconButton
import com.linernotes.app.presentation.common.GlassSheetDragHandle
import com.linernotes.app.presentation.common.LockWindowRefreshRateEffect
import com.linernotes.app.presentation.common.bouncyClickable
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassPillColor
import com.linernotes.app.presentation.common.glassScrimColor
import com.linernotes.app.presentation.common.glassSheetContainerColor
import com.linernotes.app.presentation.common.glassSurfaceColor
import com.linernotes.app.presentation.common.rememberFloatingLyricsLauncher
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookletMoreSheet(
    displayMode: LyricDisplayMode,
    isTraditionalMode: Boolean,
    furiganaMode: FuriganaMode,
    showCalibrationBar: Boolean,
    isImmersiveMode: Boolean,
    isDiscViewExpanded: Boolean,
    isAmoledMode: Boolean,
    bookletPageCount: Int,
    selectedEditionCountry: String?,
    cdConnectionState: CdConnectionState,
    cdDeviceName: String?,
    cdTotalTracks: Int,
    isBatchTranslating: Boolean,
    onSelectDisplayMode: (LyricDisplayMode) -> Unit,
    onToggleTraditionalMode: () -> Unit,
    onCycleFuriganaMode: () -> Unit,
    onToggleCalibrationBar: () -> Unit,
    onToggleImmersiveMode: () -> Unit,
    onToggleDiscView: () -> Unit,
    onOpenBookletSheet: () -> Unit,
    onOpenDiscogsPicker: () -> Unit,
    onOpenCdSync: () -> Unit,
    onOpenCdTracklist: () -> Unit,
    onOpenManualSearch: () -> Unit,
    onFetchOfficialLyrics: () -> Unit,
    onTranslateCurrentTrack: () -> Unit,
    onStartBatchTranslate: () -> Unit,
    onReloadAnnotations: () -> Unit,
    onOpenEditSheet: () -> Unit,
    onExportLrc: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isFloatingActive by FloatingLyricsService.isRunningFlow.collectAsStateWithLifecycle()
    val launchFloatingLyrics = rememberFloatingLyricsLauncher()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryText = if (isDark) Color.White.copy(alpha = 0.94f) else Color(0xFF15171E)
    val secondaryText = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF525866)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassSheetContainerColor(isDark = isDark, isAmoledMode = isAmoledMode),
        contentColor = primaryText,
        scrimColor = glassScrimColor(isDark = isDark),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { GlassSheetDragHandle(isDark = isDark) }
    ) {
        LockWindowRefreshRateEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.bookletMoreTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = primaryText
                )
                GlassIconButton(
                    onClick = onDismiss,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 32.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.cancel,
                        tint = secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 1. Display & Lyrics
            BookletSheetSection(
                title = strings.sectionDisplayAndLyrics,
                isDark = isDark,
                isAmoledMode = isAmoledMode,
                secondaryText = secondaryText
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppleSegmentedControl(
                        items = listOf(
                            LyricDisplayMode.BILINGUAL to strings.modeBilingual,
                            LyricDisplayMode.ORIGINAL_ONLY to strings.modeOriginal,
                            LyricDisplayMode.TRANSLATED_ONLY to strings.modeTranslated
                        ),
                        selectedItem = displayMode,
                        onItemSelected = { mode ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDisplayMode(mode)
                        },
                        isDark = isDark,
                        height = 36.dp
                    )

                    val furiganaValueLabel = when (furiganaMode) {
                        FuriganaMode.OFF -> strings.furiganaOff
                        FuriganaMode.HIRAGANA -> strings.furiganaHiragana
                        FuriganaMode.ROMAJI -> strings.furiganaRomaji
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookletOptionPill(
                            icon = Icons.Default.Translate,
                            label = if (isTraditionalMode) strings.traditionalChineseLabel else strings.simplifiedChineseLabel,
                            isActive = isTraditionalMode,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTraditionalMode()
                            }
                        )
                        BookletOptionPill(
                            icon = Icons.Default.Spellcheck,
                            label = "${strings.furiganaLabel}: $furiganaValueLabel",
                            isActive = furiganaMode != FuriganaMode.OFF,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCycleFuriganaMode()
                            }
                        )
                        BookletOptionPill(
                            icon = Icons.Default.Tune,
                            label = strings.timingCalibrationAction,
                            isActive = showCalibrationBar,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCalibrationBar()
                                onDismiss()
                            }
                        )
                        BookletOptionPill(
                            icon = if (isImmersiveMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            label = if (isImmersiveMode) strings.exitImmersiveAction else strings.immersiveModeAction,
                            isActive = isImmersiveMode,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleImmersiveMode()
                                onDismiss()
                            }
                        )
                        BookletOptionPill(
                            icon = Icons.Default.PictureInPictureAlt,
                            label = if (isFloatingActive) strings.floatingLyricsOffAction else strings.floatingLyricsOnAction,
                            isActive = isFloatingActive,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (isFloatingActive) {
                                    FloatingLyricsService.stop(context)
                                } else {
                                    launchFloatingLyrics()
                                }
                                onDismiss()
                            }
                        )
                    }
                }
            }

            // 2. Physical CD Companion
            BookletSheetSection(
                title = strings.sectionCdCompanion,
                isDark = isDark,
                isAmoledMode = isAmoledMode,
                secondaryText = secondaryText
            ) {
                val cdStatusText = when (cdConnectionState) {
                    CdConnectionState.CONNECTED -> cdDeviceName?.takeIf { it.isNotBlank() } ?: strings.cdSyncConnectedLabel
                    CdConnectionState.CONNECTING -> strings.cdSyncConnecting
                    CdConnectionState.FAILED -> strings.cdSyncFailedLabel
                    CdConnectionState.DISCONNECTED -> strings.cdSyncDisconnectedLabel
                }
                val cdTrackBadge = if (cdTotalTracks > 0) {
                    String.format(Locale.getDefault(), strings.cdTrackCountLabel, cdTotalTracks)
                } else null

                Column {
                    BookletSheetActionRow(
                        icon = Icons.Default.Album,
                        title = strings.rotatingCdDiscAction,
                        iconTint = if (isDiscViewExpanded) MaterialTheme.colorScheme.primary else secondaryText,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        trailingBadge = null,
                        isBadgeHighlighted = isDiscViewExpanded,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDiscView()
                            onDismiss()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.Book,
                        title = strings.physicalBookletAction,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        trailingBadge = if (bookletPageCount > 0) "${bookletPageCount}P" else null,
                        isBadgeHighlighted = bookletPageCount > 0,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenBookletSheet()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.LibraryMusic,
                        title = strings.discogsEditionsAction,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        trailingBadge = selectedEditionCountry?.takeIf { it.isNotBlank() },
                        isBadgeHighlighted = !selectedEditionCountry.isNullOrBlank(),
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenDiscogsPicker()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = if (cdConnectionState == CdConnectionState.CONNECTED) {
                            Icons.Default.BluetoothConnected
                        } else {
                            Icons.Default.Bluetooth
                        },
                        title = strings.cdSyncTitle,
                        iconTint = if (cdConnectionState == CdConnectionState.CONNECTED) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            secondaryText
                        },
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        trailingBadge = cdStatusText,
                        isBadgeHighlighted = cdConnectionState == CdConnectionState.CONNECTED,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenCdSync()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.QueueMusic,
                        title = strings.cdTracklistTitle,
                        iconTint = secondaryText,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        trailingBadge = cdTrackBadge,
                        isBadgeHighlighted = cdTotalTracks > 0,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenCdTracklist()
                        }
                    )
                }
            }

            // 3. Tools & Data
            BookletSheetSection(
                title = strings.sectionToolsAndData,
                isDark = isDark,
                isAmoledMode = isAmoledMode,
                secondaryText = secondaryText
            ) {
                Column {
                    BookletSheetActionRow(
                        icon = Icons.Default.Search,
                        title = strings.manualSearchLyricsBtn,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenManualSearch()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.CloudDownload,
                        title = strings.fetchOfficialLyrics,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onFetchOfficialLyrics()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.Translate,
                        title = strings.translateCurrentTrack,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onTranslateCurrentTrack()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.AutoAwesome,
                        title = strings.batchTranslateAlbum,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isLoading = isBatchTranslating,
                        enabled = !isBatchTranslating,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onStartBatchTranslate()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.MenuBook,
                        title = strings.reloadAnnotationsAction,
                        iconTint = MaterialTheme.colorScheme.primary,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onReloadAnnotations()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.EditNote,
                        title = strings.editLyricsAction,
                        iconTint = secondaryText,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenEditSheet()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.Share,
                        title = strings.exportLrcAction,
                        iconTint = secondaryText,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onExportLrc()
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    BookletSheetActionRow(
                        icon = Icons.Default.Settings,
                        title = strings.settingsTitle,
                        iconTint = secondaryText,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun BookletSheetSection(
    title: String,
    isDark: Boolean,
    isAmoledMode: Boolean,
    secondaryText: Color,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            ),
            color = secondaryText,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode),
            border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode)),
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

@Composable
private fun BookletOptionPill(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    isDark: Boolean,
    isAmoledMode: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit
) {
    val activePrimary = MaterialTheme.colorScheme.primary
    val tint = if (isActive) activePrimary else secondaryText
    val textColor = if (isActive) primaryText else secondaryText

    Surface(
        shape = CircleShape,
        color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode, active = isActive),
        border = BorderStroke(
            width = 0.5.dp,
            brush = glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode)
        ),
        modifier = Modifier
            .height(34.dp)
            .bouncyClickable(pressedScale = 0.94f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BookletSheetActionRow(
    icon: ImageVector,
    title: String,
    iconTint: Color,
    primaryText: Color,
    secondaryText: Color,
    trailingBadge: String? = null,
    isBadgeHighlighted: Boolean = false,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    isDark: Boolean,
    isAmoledMode: Boolean,
    onClick: () -> Unit
) {
    val rowModifier = if (enabled) {
        Modifier
            .fillMaxWidth()
            .bouncyClickable(pressedScale = 0.985f, onClick = onClick)
    } else {
        Modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier.padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) iconTint else secondaryText.copy(alpha = 0.5f),
                modifier = Modifier.size(19.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (enabled) primaryText else secondaryText.copy(alpha = 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode, active = isBadgeHighlighted),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode))
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (isBadgeHighlighted) MaterialTheme.colorScheme.primary else secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = secondaryText.copy(alpha = 0.45f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
