package com.linernotes.app.presentation.shelf.model

import com.linernotes.app.data.local.entity.AlbumEntity
import com.linernotes.app.data.local.entity.TrackEntity
import com.linernotes.app.data.local.relation.AlbumWithTracks
import com.linernotes.app.domain.model.LyricCandidateItem

data class ShelfUiState(
    val albums: List<AlbumEntity> = emptyList(),
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isAddSheetOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isLoading: Boolean = true,
    val selectedAlbumForActions: AlbumEntity? = null,
    val lyricsManagerAlbum: AlbumWithTracks? = null,
    val editingAlbum: AlbumEntity? = null,
    val manualSearchTrack: TrackEntity? = null,
    val manualCandidates: List<LyricCandidateItem> = emptyList(),
    val isSearchingCandidates: Boolean = false,
    val isApplyingCandidate: Boolean = false,
    val candidateSearchError: String? = null,
    val isRefreshingAlbumLyrics: Boolean = false,
    val userMessage: String? = null
)
