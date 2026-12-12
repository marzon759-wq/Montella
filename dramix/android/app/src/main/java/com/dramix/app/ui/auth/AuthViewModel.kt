package com.dramix.app.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.result.appError
import com.dramix.app.core.util.Validators
import com.dramix.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val username: String = "",
    val acceptedTerms: Boolean = false,
    val loading: Boolean = false,
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val usernameError: Int? = null,
    @StringRes val error: Int? = null,
    @StringRes val info: Int? = null,
)

@HiltViewModel
class AuthViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v, emailError = null, error = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, passwordError = null, error = null) }
    fun onUsername(v: String) = _state.update { it.copy(username = Validators.normalizeUsername(v), usernameError = null, error = null) }
    fun onAcceptTerms(v: Boolean) = _state.update { it.copy(acceptedTerms = v, error = null) }

    fun signIn() {
        val s = _state.value
        val emailErr = if (!Validators.isEmail(s.email)) R.string.error_email_invalid else null
        val pwErr = if (s.password.isEmpty()) R.string.error_password_required else null
        if (emailErr != null || pwErr != null) {
            _state.update { it.copy(emailError = emailErr, passwordError = pwErr) }
            return
        }
        run { auth.signIn(s.email, s.password).exceptionOrNull() }
    }

    fun signUp() {
        val s = _state.value
        val emailErr = if (!Validators.isEmail(s.email)) R.string.error_email_invalid else null
        val pwErr = if (!Validators.isStrongPassword(s.password)) R.string.error_password_weak_local else null
        val userErr = if (!Validators.isUsername(s.username)) R.string.error_username_invalid else null
        if (emailErr != null || pwErr != null || userErr != null) {
            _state.update { it.copy(emailError = emailErr, passwordError = pwErr, usernameError = userErr) }
            return
        }
        if (!s.acceptedTerms) {
            _state.update { it.copy(error = R.string.error_accept_terms) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, info = null) }
            auth.signUp(s.email, s.password, s.username)
                .onSuccess { needsConfirm ->
                    _state.update {
                        it.copy(loading = false, info = if (needsConfirm) R.string.info_confirm_email else null)
                    }
                }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError.messageRes) } }
        }
    }

    fun sendReset() {
        val s = _state.value
        if (!Validators.isEmail(s.email)) {
            _state.update { it.copy(emailError = R.string.error_email_invalid) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, info = null) }
            auth.sendPasswordReset(s.email)
                .onSuccess { _state.update { it.copy(loading = false, info = R.string.info_reset_sent) } }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError.messageRes) } }
        }
    }

    private fun run(block: suspend () -> Throwable?) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, info = null) }
            val failure = block()
            _state.update { it.copy(loading = false, error = failure?.appError?.messageRes) }
        }
    }
}
