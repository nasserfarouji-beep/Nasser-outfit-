package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BeforeAfterSlider(
    beforeFilePath: String,
    afterBitmap: Bitmap? = null,
    afterFilePath: String? = null,
    modifier: Modifier = Modifier,
    initialFraction: Float = 0.5f,
    showBadges: Boolean = true
) {
    var splitFraction by remember(beforeFilePath, afterBitmap, afterFilePath) {
        mutableFloatStateOf(initialFraction.coerceIn(0.05f, 0.95f))
    }
    var wasNearCenter by remember { mutableStateOf(true) }

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .testTag("before_after_slider")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        val next = (offset.x / size.width.toFloat()).coerceIn(0.04f, 0.96f)
                        splitFraction = next
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        val next = (change.position.x / size.width.toFloat()).coerceIn(0.04f, 0.96f)
                        val nearCenter = abs(next - 0.5f) < 0.025f
                        if (nearCenter && !wasNearCenter) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        wasNearCenter = nearCenter
                        splitFraction = next
                    }
                }
            }
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val handleX = (totalWidthPx * splitFraction).roundToInt()

        // Base (AFTER) full layer
        if (afterBitmap != null) {
            Image(
                bitmap = afterBitmap.asImageBitmap(),
                contentDescription = "Virtual try-on result",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!afterFilePath.isNullOrBlank()) {
            AsyncImage(
                model = File(afterFilePath),
                contentDescription = "Virtual try-on result",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Clipped BEFORE overlay layer (left side)
        AsyncImage(
            model = File(beforeFilePath),
            contentDescription = "Original base photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(
                        left = 0f,
                        top = 0f,
                        right = size.width * splitFraction,
                        bottom = size.height
                    ) {
                        this@drawWithContent.drawContent()
                    }
                }
        )

        // Vertical hairline divider with subtle glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dividerX = size.width * splitFraction
            drawLine(
                color = Color.Black.copy(alpha = 0.35f),
                start = Offset(dividerX, 0f),
                end = Offset(dividerX, size.height),
                strokeWidth = 4.dp.toPx()
            )
            drawLine(
                color = primaryColor.copy(alpha = 0.95f),
                start = Offset(dividerX, 0f),
                end = Offset(dividerX, size.height),
                strokeWidth = 1.6.dp.toPx()
            )
        }

        // Glassmorphic + champagne draggable handle
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .offset { IntOffset(x = handleX - with(density) { 24.dp.roundToPx() }, y = 0) },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CompareArrows,
                        contentDescription = "Drag to compare before and after",
                        tint = onPrimaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (showBadges) {
            if (splitFraction > 0.24f) {
                Surface(
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 66.dp)
                ) {
                    Text(
                        text = "BEFORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (splitFraction < 0.76f) {
                Surface(
                    color = primaryColor.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp, top = 66.dp)
                ) {
                    Text(
                        text = "AFTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimaryColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}
