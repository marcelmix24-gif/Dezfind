package com.example.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PlaylistItem
import com.example.ui.components.BrandHeader
import com.example.ui.components.PlaylistCard
import com.example.ui.components.PlaylistSkeletonCard
import com.example.ui.components.QuickSuggestionChips
import com.example.ui.components.SearchBarRow
import com.example.ui.components.StatusBanner
import com.example.ui.theme.LocalFindeezerColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FindeezerScreen(
    viewModel: FindeezerViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val extendedColors = LocalFindeezerColors.current

    val copiedSnackbarText = stringResource(R.string.snackbar_copied)
    val copyFailedText = stringResource(R.string.action_copy_failed)
    val openErrorText = stringResource(R.string.snackbar_open_error)

    val suggestions = listOf(
        stringResource(R.string.suggestion_salsa),
        stringResource(R.string.suggestion_study),
        stringResource(R.string.suggestion_rock),
        stringResource(R.string.suggestion_reggaeton),
        stringResource(R.string.suggestion_bachata),
        stringResource(R.string.suggestion_chill),
    )

    BackHandler(enabled = uiState.isSearchMode) {
        focusManager.clearFocus()
        viewModel.clearSearch()
    }

    val handleSearch: (String?) -> Unit = { overrideQuery ->
        focusManager.clearFocus()
        viewModel.submitSearch(overrideQuery)
        scope.launch { gridState.animateScrollToItem(0) }
    }

    val handleCopyLink: (PlaylistItem) -> Unit = { playlist ->
        val copied = copyToClipboard(context, playlist.title, playlist.link)
        if (copied) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.markLinkCopied(playlist.id)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = copiedSnackbarText,
                    duration = SnackbarDuration.Short,
                )
            }
        } else {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = copyFailedText,
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    val handleOpenTelegram: (PlaylistItem) -> Unit = { playlist ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(playlist.telegramBotUrl()))
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = openErrorText,
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    val activeSearchQuery = (uiState.searchState as? SearchUiState.Success)?.query
        ?: (uiState.searchState as? SearchUiState.Loading)?.query
        ?: (uiState.searchState as? SearchUiState.Empty)?.query
        ?: (uiState.searchState as? SearchUiState.Error)?.query

    val isRefreshingPopular = !uiState.isSearchMode &&
        (uiState.popularState as? PopularUiState.Success)?.isRefreshing == true

    val baseBackground = MaterialTheme.colorScheme.background

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(color = baseBackground)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(extendedColors.auraStart, extendedColors.auraEnd),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.95f,
                    ),
                )
            },
        containerColor = baseBackground.copy(alpha = 0f),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshingPopular,
                onRefresh = {
                    if (uiState.isSearchMode) {
                        viewModel.retrySearch()
                    } else {
                        viewModel.loadPopular(isRefresh = true)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
            ) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header + Search + Quick Chips
                    item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            BrandHeader()
                            Spacer(modifier = Modifier.height(16.dp))
                            SearchBarRow(
                                query = uiState.queryInput,
                                onQueryChanged = viewModel::onQueryChanged,
                                onSubmit = { handleSearch(null) },
                                onClear = {
                                    focusManager.clearFocus()
                                    if (uiState.isSearchMode) {
                                        viewModel.clearSearch()
                                    } else {
                                        viewModel.onQueryChanged("")
                                    }
                                },
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            QuickSuggestionChips(
                                suggestions = suggestions,
                                activeQuery = activeSearchQuery,
                                onSuggestionClick = { suggestion -> handleSearch(suggestion) },
                            )
                        }
                    }

                    // Section Title / Status
                    if (!uiState.isSearchMode) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "popular_header") {
                            PopularSectionHeader(
                                onRefresh = { viewModel.loadPopular(isRefresh = true) },
                            )
                        }

                        when (val popular = uiState.popularState) {
                            PopularUiState.Loading -> {
                                items(count = 6, key = { "pop_skel_$it" }) {
                                    PlaylistSkeletonCard()
                                }
                            }

                            PopularUiState.Empty -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "popular_empty") {
                                    StateMessageCard(
                                        icon = Icons.Rounded.LibraryMusic,
                                        message = stringResource(R.string.status_empty_popular),
                                        actionLabel = stringResource(R.string.action_retry),
                                        actionTestTag = "retry_popular_button",
                                        onAction = { viewModel.loadPopular() },
                                    )
                                }
                            }

                            PopularUiState.Error -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "popular_error") {
                                    StateMessageCard(
                                        icon = Icons.Rounded.CloudOff,
                                        message = stringResource(R.string.status_error_popular),
                                        actionLabel = stringResource(R.string.action_retry),
                                        actionTestTag = "retry_popular_button",
                                        onAction = { viewModel.loadPopular() },
                                        isError = true,
                                    )
                                }
                            }

                            is PopularUiState.Success -> {
                                items(
                                    items = popular.items,
                                    key = { "pop_${it.id}" },
                                ) { playlist ->
                                    PlaylistCard(
                                        playlist = playlist,
                                        isCopied = uiState.copiedPlaylistId == playlist.id,
                                        onOpenTelegram = handleOpenTelegram,
                                        onCopyLink = handleCopyLink,
                                    )
                                }
                                item(span = { GridItemSpan(maxLineSpan) }, key = "popular_hint") {
                                    StatusBanner(
                                        text = stringResource(R.string.status_idle_hint),
                                        modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "search_section_header") {
                            SearchSectionHeader(
                                onBackToPopular = {
                                    focusManager.clearFocus()
                                    viewModel.clearSearch()
                                },
                            )
                        }

                        when (val search = uiState.searchState) {
                            SearchUiState.Idle -> Unit

                            is SearchUiState.Loading -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "search_loading_status") {
                                    StatusBanner(text = stringResource(R.string.status_searching))
                                }
                                items(count = 6, key = { "srch_skel_$it" }) {
                                    PlaylistSkeletonCard()
                                }
                            }

                            is SearchUiState.Empty -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "search_empty") {
                                    StateMessageCard(
                                        icon = Icons.Rounded.SearchOff,
                                        message = stringResource(R.string.status_no_results, search.query),
                                        actionLabel = stringResource(R.string.back_to_popular),
                                        actionTestTag = "empty_back_popular_button",
                                        onAction = { viewModel.clearSearch() },
                                    )
                                }
                            }

                            is SearchUiState.Error -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "search_error") {
                                    StateMessageCard(
                                        icon = Icons.Rounded.CloudOff,
                                        message = stringResource(R.string.status_error_search),
                                        actionLabel = stringResource(R.string.action_retry),
                                        actionTestTag = "retry_search_button",
                                        onAction = { viewModel.retrySearch() },
                                        isError = true,
                                    )
                                }
                            }

                            is SearchUiState.Success -> {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "search_count") {
                                    StatusBanner(
                                        text = stringResource(
                                            R.string.status_results_count,
                                            search.total,
                                            search.query,
                                        ),
                                    )
                                }

                                items(
                                    items = search.items,
                                    key = { "srch_${it.id}" },
                                ) { playlist ->
                                    PlaylistCard(
                                        playlist = playlist,
                                        isCopied = uiState.copiedPlaylistId == playlist.id,
                                        onOpenTelegram = handleOpenTelegram,
                                        onCopyLink = handleCopyLink,
                                    )
                                }

                                if (search.loadMoreError) {
                                    item(span = { GridItemSpan(maxLineSpan) }, key = "load_more_error") {
                                        StatusBanner(
                                            text = stringResource(R.string.status_error_search),
                                            isError = true,
                                        )
                                    }
                                }

                                item(span = { GridItemSpan(maxLineSpan) }, key = "load_more_footer") {
                                    AnimatedVisibility(
                                        visible = search.hasMore || search.isLoadingMore || search.loadMoreError,
                                        enter = fadeIn(),
                                        exit = fadeOut(),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Button(
                                                onClick = { viewModel.loadMore() },
                                                enabled = !search.isLoadingMore,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .widthIn(min = 180.dp)
                                                    .testTag("load_more_button"),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                                ),
                                            ) {
                                                if (search.isLoadingMore) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        strokeWidth = 2.dp,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = stringResource(R.string.action_loading_more),
                                                        style = MaterialTheme.typography.labelLarge,
                                                    )
                                                } else {
                                                    Text(
                                                        text = stringResource(
                                                            if (search.loadMoreError) {
                                                                R.string.action_retry
                                                            } else {
                                                                R.string.action_load_more
                                                            },
                                                        ),
                                                        style = MaterialTheme.typography.labelLarge,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom breathing room for scrolling comfort
                    item(span = { GridItemSpan(maxLineSpan) }, key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PopularSectionHeader(
    onRefresh: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.section_popular_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.section_popular_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("refresh_popular_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.action_refresh_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SearchSectionHeader(
    onBackToPopular: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            IconButton(
                onClick = onBackToPopular,
                modifier = Modifier.testTag("back_to_popular_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.search_back_cd),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.section_results_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FilledTonalButton(
            onClick = onBackToPopular,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(
                text = stringResource(R.string.back_to_popular),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun StateMessageCard(
    icon: ImageVector,
    message: String,
    actionLabel: String,
    actionTestTag: String,
    onAction: () -> Unit,
    isError: Boolean = false,
) {
    val extendedColors = LocalFindeezerColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.25f) else extendedColors.hairline,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isError) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(actionTestTag),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String): Boolean {
    return try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        true
    } catch (_: Exception) {
        false
    }
}
