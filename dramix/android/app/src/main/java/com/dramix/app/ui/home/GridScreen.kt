package com.dramix.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PosterCard
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.Series
import com.dramix.app.data.repository.ContentRepository
import com.dramix.app.data.repository.Feed
import com.dramix.app.ui.common.DramixTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GridState(
    val items: List<Series> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
)

/** Paginated grid for a category ("category" arg) or a discovery feed ("feed" arg). */
@HiltViewModel
class GridViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val content: ContentRepository,
) : ViewModel() {
    val category: Category? = handle.get<String>("category")?.let { c -> Category.entries.firstOrNull { it.apiValue == c } }
    val feed: Feed? = handle.get<String>("feed")?.let { f -> Feed.entries.firstOrNull { it.name == f } }

    private val _state = MutableStateFlow(GridState())
    val state = _state.asStateFlow()

    init { loadMore(reset = true) }

    fun loadMore(reset: Boolean = false) {
        val s = _state.value
        if (!reset && (s.loadingMore || s.endReached || s.loading)) return
        viewModelScope.launch {
            val offset = if (reset) 0L else s.items.size.toLong()
            _state.update { if (reset) GridState(loading = true) else it.copy(loadingMore = true) }
            val result = when {
                category != null -> content.byCategory(category, offset)
                feed != null -> content.feed(feed, offset)
                else -> Result.success(emptyList())
            }
            result.onSuccess { page ->
                _state.update {
                    it.copy(
                        items = (it.items + page).distinctBy { s -> s.id },
                        loading = false, loadingMore = false,
                        endReached = page.size < ContentRepository.PAGE || feed == Feed.RECOMMENDED,
                    )
                }
            }.onFailure { t -> _state.update { it.copy(loading = false, loadingMore = false, error = t.appError) } }
        }
    }
}

@Composable
fun GridScreen(onBack: () -> Unit, onSeries: (String) -> Unit, vm: GridViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val title = when {
        vm.category != null -> stringResource(vm.category.labelRes)
        vm.feed == Feed.POPULAR -> stringResource(R.string.home_trending)
        vm.feed == Feed.NEW -> stringResource(R.string.home_new_releases)
        vm.feed == Feed.MOST_VIEWED -> stringResource(R.string.home_most_watched)
        else -> stringResource(R.string.home_for_you)
    }
    val grid = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf { (grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= grid.layoutInfo.totalItemsCount - 6 }
    }
    LaunchedEffect(nearEnd) { if (nearEnd) vm.loadMore() }

    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(title, onBack) }) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null && s.items.isEmpty() -> ErrorState(s.error!!, onRetry = { vm.loadMore(reset = true) })
                s.items.isEmpty() -> EmptyState(Icons.Outlined.Theaters, stringResource(R.string.grid_empty_title), stringResource(R.string.grid_empty_message))
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    state = grid,
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(s.items, key = { it.id }) { PosterCard(it, { onSeries(it.id) }) }
                    if (s.loadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = DramixColors.Accent)
                            }
                        }
                    }
                }
            }
        }
    }
}
