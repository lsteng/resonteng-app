package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.VideoItem
import com.example.data.repository.VideoRepository
import com.example.data.util.ChapterParser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val videoId: String = "",
    val video: VideoItem? = null,
    val isLoading: Boolean = false,
    val initialResumeSeconds: Int = 0,
    val resumedFromSeconds: Int? = null,
    val currentSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isPlaying: Boolean = false,
    val shouldAutoPlay: Boolean = true,
    val loadGeneration: Int = 0,
    val isBookmarked: Boolean = false,
    val sleepTimerRemainingSeconds: Int? = null,
    val sleepTimerSelectedMinutes: Int? = null,
    val sleepTimerExpiredNotice: Boolean = false,
    val playerError: String? = null
) {
    val activeChapterIndex: Int
        get() = video?.let {
            ChapterParser.findCurrentChapterIndex(it.chapters, currentSeconds)
        } ?: -1
}

private data class InternalPlayerState(
    val videoId: String = "",
    val video: VideoItem? = null,
    val isLoading: Boolean = false,
    val initialResumeSeconds: Int = 0,
    val resumedFromSeconds: Int? = null,
    val currentSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isPlaying: Boolean = false,
    val shouldAutoPlay: Boolean = true,
    val loadGeneration: Int = 0,
    val sleepTimerRemainingSeconds: Int? = null,
    val sleepTimerSelectedMinutes: Int? = null,
    val sleepTimerExpiredNotice: Boolean = false,
    val playerError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(
    private val repository: VideoRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(InternalPlayerState())
    private val selectedVideoIdFlow = MutableStateFlow<String?>(null)
    private val _pauseTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val pauseTrigger: SharedFlow<Unit> = _pauseTrigger.asSharedFlow()

    private var sleepTimerJob: Job? = null
    private var loadJob: Job? = null
    private var lastSavedSecond: Int = -10

    private val isBookmarkedFlow = selectedVideoIdFlow.flatMapLatest { id ->
        if (id.isNullOrBlank()) flowOf(false) else repository.observeIsBookmarked(id)
    }

    val uiState: StateFlow<PlayerUiState> = combine(
        internalState,
        isBookmarkedFlow
    ) { state, isBookmarked ->
        PlayerUiState(
            videoId = state.videoId,
            video = state.video,
            isLoading = state.isLoading,
            initialResumeSeconds = state.initialResumeSeconds,
            resumedFromSeconds = state.resumedFromSeconds,
            currentSeconds = state.currentSeconds,
            durationSeconds = state.durationSeconds,
            isPlaying = state.isPlaying,
            shouldAutoPlay = state.shouldAutoPlay,
            loadGeneration = state.loadGeneration,
            isBookmarked = isBookmarked,
            sleepTimerRemainingSeconds = state.sleepTimerRemainingSeconds,
            sleepTimerSelectedMinutes = state.sleepTimerSelectedMinutes,
            sleepTimerExpiredNotice = state.sleepTimerExpiredNotice,
            playerError = state.playerError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerUiState()
    )

    /**
     * Loads a video if it is not already the active session.
     * Calling this again with the same videoId during rotation, fold/unfold, or window resize
     * is a safe no-op that preserves current playback position, play/pause state, and sleep timer.
     */
    fun selectVideo(videoId: String, autoPlay: Boolean = true) {
        if (videoId.isBlank()) return
        val current = internalState.value
        if (current.videoId == videoId && (current.video != null || current.isLoading)) {
            return
        }

        // Save previous video's exact progress before switching
        persistCurrentProgress()

        selectedVideoIdFlow.value = videoId
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            internalState.update {
                it.copy(
                    videoId = videoId,
                    isLoading = true,
                    playerError = null,
                    sleepTimerExpiredNotice = false
                )
            }
            val savedPosition = repository.getSavedPositionSeconds(videoId)
            val video = repository.getVideoById(videoId)
            lastSavedSecond = savedPosition
            internalState.update {
                it.copy(
                    videoId = videoId,
                    video = video,
                    isLoading = false,
                    initialResumeSeconds = savedPosition,
                    resumedFromSeconds = savedPosition.takeIf { sec -> sec >= 5 },
                    currentSeconds = savedPosition,
                    durationSeconds = video?.durationSeconds ?: 0,
                    isPlaying = autoPlay,
                    shouldAutoPlay = autoPlay,
                    loadGeneration = it.loadGeneration + 1
                )
            }
        }
    }

    fun onPlaybackSecondChanged(second: Int) {
        val safeSec = second.coerceAtLeast(0)
        internalState.update { it.copy(currentSeconds = safeSec) }

        if (kotlin.math.abs(safeSec - lastSavedSecond) >= 5) {
            lastSavedSecond = safeSec
            persistProgressInternal(safeSec)
        }
    }

    fun onDurationKnown(durationSeconds: Int) {
        if (durationSeconds > 0) {
            internalState.update { it.copy(durationSeconds = durationSeconds) }
        }
    }

    fun onPlayingStateChanged(playing: Boolean) {
        internalState.update {
            it.copy(
                isPlaying = playing,
                shouldAutoPlay = playing,
                sleepTimerExpiredNotice = if (playing) false else it.sleepTimerExpiredNotice
            )
        }
        if (!playing) {
            persistCurrentProgress()
        }
    }

    fun onChapterSelected(startSeconds: Int) {
        val safe = startSeconds.coerceAtLeast(0)
        internalState.update {
            it.copy(
                currentSeconds = safe,
                sleepTimerExpiredNotice = false
            )
        }
        lastSavedSecond = safe
        persistProgressInternal(safe)
    }

    fun onPlayerError(message: String) {
        internalState.update { it.copy(playerError = message) }
    }

    fun clearPlayerError() {
        internalState.update { it.copy(playerError = null) }
    }

    fun toggleBookmark(onResult: (Boolean) -> Unit = {}) {
        val video = internalState.value.video ?: return
        viewModelScope.launch {
            val added = repository.toggleBookmark(video)
            onResult(added)
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        val totalSeconds = minutes * 60
        internalState.update {
            it.copy(
                sleepTimerSelectedMinutes = minutes,
                sleepTimerRemainingSeconds = totalSeconds,
                sleepTimerExpiredNotice = false
            )
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                internalState.update { it.copy(sleepTimerRemainingSeconds = remaining) }
            }
            internalState.update {
                it.copy(
                    sleepTimerRemainingSeconds = null,
                    sleepTimerSelectedMinutes = null,
                    sleepTimerExpiredNotice = true,
                    isPlaying = false,
                    shouldAutoPlay = false
                )
            }
            persistCurrentProgress()
            _pauseTrigger.tryEmit(Unit)
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        internalState.update {
            it.copy(
                sleepTimerRemainingSeconds = null,
                sleepTimerSelectedMinutes = null,
                sleepTimerExpiredNotice = false
            )
        }
    }

    fun persistCurrentProgress() {
        val state = internalState.value
        val sec = state.currentSeconds
        if (state.video != null && sec > 0) {
            lastSavedSecond = sec
            persistProgressInternal(sec)
        }
    }

    private fun persistProgressInternal(positionSeconds: Int) {
        val state = internalState.value
        val video = state.video ?: return
        viewModelScope.launch {
            repository.savePlaybackProgress(
                video = video,
                positionSeconds = positionSeconds,
                durationSecondsOverride = state.durationSeconds
            )
        }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        loadJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val repository: VideoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlayerViewModel(repository) as T
        }
    }
}
