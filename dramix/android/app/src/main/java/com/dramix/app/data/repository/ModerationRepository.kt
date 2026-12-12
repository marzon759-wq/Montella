package com.dramix.app.data.repository

import com.dramix.app.core.result.safeCall
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.NewReport
import com.dramix.app.data.model.Report
import com.dramix.app.data.model.ReportReason
import com.dramix.app.data.model.ReportStatus
import com.dramix.app.data.model.ReportTarget
import com.dramix.app.data.model.Series
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

data class CopyrightClaim(val name: String, val email: String, val originalUrl: String, val goodFaith: Boolean)

@Serializable
data class PendingEpisode(
    val id: String,
    @SerialName("series_id") val seriesId: String,
    val number: Int,
    val title: String,
    @SerialName("video_url") val videoUrl: String? = null,
    @SerialName("duration_sec") val durationSec: Int? = null,
    val series: Series? = null,
)

/** Reporting for everyone; review queue and enforcement for admins (all checked server-side). */
@Singleton
class ModerationRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val auth: AuthRepository,
) {
    suspend fun report(
        target: ReportTarget,
        targetId: String,
        reason: ReportReason,
        details: String,
        copyright: CopyrightClaim? = null,
    ): Result<Unit> = safeCall {
        supabase.from("reports").insert(
            NewReport(
                reporterId = auth.requireUserId(),
                targetType = target,
                targetId = targetId,
                reason = reason,
                details = details.trim().take(2000),
                claimantName = copyright?.name?.trim(),
                claimantEmail = copyright?.email?.trim(),
                originalWorkUrl = copyright?.originalUrl?.trim()?.ifBlank { null },
                goodFaithStatement = copyright?.goodFaith ?: false,
            ),
        ) { }
        Unit
    }

    // ---- admin queue ----
    suspend fun pendingSeries(): Result<List<Series>> = safeCall {
        supabase.from("series").select(Columns.raw(Cols.SERIES)) {
            filter { eq("status", "pending") }
            order("submitted_at", Order.ASCENDING)
            limit(100)
        }.decodeList<Series>()
    }

    suspend fun episodesOf(seriesId: String): Result<List<Episode>> = safeCall {
        supabase.from("episodes").select(Columns.raw(Cols.EPISODE)) {
            filter { eq("series_id", seriesId) }
            order("number", Order.ASCENDING)
        }.decodeList<Episode>()
    }

    /** New episodes of series that are already public. */
    suspend fun pendingEpisodes(): Result<List<PendingEpisode>> = safeCall {
        supabase.from("episodes").select(
            Columns.raw("id,series_id,number,title,video_url,duration_sec,series:series_id!inner(${Cols.SERIES})"),
        ) {
            filter { eq("status", "pending"); eq("series.status", "approved") }
            order("created_at", Order.ASCENDING)
            limit(100)
        }.decodeList<PendingEpisode>()
    }

    suspend fun openReports(): Result<List<Report>> = safeCall {
        supabase.from("reports").select {
            filter { eq("status", "open") }
            order("created_at", Order.ASCENDING)
            limit(100)
        }.decodeList<Report>()
    }

    suspend fun reviewSeries(id: String, approve: Boolean, reason: String?) =
        rpc("admin_review_series", buildJsonObject { put("p_series", id); put("p_approve", approve); put("p_reason", reason) })

    suspend fun reviewEpisode(id: String, approve: Boolean, reason: String?) =
        rpc("admin_review_episode", buildJsonObject { put("p_episode", id); put("p_approve", approve); put("p_reason", reason) })

    suspend fun removeSeries(id: String, reason: String) =
        rpc("admin_remove_series", buildJsonObject { put("p_series", id); put("p_reason", reason) })

    suspend fun removeEpisode(id: String, reason: String) =
        rpc("admin_remove_episode", buildJsonObject { put("p_episode", id); put("p_reason", reason) })

    suspend fun hideComment(id: String, reason: String?) =
        rpc("admin_hide_comment", buildJsonObject { put("p_comment", id); put("p_reason", reason) })

    suspend fun setRestricted(userId: String, restricted: Boolean, reason: String?) =
        rpc("admin_set_restricted", buildJsonObject { put("p_user", userId); put("p_restricted", restricted); put("p_reason", reason) })

    suspend fun resolveReport(id: String, status: ReportStatus, note: String?) =
        rpc("admin_resolve_report", buildJsonObject {
            put("p_report", id)
            put("p_status", if (status == ReportStatus.RESOLVED) "resolved" else "dismissed")
            put("p_note", note)
        })

    /** Owner of a reported comment/episode/series, so an admin can restrict the right account. */
    suspend fun ownerOf(target: ReportTarget, id: String): Result<String?> = safeCall {
        when (target) {
            ReportTarget.USER -> id
            ReportTarget.SERIES -> supabase.from("series").select(Columns.raw("creator_id")) { filter { eq("id", id) } }
                .decodeList<CreatorIdRow>().firstOrNull()?.creatorId
            ReportTarget.EPISODE -> supabase.from("episodes").select(Columns.raw("series:series_id(creator_id)")) { filter { eq("id", id) } }
                .decodeList<EpisodeOwnerRow>().firstOrNull()?.series?.creatorId
            ReportTarget.COMMENT -> supabase.from("comments").select(Columns.raw("user_id")) { filter { eq("id", id) } }
                .decodeList<CommentOwnerRow>().firstOrNull()?.userId
        }
    }

    private suspend fun rpc(fn: String, params: JsonObject): Result<Unit> = safeCall {
        supabase.postgrest.rpc(fn, params)
        Unit
    }
}

@Serializable private data class CreatorIdRow(@SerialName("creator_id") val creatorId: String)
@Serializable private data class EpisodeOwnerRow(val series: CreatorIdRow? = null)
@Serializable private data class CommentOwnerRow(@SerialName("user_id") val userId: String)
