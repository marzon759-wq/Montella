package com.dramix.app.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.Avatar
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PillButton
import com.dramix.app.core.designsystem.components.PosterCard
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.components.SecondaryButton
import com.dramix.app.core.designsystem.components.StatItem
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.util.Format
import com.dramix.app.data.model.CreatorSummary
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.ui.common.DramixTopBar
import com.dramix.app.ui.report.ReportSheet

@Composable
fun ProfileScreen(
    onBack: (() -> Unit)?,
    onSeries: (String) -> Unit,
    onEdit: () -> Unit,
    onSettings: () -> Unit,
    onSaved: () -> Unit,
    onHistory: () -> Unit,
    onFollows: (userId: String, type: String) -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    var reporting by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (s.isMe) vm.load() }
    ProfileContent(
        s, onBack, onSeries, onEdit, onSettings, onSaved, onHistory, onFollows,
        onReport = { reporting = true }, onToggleFollow = vm::toggleFollow, onRetry = vm::load,
    )
    if (reporting) ReportSheet(ReportTarget.USER, vm.userId, onDismiss = { reporting = false })
}

@Composable
internal fun ProfileContent(
    s: ProfileState,
    onBack: (() -> Unit)?,
    onSeries: (String) -> Unit,
    onEdit: () -> Unit,
    onSettings: () -> Unit,
    onSaved: () -> Unit,
    onHistory: () -> Unit,
    onFollows: (userId: String, type: String) -> Unit,
    onReport: () -> Unit,
    onToggleFollow: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        containerColor = DramixColors.Black,
        topBar = {
            DramixTopBar(s.profile?.let { "@${it.username}" } ?: "", onBack) {
                if (s.isMe) {
                    IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings_title)) }
                } else if (s.profile != null) {
                    IconButton(onClick = onReport) { Icon(Icons.Outlined.Flag, stringResource(R.string.action_report)) }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error, onRetry)
                s.profile != null -> {
                    val p = s.profile!!
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(110.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Avatar(p.avatarUrl, 96.dp)
                                Spacer(Modifier.height(12.dp))
                                Text(p.shownName, style = MaterialTheme.typography.headlineSmall)
                                Text("@${p.username}", style = MaterialTheme.typography.labelLarge, color = DramixColors.TextSecondary)
                                if (p.bio.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(p.bio, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = DramixColors.TextSecondary)
                                }
                                Spacer(Modifier.height(16.dp))
                                Row(horizontalArrangement = Arrangement.Center) {
                                    StatItem(Format.compactCount(p.followersCount), stringResource(R.string.followers)) { onFollows(p.id, "followers") }
                                    StatItem(Format.compactCount(p.followingCount), stringResource(R.string.following)) { onFollows(p.id, "following") }
                                    StatItem(Format.compactCount(s.stats.totalViews), stringResource(R.string.total_views))
                                    StatItem(Format.compactCount(s.stats.totalLikes), stringResource(R.string.total_likes))
                                }
                                Spacer(Modifier.height(16.dp))
                                if (s.isMe) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        SecondaryButton(stringResource(R.string.action_edit_profile), onEdit, Modifier.weight(1f))
                                        SecondaryButton(stringResource(R.string.saved_title), onSaved, icon = Icons.Outlined.Bookmarks)
                                        SecondaryButton(stringResource(R.string.history_title), onHistory, icon = Icons.Outlined.History)
                                    }
                                } else {
                                    PillButton(
                                        stringResource(if (s.following) R.string.action_unfollow else R.string.action_follow),
                                        onToggleFollow, filled = !s.following, enabled = !s.followBusy,
                                    )
                                }
                                Spacer(Modifier.height(20.dp))
                                Text(
                                    stringResource(R.string.profile_published_series, s.stats.seriesCount),
                                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        if (s.series.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(stringResource(R.string.profile_no_series), color = DramixColors.TextSecondary, modifier = Modifier.padding(vertical = 24.dp), textAlign = TextAlign.Center)
                            }
                        }
                        items(s.series, key = { it.id }) { PosterCard(it, { onSeries(it.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
fun EditProfileScreen(onBack: () -> Unit, vm: EditProfileViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::pickAvatar) }
    LaunchedEffect(s.saved) { if (s.saved) onBack() }
    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(stringResource(R.string.action_edit_profile), onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Box(
                Modifier.align(Alignment.CenterHorizontally).clip(CircleShape)
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) {
                Avatar(s.avatarUrl, 104.dp)
                if (s.uploadingAvatar) CircularProgressIndicator(color = DramixColors.Accent)
            }
            Text(
                stringResource(R.string.profile_change_photo), color = DramixColors.Gold, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp, bottom = 20.dp),
            )
            DramixTextField(
                s.username, { v -> vm.update { it.copy(username = com.dramix.app.core.util.Validators.normalizeUsername(v)) } },
                stringResource(R.string.field_username), Modifier.fillMaxWidth(), error = s.usernameError?.let { stringResource(it) },
                supporting = stringResource(R.string.field_username_hint),
            )
            DramixTextField(s.displayName, { v -> vm.update { it.copy(displayName = v) } }, stringResource(R.string.field_display_name), Modifier.fillMaxWidth(), maxLength = 50)
            DramixTextField(s.bio, { v -> vm.update { it.copy(bio = v) } }, stringResource(R.string.field_bio), Modifier.fillMaxWidth(), singleLine = false, minLines = 3, maxLength = 300)
            s.error?.let { Text(stringResource(it), color = DramixColors.Error) }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(stringResource(R.string.action_save), vm::save, loading = s.saving)
        }
    }
}

@Composable
fun FollowListScreen(onBack: () -> Unit, onUser: (String) -> Unit, vm: FollowListViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = DramixColors.Black,
        topBar = { DramixTopBar(stringResource(if (vm.showFollowers) R.string.followers else R.string.following), onBack) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.users.isEmpty() -> EmptyState(Icons.Outlined.People, stringResource(R.string.follow_list_empty), "")
                else -> UserList(s.users, onUser)
            }
        }
    }
}

@Composable
fun UserList(users: List<CreatorSummary>, onUser: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(users, key = { it.id }) { u -> UserRow(u) { onUser(u.id) } }
    }
}

@Composable
fun UserRow(u: CreatorSummary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(u.avatarUrl, 46.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(u.shownName, style = MaterialTheme.typography.titleSmall)
            Text("@${u.username}", style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary)
        }
    }
}

