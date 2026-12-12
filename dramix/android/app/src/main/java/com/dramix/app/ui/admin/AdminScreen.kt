package com.dramix.app.ui.admin

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PillButton
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.ContentLanguages
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Report
import com.dramix.app.data.model.ReportReason
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.data.model.Series
import com.dramix.app.data.repository.PendingEpisode
import com.dramix.app.ui.common.DramixTopBar
import com.dramix.app.ui.common.SnackbarEvents

/** Pending decision that needs a typed reason. */
private data class ReasonRequest(val titleRes: Int, val onConfirm: (String) -> Unit)

@Composable
fun AdminScreen(onBack: () -> Unit, onSeries: (String) -> Unit, vm: AdminViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SnackbarEvents(vm.messages, snackbar)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var preview by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf<ReasonRequest?>(null) }

    Scaffold(
        containerColor = DramixColors.Black,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { DramixTopBar(stringResource(R.string.admin_title), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (!s.isAdmin) {
                EmptyState(Icons.Outlined.Block, stringResource(R.string.error_forbidden), "")
                return@Column
            }
            TabRow(
                selectedTabIndex = tab, containerColor = DramixColors.Black,
                indicator = { TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(it[tab]), color = DramixColors.Accent) },
            ) {
                listOf(
                    stringResource(R.string.admin_tab_series, s.series.size),
                    stringResource(R.string.admin_tab_episodes, s.episodes.size),
                    stringResource(R.string.admin_tab_reports, s.reports.size),
                ).forEachIndexed { i, label -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) }) }
            }
            Box(Modifier.weight(1f)) {
                when {
                    s.loading -> LoadingState()
                    s.error != null -> ErrorState(s.error!!, vm::load)
                    tab == 0 -> Queue(s.series.isEmpty()) {
                        items(s.series, key = { it.id }) { series ->
                            SeriesReviewCard(
                                series, s.seriesEpisodes[series.id], busy = s.busyId == series.id,
                                onExpand = { vm.expandSeries(series.id) },
                                onPreview = { preview = it },
                                onApprove = { vm.reviewSeries(series.id, true, null) },
                                onReject = { reason = ReasonRequest(R.string.admin_reject_reason) { r -> vm.reviewSeries(series.id, false, r) } },
                                onRemove = { reason = ReasonRequest(R.string.admin_remove_reason) { r -> vm.removeSeries(series.id, r) } },
                            )
                        }
                    }
                    tab == 1 -> Queue(s.episodes.isEmpty()) {
                        items(s.episodes, key = { it.id }) { ep ->
                            EpisodeReviewCard(
                                ep, busy = s.busyId == ep.id,
                                onPreview = { ep.videoUrl?.let { preview = it } },
                                onApprove = { vm.reviewEpisode(ep.id, true, null) },
                                onReject = { reason = ReasonRequest(R.string.admin_reject_reason) { r -> vm.reviewEpisode(ep.id, false, r) } },
                            )
                        }
                    }
                    else -> Queue(s.reports.isEmpty()) {
                        items(s.reports, key = { it.id }) { report ->
                            ReportCard(
                                report, busy = s.busyId == report.id,
                                onOpen = { if (report.targetType == ReportTarget.SERIES) onSeries(report.targetId) },
                                onRemove = { reason = ReasonRequest(R.string.admin_remove_reason) { r -> vm.removeReported(report, r) } },
                                onRestrict = { reason = ReasonRequest(R.string.admin_restrict_reason) { r -> vm.restrictOwner(report, r) } },
                                onDismiss = { vm.dismissReport(report) },
                            )
                        }
                    }
                }
            }
        }
    }

    preview?.let { url -> VideoPreviewDialog(url) { preview = null } }
    reason?.let { req -> ReasonDialog(req.titleRes, onDismiss = { reason = null }, onConfirm = { req.onConfirm(it); reason = null }) }
}

@Composable
private fun Queue(empty: Boolean, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    if (empty) {
        EmptyState(Icons.Outlined.CheckCircle, stringResource(R.string.admin_queue_empty), "")
    } else {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().background(DramixColors.Surface, MaterialTheme.shapes.medium).padding(14.dp)) { content() }
}

@Composable
private fun ActionRow(busy: Boolean, vararg actions: Pair<String, () -> Unit>) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEachIndexed { i, (label, action) ->
            PillButton(label, action, filled = i == 0, enabled = !busy)
        }
    }
}

@Composable
private fun SeriesReviewCard(
    series: Series,
    episodes: List<Episode>?,
    busy: Boolean,
    onExpand: () -> Unit,
    onPreview: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onRemove: () -> Unit,
) {
    Card {
        Row {
            AsyncImage(series.coverUrl, null, Modifier.width(70.dp).aspectRatio(2f / 3f).clip(MaterialTheme.shapes.small), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(series.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    "@${series.creator?.username.orEmpty()} • ${stringResource(series.category.labelRes)} • ${ContentLanguages.displayName(series.language)}",
                    style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary,
                )
                Text(
                    stringResource(if (series.rightsConfirmed) R.string.admin_rights_yes else R.string.admin_rights_no),
                    style = MaterialTheme.typography.labelSmall, color = if (series.rightsConfirmed) DramixColors.Success else DramixColors.Error,
                )
                if (series.description.isNotBlank()) Text(series.description, style = MaterialTheme.typography.bodySmall, maxLines = 4)
            }
        }
        if (episodes == null) {
            TextButton(onClick = onExpand) { Text(stringResource(R.string.admin_show_episodes), color = DramixColors.Gold) }
        } else {
            episodes.forEach { ep ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = ep.videoUrl != null) { ep.videoUrl?.let(onPreview) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.PlayCircle, null, tint = DramixColors.Gold)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.episode_number_title, ep.number, ep.title), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Text(ep.durationSec?.let { Format.duration(it.toLong()) } ?: "—", style = MaterialTheme.typography.labelSmall, color = DramixColors.TextSecondary)
                }
            }
        }
        ActionRow(
            busy,
            stringResource(R.string.admin_approve) to onApprove,
            stringResource(R.string.admin_reject) to onReject,
            stringResource(R.string.admin_remove) to onRemove,
        )
    }
}

@Composable
private fun EpisodeReviewCard(ep: PendingEpisode, busy: Boolean, onPreview: () -> Unit, onApprove: () -> Unit, onReject: () -> Unit) {
    Card {
        Row(Modifier.clickable(onClick = onPreview), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PlayCircle, null, tint = DramixColors.Gold)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(ep.series?.title.orEmpty(), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.episode_number_title, ep.number, ep.title), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary)
            }
        }
        ActionRow(busy, stringResource(R.string.admin_approve) to onApprove, stringResource(R.string.admin_reject) to onReject)
    }
}

@Composable
private fun ReportCard(report: Report, busy: Boolean, onOpen: () -> Unit, onRemove: () -> Unit, onRestrict: () -> Unit, onDismiss: () -> Unit) {
    Card {
        Text(
            "${stringResource(report.reason.labelRes)} • ${report.targetType.name.lowercase()}",
            style = MaterialTheme.typography.titleSmall,
            color = if (report.reason == ReportReason.COPYRIGHT || report.reason == ReportReason.MINOR_SAFETY) DramixColors.Error else DramixColors.TextPrimary,
        )
        Text(Format.relativeTime(report.createdAt), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary)
        if (report.details.isNotBlank()) Text(report.details, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        if (report.reason == ReportReason.COPYRIGHT) {
            Text(
                stringResource(R.string.admin_claimant, report.claimantName.orEmpty(), report.claimantEmail.orEmpty(), report.originalWorkUrl.orEmpty()),
                style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary, modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (report.targetType == ReportTarget.SERIES) {
            TextButton(onClick = onOpen) { Text(stringResource(R.string.admin_open_content), color = DramixColors.Gold) }
        }
        ActionRow(
            busy,
            stringResource(R.string.admin_remove) to onRemove,
            stringResource(R.string.admin_restrict) to onRestrict,
            stringResource(R.string.admin_dismiss) to onDismiss,
        )
    }
}

@Composable
private fun ReasonDialog(titleRes: Int, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DramixColors.SurfaceHigh,
        title = { Text(stringResource(titleRes)) },
        text = { DramixTextField(text, { text = it }, stringResource(R.string.admin_reason_label), Modifier.fillMaxWidth(), singleLine = false, minLines = 2, maxLength = 300) },
        confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { onConfirm(text.trim()) }) { Text(stringResource(R.string.action_confirm), color = DramixColors.Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPreviewDialog(url: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxHeight(0.85f).aspectRatio(9f / 16f).clip(MaterialTheme.shapes.large).background(DramixColors.Black)) {
            AndroidView(factory = { PlayerView(it).apply { this.player = player } }, modifier = Modifier.fillMaxSize())
        }
    }
}

