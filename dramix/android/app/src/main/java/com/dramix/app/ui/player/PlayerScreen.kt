package com.dramix.app.ui.player

import android.content.Intent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.config.AppConfig
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PillButton
import com.dramix.app.core.designsystem.components.ScrimBottom
import com.dramix.app.core.designsystem.components.ScrimTop
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.ui.report.ReportSheet
import kotlinx.coroutines.delay

private enum class Sheet { NONE, COMMENTS, EPISODES, REPORT }

@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    onSeriesInfo: (String) -> Unit,
    onUser: (String) -> Unit,
    vm: PlayerViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var sheet by rememberSaveable { mutableStateOf(Sheet.NONE) }

    // Pause in background, resume in foreground.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_STOP -> vm.onBackground()
                Lifecycle.Event.ON_START -> vm.onForeground()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            s.loading -> LoadingState()
            s.error != null -> ErrorState(s.error!!, vm::load, Modifier.statusBarsPadding())
            else -> EpisodePager(
                state = s,
                player = vm.player,
                onSettled = vm::onPageSettled,
                onTogglePlay = vm::togglePlay,
                onLike = vm::toggleLike,
                onSeek = vm::seekTo,
                onReplay = vm::replay,
                onRetry = vm::retryPlayback,
                onComments = { sheet = Sheet.COMMENTS },
                onEpisodes = { sheet = Sheet.EPISODES },
                onReport = { sheet = Sheet.REPORT },
                onInfo = { s.series?.let { onSeriesInfo(it.id) } },
                onCreator = { s.series?.creatorId?.let(onUser) },
            )
        }
        IconButton(onClick = onBack, modifier = Modifier.statusBarsPadding().padding(4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = Color.White)
        }
    }

    val current = s.current
    when (sheet) {
        Sheet.COMMENTS -> if (current != null) CommentsSheet(
            episodeId = current.id,
            onDismiss = { sheet = Sheet.NONE },
            onCountChanged = { vm.onCommentCountChanged(current.id, it) },
            onUser = onUser,
        )
        Sheet.EPISODES -> EpisodesSheet(
            series = s.series,
            episodes = s.episodes,
            currentIndex = s.currentIndex,
            onPick = { index ->
                sheet = Sheet.NONE
                vm.onPageSettled(index)
            },
            onDismiss = { sheet = Sheet.NONE },
        )
        Sheet.REPORT -> if (current != null) ReportSheet(ReportTarget.EPISODE, current.id, onDismiss = { sheet = Sheet.NONE })
        Sheet.NONE -> Unit
    }
}

@Composable
private fun EpisodePager(
    state: PlayerUiState,
    player: ExoPlayer,
    onSettled: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onLike: () -> Unit,
    onSeek: (Float) -> Unit,
    onReplay: () -> Unit,
    onRetry: () -> Unit,
    onComments: () -> Unit,
    onEpisodes: () -> Unit,
    onReport: () -> Unit,
    onInfo: () -> Unit,
    onCreator: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = state.currentIndex) { state.episodes.size }

    // user swipe -> player
    LaunchedEffect(pager.settledPage) { onSettled(pager.settledPage) }
    // player auto-advance / episode list -> pager
    LaunchedEffect(state.currentIndex) {
        if (pager.currentPage != state.currentIndex) pager.animateScrollToPage(state.currentIndex)
    }

    VerticalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 0, key = { state.episodes[it].id }) { page ->
        val episode = state.episodes[page]
        val isActive = page == state.currentIndex && page == pager.settledPage
        Box(Modifier.fillMaxSize()) {
            // Poster under the video while it loads / while swiping
            AsyncImage(state.series?.coverUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.5f)
            if (isActive) {
                VideoSurface(player, Modifier.fillMaxSize())
            }
            TapLayer(isPlaying = state.isPlaying && isActive, onTap = onTogglePlay, onDoubleTap = {
                if (episode.id !in state.liked) onLike()
            })

            Box(Modifier.fillMaxWidth().height(140.dp).background(ScrimTop))
            Box(Modifier.fillMaxWidth().height(260.dp).align(Alignment.BottomCenter).background(ScrimBottom))

            // Header
            Column(Modifier.statusBarsPadding().padding(start = 56.dp, top = 8.dp, end = 16.dp)) {
                Text(state.series?.title.orEmpty(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.episode_of_total, episode.number, state.episodes.size),
                    style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary,
                )
            }

            if (isActive && state.isBuffering) {
                CircularProgressIndicator(Modifier.align(Alignment.Center).size(42.dp), color = Color.White, strokeWidth = 3.dp)
            }

            // Right action rail
            Column(
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 10.dp, bottom = 110.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val liked = episode.id in state.liked
                val scale by animateFloatAsState(if (liked) 1.15f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "like")
                RailButton(
                    if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    Format.compactCount(state.likeCounts[episode.id] ?: 0),
                    tint = if (liked) DramixColors.Accent else Color.White,
                    scale = scale,
                    onClick = onLike,
                )
                RailButton(Icons.Outlined.ChatBubbleOutline, Format.compactCount(state.commentCounts[episode.id] ?: 0), onClick = onComments)
                RailButton(Icons.Outlined.VideoLibrary, stringResource(R.string.episodes), onClick = onEpisodes)
                val context = LocalContext.current
                RailButton(Icons.Outlined.Share, stringResource(R.string.action_share)) {
                    val series = state.series ?: return@RailButton
                    val text = context.getString(R.string.share_text, series.title, AppConfig.seriesShareUrl(series.id))
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                }
                RailButton(Icons.Outlined.Info, stringResource(R.string.action_details), onClick = onInfo)
                RailButton(Icons.Outlined.Flag, stringResource(R.string.action_report), onClick = onReport)
            }

            // Bottom info + seek bar
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                state.series?.creator?.let {
                    Text(
                        "@${it.username}", style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.clickable(onClick = onCreator).padding(vertical = 2.dp),
                    )
                }
                Text(episode.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 72.dp))
                if (isActive) SeekBar(player, onSeek) else Spacer(Modifier.height(40.dp))
            }

            if (isActive && state.finished) {
                EndOverlay(isLast = page == state.episodes.lastIndex, onReplay = onReplay)
            }
            if (isActive && state.playbackError) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.error_playback), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(12.dp))
                    PillButton(stringResource(R.string.action_retry), onRetry)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoSurface(player: ExoPlayer, modifier: Modifier) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                setKeepContentOnPlayerReset(true)
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                this.player = player
            }
        },
        update = { it.player = player },
        onRelease = { it.player = null },
        modifier = modifier,
    )
}

@Composable
private fun TapLayer(isPlaying: Boolean, onTap: () -> Unit, onDoubleTap: () -> Unit) {
    var showIcon by remember { mutableStateOf(false) }
    var heart by remember { mutableStateOf(false) }
    LaunchedEffect(showIcon) { if (showIcon) { delay(700); showIcon = false } }
    LaunchedEffect(heart) { if (heart) { delay(650); heart = false } }
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures(
                onTap = { onTap(); showIcon = true },
                onDoubleTap = { onDoubleTap(); heart = true },
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(showIcon || !isPlaying, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
            Icon(
                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, null,
                Modifier.size(72.dp).background(DramixColors.Scrim, CircleShape).padding(14.dp), tint = Color.White,
            )
        }
        AnimatedVisibility(heart, enter = scaleIn(spring(Spring.DampingRatioMediumBouncy)) + fadeIn(), exit = fadeOut()) {
            Icon(Icons.Filled.Favorite, null, Modifier.size(110.dp), tint = DramixColors.Accent)
        }
    }
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    scale: Float = 1f,
    onClick: () -> Unit,
) {
    Column(
        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon, label,
            Modifier.size((32 * scale).dp),
            tint = tint,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun SeekBar(player: ExoPlayer, onSeek: (Float) -> Unit) {
    var position by remember { mutableFloatStateOf(0f) }
    var duration by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(player) {
        while (true) {
            duration = player.duration.coerceAtLeast(0).toFloat()
            position = player.currentPosition.toFloat()
            delay(250)
        }
    }
    val fraction = dragging ?: if (duration > 0) (position / duration).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(
            value = fraction,
            onValueChange = { dragging = it },
            onValueChangeFinished = { dragging?.let(onSeek); dragging = null },
            modifier = Modifier.weight(1f).height(32.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = DramixColors.Accent,
                inactiveTrackColor = Color(0x55FFFFFF),
            ),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "${Format.duration((fraction * duration / 1000).toLong())} / ${Format.duration((duration / 1000).toLong())}",
            style = MaterialTheme.typography.labelSmall, color = DramixColors.TextSecondary,
        )
    }
}

@Composable
private fun EndOverlay(isLast: Boolean, onReplay: () -> Unit) {
    Box(Modifier.fillMaxSize().background(DramixColors.Scrim), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(if (isLast) R.string.player_series_finished else R.string.player_episode_finished),
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(16.dp))
            PillButton(stringResource(R.string.action_replay), onReplay)
        }
    }
}
