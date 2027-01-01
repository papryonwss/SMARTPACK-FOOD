package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.NormalizedRoi
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import kotlin.math.max
import kotlin.math.min

@Composable
fun CameraScannerScreen(
    productName: String,
    capturedBitmap: Bitmap?,
    roi: NormalizedRoi,
    isProcessing: Boolean,
    onBitmapCaptured: (Bitmap) -> Unit,
    onGalleryUriSelected: (android.net.Uri) -> Unit,
    onRetake: () -> Unit,
    onRoiChanged: (NormalizedRoi) -> Unit,
    onAnalyze: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onGalleryUriSelected(uri)
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Camera Scanner",
                subtitle = productName.ifBlank { "Pemindaian Indikator Kemasan" },
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (capturedBitmap == null) {
                // LIVE CAMERA PREVIEW MODE
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF101812)),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission && cameraError == null) {
                        val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                                cameraProviderFuture.addListener({
                                    try {
                                        val provider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageCapture
                                        )
                                    } catch (e: Exception) {
                                        cameraError = "Kamera tidak tersedia pada perangkat ini. Gunakan tombol Pilih dari Galeri."
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        DisposableEffect(Unit) {
                            onDispose {
                                try {
                                    cameraProviderFuture.get().unbindAll()
                                } catch (_: Exception) { }
                            }
                        }
                        // Scanning reticle guide overlay
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxSize = min(size.width, size.height) * 0.56f
                            val left = (size.width - boxSize) / 2f
                            val top = (size.height - boxSize) / 2f
                            drawRect(Color.Black.copy(alpha = 0.28f), size = size)
                            drawRect(
                                color = Color(0xFF7FD11D),
                                topLeft = Offset(left, top),
                                size = Size(boxSize, boxSize),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp),
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Posisikan indikator di dalam kotak hijau",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = Color(0xFF7FD11D),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = cameraError ?: "Izinkan akses kamera untuk memindai indikator warna secara langsung.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Spacer(Modifier.height(14.dp))
                            if (cameraError == null) {
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier.testTag("btn_grant_camera")
                                ) {
                                    Text("Izinkan Kamera")
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                imageCapture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = image.toUprightBitmap()
                                            image.close()
                                            if (bmp != null) onBitmapCaptured(bmp)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            cameraError = "Pengambilan foto gagal. Silakan coba lagi atau pilih dari galeri."
                                        }
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_ambil_foto")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("AMBIL FOTO")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_pilih_galeri")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("GALERI")
                    }
                }

                SectionCard(title = "Panduan Pengambilan Foto", icon = Icons.Rounded.CheckCircle) {
                    val tips = listOf(
                        "Pastikan pencahayaan cukup dan merata.",
                        "Hindari bayangan tangan atau ponsel.",
                        "Hindari pantulan cahaya (glare) pada permukaan kemasan.",
                        "Pastikan indikator warna terlihat fokus dan jelas.",
                        "Gunakan kartu referensi warna apabila tersedia."
                    )
                    tips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            } else {
                // PREVIEW + MANUAL ROI SELECTOR MODE
                var roiCenterX by remember(capturedBitmap) { mutableFloatStateOf((roi.left + roi.right) / 2f) }
                var roiCenterY by remember(capturedBitmap) { mutableFloatStateOf((roi.top + roi.bottom) / 2f) }
                var roiSize by remember(capturedBitmap) { mutableFloatStateOf((roi.right - roi.left).coerceIn(0.10f, 0.85f)) }

                fun emitRoi() {
                    val half = roiSize / 2f
                    val cx = roiCenterX.coerceIn(half, 1f - half)
                    val cy = roiCenterY.coerceIn(half, 1f - half)
                    onRoiChanged(NormalizedRoi(cx - half, cy - half, cx + half, cy + half))
                }

                SectionCard(
                    title = "Pilih Area Indikator (ROI)",
                    icon = Icons.Rounded.CropFree
                ) {
                    Text(
                        text = "Geser kotak hijau tepat di atas area indikator warna agar latar belakang kemasan tidak ikut terbaca.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(capturedBitmap.width.toFloat() / capturedBitmap.height.toFloat().coerceAtLeast(1f))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .pointerInput(roiSize) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val dx = dragAmount.x / size.width.toFloat().coerceAtLeast(1f)
                                    val dy = dragAmount.y / size.height.toFloat().coerceAtLeast(1f)
                                    val half = roiSize / 2f
                                    roiCenterX = (roiCenterX + dx).coerceIn(half, 1f - half)
                                    roiCenterY = (roiCenterY + dy).coerceIn(half, 1f - half)
                                    emitRoi()
                                }
                            }
                    ) {
                        Image(
                            bitmap = capturedBitmap.asImageBitmap(),
                            contentDescription = "Pratinjau foto indikator",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val half = roiSize / 2f
                            val l = max(0f, (roiCenterX - half) * size.width)
                            val t = max(0f, (roiCenterY - half) * size.height)
                            val w = min(size.width - l, roiSize * size.width)
                            val h = min(size.height - t, roiSize * size.height)
                            drawRect(
                                color = Color(0xFF7FD11D).copy(alpha = 0.14f),
                                topLeft = Offset(l, t),
                                size = Size(w, h)
                            )
                            drawRect(
                                color = Color(0xFF7FD11D),
                                topLeft = Offset(l, t),
                                size = Size(w, h),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Ukuran Area ROI: ${(roiSize * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = roiSize,
                        onValueChange = {
                            roiSize = it
                            emitRoi()
                        },
                        valueRange = 0.10f..0.85f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRetake,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("btn_ulangi_foto")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("ULANGI FOTO")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("GALERI")
                    }
                }

                Button(
                    onClick = onAnalyze,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("btn_analisis_indikator")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Menganalisis Warna...")
                    } else {
                        Icon(Icons.Rounded.ColorLens, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ANALISIS INDIKATOR")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Tip: Pembacaan warna dihitung langsung dari piksel aktual di dalam kotak ROI (tanpa angka acak).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

private fun ImageProxy.toUprightBitmap(): Bitmap? {
    return try {
        val raw = toBitmap()
        val rotation = imageInfo.rotationDegrees.toFloat()
        if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        } else raw
    } catch (_: Exception) {
        null
    }
}
