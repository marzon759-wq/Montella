package com.dramix.app.data.repository

import android.content.Intent
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.AppException
import com.dramix.app.core.result.safeCall
import com.dramix.app.core.util.Validators
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AuthState {
    data object Loading : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val userId: String, val email: String?) : AuthState
}

@Singleton
class AuthRepository @Inject constructor(private val supabase: SupabaseClient) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val authState: StateFlow<AuthState> = supabase.auth.sessionStatus.map { status ->
        when (status) {
            is SessionStatus.Authenticated -> status.session.user?.let { AuthState.SignedIn(it.id, it.email) }
                ?: AuthState.SignedOut
            is SessionStatus.NotAuthenticated -> AuthState.SignedOut
            is SessionStatus.Initializing -> AuthState.Loading
            // Refresh failed (usually offline): keep the cached session; it is retried automatically.
            is SessionStatus.RefreshFailure -> supabase.auth.currentUserOrNull()
                ?.let { AuthState.SignedIn(it.id, it.email) } ?: AuthState.SignedOut
        }
    }.stateIn(scope, SharingStarted.Eagerly, AuthState.Loading)

    val currentUserId: String? get() = supabase.auth.currentUserOrNull()?.id

    fun requireUserId(): String = currentUserId ?: throw AppException(AppError.Unauthorized)

    suspend fun signIn(email: String, password: String) = safeCall {
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    /** @return true when the user must confirm their e-mail before signing in. */
    suspend fun signUp(email: String, password: String, username: String): Result<Boolean> = safeCall {
        val name = Validators.normalizeUsername(username)
        val taken = supabase.from("profiles").select(Columns.raw("id")) {
            filter { eq("username", name) }
            limit(1)
        }.decodeList<IdOnly>().isNotEmpty()
        if (taken) throw AppException(AppError.UsernameTaken)
        supabase.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject { put("username", name) }
        }
        supabase.auth.currentSessionOrNull() == null
    }

    suspend fun sendPasswordReset(email: String) = safeCall { supabase.auth.resetPasswordForEmail(email.trim()) }

    suspend fun updatePassword(newPassword: String) = safeCall {
        supabase.auth.updateUser { password = newPassword }
        Unit
    }

    suspend fun signOut() = safeCall { supabase.auth.signOut() }

    /** Deletes the account server-side (videos, images, data), then clears the local session. */
    suspend fun deleteAccount() = safeCall {
        supabase.functions.invoke("delete-account")
        runCatching { supabase.auth.signOut() }
        supabase.auth.clearSession()
    }

    /** Handles e-mail confirmation / password-recovery links (dramix://auth-callback?code=...). */
    fun handleDeepLink(intent: Intent) {
        if (intent.data?.host == com.dramix.app.core.config.AppConfig.AUTH_REDIRECT_HOST) {
            supabase.handleDeeplinks(intent)
        }
    }
}

@kotlinx.serialization.Serializable
internal data class IdOnly(val id: String)
