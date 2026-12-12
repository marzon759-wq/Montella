package com.dramix.app.data.upload

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/** Downscales picked images and re-encodes them as JPEG (also strips EXIF/location data). */
@Singleton
class ImageCompressor @Inject constructor(@ApplicationContext private val context: Context) {

    suspend fun compress(uri: Uri, maxDimension: Int, quality: Int = 85): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val largest = max(info.size.width, info.size.height)
                    if (largest > maxDimension) {
                        val scale = maxDimension.toFloat() / largest
                        decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                @Suppress("DEPRECATION")
                val full = MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                val largest = max(full.width, full.height)
                if (largest > maxDimension) {
                    val scale = maxDimension.toFloat() / largest
                    Bitmap.createScaledBitmap(full, (full.width * scale).toInt(), (full.height * scale).toInt(), true)
                } else full
            }
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                out.toByteArray()
            }
        }.getOrNull()
    }
}
