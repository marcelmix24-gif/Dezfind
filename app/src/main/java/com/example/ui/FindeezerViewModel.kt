package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DeezerRepository
import com.example.data.DefaultDeezerRepository
import com.example.data.PlaylistItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PopularUiState {
    data object Loading : PopularUiState
    data class Success(val items: List<PlaylistItem>, val isRefreshing: Boolean = false) : PopularUiState
    data object Empty : PopularUiState
    data object Error : PopularUiState
}

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data class Loading(val query: String) : SearchUiState
    data class Success(
        val query: String,
        val items: List<PlaylistItem>,
        val total: Int,
        val hasMore: Boolean,
        val isLoadingMore: Boolean = false,
        val loadMoreError: Boolean = false,
    ) : SearchUiState
    data class Empty(val query: String) : SearchUiState
    data class Error(val query: String) : SearchUiState
}

data class FindeezerUiState(
    val queryInput: String = "",
    val isSearchMode: Boolean = false,
    val popularState: PopularUiState = PopularUiState.Loading,
    val searchState: SearchUiState = SearchUiState.Idle,
    val copiedPlaylistId: Long? = null,
)

class FindeezerViewModel(
    private val repository: DeezerRepository = DefaultDeezerRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(FindeezerUiState())
    val uiState: StateFlow<FindeezerUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var copiedResetJob: Job? = null
    private var searchTurn = 0

    init {
        loadPopular()
    }

    fun loadPopular(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { state ->
                val nextPopular = if (isRefresh && state.popularState is PopularUiState.Success) {
                    state.popularState.copy(isRefreshing = true)
                } else {
                    PopularUiState.Loading
                }
                state.copy(popularState = nextPopular)
            }

            repository.getPopularLatinPlaylists()
                .onSuccess { items ->
                    _uiState.update {
                        it.copy(
                            popularState = if (items.isEmpty()) {
                                PopularUiState.Empty
                            } else {
                                PopularUiState.Success(items = items, isRefreshing = false)
                            }
                        )
                    }
                }
                .onFailure {
                    _uiState.update { state ->
                        val fallback = if (isRefresh && state.popularState is PopularUiState.Success) {
                            state.popularState.copy(isRefreshing = false)
                        } else {
                            PopularUiState.Error
                        }
                        state.copy(popularState = fallback)
                    }
                }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _uiState.update { it.copy(queryInput = newQuery) }
    }

    fun submitSearch(overrideQuery: String? = null) {
        val term = (overrideQuery ?: _uiState.value.queryInput).trim()
        if (term.isEmpty()) return

        searchJob?.cancel()
        val currentTurn = ++searchTurn

        _uiState.update {
            it.copy(
                queryInput = term,
                isSearchMode = true,
                searchState = SearchUiState.Loading(query = term),
            )
        }

        searchJob = viewModelScope.launch {
            repository.searchPlaylists(query = term, index = 0)
                .onSuccess { page ->
                    if (currentTurn != searchTurn) return@onSuccess
                    _uiState.update {
                        it.copy(
                            searchState = if (page.items.isEmpty()) {
                                SearchUiState.Empty(query = term)
                            } else {
                                SearchUiState.Success(
                                    query = term,
                                    items = page.items,
                                    total = page.total,
                                    hasMore = page.hasMore,
                                )
                            }
                        )
                    }
                }
                .onFailure {
                    if (currentTurn != searchTurn) return@onFailure
                    _uiState.update {
                        it.copy(searchState = SearchUiState.Error(query = term))
                    }
                }
        }
    }

    fun loadMore() {
        val current = _uiState.value.searchState as? SearchUiState.Success ?: return
        if (current.isLoadingMore || (!current.hasMore && !current.loadMoreError)) return

        val currentTurn = searchTurn
        val nextIndex = current.items.size

        _uiState.update {
            it.copy(searchState = current.copy(isLoadingMore = true, loadMoreError = false))
        }

        searchJob = viewModelScope.launch {
            repository.searchPlaylists(query = current.query, index = nextIndex)
                .onSuccess { page ->
                    if (currentTurn != searchTurn) return@onSuccess
                    _uiState.update { state ->
                        val active = state.searchState as? SearchUiState.Success ?: return@update state
                        val merged = (active.items + page.items).distinctBy { it.id }
                        state.copy(
                            searchState = active.copy(
                                items = merged,
                                total = page.total,
                                hasMore = page.hasMore,
                                isLoadingMore = false,
                                loadMoreError = false,
                            )
                        )
                    }
                }
                .onFailure {
                    if (currentTurn != searchTurn) return@onFailure
                    _uiState.update { state ->
                        val active = state.searchState as? SearchUiState.Success ?: return@update state
                        state.copy(
                            searchState = active.copy(
                                isLoadingMore = false,
                                loadMoreError = true,
                            )
                        )
                    }
                }
        }
    }

    fun retrySearch() {
        val query = when (val state = _uiState.value.searchState) {
            is SearchUiState.Error -> state.query
            is SearchUiState.Empty -> state.query
            is SearchUiState.Success -> state.query
            is SearchUiState.Loading -> state.query
            SearchUiState.Idle -> _uiState.value.queryInput
        }
        if (query.isNotBlank()) {
            submitSearch(query)
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        ++searchTurn
        _uiState.update {
            it.copy(
                queryInput = "",
                isSearchMode = false,
                searchState = SearchUiState.Idle,
            )
        }
    }

    fun markLinkCopied(playlistId: Long) {
        copiedResetJob?.cancel()
        _uiState.update { it.copy(copiedPlaylistId = playlistId) }
        copiedResetJob = viewModelScope.launch {
            delay(2000L)
            _uiState.update { state ->
                if (state.copiedPlaylistId == playlistId) state.copy(copiedPlaylistId = null) else state
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FindeezerViewModel(DefaultDeezerRepository()) as T
            }
        }
    }
}
