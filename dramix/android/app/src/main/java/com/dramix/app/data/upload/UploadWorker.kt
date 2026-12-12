package com.dramix.app.data.upload

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.dramix.app.R
import com.dramix.app.core.result.AppError
import com.dramix.app.data.repository.CreatorRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Uploads one episode video: asks the backend for a presigned R2 URL, streams the file
 * straight to Cloudflare R2 with progress, then lets the backend verify and attach it.
 * Runs as a foreground job so it survives the app going to background.
 */
@HiltWorker
class UploadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val creatorRepository: CreatorRepository,
    okHttp: OkHttpClient,
) : CoroutineWorker(appContext, params) {

    private val uploadClient = okHttp.newBuilder()
        .writeTimeout(5, TimeUnit.MINUTES)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val episodeId = inputData.getString(KEY_EPISODE_ID) ?: return@withContext Result.failure()
        val uri = inputData.getString(KEY_URI)?.toUri() ?: return@withContext Result.failure()
        val title = inputData.getString(KEY_TITLE).orEmpty()
        val mime = inputData.getString(KEY_MIME) ?: return@withContext Result.failure()
        val size = inputData.getLong(KEY_SIZE, -1)
        val durationMs = inputData.getLong(KEY_DURATION_MS, 0)
        val width = inputData.getInt(KEY_WIDTH, 0)
        val height = inputData.getInt(KEY_HEIGHT, 0)

        runCatching { setForeground(foregroundInfo(title, 0)) }

        try {
            setProgress(workDataOf(KEY_PROGRESS to 0f))
            val ticket = creatorRepository.createUpload(episodeId, mime, size)

            var lastReported = -1
            val body = ProgressRequestBody(applicationContext.contentResolver, uri, mime, size) { sent, total ->
                val percent = if (total > 0) (sent * 100 / total).toInt() else 0
                if (percent != lastReported) {
                    lastReported = percent
                    setProgressAsync(workDataOf(KEY_PROGRESS to percent / 100f))
                    if (percent % 5 == 0) runCatching { setForegroundAsync(foregroundInfo(title, percent)) }
                }
            }
            val request = Request.Builder().url(ticket.uploadUrl).put(body).build()
            uploadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("R2 upload failed: HTTP ${response.code}")
            }

            setProgress(workDataOf(KEY_PROGRESS to 1f, KEY_FINALIZING to true))
            creatorRepository.completeUpload(
                episodeId = episodeId,
                key = ticket.key,
                durationSec = VideoRules.serverDurationSec(durationMs),
                width = width,
                height = height,
            )
            Result.success()
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            val error = AppError.from(t)
            // Transient network trouble: let WorkManager retry with backoff (up to 3 tries).
            if (error == AppError.Network && runAttemptCount < MAX_AUTO_RETRIES) {
                Result.retry()
            } else {
                Result.failure(workDataOf(KEY_ERROR_RES to error.messageRes))
            }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo =
        foregroundInfo(inputData.getString(KEY_TITLE).orEmpty(), 0)

    private fun foregroundInfo(title: String, percent: Int): ForegroundInfo {
        val notification: Notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(applicationContext.getString(R.string.upload_notification_title))
            .setContentText(title)
            .setProgress(100, percent, percent == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        val id = NOTIFICATION_BASE + (inputData.getString(KEY_EPISODE_ID)?.hashCode() ?: 0) % 1000
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "uploads"
        private const val NOTIFICATION_BASE = 4000
        private const val MAX_AUTO_RETRIES = 3
        const val KEY_EPISODE_ID = "episode_id"
        const val KEY_URI = "uri"
        const val KEY_TITLE = "title"
        const val KEY_MIME = "mime"
        const val KEY_SIZE = "size"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_WIDTH = "width"
        const val KEY_HEIGHT = "height"
        const val KEY_PROGRESS = "progress"
        const val KEY_FINALIZING = "finalizing"
        const val KEY_ERROR_RES = "error_res"
    }
}
