package com.dramix.app.ui.series

import android.content.Intent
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.config.AppConfig
import com.dramix.app.core.designsystem.components.Avatar
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.components.ScrimBottom
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.ContentLanguages
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.data.model.Series
import com.dramix.app.ui.common.SnackbarEvents
import com.dramix.app.ui.report.ReportSheet

@Composable
fun SeriesDetailScreen(
    onBack: () -> Unit,
    onPlay: (seriesId: String, episodeId: String?) -> Unit,
    onCreator: (String) -> Unit,
    onManage: (String) -> Unit,
    vm: SeriesDetailViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SnackbarEvents(vm.messages, snackbar)
    var reporting by rememberSaveable { mutableStateOf(false) }

    Scaffold(containerColor = DramixColors.Black, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.padding(bottom = padding.calculateBottomPadding())) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load, Modifier.statusBarsPadding())
                s.series != null -> SeriesContent(
                    series = s.series!!,
                    episodes = s.episodes,
                    saved = s.saved,
                    isOwner = s.isOwner,
                    resumeEpisodeId = s.resume?.episodeId,
                    onPlay = onPlay,
                    onSave = vm::toggleSave,
                    onCreator = onCreator,
                    onManage = onManage,
                    onReport = { reporting = true },
                )
            }
            IconButton(
                onClick = onBack,
                modifier = Modifier.statusBarsPadding().padding(8.dp).background(DramixColors.Scrim, CircleShape),
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back)) }
        }
    }
    if (reporting) {
        ReportSheet(target = ReportTarget.SERIES, targetId = vm.seriesId, onDismiss = { reporting = false })
    }
}

@Composable
internal fun SeriesContent(
    series: Series,
    episodes: List<Episode>,
    saved: Boolean,
    isOwner: Boolean,
    resumeEpisodeId: String?,
    onPlay: (String, String?) -> Unit,
    onSave: () -> Unit,
    onCreator: (String) -> Unit,
    onManage: (String) -> Unit,
    onReport: () -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(420.dp)) {
                AsyncImage(series.coverUrl, null, Modifier.fillMaxSize().blur(24.dp), contentScale = ContentScale.Crop, alpha = 0.6f)
                Box(Modifier.fillMaxSize().background(ScrimBottom))
                AsyncImage(
                    series.coverUrl, series.title,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp).width(190.dp).aspectRatio(2f / 3f)
                        .clip(MaterialTheme.shapes.large),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(series.title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    listOf(
                        stringResource(series.category.labelRes),
                        ContentLanguages.displayName(series.language),
                        pluralStringResource(R.plurals.episodes_count, series.episodesCount, series.episodesCount),
                    ).joinToString("  •  "),
                    style = MaterialTheme.typography.labelLarge, color = DramixColors.TextSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.views_likes, Format.compactCount(series.viewsCount), Format.compactCount(series.likesCount)),
                    style = MaterialTheme.typography.labelMedium, color = DramixColors.TextTertiary,
                )
                if (series.aiGenerated) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SmartToy, null, Modifier.size(14.dp), tint = DramixColors.Gold)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.ai_generated_label), style = MaterialTheme.typography.labelSmall, color = DramixColors.Gold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (episodes.isNotEmpty()) {
                    PrimaryButton(
                        stringResource(if (resumeEpisodeId != null) R.string.action_continue else R.string.action_play),
                        onClick = { onPlay(series.id, resumeEpisodeId) },
                        icon = Icons.Filled.PlayArrow,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ActionIcon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, stringResource(if (saved) R.string.action_saved else R.string.action_save), onSave)
                    ActionIcon(Icons.Outlined.Share, stringResource(R.string.action_share)) {
                        val text = context.getString(R.string.share_text, series.title, AppConfig.seriesShareUrl(series.id))
                        context.startActivity(
                            Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null),
                        )
                    }
                    if (isOwner) {
                        ActionIcon(Icons.Outlined.Edit, stringResource(R.string.action_manage)) { onManage(series.id) }
                    } else {
                        ActionIcon(Icons.Outlined.Flag, stringResource(R.string.action_report), onReport)
                    }
                }
                series.creator?.let { creator ->
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(DramixColors.Surface)
                            .clickable { onCreator(creator.id) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(creator.avatarUrl, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(creator.shownName, style = MaterialTheme.typography.titleSmall)
                            Text("@${creator.username}", style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary)
                        }
                    }
                }
                if (series.description.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(series.description, style = MaterialTheme.typography.bodyMedium, color = DramixColors.TextSecondary, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.episodes), style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
            }
        }
        items(episodes, key = { it.id }) { ep ->
            EpisodeRow(series, ep, isCurrent = ep.id == resumeEpisodeId) { onPlay(series.id, ep.id) }
        }
    }
}

@Composable
private fun ActionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary)
    }
}

@Composable
fun EpisodeRow(series: Series, ep: Episode, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(64.dp).aspectRatio(9f / 16f).clip(MaterialTheme.shapes.small).background(DramixColors.SurfaceHigh)) {
            AsyncImage(series.coverUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.7f)
            Text(
                ep.number.toString(), style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.episode_number, ep.number),
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) DramixColors.Accent else DramixColors.TextSecondary,
            )
            Text(ep.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(ep.durationSec?.let { Format.duration(it.toLong()) }, stringResource(R.string.views_short, Format.compactCount(ep.viewsCount)))
                    .joinToString("  •  "),
                style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary,
            )
        }
        Icon(Icons.Filled.PlayArrow, null, tint = if (isCurrent) DramixColors.Accent else DramixColors.TextSecondary)
    }
}
