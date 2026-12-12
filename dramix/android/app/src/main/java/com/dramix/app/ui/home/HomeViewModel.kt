package com.dramix.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.WatchHistoryItem
import com.dramix.app.data.repository.ContentRepository
import com.dramix.app.data.repository.Feed
import com.dramix.app.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: AppError? = null,
    val hero: List<Series> = emptyList(),
    val continueWatching: List<WatchHistoryItem> = emptyList(),
    val recommended: List<Series> = emptyList(),
    val popular: List<Series> = emptyList(),
    val newest: List<Series> = emptyList(),
    val mostViewed: List<Series> = emptyList(),
) {
    val isEmpty get() = popular.isEmpty() && newest.isEmpty() && mostViewed.isEmpty()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val content: ContentRepository,
    private val social: SocialRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init { load() }

    fun refresh() = load(refreshing = true)

    fun load(refreshing: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(loading = !refreshing && it.isEmpty, refreshing = refreshing, error = null) }
            val popular = async { content.feed(Feed.POPULAR) }
            val newest = async { content.feed(Feed.NEW) }
            val most = async { content.feed(Feed.MOST_VIEWED) }
            val recommended = async { content.feed(Feed.RECOMMENDED, limit = 12) }
            val history = async { social.history() }

            val p = popular.await()
            val n = newest.await()
            val m = most.await()
            // The three main rows are required; personal rows degrade silently.
            val failure = listOf(p, n, m).firstNotNullOfOrNull { it.exceptionOrNull() }
            if (failure != null) {
                _state.update { it.copy(loading = false, refreshing = false, error = failure.appError) }
                return@launch
            }
            val popularList = p.getOrThrow()
            _state.update {
                it.copy(
                    loading = false,
                    refreshing = false,
                    hero = popularList.take(5),
                    popular = popularList,
                    newest = n.getOrThrow(),
                    mostViewed = m.getOrThrow(),
                    recommended = recommended.await().getOrDefault(emptyList()),
                    continueWatching = history.await().getOrDefault(emptyList()).filter { h -> !h.completed }.take(10),
                )
            }
        }
    }
}
