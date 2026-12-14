package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.PlaybackProgressEntity
import com.example.data.model.ContinueListeningItem
import com.example.data.model.VideoItem
import com.example.data.repository.MissingApiKeyException
import com.example.data.repository.VideoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val videos: List<VideoItem> = emptyList(),
    val continueListening: List<ContinueListeningItem> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val progressMap: Map<String, PlaybackProgressEntity> = emptyMap(),
    val searchQuery: String = "",
    val remoteSearchResults: List<VideoItem>? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isSearchingRemote: Boolean = false,
    val nextPageToken: String? = null,
    val isMissingApiKey: Boolean = false,
    val errorMessage: String? = null
) {
    val isSearchActive: Boolean
        get() = searchQuery.isNotBlank()

    val displayedVideos: List<VideoItem>
        get() {
            if (!isSearchActive) return videos
            if (remoteSearchResults != null) return remoteSearchResults
            val q = searchQuery.trim().lowercase()
            return videos.filter { video ->
                video.title.lowercase().contains(q) ||
                    video.description.lowercase().contains(q) ||
                    video.chapters.any { it.title.lowercase().contains(q) }
            }
        }
}

private data class HomeFeedState(
    val videos: List<VideoItem> = emptyList(),
    val searchQuery: String = "",
    val remoteSearchResults: List<VideoItem>? = null,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isSearchingRemote: Boolean = false,
    val nextPageToken: String? = null,
    val isMissingApiKey: Boolean = false,
    val errorMessage: String? = null
)

class HomeViewModel(
    private val repository: VideoRepository
) : ViewModel() {

    private val feedState = MutableStateFlow(HomeFeedState())

    val uiState: StateFlow<HomeUiState> = combine(
        feedState,
        repository.continueListeningFlow,
        repository.bookmarkedIdsFlow,
        repository.allProgressMapFlow
    ) { feed, continueList, bookmarkedIds, progressMap ->
        HomeUiState(
            videos = feed.videos,
            continueListening = continueList,
            bookmarkedIds = bookmarkedIds,
            progressMap = progressMap,
            searchQuery = feed.searchQuery,
            remoteSearchResults = feed.remoteSearchResults,
            isInitialLoading = feed.isInitialLoading,
            isRefreshing = feed.isRefreshing,
            isLoadingMore = feed.isLoadingMore,
            isSearchingRemote = feed.isSearchingRemote,
            nextPageToken = feed.nextPageToken,
            isMissingApiKey = feed.isMissingApiKey,
            errorMessage = feed.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        loadInitialVideos()
    }

    fun loadInitialVideos() {
        viewModelScope.launch {
            feedState.update {
                it.copy(
                    isInitialLoading = it.videos.isEmpty(),
                    errorMessage = null,
                    isMissingApiKey = false
                )
            }
            fetchFirstPage(isPullRefresh = false)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            feedState.update {
                it.copy(
                    isRefreshing = true,
                    errorMessage = null,
                    isMissingApiKey = false
                )
            }
            val activeQuery = feedState.value.searchQuery.trim()
            if (activeQuery.isNotEmpty() && feedState.value.remoteSearchResults != null) {
                executeRemoteSearch(activeQuery, fromRefresh = true)
            } else {
                fetchFirstPage(isPullRefresh = true)
            }
        }
    }

    fun loadMore() {
        val current = feedState.value
        val token = current.nextPageToken ?: return
        if (current.isLoadingMore || current.isRefreshing) return

        viewModelScope.launch {
            feedState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            try {
                val page = repository.fetchChannelVideos(pageToken = token)
                feedState.update { state ->
                    val merged = (state.videos + page.videos).distinctBy { it.videoId }
                    state.copy(
                        videos = merged,
                        nextPageToken = page.nextPageToken,
                        isLoadingMore = false
                    )
                }
            } catch (e: MissingApiKeyException) {
                feedState.update { it.copy(isLoadingMore = false, isMissingApiKey = true) }
            } catch (e: Exception) {
                feedState.update {
                    it.copy(
                        isLoadingMore = false,
                        errorMessage = e.message ?: "載入更多影片失敗"
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        feedState.update {
            it.copy(
                searchQuery = query,
                remoteSearchResults = null,
                errorMessage = null
            )
        }
    }

    fun clearSearch() {
        feedState.update {
            it.copy(
                searchQuery = "",
                remoteSearchResults = null,
                isSearchingRemote = false,
                errorMessage = null
            )
        }
    }

    fun submitRemoteSearch() {
        val query = feedState.value.searchQuery.trim()
        if (query.isEmpty()) return
        viewModelScope.launch {
            executeRemoteSearch(query, fromRefresh = false)
        }
    }

    fun toggleBookmark(video: VideoItem, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val isNowBookmarked = repository.toggleBookmark(video)
            onResult(isNowBookmarked)
        }
    }

    private suspend fun fetchFirstPage(isPullRefresh: Boolean) {
        try {
            val page = repository.fetchChannelVideos(pageToken = null)
            feedState.update {
                it.copy(
                    videos = page.videos,
                    nextPageToken = page.nextPageToken,
                    isInitialLoading = false,
                    isRefreshing = false,
                    isMissingApiKey = false,
                    errorMessage = null
                )
            }
        } catch (_: MissingApiKeyException) {
            feedState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = false,
                    isMissingApiKey = true,
                    errorMessage = null
                )
            }
        } catch (e: Exception) {
            feedState.update {
                it.copy(
                    isInitialLoading = false,
                    isRefreshing = if (isPullRefresh) false else it.isRefreshing,
                    errorMessage = e.message ?: "暫時無法載入頻道影片"
                )
            }
        }
    }

    private suspend fun executeRemoteSearch(query: String, fromRefresh: Boolean) {
        feedState.update {
            it.copy(
                isSearchingRemote = !fromRefresh,
                isRefreshing = fromRefresh,
                errorMessage = null
            )
        }
        try {
            val results = repository.searchChannelVideos(query)
            feedState.update {
                it.copy(
                    remoteSearchResults = results,
                    isSearchingRemote = false,
                    isRefreshing = false,
                    isMissingApiKey = false
                )
            }
        } catch (_: MissingApiKeyException) {
            feedState.update {
                it.copy(
                    isSearchingRemote = false,
                    isRefreshing = false,
                    isMissingApiKey = true
                )
            }
        } catch (e: Exception) {
            feedState.update {
                it.copy(
                    isSearchingRemote = false,
                    isRefreshing = false,
                    errorMessage = e.message ?: "搜尋頻道時發生錯誤"
                )
            }
        }
    }

    class Factory(private val repository: VideoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
