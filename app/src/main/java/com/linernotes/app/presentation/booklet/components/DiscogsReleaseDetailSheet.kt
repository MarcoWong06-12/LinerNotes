package com.linernotes.app.presentation.booklet.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.data.remote.DiscogsReleaseDetail
import com.linernotes.app.presentation.common.*
import com.linernotes.app.presentation.theme.EditorialAccentDark
import com.linernotes.app.presentation.theme.EditorialAccentLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscogsReleaseDetailSheet(
    detail: DiscogsReleaseDetail,
    currentAlbumCover: String? = null,
    discogsToken: String = "",
    isAmoledMode: Boolean = false,
    onApplyRelease: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)

    val allImages = remember(detail, currentAlbumCover) {
        val list = mutableListOf<String>()
        val primary = detail.coverUrl?.takeIf { it.isNotBlank() } ?: currentAlbumCover?.takeIf { it.isNotBlank() }
        if (primary != null) list.add(primary)
        detail.bookletImageUrls.forEach { url ->
            if (url.isNotBlank() && !list.contains(url)) {
                list.add(url)
            }
        }
        list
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
            // 顶栏：返回/关闭与标题
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = glassPillColor(isDark, isAmoledMode, active = true),
                        border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.DiscFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.discogsPickerTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Release #${detail.id}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = textSecondary
                        )
                    }
                }

                GlassIconButton(
                    onClick = onDismiss,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 34.dp
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = strings.closeBtn,
                        tint = textPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 核心专辑卡片：封面 + 格式徽章 + 核心发行信息
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = glassSurfaceColor(isDark, isAmoledMode),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // 封面图 (可点击查看大图)
                    val cover = detail.coverUrl?.takeIf { it.isNotBlank() } ?: currentAlbumCover
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .bouncyClickable {
                                if (!cover.isNullOrBlank()) previewImageUrl = cover
                            }
                    ) {
                        if (!cover.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(cover)
                                    .addHeader("User-Agent", "LinerNotes/1.0 (Android; +https://github.com/MarcoWong06-12/LinerNotes)")
                                    .apply {
                                        if (discogsToken.isNotBlank()) addHeader("Authorization", "Discogs token=${discogsToken.trim()}")
                                    }
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            // 放大提示图标
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(20.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        } else {
                            Icon(
                                Icons.Default.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(40.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    // 专辑名称、格式徽章、国别与年份
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    detail.mediaType in listOf("SHM-CD", "SACD", "XRCD", "BSCD2") -> MaterialTheme.colorScheme.primaryContainer
                                    detail.mediaType.contains("Digipak", ignoreCase = true) || detail.mediaType.contains("Mini-LP", ignoreCase = true) -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = detail.mediaType,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                    color = when {
                                        detail.mediaType in listOf("SHM-CD", "SACD", "XRCD", "BSCD2") -> MaterialTheme.colorScheme.primary
                                        detail.mediaType.contains("Digipak", ignoreCase = true) || detail.mediaType.contains("Mini-LP", ignoreCase = true) -> MaterialTheme.colorScheme.secondary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }

                            val countryText = when (detail.country?.lowercase()) {
                                "japan" -> "🇯🇵 JP"
                                "us", "united states" -> "🇺🇸 US"
                                "europe" -> "🇪🇺 EU"
                                "uk", "united kingdom" -> "🇬🇧 UK"
                                "germany" -> "🇩🇪 DE"
                                else -> detail.country?.takeIf { it.isNotBlank() } ?: strings.discogsCountryUnknown
                            }
                            if (countryText.isNotBlank()) {
                                Text(
                                    text = countryText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!detail.year.isNullOrBlank()) {
                                Text(
                                    text = "· ${detail.year}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = detail.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = detail.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // 厂牌与编号
                        if (!detail.label.isNullOrBlank()) {
                            Text(
                                text = detail.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 社区评分 / 收藏统计
                        if (detail.rating != null || detail.haveCount != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (detail.rating != null) {
                                    Text(
                                        text = "★ ${String.format(java.util.Locale.US, "%.1f", detail.rating)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) EditorialAccentDark else EditorialAccentLight
                                    )
                                }
                                if (detail.haveCount != null) {
                                    Text(
                                        text = "★ ${detail.haveCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab 标签切换栏 (Liquid Glass 胶囊滑条)
            val tabs = listOf(
                String.format(java.util.Locale.getDefault(), strings.cdTrackCountLabel, detail.tracklist.size),
                "Credits (${detail.credits.size})",
                "Notes",
                "${strings.bookletPagesTitle} (${allImages.size})"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = selectedTab == index
                    Surface(
                        color = glassPillColor(isDark, isAmoledMode, active = isSelected),
                        shape = CircleShape,
                        border = if (isSelected) {
                            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        } else {
                            BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode))
                        },
                        modifier = Modifier.bouncyClickable(pressedScale = 0.94f) { selectedTab = index }
                    ) {
                        Text(
                            text = title,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) textPrimary else textSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab 内容区
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f)
                    )).togetherWith(fadeOut(tween(140)))
                },
                label = "discogsDetailTabContent",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { tab ->
                when (tab) {
                    0 -> TracklistTab(detail = detail, isDark = isDark, isAmoledMode = isAmoledMode)
                    1 -> CreditsTab(credits = detail.credits, isDark = isDark, isAmoledMode = isAmoledMode)
                    2 -> NotesAndCompaniesTab(detail = detail, isDark = isDark, isAmoledMode = isAmoledMode)
                    else -> ScansGalleryTab(
                        images = allImages,
                        discogsToken = discogsToken,
                        isDark = isDark,
                        isAmoledMode = isAmoledMode,
                        onImageClick = { previewImageUrl = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 底部操作栏：选用此版本按钮
            BouncyButton(
                onClick = { onApplyRelease(detail.id) },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(bottom = 6.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.applyBtn,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // 全屏高清大图查看对话框
    if (previewImageUrl != null) {
        Dialog(onDismissRequest = { previewImageUrl = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glassSheetContainerColor(isDark = true, isAmoledMode = isAmoledMode),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark = true, isAmoledMode = isAmoledMode)),
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .wrapContentHeight()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewImageUrl)
                                .addHeader("User-Agent", "LinerNotes/1.0 (Android; +https://github.com/MarcoWong06-12/LinerNotes)")
                                .apply {
                                    if (discogsToken.isNotBlank()) addHeader("Authorization", "Discogs token=${discogsToken.trim()}")
                                }
                                .crossfade(true)
                                .build(),
                            contentDescription = "Full Image Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    BouncyTonalButton(
                        onClick = { previewImageUrl = null },
                        shape = CircleShape,
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(strings.closeBtn, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/**
 * Tab 0: 曲目与时长列表
 */
@Composable
private fun TracklistTab(
    detail: DiscogsReleaseDetail,
    isDark: Boolean,
    isAmoledMode: Boolean
) {
    val strings = LocalStrings.current
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)
    if (detail.tracklist.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(strings.discogsEmptyHint, color = textSecondary, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 6.dp)
    ) {
        itemsIndexed(detail.tracklist) { index, track ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = glassSurfaceColor(isDark, isAmoledMode, elevated = index % 2 == 0),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = track.position.ifBlank { String.format(java.util.Locale.US, "%02d", index + 1) },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.width(36.dp)
                    )

                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!track.duration.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = track.duration,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = textSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tab 1: 演职人员制作名单 (Credits)
 */
@Composable
private fun CreditsTab(
    credits: List<com.linernotes.app.data.remote.DiscogsCreditItem>,
    isDark: Boolean,
    isAmoledMode: Boolean
) {
    val strings = LocalStrings.current
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)
    if (credits.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(strings.discogsEmptyHint, color = textSecondary, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 6.dp)
    ) {
        itemsIndexed(credits) { index, item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = glassSurfaceColor(isDark, isAmoledMode, elevated = index % 2 == 0),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.role,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        modifier = Modifier.weight(0.45f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = textPrimary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.55f)
                    )
                }
            }
        }
    }
}

/**
 * Tab 2: 版本附注与录音制造单位
 */
@Composable
private fun NotesAndCompaniesTab(
    detail: DiscogsReleaseDetail,
    isDark: Boolean,
    isAmoledMode: Boolean
) {
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(vertical = 6.dp)
    ) {
        // 规格与条码明细
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = glassSurfaceColor(isDark, isAmoledMode),
            border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "SPECIFICATIONS & IDENTIFIERS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (!detail.barcode.isNullOrBlank()) {
                    SpecItem(label = strings.barcodeLabel, value = detail.barcode)
                }
                if (!detail.catalogNumber.isNullOrBlank()) {
                    SpecItem(label = "CatNo", value = detail.catalogNumber)
                }
                if (detail.formats.isNotEmpty()) {
                    SpecItem(label = "Format", value = detail.formats.joinToString(" · "))
                }
                if (detail.genres.isNotEmpty() || detail.styles.isNotEmpty()) {
                    val genreStyle = (detail.genres + detail.styles).distinct().joinToString(" · ")
                    SpecItem(label = "Genre", value = genreStyle)
                }
            }
        }

        // 制造与录音室 (Companies / Studios)
        if (detail.companies.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = glassSurfaceColor(isDark, isAmoledMode),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "MANUFACTURING & STUDIOS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    detail.companies.forEach { comp ->
                        Text(
                            text = "• $comp",
                            style = MaterialTheme.typography.bodySmall,
                            color = textPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 官方文案附注
        if (!detail.notes.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = glassSurfaceColor(isDark, isAmoledMode),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "RELEASE NOTES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = detail.notes,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

/**
 * Tab 3: 内页、封底与盘面切片画廊
 */
@Composable
private fun ScansGalleryTab(
    images: List<String>,
    discogsToken: String,
    isDark: Boolean,
    isAmoledMode: Boolean,
    onImageClick: (String) -> Unit
) {
    val strings = LocalStrings.current
    if (images.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(strings.bookletEmptyHint, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        return
    }

    val context = LocalContext.current

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(images) { index, imgUrl ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = glassSurfaceColor(isDark, isAmoledMode),
                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .bouncyClickable { onImageClick(imgUrl) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imgUrl)
                            .addHeader("User-Agent", "LinerNotes/1.0 (Android; +https://github.com/MarcoWong06-12/LinerNotes)")
                            .apply {
                                if (discogsToken.isNotBlank()) addHeader("Authorization", "Discogs token=${discogsToken.trim()}")
                            }
                            .crossfade(true)
                            .build(),
                        contentDescription = "Scan $index",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 8.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = if (index == 0) "Cover" else "P.${index + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
