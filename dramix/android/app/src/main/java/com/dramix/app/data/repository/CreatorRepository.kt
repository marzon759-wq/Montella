package com.dramix.app.data.repository

import com.dramix.app.core.result.safeCall
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Series
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class SeriesDraft(
    val title: String,
    val description: String,
    val category: Category,
    val language: String,
    val rightsConfirmed: Boolean,
    val aiGenerated: Boolean,
)

/** Write side for creators: series, episodes, covers, review submission, upload handshake. */
@Singleton
class CreatorRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val auth: AuthRepository,
    private val json: Json,
) {
    suspend fun mySeries(): Result<List<Series>> = safeCall {
        supabase.from("series").select(Columns.raw(Cols.SERIES_PLAIN)) {
            filter { eq("creator_id", auth.requireUserId()) }
            order("created_at", Order.DESCENDING)
        }.decodeList<Series>()
    }

    suspend fun seriesForEdit(id: String): Result<Series> = safeCall {
        supabase.from("series").select(Columns.raw(Cols.SERIES_PLAIN)) {
            filter { eq("id", id); eq("creator_id", auth.requireUserId()) }
        }.decodeSingle<Series>()
    }

    suspend fun allEpisodes(seriesId: String): Result<List<Episode>> = safeCall {
        supabase.from("episodes").select(Columns.raw(Cols.EPISODE)) {
            filter { eq("series_id", seriesId) }
            order("number", Order.ASCENDING)
        }.decodeList<Episode>()
    }

    suspend fun createSeries(draft: SeriesDraft, coverJpeg: ByteArray): Result<Series> = safeCall {
        val me = auth.requireUserId()
        val id = UUID.randomUUID().toString()
        val cover = uploadCoverInternal(me, coverJpeg)
        supabase.from("series").insert(
            NewSeries(id, me, draft.title.trim(), draft.description.trim(), cover, draft.category.apiValue,
                draft.language, draft.rightsConfirmed, draft.aiGenerated),
        ) { select(Columns.raw(Cols.SERIES_PLAIN)) }.decodeSingle<Series>()
    }

    suspend fun updateSeries(id: String, draft: SeriesDraft, newCoverJpeg: ByteArray?): Result<Series> = safeCall {
        val me = auth.requireUserId()
        val cover = newCoverJpeg?.let { uploadCoverInternal(me, it) }
        supabase.from("series").update(
            SeriesUpdate(draft.title.trim(), draft.description.trim(), draft.category.apiValue, draft.language,
                draft.rightsConfirmed, draft.aiGenerated, cover),
        ) {
            select(Columns.raw(Cols.SERIES_PLAIN))
            filter { eq("id", id) }
        }.decodeSingle<Series>()
    }

    private suspend fun uploadCoverInternal(userId: String, jpeg: ByteArray): String {
        val path = "$userId/${UUID.randomUUID()}.jpg"
        val bucket = supabase.storage.from("covers")
        bucket.upload(path, jpeg) { contentType = ContentType.Image.JPEG }
        return bucket.publicUrl(path)
    }

    suspend fun createEpisode(seriesId: String, number: Int, title: String): Result<Episode> = safeCall {
        supabase.from("episodes").insert(NewEpisode(UUID.randomUUID().toString(), seriesId, number, title.trim())) {
            select(Columns.raw(Cols.EPISODE))
        }.decodeSingle<Episode>()
    }

    suspend fun updateEpisode(id: String, number: Int, title: String): Result<Unit> = safeCall {
        supabase.from("episodes").update(EpisodeUpdate(number, title.trim())) { filter { eq("id", id) } }
        Unit
    }

    suspend fun deleteEpisode(id: String): Result<Unit> = safeCall {
        supabase.functions.invoke("delete-content", DeleteBody("episode", id))
        Unit
    }

    suspend fun deleteSeries(id: String): Result<Unit> = safeCall {
        supabase.functions.invoke("delete-content", DeleteBody("series", id))
        Unit
    }

    suspend fun submitForReview(seriesId: String): Result<Unit> = safeCall {
        supabase.postgrest.rpc("submit_series_for_review", buildJsonObject { put("p_series", seriesId) })
        Unit
    }

    // ---- upload handshake (used by UploadWorker) ----
    suspend fun createUpload(episodeId: String, contentType: String, sizeBytes: Long): UploadTicket {
        val res = supabase.functions.invoke("create-upload", CreateUploadBody(episodeId, contentType, sizeBytes))
        return json.decodeFromString(UploadTicket.serializer(), res.bodyAsText())
    }

    suspend fun completeUpload(episodeId: String, key: String, durationSec: Int, width: Int, height: Int) {
        supabase.functions.invoke("complete-upload", CompleteUploadBody(episodeId, key, durationSec, width, height))
    }
}

@Serializable
data class UploadTicket(
    @SerialName("upload_url") val uploadUrl: String,
    val key: String,
    @SerialName("expires_in") val expiresIn: Int,
)

@Serializable
private data class NewSeries(
    val id: String,
    @SerialName("creator_id") val creatorId: String,
    val title: String,
    val description: String,
    @SerialName("cover_url") val coverUrl: String,
    val category: String,
    val language: String,
    @SerialName("rights_confirmed") val rightsConfirmed: Boolean,
    @SerialName("ai_generated") val aiGenerated: Boolean,
)

@Serializable
private data class SeriesUpdate(
    val title: String,
    val description: String,
    val category: String,
    val language: String,
    @SerialName("rights_confirmed") val rightsConfirmed: Boolean,
    @SerialName("ai_generated") val aiGenerated: Boolean,
    // omitted from the JSON when null (explicitNulls = false) so the cover is kept
    @SerialName("cover_url") val coverUrl: String? = null,
)

@Serializable
private data class NewEpisode(
    val id: String,
    @SerialName("series_id") val seriesId: String,
    val number: Int,
    val title: String,
)

@Serializable private data class EpisodeUpdate(val number: Int, val title: String)
@Serializable private data class DeleteBody(val type: String, val id: String)

@Serializable
private data class CreateUploadBody(
    @SerialName("episode_id") val episodeId: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("size_bytes") val sizeBytes: Long,
)

@Serializable
private data class CompleteUploadBody(
    @SerialName("episode_id") val episodeId: String,
    val key: String,
    @SerialName("duration_sec") val durationSec: Int,
    val width: Int,
    val height: Int,
)
