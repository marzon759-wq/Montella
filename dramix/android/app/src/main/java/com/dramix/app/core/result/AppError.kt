package com.dramix.app.core.result

import androidx.annotation.StringRes
import com.dramix.app.R
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** Errors the UI knows how to explain. [code] is a server error code when there is one. */
sealed class AppError(@StringRes val messageRes: Int, val code: String? = null) {
    data object Network : AppError(R.string.error_network)
    data object Unauthorized : AppError(R.string.error_session_expired)
    data object InvalidCredentials : AppError(R.string.error_invalid_credentials)
    data object EmailNotConfirmed : AppError(R.string.error_email_not_confirmed)
    data object UserAlreadyExists : AppError(R.string.error_user_exists)
    data object WeakPassword : AppError(R.string.error_weak_password)
    data object UsernameTaken : AppError(R.string.error_username_taken)
    data object Restricted : AppError(R.string.error_account_restricted)
    data object NotFound : AppError(R.string.error_not_found)
    data object Forbidden : AppError(R.string.error_forbidden)
    class Server(code: String?) : AppError(messageForCode(code), code)
    class Validation(@StringRes res: Int) : AppError(res)
    data object Unknown : AppError(R.string.error_unknown)

    companion object {
        @StringRes
        fun messageForCode(code: String?): Int = when (code) {
            "no_uploaded_episodes" -> R.string.error_no_uploaded_episodes
            "rights_not_confirmed" -> R.string.error_rights_not_confirmed
            "cover_required" -> R.string.error_cover_required
            "account_restricted" -> R.string.error_account_restricted
            "series_removed" -> R.string.error_series_removed
            "unsupported_format" -> R.string.error_video_format
            "file_too_large" -> R.string.error_video_too_large
            "invalid_duration" -> R.string.error_video_duration
            "invalid_aspect_ratio" -> R.string.error_video_aspect
            "episode_locked" -> R.string.error_episode_locked
            "upload_not_found" -> R.string.error_upload_failed
            "duplicate_episode_number" -> R.string.error_episode_number_taken
            else -> R.string.error_server
        }

        private val KNOWN_CODES = listOf(
            "no_uploaded_episodes", "rights_not_confirmed", "cover_required", "account_restricted",
            "series_removed", "unsupported_format", "file_too_large", "invalid_duration",
            "invalid_aspect_ratio", "episode_locked", "upload_not_found", "forbidden", "not_found",
        )

        fun from(t: Throwable): AppError {
            if (t is CancellationException) throw t
            return when (t) {
                is AppException -> t.error
                is HttpRequestException, is IOException -> Network
                is AuthRestException -> fromAuth(t)
                is RestException -> fromRest(t)
                else -> if (t.cause is IOException) Network else Unknown
            }
        }

        private fun fromAuth(e: AuthRestException): AppError {
            val text = (e.error + " " + (e.message ?: "")).lowercase()
            return when {
                "invalid_credentials" in text || "invalid login" in text -> InvalidCredentials
                "email_not_confirmed" in text || "not confirmed" in text -> EmailNotConfirmed
                "user_already_exists" in text || "already registered" in text -> UserAlreadyExists
                "weak_password" in text || "password should" in text -> WeakPassword
                e.statusCode == 401 -> Unauthorized
                else -> Server(null)
            }
        }

        private fun fromRest(e: RestException): AppError {
            val text = (e.error + " " + (e.description ?: "") + " " + (e.message ?: "")).lowercase()
            val code = KNOWN_CODES.firstOrNull { it in text }
            return when {
                "profiles_username_key" in text || ("username" in text && "duplicate" in text) -> UsernameTaken
                "episodes_series_id_number_key" in text -> Server("duplicate_episode_number")
                code == "forbidden" -> Forbidden
                code == "not_found" -> NotFound
                code != null -> Server(code)
                "row-level security" in text || e.statusCode == 403 -> Forbidden
                e.statusCode == 401 || "jwt" in text -> Unauthorized
                e.statusCode == 404 -> NotFound
                else -> Server(null)
            }
        }
    }
}

class AppException(val error: AppError) : Exception(error.code ?: error.toString())

/** Runs [block], turning any failure into an [AppError]. */
suspend inline fun <T> safeCall(crossinline block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (t: Throwable) {
        Result.failure(AppException(AppError.from(t)))
    }

val Throwable.appError: AppError
    get() = (this as? AppException)?.error ?: AppError.from(this)
