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

        // Render compact stacked garment preview cards on right edge
        val cardSize = (width * 0.24f).coerceIn(110f, 210f)
        val rightMargin = width * 0.045f
        var cursorY = height * 0.20f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(220, 212, 175, 55)
        }
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 18, 18, 22)
        }

        garments.take(3).forEach { garment ->
            val cardRect = RectF(
                width - rightMargin - cardSize,
                cursorY,
                width - rightMargin,
                cursorY + cardSize * 1.18f
            )
            canvas.drawRoundRect(cardRect, 20f, 20f, shadowPaint)
            val innerRect = RectF(
                cardRect.left + 8f,
                cardRect.top + 8f,
                cardRect.right - 8f,
                cardRect.bottom - 8f
            )
            canvas.drawBitmap(garment.bitmap, null, innerRect, Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.drawRoundRect(cardRect, 20f, 20f, borderPaint)
            cursorY = cardRect.bottom + 18f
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
