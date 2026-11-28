package ai.antigem.A_N.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.YuvImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import ai.antigem.A_N.ui.theme.NeonPurple
import ai.antigem.A_N.ui.theme.TextPrimary
import ai.antigem.A_N.ui.theme.TextSecondary
import ai.antigem.A_N.ui.viewmodel.MainViewModel
import ai.antigem.A_N.vision.HandTracker
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

@Composable
fun CameraScreen(viewModel: MainViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val gesture by viewModel.gesture.collectAsState()
    val granted = remember {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    if (!granted) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Camera mode needs camera permission.", color = TextPrimary)
            Button(onClick = { permission.launch(Manifest.permission.CAMERA) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)) {
                Text("Grant camera", color = TextPrimary)
            }
        }
        return
    }

    val tracker = remember { HandTracker(context) }
    DisposableEffect(Unit) { onDispose { tracker.close() } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Camera mode · Ultron", color = TextPrimary, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { viewModel.stopCameraMode(); onClose() }) { Text("Close", color = TextSecondary) }
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    val executor = Executors.newSingleThreadExecutor()
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                        val analyzer = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                        analyzer.setAnalyzer(executor) { proxy ->
                            val bitmap = proxy.toBitmap()
                            if (bitmap != null) {
                                val g = tracker.detect(bitmap, System.currentTimeMillis())
                                if (g != HandTracker.Gesture.NONE) viewModel.onGesture(g.name)
                            }
                            proxy.close()
                        }
                        provider.unbindAll()
                        provider.bindToLifecycle(ctx as LifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analyzer)
                    }, ContextCompat.getMainExecutor(ctx))
                }
            }
        )
        Text(
            text = "Gesture: $gesture · Open palm = pause · Pinch = select · Thumbs up = confirm · Fist = exit",
            color = TextSecondary,
            modifier = Modifier.padding(12.dp)
        )
    }
}

private fun ImageProxy.toBitmap(): Bitmap? {
    if (format != ImageFormat.YUV_420_888) return null
    return try {
    val y = planes[0]; val u = planes[1]; val v = planes[2]
    val yBuf = y.buffer; val uBuf = u.buffer; val vBuf = v.buffer
    val yBytes = ByteArray(yBuf.remaining()); yBuf.get(yBytes)
    val uBytes = ByteArray(uBuf.remaining()); uBuf.get(uBytes)
    val vBytes = ByteArray(vBuf.remaining()); vBuf.get(vBytes)
    val nv21 = ByteArray(width * height * 3 / 2)
    System.arraycopy(yBytes, 0, nv21, 0, yBytes.size)
    var i = yBytes.size
    for (j in uBytes.indices step 1) {
        if (i < nv21.size) nv21[i++] = vBytes[j]
        if (i < nv21.size) nv21[i++] = uBytes[j]
    }
    val image = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val out = ByteArrayOutputStream()
    image.compressToJpeg(android.graphics.Rect(0, 0, width, height), 80, out)
    BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
} catch (_: Exception) {
        null
    }
}
