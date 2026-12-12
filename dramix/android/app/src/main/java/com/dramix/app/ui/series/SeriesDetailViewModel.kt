package com.dramix.app.ui.series

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.WatchHistoryItem
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.ContentRepository
import com.dramix.app.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SeriesDetailState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val series: Series? = null,
    val episodes: List<Episode> = emptyList(),
    val saved: Boolean = false,
    val resume: WatchHistoryItem? = null,
    val isOwner: Boolean = false,
)

@HiltViewModel
class SeriesDetailViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val content: ContentRepository,
    private val social: SocialRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    val seriesId: String = checkNotNull(handle["seriesId"])
    private val _state = MutableStateFlow(SeriesDetailState())
    val state = _state.asStateFlow()
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val series = async { content.series(seriesId) }
            val episodes = async { content.playableEpisodes(seriesId) }
            val saved = async { social.isSaved(seriesId) }
            val resume = async { social.resumePoint(seriesId) }
            val s = series.await()
            val e = episodes.await()
            val failure = s.exceptionOrNull() ?: e.exceptionOrNull()
            if (failure != null) {
                _state.update { it.copy(loading = false, error = failure.appError) }
                return@launch
            }
            val loaded = s.getOrThrow()
            _state.update {
                it.copy(
                    loading = false,
                    series = loaded,
                    episodes = e.getOrThrow(),
                    saved = saved.await().getOrDefault(false),
                    resume = resume.await().getOrNull(),
                    isOwner = loaded.creatorId == auth.currentUserId,
                )
            }
        }
    }

    fun toggleSave() {
        val target = !_state.value.saved
        _state.update { it.copy(saved = target) }
        viewModelScope.launch {
            social.setSaved(seriesId, target)
                .onSuccess { _messages.send(if (target) R.string.msg_saved else R.string.msg_unsaved) }
                .onFailure { t ->
                    _state.update { it.copy(saved = !target) }
                    _messages.send(t.appError.messageRes)
                }
        }
    }
}
