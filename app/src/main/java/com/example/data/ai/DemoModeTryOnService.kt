package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.model.FitPreference
import kotlinx.coroutines.delay

/**
 * Explicitly labeled local preview simulation fallback.
 * Automatically activates when a REST provider has no API key configured (or when
 * Demo Mode is explicitly selected) so every screen, Before/After slider, save,
 * gallery export, and share flow can be exercised immediately without errors.
 */
class DemoModeTryOnService : VirtualTryOnEngine {
    override val providerName: String = "Demo Mode"
    override val isDemoMode: Boolean = true

    override suspend fun generateVirtualTryOn(
        basePhotoBitmap: Bitmap,
        garments: List<GarmentBitmapInput>,
        fitPreference: FitPreference
    ): Bitmap {
        // Brief simulated latency so users can preview the shimmer loader animation cleanly.
        delay(1400L)

        val width = basePhotoBitmap.width.coerceAtLeast(720)
        val height = basePhotoBitmap.height.coerceAtLeast(960)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // Subtle warm editorial grade over base photo so Before/After slider visibly shifts
        val gradePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val matrix = ColorMatrix().apply { setSaturation(1.12f) }
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        val destRect = Rect(0, 0, width, height)
        canvas.drawBitmap(basePhotoBitmap, null, destRect, gradePaint)

        // Soft warm champagne studio vignette
        val vignette = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.argb(45, 212, 175, 55),
                    Color.TRANSPARENT,
                    Color.argb(150, 14, 14, 17)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignette)

        // Render compact garment preview cards (up to 6 selected pieces) with category labels
        val previewItems = garments.take(6)
        val useTwoColumns = previewItems.size > 3
        val cardSize = if (useTwoColumns) {
            (width * 0.19f).coerceIn(92f, 165f)
        } else {
            (width * 0.23f).coerceIn(110f, 200f)
        }
        val rightMargin = width * 0.04f
        val startY = height * 0.18f
        val gap = (width * 0.02f).coerceIn(10f, 20f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(225, 212, 175, 55)
        }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 18, 18, 22)
        }
        val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 14, 14, 17)
        }
        val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 175, 55)
            textSize = (cardSize * 0.135f).coerceIn(12f, 22f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val cardHeight = cardSize * 1.2f
        previewItems.forEachIndexed { index, garment ->
            val col = if (useTwoColumns) index % 2 else 0
            val row = if (useTwoColumns) index / 2 else index
            val rightEdge = width - rightMargin - col * (cardSize + gap)
            val topEdge = startY + row * (cardHeight + gap)
            val cardRect = RectF(
                rightEdge - cardSize,
                topEdge,
                rightEdge,
                topEdge + cardHeight
            )
            canvas.drawRoundRect(cardRect, 18f, 18f, shadowPaint)
            val innerRect = RectF(
                cardRect.left + 7f,
                cardRect.top + 7f,
                cardRect.right - 7f,
                cardRect.bottom - 7f
            )
            canvas.drawBitmap(garment.bitmap, null, innerRect, Paint(Paint.ANTI_ALIAS_FLAG))

            val categoryTag = com.example.data.model.WardrobeCategory.fromId(garment.item.category)
                .shortLabel.uppercase().take(8)
            val pillH = labelTextPaint.textSize + 10f
            val pillRect = RectF(
                cardRect.left + 10f,
                cardRect.bottom - pillH - 10f,
                cardRect.right - 10f,
                cardRect.bottom - 10f
            )
            canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, labelBgPaint)
            canvas.drawText(
                categoryTag,
                pillRect.centerX(),
                pillRect.centerY() + (labelTextPaint.textSize * 0.34f),
                labelTextPaint
            )

            canvas.drawRoundRect(cardRect, 18f, 18f, borderPaint)
        }

        // Unmistakable DEMO PREVIEW watermark badge (top-center)
        val badgeText = "DEMO PREVIEW · ${fitPreference.label.uppercase()}"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 14, 17)
            textSize = (width * 0.030f).coerceIn(18f, 30f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeWidth = textPaint.measureText(badgeText) + 48f
        val badgeHeight = textPaint.textSize + 24f
        val badgeRect = RectF(
            (width - badgeWidth) / 2f,
            height * 0.09f,
            (width + badgeWidth) / 2f,
            height * 0.09f + badgeHeight
        )
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 212, 175, 55)
        }
        canvas.drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgeBg)
        canvas.drawText(
            badgeText,
            badgeRect.centerX(),
            badgeRect.centerY() + (textPaint.textSize * 0.34f),
            textPaint
        )

        return output
    }

    override suspend fun testConnection(): ConnectionTestResult {
        return ConnectionTestResult.DemoActive(
            "Demo Mode active — add an API key or choose Firebase AI for live generation."
        )
    }
}
