package com.dramix.app.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dramix.app.BuildConfig
import com.dramix.app.R
import com.dramix.app.core.config.AppConfig
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.theme.DramixColors
import com.dramix.app.ui.common.DramixTopBar
import com.dramix.app.ui.common.SnackbarEvents

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String? = null, tint: Color = DramixColors.TextPrimary, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary) }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = DramixColors.TextTertiary)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelSmall, color = DramixColors.TextTertiary,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onLanguage: () -> Unit,
    onPrivacy: () -> Unit,
    onSaved: () -> Unit,
    onHistory: () -> Unit,
    onAdmin: () -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val me by vm.me.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    var confirmSignOut by remember { mutableStateOf(false) }
    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(stringResource(R.string.settings_title), onBack) }) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            SectionLabel(stringResource(R.string.settings_account))
            SettingsRow(Icons.Outlined.Person, stringResource(R.string.action_edit_profile), me?.let { "@${it.username}" }, onClick = onEditProfile)
            SettingsRow(Icons.Outlined.Bookmarks, stringResource(R.string.saved_title), onClick = onSaved)
            SettingsRow(Icons.Outlined.History, stringResource(R.string.history_title), onClick = onHistory)
            SectionLabel(stringResource(R.string.settings_app))
            SettingsRow(Icons.Outlined.Language, stringResource(R.string.language_title), currentLanguageLabel(), onClick = onLanguage)
            SettingsRow(Icons.Outlined.Security, stringResource(R.string.privacy_title), onClick = onPrivacy)
            SectionLabel(stringResource(R.string.settings_legal))
            SettingsRow(Icons.Outlined.Description, stringResource(R.string.terms_of_service)) { uri.openUri(AppConfig.termsUrl) }
            SettingsRow(Icons.Outlined.Policy, stringResource(R.string.privacy_policy)) { uri.openUri(AppConfig.privacyPolicyUrl) }
            if (me?.isAdmin == true) {
                SectionLabel(stringResource(R.string.settings_admin))
                SettingsRow(Icons.Outlined.AdminPanelSettings, stringResource(R.string.admin_title), tint = DramixColors.Gold, onClick = onAdmin)
            }
            HorizontalDivider(Modifier.padding(top = 16.dp), color = DramixColors.Outline)
            SettingsRow(Icons.AutoMirrored.Outlined.Logout, stringResource(R.string.action_sign_out), tint = DramixColors.Accent) { confirmSignOut = true }
            Text(
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.labelSmall,
                color = DramixColors.TextTertiary, modifier = Modifier.padding(20.dp),
            )
        }
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = DramixColors.SurfaceHigh,
            title = { Text(stringResource(R.string.action_sign_out)) },
            text = { Text(stringResource(R.string.sign_out_confirm)) },
            confirmButton = { TextButton(onClick = { confirmSignOut = false; vm.signOut() }) { Text(stringResource(R.string.action_sign_out), color = DramixColors.Accent) } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
private fun currentLanguageLabel(): String {
    val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    return when {
        tags.startsWith("tr") -> "Türkçe"
        tags.startsWith("en") -> "English"
        else -> stringResource(R.string.language_system)
    }
}

@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
    val options = listOf("" to stringResource(R.string.language_system), "en" to "English", "tr" to "Türkçe")
    Scaffold(containerColor = DramixColors.Black, topBar = { DramixTopBar(stringResource(R.string.language_title), onBack) }) { padding ->
        Column(Modifier.padding(padding)) {
            options.forEach { (tag, label) ->
                Row(
                    Modifier.fillMaxWidth().clickable {
                        // Persists the choice and recreates the activity in the new language.
                        AppCompatDelegate.setApplicationLocales(
                            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
                        )
                    }.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    RadioButton(selected = current == tag, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = DramixColors.Accent))
                }
            }
            Text(
                stringResource(R.string.language_content_note), style = MaterialTheme.typography.bodySmall,
                color = DramixColors.TextSecondary, modifier = Modifier.padding(20.dp),
            )
        }
    }
}

@Composable
fun PrivacySecurityScreen(onBack: () -> Unit, onChangePassword: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SnackbarEvents(vm.messages, snackbar)
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmText by remember { mutableStateOf("") }
    val confirmWord = stringResource(R.string.delete_account_confirm_word)

    Scaffold(
        containerColor = DramixColors.Black,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { DramixTopBar(stringResource(R.string.privacy_title), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            SettingsRow(Icons.Outlined.Lock, stringResource(R.string.change_password_title), onClick = onChangePassword)
            SettingsRow(Icons.Outlined.History, stringResource(R.string.history_clear), stringResource(R.string.history_clear_hint), onClick = vm::clearHistory)
            Text(
                stringResource(R.string.privacy_data_note), style = MaterialTheme.typography.bodySmall, color = DramixColors.TextSecondary,
                modifier = Modifier.padding(20.dp),
            )
            HorizontalDivider(color = DramixColors.Outline)
            SettingsRow(
                Icons.Outlined.Delete, stringResource(R.string.delete_account_title), stringResource(R.string.delete_account_hint),
                tint = DramixColors.Error,
            ) { confirmDelete = true }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!s.busy) confirmDelete = false },
            containerColor = DramixColors.SurfaceHigh,
            title = { Text(stringResource(R.string.delete_account_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.delete_account_message, confirmWord))
                    Spacer(Modifier.height(12.dp))
                    DramixTextField(confirmText, { confirmText = it }, confirmWord, Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = !s.busy && confirmText.trim().equals(confirmWord, ignoreCase = true), onClick = vm::deleteAccount) {
                    Text(stringResource(if (s.busy) R.string.deleting else R.string.action_delete), color = DramixColors.Error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }, enabled = !s.busy) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

@Composable
fun ChangePasswordScreen(onBack: () -> Unit, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    SnackbarEvents(vm.messages, snackbar)
    LaunchedEffect(s.passwordChanged) { if (s.passwordChanged) onBack() }
    Scaffold(
        containerColor = DramixColors.Black,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { DramixTopBar(stringResource(R.string.change_password_title), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding().padding(20.dp)) {
            DramixTextField(
                s.newPassword, vm::onNewPassword, stringResource(R.string.field_new_password), Modifier.fillMaxWidth(),
                isPassword = true, supporting = stringResource(R.string.field_password_hint),
            )
            DramixTextField(
                s.confirmPassword, vm::onConfirmPassword, stringResource(R.string.field_confirm_password), Modifier.fillMaxWidth(),
                isPassword = true, error = s.passwordError?.let { stringResource(it) }, imeAction = ImeAction.Done, onImeAction = vm::changePassword,
            )
            Spacer(Modifier.height(12.dp))
            PrimaryButton(stringResource(R.string.action_save), vm::changePassword, loading = s.busy)
        }
    }
}
