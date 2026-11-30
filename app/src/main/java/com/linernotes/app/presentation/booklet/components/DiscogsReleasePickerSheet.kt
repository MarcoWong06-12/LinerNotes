package com.linernotes.app.presentation.booklet.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DiscFull
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.data.remote.DiscogsReleaseSummary
import com.linernotes.app.presentation.common.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscogsReleasePickerSheet(
    initialQuery: String,
    results: List<DiscogsReleaseSummary>,
    isLoading: Boolean,
    currentAlbumCover: String? = null,
    discogsToken: String = "",
    isAmoledMode: Boolean = false,
    onSearch: (String) -> Unit,
    onSelectRelease: (Long) -> Unit,
    onViewDetail: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var selectedFilterKey by remember { mutableStateOf("ALL") }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    val textSecondary = if (isDark) Color.White.copy(alpha = 0.62f) else Color(0xFF1C1C1E).copy(alpha = 0.62f)

    val filters = listOf(
        "ALL" to strings.filterAll,
        "JP" to "🇯🇵 JP",
        "US" to "🇺🇸 US",
        "EU" to "🇪🇺 EU",
        "AUDIOPHILE" to "SHM / SACD",
        "MINI_LP" to "Mini-LP"
    )

    val filteredResults = remember(results, selectedFilterKey) {
        when (selectedFilterKey) {
            "JP" -> results.filter { it.country.equals("Japan", ignoreCase = true) || it.primaryFormat == "SHM-CD" || it.primaryFormat == "BSCD2" }
            "US" -> results.filter { it.country.equals("US", ignoreCase = true) || it.country.equals("United States", ignoreCase = true) }
            "EU" -> results.filter { it.country.equals("Europe", ignoreCase = true) || it.country.equals("UK", ignoreCase = true) || it.country.equals("Germany", ignoreCase = true) }
            "AUDIOPHILE" -> results.filter { it.primaryFormat in listOf("SHM-CD", "SACD", "XRCD", "BSCD2", "HDCD") }
            "MINI_LP" -> results.filter { it.primaryFormat.contains("Mini-LP", ignoreCase = true) || it.primaryFormat.contains("纸套") || it.formats.any { f -> f.contains("Paper Sleeve", ignoreCase = true) } }
            else -> results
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
                .fillMaxHeight(0.90f)
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // 顶栏：标题与关闭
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
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.DiscFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.discogsPickerTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Discogs",
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

            // 搜索框
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                placeholder = { Text(strings.searchAlbumHint, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboardController?.hide()
                    onSearch(searchQuery)
                }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    unfocusedBorderColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f),
                    focusedContainerColor = glassSurfaceColor(isDark, isAmoledMode),
                    unfocusedContainerColor = glassSurfaceColor(isDark, isAmoledMode),
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 筛选标签栏 (Liquid Glass Filter Pills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filters.forEach { (filterKey, filterLabel) ->
                    val isSelected = selectedFilterKey == filterKey
                    Surface(
                        color = glassPillColor(isDark, isAmoledMode, active = isSelected),
                        shape = CircleShape,
                        border = if (isSelected) {
                            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        } else {
                            BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode))
                        },
                        modifier = Modifier.bouncyClickable(pressedScale = 0.94f) { selectedFilterKey = filterKey }
                    ) {
                        Text(
                            text = filterLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) textPrimary else textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 列表内容区
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = strings.discogsSearching,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (filteredResults.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Icon(
                            Icons.Default.Album,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.discogsEmptyHint,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        BouncyTonalButton(onClick = { onSearch(searchQuery) }) {
                            Text(strings.retryBtn)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(filteredResults, key = { it.id }) { release ->
                        DiscogsReleaseCard(
                            release = release,
                            currentAlbumCover = currentAlbumCover,
                            discogsToken = discogsToken,
                            isDark = isDark,
                            isAmoledMode = isAmoledMode,
                            onSelect = { onSelectRelease(release.id) },
                            onViewDetail = { onViewDetail(release.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscogsReleaseCard(
    release: DiscogsReleaseSummary,
    currentAlbumCover: String?,
    discogsToken: String,
    isDark: Boolean,
    isAmoledMode: Boolean,
    onSelect: () -> Unit,
    onViewDetail: () -> Unit
) {
    val strings = LocalStrings.current
    val textPrimary = if (isDark) Color.White else Color(0xFF1C1C1E)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glassSurfaceColor(isDark, isAmoledMode),
        border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable { onViewDetail() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 封面缩略图 (优先 Release 自身封面，回退至当前专辑封面)
            val imgUrl = release.thumbUrl?.takeIf { it.isNotBlank() }
                ?: release.coverImageUrl?.takeIf { it.isNotBlank() }
                ?: currentAlbumCover?.takeIf { it.isNotBlank() }

            if (!imgUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imgUrl)
                        .addHeader("User-Agent", "LinerNotes/1.0 (Android; +https://github.com/MarcoWong06-12/LinerNotes)")
                        .apply {
                            if (discogsToken.isNotBlank()) addHeader("Authorization", "Discogs token=${discogsToken.trim()}")
                        }
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 版本规格详细信息
            Column(modifier = Modifier.weight(1f)) {
                // 格式标签 + 国家地区 + 年份
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when {
                            release.primaryFormat in listOf("SHM-CD", "SACD", "XRCD", "BSCD2") -> MaterialTheme.colorScheme.primaryContainer
                            release.primaryFormat.contains("Digipak", ignoreCase = true) || release.primaryFormat.contains("Mini-LP", ignoreCase = true) -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ) {
                        Text(
                            text = release.primaryFormat,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = when {
                                release.primaryFormat in listOf("SHM-CD", "SACD", "XRCD", "BSCD2") -> MaterialTheme.colorScheme.primary
                                release.primaryFormat.contains("Digipak", ignoreCase = true) || release.primaryFormat.contains("Mini-LP", ignoreCase = true) -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    val countryFlag = when (release.country?.lowercase()) {
                        "japan" -> "🇯🇵 JP"
                        "us", "united states" -> "🇺🇸 US"
                        "europe" -> "🇪🇺 EU"
                        "uk", "united kingdom" -> "🇬🇧 UK"
                        "germany" -> "🇩🇪 DE"
                        "france" -> "🇫🇷 FR"
                        "taiwan" -> "🇹🇼 TW"
                        "hong kong" -> "🇭🇰 HK"
                        else -> release.country?.takeIf { it.isNotBlank() } ?: strings.discogsCountryUnknown
                    }
                    if (countryFlag.isNotBlank()) {
                        Text(
                            text = countryFlag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!release.year.isNullOrBlank()) {
                        Text(
                            text = "· ${release.year}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 专辑与艺术家
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!release.artist.isNullOrBlank()) {
                    Text(
                        text = release.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 厂牌与唱片编号 (CatNo)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!release.catno.isNullOrBlank()) {
                        Text(
                            text = release.catno,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!release.label.isNullOrBlank()) {
                        Text(
                            text = release.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 详情与选用操作按钮组
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GlassIconButton(
                    onClick = onViewDetail,
                    isDark = isDark,
                    isAmoledMode = isAmoledMode,
                    size = 34.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = textPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                BouncyButton(
                    onClick = onSelect,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(strings.applyBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
