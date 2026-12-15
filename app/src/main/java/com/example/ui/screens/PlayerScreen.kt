package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.adaptive.LocalAdaptiveSpec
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

private val SLEEP_TIMER_PRESETS = listOf(15, 30, 45, 60)

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    showBackButton: Boolean,
    onBackClick: () -> Unit,
    onBookmarkToggled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
            },
            onCancelTimer = {
                viewModel.cancelSleepTimer()
                showSleepTimerSheet = false
            },
            onDismiss = { showSleepTimerSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    onChapterClick: (Chapter) -> Unit,
    onOpenInYouTube: () -> Unit,
    playerSlot: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val backInteraction = remember { MutableInteractionSource() }
    val timerInteraction = remember { MutableInteractionSource() }
    val bookmarkInteraction = remember { MutableInteractionSource() }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusGroup(),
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
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isWideDetailPane = maxWidth >= 780.dp
                val isShortPane = maxHeight < 620.dp

                if (isWideDetailPane) {
                    // Very wide pane (standalone landscape or ultra-wide tablet/TV): player left, chapters right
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
                                .focusGroup()
                        ) {
                            PlayerHeroAndControlsBlock(
                                uiState = uiState,
                                maxPlayerHeight = (this@BoxWithConstraints.maxHeight * 0.56f).coerceIn(180.dp, 360.dp),
                                playerSlot = playerSlot,
                                onOpenInYouTube = onOpenInYouTube,
                                onRewind15 = onRewind15,
                                onPlayPause = onPlayPause,
                                onForward15 = onForward15,
                                onSleepTimerClick = onSleepTimerClick
                            )
                        }
                        ChaptersAndDescriptionSection(
                            uiState = uiState,
                            onChapterClick = onChapterClick,
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                        )
                    }
                } else if (isShortPane) {
                    // Short landscape / TV / split-screen vertical pane: entire pane scrolls smoothly in one LazyColumn
                    // so primary controls and chapters are NEVER pushed off-screen.
                    val chapters = uiState.video?.chapters.orEmpty()
                    val listState = rememberLazyListState()
                    val cappedPlayerHeight = (maxHeight * 0.44f).coerceIn(160.dp, 260.dp)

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
                                playerSlot = playerSlot,
                                onOpenInYouTube = onOpenInYouTube,
                                onRewind15 = onRewind15,
                                onPlayPause = onPlayPause,
                                onForward15 = onForward15,
                                onSleepTimerClick = onSleepTimerClick
                            )
                        }

                        item(key = "short_pane_chapters_header") {
                            Spacer(modifier = Modifier.height(10.dp))
                            ChaptersHeaderRow(chaptersCount = chapters.size)
                        }

                        if (chapters.isNotEmpty()) {
                            itemsIndexed(
                                items = chapters,
                                key = { _, chapter -> "short_${chapter.index}_${chapter.startSeconds}" }
                            ) { index, chapter ->
                                ChapterRowCard(
                                    chapter = chapter,
                                    isActive = index == uiState.activeChapterIndex,
                                    onClick = { onChapterClick(chapter) },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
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
                    // Tall vertical pane (compact phone portrait or tall dual-pane right side):
                    // Keep player + controls anchored cleanly above independently scrollable chapters.
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (adaptiveSpec.isTv) Modifier else Modifier.navigationBarsPadding())
                    ) {
                        PlayerHeroAndControlsBlock(
                            uiState = uiState,
                            maxPlayerHeight = 290.dp,
                            playerSlot = playerSlot,
                            onOpenInYouTube = onOpenInYouTube,
                            onRewind15 = onRewind15,
                            onPlayPause = onPlayPause,
                            onForward15 = onForward15,
                            onSleepTimerClick = onSleepTimerClick
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ChaptersAndDescriptionSection(
                            uiState = uiState,
                            onChapterClick = onChapterClick,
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
    playerSlot: @Composable (Modifier) -> Unit,
    onOpenInYouTube: () -> Unit,
    onRewind15: () -> Unit,
    onPlayPause: () -> Unit,
    onForward15: () -> Unit,
    onSleepTimerClick: () -> Unit
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val openYoutubeInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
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
            .padding(horizontal = 20.dp, vertical = 12.dp)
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

    BedtimeControlsRow(
        isPlaying = uiState.isPlaying,
        sleepTimerRemainingSeconds = uiState.sleepTimerRemainingSeconds,
        onRewind15 = onRewind15,
        onPlayPause = onPlayPause,
        onForward15 = onForward15,
        onSleepTimerClick = onSleepTimerClick,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}

@Composable
fun EmptyDetailPane(
    continueItem: ContinueListeningItem?,
    latestVideo: VideoItem?,
    onSelectVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val actionInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(if (adaptiveSpec.isTv) Modifier else Modifier.statusBarsPadding())
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 32.dp)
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

            val quickTarget = continueItem?.video ?: latestVideo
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
            }
        )
    }
}

@Composable
private fun BedtimeControlsRow(
    isPlaying: Boolean,
    sleepTimerRemainingSeconds: Int?,
    onRewind15: () -> Unit,
    onPlayPause: () -> Unit,
    onForward15: () -> Unit,
    onSleepTimerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val buttonSize = if (adaptiveSpec.isTv) 58.dp else 52.dp
    val playSize = if (adaptiveSpec.isTv) 64.dp else 58.dp
    val rewindInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val forwardInteraction = remember { MutableInteractionSource() }
    val timerInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .focusGroup(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FilledTonalIconButton(
                onClick = onRewind15,
                interactionSource = rewindInteraction,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .size(buttonSize)
                    .adaptiveFocusRing(CircleShape, rewindInteraction)
                    .testTag("player_rewind_15_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Replay10,
                    contentDescription = stringResource(R.string.player_rewind_15),
                    modifier = Modifier.size(26.dp)
                )
            }

            Surface(
                onClick = onPlayPause,
                interactionSource = playInteraction,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(playSize)
                    .adaptiveFocusRing(CircleShape, playInteraction)
                    .testTag("player_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.player_pause else R.string.player_play
                        ),
                        modifier = Modifier.size(32.dp)
                    )
                }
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
                    .adaptiveFocusRing(CircleShape, forwardInteraction)
                    .testTag("player_forward_15_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Forward10,
                    contentDescription = stringResource(R.string.player_forward_15),
                    modifier = Modifier.size(26.dp)
                )
            }

            Surface(
                onClick = onSleepTimerClick,
                interactionSource = timerInteraction,
                shape = RoundedCornerShape(16.dp),
                color = if (sleepTimerRemainingSeconds != null) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier
                    .height(buttonSize)
                    .adaptiveFocusRing(RoundedCornerShape(16.dp), timerInteraction)
                    .testTag("player_controls_sleep_timer_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Bedtime,
                        contentDescription = stringResource(R.string.player_sleep_timer),
                        tint = if (sleepTimerRemainingSeconds != null) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(22.dp)
                    )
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
                        maxLines = 1
                    )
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

@Composable
private fun ChaptersAndDescriptionSection(
    uiState: PlayerUiState,
    onChapterClick: (Chapter) -> Unit,
    modifier: Modifier = Modifier
) {
    val chapters = uiState.video?.chapters.orEmpty()
    val listState = rememberLazyListState()

    Column(modifier = modifier.focusGroup()) {
        ChaptersHeaderRow(chaptersCount = chapters.size)

        if (chapters.isNotEmpty()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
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
                    ChapterRowCard(
                        chapter = chapter,
                        isActive = isActive,
                        onClick = { onChapterClick(chapter) }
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
                selected = isActive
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
