package com.linernotes.app.presentation.booklet.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.BookletPageEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.presentation.common.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalBookletSheet(
    album: AlbumEntity?,
    tracks: List<TrackEntity>,
    pages: List<BookletPageEntity>,
    isAmoledMode: Boolean = false,
    onAddPages: (List<Uri>) -> Unit,
    onDeletePage: (Long) -> Unit,
    onOpenDiscogsPicker: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0: 画册阅览, 1: 演职员表 (Credits)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPages(uris)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // 顶栏：标题与关闭按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = strings.bookletPagesTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album?.title ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary,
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
                        tint = textPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Tab 切换：Liquid Glass 分段控制器
            AppleSegmentedControl(
                items = listOf(
                    0 to "${strings.bookletPagesTitle}${if (pages.isEmpty()) "" else " (${pages.size})"}",
                    1 to "Credits"
                ),
                selectedItem = selectedTab,
                onItemSelected = { selectedTab = it },
                isDark = isDark,
                height = 36.dp,
                fontSize = 12.5.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f)
                    )).togetherWith(fadeOut(tween(140)))
                },
                label = "digitalBookletTabContent",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    0 -> {
                        // 内页画册模式 (Page-curl Book Viewer)
                        BookletPagesViewer(
                            album = album,
                            pages = pages,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            onAddMore = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onDeletePage = onDeletePage
                        )
                    }
                    else -> {
                        // 演职员鸣谢滚动列表 (Credits Roll)
                        BookletCreditsRoll(
                            album = album,
                            tracks = tracks,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            onOpenDiscogsPicker = onOpenDiscogsPicker
                        )
                    }
                }
            }
        }
    }
}

/**
 * 官方内页画册分页检视器
 */
@Composable
private fun BookletPagesViewer(
    album: AlbumEntity?,
    pages: List<BookletPageEntity>,
    isDark: Boolean,
    isAmoledMode: Boolean,
    onAddMore: () -> Unit,
    onDeletePage: (Long) -> Unit
) {
    val strings = LocalStrings.current
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)
    val displayPages = remember(pages, album?.coverUrl) {
        if (pages.isEmpty() && !album?.coverUrl.isNullOrBlank()) {
            listOf(BookletPageEntity(id = -1, albumId = album?.id ?: "", pageNumber = 1, imagePath = album!!.coverUrl, pageType = "COVER_FRONT"))
        } else {
            pages
        }
    }

    if (displayPages.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Book,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = strings.bookletEmptyHint,
                    style = MaterialTheme.typography.titleMedium,
                    color = textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                BouncyButton(
                    onClick = onAddMore,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.bookletAddPageAction)
                }
            }
        }
    } else {
        val pagerState = rememberPagerState(pageCount = { displayPages.size })

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // 翻页核心视口
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                pageSpacing = 16.dp
            ) { pageIndex ->
                val page = displayPages[pageIndex]
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = glassSurfaceColor(isDark, isAmoledMode),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current)
                                .data(page.imagePath)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Booklet Page ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(8.dp)
                        )

                        // 页面类型标签 (e.g. 封底 / 封二 / 内页)
                        Surface(
                            shape = RoundedCornerShape(bottomEnd = 12.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = when (page.pageType) {
                                    "COVER_FRONT" -> "Cover"
                                    "COVER_BACK" -> "Back"
                                    "CREDITS" -> "Credits"
                                    else -> "P.${pageIndex + 1}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        // 删除自定义页面按钮 (仅限用户自己导入的非默认封面页)
                        if (page.id > 0) {
                            GlassIconButton(
                                onClick = { onDeletePage(page.id) },
                                isDark = true,
                                isAmoledMode = isAmoledMode,
                                size = 32.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // 底部翻页指示器与导入按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                // 页码胶囊
                Surface(
                    shape = CircleShape,
                    color = glassPillColor(isDark, isAmoledMode),
                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode))
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${displayPages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                // 导入更多内页按钮
                BouncyTonalButton(
                    onClick = onAddMore,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = glassPillColor(isDark, isAmoledMode),
                        contentColor = textPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.bookletAddPageAction, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * 演职人员表与实体唱片鸣谢 (Credits Roll)
 */
@Composable
private fun BookletCreditsRoll(
    album: AlbumEntity?,
    tracks: List<TrackEntity>,
    isDark: Boolean,
    isAmoledMode: Boolean,
    onOpenDiscogsPicker: (() -> Unit)? = null
) {
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 32.dp)
    ) {
        // 实体唱片规格与厂牌卡片
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = glassSurfaceColor(isDark, isAmoledMode),
            border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SPECIFICATIONS & CATALOG",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (onOpenDiscogsPicker != null) {
                        BouncyTonalButton(
                            onClick = onOpenDiscogsPicker,
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = glassPillColor(isDark, isAmoledMode),
                                contentColor = textPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.DiscFull, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.discogsPickerTitle, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CreditRow(label = strings.mediaTypeLabel, value = album?.mediaType ?: "Compact Disc (CD)")
                    CreditRow(label = "Audio", value = album?.audioQuality ?: "Red Book 16-bit / 44.1kHz")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CreditRow(label = "Label", value = album?.label?.takeIf { it.isNotBlank() } ?: "Original Release")
                    CreditRow(label = strings.releaseDateLabel, value = album?.releaseYear ?: "Unknown")
                }
                if (!album?.barcode.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CreditRow(label = strings.barcodeLabel, value = album.barcode!!)
                }
            }
        }

        // 实体唱片备注文案与鸣谢 (Thank You Notes)
        if (!album?.notes.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = glassSurfaceColor(isDark, isAmoledMode),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "LINER NOTES & ACKNOWLEDGEMENTS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = album.notes!!,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = textPrimary
                    )
                }
            }
        }

        // 完整音轨制作鸣谢清单 (Tracklist & Personnel)
        Text(
            text = "TRACK PERSONNEL & ROSTER",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        tracks.forEachIndexed { index, track ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = glassSurfaceColor(isDark, isAmoledMode, elevated = index % 2 == 0),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%02d", track.trackNumber.takeIf { it > 0 } ?: (index + 1)),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.width(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = textPrimary
                        )
                        if (!track.translatedTitle.isNullOrBlank()) {
                            Text(
                                text = track.translatedTitle!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary
                            )
                        }
                    }
                    if (track.durationMs != null && track.durationMs > 0L) {
                        val totalSec = track.durationMs / 1000
                        Text(
                            text = String.format(java.util.Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
