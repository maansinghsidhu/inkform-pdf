package io.appfactory.inkform.data.vision

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Memory-safe bitmap decoder enforcing bounded sampling (`inJustDecodeBounds` + `inSampleSize`)
 * and EXIF / CameraX sensor orientation normalization off the main thread.
 */
object PaperBitmapDecoder {
    private const val MAX_DECODE_SIDE = 1440

    suspend fun decodeFromUri(
        context: Context,
        uri: Uri,
        maxSide: Int = MAX_DECODE_SIDE,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val rotation = readExifRotation(appContext, uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return@withContext null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded =
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@withContext null
        applyRotationAndScale(decoded, rotation, maxSide)
    }

    fun decodeFromBytes(
        bytes: ByteArray,
        rotationDegrees: Int = 0,
        maxSide: Int = MAX_DECODE_SIDE,
    ): Bitmap? {
        val bounds =
            if (bytes.isEmpty()) {
                null
            } else {
                BitmapFactory.Options().apply { inJustDecodeBounds = true }.also {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, it)
                }
            }
        val decoded =
            if (bounds == null || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                null
            } else {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            }
        return decoded?.let { applyRotationAndScale(it, rotationDegrees, maxSide) }
    }

    fun decodeFromImageProxy(
        image: ImageProxy,
        maxSide: Int = MAX_DECODE_SIDE,
    ): Bitmap? {
        val rotation = image.imageInfo.rotationDegrees
        val bytes =
            when {
                image.format == ImageFormat.JPEG || image.planes.size == 1 ->
                    image.planes.firstOrNull()?.buffer?.let { buf ->
                        ByteArray(buf.remaining()).also { buf.get(it) }
                    }
                image.planes.size >= 3 -> yuvPlanesToJpeg(image)
                else -> null
            }
        return bytes?.let { decodeFromBytes(it, rotationDegrees = rotation, maxSide = maxSide) }
    }

    private fun readExifRotation(
        context: Context,
        uri: Uri,
    ): Int = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            when (
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)

    private fun computeInSampleSize(
        width: Int,
        height: Int,
        maxSide: Int,
    ): Int {
        var sample = 1
        while (max(width / sample, height / sample) > maxSide * 2) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    private fun applyRotationAndScale(
        bitmap: Bitmap,
        rotationDegrees: Int,
        maxSide: Int,
    ): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        val scale = if (longest > maxSide) maxSide.toFloat() / longest else 1f
        if (rotationDegrees == 0 && scale >= 0.999f) return bitmap
        val matrix = Matrix().apply {
            if (scale < 0.999f) postScale(scale, scale)
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) bitmap.recycle()
        return transformed
    }

    private fun yuvPlanesToJpeg(image: ImageProxy): ByteArray? {
        val yBuf = image.planes[0].buffer
        val uBuf = image.planes[1].buffer
        val vBuf = image.planes[2].buffer
        val ySize = yBuf.remaining()
        val uSize = uBuf.remaining()
        val vSize = vBuf.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuf.get(nv21, 0, ySize)
        vBuf.get(nv21, ySize, vSize)
        uBuf.get(nv21, ySize + vSize, uSize)
        val yuv = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        return ByteArrayOutputStream().use { out ->
            val ok = yuv.compressToJpeg(Rect(0, 0, image.width, image.height), 92, out)
            if (ok) out.toByteArray() else null
        }
    }
}
