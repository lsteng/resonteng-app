package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.repository.VideoRepository
import com.example.ui.adaptive.AdaptiveLayoutSpec
import com.example.ui.adaptive.FocusZone
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.adaptive.LocalDualPaneFocus
import com.example.ui.adaptive.rememberAdaptiveLayoutSpec
import com.example.ui.adaptive.rememberDualPaneFocusCoordinator
import com.example.ui.components.adaptiveFocusRing
import com.example.ui.screens.BooklistScreen
import com.example.ui.screens.EmptyDetailPane
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.viewmodel.BooklistViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Headphones,
        unselectedIcon = Icons.Outlined.Headphones,
        testTag = "nav_home_tab"
    ),
    BOOKLIST(
        labelRes = R.string.nav_booklist,
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        testTag = "nav_booklist_tab"
    )
}

@Composable
fun ResonTengApp(
    repository: VideoRepository
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusCoordinator = rememberDualPaneFocusCoordinator()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(repository)
    )
    val booklistViewModel: BooklistViewModel = viewModel(
        factory = BooklistViewModel.Factory(repository)
    )
    val playerViewModel: PlayerViewModel = viewModel(
        factory = PlayerViewModel.Factory(repository)
    )

    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()

    // Hoisted across rotations, fold/unfold, split-screen, and window resizing
    var activeTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var selectedVideoId by rememberSaveable { mutableStateOf<String?>(null) }
    var isSinglePaneDetailOpen by rememberSaveable { mutableStateOf(false) }

    var hasAppliedInitialListFocus by remember { mutableStateOf(false) }
    var hasAppliedFallbackFocus by remember { mutableStateOf(false) }
    var tabSwitchFocusRequestId by remember { mutableIntStateOf(0) }

    val homeListState = rememberLazyListState()
    val booklistListState = rememberLazyListState()

    val latestReturnToList by rememberUpdatedState(newValue = {
        focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)
        Unit
    })

    // Ensure restored videoId syncs into PlayerViewModel if recreated after process death
    LaunchedEffect(selectedVideoId) {
        val id = selectedVideoId
        if (!id.isNullOrBlank()) {
            playerViewModel.selectVideo(id, autoPlay = false)
        }
    }

    val openEpisode: (String) -> Unit = { videoId ->
        selectedVideoId = videoId
        isSinglePaneDetailOpen = true
        playerViewModel.selectVideo(videoId, autoPlay = true)
    }

    val showBookmarkSnackbar: (Boolean) -> Unit = { added ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = context.getString(
                    if (added) R.string.booklist_added_snackbar else R.string.booklist_removed_snackbar
                ),
                duration = SnackbarDuration.Short
            )
        }
    }

    // movableContentOf preserves the exact YouTubePlayerView instance when transitioning
    // between Compact single-pane and Medium/Expanded dual-pane (fold/unfold, resize, rotate)
    val movablePlayerPane = remember(playerViewModel) {
        movableContentOf<Boolean> { showBackButton ->
            PlayerScreen(
                viewModel = playerViewModel,
                showBackButton = showBackButton,
                onBackClick = { isSinglePaneDetailOpen = false },
                onBookmarkToggled = showBookmarkSnackbar,
                onRequestReturnToList = { latestReturnToList() }
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val adaptiveSpec = rememberAdaptiveLayoutSpec(
            availableWidth = maxWidth,
            availableHeight = maxHeight
        )

        // Auto-focus first (or previously selected) book on TV / dual-pane launch once content renders
        LaunchedEffect(
            adaptiveSpec.showTwoPane,
            homeUiState.isInitialLoading,
            homeUiState.displayedVideos.isNotEmpty(),
            homeUiState.isMissingApiKey,
            homeUiState.errorMessage != null
        ) {
            if (!adaptiveSpec.showTwoPane) return@LaunchedEffect
            if (!hasAppliedInitialListFocus && homeUiState.displayedVideos.isNotEmpty()) {
                withFrameNanos { }
                withFrameNanos { }
                if (focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)) {
                    hasAppliedInitialListFocus = true
                }
            } else if (!hasAppliedInitialListFocus && !hasAppliedFallbackFocus && !homeUiState.isInitialLoading) {
                withFrameNanos { }
                withFrameNanos { }
                if (focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)) {
                    hasAppliedFallbackFocus = true
                }
            }
        }

        // After switching tabs in dual-pane mode, land focus on the new tab's first/selected interactive item
        LaunchedEffect(tabSwitchFocusRequestId, activeTab, adaptiveSpec.showTwoPane) {
            if (tabSwitchFocusRequestId > 0 && adaptiveSpec.showTwoPane) {
                withFrameNanos { }
                withFrameNanos { }
                focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)
            }
        }

        // Compact single-pane Back handling (unchanged mobile touch UX)
        BackHandler(enabled = !adaptiveSpec.showTwoPane && isSinglePaneDetailOpen) {
            playerViewModel.persistCurrentProgress()
            isSinglePaneDetailOpen = false
        }
        BackHandler(enabled = !adaptiveSpec.showTwoPane && !isSinglePaneDetailOpen && activeTab == AppTab.BOOKLIST) {
            activeTab = AppTab.HOME
        }

        // Dual-pane / Android TV hierarchical Back handling:
        // Chapters -> Player Controls -> Left List (selected book) -> Home Tab -> Exit App
        BackHandler(enabled = adaptiveSpec.showTwoPane && focusCoordinator.activeZone != FocusZone.LEFT_LIST) {
            when (focusCoordinator.activeZone) {
                FocusZone.CHAPTERS -> {
                    if (!focusCoordinator.requestPlayerControlsFocus()) {
                        focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)
                    }
                }

                FocusZone.PLAYER_CONTROLS,
                FocusZone.EMPTY_DETAIL,
                FocusZone.NAV_RAIL -> {
                    focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)
                }

                FocusZone.LEFT_LIST -> Unit
            }
        }
        BackHandler(
            enabled = adaptiveSpec.showTwoPane &&
                focusCoordinator.activeZone == FocusZone.LEFT_LIST &&
                activeTab == AppTab.BOOKLIST
        ) {
            activeTab = AppTab.HOME
            tabSwitchFocusRequestId++
        }

        CompositionLocalProvider(
            LocalAdaptiveSpec provides adaptiveSpec,
            LocalDualPaneFocus provides focusCoordinator
        ) {
            AdaptiveShellScaffold(
                adaptiveSpec = adaptiveSpec,
                activeTab = activeTab,
                onTabSelected = { tab ->
                    activeTab = tab
                    if (!adaptiveSpec.showTwoPane) {
                        isSinglePaneDetailOpen = false
                    } else {
                        tabSwitchFocusRequestId++
                    }
                },
                isDetailShowingInSinglePane = !adaptiveSpec.showTwoPane && isSinglePaneDetailOpen && selectedVideoId != null,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                listPane = {
                    when (activeTab) {
                        AppTab.HOME -> HomeScreen(
                            viewModel = homeViewModel,
                            selectedVideoId = selectedVideoId,
                            listState = homeListState,
                            onVideoClick = openEpisode,
                            onBookmarkToggled = { _, added -> showBookmarkSnackbar(added) }
                        )

                        AppTab.BOOKLIST -> BooklistScreen(
                            viewModel = booklistViewModel,
                            selectedVideoId = selectedVideoId,
                            listState = booklistListState,
                            onVideoClick = openEpisode,
                            onBookmarkRemoved = { removedVideo ->
                                coroutineScope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = context.getString(R.string.booklist_removed_snackbar),
                                        actionLabel = context.getString(R.string.booklist_undo),
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        booklistViewModel.restoreBookmark(removedVideo)
                                    }
                                }
                            }
                        )
                    }
                },
                detailPane = { showBackButton ->
                    if (selectedVideoId != null) {
                        movablePlayerPane(showBackButton)
                    } else {
                        EmptyDetailPane(
                            continueItem = homeUiState.continueListening.firstOrNull(),
                            latestVideo = homeUiState.videos.firstOrNull(),
                            onSelectVideo = openEpisode,
                            onRequestReturnToList = { latestReturnToList() }
                        )
                    }
                }
            )
        }
    }
}

/**
 * Reusable stateless adaptive chrome supporting:
 * - Compact phones: bottom NavigationBar + single-pane list or full-screen player
 * - Narrow split-screen Medium windows: side NavigationRail + single-pane collapse
 * - Wide Medium / Expanded (foldables unfolded, tablets, Chromebooks, desktop): side NavigationRail + List-Detail two-pane
 * - Android TV: overscan-safe margins + D-pad-friendly NavigationRail + 16:9 List-Detail two-pane
 */
@Composable
fun AdaptiveShellScaffold(
    adaptiveSpec: AdaptiveLayoutSpec,
    activeTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    isDetailShowingInSinglePane: Boolean,
    snackbarHost: @Composable () -> Unit = {},
    listPane: @Composable () -> Unit,
    detailPane: @Composable (showBackButton: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusCoordinator = LocalDualPaneFocus.current
    val showBottomBar = !adaptiveSpec.useNavigationRail && !isDetailShowingInSinglePane
    val showRail = adaptiveSpec.useNavigationRail && (!isDetailShowingInSinglePane || adaptiveSpec.showTwoPane)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                horizontal = adaptiveSpec.overscanHorizontalPadding,
                vertical = adaptiveSpec.overscanVerticalPadding
            ),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = snackbarHost,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val itemInteraction = remember { MutableInteractionSource() }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onTabSelected(tab) },
                            interactionSource = itemInteraction,
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .adaptiveFocusRing(RoundedCornerShape(16.dp), itemInteraction)
                                .testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(if (adaptiveSpec.isTv) 96.dp else 80.dp)
                        .onFocusChanged { state ->
                            if (state.hasFocus) {
                                focusCoordinator?.markZoneFocused(FocusZone.NAV_RAIL)
                            }
                        }
                        .focusGroup()
                ) {
                    Spacer(modifier = Modifier.height(if (adaptiveSpec.isTv) 20.dp else 16.dp))
                    AppTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val isHomeTab = tab == AppTab.HOME
                        val railInteraction = remember { MutableInteractionSource() }
                        val tabRequester = focusCoordinator?.navTabRequester(isHomeTab)

                        NavigationRailItem(
                            selected = selected,
                            onClick = { onTabSelected(tab) },
                            interactionSource = railInteraction,
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(vertical = 6.dp)
                                .then(
                                    if (tabRequester != null) {
                                        Modifier.focusRequester(tabRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .onPreviewKeyEvent { keyEvent ->
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.key == Key.DirectionRight &&
                                        focusCoordinator != null
                                    ) {
                                        focusCoordinator.requestListFocus(isHomeTab = activeTab == AppTab.HOME)
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .focusProperties {
                                    left = FocusRequester.Cancel
                                    up = if (isHomeTab) {
                                        FocusRequester.Cancel
                                    } else {
                                        focusCoordinator?.navHomeRequester ?: FocusRequester.Default
                                    }
                                    down = if (isHomeTab) {
                                        focusCoordinator?.navBooklistRequester ?: FocusRequester.Default
                                    } else {
                                        FocusRequester.Cancel
                                    }
                                    right = focusCoordinator?.preferredListFocusRequester()
                                        ?: FocusRequester.Default
                                }
                                .adaptiveFocusRing(
                                    shape = RoundedCornerShape(16.dp),
                                    interactionSource = railInteraction,
                                    onFocused = { focusCoordinator?.markZoneFocused(FocusZone.NAV_RAIL) }
                                )
                                .testTag(tab.testTag)
                        )
                    }
                }
                VerticalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            }

            if (adaptiveSpec.showTwoPane) {
                // Dual-Pane List-Detail layout for Foldables (unfolded), Tablets, Chromebooks, and Android TV
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .weight(adaptiveSpec.listPaneWeight)
                            .fillMaxHeight()
                            .testTag("adaptive_list_pane")
                    ) {
                        listPane()
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    )
                    Box(
                        modifier = Modifier
                            .weight(adaptiveSpec.detailPaneWeight)
                            .fillMaxHeight()
                            .testTag("adaptive_detail_pane")
                    ) {
                        detailPane(false)
                    }
                }
            } else if (isDetailShowingInSinglePane) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("adaptive_single_detail_pane")
                ) {
                    detailPane(true)
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("adaptive_single_list_pane")
                ) {
                    listPane()
                }
            }
        }
    }
}
