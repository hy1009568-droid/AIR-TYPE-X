package com.airtypex

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executor

private val Cyan = Color(0xFF4DEBFF)
private val Deep = Color(0xFF050B16)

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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var typed by remember { mutableStateOf("") }
    val rows = listOf("Q W E R T Y U I O P", "A S D F G H J K L", "⇧ Z X C V B N M ⌫")
    Box(Modifier.fillMaxSize().background(Deep)) {
        if (cameraGranted) {
            AndroidView(
                factory = { ctx ->
                    val view = PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                        try {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
                        } catch (_: Exception) { }
                    }, ContextCompat.getMainExecutor(ctx))
                    view
                },
                modifier = Modifier.fillMaxSize()
            )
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
                Text(if (cameraGranted) "CAMERA READY" else "CAMERA PERMISSION", color = Cyan, fontSize = 10.sp)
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
                                Surface(
                                    onClick = { typed += if (key == "⌫") "" else if (key == "⇧") "" else key },
                                    modifier = Modifier.weight(1f).height(42.dp),
                                    color = Color(0x5537DDF5), shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = .55f))
                                ) { Box(contentAlignment = Alignment.Center) { Text(key, color = Color.White, fontSize = 13.sp) } }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("123", "SPACE", "ENTER").forEach { key ->
                            Surface(onClick = { if (key == "SPACE") typed += " " else if (key == "ENTER") typed += "\n" },
                                modifier = Modifier.weight(if (key == "SPACE") 3f else 1f).height(38.dp),
                                color = Color(0x4437DDF5), shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Cyan.copy(alpha = .45f))) {
                                Box(contentAlignment = Alignment.Center) { Text(key, color = Color.White, fontSize = 10.sp) }
                            }
                        }
                    }
                }
                Text("DEMO KEYS • CAMERA PREVIEW ACTIVE", color = Cyan.copy(alpha = .8f), fontSize = 9.sp, modifier = Modifier.padding(top = 10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("HAND TRACKING: NEXT BUILD", color = Color.LightGray, fontSize = 10.sp)
                Text("v0.1.0", color = Cyan, fontSize = 10.sp)
            }
        }
    }
}
