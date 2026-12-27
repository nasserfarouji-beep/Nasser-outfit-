package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedImageResult(
    val filePath: String,
    val fileSizeBytes: Long,
    val width: Int,
    val height: Int
)

class ImageStorageManager(private val context: Context) {
    private val photosDir: File get() = File(context.filesDir, "photos").apply { mkdirs() }
    private val wardrobeDir: File get() = File(context.filesDir, "wardrobe").apply { mkdirs() }
    private val looksDir: File get() = File(context.filesDir, "looks").apply { mkdirs() }
    private val sharedCacheDir: File get() = File(context.cacheDir, "shared").apply { mkdirs() }

    suspend fun saveCompressedFromUri(
        uri: Uri,
        isWardrobeItem: Boolean,
        maxDimensionPx: Int,
        jpegQuality: Int
    ): SavedImageResult = withContext(Dispatchers.IO) {
        val targetDir = if (isWardrobeItem) wardrobeDir else photosDir
        val bitmap = decodeSampledAndOrientedBitmap(uri, maxDimensionPx)
            ?: throw IllegalArgumentException("Could not decode the selected image.")
        try {
            val resized = scaleDownIfNeeded(bitmap, maxDimensionPx)
            val result = writeBitmapToJpeg(resized, targetDir, jpegQuality)
            if (resized !== bitmap) resized.recycle()
            result
        } finally {
            bitmap.recycle()
        }
    }

    fun loadBitmapFromUriSafe(uri: Uri, maxDimensionPx: Int = 720): Bitmap? =
        runCatching { decodeSampledAndOrientedBitmap(uri, maxDimensionPx) }.getOrNull()

    suspend fun saveCompressedFromFile(
        sourceFile: File,
        isWardrobeItem: Boolean,
        maxDimensionPx: Int,
        jpegQuality: Int
    ): SavedImageResult = withContext(Dispatchers.IO) {
        val uri = Uri.fromFile(sourceFile)
        val result = saveCompressedFromUri(uri, isWardrobeItem, maxDimensionPx, jpegQuality)
        runCatching { sourceFile.delete() }
        result
    }

    suspend fun saveCompressedFromBitmap(
        bitmap: Bitmap,
        isWardrobeItem: Boolean,
        maxDimensionPx: Int = 1024,
        jpegQuality: Int = 88
    ): SavedImageResult = withContext(Dispatchers.IO) {
        val targetDir = if (isWardrobeItem) wardrobeDir else photosDir
        val safeMax = maxDimensionPx.coerceIn(256, 1024)
        val resized = scaleDownIfNeeded(bitmap, safeMax)
        try {
            writeBitmapToJpeg(resized, targetDir, jpegQuality)
        } finally {
            if (resized !== bitmap) resized.recycle()
        }
    }

    suspend fun saveCompressedFromDrawableAny(
        drawableResId: Int,
        isWardrobeItem: Boolean,
        maxDimensionPx: Int = 1024,
        jpegQuality: Int = 88
    ): SavedImageResult = withContext(Dispatchers.IO) {
        val targetDir = if (isWardrobeItem) wardrobeDir else photosDir
        val safeMax = maxDimensionPx.coerceIn(256, 1024)

        // First try fast sampled bitmap decode for raster JPG/PNG resources
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, drawableResId, bounds)
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds, safeMax, safeMax)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeResource(context.resources, drawableResId, decodeOpts)
            if (decoded != null) {
                return@withContext try {
                    val resized = scaleDownIfNeeded(decoded, safeMax)
                    val saved = writeBitmapToJpeg(resized, targetDir, jpegQuality)
                    if (resized !== decoded) resized.recycle()
                    saved
                } finally {
                    decoded.recycle()
                }
            }
        }

        // Fallback for XML <vector> drawables: render cleanly onto a matte charcoal ARGB_8888 canvas
        val drawable = ContextCompat.getDrawable(context, drawableResId)
            ?: throw IllegalArgumentException("Could not load drawable resource $drawableResId")
        val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 720
        val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 860
        val scale = (safeMax.toFloat() / max(intrinsicW, intrinsicH).toFloat()).coerceAtMost(3f)
        val targetW = (intrinsicW * scale).roundToInt().coerceIn(320, safeMax)
        val targetH = (intrinsicH * scale).roundToInt().coerceIn(320, safeMax)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.rgb(22, 22, 27))
            drawable.setBounds(0, 0, targetW, targetH)
            drawable.draw(canvas)
            writeBitmapToJpeg(bitmap, targetDir, jpegQuality)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun saveGeneratedLookBitmap(
        bitmap: Bitmap,
        jpegQuality: Int = 90,
        includeWatermark: Boolean = true
    ): SavedImageResult = withContext(Dispatchers.IO) {
        if (includeWatermark) {
            val watermarked = applyBrandWatermark(bitmap, "NASSER OUTFIT")
            try {
                writeBitmapToJpeg(watermarked, looksDir, jpegQuality)
            } finally {
                if (watermarked !== bitmap) watermarked.recycle()
            }
        } else {
            writeBitmapToJpeg(bitmap, looksDir, jpegQuality)
        }
    }

    internal fun applyBrandWatermark(source: Bitmap, label: String): Bitmap {
        val output = source.copy(Bitmap.Config.ARGB_8888, true) ?: return source
        val canvas = Canvas(output)
        val width = output.width.toFloat()
        val height = output.height.toFloat()
        val textSize = (width * 0.026f).coerceIn(14f, 26f)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 245, 247)
            this.textSize = textSize
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textWidth = textPaint.measureText(label)
        val padH = textSize * 0.9f
        val padV = textSize * 0.52f
        val margin = width * 0.036f
        val pillRect = RectF(
            width - margin - textWidth - padH * 2f,
            height - margin - textSize - padV * 2f,
            width - margin,
            height - margin
        )
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 14, 14, 17)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (width * 0.0022f).coerceIn(1.5f, 3f)
            color = Color.argb(200, 212, 175, 55)
        }
        val radius = pillRect.height() / 2f
        canvas.drawRoundRect(pillRect, radius, radius, bgPaint)
        canvas.drawRoundRect(pillRect, radius, radius, borderPaint)
        canvas.drawText(
            label,
            pillRect.left + padH,
            pillRect.centerY() + (textSize * 0.34f),
            textPaint
        )
        return output
    }

    suspend fun saveTempTryOnBitmap(bitmap: Bitmap): SavedImageResult = withContext(Dispatchers.IO) {
        writeBitmapToJpeg(bitmap, sharedCacheDir, 90)
    }

    suspend fun saveDrawableAsLocalFile(
        drawableResId: Int,
        isWardrobeItem: Boolean,
        fileNamePrefix: String,
        maxDimensionPx: Int = 1024,
        jpegQuality: Int = 88
    ): SavedImageResult = withContext(Dispatchers.IO) {
        val targetDir = if (isWardrobeItem) wardrobeDir else photosDir
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, drawableResId, options)
        options.inSampleSize = calculateInSampleSize(options, maxDimensionPx, maxDimensionPx)
        options.inJustDecodeBounds = false
        val bitmap = BitmapFactory.decodeResource(context.resources, drawableResId, options)
            ?: throw IllegalStateException("Could not decode starter resource $drawableResId")
        try {
            val resized = scaleDownIfNeeded(bitmap, maxDimensionPx)
            val outFile = File(targetDir, "${fileNamePrefix}_${UUID.randomUUID().toString().take(8)}.jpg")
            FileOutputStream(outFile).use { stream ->
                resized.compress(Bitmap.CompressFormat.JPEG, jpegQuality, stream)
            }
            val result = SavedImageResult(
                filePath = outFile.absolutePath,
                fileSizeBytes = outFile.length(),
                width = resized.width,
                height = resized.height
            )
            if (resized !== bitmap) resized.recycle()
            result
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun loadCompressedBitmap(
        filePath: String,
        maxDimensionPx: Int = 1024
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds, maxDimensionPx, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(filePath, decodeOptions) ?: return@withContext null
        val scaled = scaleDownIfNeeded(decoded, maxDimensionPx)
        if (scaled !== decoded) decoded.recycle()
        scaled
    }

    suspend fun deleteFileQuietly(filePath: String) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (file.exists()) file.delete()
        }
    }

    suspend fun exportToGallery(filePath: String, displayTitle: String): Uri? =
        withContext(Dispatchers.IO) {
            val sourceFile = File(filePath)
            if (!sourceFile.exists()) return@withContext null
            val safeName = displayTitle
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(40)
                .ifBlank { "nasser_outfit_look" }
            val filename = "${safeName}_${System.currentTimeMillis()}.jpg"

            runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/NasserOutfit"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            }.onFailure {
                Log.e(TAG, "Failed exporting look to MediaStore", it)
            }.getOrNull()
        }

    fun buildShareIntent(filePath: String, title: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title — styled with Nasser Outfit")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.onFailure {
            Log.e(TAG, "Failed building FileProvider share intent", it)
        }.getOrNull()
    }

    suspend fun calculateTotalStorageBytes(): Long = withContext(Dispatchers.IO) {
        directorySize(photosDir) + directorySize(wardrobeDir) + directorySize(looksDir)
    }

    suspend fun clearTempCache(): Long = withContext(Dispatchers.IO) {
        val before = directorySize(sharedCacheDir)
        sharedCacheDir.listFiles()?.forEach { runCatching { it.delete() } }
        before
    }

    fun createCameraTempFile(): File {
        return File(sharedCacheDir, "capture_${System.currentTimeMillis()}.jpg")
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun writeBitmapToJpeg(
        bitmap: Bitmap,
        targetDir: File,
        jpegQuality: Int
    ): SavedImageResult {
        val file = File(targetDir, "img_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(60, 95), stream)
        }
        return SavedImageResult(
            filePath = file.absolutePath,
            fileSizeBytes = file.length(),
            width = bitmap.width,
            height = bitmap.height
        )
    }

    private fun decodeSampledAndOrientedBitmap(uri: Uri, maxDimensionPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds, maxDimensionPx, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val rotationDegrees = readExifRotationDegrees(uri)
        if (rotationDegrees == 0) return decoded

        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, matrix, true
        )
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun readExifRotationDegrees(uri: Uri): Int {
        return runCatching {
            val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val largestSide = max(bitmap.width, bitmap.height)
        if (largestSide <= maxDimensionPx) return bitmap
        val ratio = maxDimensionPx.toFloat() / largestSide.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight &&
                (halfWidth / inSampleSize) >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    companion object {
        private const val TAG = "ImageStorageManager"

        fun starterResources(): StarterSeedSpec = StarterSeedSpec(
            studioModelDrawable = R.drawable.img_model_studio_1798247078960,
            blazerDrawable = R.drawable.img_sample_blazer_1798247079373,
            trousersDrawable = R.drawable.img_sample_trousers_1798247079226,
            sneakersDrawable = R.drawable.img_sample_sneakers_1798247080036
        )
    }
}

data class StarterSeedSpec(
    val studioModelDrawable: Int,
    val blazerDrawable: Int,
    val trousersDrawable: Int,
    val sneakersDrawable: Int
)
