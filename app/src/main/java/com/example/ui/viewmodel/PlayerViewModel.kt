package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.VideoItem
import com.example.data.repository.VideoRepository
import com.example.data.util.ChapterParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val videoId: String,
    val video: VideoItem? = null,
    val isLoading: Boolean = true,
    val initialResumeSeconds: Int = 0,
    val resumedFromSeconds: Int? = null,
    val currentSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isPlaying: Boolean = false,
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
    val video: VideoItem? = null,
    val isLoading: Boolean = true,
    val initialResumeSeconds: Int = 0,
    val resumedFromSeconds: Int? = null,
    val currentSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val isPlaying: Boolean = false,
    val sleepTimerRemainingSeconds: Int? = null,
    val sleepTimerSelectedMinutes: Int? = null,
    val sleepTimerExpiredNotice: Boolean = false,
    val playerError: String? = null
)

class PlayerViewModel(
    private val videoId: String,
    private val repository: VideoRepository
) : ViewModel() {

    private val internalState = MutableStateFlow(InternalPlayerState())
    private val _pauseTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val pauseTrigger: SharedFlow<Unit> = _pauseTrigger.asSharedFlow()

    private var sleepTimerJob: Job? = null
    private var lastSavedSecond: Int = -10

    val uiState: StateFlow<PlayerUiState> = combine(
        internalState,
        repository.observeIsBookmarked(videoId)
    ) { state, isBookmarked ->
        PlayerUiState(
            videoId = videoId,
            video = state.video,
            isLoading = state.isLoading,
            initialResumeSeconds = state.initialResumeSeconds,
            resumedFromSeconds = state.resumedFromSeconds,
            currentSeconds = state.currentSeconds,
            durationSeconds = state.durationSeconds,
            isPlaying = state.isPlaying,
            isBookmarked = isBookmarked,
            sleepTimerRemainingSeconds = state.sleepTimerRemainingSeconds,
            sleepTimerSelectedMinutes = state.sleepTimerSelectedMinutes,
            sleepTimerExpiredNotice = state.sleepTimerExpiredNotice,
            playerError = state.playerError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerUiState(videoId = videoId)
    )

    init {
        loadEpisodeAndProgress()
    }

    private fun loadEpisodeAndProgress() {
        viewModelScope.launch {
            val savedPosition = repository.getSavedPositionSeconds(videoId)
            val video = repository.getVideoById(videoId)
            lastSavedSecond = savedPosition
            internalState.update {
                it.copy(
                    video = video,
                    isLoading = false,
                    initialResumeSeconds = savedPosition,
                    resumedFromSeconds = savedPosition.takeIf { sec -> sec >= 5 },
                    currentSeconds = savedPosition,
                    durationSeconds = video?.durationSeconds ?: 0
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
                    isPlaying = false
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
        if (sec > 0) {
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
        super.onCleared()
    }

    class Factory(
        private val videoId: String,
        private val repository: VideoRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlayerViewModel(videoId, repository) as T
        }
    }
}
