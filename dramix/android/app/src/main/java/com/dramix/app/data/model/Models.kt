package com.dramix.app.data.model

import androidx.annotation.StringRes
import com.dramix.app.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Category(@StringRes val labelRes: Int) {
    @SerialName("romance") ROMANCE(R.string.category_romance),
    @SerialName("drama") DRAMA(R.string.category_drama),
    @SerialName("action") ACTION(R.string.category_action),
    @SerialName("fantasy") FANTASY(R.string.category_fantasy),
    @SerialName("horror") HORROR(R.string.category_horror),
    @SerialName("thriller") THRILLER(R.string.category_thriller);

    val apiValue: String get() = name.lowercase()
}

@Serializable
enum class ReviewStatus(@StringRes val labelRes: Int) {
    @SerialName("draft") DRAFT(R.string.status_draft),
    @SerialName("pending") PENDING(R.string.status_pending),
    @SerialName("approved") APPROVED(R.string.status_approved),
    @SerialName("rejected") REJECTED(R.string.status_rejected),
    @SerialName("removed") REMOVED(R.string.status_removed),
}

@Serializable
enum class UploadStatus {
    @SerialName("waiting") WAITING,
    @SerialName("uploaded") UPLOADED,
}

@Serializable
data class Profile(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String = "",
    val bio: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val role: String = "user",
    @SerialName("is_restricted") val isRestricted: Boolean = false,
    @SerialName("restricted_reason") val restrictedReason: String? = null,
    @SerialName("followers_count") val followersCount: Long = 0,
    @SerialName("following_count") val followingCount: Long = 0,
    @SerialName("created_at") val createdAt: String? = null,
) {
    val isAdmin: Boolean get() = role == "admin"
    val shownName: String get() = displayName.ifBlank { username }
}

/** Embedded creator returned with `creator:profiles!series_creator_id_fkey(...)`. */
@Serializable
data class CreatorSummary(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
) {
    val shownName: String get() = displayName.ifBlank { username }
}

@Serializable
data class Series(
    val id: String,
    @SerialName("creator_id") val creatorId: String,
    val title: String,
    val description: String = "",
    @SerialName("cover_url") val coverUrl: String? = null,
    val category: Category,
    val language: String = "tr",
    val status: ReviewStatus = ReviewStatus.DRAFT,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("rights_confirmed") val rightsConfirmed: Boolean = false,
    @SerialName("ai_generated") val aiGenerated: Boolean = true,
    @SerialName("views_count") val viewsCount: Long = 0,
    @SerialName("likes_count") val likesCount: Long = 0,
    @SerialName("episodes_count") val episodesCount: Int = 0,
    @SerialName("saves_count") val savesCount: Long = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    val creator: CreatorSummary? = null,
)

@Serializable
data class Episode(
    val id: String,
    @SerialName("series_id") val seriesId: String,
    val number: Int,
    val title: String,
    val status: ReviewStatus = ReviewStatus.DRAFT,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("upload_status") val uploadStatus: UploadStatus = UploadStatus.WAITING,
    @SerialName("video_url") val videoUrl: String? = null,
    @SerialName("duration_sec") val durationSec: Int? = null,
    @SerialName("views_count") val viewsCount: Long = 0,
    @SerialName("likes_count") val likesCount: Long = 0,
    @SerialName("comments_count") val commentsCount: Long = 0,
    @SerialName("is_paid") val isPaid: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Comment(
    val id: String,
    @SerialName("episode_id") val episodeId: String,
    @SerialName("user_id") val userId: String,
    val body: String,
    @SerialName("created_at") val createdAt: String? = null,
    val author: CreatorSummary? = null,
)

@Serializable
enum class NotificationType {
    @SerialName("follow") FOLLOW,
    @SerialName("comment") COMMENT,
    @SerialName("like") LIKE,
    @SerialName("new_episode") NEW_EPISODE,
    @SerialName("series_approved") SERIES_APPROVED,
    @SerialName("series_rejected") SERIES_REJECTED,
    @SerialName("series_removed") SERIES_REMOVED,
    @SerialName("episode_approved") EPISODE_APPROVED,
    @SerialName("episode_rejected") EPISODE_REJECTED,
    @SerialName("account_restricted") ACCOUNT_RESTRICTED,
    @SerialName("account_unrestricted") ACCOUNT_UNRESTRICTED,
}

@Serializable
data class SeriesRef(val id: String, val title: String, @SerialName("cover_url") val coverUrl: String? = null)

@Serializable
data class AppNotification(
    val id: String,
    val type: NotificationType,
    @SerialName("actor_id") val actorId: String? = null,
    @SerialName("series_id") val seriesId: String? = null,
    @SerialName("episode_id") val episodeId: String? = null,
    val message: String? = null,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    val actor: CreatorSummary? = null,
    val series: SeriesRef? = null,
)

@Serializable
data class WatchHistoryItem(
    @SerialName("episode_id") val episodeId: String,
    @SerialName("series_id") val seriesId: String,
    @SerialName("position_ms") val positionMs: Long = 0,
    val completed: Boolean = false,
    @SerialName("updated_at") val updatedAt: String? = null,
    val series: Series? = null,
    val episode: EpisodeRef? = null,
)

@Serializable
data class EpisodeRef(val id: String, val number: Int, val title: String, @SerialName("duration_sec") val durationSec: Int? = null)

@Serializable
enum class ReportTarget { @SerialName("series") SERIES, @SerialName("episode") EPISODE, @SerialName("comment") COMMENT, @SerialName("user") USER }

@Serializable
enum class ReportReason(@StringRes val labelRes: Int) {
    @SerialName("inappropriate") INAPPROPRIATE(R.string.report_reason_inappropriate),
    @SerialName("impersonation") IMPERSONATION(R.string.report_reason_impersonation),
    @SerialName("copyright") COPYRIGHT(R.string.report_reason_copyright),
    @SerialName("violence") VIOLENCE(R.string.report_reason_violence),
    @SerialName("minor_safety") MINOR_SAFETY(R.string.report_reason_minor_safety),
    @SerialName("spam") SPAM(R.string.report_reason_spam),
    @SerialName("other") OTHER(R.string.report_reason_other),
}

@Serializable
enum class ReportStatus { @SerialName("open") OPEN, @SerialName("resolved") RESOLVED, @SerialName("dismissed") DISMISSED }

@Serializable
data class Report(
    val id: String,
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("target_type") val targetType: ReportTarget,
    @SerialName("target_id") val targetId: String,
    val reason: ReportReason,
    val details: String = "",
    @SerialName("claimant_name") val claimantName: String? = null,
    @SerialName("claimant_email") val claimantEmail: String? = null,
    @SerialName("original_work_url") val originalWorkUrl: String? = null,
    val status: ReportStatus = ReportStatus.OPEN,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NewReport(
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("target_type") val targetType: ReportTarget,
    @SerialName("target_id") val targetId: String,
    val reason: ReportReason,
    val details: String,
    @SerialName("claimant_name") val claimantName: String? = null,
    @SerialName("claimant_email") val claimantEmail: String? = null,
    @SerialName("original_work_url") val originalWorkUrl: String? = null,
    @SerialName("good_faith_statement") val goodFaithStatement: Boolean = false,
)

@Serializable
data class CreatorStats(
    @SerialName("series_count") val seriesCount: Long = 0,
    @SerialName("total_views") val totalViews: Long = 0,
    @SerialName("total_likes") val totalLikes: Long = 0,
    @SerialName("total_episodes") val totalEpisodes: Long = 0,
)

/** Languages a series can be published in (ISO 639-1). */
object ContentLanguages {
    val all = listOf("tr", "en", "es", "pt", "ar", "de", "fr", "it", "ru", "hi", "id", "ja", "ko", "zh")
    fun displayName(code: String): String =
        java.util.Locale.forLanguageTag(code).let { it.getDisplayLanguage(it).replaceFirstChar(Char::uppercase) }
}
