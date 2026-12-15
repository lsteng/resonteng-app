package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.VideoItem
import com.example.ui.adaptive.FocusZone
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.adaptive.LocalDualPaneFocus
import com.example.ui.adaptive.safeRequestFocus
import com.example.ui.components.ContinueListeningCard
import com.example.ui.components.EpisodeCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MissingApiKeyCard
import com.example.ui.components.adaptiveFocusRing
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onVideoClick: (String) -> Unit,
    onBookmarkToggled: (VideoItem, Boolean) -> Unit,
    selectedVideoId: String? = null,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        selectedVideoId = selectedVideoId,
        listState = listState,
        onRefresh = { viewModel.refresh() },
        onRetryInitial = { viewModel.loadInitialVideos() },
        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
        onClearSearch = { viewModel.clearSearch() },
        onSubmitRemoteSearch = { viewModel.submitRemoteSearch() },
        onLoadMore = { viewModel.loadMore() },
        onVideoClick = onVideoClick,
        onBookmarkClick = { video ->
            viewModel.toggleBookmark(video) { nowBookmarked ->
                onBookmarkToggled(video, nowBookmarked)
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    selectedVideoId: String?,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onRetryInitial: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSubmitRemoteSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onVideoClick: (String) -> Unit,
    onBookmarkClick: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val focusCoordinator = LocalDualPaneFocus.current
    val coroutineScope = rememberCoroutineScope()
    val pullToRefreshState = rememberPullToRefreshState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val horizontalPad = if (adaptiveSpec.showTwoPane) 16.dp else 20.dp
    val clearInteraction = remember { MutableInteractionSource() }
    val remoteSearchInteraction = remember { MutableInteractionSource() }
    val loadMoreInteraction = remember { MutableInteractionSource() }
    val searchFieldRequester = remember { FocusRequester() }
    val continueRowState = rememberLazyListState()

    val showContinueSection = !uiState.isSearchActive && uiState.continueListening.isNotEmpty()
    val showMissingKey = uiState.isMissingApiKey
    val showErrorBanner = uiState.errorMessage != null && !uiState.isMissingApiKey
    val showInitialLoading = uiState.isInitialLoading && uiState.videos.isEmpty() && !uiState.isMissingApiKey
    val showEpisodesHeader = !uiState.isMissingApiKey && (uiState.displayedVideos.isNotEmpty() || uiState.isSearchActive)
    val showEmptySearch = uiState.isSearchActive && uiState.displayedVideos.isEmpty() && !uiState.isSearchingRemote && !uiState.isMissingApiKey

    // Compute exact LazyColumn index of the first episode card for reliable scroll-follows-focus
    val firstEpisodeLazyIndex = remember(
        showContinueSection,
        showMissingKey,
        showErrorBanner,
        showInitialLoading,
        showEpisodesHeader,
        showEmptySearch
    ) {
        var idx = 2 // hero_header (0) + search_bar (1)
        if (showContinueSection) idx++
        if (showMissingKey) idx++
        if (showErrorBanner) idx++
        if (showInitialLoading) idx++
        if (showEpisodesHeader) idx++
        if (showEmptySearch) idx++
        idx
    }

    val selectedEpisodeIndex = remember(uiState.displayedVideos, selectedVideoId) {
        if (selectedVideoId.isNullOrBlank()) -1
        else uiState.displayedVideos.indexOfFirst { it.videoId == selectedVideoId }
    }

    // Register scroll-and-focus callback so pressing Left/Back from Player ALWAYS lands on
    // the currently selected book even if it was scrolled outside the visible viewport.
    DisposableEffect(focusCoordinator, selectedEpisodeIndex, firstEpisodeLazyIndex, uiState.displayedVideos) {
        val scrollCallback: () -> Unit = {
            coroutineScope.launch {
                val targetEpisodeIdx = when {
                    selectedEpisodeIndex >= 0 -> selectedEpisodeIndex
                    uiState.displayedVideos.isNotEmpty() -> 0
                    else -> -1
                }
                if (targetEpisodeIdx >= 0) {
                    listState.animateScrollToItem(
                        index = firstEpisodeLazyIndex + targetEpisodeIdx,
                        scrollOffset = -32
                    )
                    withFrameNanos { }
                    if (selectedEpisodeIndex >= 0) {
                        focusCoordinator?.selectedListItemRequester?.safeRequestFocus()
                    } else {
                        focusCoordinator?.firstListItemRequester?.safeRequestFocus()
                    }
                } else if (focusCoordinator?.hasListFallbackAttached == true) {
                    focusCoordinator.listFallbackRequester.safeRequestFocus()
                } else {
                    focusCoordinator?.navTabRequester(isHome = true)?.safeRequestFocus()
                }
            }
        }
        if (focusCoordinator != null) {
            focusCoordinator.onScrollToSelectedListItem = scrollCallback
        }
        onDispose {
            if (focusCoordinator != null && focusCoordinator.onScrollToSelectedListItem === scrollCallback) {
                focusCoordinator.onScrollToSelectedListItem = null
            }
        }
    }

    val scrollLazyItemIntoSafeView: (Int) -> Unit = { lazyIndex ->
        coroutineScope.launch {
            val layoutInfo = listState.layoutInfo
            val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == lazyIndex }
            val topSafeMargin = 28
            val bottomSafeMargin = 28
            if (visibleItem == null ||
                visibleItem.offset < topSafeMargin ||
                visibleItem.offset + visibleItem.size > layoutInfo.viewportEndOffset - bottomSafeMargin
            ) {
                listState.animateScrollToItem(
                    index = lazyIndex,
                    scrollOffset = -topSafeMargin
                )
            }
        }
    }

    val navLeftTarget = focusCoordinator?.navTabRequester(isHome = true) ?: FocusRequester.Default
    val rightPaneTarget = focusCoordinator?.preferredRightPaneRequester() ?: FocusRequester.Default

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        state = pullToRefreshState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onFocusChanged { state ->
                if (state.hasFocus) {
                    focusCoordinator?.markZoneFocused(FocusZone.LEFT_LIST)
                }
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (adaptiveSpec.showTwoPane) {
                            Modifier
                        } else {
                            Modifier.widthIn(max = 760.dp)
                        }
                    )
                    .then(
                        if (focusCoordinator != null) {
                            Modifier
                                .focusRequester(focusCoordinator.listEntryRequester)
                                .focusRestorer(
                                    onRestoreFailed = { focusCoordinator.preferredListFocusRequester() }
                                )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("home_episode_list"),
                contentPadding = PaddingValues(bottom = 36.dp)
            ) {
                // 0: Midnight Study Hero Header
                item(key = "hero_header") {
                    MidnightStudyHeader(
                        compact = adaptiveSpec.showTwoPane || adaptiveSpec.isShortWindow,
                        isTv = adaptiveSpec.isTv
                    )
                }

                // 1: Search Bar (reachable by pressing Up from the list; Down returns cleanly to list)
                item(key = "search_bar") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad, vertical = 10.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFieldRequester)
                                .focusProperties {
                                    if (adaptiveSpec.useNavigationRail) {
                                        left = navLeftTarget
                                    }
                                    if (adaptiveSpec.showTwoPane && uiState.searchQuery.isEmpty()) {
                                        right = rightPaneTarget
                                    }
                                }
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.key == Key.DirectionDown &&
                                        focusCoordinator != null
                                    ) {
                                        if (focusCoordinator.hasFirstItemRequesterAttached) {
                                            focusCoordinator.firstListItemRequester.safeRequestFocus()
                                            true
                                        } else {
                                            false
                                        }
                                    } else {
                                        false
                                    }
                                }
                                .testTag("home_search_input"),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.home_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = onClearSearch,
                                        interactionSource = clearInteraction,
                                        modifier = Modifier
                                            .size(adaptiveSpec.minInteractiveSize)
                                            .adaptiveFocusRing(CircleShape, clearInteraction)
                                            .focusProperties {
                                                if (adaptiveSpec.showTwoPane) {
                                                    right = rightPaneTarget
                                                }
                                            }
                                            .testTag("home_search_clear_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.home_search_clear),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                cursorColor = MaterialTheme.colorScheme.primary
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    onSubmitRemoteSearch()
                                }
                            )
                        )

                        AnimatedVisibility(visible = uiState.isSearchActive && !uiState.isMissingApiKey) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.isSearchingRemote) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        keyboardController?.hide()
                                        onSubmitRemoteSearch()
                                    },
                                    enabled = !uiState.isSearchingRemote,
                                    interactionSource = remoteSearchInteraction,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(adaptiveSpec.minInteractiveSize)
                                        .adaptiveFocusRing(RoundedCornerShape(12.dp), remoteSearchInteraction)
                                        .focusProperties {
                                            if (adaptiveSpec.useNavigationRail) left = navLeftTarget
                                            if (adaptiveSpec.showTwoPane) right = rightPaneTarget
                                        }
                                        .testTag("home_remote_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.home_search_channel_button),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // Continue Listening Carousel
                if (showContinueSection) {
                    item(key = "continue_listening_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 14.dp)
                        ) {
                            SectionTitleRow(
                                title = stringResource(R.string.home_continue_listening),
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Headphones,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                modifier = Modifier.padding(horizontal = horizontalPad)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(
                                state = continueRowState,
                                contentPadding = PaddingValues(horizontal = horizontalPad),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .focusGroup()
                                    .focusRestorer()
                                    .testTag("continue_listening_row")
                            ) {
                                itemsIndexed(
                                    items = uiState.continueListening,
                                    key = { _, it -> "continue_${it.video.videoId}" }
                                ) { rowIdx, item ->
                                    val isFirst = rowIdx == 0
                                    val isLast = rowIdx == uiState.continueListening.lastIndex
                                    ContinueListeningCard(
                                        item = item,
                                        isSelected = adaptiveSpec.showTwoPane && selectedVideoId == item.video.videoId,
                                        onFocused = {
                                            scrollLazyItemIntoSafeView(2)
                                            coroutineScope.launch {
                                                continueRowState.animateScrollToItem(rowIdx)
                                            }
                                        },
                                        onClick = { onVideoClick(item.video.videoId) },
                                        modifier = Modifier.focusProperties {
                                            if (isFirst && adaptiveSpec.useNavigationRail) {
                                                left = navLeftTarget
                                            }
                                            if (isLast && adaptiveSpec.showTwoPane) {
                                                right = rightPaneTarget
                                            }
                                            up = searchFieldRequester
                                            if (focusCoordinator != null && focusCoordinator.hasFirstItemRequesterAttached) {
                                                down = focusCoordinator.firstListItemRequester
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // API Key Missing State
                if (showMissingKey) {
                    item(key = "missing_api_key") {
                        DisposableEffect(focusCoordinator) {
                            focusCoordinator?.hasListFallbackAttached = true
                            onDispose { focusCoordinator?.hasListFallbackAttached = false }
                        }
                        MissingApiKeyCard(
                            onRetry = onRetryInitial,
                            retryButtonModifier = Modifier
                                .then(
                                    if (focusCoordinator != null) {
                                        Modifier.focusRequester(focusCoordinator.listFallbackRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .focusProperties {
                                    if (adaptiveSpec.useNavigationRail) left = navLeftTarget
                                    if (adaptiveSpec.showTwoPane) right = rightPaneTarget
                                },
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 12.dp)
                        )
                    }
                }

                // Error Banner
                if (showErrorBanner) {
                    item(key = "error_banner") {
                        DisposableEffect(focusCoordinator) {
                            focusCoordinator?.hasListFallbackAttached = true
                            onDispose { focusCoordinator?.hasListFallbackAttached = false }
                        }
                        ErrorBannerCard(
                            message = uiState.errorMessage.orEmpty(),
                            onRetry = onRefresh,
                            retryButtonModifier = Modifier
                                .then(
                                    if (focusCoordinator != null) {
                                        Modifier.focusRequester(focusCoordinator.listFallbackRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .focusProperties {
                                    if (adaptiveSpec.useNavigationRail) left = navLeftTarget
                                    if (adaptiveSpec.showTwoPane) right = rightPaneTarget
                                },
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 10.dp)
                        )
                    }
                }

                // Initial Loading Indicator
                if (showInitialLoading) {
                    item(key = "initial_loading") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = stringResource(R.string.home_loading),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Section Header for Latest Episodes or Search Results
                if (showEpisodesHeader) {
                    item(key = "episodes_header") {
                        SectionTitleRow(
                            title = stringResource(
                                if (uiState.isSearchActive) R.string.home_search_results else R.string.home_latest_episodes
                            ),
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Bedtime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            modifier = Modifier.padding(
                                start = horizontalPad,
                                end = horizontalPad,
                                top = 10.dp,
                                bottom = 10.dp
                            )
                        )
                    }
                }

                // Empty Search Results
                if (showEmptySearch) {
                    item(key = "empty_search") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.home_no_search_results),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.home_no_search_results_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Episode Cards with deterministic D-pad Left/Right/Up/Down routing & scroll-follows-focus
                itemsIndexed(
                    items = uiState.displayedVideos,
                    key = { _, video -> video.videoId }
                ) { episodeIndex, video ->
                    val isFirstEpisode = episodeIndex == 0
                    val isSelectedEpisode = selectedVideoId == video.videoId
                    val isLastEpisode = episodeIndex == uiState.displayedVideos.lastIndex
                    val hasLoadMoreBelow = !uiState.isSearchActive && uiState.nextPageToken != null && !uiState.isMissingApiKey

                    if (isFirstEpisode) {
                        DisposableEffect(focusCoordinator, video.videoId) {
                            focusCoordinator?.hasFirstItemRequesterAttached = true
                            onDispose { focusCoordinator?.hasFirstItemRequesterAttached = false }
                        }
                    }
                    if (isSelectedEpisode) {
                        DisposableEffect(focusCoordinator, video.videoId) {
                            focusCoordinator?.hasSelectedItemRequesterAttached = true
                            onDispose { focusCoordinator?.hasSelectedItemRequesterAttached = false }
                        }
                    }

                    EpisodeCard(
                        video = video,
                        isBookmarked = uiState.bookmarkedIds.contains(video.videoId),
                        progress = uiState.progressMap[video.videoId],
                        isSelected = adaptiveSpec.showTwoPane && isSelectedEpisode,
                        compactHorizontal = adaptiveSpec.showTwoPane,
                        onFocused = { scrollLazyItemIntoSafeView(firstEpisodeLazyIndex + episodeIndex) },
                        onClick = { onVideoClick(video.videoId) },
                        onBookmarkClick = { onBookmarkClick(video) },
                        modifier = Modifier
                            .padding(
                                horizontal = horizontalPad,
                                vertical = if (adaptiveSpec.showTwoPane) 6.dp else 8.dp
                            )
                            .then(
                                if (focusCoordinator != null && isFirstEpisode) {
                                    Modifier.focusRequester(focusCoordinator.firstListItemRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (focusCoordinator != null && isSelectedEpisode) {
                                    Modifier.focusRequester(focusCoordinator.selectedListItemRequester)
                                } else {
                                    Modifier
                                }
                            )
                            .focusProperties {
                                if (adaptiveSpec.useNavigationRail) {
                                    left = navLeftTarget
                                }
                                if (adaptiveSpec.showTwoPane) {
                                    right = rightPaneTarget
                                }
                                if (isLastEpisode && !hasLoadMoreBelow) {
                                    down = FocusRequester.Cancel
                                }
                            }
                    )
                }

                // Load More Pagination Button
                if (!uiState.isSearchActive && uiState.nextPageToken != null && !uiState.isMissingApiKey) {
                    item(key = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.isLoadingMore) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    interactionSource = loadMoreInteraction,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(adaptiveSpec.minInteractiveSize)
                                        .adaptiveFocusRing(
                                            shape = RoundedCornerShape(14.dp),
                                            interactionSource = loadMoreInteraction,
                                            onFocused = {
                                                scrollLazyItemIntoSafeView(
                                                    firstEpisodeLazyIndex + uiState.displayedVideos.size
                                                )
                                            }
                                        )
                                        .focusProperties {
                                            if (adaptiveSpec.useNavigationRail) left = navLeftTarget
                                            if (adaptiveSpec.showTwoPane) right = rightPaneTarget
                                            down = FocusRequester.Cancel
                                        }
                                        .testTag("home_load_more_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_load_more),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MidnightStudyHeader(
    compact: Boolean,
    isTv: Boolean
) {
    val headerHeight = when {
        isTv -> 104.dp
        compact -> 114.dp
        else -> 176.dp
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(headerHeight)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_midnight_study_banner_1797258194303),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.68f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(if (isTv) Modifier else Modifier.statusBarsPadding())
                .padding(horizontal = if (compact) 16.dp else 20.dp, vertical = if (compact) 10.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "@resonteng",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (isTv) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = stringResource(R.string.tv_mode_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = if (compact && !isTv) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.displaySmall
                },
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionTitleRow(
    title: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        icon()
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
