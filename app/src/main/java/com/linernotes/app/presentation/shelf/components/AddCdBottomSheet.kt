package com.linernotes.app.presentation.shelf.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.linernotes.app.core.i18n.LocalStrings
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.data.remote.MetadataService
import com.linernotes.app.data.remote.OnlineAlbumInfo
import com.linernotes.app.presentation.common.AppleSegmentedControl
import com.linernotes.app.presentation.common.BouncyButton
import com.linernotes.app.presentation.common.BouncyTonalButton
import com.linernotes.app.presentation.common.GlassIconButton
import com.linernotes.app.presentation.common.GlassSheetDragHandle
import com.linernotes.app.presentation.common.LockWindowRefreshRateEffect
import com.linernotes.app.presentation.common.bouncyClickable
import com.linernotes.app.presentation.common.bouncyIconClickable
import com.linernotes.app.presentation.common.glassBorderBrush
import com.linernotes.app.presentation.common.glassPillColor
import com.linernotes.app.presentation.common.glassScrimColor
import com.linernotes.app.presentation.common.glassSheetContainerColor
import com.linernotes.app.presentation.common.glassSurfaceColor
import kotlinx.coroutines.launch
import java.util.UUID

private val ADD_MEDIA_TYPES = listOf("CD", "SACD", "VINYL", "CASSETTE", "XRCD")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCdBottomSheet(
    onDismiss: () -> Unit,
    onSaveAlbum: (AlbumEntity, List<TrackEntity>) -> Unit,
    isAmoledMode: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val strings = LocalStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var selectedTab by remember { mutableIntStateOf(0) }

    // Online Search tab state
    var searchQuery by remember { mutableStateOf("") }
    var hasSearched by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var searchResults by remember { mutableStateOf<List<OnlineAlbumInfo>>(emptyList()) }
    var savingCandidateKey by remember { mutableStateOf<String?>(null) }

    // Manual Entry tab state
    var title by remember { mutableStateOf("") }
    var translatedTitle by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var releaseYear by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("CD") }
    var coverUrl by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showOptionalDetails by remember { mutableStateOf(false) }
    var isSavingManual by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coverUrl = uri.toString()
        }
    }

    val performSearch: () -> Unit = {
        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty() && !isSearching && savingCandidateKey == null) {
            focusManager.clearFocus()
            hasSearched = true
            isSearching = true
            searchError = null
            searchResults = emptyList()
            coroutineScope.launch {
                val results = MetadataService.searchAlbums(trimmed)
                isSearching = false
                if (results.isNotEmpty()) {
                    searchResults = results
                } else {
                    searchError = strings.searchNotFound
                }
            }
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
                    text = strings.addAlbumTitle,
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

            AppleSegmentedControl(
                items = listOf(
                    0 to strings.tabOnlineSearch,
                    1 to strings.tabManualEntry
                ),
                selectedItem = selectedTab,
                onItemSelected = { selectedTab = it },
                isDark = isDark,
                height = 36.dp
            )

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(200)) +
                        scaleIn(
                            initialScale = 0.96f,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 450f)
                        )).togetherWith(fadeOut(animationSpec = tween(140)))
                },
                label = "addCdTabContent"
            ) { tab ->
                if (tab == 0) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Single-line Liquid Glass search capsule
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(
                                    glassSurfaceColor(
                                        isDark = isDark,
                                        isAmoledMode = isAmoledMode,
                                        elevated = true
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                                .border(
                                    BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(start = 14.dp, end = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                maxLines = 1,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.5.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                                modifier = Modifier.weight(1f),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = strings.searchAlbumHint,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                            if (searchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .bouncyIconClickable {
                                            searchQuery = ""
                                            searchError = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.closeSearch,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            GlassIconButton(
                                onClick = performSearch,
                                isDark = isDark,
                                isAmoledMode = isAmoledMode,
                                isActive = searchQuery.isNotBlank(),
                                enabled = searchQuery.isNotBlank() && !isSearching && savingCandidateKey == null,
                                size = 34.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = strings.searchCd,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        if (isSearching) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.searchingOnline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (searchError != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode),
                                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = searchError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                                )
                            }
                        } else if (searchResults.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = strings.searchResultsTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                searchResults.forEach { candidate ->
                                    val candidateKey = "${candidate.source}:${candidate.collectionId}"
                                    val isSavingThis = savingCandidateKey == candidateKey
                                    val subtitleParts = buildList {
                                        if (candidate.artist.isNotBlank()) add(candidate.artist)
                                        if (candidate.releaseYear.isNotBlank()) add(candidate.releaseYear)
                                        if (candidate.trackCount > 0) {
                                            add("${candidate.trackCount} ${strings.searchTracksCount}")
                                        }
                                    }.joinToString(" · ")

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = glassSurfaceColor(
                                            isDark = isDark,
                                            isAmoledMode = isAmoledMode,
                                            elevated = isSavingThis
                                        ),
                                        border = BorderStroke(
                                            width = if (isSavingThis) 1.dp else 0.5.dp,
                                            brush = if (isSavingThis) {
                                                SolidColor(MaterialTheme.colorScheme.primary)
                                            } else {
                                                glassBorderBrush(isDark, isAmoledMode)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .bouncyClickable(
                                                enabled = savingCandidateKey == null,
                                                pressedScale = 0.975f
                                            ) {
                                                savingCandidateKey = candidateKey
                                                val albumId = UUID.randomUUID().toString()
                                                val album = AlbumEntity(
                                                    id = albumId,
                                                    title = candidate.title,
                                                    translatedTitle = if (candidate.title.equals("Abbey Road", ignoreCase = true)) {
                                                        "修道院之路"
                                                    } else null,
                                                    artist = candidate.artist.ifBlank { strings.unknownArtist },
                                                    releaseYear = candidate.releaseYear.ifBlank { "N/A" },
                                                    coverUrl = candidate.coverUrl,
                                                    purchaseDate = System.currentTimeMillis()
                                                )
                                                coroutineScope.launch {
                                                    val tracks = MetadataService.fetchTracksWithLyrics(
                                                        collectionId = candidate.collectionId,
                                                        source = candidate.source,
                                                        albumId = albumId,
                                                        artistName = album.artist,
                                                        albumTitle = album.title
                                                    )
                                                    savingCandidateKey = null
                                                    onSaveAlbum(album, tracks)
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(candidate.coverUrl)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = candidate.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = candidate.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = subtitleParts,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = glassPillColor(
                                                    isDark = isDark,
                                                    isAmoledMode = isAmoledMode,
                                                    active = isSavingThis
                                                ),
                                                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (isSavingThis) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(16.dp),
                                                            strokeWidth = 2.dp,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Default.Add,
                                                            contentDescription = strings.saveAlbumBtn,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!hasSearched) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode),
                                border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Album,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = strings.searchOnlineEmptyHint,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Cover preview + gallery picker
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
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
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
                                Text(if (coverUrl.isBlank()) strings.pickFromGallery else strings.albumCover)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(strings.albumTitleLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = artist,
                            onValueChange = { artist = it },
                            label = { Text(strings.artistLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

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
                            ADD_MEDIA_TYPES.forEach { type ->
                                val selected = mediaType.equals(type, ignoreCase = true)
                                Surface(
                                    shape = CircleShape,
                                    color = glassPillColor(
                                        isDark = isDark,
                                        isAmoledMode = isAmoledMode,
                                        active = selected
                                    ),
                                    border = BorderStroke(
                                        width = if (selected) 1.dp else 0.5.dp,
                                        brush = if (selected) {
                                            SolidColor(MaterialTheme.colorScheme.primary)
                                        } else {
                                            glassBorderBrush(isDark, isAmoledMode)
                                        }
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

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = glassSurfaceColor(isDark = isDark, isAmoledMode = isAmoledMode),
                            border = BorderStroke(0.5.dp, glassBorderBrush(isDark, isAmoledMode)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClickable(pressedScale = 0.985f) {
                                    showOptionalDetails = !showOptionalDetails
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.customizeAlbumDetails,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (showOptionalDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showOptionalDetails,
                            enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.88f, stiffness = 420f)),
                            exit = fadeOut(tween(130)) + shrinkVertically(spring(dampingRatio = 0.9f, stiffness = 450f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = translatedTitle,
                                    onValueChange = { translatedTitle = it },
                                    label = { Text(strings.albumTranslatedTitleLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = releaseYear,
                                    onValueChange = { releaseYear = it },
                                    label = { Text(strings.releaseYearLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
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
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        BouncyButton(
                            onClick = {
                                val cleanTitle = title.trim()
                                val cleanArtist = artist.trim()
                                if (cleanTitle.isNotEmpty() && cleanArtist.isNotEmpty() && !isSavingManual) {
                                    isSavingManual = true
                                    val albumId = UUID.randomUUID().toString()
                                    val album = AlbumEntity(
                                        id = albumId,
                                        title = cleanTitle,
                                        translatedTitle = translatedTitle.trim().ifBlank { null },
                                        artist = cleanArtist,
                                        releaseYear = releaseYear.trim().ifBlank { "N/A" },
                                        coverUrl = coverUrl.trim(),
                                        barcode = barcode.trim().ifBlank { null },
                                        purchaseDate = System.currentTimeMillis(),
                                        notes = notes.trim().ifBlank { null },
                                        mediaType = mediaType
                                    )
                                    val tracks = listOf(
                                        TrackEntity(
                                            albumId = albumId,
                                            trackNumber = 1,
                                            title = cleanTitle,
                                            translatedTitle = translatedTitle.trim().ifBlank { null },
                                            originalLyrics = "",
                                            translatedLyrics = null
                                        )
                                    )
                                    isSavingManual = false
                                    onSaveAlbum(album, tracks)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            enabled = title.isNotBlank() && artist.isNotBlank() && !isSavingManual,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = strings.saveAlbumBtn,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
