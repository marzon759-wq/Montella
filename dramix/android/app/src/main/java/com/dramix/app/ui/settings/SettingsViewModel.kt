package com.dramix.app.ui.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.result.appError
import com.dramix.app.core.util.Validators
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.ProfileRepository
import com.dramix.app.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val busy: Boolean = false,
    val newPassword: String = "",
    val confirmPassword: String = "",
    @StringRes val passwordError: Int? = null,
    val passwordChanged: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val social: SocialRepository,
    profiles: ProfileRepository,
) : ViewModel() {
    val me = profiles.me
    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun signOut() = viewModelScope.launch { auth.signOut() }

    fun clearHistory() = viewModelScope.launch {
        social.clearHistory()
            .onSuccess { _messages.send(R.string.msg_history_cleared) }
            .onFailure { _messages.send(it.appError.messageRes) }
    }

    fun deleteAccount() = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        auth.deleteAccount().onFailure { t ->
            _state.update { it.copy(busy = false) }
            _messages.send(t.appError.messageRes)
        }
        // On success the session is cleared and the app returns to the sign-in screen.
    }

    fun onNewPassword(v: String) = _state.update { it.copy(newPassword = v, passwordError = null) }
    fun onConfirmPassword(v: String) = _state.update { it.copy(confirmPassword = v, passwordError = null) }

    fun changePassword() {
        val s = _state.value
        when {
            !Validators.isStrongPassword(s.newPassword) -> return _state.update { it.copy(passwordError = R.string.error_password_weak_local) }
            s.newPassword != s.confirmPassword -> return _state.update { it.copy(passwordError = R.string.error_password_mismatch) }
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            auth.updatePassword(s.newPassword)
                .onSuccess {
                    _state.update { SettingsState(passwordChanged = true) }
                    _messages.send(R.string.msg_password_changed)
                }
                .onFailure { t -> _state.update { it.copy(busy = false, passwordError = t.appError.messageRes) } }
        }
    }
}
