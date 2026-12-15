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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.components.ContinueListeningCard
import com.example.ui.components.EpisodeCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.MissingApiKeyCard
import com.example.ui.components.adaptiveFocusRing
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.HomeViewModel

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

@OptIn(ExperimentalMaterial3Api::class)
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
    val pullToRefreshState = rememberPullToRefreshState()
    val keyboardController = LocalSoftwareKeyboardController.current
    val horizontalPad = if (adaptiveSpec.showTwoPane) 16.dp else 20.dp
    val clearInteraction = remember { MutableInteractionSource() }
    val remoteSearchInteraction = remember { MutableInteractionSource() }
    val loadMoreInteraction = remember { MutableInteractionSource() }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        state = pullToRefreshState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .focusGroup()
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
                    .testTag("home_episode_list"),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                // Midnight Study Hero Header (compact on dual-pane / short landscape / TV)
                item(key = "hero_header") {
                    MidnightStudyHeader(
                        compact = adaptiveSpec.showTwoPane || adaptiveSpec.isShortWindow,
                        isTv = adaptiveSpec.isTv
                    )
                }

                // Search Bar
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
                                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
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

                // Continue Listening Carousel (Hidden when searching)
                if (!uiState.isSearchActive && uiState.continueListening.isNotEmpty()) {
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
                                contentPadding = PaddingValues(horizontal = horizontalPad),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.testTag("continue_listening_row")
                            ) {
                                items(
                                    items = uiState.continueListening,
                                    key = { "continue_${it.video.videoId}" }
                                ) { item ->
                                    ContinueListeningCard(
                                        item = item,
                                        isSelected = adaptiveSpec.showTwoPane && selectedVideoId == item.video.videoId,
                                        onClick = { onVideoClick(item.video.videoId) }
                                    )
                                }
                            }
                        }
                    }
                }

                // API Key Missing State
                if (uiState.isMissingApiKey) {
                    item(key = "missing_api_key") {
                        MissingApiKeyCard(
                            onRetry = onRetryInitial,
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 12.dp)
                        )
                    }
                }

                // Error Banner
                if (uiState.errorMessage != null && !uiState.isMissingApiKey) {
                    item(key = "error_banner") {
                        ErrorBannerCard(
                            message = uiState.errorMessage,
                            onRetry = onRefresh,
                            modifier = Modifier.padding(horizontal = horizontalPad, vertical = 10.dp)
                        )
                    }
                }

                // Initial Loading Indicator
                if (uiState.isInitialLoading && uiState.videos.isEmpty() && !uiState.isMissingApiKey) {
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
                if (!uiState.isMissingApiKey && (uiState.displayedVideos.isNotEmpty() || uiState.isSearchActive)) {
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
                if (uiState.isSearchActive && uiState.displayedVideos.isEmpty() && !uiState.isSearchingRemote && !uiState.isMissingApiKey) {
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

                // Episode Cards
                items(
                    items = uiState.displayedVideos,
                    key = { it.videoId }
                ) { video ->
                    EpisodeCard(
                        video = video,
                        isBookmarked = uiState.bookmarkedIds.contains(video.videoId),
                        progress = uiState.progressMap[video.videoId],
                        isSelected = adaptiveSpec.showTwoPane && selectedVideoId == video.videoId,
                        compactHorizontal = adaptiveSpec.showTwoPane,
                        onClick = { onVideoClick(video.videoId) },
                        onBookmarkClick = { onBookmarkClick(video) },
                        modifier = Modifier.padding(
                            horizontal = horizontalPad,
                            vertical = if (adaptiveSpec.showTwoPane) 6.dp else 8.dp
                        )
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
                                        .adaptiveFocusRing(RoundedCornerShape(14.dp), loadMoreInteraction)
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
        isTv -> 112.dp
        compact -> 118.dp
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
