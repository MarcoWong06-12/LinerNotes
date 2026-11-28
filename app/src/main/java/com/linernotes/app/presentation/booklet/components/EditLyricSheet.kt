package com.linernotes.app.presentation.booklet.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linernotes.app.core.util.ChineseConverter
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.presentation.common.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditLyricSheet(
    track: TrackEntity,
    isAmoledMode: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (translatedTitle: String?, originalLyrics: String?, translatedLyrics: String?) -> Unit
) {
    val strings = com.linernotes.app.core.i18n.LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF1C1C1E).copy(alpha = 0.65f)
    val fieldContainer = glassSurfaceColor(isDark, isAmoledMode)
    val fieldBorderUnfocused = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)

    var zhTitle by remember { mutableStateOf(track.translatedTitle ?: "") }
    var origLyrics by remember { mutableStateOf(track.originalLyrics ?: "") }
    var transLyrics by remember { mutableStateOf(track.translatedLyrics ?: "") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = fieldContainer,
        unfocusedContainerColor = fieldContainer,
        focusedTextColor = textPrimary,
        unfocusedTextColor = textPrimary,
        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        unfocusedBorderColor = fieldBorderUnfocused,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = textSecondary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glassSheetContainerColor(isDark, isAmoledMode),
        contentColor = textPrimary,
        scrimColor = glassScrimColor(isDark),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { GlassSheetDragHandle(isDark) }
    ) {
        LockWindowRefreshRateEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.editSheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                GlassIconButton(
                    onClick = onDismiss,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 34.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.closeBtn,
                        tint = textPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = zhTitle,
                onValueChange = { zhTitle = it },
                label = { Text(strings.editTrackTranslatedTitleLabel) },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = origLyrics,
                onValueChange = { origLyrics = it },
                label = { Text(strings.editTrackOriginalLyricsLabel) },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().height(160.dp),
                maxLines = 10
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = glassPillColor(isDark, isAmoledMode),
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                    modifier = Modifier.bouncyClickable(pressedScale = 0.95f) {
                        zhTitle = ChineseConverter.toTraditional(zhTitle)
                        transLyrics = ChineseConverter.toTraditional(transLyrics)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            tint = textPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.convertToTraditional,
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Surface(
                    color = glassPillColor(isDark, isAmoledMode),
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                    modifier = Modifier.bouncyClickable(pressedScale = 0.95f) {
                        zhTitle = ChineseConverter.toSimplified(zhTitle)
                        transLyrics = ChineseConverter.toSimplified(transLyrics)
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Translate,
                            contentDescription = null,
                            tint = textPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.convertToSimplified,
                            color = textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = transLyrics,
                onValueChange = { transLyrics = it },
                label = { Text(strings.editTrackTranslatedLyricsLabel) },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().height(160.dp),
                maxLines = 10
            )
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BouncyTonalButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = glassPillColor(isDark, isAmoledMode),
                        contentColor = textPrimary
                    )
                ) {
                    Text(strings.cancel)
                }
                Spacer(modifier = Modifier.width(10.dp))
                BouncyButton(
                    onClick = {
                        onSave(zhTitle.ifBlank { null }, origLyrics, transLyrics)
                    },
                    shape = CircleShape
                ) {
                    Text(strings.saveChanges)
                }
            }
        }
    }
}
