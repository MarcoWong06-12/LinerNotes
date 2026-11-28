package com.linernotes.app.presentation.shelf

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.presentation.booklet.components.LinerNotesSettingsSheet
import com.linernotes.app.presentation.common.GlassIconButton
import com.linernotes.app.presentation.common.LockWindowRefreshRateEffect
import com.linernotes.app.presentation.common.bouncyIconClickable
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassPillColor
import com.linernotes.app.presentation.common.glassSurfaceColor
import com.linernotes.app.presentation.shelf.components.AddCdBottomSheet
import com.linernotes.app.presentation.shelf.components.CdCard
import com.linernotes.app.presentation.shelf.components.EmptyShelfState

@Composable
fun CdShelfScreen(
    onNavigateToBooklet: (albumId: String) -> Unit,
    viewModel: CdShelfViewModel = hiltViewModel()
) {
    LockWindowRefreshRateEffect()

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isAmoledMode by viewModel.aiPreferences.isAmoledModeFlow.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var lastBackPressTime by remember { mutableLongStateOf(0L) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isSearchActive) {
        if (state.isSearchActive) {
            searchFocusRequester.requestFocus()
        }
    }

    // 适配 Android 系统手势导航 (关闭搜索/弹窗，主界面双击防误触退出)
    BackHandler(enabled = true) {
        when {
            state.isAddSheetOpen -> viewModel.setAddSheetOpen(false)
            state.isSettingsOpen -> viewModel.setSettingsOpen(false)
            state.isSearchActive -> viewModel.setSearchActive(false)
            else -> {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastBackPressTime < 2000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressTime = currentTime
                    Toast.makeText(
                        context,
                        "再按一次退出 LinerNotes",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val isModalOpen = state.isAddSheetOpen || state.isSettingsOpen
    val backdropScale by animateFloatAsState(
        targetValue = if (isModalOpen) 0.96f else 1.0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
        label = "shelfBackdropScale"
    )
    val backdropAlpha by animateFloatAsState(
        targetValue = if (isModalOpen) 0.88f else 1.0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
        label = "shelfBackdropAlpha"
    )

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerClearance = statusBarTop + 68.dp

    val baseBg = MaterialTheme.colorScheme.background
    val backdropModifier = if (isDark && isAmoledMode) {
        Modifier.background(Color.Black)
    } else if (isDark) {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF151722),
                    Color(0xFF101118),
                    baseBg
                )
            )
        )
    } else {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFAFAFD),
                    Color(0xFFF3F4F9),
                    baseBg
                )
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(backdropModifier)
    ) {
        // Subtle warm stage highlight behind top edge (hidden in AMOLED pure black)
        if (!(isDark && isAmoledMode)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.08f else 0.055f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Main shelf content with iOS-style depth recede when modal sheets open
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backdropScale
                    scaleY = backdropScale
                    alpha = backdropAlpha
                }
        ) {
            if (state.albums.isEmpty() && !state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = headerClearance, bottom = navBarBottom),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyShelfState(isAmoledMode = isAmoledMode)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = headerClearance,
                        bottom = navBarBottom + 18.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (state.albums.isNotEmpty()) {
                        item(
                            key = "shelf_count_pill",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillColor(isDark = isDark, isAmoledMode = isAmoledMode),
                                    border = BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val countLabel = if (state.searchQuery.isNotBlank()) {
                                            String.format(strings.shelfSearchResultCount, state.albums.size)
                                        } else {
                                            String.format(strings.shelfCollectionCount, state.albums.size)
                                        }
                                        Text(
                                            text = countLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.3.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(state.albums, key = { it.id }) { album ->
                        CdCard(
                            album = album,
                            onClick = { onNavigateToBooklet(album.id) },
                            onViewBooklet = { onNavigateToBooklet(album.id) },
                            onRemove = { viewModel.removeAlbum(album.id) },
                            isAmoledMode = isAmoledMode,
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(dampingRatio = 0.86f, stiffness = 380f)
                            )
                        )
                    }
                }
            }
        }

        // Edge-to-edge floating translucent Liquid Glass header
        val headerScrimColor = when {
            isDark && isAmoledMode -> Color.Black
            isDark -> Color(0xFF12141D)
            else -> Color(0xFFF6F7FB)
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to headerScrimColor.copy(alpha = 0.94f),
                        0.68f to headerScrimColor.copy(alpha = 0.78f),
                        1.0f to Color.Transparent
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = state.isSearchActive,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220, delayMillis = 30)) +
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                            )).togetherWith(fadeOut(animationSpec = tween(150)))
                    },
                    modifier = Modifier.weight(1f),
                    label = "shelfHeaderAnimation"
                ) { isSearching ->
                    if (isSearching) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .background(
                                    glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode, elevated = true),
                                    CircleShape
                                )
                                .border(
                                    BorderStroke(0.5.dp, glassBorderBrush(isDark = isDark, isAmoledMode = isAmoledMode)),
                                    CircleShape
                                )
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = { viewModel.onSearchQueryChange(it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(searchFocusRequester),
                                decorationBox = { innerTextField ->
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        if (state.searchQuery.isEmpty()) {
                                            Text(
                                                text = strings.searchPlaceholder,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                maxLines = 1
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                            if (state.searchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .bouncyIconClickable { viewModel.onSearchQueryChange("") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = strings.shelfTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedContent(
                        targetState = state.isSearchActive,
                        transitionSpec = {
                            fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                        },
                        label = "searchActionButtonAnimation"
                    ) { isSearching ->
                        if (isSearching) {
                            GlassIconButton(
                                onClick = { viewModel.setSearchActive(false) },
                                isDark = isDark,
                                isAmoledMode = isAmoledMode
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.closeSearch,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else {
                            GlassIconButton(
                                onClick = { viewModel.setSearchActive(true) },
                                isDark = isDark,
                                isAmoledMode = isAmoledMode
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = strings.searchCd,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !state.isSearchActive,
                        enter = fadeIn(tween(180)) + expandHorizontally(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                        ),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 450f)
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))

                            GlassIconButton(
                                onClick = { viewModel.setSettingsOpen(true) },
                                isDark = isDark,
                                isAmoledMode = isAmoledMode
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = strings.settingsTitle,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            GlassIconButton(
                                onClick = { viewModel.setAddSheetOpen(true) },
                                isDark = isDark,
                                isAmoledMode = isAmoledMode,
                                isActive = true,
                                activeContainerColor = MaterialTheme.colorScheme.primary
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = strings.addAlbumTooltip,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isAddSheetOpen) {
        AddCdBottomSheet(
            onDismiss = { viewModel.setAddSheetOpen(false) },
            onSaveAlbum = { album, tracks ->
                viewModel.saveNewAlbum(album, tracks)
            },
            isAmoledMode = isAmoledMode
        )
    }

    if (state.isSettingsOpen) {
        val themeMode by viewModel.aiPreferences.themeModeFlow.collectAsStateWithLifecycle()
        val appLanguage by viewModel.aiPreferences.appLanguageFlow.collectAsStateWithLifecycle()
        val targetLanguage by viewModel.aiPreferences.targetLanguageFlow.collectAsStateWithLifecycle()
        val lyricsSource by viewModel.aiPreferences.lyricsSourceFlow.collectAsStateWithLifecycle()
        val geniusToken by viewModel.aiPreferences.geniusTokenFlow.collectAsStateWithLifecycle()
        val discogsToken by viewModel.aiPreferences.discogsTokenFlow.collectAsStateWithLifecycle()
        val musixmatchToken by viewModel.aiPreferences.musixmatchTokenFlow.collectAsStateWithLifecycle()
        val lyricAlignment by viewModel.aiPreferences.lyricAlignmentFlow.collectAsStateWithLifecycle()
        val lyricTextSize by viewModel.aiPreferences.lyricTextSizeFlow.collectAsStateWithLifecycle()
        val isDynamicAuroraEnabled by viewModel.aiPreferences.isDynamicAuroraEnabledFlow.collectAsStateWithLifecycle()
        val isWordByWordEnabled by viewModel.aiPreferences.isWordByWordEnabledFlow.collectAsStateWithLifecycle()
        val isDeCensorEnabled by viewModel.aiPreferences.isDeCensorEnabledFlow.collectAsStateWithLifecycle()
        val isTraditionalChinese by viewModel.aiPreferences.isTraditionalChineseFlow.collectAsStateWithLifecycle()
        val globalOffsetMs by viewModel.globalOffsetMsFlow.collectAsStateWithLifecycle()

        LinerNotesSettingsSheet(
            isTrackContext = false,
            isTraditionalChinese = isTraditionalChinese,
            themeMode = themeMode,
            appLanguage = appLanguage,
            targetLanguage = targetLanguage,
            lyricsSource = lyricsSource,
            geniusToken = geniusToken,
            discogsToken = discogsToken,
            musixmatchToken = musixmatchToken,
            isAmoledMode = isAmoledMode,
            lyricAlignment = lyricAlignment,
            lyricTextSize = lyricTextSize,
            isDynamicAuroraEnabled = isDynamicAuroraEnabled,
            isWordByWordEnabled = isWordByWordEnabled,
            isDeCensorEnabled = isDeCensorEnabled,
            globalOffsetMs = globalOffsetMs,
            onAdjustGlobalOffset = viewModel::adjustGlobalOffset,
            onResetGlobalOffset = viewModel::resetGlobalOffset,
            onToggleTraditionalChinese = viewModel::toggleTraditionalChinese,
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
            onDismiss = { viewModel.setSettingsOpen(false) }
        )
    }
}
