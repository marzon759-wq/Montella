package com.dramix.app.data.repository

import com.dramix.app.core.result.safeCall
import com.dramix.app.data.model.CreatorStats
import com.dramix.app.data.model.CreatorSummary
import com.dramix.app.data.model.Profile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val auth: AuthRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _me = MutableStateFlow<Profile?>(null)

    /** The signed-in user's profile; refreshed on sign-in and after edits. */
    val me: StateFlow<Profile?> = _me.asStateFlow()

    init {
        scope.launch {
            auth.authState.collect { state ->
                if (state is AuthState.SignedIn) refreshMe() else _me.value = null
            }
        }
    }

    suspend fun refreshMe(): Result<Profile> = safeCall {
        getProfileInternal(auth.requireUserId()).also { _me.value = it }
    }

    suspend fun getProfile(id: String): Result<Profile> = safeCall { getProfileInternal(id) }

    private suspend fun getProfileInternal(id: String): Profile =
        supabase.from("profiles").select { filter { eq("id", id) } }.decodeSingle()

    suspend fun updateProfile(username: String, displayName: String, bio: String): Result<Profile> = safeCall {
        val id = auth.requireUserId()
        supabase.from("profiles").update(ProfileUpdate(username, displayName.trim(), bio.trim())) {
            filter { eq("id", id) }
        }
        getProfileInternal(id).also { _me.value = it }
    }

    suspend fun uploadAvatar(jpeg: ByteArray): Result<Profile> = safeCall {
        val id = auth.requireUserId()
        val path = "$id/${UUID.randomUUID()}.jpg"
        val bucket = supabase.storage.from("avatars")
        bucket.upload(path, jpeg) {
            upsert = true
            contentType = ContentType.Image.JPEG
        }
        val old = _me.value?.avatarUrl
        supabase.from("profiles").update(AvatarUpdate(bucket.publicUrl(path))) { filter { eq("id", id) } }
        old?.substringAfter("/avatars/", "")?.takeIf { it.startsWith(id) }?.let { runCatching { bucket.delete(it) } }
        getProfileInternal(id).also { _me.value = it }
    }

    suspend fun creatorStats(userId: String): Result<CreatorStats> = safeCall {
        supabase.postgrest.rpc("creator_stats", buildJsonObject { put("p_user", userId) })
            .decodeList<CreatorStats>().firstOrNull() ?: CreatorStats()
    }

    // ---- follows ----
    suspend fun isFollowing(userId: String): Result<Boolean> = safeCall {
        val me = auth.requireUserId()
        supabase.from("follows").select(Columns.raw("follower_id")) {
            filter { eq("follower_id", me); eq("followee_id", userId) }
            limit(1)
        }.decodeList<FollowRow>().isNotEmpty()
    }

    suspend fun setFollowing(userId: String, follow: Boolean): Result<Unit> = safeCall {
        val me = auth.requireUserId()
        if (follow) {
            supabase.from("follows").upsert(NewFollow(me, userId)) { ignoreDuplicates = true }
        } else {
            supabase.from("follows").delete { filter { eq("follower_id", me); eq("followee_id", userId) } }
        }
        refreshMe()
        Unit
    }

    suspend fun followers(userId: String, offset: Long = 0): Result<List<CreatorSummary>> = safeCall {
        supabase.from("follows").select(Columns.raw("user:profiles!follows_follower_id_fkey(${Cols.PROFILE_SUMMARY})")) {
            filter { eq("followee_id", userId) }
            order("created_at", Order.DESCENDING)
            range(offset, offset + PAGE - 1)
        }.decodeList<FollowUser>().map { it.user }
    }

    suspend fun following(userId: String, offset: Long = 0): Result<List<CreatorSummary>> = safeCall {
        supabase.from("follows").select(Columns.raw("user:profiles!follows_followee_id_fkey(${Cols.PROFILE_SUMMARY})")) {
            filter { eq("follower_id", userId) }
            order("created_at", Order.DESCENDING)
            range(offset, offset + PAGE - 1)
        }.decodeList<FollowUser>().map { it.user }
    }

    suspend fun followingIds(): Result<List<String>> = safeCall {
        supabase.from("follows").select(Columns.raw("follower_id,followee_id")) {
            filter { eq("follower_id", auth.requireUserId()) }
            limit(500)
        }.decodeList<FollowRow>().map { it.followeeId }
    }

    companion object { const val PAGE = 30L }
}

@Serializable
private data class ProfileUpdate(
    val username: String,
    @SerialName("display_name") val displayName: String,
    val bio: String,
)

@Serializable
private data class AvatarUpdate(@SerialName("avatar_url") val avatarUrl: String)

@Serializable
private data class NewFollow(
    @SerialName("follower_id") val followerId: String,
    @SerialName("followee_id") val followeeId: String,
)

@Serializable
private data class FollowRow(
    @SerialName("follower_id") val followerId: String = "",
    @SerialName("followee_id") val followeeId: String = "",
)

@Serializable
private data class FollowUser(val user: CreatorSummary)
