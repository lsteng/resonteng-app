package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Chapter
import com.example.data.model.ContinueListeningItem
import com.example.data.model.VideoItem
import com.example.data.util.Formatters
import com.example.ui.adaptive.FocusZone
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.adaptive.LocalDualPaneFocus
import com.example.ui.adaptive.safeRequestFocus
import com.example.ui.components.adaptiveFocusRing
import com.example.ui.components.adaptiveInteractiveCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.PlayerUiState
import com.example.ui.viewmodel.PlayerViewModel
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.launch

private val SLEEP_TIMER_PRESETS = listOf(15, 30, 45, 60)

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onBookmarkToggled: (Boolean) -> Unit,
    onRequestReturnToList: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusCoordinator = LocalDualPaneFocus.current

    var youTubePlayerRef by remember { mutableStateOf<YouTubePlayer?>(null) }
    var lastLoadedGeneration by remember { mutableIntStateOf(-1) }
    var lastLoadedVideoId by remember { mutableStateOf("") }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    // Pause automatically when sleep timer expires
    LaunchedEffect(viewModel) {
        viewModel.pauseTrigger.collect {
            youTubePlayerRef?.pause()
        }
    }

    // Load or switch video smoothly on the existing YouTubePlayer instance without rebuilding the View
    LaunchedEffect(youTubePlayerRef, uiState.videoId, uiState.loadGeneration, uiState.isLoading) {
        val player = youTubePlayerRef ?: return@LaunchedEffect
        if (uiState.isLoading || uiState.videoId.isBlank()) return@LaunchedEffect

        val isNewSelection = uiState.videoId != lastLoadedVideoId ||
            uiState.loadGeneration != lastLoadedGeneration
        if (isNewSelection) {
            lastLoadedVideoId = uiState.videoId
            lastLoadedGeneration = uiState.loadGeneration
            val startSec = uiState.currentSeconds.toFloat()
            if (uiState.shouldAutoPlay) {
                player.loadVideo(uiState.videoId, startSec)
            } else {
                player.cueVideo(uiState.videoId, startSec)
            }
        }
    }

    // Persist progress when leaving the player
    DisposableEffect(Unit) {
        onDispose {
            viewModel.persistCurrentProgress()
        }
    }

    val embedErrorMsg = stringResource(R.string.player_embed_error)

    val handlePlayPause = {
        val player = youTubePlayerRef
        if (player != null) {
            if (uiState.isPlaying) {
                player.pause()
            } else {
                player.play()
            }
        }
    }

    val handleRewind15 = {
        val target = (uiState.currentSeconds - 15).coerceAtLeast(0)
        youTubePlayerRef?.seekTo(target.toFloat())
        viewModel.onChapterSelected(target)
    }

    val handleForward15 = {
        val maxDur = uiState.durationSeconds.takeIf { it > 0 } ?: Int.MAX_VALUE
        val target = (uiState.currentSeconds + 15).coerceAtMost(maxDur)
        youTubePlayerRef?.seekTo(target.toFloat())
        viewModel.onChapterSelected(target)
    }

    val handlePreviousChapter = {
        val chapters = uiState.video?.chapters.orEmpty()
        if (chapters.isNotEmpty()) {
            val currentIdx = uiState.activeChapterIndex.coerceAtLeast(0)
            val prevIdx = (currentIdx - 1).coerceAtLeast(0)
            val target = chapters[prevIdx].startSeconds
            youTubePlayerRef?.seekTo(target.toFloat())
            youTubePlayerRef?.play()
            viewModel.onChapterSelected(target)
        }
    }

    val handleNextChapter = {
        val chapters = uiState.video?.chapters.orEmpty()
        if (chapters.isNotEmpty()) {
            val currentIdx = uiState.activeChapterIndex.coerceAtLeast(0)
            val nextIdx = (currentIdx + 1).coerceAtMost(chapters.lastIndex)
            val target = chapters[nextIdx].startSeconds
            youTubePlayerRef?.seekTo(target.toFloat())
            youTubePlayerRef?.play()
            viewModel.onChapterSelected(target)
        }
    }

    PlayerScreenContent(
        uiState = uiState,
        showBackButton = showBackButton,
        onBackClick = {
            viewModel.persistCurrentProgress()
            onBackClick()
        },
        onBookmarkClick = { viewModel.toggleBookmark(onBookmarkToggled) },
        onSleepTimerClick = { showSleepTimerSheet = true },
        onRewind15 = handleRewind15,
        onPlayPause = handlePlayPause,
        onForward15 = handleForward15,
        onPreviousChapter = handlePreviousChapter,
        onNextChapter = handleNextChapter,
        onChapterClick = { chapter ->
            youTubePlayerRef?.seekTo(chapter.startSeconds.toFloat())
            youTubePlayerRef?.play()
            viewModel.onChapterSelected(chapter.startSeconds)
        },
        onOpenInYouTube = {
            if (uiState.videoId.isNotBlank()) {
                val url = "https://www.youtube.com/watch?v=${uiState.videoId}"
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        },
        onRequestReturnToList = onRequestReturnToList,
        playerSlot = { playerModifier ->
            OfficialYouTubePlayerBox(
                onPlayerReady = { player ->
                    youTubePlayerRef = player
                    if (!uiState.isLoading && uiState.videoId.isNotBlank()) {
                        lastLoadedVideoId = uiState.videoId
                        lastLoadedGeneration = uiState.loadGeneration
                        val startSec = uiState.currentSeconds.toFloat()
                        if (uiState.shouldAutoPlay) {
                            player.loadVideo(uiState.videoId, startSec)
                        } else {
                            player.cueVideo(uiState.videoId, startSec)
                        }
                    }
                },
                onSecondChanged = { sec -> viewModel.onPlaybackSecondChanged(sec) },
                onDurationKnown = { dur -> viewModel.onDurationKnown(dur) },
                onPlayingChanged = { playing -> viewModel.onPlayingStateChanged(playing) },
                onError = { viewModel.onPlayerError(embedErrorMsg) },
                onReleased = { youTubePlayerRef = null },
                modifier = playerModifier
            )
        },
        modifier = modifier.onPreviewKeyEvent { keyEvent ->
            if (keyEvent.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
            when (keyEvent.key) {
                Key.MediaPlayPause -> {
                    handlePlayPause()
                    true
                }
                Key.MediaRewind -> {
                    handleRewind15()
                    true
                }
                Key.MediaFastForward -> {
                    handleForward15()
                    true
                }
                else -> false
            }
        }
    )

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            selectedMinutes = uiState.sleepTimerSelectedMinutes,
            remainingSeconds = uiState.sleepTimerRemainingSeconds,
            onSelectMinutes = { minutes ->
                viewModel.startSleepTimer(minutes)
                showSleepTimerSheet = false
                focusCoordinator?.playerSleepTimerRequester?.safeRequestFocus()
            },
            onCancelTimer = {
                viewModel.cancelSleepTimer()
                showSleepTimerSheet = false
                focusCoordinator?.playerSleepTimerRequester?.safeRequestFocus()
            },
            onDismiss = {
                showSleepTimerSheet = false
                focusCoordinator?.playerSleepTimerRequester?.safeRequestFocus()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun PlayerScreenContent(
    uiState: PlayerUiState,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onSleepTimerClick: () -> Unit,
    onRewind15: () -> Unit,
    onPlayPause: () -> Unit,
    onForward15: () -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onChapterClick: (Chapter) -> Unit,
    onOpenInYouTube: () -> Unit,
    onRequestReturnToList: (() -> Unit)? = null,
    playerSlot: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val focusCoordinator = LocalDualPaneFocus.current
    val backInteraction = remember { MutableInteractionSource() }
    val timerInteraction = remember { MutableInteractionSource() }
    val bookmarkInteraction = remember { MutableInteractionSource() }

    // In dual-pane mode, Bookmark & Sleep Timer live right inside BedtimeControlsRow so
    // D-pad focus stays cleanly in Controls <-> Chapters without needing to climb past the video.
    val showTopBarActions = !adaptiveSpec.showTwoPane

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBackClick,
                            interactionSource = backInteraction,
                            modifier = Modifier
                                .size(adaptiveSpec.minInteractiveSize)
                                .adaptiveFocusRing(CircleShape, backInteraction)
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.player_back)
                            )
                        }
                    }
                },
                title = {
                    Text(
                        text = uiState.video?.title ?: stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (showTopBarActions) {
                        val remaining = uiState.sleepTimerRemainingSeconds
                        if (remaining != null) {
                            Surface(
                                onClick = onSleepTimerClick,
                                interactionSource = timerInteraction,
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .heightIn(min = adaptiveSpec.minInteractiveSize)
                                    .adaptiveFocusRing(RoundedCornerShape(16.dp), timerInteraction)
                                    .testTag("player_sleep_timer_active_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Bedtime,
                                        contentDescription = stringResource(R.string.player_sleep_timer),
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = Formatters.formatTime(remaining),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = onSleepTimerClick,
                                interactionSource = timerInteraction,
                                modifier = Modifier
                                    .size(adaptiveSpec.minInteractiveSize)
                                    .adaptiveFocusRing(CircleShape, timerInteraction)
                                    .testTag("player_sleep_timer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bedtime,
                                    contentDescription = stringResource(R.string.player_sleep_timer),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onBookmarkClick,
                            interactionSource = bookmarkInteraction,
                            modifier = Modifier
                                .size(adaptiveSpec.minInteractiveSize)
                                .adaptiveFocusRing(CircleShape, bookmarkInteraction)
                                .testTag("player_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isBookmarked) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = stringResource(
                                    if (uiState.isBookmarked) {
                                        R.string.player_bookmark_remove
                                    } else {
                                        R.string.player_bookmark_add
                                    }
                                ),
                                tint = if (uiState.isBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val chapters = uiState.video?.chapters.orEmpty()
            DisposableEffect(focusCoordinator, chapters.isNotEmpty()) {
                focusCoordinator?.hasChaptersAttached = chapters.isNotEmpty()
                onDispose { focusCoordinator?.hasChaptersAttached = false }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideDetailPane = maxWidth >= 780.dp
                val isShortPane = maxHeight < 620.dp

                if (isWideDetailPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (adaptiveSpec.isTv) Modifier else Modifier.navigationBarsPadding())
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp)
                        ) {
                            PlayerHeroAndControlsBlock(
                                uiState = uiState,
                                maxPlayerHeight = (this@BoxWithConstraints.maxHeight * 0.54f).coerceIn(180.dp, 340.dp),
                                showBookmarkInControls = adaptiveSpec.showTwoPane,
                                playerSlot = playerSlot,
                                onOpenInYouTube = onOpenInYouTube,
                                onRewind15 = onRewind15,
                                onPlayPause = onPlayPause,
                                onForward15 = onForward15,
                                onPreviousChapter = onPreviousChapter,
                                onNextChapter = onNextChapter,
                                onSleepTimerClick = onSleepTimerClick,
                                onBookmarkClick = onBookmarkClick,
                                onRequestReturnToList = onRequestReturnToList
                            )
                        }
                        ChaptersAndDescriptionSection(
                            uiState = uiState,
                            onChapterClick = onChapterClick,
                            onRequestReturnToList = onRequestReturnToList,
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                        )
                    }
                } else if (isShortPane) {
                    // Short landscape / TV 16:9 / split-screen vertical pane:
                    // Single scrollable LazyColumn so controls & every chapter are always visible and reachable.
                    val listState = rememberLazyListState()
                    val coroutineScope = rememberCoroutineScope()
                    val cappedPlayerHeight = (maxHeight * 0.38f).coerceIn(150.dp, 230.dp)

                    val scrollShortPaneItemIntoView: (Int) -> Unit = { lazyIdx ->
                        coroutineScope.launch {
                            val layoutInfo = listState.layoutInfo
                            val visible = layoutInfo.visibleItemsInfo.firstOrNull { it.index == lazyIdx }
                            val margin = 24
                            if (visible == null ||
                                visible.offset < margin ||
                                visible.offset + visible.size > layoutInfo.viewportEndOffset - margin
                            ) {
                                listState.animateScrollToItem(index = lazyIdx, scrollOffset = -margin)
                            }
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (adaptiveSpec.isTv) Modifier else Modifier.navigationBarsPadding())
                            .testTag("player_scrollable_short_pane"),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item(key = "short_pane_player_and_controls") {
                            PlayerHeroAndControlsBlock(
                                uiState = uiState,
                                maxPlayerHeight = cappedPlayerHeight,
                                showBookmarkInControls = adaptiveSpec.showTwoPane,
                                playerSlot = playerSlot,
                                onOpenInYouTube = onOpenInYouTube,
                                onRewind15 = onRewind15,
                                onPlayPause = onPlayPause,
                                onForward15 = onForward15,
                                onPreviousChapter = onPreviousChapter,
                                onNextChapter = onNextChapter,
                                onSleepTimerClick = onSleepTimerClick,
                                onBookmarkClick = onBookmarkClick,
                                onControlsFocused = { scrollShortPaneItemIntoView(0) },
                                onRequestReturnToList = onRequestReturnToList
                            )
                        }

                        item(key = "short_pane_chapters_header") {
                            Spacer(modifier = Modifier.height(8.dp))
                            ChaptersHeaderRow(chaptersCount = chapters.size)
                        }

                        if (chapters.isNotEmpty()) {
                            itemsIndexed(
                                items = chapters,
                                key = { _, chapter -> "short_${chapter.index}_${chapter.startSeconds}" }
                            ) { index, chapter ->
                                val isActive = index == uiState.activeChapterIndex
                                val isFirst = index == 0
                                val isLast = index == chapters.lastIndex

                                ChapterRowCard(
                                    chapter = chapter,
                                    isActive = isActive,
                                    onFocused = {
                                        focusCoordinator?.markZoneFocused(FocusZone.CHAPTERS)
                                        scrollShortPaneItemIntoView(2 + index)
                                    },
                                    onClick = { onChapterClick(chapter) },
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 5.dp)
                                        .then(
                                            if (focusCoordinator != null && isFirst) {
                                                Modifier.focusRequester(focusCoordinator.chaptersEntryRequester)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (focusCoordinator != null && isActive) {
                                                Modifier.focusRequester(focusCoordinator.activeChapterRequester)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .onPreviewKeyEvent { keyEvent ->
                                            if (keyEvent.type == KeyEventType.KeyDown &&
                                                keyEvent.key == Key.DirectionLeft &&
                                                adaptiveSpec.showTwoPane &&
                                                onRequestReturnToList != null
                                            ) {
                                                onRequestReturnToList()
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        .focusProperties {
                                            if (isFirst && focusCoordinator != null) {
                                                up = focusCoordinator.playerPrimaryControlRequester
                                            }
                                            if (isLast) {
                                                down = FocusRequester.Cancel
                                            }
                                            right = FocusRequester.Cancel
                                        }
                                )
                            }
                        } else {
                            item(key = "short_pane_description") {
                                DescriptionFallbackCard(
                                    description = uiState.video?.description.orEmpty(),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Tall vertical pane (compact phone portrait or tall dual-pane right side)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (adaptiveSpec.isTv) Modifier else Modifier.navigationBarsPadding())
                    ) {
                        PlayerHeroAndControlsBlock(
                            uiState = uiState,
                            maxPlayerHeight = 270.dp,
                            showBookmarkInControls = adaptiveSpec.showTwoPane,
                            playerSlot = playerSlot,
                            onOpenInYouTube = onOpenInYouTube,
                            onRewind15 = onRewind15,
                            onPlayPause = onPlayPause,
                            onForward15 = onForward15,
                            onPreviousChapter = onPreviousChapter,
                            onNextChapter = onNextChapter,
                            onSleepTimerClick = onSleepTimerClick,
                            onBookmarkClick = onBookmarkClick,
                            onRequestReturnToList = onRequestReturnToList
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ChaptersAndDescriptionSection(
                            uiState = uiState,
                            onChapterClick = onChapterClick,
                            onRequestReturnToList = onRequestReturnToList,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerHeroAndControlsBlock(
    uiState: PlayerUiState,
    maxPlayerHeight: Dp,
    showBookmarkInControls: Boolean,
    playerSlot: @Composable (Modifier) -> Unit,
    onOpenInYouTube: () -> Unit,
    onRewind15: () -> Unit,
    onPlayPause: () -> Unit,
    onForward15: () -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onSleepTimerClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onControlsFocused: (() -> Unit)? = null,
    onRequestReturnToList: (() -> Unit)? = null
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val openYoutubeInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .then(
                if (adaptiveSpec.isTv) {
                    Modifier.focusProperties { canFocus = false }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        playerSlot(
            Modifier
                .heightIn(max = maxPlayerHeight)
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium)
        )
    }

    AnimatedVisibility(visible = uiState.playerError != null) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            ),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = uiState.playerError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedButton(
                    onClick = onOpenInYouTube,
                    interactionSource = openYoutubeInteraction,
                    modifier = Modifier
                        .height(adaptiveSpec.minInteractiveSize)
                        .adaptiveFocusRing(RoundedCornerShape(24.dp), openYoutubeInteraction)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.player_open_youtube))
                }
            }
        }
    }

    AnimatedVisibility(visible = uiState.sleepTimerExpiredNotice) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("sleep_timer_expired_banner"),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(R.string.player_sleep_timer_expired),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = if (adaptiveSpec.isShortWindow) 8.dp else 12.dp)
    ) {
        Text(
            text = uiState.video?.title ?: "",
            style = if (adaptiveSpec.isTv) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleLarge
            },
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val published = uiState.video?.publishedAt.orEmpty()
            if (published.isNotBlank()) {
                Text(
                    text = Formatters.formatPublishDate(published),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Text(
                text = Formatters.formatViewCount(uiState.video?.viewCount ?: 0L),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            val resumedAt = uiState.resumedFromSeconds
            if (resumedAt != null) {
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = stringResource(
                        R.string.player_resumed_hint,
                        Formatters.formatTime(resumedAt)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    BedtimeControlsBar(
        isPlaying = uiState.isPlaying,
        isBookmarked = uiState.isBookmarked,
        hasChapters = (uiState.video?.chapters?.size ?: 0) > 1,
        hasAnyChapters = !uiState.video?.chapters.isNullOrEmpty(),
        showBookmarkButton = showBookmarkInControls,
        sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
        onPlayPause = onPlayPause,
        onRewind15 = onRewind15,
        onForward15 = onForward15,
        onPreviousChapter = onPreviousChapter,
        onNextChapter = onNextChapter,
        onSleepTimerClick = onSleepTimerClick,
        onBookmarkClick = onBookmarkClick,
        onControlsFocused = onControlsFocused,
        onRequestReturnToList = onRequestReturnToList,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
fun EmptyDetailPane(
    continueItem: ContinueListeningItem?,
    latestVideo: VideoItem?,
    onSelectVideo: (String) -> Unit,
    onRequestReturnToList: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val focusCoordinator = LocalDualPaneFocus.current
    val actionInteraction = remember { MutableInteractionSource() }
    val quickTarget = continueItem?.video ?: latestVideo

    DisposableEffect(focusCoordinator, quickTarget != null) {
        focusCoordinator?.hasEmptyDetailActionAttached = quickTarget != null
        onDispose { focusCoordinator?.hasEmptyDetailActionAttached = false }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (adaptiveSpec.isTv) Modifier else Modifier.statusBarsPadding())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 32.dp)
            .onFocusChanged { state ->
                if (state.hasFocus) {
                    focusCoordinator?.markZoneFocused(FocusZone.EMPTY_DETAIL)
                }
            }
            .focusGroup()
            .testTag("empty_detail_pane"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_midnight_study_banner_1797258194303),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
            )

            Text(
                text = stringResource(R.string.detail_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.detail_empty_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (quickTarget != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { onSelectVideo(quickTarget.videoId) },
                    interactionSource = actionInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(adaptiveSpec.minInteractiveSize)
                        .then(
                            if (focusCoordinator != null) {
                                Modifier.focusRequester(focusCoordinator.emptyDetailActionRequester)
                            } else {
                                Modifier
                            }
                        )
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyDown &&
                                keyEvent.key == Key.DirectionLeft &&
                                onRequestReturnToList != null
                            ) {
                                onRequestReturnToList()
                                true
                            } else {
                                false
                            }
                        }
                        .focusProperties {
                            right = FocusRequester.Cancel
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                        }
                        .adaptiveFocusRing(RoundedCornerShape(16.dp), actionInteraction)
                        .testTag("empty_detail_quick_play_button")
                ) {
                    Icon(
                        imageVector = if (continueItem != null) Icons.Outlined.Headphones else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (continueItem != null) R.string.detail_resume_latest else R.string.detail_play_latest
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficialYouTubePlayerBox(
    onPlayerReady: (YouTubePlayer) -> Unit,
    onSecondChanged: (Int) -> Unit,
    onDurationKnown: (Int) -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    onError: () -> Unit,
    onReleased: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val adaptiveSpec = LocalAdaptiveSpec.current
    val playerViewHolder = remember { mutableStateOf<YouTubePlayerView?>(null) }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            playerViewHolder.value?.let { view ->
                lifecycleOwner.lifecycle.removeObserver(view)
                view.release()
            }
            playerViewHolder.value = null
            onReleased()
        }
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .testTag("official_youtube_player")
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                YouTubePlayerView(ctx).apply {
                    // On Android TV, block WebView descendants from hijacking D-pad focus so
                    // our native Compose controls & chapters retain 100% deterministic navigation.
                    if (adaptiveSpec.isTv) {
                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                        isFocusable = false
                        isFocusableInTouchMode = false
                    }
                    enableAutomaticInitialization = false
                    lifecycleOwner.lifecycle.addObserver(this)

                    val options = IFramePlayerOptions.Builder(ctx)
                        .controls(1)
                        .rel(0)
                        .build()

                    initialize(
                        object : AbstractYouTubePlayerListener() {
                            override fun onReady(youTubePlayer: YouTubePlayer) {
                                onPlayerReady(youTubePlayer)
                            }

                            override fun onCurrentSecond(
                                youTubePlayer: YouTubePlayer,
                                second: Float
                            ) {
                                onSecondChanged(second.toInt())
                            }

                            override fun onVideoDuration(
                                youTubePlayer: YouTubePlayer,
                                duration: Float
                            ) {
                                onDurationKnown(duration.toInt())
                            }

                            override fun onStateChange(
                                youTubePlayer: YouTubePlayer,
                                state: PlayerConstants.PlayerState
                            ) {
                                when (state) {
                                    PlayerConstants.PlayerState.PLAYING -> onPlayingChanged(true)
                                    PlayerConstants.PlayerState.PAUSED,
                                    PlayerConstants.PlayerState.ENDED -> onPlayingChanged(false)
                                    else -> Unit
                                }
                            }

                            override fun onError(
                                youTubePlayer: YouTubePlayer,
                                error: PlayerConstants.PlayerError
                            ) {
                                onError()
                            }
                        },
                        options
                    )
                    playerViewHolder.value = this
                }
            },
            update = { view ->
                if (adaptiveSpec.isTv) {
                    view.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    view.isFocusable = false
                    view.isFocusableInTouchMode = false
                }
            }
        )
    }
}

/**
 * Deterministic D-pad controls bar:
 * - Row 1 (Playback): [Play/Pause (entry point)] -> [-15s] -> [+15s] -> (optional [PrevCh] -> [NextCh])
 * - Row 2 (Bedtime actions, or inline on wide screens): [Sleep Timer] -> (optional [Bookmark])
 *
 * Focus rules:
 * - Left from leftmost button of either row returns directly to the selected book in Left List.
 * - Up from Row 1 stays on Row 1 (never leaks into YouTube WebView).
 * - Down from Row 1 enters Row 2 (or Chapters when single row); Down from Row 2 enters Chapters.
 */
@Composable
private fun BedtimeControlsBar(
    isPlaying: Boolean,
    isBookmarked: Boolean,
    hasChapters: Boolean,
    hasAnyChapters: Boolean,
    showBookmarkButton: Boolean,
    sleepTimerRemainingSeconds: Int?,
    onPlayPause: () -> Unit,
    onRewind15: () -> Unit,
    onForward15: () -> Unit,
    onPreviousChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onSleepTimerClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onControlsFocused: (() -> Unit)? = null,
    onRequestReturnToList: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val focusCoordinator = LocalDualPaneFocus.current

    val playRequester = focusCoordinator?.playerPrimaryControlRequester ?: remember { FocusRequester() }
    val sleepTimerRequester = focusCoordinator?.playerSleepTimerRequester ?: remember { FocusRequester() }
    val rewindRequester = remember { FocusRequester() }
    val forwardRequester = remember { FocusRequester() }
    val prevChapterRequester = remember { FocusRequester() }
    val nextChapterRequester = remember { FocusRequester() }
    val bookmarkRequester = remember { FocusRequester() }

    val playInteraction = remember { MutableInteractionSource() }
    val rewindInteraction = remember { MutableInteractionSource() }
    val forwardInteraction = remember { MutableInteractionSource() }
    val prevChapterInteraction = remember { MutableInteractionSource() }
    val nextChapterInteraction = remember { MutableInteractionSource() }
    val timerInteraction = remember { MutableInteractionSource() }
    val bookmarkInteraction = remember { MutableInteractionSource() }

    DisposableEffect(focusCoordinator) {
        focusCoordinator?.hasPlayerControlsAttached = true
        onDispose { focusCoordinator?.hasPlayerControlsAttached = false }
    }

    val notifyControlsFocused: () -> Unit = {
        focusCoordinator?.markZoneFocused(FocusZone.PLAYER_CONTROLS)
        onControlsFocused?.invoke()
    }

    val handleReturnLeftModifier = Modifier.onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type == KeyEventType.KeyDown &&
            keyEvent.key == Key.DirectionLeft &&
            adaptiveSpec.showTwoPane &&
            onRequestReturnToList != null
        ) {
            onRequestReturnToList()
            true
        } else {
            false
        }
    }

    val chaptersDownTarget: FocusRequester = if (hasAnyChapters && focusCoordinator != null) {
        focusCoordinator.chaptersEntryRequester
    } else {
        FocusRequester.Cancel
    }

    val buttonSize = if (adaptiveSpec.isTv) 56.dp else 50.dp
    val playSize = if (adaptiveSpec.isTv) 60.dp else 54.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                if (state.hasFocus) {
                    focusCoordinator?.markZoneFocused(FocusZone.PLAYER_CONTROLS)
                }
            }
            .focusGroup(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Primary Playback Controls (Play/Pause leftmost so Right from list lands here, Left returns to list!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Surface(
                    onClick = onPlayPause,
                    interactionSource = playInteraction,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(playSize)
                        .focusRequester(playRequester)
                        .then(handleReturnLeftModifier)
                        .focusProperties {
                            right = rewindRequester
                            up = FocusRequester.Cancel
                            down = sleepTimerRequester
                        }
                        .adaptiveFocusRing(CircleShape, playInteraction, onFocused = notifyControlsFocused)
                        .testTag("player_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.player_pause else R.string.player_play
                            ),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onRewind15,
                    interactionSource = rewindInteraction,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .size(buttonSize)
                        .focusRequester(rewindRequester)
                        .focusProperties {
                            left = playRequester
                            right = forwardRequester
                            up = FocusRequester.Cancel
                            down = sleepTimerRequester
                        }
                        .adaptiveFocusRing(CircleShape, rewindInteraction, onFocused = notifyControlsFocused)
                        .testTag("player_rewind_15_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay10,
                        contentDescription = stringResource(R.string.player_rewind_15),
                        modifier = Modifier.size(24.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = onForward15,
                    interactionSource = forwardInteraction,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .size(buttonSize)
                        .focusRequester(forwardRequester)
                        .focusProperties {
                            left = rewindRequester
                            right = if (hasChapters) prevChapterRequester else FocusRequester.Cancel
                            up = FocusRequester.Cancel
                            down = if (showBookmarkButton) bookmarkRequester else sleepTimerRequester
                        }
                        .adaptiveFocusRing(CircleShape, forwardInteraction, onFocused = notifyControlsFocused)
                        .testTag("player_forward_15_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Forward10,
                        contentDescription = stringResource(R.string.player_forward_15),
                        modifier = Modifier.size(24.dp)
                    )
                }

                if (hasChapters) {
                    FilledTonalIconButton(
                        onClick = onPreviousChapter,
                        interactionSource = prevChapterInteraction,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(buttonSize)
                            .focusRequester(prevChapterRequester)
                            .focusProperties {
                                left = forwardRequester
                                right = nextChapterRequester
                                up = FocusRequester.Cancel
                                down = if (showBookmarkButton) bookmarkRequester else sleepTimerRequester
                            }
                            .adaptiveFocusRing(CircleShape, prevChapterInteraction, onFocused = notifyControlsFocused)
                            .testTag("player_prev_chapter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SkipPrevious,
                            contentDescription = stringResource(R.string.player_prev_chapter),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = onNextChapter,
                        interactionSource = nextChapterInteraction,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(buttonSize)
                            .focusRequester(nextChapterRequester)
                            .focusProperties {
                                left = prevChapterRequester
                                right = FocusRequester.Cancel
                                up = FocusRequester.Cancel
                                down = if (showBookmarkButton) bookmarkRequester else sleepTimerRequester
                            }
                            .adaptiveFocusRing(CircleShape, nextChapterInteraction, onFocused = notifyControlsFocused)
                            .testTag("player_next_chapter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SkipNext,
                            contentDescription = stringResource(R.string.player_next_chapter),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Row 2: Bedtime Quick Actions (Sleep Timer & Bookmark)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onSleepTimerClick,
                    interactionSource = timerInteraction,
                    shape = RoundedCornerShape(14.dp),
                    color = if (sleepTimerRemainingSeconds != null) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonSize)
                        .focusRequester(sleepTimerRequester)
                        .then(handleReturnLeftModifier)
                        .focusProperties {
                            right = if (showBookmarkButton) bookmarkRequester else FocusRequester.Cancel
                            up = playRequester
                            down = chaptersDownTarget
                        }
                        .adaptiveFocusRing(RoundedCornerShape(14.dp), timerInteraction, onFocused = notifyControlsFocused)
                        .testTag("player_controls_sleep_timer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = stringResource(R.string.player_sleep_timer),
                            tint = if (sleepTimerRemainingSeconds != null) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sleepTimerRemainingSeconds != null) {
                                Formatters.formatTime(sleepTimerRemainingSeconds)
                            } else {
                                stringResource(R.string.player_sleep_timer)
                            },
                            style = if (sleepTimerRemainingSeconds != null) {
                                MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            color = if (sleepTimerRemainingSeconds != null) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showBookmarkButton) {
                    Surface(
                        onClick = onBookmarkClick,
                        interactionSource = bookmarkInteraction,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isBookmarked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(buttonSize)
                            .focusRequester(bookmarkRequester)
                            .focusProperties {
                                left = sleepTimerRequester
                                right = FocusRequester.Cancel
                                up = if (hasChapters) nextChapterRequester else forwardRequester
                                down = chaptersDownTarget
                            }
                            .adaptiveFocusRing(RoundedCornerShape(14.dp), bookmarkInteraction, onFocused = notifyControlsFocused)
                            .testTag("player_controls_bookmark_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (isBookmarked) R.string.player_bookmark_remove else R.string.player_bookmark_add
                                ),
                                tint = if (isBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isBookmarked) R.string.player_bookmarked_label else R.string.player_bookmark_add
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isBookmarked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChaptersHeaderRow(chaptersCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (chaptersCount > 0) {
                    Icons.Outlined.FormatListBulleted
                } else {
                    Icons.Outlined.Description
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(
                    if (chaptersCount > 0) {
                        R.string.player_chapters_title
                    } else {
                        R.string.player_no_chapters_title
                    }
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (chaptersCount > 0) {
            Text(
                text = stringResource(R.string.player_chapters_count_format, chaptersCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DescriptionFallbackCard(
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Text(
            text = description.ifBlank { stringResource(R.string.player_no_chapters_hint) },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ChaptersAndDescriptionSection(
    uiState: PlayerUiState,
    onChapterClick: (Chapter) -> Unit,
    onRequestReturnToList: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val focusCoordinator = LocalDualPaneFocus.current
    val chapters = uiState.video?.chapters.orEmpty()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val scrollChapterIntoSafeView: (Int) -> Unit = { idx ->
        coroutineScope.launch {
            val layoutInfo = listState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
            val safeMargin = 24
            if (visible == null ||
                visible.offset < safeMargin ||
                visible.offset + visible.size > layoutInfo.viewportEndOffset - safeMargin
            ) {
                listState.animateScrollToItem(index = idx, scrollOffset = -safeMargin)
            }
        }
    }

    Column(
        modifier = modifier.onFocusChanged { state ->
            if (state.hasFocus) {
                focusCoordinator?.markZoneFocused(FocusZone.CHAPTERS)
            }
        }
    ) {
        ChaptersHeaderRow(chaptersCount = chapters.size)

        if (chapters.isNotEmpty()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (focusCoordinator != null) {
                            Modifier.focusRestorer(
                                onRestoreFailed = { focusCoordinator.chaptersEntryRequester }
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("player_chapters_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    items = chapters,
                    key = { _, chapter -> "${chapter.index}_${chapter.startSeconds}" }
                ) { index, chapter ->
                    val isActive = index == uiState.activeChapterIndex
                    val isFirst = index == 0
                    val isLast = index == chapters.lastIndex

                    ChapterRowCard(
                        chapter = chapter,
                        isActive = isActive,
                        onFocused = {
                            focusCoordinator?.markZoneFocused(FocusZone.CHAPTERS)
                            scrollChapterIntoSafeView(index)
                        },
                        onClick = { onChapterClick(chapter) },
                        modifier = Modifier
                            .then(
                                if (focusCoordinator != null && isFirst) {
                                    Modifier.focusRequester(focusCoordinator.chaptersEntryRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (focusCoordinator != null && isActive) {
                                    Modifier.focusRequester(focusCoordinator.activeChapterRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown &&
                                    keyEvent.key == Key.DirectionLeft &&
                                    adaptiveSpec.showTwoPane &&
                                    onRequestReturnToList != null
                                ) {
                                    onRequestReturnToList()
                                    true
                                } else {
                                    false
                                }
                            }
                            .focusProperties {
                                if (isFirst && focusCoordinator != null) {
                                    up = focusCoordinator.playerSleepTimerRequester
                                }
                                if (isLast) {
                                    down = FocusRequester.Cancel
                                }
                                right = FocusRequester.Cancel
                            }
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                DescriptionFallbackCard(description = uiState.video?.description.orEmpty())
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChapterRowCard(
    chapter: Chapter,
    isActive: Boolean,
    onClick: () -> Unit,
    onFocused: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val cardShape = MaterialTheme.shapes.medium

    Card(
        modifier = modifier
            .fillMaxWidth()
            .adaptiveInteractiveCard(
                shape = cardShape,
                onClick = onClick,
                selected = isActive,
                onFocused = onFocused
            )
            .testTag("chapter_item_${chapter.index}"),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = adaptiveSpec.minInteractiveSize)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = Formatters.formatTime(chapter.startSeconds),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Text(
                text = chapter.title,
                style = if (adaptiveSpec.isTv) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                color = if (isActive) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f)
            )

            if (isActive) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerBottomSheet(
    selectedMinutes: Int?,
    remainingSeconds: Int?,
    onSelectMinutes: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cancelInteraction = remember { MutableInteractionSource() }
    val optionRequesters = remember { SLEEP_TIMER_PRESETS.associateWith { FocusRequester() } }

    // Automatically focus the selected or first timer preset when opened on TV / keyboard
    LaunchedEffect(Unit) {
        withFrameNanos { }
        val targetMin = selectedMinutes ?: SLEEP_TIMER_PRESETS.first()
        optionRequesters[targetMin]?.safeRequestFocus()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("sleep_timer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.player_sleep_timer_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.player_sleep_timer_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (remainingSeconds != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.player_sleep_timer_remaining,
                            Formatters.formatTime(remainingSeconds)
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SLEEP_TIMER_PRESETS.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowOptions.forEach { minutes ->
                            val isSelected = selectedMinutes == minutes
                            val optionShape = MaterialTheme.shapes.medium
                            val requester = optionRequesters[minutes] ?: FocusRequester.Default
                            Surface(
                                shape = optionShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (adaptiveSpec.isTv) 70.dp else 64.dp)
                                    .focusRequester(requester)
                                    .adaptiveInteractiveCard(
                                        shape = optionShape,
                                        onClick = { onSelectMinutes(minutes) },
                                        selected = isSelected
                                    )
                                    .testTag("sleep_timer_option_${minutes}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.player_minute_option, minutes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (remainingSeconds != null) {
                Button(
                    onClick = onCancelTimer,
                    interactionSource = cancelInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(adaptiveSpec.minInteractiveSize)
                        .adaptiveFocusRing(MaterialTheme.shapes.medium, cancelInteraction)
                        .testTag("sleep_timer_cancel_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TimerOff,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.player_sleep_timer_off),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
