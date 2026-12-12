package com.dramix.app.ui.player

import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.Avatar
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.Comment
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.SocialRepository
import com.dramix.app.ui.report.ReportSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CommentsState(
    val items: List<Comment> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val endReached: Boolean = false,
    val error: AppError? = null,
    val draft: String = "",
    val sending: Boolean = false,
    @StringRes val sendError: Int? = null,
)

@HiltViewModel
class CommentsViewModel @Inject constructor(
    private val social: SocialRepository,
    auth: AuthRepository,
) : ViewModel() {
    val myId = auth.currentUserId
    private var episodeId: String? = null
    private val _state = MutableStateFlow(CommentsState())
    val state = _state.asStateFlow()

    fun bind(id: String) {
        if (episodeId == id) return
        episodeId = id
        _state.value = CommentsState()
        loadMore()
    }

    fun loadMore() {
        val id = episodeId ?: return
        val s = _state.value
        if (s.loadingMore || s.endReached) return
        viewModelScope.launch {
            _state.update { it.copy(loadingMore = it.items.isNotEmpty(), error = null) }
            social.comments(id, s.items.size.toLong())
                .onSuccess { page ->
                    _state.update {
                        it.copy(
                            items = (it.items + page).distinctBy { c -> c.id }, loading = false, loadingMore = false,
                            endReached = page.size < SocialRepository.COMMENTS_PAGE,
                        )
                    }
                }
                .onFailure { t -> _state.update { it.copy(loading = false, loadingMore = false, error = t.appError) } }
        }
    }

    fun onDraft(v: String) = _state.update { it.copy(draft = v.take(500), sendError = null) }

    fun send(onAdded: () -> Unit) {
        val id = episodeId ?: return
        val text = _state.value.draft.trim()
        if (text.isEmpty() || _state.value.sending) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true) }
            social.addComment(id, text)
                .onSuccess { c ->
                    _state.update { it.copy(items = listOf(c) + it.items, draft = "", sending = false) }
                    onAdded()
                }
                .onFailure { t -> _state.update { it.copy(sending = false, sendError = t.appError.messageRes) } }
        }
    }

    fun delete(comment: Comment, onDeleted: () -> Unit) {
        viewModelScope.launch {
            social.deleteComment(comment.id).onSuccess {
                _state.update { it.copy(items = it.items - comment) }
                onDeleted()
            }.onFailure { t -> _state.update { it.copy(sendError = t.appError.messageRes) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsSheet(
    episodeId: String,
    onDismiss: () -> Unit,
    onCountChanged: (Int) -> Unit,
    onUser: (String) -> Unit,
    vm: CommentsViewModel = hiltViewModel(),
) {
    LaunchedEffect(episodeId) { vm.bind(episodeId) }
    val s by vm.state.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    val nearEnd by remember { derivedStateOf { (list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= list.layoutInfo.totalItemsCount - 4 } }
    LaunchedEffect(nearEnd) { if (nearEnd && !s.loading) vm.loadMore() }
    var reporting by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = DramixColors.Surface) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.75f).imePadding()) {
            Text(
                stringResource(R.string.comments), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
            )
            Box(Modifier.weight(1f)) {
                when {
                    s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = DramixColors.Accent)
                    s.error != null && s.items.isEmpty() -> ErrorState(s.error!!, vm::loadMore)
                    s.items.isEmpty() -> EmptyState(Icons.Outlined.ChatBubbleOutline, stringResource(R.string.comments_empty_title), stringResource(R.string.comments_empty_message))
                    else -> LazyColumn(state = list) {
                        items(s.items, key = { it.id }) { c ->
                            CommentRow(
                                c, isMine = c.userId == vm.myId,
                                onUser = { onUser(c.userId); onDismiss() },
                                onDelete = { vm.delete(c) { onCountChanged(-1) } },
                                onReport = { reporting = c.id },
                            )
                        }
                    }
                }
            }
            s.sendError?.let { Text(stringResource(it), color = DramixColors.Error, modifier = Modifier.padding(horizontal = 16.dp)) }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = s.draft,
                    onValueChange = vm::onDraft,
                    placeholder = { Text(stringResource(R.string.comment_hint)) },
                    modifier = Modifier.weight(1f),
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DramixColors.Accent, unfocusedBorderColor = DramixColors.Outline,
                        focusedContainerColor = DramixColors.SurfaceHigh, unfocusedContainerColor = DramixColors.SurfaceHigh,
                    ),
                )
                IconButton(onClick = { vm.send { onCountChanged(1) } }, enabled = s.draft.isNotBlank() && !s.sending) {
                    if (s.sending) CircularProgressIndicator(color = DramixColors.Accent, modifier = Modifier.width(20.dp))
                    else Icon(Icons.AutoMirrored.Filled.Send, stringResource(R.string.cd_send), tint = if (s.draft.isNotBlank()) DramixColors.Accent else DramixColors.TextTertiary)
                }
            }
        }
    }
    reporting?.let { ReportSheet(ReportTarget.COMMENT, it, onDismiss = { reporting = null }) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentRow(c: Comment, isMine: Boolean, onUser: () -> Unit, onDelete: () -> Unit, onReport: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = { menu = true }).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Avatar(c.author?.avatarUrl, 34.dp, Modifier.clickable(onClick = onUser))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.author?.shownName ?: "", style = MaterialTheme.typography.labelLarge, color = DramixColors.TextSecondary)
                Spacer(Modifier.width(6.dp))
                Text(Format.relativeTime(c.createdAt), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary)
            }
            Spacer(Modifier.height(2.dp))
            Text(c.body, style = MaterialTheme.typography.bodyMedium)
        }
        Box {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, modifier = Modifier.background(DramixColors.SurfaceHigh)) {
                if (isMine) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.action_delete)) }, onClick = { menu = false; onDelete() })
                } else {
                    DropdownMenuItem(text = { Text(stringResource(R.string.action_report)) }, onClick = { menu = false; onReport() })
                }
            }
        }
    }
}
