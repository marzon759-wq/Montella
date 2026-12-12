package com.dramix.app.ui.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Series
import com.dramix.app.data.repository.ContentRepository
import com.dramix.app.data.repository.SocialRepository
import com.dramix.app.monetization.AccessDecision
import com.dramix.app.monetization.EntitlementService
import com.dramix.app.player.PlayerFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineScope
import com.dramix.app.di.ApplicationScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlayerUiState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val series: Series? = null,
    val episodes: List<Episode> = emptyList(),
    val currentIndex: Int = 0,
    val liked: Set<String> = emptySet(),
    val likeCounts: Map<String, Long> = emptyMap(),
    val commentCounts: Map<String, Long> = emptyMap(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val playbackError: Boolean = false,
    val finished: Boolean = false,
) {
    val current: Episode? get() = episodes.getOrNull(currentIndex)
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    handle: SavedStateHandle,
    playerFactory: PlayerFactory,
    private val content: ContentRepository,
    private val social: SocialRepository,
    private val entitlements: EntitlementService,
    @ApplicationScope private val appScope: CoroutineScope,
) : ViewModel() {

    private val seriesId: String = checkNotNull(handle["seriesId"])
    private val startEpisodeId: String? = handle["episodeId"]

    val player: ExoPlayer = playerFactory.create()

    private val _state = MutableStateFlow(PlayerUiState())
    val state = _state.asStateFlow()

    private var progressJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val previous = _state.value.current
            if (previous != null && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                saveProgress(previous.id, previous.durationSec?.times(1000L) ?: 0L, completed = true)
            }
            _state.update { it.copy(currentIndex = player.currentMediaItemIndex, finished = false, playbackError = false) }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) saveCurrentProgress()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { it.copy(isBuffering = playbackState == Player.STATE_BUFFERING) }
            if (playbackState == Player.STATE_ENDED) {
                _state.value.current?.let { saveProgress(it.id, player.duration.coerceAtLeast(0), completed = true) }
                _state.update { it.copy(finished = true) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(playbackError = true, isBuffering = false) }
        }
    }

    init {
        player.addListener(listener)
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val seriesD = async { content.series(seriesId) }
            val episodesD = async { content.playableEpisodes(seriesId) }
            val resumeD = async { social.resumePoint(seriesId) }
            val series = seriesD.await()
            val episodes = episodesD.await()
            val failure = series.exceptionOrNull() ?: episodes.exceptionOrNull()
            if (failure != null) {
                _state.update { it.copy(loading = false, error = failure.appError) }
                return@launch
            }
            val list = episodes.getOrThrow().filter { it.videoUrl != null }
            if (list.isEmpty()) {
                _state.update { it.copy(loading = false, error = AppError.NotFound) }
                return@launch
            }
            val resume = resumeD.await().getOrNull()
            val startId = startEpisodeId ?: resume?.episodeId
            val startIndex = list.indexOfFirst { it.id == startId }.coerceAtLeast(0)
            val startPosition = if (resume != null && resume.episodeId == list[startIndex].id && !resume.completed) {
                resume.positionMs
            } else 0L

            val liked = social.likedEpisodeIds(list.map { it.id }).getOrDefault(emptySet())
            _state.update {
                it.copy(
                    loading = false,
                    series = series.getOrThrow(),
                    episodes = list,
                    currentIndex = startIndex,
                    liked = liked,
                    likeCounts = list.associate { e -> e.id to e.likesCount },
                    commentCounts = list.associate { e -> e.id to e.commentsCount },
                )
            }
            player.setMediaItems(
                list.map { MediaItem.Builder().setMediaId(it.id).setUri(it.videoUrl).build() },
                startIndex,
                startPosition,
            )
            player.prepare()
            playIfAllowed(startIndex)
            startProgressTicker()
        }
    }

    /** Called when the pager settles on [index] (user swipe or episode-list jump). */
    fun onPageSettled(index: Int) {
        if (index == player.currentMediaItemIndex || index !in _state.value.episodes.indices) return
        saveCurrentProgress()
        player.seekTo(index, 0L)
        playIfAllowed(index)
    }

    private fun playIfAllowed(index: Int) {
        val episode = _state.value.episodes.getOrNull(index) ?: return
        viewModelScope.launch {
            // Monetization seam: v1 binds a free-for-all implementation.
            if (entitlements.canWatch(episode) == AccessDecision.ALLOWED) player.play() else player.pause()
        }
    }

    fun togglePlay() {
        if (_state.value.finished) {
            replay()
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    fun replay() {
        player.seekTo(0, 0)
        player.play()
    }

    fun retryPlayback() {
        _state.update { it.copy(playbackError = false) }
        player.prepare()
        player.play()
    }

    fun seekTo(fraction: Float) {
        val d = player.duration
        if (d > 0) player.seekTo((d * fraction).toLong())
    }

    fun onBackground() = player.pause()

    fun onForeground() {
        if (!_state.value.finished && !_state.value.loading && _state.value.error == null) player.play()
    }

    fun toggleLike() {
        val ep = _state.value.current ?: return
        val nowLiked = ep.id !in _state.value.liked
        applyLike(ep.id, nowLiked)
        viewModelScope.launch {
            social.setLiked(ep.id, nowLiked).onFailure { applyLike(ep.id, !nowLiked) }
        }
    }

    private fun applyLike(id: String, liked: Boolean) = _state.update {
        val count = (it.likeCounts[id] ?: 0) + if (liked) 1 else -1
        it.copy(
            liked = if (liked) it.liked + id else it.liked - id,
            likeCounts = it.likeCounts + (id to count.coerceAtLeast(0)),
        )
    }

    fun onCommentCountChanged(episodeId: String, delta: Int) = _state.update {
        it.copy(commentCounts = it.commentCounts + (episodeId to ((it.commentCounts[episodeId] ?: 0) + delta).coerceAtLeast(0)))
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                delay(PROGRESS_INTERVAL_MS)
                if (player.isPlaying) saveCurrentProgress()
            }
        }
    }

    private fun saveCurrentProgress() {
        val ep = _state.value.current ?: return
        saveProgress(ep.id, player.currentPosition, completed = false)
    }

    private fun saveProgress(episodeId: String, positionMs: Long, completed: Boolean) {
        viewModelScope.launch { social.recordProgress(episodeId, positionMs, completed) }
    }

    override fun onCleared() {
        val ep = _state.value.current
        val position = player.currentPosition
        player.removeListener(listener)
        player.release()
        if (ep != null) {
            // viewModelScope is already cancelled here; finish the last save in the app scope.
            appScope.launch { social.recordProgress(ep.id, position, completed = false) }
        }
        super.onCleared()
    }

    private companion object { const val PROGRESS_INTERVAL_MS = 10_000L }
}
