package com.dramix.app.data.upload

import android.content.ContentResolver
import android.net.Uri
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.IOException

/** Streams a content:// URI to the request body (no copy in memory) and reports progress. */
class ProgressRequestBody(
    private val resolver: ContentResolver,
    private val uri: Uri,
    private val contentType: String,
    private val length: Long,
    private val onProgress: (sent: Long, total: Long) -> Unit,
) : RequestBody() {

    override fun contentType(): MediaType = contentType.toMediaType()

    override fun contentLength(): Long = length

    override fun writeTo(sink: BufferedSink) {
        val input = resolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
        input.source().use { source ->
            var sent = 0L
            while (true) {
                val read = source.read(sink.buffer, SEGMENT)
                if (read == -1L) break
                sent += read
                sink.emit()
                onProgress(sent, length)
            }
        }
    }

    // A retried request must be able to re-open the stream.
    override fun isOneShot(): Boolean = false

    private companion object { const val SEGMENT = 64L * 1024 }
}
