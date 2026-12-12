package com.dramix.app.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.Avatar
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PosterCard
import com.dramix.app.core.designsystem.components.SectionHeader
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.AppNotification
import com.dramix.app.data.model.NotificationType
import com.dramix.app.data.model.Series
import com.dramix.app.ui.common.DramixTopBar
import com.dramix.app.ui.profile.UserRow

@Composable
private fun SeriesGrid(items: List<Series>, onSeries: (String) -> Unit, header: (@Composable () -> Unit)? = null) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(110.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (header != null) item(span = { GridItemSpan(maxLineSpan) }) { header() }
        items(items, key = { it.id }) { PosterCard(it, { onSeries(it.id) }) }
    }
}

// ------------------------------------------------------------------ following tab
@Composable
fun FollowingScreen(onSeries: (String) -> Unit, onUser: (String) -> Unit, onDiscover: () -> Unit, vm: FollowingViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }
    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(stringResource(R.string.tab_following), null) }) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.creators.isEmpty() -> EmptyState(
                    Icons.Outlined.People, stringResource(R.string.following_empty_title), stringResource(R.string.following_empty_message),
                    actionLabel = stringResource(R.string.action_discover), onAction = onDiscover,
                )
                else -> SeriesGrid(s.series, onSeries) {
                    Column {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(s.creators, key = { it.id }) { c ->
                                Column(
                                    Modifier.width(68.dp).clickable { onUser(c.id) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Avatar(c.avatarUrl, 60.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(c.shownName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(R.string.following_latest), style = MaterialTheme.typography.titleLarge)
                        if (s.series.isEmpty()) {
                            Text(stringResource(R.string.following_no_series), color = DramixColors.TextSecondary, modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ notifications tab
@Composable
fun NotificationsScreen(
    onSeries: (String) -> Unit,
    onUser: (String) -> Unit,
    onStudioSeries: (String) -> Unit,
    vm: NotificationsViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }
    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(stringResource(R.string.notifications_title), null) }) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.items.isEmpty() -> EmptyState(Icons.Outlined.NotificationsNone, stringResource(R.string.notifications_empty_title), stringResource(R.string.notifications_empty_message))
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(s.items, key = { it.id }) { n ->
                        NotificationRow(n) {
                            when (n.type) {
                                NotificationType.FOLLOW -> n.actorId?.let(onUser)
                                NotificationType.SERIES_APPROVED, NotificationType.SERIES_REJECTED, NotificationType.SERIES_REMOVED,
                                NotificationType.EPISODE_APPROVED, NotificationType.EPISODE_REJECTED,
                                -> n.seriesId?.let(onStudioSeries)
                                NotificationType.NEW_EPISODE, NotificationType.LIKE, NotificationType.COMMENT -> n.seriesId?.let(onSeries)
                                NotificationType.ACCOUNT_RESTRICTED, NotificationType.ACCOUNT_UNRESTRICTED -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(n: AppNotification, onClick: () -> Unit) {
    val actor = n.actor?.shownName ?: ""
    val series = n.series?.title ?: ""
    val text = when (n.type) {
        NotificationType.FOLLOW -> stringResource(R.string.notif_follow, actor)
        NotificationType.COMMENT -> stringResource(R.string.notif_comment, actor, series)
        NotificationType.LIKE -> stringResource(R.string.notif_like, actor, series)
        NotificationType.NEW_EPISODE -> stringResource(R.string.notif_new_episode, actor, series)
        NotificationType.SERIES_APPROVED -> stringResource(R.string.notif_series_approved, series)
        NotificationType.SERIES_REJECTED -> stringResource(R.string.notif_series_rejected, series)
        NotificationType.SERIES_REMOVED -> stringResource(R.string.notif_series_removed, series)
        NotificationType.EPISODE_APPROVED -> stringResource(R.string.notif_episode_approved, series)
        NotificationType.EPISODE_REJECTED -> stringResource(R.string.notif_episode_rejected, series)
        NotificationType.ACCOUNT_RESTRICTED -> stringResource(R.string.notif_account_restricted)
        NotificationType.ACCOUNT_UNRESTRICTED -> stringResource(R.string.notif_account_unrestricted)
    }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .background(if (n.isRead) DramixColors.Black else DramixColors.Surface)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(n.actor?.avatarUrl, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            n.message?.takeIf { it.isNotBlank() && n.type != NotificationType.NEW_EPISODE }?.let {
                Text("“$it”", style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(Format.relativeTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary)
        }
        n.series?.coverUrl?.let {
            Spacer(Modifier.width(10.dp))
            AsyncImage(it, null, Modifier.width(40.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
        }
    }
}

// ------------------------------------------------------------------ search
@Composable
fun SearchScreen(onBack: () -> Unit, onSeries: (String) -> Unit, onUser: (String) -> Unit, vm: SearchViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.fillMaxSize().background(DramixColors.Black).statusBarsPadding()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.Close, stringResource(R.string.cd_back)) }
            OutlinedTextField(
                value = s.query,
                onValueChange = vm::onQuery,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).focusRequester(focus),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DramixColors.Accent, unfocusedBorderColor = DramixColors.Outline,
                    focusedContainerColor = DramixColors.Surface, unfocusedContainerColor = DramixColors.Surface,
                ),
            )
        }
        if (s.searching) LinearProgressIndicator(Modifier.fillMaxWidth(), color = DramixColors.Accent, trackColor = DramixColors.Black)
        when {
            s.error != null -> ErrorState(s.error!!, { vm.retry() })
            !s.searched -> EmptyState(Icons.Outlined.Search, stringResource(R.string.search_start_title), stringResource(R.string.search_start_message))
            s.series.isEmpty() && s.creators.isEmpty() -> EmptyState(Icons.Outlined.SearchOff, stringResource(R.string.search_none_title), stringResource(R.string.search_none_message))
            else -> SeriesGrid(s.series, onSeries) {
                Column {
                    if (s.creators.isNotEmpty()) {
                        SectionHeader(stringResource(R.string.search_creators), Modifier.padding(start = 0.dp))
                        s.creators.take(5).forEach { UserRow(it) { onUser(it.id) } }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (s.series.isNotEmpty()) Text(stringResource(R.string.search_series), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ saved
@Composable
fun SavedScreen(onBack: () -> Unit, onSeries: (String) -> Unit, vm: SavedViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }
    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(stringResource(R.string.saved_title), onBack) }) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.items.isEmpty() -> EmptyState(Icons.Outlined.BookmarkBorder, stringResource(R.string.saved_empty_title), stringResource(R.string.saved_empty_message))
                else -> SeriesGrid(s.items, onSeries)
            }
        }
    }
}

// ------------------------------------------------------------------ history
@Composable
fun HistoryScreen(onBack: () -> Unit, onPlay: (String, String?) -> Unit, vm: HistoryViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = DramixColors.Black,
        topBar = {
            DramixTopBar(stringResource(R.string.history_title), onBack) {
                if (s.items.isNotEmpty()) IconButton(onClick = vm::clear) { Icon(Icons.Outlined.DeleteSweep, stringResource(R.string.history_clear)) }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.items.isEmpty() -> EmptyState(Icons.Outlined.History, stringResource(R.string.history_empty_title), stringResource(R.string.history_empty_message))
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(s.items, key = { it.episodeId }) { h ->
                        val series = h.series ?: return@items
                        Row(
                            Modifier.fillMaxWidth().clickable { onPlay(h.seriesId, h.episodeId) }.padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(series.coverUrl, null, Modifier.width(60.dp).aspectRatio(2f / 3f).clip(MaterialTheme.shapes.small), contentScale = ContentScale.Crop)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(series.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                h.episode?.let {
                                    Text(stringResource(R.string.episode_number_title, it.number, it.title), style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary, maxLines = 1)
                                }
                                Text(Format.relativeTime(h.updatedAt), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary)
                                val total = (h.episode?.durationSec ?: 0) * 1000L
                                if (total > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { if (h.completed) 1f else (h.positionMs.toFloat() / total).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(3.dp), color = DramixColors.Accent, trackColor = DramixColors.SurfaceHighest,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

