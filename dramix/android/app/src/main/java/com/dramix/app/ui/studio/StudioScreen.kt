package com.dramix.app.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.VideoCall
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.ErrorState
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PosterCard
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.ui.common.DramixTopBar

@Composable
fun StudioScreen(onNew: () -> Unit, onManage: (String) -> Unit, vm: StudioViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val restricted by vm.restricted.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.load() }

    Scaffold(
        containerColor = DramixColors.Black,
        topBar = { DramixTopBar(stringResource(R.string.studio_title), onBack = null) },
        floatingActionButton = {
            if (!restricted && s.series.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onNew, containerColor = DramixColors.Accent, contentColor = DramixColors.TextPrimary,
                    icon = { Icon(Icons.Filled.Add, null) }, text = { Text(stringResource(R.string.studio_new_series)) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when {
                restricted -> EmptyState(Icons.Outlined.Block, stringResource(R.string.studio_restricted_title), stringResource(R.string.error_account_restricted))
                s.loading -> LoadingState()
                s.error != null -> ErrorState(s.error!!, vm::load)
                s.series.isEmpty() -> EmptyState(
                    Icons.Outlined.VideoCall,
                    stringResource(R.string.studio_empty_title),
                    stringResource(R.string.studio_empty_message),
                    actionLabel = stringResource(R.string.studio_new_series),
                    onAction = onNew,
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(110.dp),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) { GuidelinesCard() }
                    items(s.series, key = { it.id }) { PosterCard(it, { onManage(it.id) }, showStatus = true) }
                }
            }
        }
    }
}

@Composable
private fun GuidelinesCard() {
    Column(
        Modifier.fillMaxWidth().background(DramixColors.Surface, MaterialTheme.shapes.medium).padding(16.dp),
    ) {
        Text(stringResource(R.string.studio_rules_title), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        listOf(R.string.studio_rule_vertical, R.string.studio_rule_length, R.string.studio_rule_format, R.string.studio_rule_review).forEach {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp), tint = DramixColors.Success)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary)
            }
        }
    }
}
