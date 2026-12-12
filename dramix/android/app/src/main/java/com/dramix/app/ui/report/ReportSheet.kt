package com.dramix.app.ui.report

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.core.result.appError
import com.dramix.app.core.util.Validators
import com.dramix.app.data.model.ReportReason
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.data.repository.CopyrightClaim
import com.dramix.app.data.repository.ModerationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportState(
    val reason: ReportReason? = null,
    val details: String = "",
    val claimantName: String = "",
    val claimantEmail: String = "",
    val originalUrl: String = "",
    val goodFaith: Boolean = false,
    val sending: Boolean = false,
    val sent: Boolean = false,
    @StringRes val error: Int? = null,
)

@HiltViewModel
class ReportViewModel @Inject constructor(private val moderation: ModerationRepository) : ViewModel() {
    private val _state = MutableStateFlow(ReportState())
    val state = _state.asStateFlow()

    fun update(f: (ReportState) -> ReportState) = _state.update { f(it).copy(error = null) }

    fun submit(target: ReportTarget, targetId: String) {
        val s = _state.value
        val reason = s.reason ?: return _state.update { it.copy(error = R.string.report_choose_reason) }
        val claim = if (reason == ReportReason.COPYRIGHT) {
            if (s.claimantName.isBlank() || !Validators.isEmail(s.claimantEmail) || !s.goodFaith) {
                return _state.update { it.copy(error = R.string.report_copyright_incomplete) }
            }
            CopyrightClaim(s.claimantName, s.claimantEmail, s.originalUrl, s.goodFaith)
        } else null
        viewModelScope.launch {
            _state.update { it.copy(sending = true) }
            moderation.report(target, targetId, reason, s.details, claim)
                .onSuccess { _state.update { it.copy(sending = false, sent = true) } }
                .onFailure { t -> _state.update { it.copy(sending = false, error = t.appError.messageRes) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(
    target: ReportTarget,
    targetId: String,
    onDismiss: () -> Unit,
    vm: ReportViewModel = hiltViewModel(key = "report_$targetId"),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(s.sent) {
        if (s.sent) {
            android.widget.Toast.makeText(context, R.string.msg_report_sent, android.widget.Toast.LENGTH_LONG).show()
            onDismiss()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = DramixColors.Surface) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
                .navigationBarsPadding().imePadding(),
        ) {
            Text(stringResource(R.string.report_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.report_subtitle), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary)
            Spacer(Modifier.height(12.dp))
            ReportReason.entries.forEach { reason ->
                Row(
                    Modifier.fillMaxWidth().clickable { vm.update { it.copy(reason = reason) } }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = s.reason == reason,
                        onClick = { vm.update { it.copy(reason = reason) } },
                        colors = RadioButtonDefaults.colors(selectedColor = DramixColors.Accent),
                    )
                    Text(stringResource(reason.labelRes), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(8.dp))
            DramixTextField(
                s.details, { v -> vm.update { it.copy(details = v) } }, stringResource(R.string.report_details),
                Modifier.fillMaxWidth(), singleLine = false, minLines = 3, maxLength = 2000,
            )
            if (s.reason == ReportReason.COPYRIGHT) {
                Text(stringResource(R.string.report_copyright_intro), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                DramixTextField(s.claimantName, { v -> vm.update { it.copy(claimantName = v) } }, stringResource(R.string.report_claimant_name), Modifier.fillMaxWidth(), maxLength = 120)
                DramixTextField(s.claimantEmail, { v -> vm.update { it.copy(claimantEmail = v) } }, stringResource(R.string.field_email), Modifier.fillMaxWidth(), keyboardType = KeyboardType.Email)
                DramixTextField(s.originalUrl, { v -> vm.update { it.copy(originalUrl = v) } }, stringResource(R.string.report_original_url), Modifier.fillMaxWidth(), keyboardType = KeyboardType.Uri)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(s.goodFaith, { v -> vm.update { it.copy(goodFaith = v) } }, colors = CheckboxDefaults.colors(checkedColor = DramixColors.Accent))
                    Text(stringResource(R.string.report_good_faith), style = MaterialTheme.typography.bodySmall)
                }
            }
            s.error?.let { Text(stringResource(it), color = DramixColors.Error, modifier = Modifier.padding(vertical = 6.dp)) }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(stringResource(R.string.action_send_report), { vm.submit(target, targetId) }, loading = s.sending)
            Spacer(Modifier.height(16.dp))
        }
    }
}
