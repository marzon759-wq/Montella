package com.dramix.app.data.repository

import com.dramix.app.core.result.safeCall
import com.dramix.app.data.model.Category
import com.dramix.app.data.model.CreatorSummary
import com.dramix.app.data.model.Episode
import com.dramix.app.data.model.Series
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

enum class Feed { POPULAR, NEW, MOST_VIEWED, RECOMMENDED }

/** Read side of the catalogue: discovery rows, categories, search, series and episodes. */
@Singleton
class ContentRepository @Inject constructor(private val supabase: SupabaseClient) {

    suspend fun feed(feed: Feed, offset: Long = 0, limit: Long = PAGE): Result<List<Series>> = safeCall {
        when (feed) {
            Feed.POPULAR -> supabase.postgrest.rpc(
                "popular_series",
                buildJsonObject { put("p_limit", limit); put("p_offset", offset) },
            ) { select(Columns.raw(Cols.SERIES)) }.decodeList<Series>()

            Feed.RECOMMENDED -> supabase.postgrest.rpc(
                "recommended_series",
                buildJsonObject { put("p_limit", limit) },
            ) { select(Columns.raw(Cols.SERIES)) }.decodeList<Series>()

            Feed.NEW, Feed.MOST_VIEWED -> supabase.from("series").select(Columns.raw(Cols.SERIES)) {
                filter { eq("status", "approved"); gt("episodes_count", 0) }
                order(if (feed == Feed.NEW) "published_at" else "views_count", Order.DESCENDING)
                range(offset, offset + limit - 1)
            }.decodeList<Series>()
        }
    }

    suspend fun byCategory(category: Category, offset: Long = 0, limit: Long = PAGE): Result<List<Series>> = safeCall {
        supabase.from("series").select(Columns.raw(Cols.SERIES)) {
            filter { eq("status", "approved"); eq("category", category.apiValue); gt("episodes_count", 0) }
            order("views_count", Order.DESCENDING)
            range(offset, offset + limit - 1)
        }.decodeList<Series>()
    }

    suspend fun series(id: String): Result<Series> = safeCall {
        supabase.from("series").select(Columns.raw(Cols.SERIES)) { filter { eq("id", id) } }.decodeSingle<Series>()
    }

    /** Episodes the caller may watch (RLS returns approved ones to viewers, all to the owner). */
    suspend fun playableEpisodes(seriesId: String): Result<List<Episode>> = safeCall {
        supabase.from("episodes").select(Columns.raw(Cols.EPISODE)) {
            filter { eq("series_id", seriesId); eq("status", "approved"); eq("upload_status", "uploaded") }
            order("number", Order.ASCENDING)
        }.decodeList<Episode>()
    }

    suspend fun publicSeriesOf(creatorId: String): Result<List<Series>> = safeCall {
        supabase.from("series").select(Columns.raw(Cols.SERIES_PLAIN)) {
            filter { eq("creator_id", creatorId); eq("status", "approved") }
            order("published_at", Order.DESCENDING)
            limit(100)
        }.decodeList<Series>()
    }

    suspend fun seriesFromCreators(creatorIds: List<String>, offset: Long = 0): Result<List<Series>> = safeCall {
        if (creatorIds.isEmpty()) return@safeCall emptyList()
        supabase.from("series").select(Columns.raw(Cols.SERIES)) {
            filter { isIn("creator_id", creatorIds); eq("status", "approved"); gt("episodes_count", 0) }
            order("published_at", Order.DESCENDING)
            range(offset, offset + PAGE - 1)
        }.decodeList<Series>()
    }

    suspend fun searchSeries(query: String): Result<List<Series>> = safeCall {
        val q = sanitize(query)
        if (q.isBlank()) return@safeCall emptyList()
        supabase.from("series").select(Columns.raw(Cols.SERIES)) {
            filter {
                eq("status", "approved")
                or {
                    ilike("title", "%$q%")
                    ilike("description", "%$q%")
                }
            }
            order("views_count", Order.DESCENDING)
            limit(40)
        }.decodeList<Series>()
    }

    suspend fun searchCreators(query: String): Result<List<CreatorSummary>> = safeCall {
        val q = sanitize(query)
        if (q.isBlank()) return@safeCall emptyList()
        supabase.from("profiles").select(Columns.raw(Cols.PROFILE_SUMMARY)) {
            filter {
                or {
                    ilike("username", "%$q%")
                    ilike("display_name", "%$q%")
                }
            }
            order("followers_count", Order.DESCENDING)
            limit(20)
        }.decodeList<CreatorSummary>()
    }

    /** Strips characters that have meaning in PostgREST filter syntax. */
    private fun sanitize(q: String) = q.trim().take(60).replace(Regex("[,()%*\\\\:\"']"), " ").trim()

    companion object { const val PAGE = 20L }
}
