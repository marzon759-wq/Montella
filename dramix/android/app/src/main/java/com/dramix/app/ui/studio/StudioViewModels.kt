package com.dramix.app.ui.studio

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.core.util.Validators
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.ReviewStatus
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.UploadStatus
import com.dramix.app.data.repository.CreatorRepository
import com.dramix.app.data.repository.ProfileRepository
import com.dramix.app.data.repository.SeriesDraft
import com.dramix.app.data.upload.ImageCompressor
import com.dramix.app.data.upload.UploadManager
import com.dramix.app.data.upload.UploadState
import com.dramix.app.data.upload.VideoInspector
import com.dramix.app.data.upload.VideoRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

// ---------------------------------------------------------------- studio list

data class StudioState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val series: List<Series> = emptyList(),
    val restricted: Boolean = false,
)

@HiltViewModel
class StudioViewModel @Inject constructor(
    private val creator: CreatorRepository,
    profiles: ProfileRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(StudioState())
    val state = _state.asStateFlow()
    val restricted: StateFlow<Boolean> = profiles.me.map { it?.isRestricted == true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.series.isEmpty(), error = null) }
            creator.mySeries()
                .onSuccess { list -> _state.update { it.copy(loading = false, series = list) } }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }
}

// ---------------------------------------------------------------- series editor

data class EditorState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: Category? = null,
    val language: String = Locale.getDefault().language.takeIf { it.length == 2 } ?: "tr",
    val aiGenerated: Boolean = true,
    val rightsConfirmed: Boolean = false,
    val coverUrl: String? = null,
    val newCover: Uri? = null,
    val isPublished: Boolean = false,
    @StringRes val titleError: Int? = null,
    @StringRes val error: Int? = null,
    val savedSeriesId: String? = null,
)

@HiltViewModel
class SeriesEditorViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val creator: CreatorRepository,
    private val images: ImageCompressor,
) : ViewModel() {
    val seriesId: String? = handle["seriesId"]
    private val _state = MutableStateFlow(EditorState(loading = seriesId != null))
    val state = _state.asStateFlow()

    init {
        seriesId?.let { id ->
            viewModelScope.launch {
                creator.seriesForEdit(id).onSuccess { s ->
                    _state.update {
                        it.copy(
                            loading = false, title = s.title, description = s.description, category = s.category,
                            language = s.language, aiGenerated = s.aiGenerated, rightsConfirmed = s.rightsConfirmed,
                            coverUrl = s.coverUrl, isPublished = s.status == ReviewStatus.APPROVED,
                        )
                    }
                }.onFailure { t -> _state.update { it.copy(loading = false, error = t.appError.messageRes) } }
            }
        }
    }

    fun update(f: (EditorState) -> EditorState) = _state.update { f(it).copy(error = null, titleError = null) }

    fun save() {
        val s = _state.value
        when {
            !Validators.isSeriesTitle(s.title) -> return _state.update { it.copy(titleError = R.string.error_title_length) }
            s.category == null -> return _state.update { it.copy(error = R.string.error_choose_category) }
            s.newCover == null && s.coverUrl == null -> return _state.update { it.copy(error = R.string.error_cover_required) }
            !s.rightsConfirmed -> return _state.update { it.copy(error = R.string.error_rights_not_confirmed) }
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val cover = s.newCover?.let { images.compress(it, maxDimension = 1440) }
            if (s.newCover != null && cover == null) {
                _state.update { it.copy(saving = false, error = R.string.error_image_unreadable) }
                return@launch
            }
            val draft = SeriesDraft(s.title, s.description, s.category!!, s.language, s.rightsConfirmed, s.aiGenerated)
            val result = if (seriesId == null) creator.createSeries(draft, cover!!) else creator.updateSeries(seriesId, draft, cover)
            result.onSuccess { saved -> _state.update { it.copy(saving = false, savedSeriesId = saved.id) } }
                .onFailure { t -> _state.update { it.copy(saving = false, error = t.appError.messageRes) } }
        }
    }
}

// ---------------------------------------------------------------- series manager

data class ManageState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val series: Series? = null,
    val episodes: List<Episode> = emptyList(),
    val busy: Boolean = false,
    val deleted: Boolean = false,
) {
    val nextEpisodeNumber: Int get() = (episodes.maxOfOrNull { it.number } ?: 0) + 1
    val canSubmit: Boolean
        get() = series != null && series.status != ReviewStatus.REMOVED &&
            episodes.any { it.uploadStatus == UploadStatus.UPLOADED && it.status in setOf(ReviewStatus.DRAFT, ReviewStatus.REJECTED) }
}

@HiltViewModel
class SeriesManageViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val creator: CreatorRepository,
    private val uploads: UploadManager,
    private val inspector: VideoInspector,
) : ViewModel() {
    val seriesId: String = checkNotNull(handle["seriesId"])
    private val _state = MutableStateFlow(ManageState())
    val state = _state.asStateFlow()
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val uploadStates: StateFlow<Map<String, UploadState>> = uploads.observeSeries(seriesId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        load()
        // When an upload finishes, reload so the episode shows as uploaded.
        viewModelScope.launch {
            uploadStates.map { m -> m.filterValues { it == UploadState.Done }.keys }.distinctUntilChanged().collect { done ->
                if (done.isNotEmpty()) {
                    done.forEach(uploads::forget)
                    refreshEpisodes()
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.series == null, error = null) }
            val s = creator.seriesForEdit(seriesId)
            val e = creator.allEpisodes(seriesId)
            val failure = s.exceptionOrNull() ?: e.exceptionOrNull()
            if (failure != null) _state.update { it.copy(loading = false, error = failure.appError) }
            else _state.update { it.copy(loading = false, series = s.getOrThrow(), episodes = e.getOrThrow()) }
        }
    }

    private suspend fun refreshEpisodes() {
        creator.allEpisodes(seriesId).onSuccess { list -> _state.update { it.copy(episodes = list) } }
    }

    /** Validates the picked video, creates the episode row and starts the background upload. */
    fun addEpisode(number: Int, title: String, uri: Uri, onDone: (Boolean) -> Unit) {
        if (!Validators.isEpisodeTitle(title)) {
            viewModelScope.launch { _messages.send(R.string.error_episode_title) }
            return onDone(false)
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val info = inspector.inspect(uri)
            val issue = info?.let(VideoRules::validate)
            if (info == null || issue != null) {
                _messages.send(issue?.messageRes ?: R.string.error_video_unreadable)
                _state.update { it.copy(busy = false) }
                return@launch onDone(false)
            }
            creator.createEpisode(seriesId, number, title).onSuccess { ep ->
                inspector.keepAccess(uri)
                uploads.enqueue(seriesId, ep.id, title, uri, info)
                _state.update { it.copy(busy = false, episodes = (it.episodes + ep).sortedBy { e -> e.number }) }
                _messages.send(R.string.msg_upload_started)
                onDone(true)
            }.onFailure { t ->
                _state.update { it.copy(busy = false) }
                _messages.send(t.appError.messageRes)
                onDone(false)
            }
        }
    }

    fun replaceVideo(episode: Episode, uri: Uri) {
        viewModelScope.launch {
            val info = inspector.inspect(uri)
            val issue = info?.let(VideoRules::validate)
            if (info == null || issue != null) {
                _messages.send(issue?.messageRes ?: R.string.error_video_unreadable)
                return@launch
            }
            inspector.keepAccess(uri)
            uploads.enqueue(seriesId, episode.id, episode.title, uri, info)
            _messages.send(R.string.msg_upload_started)
        }
    }

    fun retry(episode: Episode) {
        if (!uploads.retry(episode.id)) viewModelScope.launch { _messages.send(R.string.error_retry_pick_again) }
    }

    fun cancelUpload(episode: Episode) = uploads.cancel(episode.id)

    fun deleteEpisode(episode: Episode) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            uploads.cancel(episode.id)
            creator.deleteEpisode(episode.id)
                .onSuccess { _state.update { it.copy(busy = false, episodes = it.episodes - episode) } }
                .onFailure { t ->
                    _state.update { it.copy(busy = false) }
                    _messages.send(t.appError.messageRes)
                }
        }
    }

    fun submit() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            creator.submitForReview(seriesId)
                .onSuccess {
                    _messages.send(R.string.msg_submitted)
                    _state.update { it.copy(busy = false) }
                    load()
                }
                .onFailure { t ->
                    _state.update { it.copy(busy = false) }
                    _messages.send(t.appError.messageRes)
                }
        }
    }

    fun deleteSeries() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            _state.value.episodes.forEach { uploads.cancel(it.id) }
            creator.deleteSeries(seriesId)
                .onSuccess { _state.update { it.copy(busy = false, deleted = true) } }
                .onFailure { t ->
                    _state.update { it.copy(busy = false) }
                    _messages.send(t.appError.messageRes)
                }
        }
    }
}
