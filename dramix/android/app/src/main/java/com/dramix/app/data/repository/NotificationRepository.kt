package com.dramix.app.data.repository

import com.dramix.app.core.result.safeCall
import com.dramix.app.data.model.AppNotification
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.Count
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val auth: AuthRepository,
) {
    private val _unread = MutableStateFlow(0L)
    val unreadCount: StateFlow<Long> = _unread.asStateFlow()

    suspend fun list(offset: Long = 0): Result<List<AppNotification>> = safeCall {
        supabase.from("notifications").select(
            Columns.raw("*,actor:profiles!notifications_actor_id_fkey(${Cols.PROFILE_SUMMARY}),series:series_id(id,title,cover_url)"),
        ) {
            filter { eq("user_id", auth.requireUserId()) }
            order("created_at", Order.DESCENDING)
            range(offset, offset + 39)
        }.decodeList<AppNotification>()
    }

    suspend fun refreshUnreadCount(): Result<Long> = safeCall {
        val count = supabase.from("notifications").select(Columns.raw("id")) {
            head = true
            count(Count.EXACT)
            filter { eq("user_id", auth.requireUserId()); eq("is_read", false) }
        }.countOrNull() ?: 0L
        _unread.value = count
        count
    }

    suspend fun markAllRead(): Result<Unit> = safeCall {
        supabase.from("notifications").update(ReadUpdate(true)) {
            filter { eq("user_id", auth.requireUserId()); eq("is_read", false) }
        }
        _unread.value = 0
    }

}

@Serializable private data class ReadUpdate(@SerialName("is_read") val isRead: Boolean)
