package com.linernotes.app.presentation.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linernotes.app.core.preference.AiPreferences
import com.linernotes.app.core.preference.FloatingLyricsPreferences
import com.linernotes.app.core.translation.BatchTranslationManager
import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.data.repository.AnnotationRepository
import com.linernotes.app.domain.repository.AlbumRepository
import com.linernotes.app.presentation.shelf.model.ShelfUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CdShelfViewModel @Inject constructor(
    private val repository: AlbumRepository,
    val aiPreferences: AiPreferences,
    private val floatingPreferences: FloatingLyricsPreferences,
    private val annotationRepository: AnnotationRepository,
    private val batchTranslationManager: BatchTranslationManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _isAddSheetOpen = MutableStateFlow(false)
    private val _isSettingsOpen = MutableStateFlow(false)

    val globalOffsetMsFlow: StateFlow<Long> = floatingPreferences.globalOffsetMsFlow

    val uiState: StateFlow<ShelfUiState> = combine(
        _searchQuery.flatMapLatest { query ->
            if (query.isBlank()) repository.getCollectionStream()
            else repository.searchCollectionStream(query)
        },
        _searchQuery,
        _isSearchActive,
        _isAddSheetOpen,
        _isSettingsOpen
    ) { albums, query, isSearchActive, isAddSheetOpen, isSettingsOpen ->
        ShelfUiState(
            albums = albums,
            searchQuery = query,
            isSearchActive = isSearchActive,
            isAddSheetOpen = isAddSheetOpen,
            isSettingsOpen = isSettingsOpen,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShelfUiState())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun setAddSheetOpen(open: Boolean) {
        _isAddSheetOpen.value = open
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
    }

    fun setThemeMode(code: String) {
        aiPreferences.themeMode = code
    }

    fun setAmoledMode(enabled: Boolean) {
        aiPreferences.isAmoledMode = enabled
    }

    fun setAppLanguage(code: String) {
        aiPreferences.appLanguage = code
    }

    fun setTargetLanguage(code: String) {
        aiPreferences.targetLanguage = code
    }

    fun setLyricsSource(code: String) {
        aiPreferences.lyricsSource = code
    }

    fun setGeniusToken(token: String) {
        aiPreferences.geniusToken = token.trim()
    }

    fun setDiscogsToken(token: String) {
        aiPreferences.discogsToken = token.trim()
    }

    fun setMusixmatchToken(token: String) {
        aiPreferences.musixmatchToken = token.trim()
    }

    fun setLyricAlignment(alignment: Int) {
        aiPreferences.lyricAlignment = alignment
    }

    fun setLyricTextSize(size: Int) {
        aiPreferences.lyricTextSize = size
    }

    fun setDynamicAuroraEnabled(enabled: Boolean) {
        aiPreferences.isDynamicAuroraEnabled = enabled
    }

    fun setWordByWordEnabled(enabled: Boolean) {
        aiPreferences.isWordByWordEnabled = enabled
    }

    fun toggleDeCensor() {
        aiPreferences.isDeCensorEnabled = !aiPreferences.isDeCensorEnabled
    }

    fun toggleTraditionalChinese() {
        aiPreferences.isTraditionalChinese = !aiPreferences.isTraditionalChinese
    }

    fun adjustGlobalOffset(deltaMs: Long) {
        floatingPreferences.globalOffsetMs += deltaMs
    }

    fun resetGlobalOffset() {
        floatingPreferences.globalOffsetMs = 0L
    }

    fun saveNewAlbum(album: AlbumEntity, tracks: List<TrackEntity>) {
        viewModelScope.launch {
            val savedTracks = repository.saveAlbum(album, tracks)
            _isAddSheetOpen.value = false
            if (savedTracks.isNotEmpty()) {
                // 1. 常驻后台调度：全辑 Genius 歌词典故与背景故事极速预拉取（携带真实数据库 trackId）
                annotationRepository.enqueueAlbumPrefetch(album.id, album.artist, savedTracks)
                // 2. 常驻后台静默自动调度：补齐缺少翻译的单曲（保留已有优质翻译）
                batchTranslationManager.autoFillMissingTranslations(album.id, album.title, savedTracks)
            }
        }
    }

    fun removeAlbum(albumId: String) {
        viewModelScope.launch {
            repository.removeAlbumFromShelf(albumId)
        }
    }
}
