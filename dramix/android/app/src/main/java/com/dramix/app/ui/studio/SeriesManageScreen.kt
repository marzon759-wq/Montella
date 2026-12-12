package com.dramix.app.ui.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PillButton
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.components.SecondaryButton
import com.dramix.app.core.designsystem.components.StatusChip
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.ReviewStatus
import com.dramix.app.data.model.UploadStatus
import com.dramix.app.data.upload.UploadState
import com.dramix.app.ui.common.DramixTopBar
import com.dramix.app.ui.common.SnackbarEvents

private val VIDEO_TYPES = arrayOf("video/mp4", "video/quicktime")

@Composable
fun SeriesManageScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onPreview: (String) -> Unit,
    vm: SeriesManageViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val uploads by vm.uploadStates.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SnackbarEvents(vm.messages, snackbar)
    var adding by rememberSaveable { mutableStateOf(false) }
    var confirmDeleteSeries by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf<Episode?>(null) }

    LaunchedEffect(s.deleted) { if (s.deleted) onBack() }

    val replacePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val ep = replacing
        if (uri != null && ep != null) vm.replaceVideo(ep, uri)
        replacing = null
    }

    Scaffold(
        containerColor = DramixColors.Black,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            DramixTopBar(s.series?.title ?: "", onBack) {
                if (s.series != null) {
                    IconButton(onClick = { onEdit(vm.seriesId) }) { Icon(Icons.Outlined.Edit, stringResource(R.string.action_edit)) }
                    IconButton(onClick = { confirmDeleteSeries = true }) { Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete)) }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.series != null -> {
                    val series = s.series!!
                    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    series.coverUrl, null, Modifier.width(84.dp).aspectRatio(2f / 3f).clip(MaterialTheme.shapes.medium),
                                    contentScale = ContentScale.Crop,
                                )
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f)) {
                                    StatusChip(series.status)
                                    Spacer(Modifier.height(6.dp))
                                    Text(stringResource(series.category.labelRes), style = MaterialTheme.typography.labelLarge, color = DramixColors.TextSecondary)
                                    Text(
                                        stringResource(R.string.views_likes, Format.compactCount(series.viewsCount), Format.compactCount(series.likesCount)),
                                        style = MaterialTheme.typography.labelMedium, color = DramixColors.TextTertiary,
                                    )
                                    Text(stringResource(statusHelp(series.status)), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary)
                                }
                            }
                            series.rejectionReason?.takeIf { series.status in setOf(ReviewStatus.REJECTED, ReviewStatus.REMOVED) }?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(stringResource(R.string.manage_reason, it), color = DramixColors.Error, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (series.status == ReviewStatus.APPROVED) {
                                    SecondaryButton(stringResource(R.string.action_watch), { onPreview(series.id) }, Modifier.weight(1f), icon = Icons.Outlined.Visibility)
                                }
                                SecondaryButton(
                                    stringResource(R.string.manage_add_episode), { adding = true }, Modifier.weight(1f),
                                    enabled = series.status != ReviewStatus.REMOVED && !s.busy, icon = Icons.Filled.Add,
                                )
                            }
                        }
                        if (s.canSubmit) {
                            item {
                                PrimaryButton(stringResource(R.string.manage_submit), vm::submit, loading = s.busy, icon = Icons.AutoMirrored.Outlined.Send)
                                Text(stringResource(R.string.manage_submit_hint), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextTertiary, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                        item { Text(stringResource(R.string.episodes), style = MaterialTheme.typography.titleLarge) }
                        if (s.episodes.isEmpty()) {
                            item { Text(stringResource(R.string.manage_no_episodes), color = DramixColors.TextSecondary) }
                        }
                        items(s.episodes, key = { it.id }) { ep ->
                            ManageEpisodeRow(
                                ep, uploads[ep.id],
                                onRetry = { vm.retry(ep) },
                                onCancel = { vm.cancelUpload(ep) },
                                onReplace = { replacing = ep; replacePicker.launch(VIDEO_TYPES) },
                                onDelete = { vm.deleteEpisode(ep) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        AddEpisodeDialog(
            suggestedNumber = s.nextEpisodeNumber,
            busy = s.busy,
            onDismiss = { adding = false },
            onConfirm = { number, title, uri -> vm.addEpisode(number, title, uri) { ok -> if (ok) adding = false } },
        )
    }
    if (confirmDeleteSeries) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSeries = false },
            title = { Text(stringResource(R.string.manage_delete_series_title)) },
            text = { Text(stringResource(R.string.manage_delete_series_message)) },
            confirmButton = { TextButton(onClick = { confirmDeleteSeries = false; vm.deleteSeries() }) { Text(stringResource(R.string.action_delete), color = DramixColors.Error) } },
            dismissButton = { TextButton(onClick = { confirmDeleteSeries = false }) { Text(stringResource(R.string.action_cancel)) } },
            containerColor = DramixColors.SurfaceHigh,
        )
    }
}

private fun statusHelp(status: ReviewStatus) = when (status) {
    ReviewStatus.DRAFT -> R.string.status_help_draft
    ReviewStatus.PENDING -> R.string.status_help_pending
    ReviewStatus.APPROVED -> R.string.status_help_approved
    ReviewStatus.REJECTED -> R.string.status_help_rejected
    ReviewStatus.REMOVED -> R.string.status_help_removed
}

@Composable
private fun ManageEpisodeRow(
    ep: Episode,
    upload: UploadState?,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val editable = ep.status in setOf(ReviewStatus.DRAFT, ReviewStatus.REJECTED)
    Column(Modifier.fillMaxWidth().background(DramixColors.Surface, MaterialTheme.shapes.medium).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.episode_number_title, ep.number, ep.title), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(ep.status)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            upload is UploadState.Uploading || upload == UploadState.Queued -> stringResource(R.string.upload_in_progress)
                            ep.uploadStatus == UploadStatus.UPLOADED -> ep.durationSec?.let { Format.duration(it.toLong()) } ?: ""
                            else -> stringResource(R.string.upload_missing_video)
                        },
                        style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary,
                    )
                }
            }
            if (editable) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.cd_more)) }
                    DropdownMenu(menu, { menu = false }, Modifier.background(DramixColors.SurfaceHigh)) {
                        DropdownMenuItem(
                            text = { Text(stringResource(if (ep.uploadStatus == UploadStatus.UPLOADED) R.string.manage_replace_video else R.string.manage_choose_video)) },
                            leadingIcon = { Icon(Icons.Outlined.CloudUpload, null) },
                            onClick = { menu = false; onReplace() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                            onClick = { menu = false; onDelete() },
                        )
                    }
                }
            }
        }
        ep.rejectionReason?.takeIf { ep.status == ReviewStatus.REJECTED }?.let {
            Text(stringResource(R.string.manage_reason, it), color = DramixColors.Error, style = MaterialTheme.typography.bodySmall)
        }
        when (upload) {
            UploadState.Queued -> {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = DramixColors.Accent, trackColor = DramixColors.SurfaceHighest)
                Text(stringResource(R.string.upload_waiting_network), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary)
            }
            is UploadState.Uploading -> {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { upload.progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(MaterialTheme.shapes.small),
                    color = DramixColors.Accent, trackColor = DramixColors.SurfaceHighest,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (upload.finalizing) stringResource(R.string.upload_finalizing) else "${(upload.progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel), color = DramixColors.TextSecondary) }
                }
            }
            is UploadState.Failed -> {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(upload.messageRes), color = DramixColors.Error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    PillButton(stringResource(R.string.action_retry), onRetry)
                }
            }
            UploadState.Done, null -> Unit
        }
    }
}

@Composable
private fun AddEpisodeDialog(
    suggestedNumber: Int,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, String, Uri) -> Unit,
) {
    var number by rememberSaveable { mutableStateOf(suggestedNumber.toString()) }
    var title by rememberSaveable { mutableStateOf("") }
    var video by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) video = uri }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = DramixColors.SurfaceHigh,
        title = { Text(stringResource(R.string.manage_add_episode)) },
        text = {
            Column {
                DramixTextField(
                    number, { v -> number = v.filter(Char::isDigit).take(3) }, stringResource(R.string.field_episode_number),
                    Modifier.fillMaxWidth(), keyboardType = KeyboardType.Number,
                )
                DramixTextField(title, { title = it }, stringResource(R.string.field_episode_title), Modifier.fillMaxWidth(), maxLength = 80)
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(DramixColors.Surface)
                        .clickable { picker.launch(VIDEO_TYPES) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.CloudUpload, null, Modifier.size(22.dp), tint = if (video != null) DramixColors.Success else DramixColors.TextSecondary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(if (video != null) R.string.manage_video_selected else R.string.manage_choose_video),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.manage_video_rules), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && video != null && title.isNotBlank() && (number.toIntOrNull() ?: 0) > 0,
                onClick = { onConfirm(number.toInt(), title, video!!) },
            ) { Text(stringResource(if (busy) R.string.manage_checking_video else R.string.action_upload), color = DramixColors.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.action_cancel)) } },
    )
}

