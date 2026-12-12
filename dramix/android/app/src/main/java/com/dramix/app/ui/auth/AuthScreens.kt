package com.dramix.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dramix.app.R
import com.dramix.app.core.config.AppConfig
import com.dramix.app.core.designsystem.components.DramixTextField
import com.dramix.app.core.designsystem.components.EmptyState
import com.dramix.app.core.designsystem.components.LinkButton
import com.dramix.app.core.designsystem.components.PrimaryButton
import com.dramix.app.core.designsystem.theme.DramixColors

@Composable
private fun AuthLayout(onBack: (() -> Unit)?, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(DramixColors.AccentDeep.copy(alpha = 0.35f), DramixColors.Black, DramixColors.Black)),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Brand() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(56.dp), tint = androidx.compose.ui.graphics.Color.Unspecified)
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun Messages(error: Int?, info: Int?) {
    if (error != null) {
        Text(stringResource(error), color = DramixColors.Error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
    }
    if (info != null) {
        Text(stringResource(info), color = DramixColors.Success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
    }
}

@Composable
fun LoginScreen(onRegister: () -> Unit, onForgot: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    LoginContent(s, vm::onEmail, vm::onPassword, vm::signIn, onRegister, onForgot)
}

@Composable
internal fun LoginContent(
    s: AuthUiState,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    onForgot: () -> Unit,
) {
    AuthLayout(onBack = null) {
        Brand()
        Spacer(Modifier.height(40.dp))
        Text(stringResource(R.string.login_title), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.login_subtitle), color = DramixColors.TextSecondary)
        Spacer(Modifier.height(32.dp))
        DramixTextField(
            s.email, onEmail, stringResource(R.string.field_email), Modifier.fillMaxWidth(),
            error = s.emailError?.let { stringResource(it) }, keyboardType = KeyboardType.Email,
        )
        DramixTextField(
            s.password, onPassword, stringResource(R.string.field_password), Modifier.fillMaxWidth(),
            error = s.passwordError?.let { stringResource(it) }, isPassword = true,
            imeAction = ImeAction.Done, onImeAction = onSignIn,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            LinkButton(stringResource(R.string.action_forgot_password), onForgot)
        }
        Messages(s.error, s.info)
        Spacer(Modifier.height(8.dp))
        PrimaryButton(stringResource(R.string.action_sign_in), onSignIn, loading = s.loading)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.login_no_account), color = DramixColors.TextSecondary)
            LinkButton(stringResource(R.string.action_sign_up), onRegister)
        }
    }
}

@Composable
fun RegisterScreen(onBack: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    AuthLayout(onBack = onBack) {
        Text(stringResource(R.string.register_title), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.register_subtitle), color = DramixColors.TextSecondary)
        Spacer(Modifier.height(28.dp))
        DramixTextField(
            s.username, vm::onUsername, stringResource(R.string.field_username), Modifier.fillMaxWidth(),
            error = s.usernameError?.let { stringResource(it) }, supporting = stringResource(R.string.field_username_hint),
        )
        DramixTextField(
            s.email, vm::onEmail, stringResource(R.string.field_email), Modifier.fillMaxWidth(),
            error = s.emailError?.let { stringResource(it) }, keyboardType = KeyboardType.Email,
        )
        DramixTextField(
            s.password, vm::onPassword, stringResource(R.string.field_password), Modifier.fillMaxWidth(),
            error = s.passwordError?.let { stringResource(it) }, supporting = stringResource(R.string.field_password_hint),
            isPassword = true, imeAction = ImeAction.Done, onImeAction = vm::signUp,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                s.acceptedTerms, vm::onAcceptTerms,
                colors = CheckboxDefaults.colors(checkedColor = DramixColors.Accent),
            )
            val terms = stringResource(R.string.terms_of_service)
            val privacy = stringResource(R.string.privacy_policy)
            val text = buildAnnotatedString {
                append(stringResource(R.string.register_accept_prefix) + " ")
                pushStringAnnotation("url", AppConfig.termsUrl)
                withStyle(SpanStyle(color = DramixColors.Gold)) { append(terms) }
                pop()
                append(" & ")
                pushStringAnnotation("url", AppConfig.privacyPolicyUrl)
                withStyle(SpanStyle(color = DramixColors.Gold)) { append(privacy) }
                pop()
            }
            @Suppress("DEPRECATION")
            ClickableText(
                text,
                style = MaterialTheme.typography.bodySmall.copy(color = DramixColors.TextSecondary),
                onClick = { offset ->
                    text.getStringAnnotations("url", offset, offset).firstOrNull()?.let { uri.openUri(it.item) }
                        ?: vm.onAcceptTerms(!s.acceptedTerms)
                },
            )
        }
        Messages(s.error, s.info)
        Spacer(Modifier.height(8.dp))
        PrimaryButton(stringResource(R.string.action_create_account), vm::signUp, loading = s.loading)
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    AuthLayout(onBack = onBack) {
        Text(stringResource(R.string.forgot_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.forgot_subtitle), color = DramixColors.TextSecondary)
        Spacer(Modifier.height(28.dp))
        DramixTextField(
            s.email, vm::onEmail, stringResource(R.string.field_email), Modifier.fillMaxWidth(),
            error = s.emailError?.let { stringResource(it) }, keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done, onImeAction = vm::sendReset,
        )
        Messages(s.error, s.info)
        Spacer(Modifier.height(8.dp))
        PrimaryButton(stringResource(R.string.action_send_reset), vm::sendReset, loading = s.loading)
    }
}

/** Shown in builds where local.properties was not filled in with the Supabase project. */
@Composable
fun SetupRequiredScreen() {
    Box(Modifier.fillMaxSize().background(DramixColors.Black).statusBarsPadding()) {
        EmptyState(
            icon = Icons.Outlined.Settings,
            title = stringResource(R.string.setup_title),
            message = stringResource(R.string.setup_message),
        )
    }
}

