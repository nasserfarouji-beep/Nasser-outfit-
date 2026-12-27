package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.CameraViewPreset
import com.example.data.model.EquippedGarment
import com.example.data.model.MannequinConfig
import org.json.JSONArray
import org.json.JSONObject

class Mannequin3DController {
    internal var webView: WebView? = null
    internal var onSnapshotReceived: ((Bitmap) -> Unit)? = null

    fun setView(preset: CameraViewPreset) {
        val js = "window.Nasser3D && window.Nasser3D.setView(${preset.yawDeg}, ${preset.pitchDeg}, ${preset.zoom});"
        webView?.post { webView?.evaluateJavascript(js, null) }
    }

    fun nudge(dYawDeg: Float, dPitchDeg: Float) {
        val js = "window.Nasser3D && window.Nasser3D.nudge($dYawDeg, $dPitchDeg);"
        webView?.post { webView?.evaluateJavascript(js, null) }
    }

    fun setAutoRotate(enabled: Boolean) {
        val js = "window.Nasser3D && window.Nasser3D.setAutoRotate($enabled);"
        webView?.post { webView?.evaluateJavascript(js, null) }
    }

    fun captureSnapshot() {
        val js = "window.Nasser3D && window.Nasser3D.capture();"
        webView?.post { webView?.evaluateJavascript(js, null) }
    }

    internal fun pushState(json: String) {
        val escaped = JSONObject.quote(json)
        val js = "window.Nasser3D && window.Nasser3D.updateState($escaped);"
        webView?.post { webView?.evaluateJavascript(js, null) }
    }
}

private fun colorToHex(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)

private fun build3DStateJson(
    config: MannequinConfig,
    garments: List<EquippedGarment>,
    themePrimaryHex: String,
    themeBgHex: String
): String {
    val obj = JSONObject()
    obj.put("profile", config.profile.id)
    obj.put("skinHex", config.skinTone.hex)
    obj.put("hairStyle", config.resolvedHairStyle.id)
    obj.put("hairHex", config.hairColor.hex)
    obj.put("buildScale", config.bodyBuild.widthScale.toDouble())
    obj.put("heightScale", config.heightScale.toDouble())
    obj.put("heightCm", config.effectiveHeightCm)
    obj.put("pose", config.pose.id)
    obj.put("breathing", config.breathingEnabled)
    obj.put("background", config.background.id)
    obj.put("customBgHex", config.customBgHex)
    obj.put("themePrimary", themePrimaryHex)
    obj.put("themeBg", themeBgHex)
    obj.put("photoBgDataUrl", config.photoBgDataUrl)
    obj.put("customGlbLabel", config.customGlbLabel)

    val arr = JSONArray()
    garments.sortedBy { it.zone.layerOrder }.forEach { g ->
        arr.put(
            JSONObject().apply {
                put("catalogId", g.catalogId)
                put("zone", g.zone.id)
                put("meshType", g.meshType)
                put("colorHex", g.colorHex)
                put("pattern", g.pattern.id)
                put("material", g.material.id)
            }
        )
    }
    obj.put("garments", arr)
    return obj.toString()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Mannequin3DWebView(
    config: MannequinConfig,
    garments: List<EquippedGarment>,
    controller: Mannequin3DController,
    autoRotate: Boolean,
    onSnapshot: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primaryHex = colorToHex(MaterialTheme.colorScheme.primary.toArgb())
    val bgHex = colorToHex(MaterialTheme.colorScheme.background.toArgb())

    val htmlContent = remember {
        runCatching {
            context.assets.open("dressing3d/index.html").bufferedReader().use { it.readText() }
        }.getOrDefault("<html><body style='background:#0E0E11'></body></html>")
    }

    val stateJson = remember(config, garments, primaryHex, bgHex) {
        build3DStateJson(config, garments, primaryHex, bgHex)
    }

    controller.onSnapshotReceived = onSnapshot

    LaunchedEffect(stateJson) {
        controller.pushState(stateJson)
    }
    LaunchedEffect(autoRotate) {
        controller.setAutoRotate(autoRotate)
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.webView?.destroy()
            controller.webView = null
        }
    }

    Box(modifier = modifier.background(MaterialTheme.colorScheme.background)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onSnapshot(dataUrl: String) {
                                val base64 = dataUrl.substringAfter("base64,", "")
                                if (base64.isBlank()) return
                                runCatching {
                                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    if (bmp != null) {
                                        post { controller.onSnapshotReceived?.invoke(bmp) }
                                    }
                                }
                            }
                        },
                        "AndroidBridge"
                    )
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            controller.pushState(stateJson)
                            controller.setAutoRotate(autoRotate)
                        }
                    }
                    loadDataWithBaseURL(
                        "https://nasser-outfit.local/",
                        htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    controller.webView = this
                }
            }
        )
    }
}
