package com.dramix.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Report
import com.dramix.app.data.model.ReportStatus
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.data.model.Series
import com.dramix.app.data.repository.ModerationRepository
import com.dramix.app.data.repository.PendingEpisode
import com.dramix.app.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdminState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val isAdmin: Boolean = false,
    val series: List<Series> = emptyList(),
    val episodes: List<PendingEpisode> = emptyList(),
    val reports: List<Report> = emptyList(),
    val seriesEpisodes: Map<String, List<Episode>> = emptyMap(),
    val busyId: String? = null,
)

@HiltViewModel
class AdminViewModel @Inject constructor(
    private val moderation: ModerationRepository,
    profiles: ProfileRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AdminState(isAdmin = profiles.me.value?.isAdmin == true))
    val state = _state.asStateFlow()
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val s = async { moderation.pendingSeries() }
            val e = async { moderation.pendingEpisodes() }
            val r = async { moderation.openReports() }
            val failure = listOf(s.await(), e.await(), r.await()).firstNotNullOfOrNull { it.exceptionOrNull() }
            if (failure != null) {
                _state.update { it.copy(loading = false, error = failure.appError) }
            } else {
                _state.update {
                    it.copy(loading = false, series = s.await().getOrThrow(), episodes = e.await().getOrThrow(), reports = r.await().getOrThrow())
                }
            }
        }
    }

    fun expandSeries(id: String) {
        if (_state.value.seriesEpisodes.containsKey(id)) return
        viewModelScope.launch {
            moderation.episodesOf(id).onSuccess { list -> _state.update { it.copy(seriesEpisodes = it.seriesEpisodes + (id to list)) } }
        }
    }

    fun reviewSeries(id: String, approve: Boolean, reason: String?) = act(id) { moderation.reviewSeries(id, approve, reason) }
    fun reviewEpisode(id: String, approve: Boolean, reason: String?) = act(id) { moderation.reviewEpisode(id, approve, reason) }
    fun removeSeries(id: String, reason: String) = act(id) { moderation.removeSeries(id, reason) }

    fun removeReported(report: Report, reason: String) = act(report.id) {
        val removal = when (report.targetType) {
            ReportTarget.SERIES -> moderation.removeSeries(report.targetId, reason)
            ReportTarget.EPISODE -> moderation.removeEpisode(report.targetId, reason)
            ReportTarget.COMMENT -> moderation.hideComment(report.targetId, reason)
            ReportTarget.USER -> moderation.setRestricted(report.targetId, true, reason)
        }
        removal.fold({ moderation.resolveReport(report.id, ReportStatus.RESOLVED, reason) }, { Result.failure(it) })
    }

    fun restrictOwner(report: Report, reason: String) = act(report.id) {
        moderation.ownerOf(report.targetType, report.targetId).fold(
            { owner ->
                if (owner == null) Result.failure(com.dramix.app.core.result.AppException(AppError.NotFound))
                else moderation.setRestricted(owner, true, reason).fold(
                    { moderation.resolveReport(report.id, ReportStatus.RESOLVED, reason) }, { Result.failure(it) },
                )
            },
            { Result.failure(it) },
        )
    }

    fun dismissReport(report: Report) = act(report.id) { moderation.resolveReport(report.id, ReportStatus.DISMISSED, null) }

    private fun act(id: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _state.update { it.copy(busyId = id) }
            block()
                .onSuccess {
                    _messages.send(R.string.msg_done)
                    _state.update { it.copy(busyId = null) }
                    load()
                }
                .onFailure { t ->
                    _state.update { it.copy(busyId = null) }
                    _messages.send(t.appError.messageRes)
                }
        }
    }
}
