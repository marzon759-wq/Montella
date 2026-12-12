package com.dramix.app.data.repository

import com.dramix.app.core.result.safeCall
import com.dramix.app.data.model.Comment
import com.dramix.app.data.model.Series
import com.dramix.app.data.model.WatchHistoryItem
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/** Likes, comments, saved series and watch history. */
@Singleton
class SocialRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val auth: AuthRepository,
) {
    // ---- likes ----
    suspend fun likedEpisodeIds(episodeIds: List<String>): Result<Set<String>> = safeCall {
        if (episodeIds.isEmpty()) return@safeCall emptySet()
        supabase.from("likes").select(Columns.raw("episode_id")) {
            filter { eq("user_id", auth.requireUserId()); isIn("episode_id", episodeIds) }
        }.decodeList<EpisodeIdRow>().map { it.episodeId }.toSet()
    }

    suspend fun setLiked(episodeId: String, liked: Boolean): Result<Unit> = safeCall {
        val me = auth.requireUserId()
        if (liked) {
            supabase.from("likes").upsert(LikeRow(me, episodeId)) { ignoreDuplicates = true }
        } else {
            supabase.from("likes").delete { filter { eq("user_id", me); eq("episode_id", episodeId) } }
        }
        Unit
    }

    // ---- comments ----
    suspend fun comments(episodeId: String, offset: Long = 0): Result<List<Comment>> = safeCall {
        supabase.from("comments").select(Columns.raw(Cols.COMMENT)) {
            filter { eq("episode_id", episodeId) }
            order("created_at", Order.DESCENDING)
            range(offset, offset + COMMENTS_PAGE - 1)
        }.decodeList<Comment>()
    }

    suspend fun addComment(episodeId: String, body: String): Result<Comment> = safeCall {
        supabase.from("comments").insert(NewComment(episodeId, auth.requireUserId(), body.trim())) {
            select(Columns.raw(Cols.COMMENT))
        }.decodeSingle<Comment>()
    }

    suspend fun deleteComment(commentId: String): Result<Unit> = safeCall {
        supabase.from("comments").delete { filter { eq("id", commentId) } }
        Unit
    }

    // ---- saved ----
    suspend fun isSaved(seriesId: String): Result<Boolean> = safeCall {
        supabase.from("saved_series").select(Columns.raw("series_id")) {
            filter { eq("user_id", auth.requireUserId()); eq("series_id", seriesId) }
        }.decodeList<SeriesIdRow>().isNotEmpty()
    }

    suspend fun setSaved(seriesId: String, saved: Boolean): Result<Unit> = safeCall {
        val me = auth.requireUserId()
        if (saved) {
            supabase.from("saved_series").upsert(SavedRow(me, seriesId)) { ignoreDuplicates = true }
        } else {
            supabase.from("saved_series").delete { filter { eq("user_id", me); eq("series_id", seriesId) } }
        }
        Unit
    }

    suspend fun savedSeries(): Result<List<Series>> = safeCall {
        supabase.from("saved_series").select(Columns.raw("series:series_id(${Cols.SERIES})")) {
            filter { eq("user_id", auth.requireUserId()) }
            order("created_at", Order.DESCENDING)
            limit(200)
        }.decodeList<SavedSeriesRow>().mapNotNull { it.series }
    }

    // ---- history ----
    suspend fun recordProgress(episodeId: String, positionMs: Long, completed: Boolean): Result<Unit> = safeCall {
        supabase.postgrest.rpc(
            "record_progress",
            buildJsonObject {
                put("p_episode", episodeId)
                put("p_position_ms", positionMs)
                put("p_completed", completed)
            },
        )
        Unit
    }

    suspend fun history(): Result<List<WatchHistoryItem>> = safeCall {
        supabase.from("watch_history").select(
            Columns.raw("episode_id,series_id,position_ms,completed,updated_at,series:series_id(*),episode:episode_id(id,number,title,duration_sec)"),
        ) {
            filter { eq("user_id", auth.requireUserId()) }
            order("updated_at", Order.DESCENDING)
            limit(100)
        }.decodeList<WatchHistoryItem>()
            .filter { it.series != null }
            .distinctBy { it.seriesId } // newest entry per series
    }

    /** Where to resume a series: the most recently watched episode and position. */
    suspend fun resumePoint(seriesId: String): Result<WatchHistoryItem?> = safeCall {
        supabase.from("watch_history").select(Columns.raw("episode_id,series_id,position_ms,completed,updated_at")) {
            filter { eq("user_id", auth.requireUserId()); eq("series_id", seriesId) }
            order("updated_at", Order.DESCENDING)
            limit(1)
        }.decodeList<WatchHistoryItem>().firstOrNull()
    }

    suspend fun clearHistory(): Result<Unit> = safeCall {
        supabase.from("watch_history").delete { filter { eq("user_id", auth.requireUserId()) } }
        Unit
    }

    companion object { const val COMMENTS_PAGE = 30L }
}

@Serializable private data class EpisodeIdRow(@SerialName("episode_id") val episodeId: String)
@Serializable private data class SeriesIdRow(@SerialName("series_id") val seriesId: String)
@Serializable private data class LikeRow(@SerialName("user_id") val userId: String, @SerialName("episode_id") val episodeId: String)
@Serializable private data class SavedRow(@SerialName("user_id") val userId: String, @SerialName("series_id") val seriesId: String)
@Serializable private data class SavedSeriesRow(val series: Series? = null)
@Serializable
private data class NewComment(
    @SerialName("episode_id") val episodeId: String,
    @SerialName("user_id") val userId: String,
    val body: String,
)
