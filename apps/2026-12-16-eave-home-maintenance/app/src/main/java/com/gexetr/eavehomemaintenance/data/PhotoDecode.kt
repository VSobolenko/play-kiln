package com.gexetr.eavehomemaintenance.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memory-safe bitmap decoding for stored photos.
 *
 * A modern phone photo can be 64 MB+ uncompressed; decoding it at full resolution on the main
 * thread is an OOM/ANR waiting to happen. [decodeSampled] reads bounds with `inJustDecodeBounds`,
 * computes a power-of-two `inSampleSize` whose result's longest side is at most the requested
 * (clamped) dimension, decodes only that sampled bitmap, then applies the EXIF orientation.
 * [decodeSampledAsync] runs the same work on [Dispatchers.IO] for callers on the main thread.
 *
 * The pure sizing/orientation helpers ([calculateInSampleSize], [normalizedMaxDimension],
 * [rotationDegreesForOrientation], [flipHorizontalForOrientation]) are JVM unit-tested.
 */
object PhotoDecode {
    const val DEFAULT_MAX_DIMENSION_PX: Int = 2048
    const val MIN_MAX_DIMENSION_PX: Int = 64
    const val MAX_MAX_DIMENSION_PX: Int = 4096

    /** Clamps a requested decode bound to a sane range so an arbitrary value cannot blow memory. */
    fun normalizedMaxDimension(maxDimensionPx: Int): Int =
        maxDimensionPx.coerceIn(MIN_MAX_DIMENSION_PX, MAX_MAX_DIMENSION_PX)

    /**
     * Power-of-two sample size so both sampled dimensions fit within [maxDimensionPx]'s bound
     * (the longest side is <= the normalized max dimension). Returns 1 for invalid bounds.
     */
    fun calculateInSampleSize(width: Int, height: Int, maxDimensionPx: Int): Int {
        if (width <= 0 || height <= 0) return 1
        val maxDimension = normalizedMaxDimension(maxDimensionPx)
        var sample = 1
        while (maxOf(width, height) / sample > maxDimension) {
            sample = sample shl 1
            if (sample <= 0) return 1 shl 20
        }
        return sample
    }

    /** Approximate sampled dimension for preview sizing/layout decisions. */
    fun sampledDimension(original: Int, sampleSize: Int): Int {
        if (original <= 0 || sampleSize <= 1) return original.coerceAtLeast(0)
        return (original / sampleSize).coerceAtLeast(1)
    }

    /** Clockwise rotation degrees needed to display an EXIF orientation upright. */
    fun rotationDegreesForOrientation(orientation: Int): Int = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90,
        ExifInterface.ORIENTATION_TRANSPOSE -> 90
        ExifInterface.ORIENTATION_ROTATE_180,
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
        ExifInterface.ORIENTATION_ROTATE_270,
        ExifInterface.ORIENTATION_TRANSVERSE -> 270
        else -> 0
    }

    /** Whether a horizontal mirror is applied (before/with rotation) for this EXIF orientation. */
    fun flipHorizontalForOrientation(orientation: Int): Boolean = when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
        ExifInterface.ORIENTATION_FLIP_VERTICAL,
        ExifInterface.ORIENTATION_TRANSPOSE,
        ExifInterface.ORIENTATION_TRANSVERSE -> true
        else -> false
    }

    /**
     * Decodes [file] sampled to at most [maxDimensionPx] on its longest side and applies EXIF
     * orientation. Returns null for missing/corrupt files or decode failure; never throws.
     */
    fun decodeSampled(file: File, maxDimensionPx: Int = DEFAULT_MAX_DIMENSION_PX): Bitmap? {
        if (!file.isFile) return null
        val targetDimension = normalizedMaxDimension(maxDimensionPx)
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetDimension)
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions) ?: return null
            applyExifOrientation(file, decoded)
        } catch (_: Throwable) {
            null
        }
    }

    /** Runs [decodeSampled] on [Dispatchers.IO] for UI callers. */
    suspend fun decodeSampledAsync(
        file: File,
        maxDimensionPx: Int = DEFAULT_MAX_DIMENSION_PX,
    ): Bitmap? = withContext(Dispatchers.IO) {
        decodeSampled(file, maxDimensionPx)
    }

    private fun applyExifOrientation(file: File, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = rotationDegreesForOrientation(orientation)
        val flip = flipHorizontalForOrientation(orientation)
        if (degrees == 0 && !flip) return bitmap
        return try {
            val matrix = Matrix()
            if (degrees != 0) matrix.setRotate(degrees.toFloat())
            if (flip) matrix.postScale(-1f, 1f)
            val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (transformed !== bitmap) bitmap.recycle()
            transformed
        } catch (_: Throwable) {
            bitmap
        }
    }
}
