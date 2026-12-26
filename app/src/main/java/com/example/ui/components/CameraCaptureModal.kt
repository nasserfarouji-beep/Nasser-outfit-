package com.example.ui.components

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.model.FramingMode
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import java.io.File

@Composable
fun CameraCaptureModal(
    initialFramingMode: FramingMode,
    createTempFile: () -> File,
    onPhotoAccepted: (File) -> Unit,
    onDismiss: () -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var lensFacing by remember {
        mutableIntStateOf(
            if (initialFramingMode == FramingMode.GARMENT) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
        )
    }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var framingMode by remember { mutableStateOf(initialFramingMode) }
    var capturedFile by remember { mutableStateOf<File?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    BackHandler {
        if (capturedFile != null) {
            capturedFile?.delete()
            capturedFile = null
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(lensFacing, flashMode) {
        imageCapture.flashMode = flashMode
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                val finalSelector = if (cameraProvider.hasCamera(selector)) {
                    selector
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    finalSelector,
                    preview,
                    imageCapture
                )
            }.onFailure { error ->
                Log.e("CameraCaptureModal", "Failed binding CameraX", error)
                onCameraError("Could not start camera preview on this device.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AnimatedContent(
            targetState = capturedFile,
            label = "camera_preview_vs_review",
            modifier = Modifier.fillMaxSize()
        ) { file ->
            if (file == null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )

                    FramingGuideOverlay(
                        mode = framingMode,
                        guideColor = MaterialTheme.colorScheme.primary
                    )

                    // Top bar controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape)
                                .testTag("camera_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close camera",
                                tint = Color.White
                            )
                        }

                        Surface(
                            color = GlassSurface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = framingMode.hint,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                flashMode = when (flashMode) {
                                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GlassSurface)
                                .border(1.dp, GlassBorder, CircleShape)
                                .testTag("camera_flash_button")
                        ) {
                            Icon(
                                imageVector = when (flashMode) {
                                    ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                                    ImageCapture.FLASH_MODE_OFF -> Icons.Filled.FlashOff
                                    else -> Icons.Filled.FlashAuto
                                },
                                contentDescription = "Toggle flash mode",
                                tint = if (flashMode == ImageCapture.FLASH_MODE_ON) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White
                                }
                            )
                        }
                    }

                    // Bottom framing selector & shutter
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.62f))
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 18.dp)
                        ) {
                            FramingMode.entries.forEach { mode ->
                                val selected = mode == framingMode
                                Surface(
                                    onClick = { framingMode = mode },
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.14f)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.testTag("framing_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.size(48.dp))

                            // Shutter button
                            Surface(
                                onClick = {
                                    if (isCapturing) return@Surface
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isCapturing = true
                                    val tempFile = createTempFile()
                                    val options = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                                    imageCapture.takePicture(
                                        options,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                                isCapturing = false
                                                capturedFile = tempFile
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isCapturing = false
                                                tempFile.delete()
                                                Log.e("CameraCaptureModal", "Capture failed", exception)
                                                onCameraError("Photo capture failed. Please retry.")
                                            }
                                        }
                                    )
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(76.dp)
                                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .padding(6.dp)
                                    .testTag("camera_shutter_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(if (isCapturing) Color.Gray else Color.White)
                                )
                            }

                            IconButton(
                                onClick = {
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                        CameraSelector.LENS_FACING_BACK
                                    } else {
                                        CameraSelector.LENS_FACING_FRONT
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("camera_switch_lens_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = "Switch camera lens",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                // Review screen with Retake & Use Photo
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = file,
                        contentDescription = "Captured photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 72.dp)
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.72f))
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                file.delete()
                                capturedFile = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("camera_retake_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retake")
                        }

                        Button(
                            onClick = { onPhotoAccepted(file) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("camera_use_photo_button")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Use Photo")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FramingGuideOverlay(
    mode: FramingMode,
    guideColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
        val stroke = Stroke(width = 2.dp.toPx(), pathEffect = dash)
        val color = guideColor.copy(alpha = 0.62f)

        when (mode) {
            FramingMode.FULL_BODY -> {
                val frameW = size.width * 0.72f
                val frameH = size.height * 0.66f
                val left = (size.width - frameW) / 2f
                val top = size.height * 0.14f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
                    style = stroke
                )
                // Head oval hint
                drawOval(
                    color = color.copy(alpha = 0.45f),
                    topLeft = Offset(size.width * 0.41f, top + frameH * 0.05f),
                    size = Size(size.width * 0.18f, frameH * 0.15f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Ankle line
                drawLine(
                    color = color.copy(alpha = 0.4f),
                    start = Offset(left + 24.dp.toPx(), top + frameH * 0.90f),
                    end = Offset(left + frameW - 24.dp.toPx(), top + frameH * 0.90f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dash
                )
            }
            FramingMode.UPPER_BODY -> {
                val frameW = size.width * 0.76f
                val frameH = size.height * 0.50f
                val left = (size.width - frameW) / 2f
                val top = size.height * 0.18f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                    style = stroke
                )
                // Shoulder line
                drawLine(
                    color = color.copy(alpha = 0.48f),
                    start = Offset(left + 20.dp.toPx(), top + frameH * 0.40f),
                    end = Offset(left + frameW - 20.dp.toPx(), top + frameH * 0.40f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dash
                )
            }
            FramingMode.GARMENT -> {
                val frameW = size.width * 0.80f
                val frameH = size.width * 0.92f
                val left = (size.width - frameW) / 2f
                val top = (size.height - frameH) / 2f - 28.dp.toPx()
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(frameW, frameH),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = stroke
                )
            }
        }
    }
}
