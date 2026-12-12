package com.dramix.app.data.upload

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VideoInspector @Inject constructor(@ApplicationContext private val context: Context) {

    /** Keeps read access to a picked document across process restarts (needed for background upload). */
    fun keepAccess(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** Reads format, size, duration and display dimensions without decoding the video. */
    suspend fun inspect(uri: Uri): VideoInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var name: String? = null
            var size = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    name = c.getString(0)
                    if (!c.isNull(1)) size = c.getLong(1)
                }
            }
            if (size <= 0) {
                size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            }
            val mime = resolver.getType(uri)?.lowercase()?.takeIf { it in VideoRules.ALLOWED_MIME }
                ?: VideoRules.mimeFromName(name)
                ?: resolver.getType(uri).orEmpty()

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                val rotated = rotation == 90 || rotation == 270
                VideoInfo(
                    mimeType = mime,
                    sizeBytes = size,
                    durationMs = duration,
                    width = if (rotated) h else w,
                    height = if (rotated) w else h,
                )
            } finally {
                retriever.release()
            }
        }.getOrNull()
    }
}
