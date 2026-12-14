package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.PlaybackProgressEntity
import com.example.data.model.VideoItem
import com.example.data.repository.VideoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BooklistUiState(
    val bookmarks: List<VideoItem> = emptyList(),
    val progressMap: Map<String, PlaybackProgressEntity> = emptyMap()
)

class BooklistViewModel(
    private val repository: VideoRepository
) : ViewModel() {

    val uiState: StateFlow<BooklistUiState> = combine(
        repository.bookmarksFlow,
        repository.allProgressMapFlow
    ) { bookmarks, progressMap ->
        BooklistUiState(
            bookmarks = bookmarks,
            progressMap = progressMap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BooklistUiState()
    )

    fun removeBookmark(videoId: String) {
        viewModelScope.launch {
            repository.removeBookmark(videoId)
        }
    }

    fun restoreBookmark(video: VideoItem) {
        viewModelScope.launch {
            repository.addBookmark(video)
        }
    }

    class Factory(private val repository: VideoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BooklistViewModel(repository) as T
        }
    }
}
