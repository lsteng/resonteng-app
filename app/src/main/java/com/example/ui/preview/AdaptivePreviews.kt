package com.example.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.example.data.local.entity.PlaybackProgressEntity
import com.example.data.model.Chapter
import com.example.data.model.ContinueListeningItem
import com.example.data.model.VideoItem
import com.example.ui.adaptive.AdaptiveLayoutSpec
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.navigation.AdaptiveShellScaffold
import com.example.ui.navigation.AppTab
import com.example.ui.screens.HomeScreenContent
import com.example.ui.screens.PlayerScreenContent
import com.example.ui.theme.ResonTengTheme
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.PlayerUiState

private val previewChapters = listOf(
    Chapter(0, "開場：為什麼深夜特別容易思緒紛飛", 0, 135),
    Chapter(1, "第一章：建立溫和的睡前儀式感", 135, 340),
    Chapter(2, "第二章：放下控制，讓大腦慢慢降速", 340, 525),
    Chapter(3, "結語：今晚給自己的一句話", 525, 640)
)

private val previewVideos = listOf(
    VideoItem(
        videoId = "preview_ep_1",
        title = "《原子習慣》深夜導讀：每天進步 1% 的溫柔力量",
        description = "00:00 開場\n02:15 第一章\n05:40 第二章\n08:45 結語",
        thumbnailUrl = "",
        publishedAt = "2026-12-10T12:00:00Z",
        viewCount = 18_400,
        durationSeconds = 640,
        chapters = previewChapters
    ),
    VideoItem(
        videoId = "preview_ep_2",
        title = "《被討厭的勇氣》睡前說書：課題分離與內在平靜",
        description = "00:00 開場\n03:10 核心觀點\n07:20 實踐練習",
        thumbnailUrl = "",
        publishedAt = "2026-12-04T12:00:00Z",
        viewCount = 24_900,
        durationSeconds = 612,
        chapters = previewChapters.take(3)
    ),
    VideoItem(
        videoId = "preview_ep_3",
        title = "《深度工作力》：在分心時代找回專注與寧靜",
        description = "",
        thumbnailUrl = "",
        publishedAt = "2026-11-28T12:00:00Z",
        viewCount = 11_200,
        durationSeconds = 590,
        chapters = emptyList()
    )
)

private val previewHomeState = HomeUiState(
    videos = previewVideos,
    continueListening = listOf(
        ContinueListeningItem(
            video = previewVideos.first(),
            positionSeconds = 215,
            lastPlayedAt = 1_700_000_000_000L,
            isCompleted = false
        )
    ),
    bookmarkedIds = setOf("preview_ep_1"),
    progressMap = mapOf(
        "preview_ep_1" to PlaybackProgressEntity(
            videoId = "preview_ep_1",
            title = previewVideos.first().title,
            description = previewVideos.first().description,
            thumbnailUrl = "",
            publishedAt = previewVideos.first().publishedAt,
            viewCount = previewVideos.first().viewCount,
            durationSeconds = 640,
            positionSeconds = 215,
            lastPlayedAt = 1_700_000_000_000L,
            isCompleted = false
        )
    ),
    isInitialLoading = false
)

private val previewPlayerState = PlayerUiState(
    videoId = "preview_ep_1",
    video = previewVideos.first(),
    isLoading = false,
    initialResumeSeconds = 215,
    resumedFromSeconds = 215,
    currentSeconds = 215,
    durationSeconds = 640,
    isPlaying = true,
    isBookmarked = true,
    sleepTimerRemainingSeconds = 15 * 60 - 18,
    sleepTimerSelectedMinutes = 15
)

@Composable
private fun PreviewYouTubePlayerSurface(modifier: Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "YouTube 官方播放器預覽",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdaptivePreviewHost(
    widthSizeClass: WindowWidthSizeClass,
    heightSizeClass: WindowHeightSizeClass,
    widthDp: Dp,
    heightDp: Dp,
    isTv: Boolean = false,
    showDetailInSinglePane: Boolean = false
) {
    val spec = AdaptiveLayoutSpec(
        widthSizeClass = widthSizeClass,
        heightSizeClass = heightSizeClass,
        availableWidth = widthDp,
        availableHeight = heightDp,
        isTv = isTv
    )

    val focusCoordinator = com.example.ui.adaptive.rememberDualPaneFocusCoordinator()

    ResonTengTheme {
        CompositionLocalProvider(
            LocalAdaptiveSpec provides spec,
            com.example.ui.adaptive.LocalDualPaneFocus provides focusCoordinator
        ) {
            AdaptiveShellScaffold(
                adaptiveSpec = spec,
                activeTab = AppTab.HOME,
                onTabSelected = {},
                isDetailShowingInSinglePane = !spec.showTwoPane && showDetailInSinglePane,
                listPane = {
                    HomeScreenContent(
                        uiState = previewHomeState,
                        selectedVideoId = "preview_ep_1",
                        listState = rememberLazyListState(),
                        onRefresh = {},
                        onRetryInitial = {},
                        onSearchQueryChange = {},
                        onClearSearch = {},
                        onSubmitRemoteSearch = {},
                        onLoadMore = {},
                        onVideoClick = {},
                        onBookmarkClick = {}
                    )
                },
                detailPane = { showBackButton ->
                    PlayerScreenContent(
                        uiState = previewPlayerState,
                        showBackButton = showBackButton,
                        onBackClick = {},
                        onBookmarkClick = {},
                        onSleepTimerClick = {},
                        onRewind15 = {},
                        onPlayPause = {},
                        onForward15 = {},
                        onPreviousChapter = {},
                        onNextChapter = {},
                        onChapterClick = {},
                        onOpenInYouTube = {},
                        playerSlot = { PreviewYouTubePlayerSurface(it) }
                    )
                }
            )
        }
    }
}

@Preview(name = "Phone Compact - Home List", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun PreviewPhoneCompactHome() {
    AdaptivePreviewHost(
        widthSizeClass = WindowWidthSizeClass.COMPACT,
        heightSizeClass = WindowHeightSizeClass.EXPANDED,
        widthDp = 412.dp,
        heightDp = 915.dp,
        showDetailInSinglePane = false
    )
}

@Preview(name = "Phone Compact - Player & Chapters", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun PreviewPhoneCompactPlayer() {
    AdaptivePreviewHost(
        widthSizeClass = WindowWidthSizeClass.COMPACT,
        heightSizeClass = WindowHeightSizeClass.EXPANDED,
        widthDp = 412.dp,
        heightDp = 915.dp,
        showDetailInSinglePane = true
    )
}

@Preview(name = "Foldable Unfolded - Medium Dual Pane", widthDp = 740, heightDp = 840, showBackground = true)
@Composable
private fun PreviewFoldableMediumDualPane() {
    AdaptivePreviewHost(
        widthSizeClass = WindowWidthSizeClass.MEDIUM,
        heightSizeClass = WindowHeightSizeClass.MEDIUM,
        widthDp = 740.dp,
        heightDp = 840.dp
    )
}

@Preview(name = "Tablet / Chromebook - Expanded Dual Pane", widthDp = 1280, heightDp = 800, showBackground = true)
@Composable
private fun PreviewTabletExpandedDualPane() {
    AdaptivePreviewHost(
        widthSizeClass = WindowWidthSizeClass.EXPANDED,
        heightSizeClass = WindowHeightSizeClass.MEDIUM,
        widthDp = 1280.dp,
        heightDp = 800.dp
    )
}

@Preview(name = "Android TV 16:9 - Overscan Dual Pane", widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun PreviewAndroidTv16x9() {
    AdaptivePreviewHost(
        widthSizeClass = WindowWidthSizeClass.EXPANDED,
        heightSizeClass = WindowHeightSizeClass.MEDIUM,
        widthDp = 960.dp,
        heightDp = 540.dp,
        isTv = true
    )
}

@Preview(name = "Short Landscape Window - Scrollable", widthDp = 800, heightDp = 380, showBackground = true)
@Composable
private fun PreviewShortLandscapeWindow() {
    AdaptivePreviewHost(
        widthSizeClass = WindowWidthSizeClass.MEDIUM,
        heightSizeClass = WindowHeightSizeClass.COMPACT,
        widthDp = 800.dp,
        heightDp = 380.dp
    )
}
