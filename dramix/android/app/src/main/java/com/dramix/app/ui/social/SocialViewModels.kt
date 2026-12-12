package com.dramix.app.ui.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.data.model.AppNotification
import com.dramix.app.data.model.CreatorSummary
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.WatchHistoryItem
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.ContentRepository
import com.dramix.app.data.repository.NotificationRepository
import com.dramix.app.data.repository.ProfileRepository
import com.dramix.app.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Generic "load a list" state used by several simple screens. */
data class ListState<T>(val loading: Boolean = true, val error: AppError? = null, val items: List<T> = emptyList())

// ---- following feed ----
data class FollowingState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val creators: List<CreatorSummary> = emptyList(),
    val series: List<Series> = emptyList(),
)

@HiltViewModel
class FollowingViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    private val content: ContentRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(FollowingState())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.series.isEmpty() && it.creators.isEmpty(), error = null) }
            val me = auth.currentUserId ?: return@launch
            val creators = profiles.following(me)
            creators.onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) }; return@launch }
            val list = creators.getOrThrow()
            content.seriesFromCreators(list.map { it.id })
                .onSuccess { series -> _state.update { it.copy(loading = false, creators = list, series = series) } }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }
}

// ---- notifications ----
@HiltViewModel
class NotificationsViewModel @Inject constructor(private val repo: NotificationRepository) : ViewModel() {
    private val _state = MutableStateFlow(ListState<AppNotification>())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.items.isEmpty(), error = null) }
            repo.list()
                .onSuccess { list ->
                    _state.update { it.copy(loading = false, items = list) }
                    if (list.any { !it.isRead }) repo.markAllRead()
                }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }
}

// ---- search ----
data class SearchState(
    val query: String = "",
    val searching: Boolean = false,
    val error: AppError? = null,
    val series: List<Series> = emptyList(),
    val creators: List<CreatorSummary> = emptyList(),
    val searched: Boolean = false,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(private val content: ContentRepository) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()
    private val queries = MutableStateFlow("")

    init {
        viewModelScope.launch {
            queries.debounce(350).distinctUntilChanged().collect { q -> search(q) }
        }
    }

    fun onQuery(q: String) {
        _state.update { it.copy(query = q) }
        queries.value = q.trim()
    }

    fun retry() = viewModelScope.launch { search(queries.value) }

    private suspend fun search(q: String) {
        if (q.length < 2) {
            _state.update { it.copy(series = emptyList(), creators = emptyList(), searched = false, searching = false, error = null) }
            return
        }
        _state.update { it.copy(searching = true, error = null) }
        val s = viewModelScope.async { content.searchSeries(q) }
        val c = viewModelScope.async { content.searchCreators(q) }
        val sr = s.await()
        val cr = c.await()
        val failure = sr.exceptionOrNull() ?: cr.exceptionOrNull()
        _state.update {
            if (failure != null) it.copy(searching = false, error = failure.appError)
            else it.copy(searching = false, searched = true, series = sr.getOrThrow(), creators = cr.getOrThrow())
        }
    }
}

// ---- saved & history ----
@HiltViewModel
class SavedViewModel @Inject constructor(private val social: SocialRepository) : ViewModel() {
    private val _state = MutableStateFlow(ListState<Series>())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.items.isEmpty(), error = null) }
            social.savedSeries()
                .onSuccess { list -> _state.update { it.copy(loading = false, items = list) } }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }
}

@HiltViewModel
class HistoryViewModel @Inject constructor(private val social: SocialRepository) : ViewModel() {
    private val _state = MutableStateFlow(ListState<WatchHistoryItem>())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.items.isEmpty(), error = null) }
            social.history()
                .onSuccess { list -> _state.update { it.copy(loading = false, items = list) } }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }

    fun clear() {
        viewModelScope.launch {
            social.clearHistory().onSuccess { _state.update { it.copy(items = emptyList()) } }
        }
    }
}
