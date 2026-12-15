package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.VideoItem
import com.example.ui.adaptive.LocalAdaptiveSpec
import com.example.ui.components.EpisodeCard
import com.example.ui.viewmodel.BooklistUiState
import com.example.ui.viewmodel.BooklistViewModel

@Composable
fun BooklistScreen(
    viewModel: BooklistViewModel,
    onVideoClick: (String) -> Unit,
    onBookmarkRemoved: (VideoItem) -> Unit,
    selectedVideoId: String? = null,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BooklistScreenContent(
        uiState = uiState,
        selectedVideoId = selectedVideoId,
        listState = listState,
        onVideoClick = onVideoClick,
        onRemoveBookmark = { video ->
            viewModel.removeBookmark(video.videoId)
            onBookmarkRemoved(video)
        },
        modifier = modifier
    )
}

@Composable
fun BooklistScreenContent(
    uiState: BooklistUiState,
    selectedVideoId: String?,
    listState: LazyListState,
    onVideoClick: (String) -> Unit,
    onRemoveBookmark: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptiveSpec = LocalAdaptiveSpec.current
    val horizontalPad = if (adaptiveSpec.showTwoPane) 16.dp else 20.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .focusGroup(),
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
                .then(if (adaptiveSpec.isTv) Modifier else Modifier.statusBarsPadding())
                .testTag("booklist_list"),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item(key = "booklist_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = horizontalPad,
                            end = horizontalPad,
                            top = if (adaptiveSpec.isShortWindow) 12.dp else 20.dp,
                            bottom = 12.dp
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.booklist_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (uiState.bookmarks.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.booklist_count_format,
                                        uiState.bookmarks.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.booklist_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.bookmarks.isEmpty()) {
                item(key = "booklist_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                            .testTag("booklist_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_bookshelf_1797258192833),
                            contentDescription = stringResource(R.string.booklist_empty_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .widthIn(max = 260.dp)
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(22.dp))
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.booklist_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.booklist_empty_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(
                    items = uiState.bookmarks,
                    key = { it.videoId }
                ) { video ->
                    EpisodeCard(
                        video = video,
                        isBookmarked = true,
                        progress = uiState.progressMap[video.videoId],
                        isSelected = adaptiveSpec.showTwoPane && selectedVideoId == video.videoId,
                        compactHorizontal = adaptiveSpec.showTwoPane,
                        onClick = { onVideoClick(video.videoId) },
                        onBookmarkClick = { onRemoveBookmark(video) },
                        modifier = Modifier.padding(
                            horizontal = horizontalPad,
                            vertical = if (adaptiveSpec.showTwoPane) 6.dp else 8.dp
                        )
                    )
                }
            }
        }
    }
}
