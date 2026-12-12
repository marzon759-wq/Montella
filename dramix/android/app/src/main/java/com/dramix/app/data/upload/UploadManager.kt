package com.dramix.app.data.upload

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dramix.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UploadState {
    data object Queued : UploadState
    data class Uploading(val progress: Float, val finalizing: Boolean) : UploadState
    data object Done : UploadState
    data class Failed(@StringRes val messageRes: Int) : UploadState
}

@Singleton
class UploadManager @Inject constructor(
    @ApplicationContext context: Context,
    private val json: Json,
) {

    private val workManager = WorkManager.getInstance(context)

    /** Remembers what was being uploaded so a failed upload can be retried without re-picking. */
    private val pending = context.getSharedPreferences("pending_uploads", Context.MODE_PRIVATE)

    fun enqueue(seriesId: String, episodeId: String, title: String, uri: Uri, info: VideoInfo) {
        pending.edit().putString(
            episodeId,
            json.encodeToString(PendingUpload.serializer(), PendingUpload(seriesId, title, uri.toString(), info.mimeType, info.sizeBytes, info.durationMs, info.width, info.height)),
        ).apply()
        val request = OneTimeWorkRequestBuilder<UploadWorker>()
            .setInputData(
                workDataOf(
                    UploadWorker.KEY_EPISODE_ID to episodeId,
                    UploadWorker.KEY_URI to uri.toString(),
                    UploadWorker.KEY_TITLE to title,
                    UploadWorker.KEY_MIME to info.mimeType,
                    UploadWorker.KEY_SIZE to info.sizeBytes,
                    UploadWorker.KEY_DURATION_MS to info.durationMs,
                    UploadWorker.KEY_WIDTH to info.width,
                    UploadWorker.KEY_HEIGHT to info.height,
                ),
            )
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .addTag(TAG)
            .addTag(seriesTag(seriesId))
            .addTag(episodeTag(episodeId))
            .build()
        workManager.enqueueUniqueWork(uniqueName(episodeId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(episodeId: String) {
        workManager.cancelUniqueWork(uniqueName(episodeId))
        pending.edit().remove(episodeId).apply()
    }

    fun canRetry(episodeId: String): Boolean = pending.contains(episodeId)

    /** Re-runs a failed upload with the same file. @return false if the file is no longer known. */
    fun retry(episodeId: String): Boolean {
        val p = pending.getString(episodeId, null)
            ?.let { runCatching { json.decodeFromString(PendingUpload.serializer(), it) }.getOrNull() } ?: return false
        enqueue(p.seriesId, episodeId, p.title, Uri.parse(p.uri), VideoInfo(p.mime, p.size, p.durationMs, p.width, p.height))
        return true
    }

    fun forget(episodeId: String) {
        pending.edit().remove(episodeId).apply()
    }

    /** Live state of every upload of a series, keyed by episode id (latest attempt wins). */
    fun observeSeries(seriesId: String): Flow<Map<String, UploadState>> =
        workManager.getWorkInfosByTagFlow(seriesTag(seriesId)).map { infos ->
            infos.mapNotNull { info ->
                val episodeId = info.tags.firstOrNull { it.startsWith(EPISODE_PREFIX) }?.removePrefix(EPISODE_PREFIX)
                    ?: return@mapNotNull null
                val state = when (info.state) {
                    WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> UploadState.Queued
                    WorkInfo.State.RUNNING -> UploadState.Uploading(
                        info.progress.getFloat(UploadWorker.KEY_PROGRESS, 0f),
                        info.progress.getBoolean(UploadWorker.KEY_FINALIZING, false),
                    )
                    WorkInfo.State.SUCCEEDED -> UploadState.Done
                    WorkInfo.State.FAILED -> UploadState.Failed(
                        info.outputData.getInt(UploadWorker.KEY_ERROR_RES, R.string.error_upload_failed),
                    )
                    WorkInfo.State.CANCELLED -> return@mapNotNull null
                }
                episodeId to state
            }.toMap()
        }

    private fun uniqueName(episodeId: String) = "upload_$episodeId"
    private fun seriesTag(seriesId: String) = "series_$seriesId"
    private fun episodeTag(episodeId: String) = "$EPISODE_PREFIX$episodeId"

    @Serializable
    private data class PendingUpload(
        val seriesId: String,
        val title: String,
        val uri: String,
        val mime: String,
        val size: Long,
        val durationMs: Long,
        val width: Int,
        val height: Int,
    )

    private companion object {
        const val TAG = "video_upload"
        const val EPISODE_PREFIX = "episode_"
    }
}
