package com.dramix.app

import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.AppException
import com.dramix.app.core.result.appError
import com.dramix.app.core.result.safeCall
import com.google.common.truth.Truth.assertThat
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

class AppErrorTest {
    @Test fun `io errors are network errors`() {
        assertThat(AppError.from(IOException())).isEqualTo(AppError.Network)
        assertThat(AppError.from(UnknownHostException("x"))).isEqualTo(AppError.Network)
    }

    @Test fun `auth errors map to friendly messages`() {
        assertThat(AppError.from(AuthRestException("invalid_credentials", "Invalid login credentials", 400)))
            .isEqualTo(AppError.InvalidCredentials)
        assertThat(AppError.from(AuthRestException("email_not_confirmed", "Email not confirmed", 400)))
            .isEqualTo(AppError.EmailNotConfirmed)
        assertThat(AppError.from(AuthRestException("user_already_exists", "User already registered", 422)))
            .isEqualTo(AppError.UserAlreadyExists)
    }

    @Test fun `database exceptions raised by RPCs keep their code`() {
        val e = RestException("P0001", "no_uploaded_episodes", 400, "no_uploaded_episodes")
        val err = AppError.from(e)
        assertThat(err.code).isEqualTo("no_uploaded_episodes")
        assertThat(err.messageRes).isEqualTo(R.string.error_no_uploaded_episodes)
    }

    @Test fun `edge function error bodies keep their code`() {
        val e = RestException("Bad Request", "{\"error\":\"invalid_aspect_ratio\"}", 400, "Bad Request")
        assertThat(AppError.from(e).messageRes).isEqualTo(R.string.error_video_aspect)
    }

    @Test fun `unique violations are recognised`() {
        val dupUser = RestException("23505", "duplicate key value violates unique constraint \"profiles_username_key\"", 409, "")
        assertThat(AppError.from(dupUser)).isEqualTo(AppError.UsernameTaken)
        val dupEp = RestException("23505", "duplicate key value violates unique constraint \"episodes_series_id_number_key\"", 409, "")
        assertThat(AppError.from(dupEp).messageRes).isEqualTo(R.string.error_episode_number_taken)
    }

    @Test fun `rls violations are forbidden`() {
        val e = RestException("42501", "new row violates row-level security policy for table \"series\"", 403, "")
        assertThat(AppError.from(e)).isEqualTo(AppError.Forbidden)
    }

    @Test fun `safeCall wraps failures`() = runTest {
        val r = safeCall<Int> { throw IOException("offline") }
        assertThat(r.isFailure).isTrue()
        assertThat(r.exceptionOrNull()).isInstanceOf(AppException::class.java)
        assertThat(r.exceptionOrNull()!!.appError).isEqualTo(AppError.Network)
    }
}
