package com.airtypex

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.core.ImageProcessingOptions
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.io.File
import java.net.URL
import java.util.concurrent.Executors
import kotlin.math.hypot

private val Cyan = Color(0xFF4DEBFF)
private val Deep = Color(0xFF050B16)
private val Trigger = Color(0xFFFFB547)
private val ModelUrl = "https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task"

class MainActivity : ComponentActivity() {
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) recreate()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.CAMERA)
        }
        setContent { AirTypeScreen() }
    }
}

@Composable
private fun AirTypeScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var typed by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var triggered by remember { mutableStateOf("") }
    var trackingStatus by remember { mutableStateOf("LOADING HAND TRACKER…") }
    var fingerPoints by remember { mutableStateOf(emptyList<Pair<Float, Float>>()) }
    val rows = listOf("Q W E R T Y U I O P", "A S D F G H J K L", "⇧ Z X C V B N M ⌫")

    fun typeKey(key: String) {
        when (key) {
            "⌫" -> if (typed.isNotEmpty()) typed = typed.dropLast(1)
            "SPACE" -> typed += " "
            "ENTER" -> typed += "\n"
            "⇧", "123" -> Unit
            else -> typed += key
        }
    }

    Box(Modifier.fillMaxSize().background(Deep)) {
        if (cameraGranted) {
            AndroidView(
                factory = { ctx ->
                    val view = PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                            .build()
                        val analyzer = AirHandAnalyzer(ctx) { key, didTrigger, status, points ->
                            Handler(Looper.getMainLooper()).post {
                                target = key
                                trackingStatus = status
                                fingerPoints = points
                                if (didTrigger && key.isNotBlank()) {
                                    triggered = key
                                    typeKey(key)
                                }
                            }
                        }
                        analysis.setAnalyzer(Executors.newSingleThreadExecutor(), analyzer)
                        try {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                        } catch (_: Exception) { trackingStatus = "CAMERA START FAILED" }
                    }, ContextCompat.getMainExecutor(ctx))
                    view
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val dotColors = listOf(
                Color(0xFFFF5C7A), Color(0xFF4DEBFF), Color(0xFF8BFF75),
                Color(0xFFFFC857), Color(0xFFB58CFF)
            )
            fingerPoints.forEachIndexed { index, point ->
                drawCircle(color = dotColors[index % dotColors.size], radius = 13.dp.toPx(),
                    center = Offset(point.first * size.width, point.second * size.height))
                drawCircle(color = Color.White, radius = 4.dp.toPx(),
                    center = Offset(point.first * size.width, point.second * size.height))
            }
        }
        Column(
            Modifier.fillMaxSize().background(Color(0x99040A16)).padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("AIR TYPE X", color = Color.White, fontSize = 22.sp)
                    Text("MID-AIR KEYBOARD", color = Cyan, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Text(if (cameraGranted) trackingStatus else "CAMERA PERMISSION", color = Cyan, fontSize = 9.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("LIVE TEXT PREVIEW", color = Cyan, fontSize = 10.sp, letterSpacing = 2.sp)
                Text(typed.ifBlank { "Start typing in the air..." }, color = Color.White, fontSize = 22.sp, modifier = Modifier.padding(12.dp))
                Column(
                    Modifier.fillMaxWidth().border(1.dp, Cyan.copy(alpha = .65f), RoundedCornerShape(18.dp))
                        .background(Color(0xAA07182A), RoundedCornerShape(18.dp)).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    rows.forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            row.split(" ").forEach { key ->
                                AirKey(key, target, triggered) { typeKey(key) }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("123", "SPACE", "ENTER").forEach { key ->
                            Surface(
                                onClick = { typeKey(key) },
                                modifier = Modifier.weight(if (key == "SPACE") 3f else 1f).height(38.dp),
                                color = keyColor(key, target, triggered),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, keyBorder(key, target, triggered))
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(key, color = Color.White, fontSize = 10.sp) }
                            }
                        }
                    }
                }
                Text("5 FINGERTIPS TRACKED • INDEX PINCH TO TYPE", color = Cyan.copy(alpha = .9f), fontSize = 9.sp, modifier = Modifier.padding(top = 10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TARGET: ${target.ifBlank { "NONE" }}", color = if (target.isNotBlank()) Cyan else Color.LightGray, fontSize = 10.sp)
                Text("v0.2.0 • HAND TRACKING", color = Cyan, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.AirKey(key: String, target: String, triggered: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(42.dp),
        color = keyColor(key, target, triggered),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, keyBorder(key, target, triggered))
    ) {
        Box(contentAlignment = Alignment.Center) { Text(key, color = Color.White, fontSize = 13.sp) }
    }
}

private fun keyColor(key: String, target: String, triggered: String): Color = when (key) {
    triggered -> Color(0xCCFF9F32)
    target -> Color(0xCC00DDF5)
    else -> Color(0x5537DDF5)
}
private fun keyBorder(key: String, target: String, triggered: String): Color = when (key) {
    triggered -> Trigger
    target -> Color.White
    else -> Cyan.copy(alpha = .55f)
}

/** CameraX frame analyzer + MediaPipe Hand Landmarker. Model is downloaded once on first launch. */
private class AirHandAnalyzer(
    private val context: android.content.Context,
    private val onUpdate: (String, Boolean, String, List<Pair<Float, Float>>) -> Unit
) : ImageAnalysis.Analyzer {
    private var landmarker: HandLandmarker? = null
    private var lastPinch = false
    private var lastTriggeredAt = 0L
    private var lastTarget = ""
    private var lastStatusAt = 0L

    override fun analyze(image: ImageProxy) {
        try {
            val tracker = landmarker ?: createTracker() ?: run {
                publish("", false, "DOWNLOADING HAND MODEL…")
                return
            }
            val bitmap = image.toRgbaBitmap()
            val mpImage = BitmapImageBuilder(bitmap).build()
            val options = ImageProcessingOptions.builder().setRotationDegrees(image.imageInfo.rotationDegrees).build()
            val result = tracker.detectForVideo(mpImage, options, System.currentTimeMillis())
            mpImage.close()
            val hand = result.landmarks().firstOrNull()
            if (hand == null || hand.size <= 8) {
                lastPinch = false
                publish("", false, "SHOW ONE HAND TO CAMERA")
                return
            }
            val tip = hand[8]
            val thumb = hand[4]
            // Thumb, index, middle, ring and pinky fingertips.
            val fingertips = listOf(4, 8, 12, 16, 20).map { index ->
                (1f - hand[index].x()) to hand[index].y()
            }
            // PreviewView mirrors the front camera, so mirror X for matching the visible preview.
            val x = 1f - tip.x()
            val y = tip.y()
            val key = findKey(x, y)
            val pinchDistance = hypot((tip.x() - thumb.x()).toDouble(), (tip.y() - thumb.y()).toDouble())
            val pinching = pinchDistance < 0.055
            val now = System.currentTimeMillis()
            val fire = pinching && !lastPinch && key.isNotBlank() && now - lastTriggeredAt > 420
            lastPinch = pinching
            if (fire) lastTriggeredAt = now
            publish(key, fire, "5 FINGERS TRACKING", fingertips)
        } catch (_: Exception) {
            publish("", false, "TRACKING STARTING…")
        } finally {
            image.close()
        }
    }

    private fun createTracker(): HandLandmarker? {
        return try {
            val model = File(context.filesDir, "hand_landmarker.task")
            if (!model.exists() || model.length() < 1_000_000L) {
                publish("", false, "DOWNLOADING HAND MODEL…")
                URL(ModelUrl).openStream().use { input -> model.outputStream().use { output -> input.copyTo(output) } }
            }
            val base = BaseOptions.builder().setModelAssetPath(model.absolutePath).build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.VIDEO)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.55f)
                .setMinHandPresenceConfidence(0.55f)
                .setMinTrackingConfidence(0.55f)
                .build()
            HandLandmarker.createFromOptions(context, options).also { landmarker = it }
        } catch (_: Exception) {
            publish("", false, "MODEL DOWNLOAD FAILED • CHECK INTERNET")
            null
        }
    }

    private fun publish(key: String, fire: Boolean, status: String, points: List<Pair<Float, Float>> = emptyList()) {
        val now = System.currentTimeMillis()
        if (key != lastTarget || fire || now - lastStatusAt > 700) {
            lastTarget = key
            lastStatusAt = now
            onUpdate(key, fire, status, points)
        }
    }

    private fun findKey(x: Float, y: Float): String {
        val rows = listOf(
            listOf("Q","W","E","R","T","Y","U","I","O","P"),
            listOf("A","S","D","F","G","H","J","K","L"),
            listOf("⇧","Z","X","C","V","B","N","M","⌫")
        )
        val ranges = listOf(0.61f to 0.70f, 0.70f to 0.78f, 0.78f to 0.86f)
        for (i in rows.indices) {
            val (top, bottom) = ranges[i]
            if (y in top..bottom) {
                val inset = if (i == 1) 0.045f else 0f
                val usable = 1f - inset * 2
                val index = ((x - inset) / usable * rows[i].size).toInt()
                return if (x >= inset && x <= 1f - inset) rows[i].getOrNull(index) ?: "" else ""
            }
        }
        if (y in 0.86f..0.96f) {
            return when {
                x < 0.22f -> "123"
                x < 0.78f -> "SPACE"
                else -> "ENTER"
            }
        }
        return ""
    }
}


private fun ImageProxy.toRgbaBitmap(): Bitmap {
    val plane = planes[0]
    val buffer = plane.buffer
    buffer.rewind()
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val pixels = IntArray(width * height)
    var output = 0
    for (y in 0 until height) {
        val rowStart = y * plane.rowStride
        for (x in 0 until width) {
            val index = rowStart + x * plane.pixelStride
            val r = bytes[index].toInt() and 0xFF
            val g = bytes[index + 1].toInt() and 0xFF
            val b = bytes[index + 2].toInt() and 0xFF
            val a = bytes[index + 3].toInt() and 0xFF
            pixels[output++] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}
