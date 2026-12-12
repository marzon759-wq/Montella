package com.dramix.app.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.LoadingState
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.ContentLanguages
import com.dramix.app.ui.common.DramixTopBar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesEditorScreen(onBack: () -> Unit, onSaved: (String) -> Unit, vm: SeriesEditorViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.update { it.copy(newCover = uri) }
    }
    LaunchedEffect(s.savedSeriesId) { s.savedSeriesId?.let(onSaved) }

    Scaffold(
        containerColor = DramixColors.Black,
        topBar = { DramixTopBar(stringResource(if (vm.seriesId == null) R.string.editor_new_title else R.string.editor_edit_title), onBack) },
    ) { padding ->
        if (s.loading) {
            LoadingState(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            // Cover
            Box(
                Modifier.align(Alignment.CenterHorizontally).width(180.dp).aspectRatio(2f / 3f).clip(MaterialTheme.shapes.large)
                    .background(DramixColors.Surface).border(1.dp, DramixColors.Outline, MaterialTheme.shapes.large)
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center,
            ) {
                val model = s.newCover ?: s.coverUrl
                if (model != null) {
                    AsyncImage(model, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.AddPhotoAlternate, null, tint = DramixColors.TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text(stringResource(R.string.editor_add_cover), style = MaterialTheme.typography.labelMedium, color = DramixColors.TextSecondary)
                    }
                }
            }
            Text(
                stringResource(R.string.editor_cover_hint), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp, bottom = 16.dp),
            )
            if (s.isPublished) {
                Text(stringResource(R.string.editor_rereview_note), style = MaterialTheme.typography.bodySmall, color = DramixColors.Warning)
                Spacer(Modifier.height(8.dp))
            }
            DramixTextField(
                s.title, { v -> vm.update { it.copy(title = v) } }, stringResource(R.string.field_series_title), Modifier.fillMaxWidth(),
                error = s.titleError?.let { stringResource(it) }, maxLength = 80,
            )
            DramixTextField(
                s.description, { v -> vm.update { it.copy(description = v) } }, stringResource(R.string.field_description),
                Modifier.fillMaxWidth(), singleLine = false, minLines = 4, maxLength = 1000,
            )
            Text(stringResource(R.string.field_category), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { c ->
                    FilterChip(
                        selected = s.category == c,
                        onClick = { vm.update { it.copy(category = c) } },
                        label = { Text(stringResource(c.labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DramixColors.Accent, selectedLabelColor = DramixColors.TextPrimary),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LanguagePicker(s.language) { code -> vm.update { it.copy(language = code) } }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.editor_ai_label), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.editor_ai_hint), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary)
                }
                Switch(s.aiGenerated, { v -> vm.update { it.copy(aiGenerated = v) } }, colors = SwitchDefaults.colors(checkedTrackColor = DramixColors.Accent))
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().background(DramixColors.Surface, MaterialTheme.shapes.medium).padding(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Checkbox(s.rightsConfirmed, { v -> vm.update { it.copy(rightsConfirmed = v) } }, colors = CheckboxDefaults.colors(checkedColor = DramixColors.Accent))
                Text(stringResource(R.string.editor_rights_statement), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp, end = 8.dp))
            }
            s.error?.let { Text(stringResource(it), color = DramixColors.Error, modifier = Modifier.padding(top = 10.dp)) }
            Spacer(Modifier.height(16.dp))
            PrimaryButton(stringResource(R.string.action_save), vm::save, loading = s.saving)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun LanguagePicker(selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(DramixColors.Surface).clickable { open = true }.padding(16.dp),
        ) {
            Text(stringResource(R.string.field_language), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text(ContentLanguages.displayName(selected), color = DramixColors.Gold)
        }
        DropdownMenu(open, { open = false }, Modifier.background(DramixColors.SurfaceHigh)) {
            ContentLanguages.all.forEach { code ->
                DropdownMenuItem(text = { Text(ContentLanguages.displayName(code)) }, onClick = { onSelect(code); open = false })
            }
        }
    }
}
