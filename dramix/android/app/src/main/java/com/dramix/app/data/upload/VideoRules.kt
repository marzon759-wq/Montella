package com.dramix.app.data.upload

import androidx.annotation.StringRes
import com.dramix.app.R
import kotlin.math.abs

data class VideoInfo(
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    /** Display width/height, i.e. already corrected for rotation metadata. */
    val width: Int,
    val height: Int,
)

enum class VideoIssue(@StringRes val messageRes: Int) {
    FORMAT(R.string.error_video_format),
    TOO_SHORT(R.string.error_video_too_short),
    TOO_LONG(R.string.error_video_too_long),
    NOT_VERTICAL(R.string.error_video_aspect),
    TOO_LARGE(R.string.error_video_too_large),
    UNREADABLE(R.string.error_video_unreadable),
}

/** Platform rules for an episode video. Mirrored server-side in supabase/functions/_shared/limits.ts. */
object VideoRules {
    const val MIN_DURATION_MS = 60_000L
    const val MAX_DURATION_MS = 180_000L
    const val MAX_SIZE_BYTES = 1024L * 1024 * 1024
    const val ASPECT = 9.0 / 16.0
    const val ASPECT_TOLERANCE = 0.02
    val ALLOWED_MIME = setOf("video/mp4", "video/quicktime")

    /** A few encoders report a duration a hair under/over the limit, so allow half a second. */
    private const val DURATION_SLACK_MS = 500L

    fun validate(info: VideoInfo): VideoIssue? = when {
        info.mimeType !in ALLOWED_MIME -> VideoIssue.FORMAT
        info.width <= 0 || info.height <= 0 || info.durationMs <= 0 -> VideoIssue.UNREADABLE
        info.durationMs < MIN_DURATION_MS - DURATION_SLACK_MS -> VideoIssue.TOO_SHORT
        info.durationMs > MAX_DURATION_MS + DURATION_SLACK_MS -> VideoIssue.TOO_LONG
        abs(info.width.toDouble() / info.height - ASPECT) > ASPECT_TOLERANCE -> VideoIssue.NOT_VERTICAL
        info.sizeBytes > MAX_SIZE_BYTES -> VideoIssue.TOO_LARGE
        else -> null
    }

    /** Duration sent to the server, clamped into the accepted 60..180 s window. */
    fun serverDurationSec(durationMs: Long): Int = ((durationMs + 500) / 1000).toInt().coerceIn(60, 180)

    /** Maps a file extension to an allowed MIME type when the provider does not report one. */
    fun mimeFromName(name: String?): String? = when (name?.substringAfterLast('.', "")?.lowercase()) {
        "mp4", "m4v" -> "video/mp4"
        "mov", "qt" -> "video/quicktime"
        else -> null
    }
}
