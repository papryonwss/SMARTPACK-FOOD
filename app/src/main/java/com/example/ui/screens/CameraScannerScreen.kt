package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.NormalizedRoi
import com.example.domain.ColorMathEngine
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.theme.MonoTextStyle
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit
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
    onUseSampleProduct: () -> Unit = {},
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
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var selectedZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(3f) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var showFocusRing by remember { mutableStateOf(false) }

    LaunchedEffect(showFocusRing, focusTapOffset) {
        if (showFocusRing) {
            delay(1100L)
            showFocusRing = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onGalleryUriSelected(uri)
    }

    val highResSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()
    }

    val imageCapture = remember(highResSelector) {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setResolutionSelector(highResSelector)
            .build()
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Camera Scanner HD",
                subtitle = productName.ifBlank { "Pemindaian Indikator Presisi Tinggi" },
                onBack = onBack,
                actions = {
                    if (capturedBitmap == null && hasCameraPermission && activeCamera != null) {
                        IconButton(
                            onClick = {
                                val next = !torchEnabled
                                torchEnabled = next
                                activeCamera?.cameraControl?.enableTorch(next)
                            },
                            modifier = Modifier.testTag("btn_toggle_torch")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = if (torchEnabled) "Matikan Lampu Flash" else "Nyalakan Lampu Flash",
                                tint = if (torchEnabled) Color(0xFFE59800) else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (capturedBitmap == null) {
                // LIVE HIGH-CLARITY CAMERA PREVIEW
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0A100B))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasCameraPermission && cameraError == null) {
                        val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                }
                                cameraProviderFuture.addListener({
                                    try {
                                        val provider = cameraProviderFuture.get()
                                        val preview = Preview.Builder()
                                            .setResolutionSelector(highResSelector)
                                            .build()
                                            .also { it.surfaceProvider = previewView.surfaceProvider }
                                        provider.unbindAll()
                                        val cam = provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageCapture
                                        )
                                        activeCamera = cam
                                        cam.cameraInfo.zoomState.value?.let { z ->
                                            maxZoom = z.maxZoomRatio.coerceAtLeast(1f)
                                        }
                                        // Center auto-focus on launch
                                        val centerPoint = previewView.meteringPointFactory.createPoint(
                                            previewView.width / 2f,
                                            previewView.height / 2f
                                        )
                                        cam.cameraControl.startFocusAndMetering(
                                            FocusMeteringAction.Builder(
                                                centerPoint,
                                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                            ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
                                        )
                                    } catch (_: Exception) {
                                        cameraError = "Kamera tidak tersedia pada perangkat ini. Gunakan tombol Galeri."
                                    }
                                }, ContextCompat.getMainExecutor(ctx))

                                // Tap-to-Focus & Auto-Exposure Metering
                                previewView.setOnTouchListener { v, event ->
                                    if (event.action == MotionEvent.ACTION_UP) {
                                        val cam = activeCamera
                                        if (cam != null) {
                                            focusTapOffset = Offset(event.x, event.y)
                                            showFocusRing = true
                                            val factory = previewView.meteringPointFactory
                                            val point = factory.createPoint(event.x, event.y)
                                            val action = FocusMeteringAction.Builder(
                                                point,
                                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                            ).setAutoCancelDuration(4, TimeUnit.SECONDS).build()
                                            cam.cameraControl.startFocusAndMetering(action)
                                        }
                                        v.performClick()
                                    }
                                    true
                                }
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        DisposableEffect(Unit) {
                            onDispose {
                                try {
                                    activeCamera?.cameraControl?.enableTorch(false)
                                    cameraProviderFuture.get().unbindAll()
                                } catch (_: Exception) { }
                            }
                        }

                        // Bright unobstructed scanning reticle: subtle scrim ONLY outside the square
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val boxSize = min(size.width, size.height) * 0.58f
                            val left = (size.width - boxSize) / 2f
                            val top = (size.height - boxSize) / 2f
                            val right = left + boxSize
                            val bottom = top + boxSize
                            val outerScrim = Color.Black.copy(alpha = 0.24f)

                            // 4 outer bars (keeps indicator center 100% full brightness & crisp!)
                            drawRect(outerScrim, Offset(0f, 0f), Size(size.width, top))
                            drawRect(outerScrim, Offset(0f, bottom), Size(size.width, size.height - bottom))
                            drawRect(outerScrim, Offset(0f, top), Size(left, boxSize))
                            drawRect(outerScrim, Offset(right, top), Size(size.width - right, boxSize))

                            // Thin frame line
                            drawRect(
                                color = Color.White.copy(alpha = 0.55f),
                                topLeft = Offset(left, top),
                                size = Size(boxSize, boxSize),
                                style = Stroke(width = 1.dp.toPx())
                            )

                            // Bold corner brackets (vibrant lime green for high contrast)
                            val cLen = 28.dp.toPx()
                            val strokeW = 4.dp.toPx()
                            val bracketColor = Color(0xFF7FD11D)
                            // Top-left
                            drawLine(bracketColor, Offset(left, top), Offset(left + cLen, top), strokeW, StrokeCap.Round)
                            drawLine(bracketColor, Offset(left, top), Offset(left, top + cLen), strokeW, StrokeCap.Round)
                            // Top-right
                            drawLine(bracketColor, Offset(right - cLen, top), Offset(right, top), strokeW, StrokeCap.Round)
                            drawLine(bracketColor, Offset(right, top), Offset(right, top + cLen), strokeW, StrokeCap.Round)
                            // Bottom-left
                            drawLine(bracketColor, Offset(left, bottom), Offset(left + cLen, bottom), strokeW, StrokeCap.Round)
                            drawLine(bracketColor, Offset(left, bottom - cLen), Offset(left, bottom), strokeW, StrokeCap.Round)
                            // Bottom-right
                            drawLine(bracketColor, Offset(right - cLen, bottom), Offset(right, bottom), strokeW, StrokeCap.Round)
                            drawLine(bracketColor, Offset(right, bottom - cLen), Offset(right, bottom), strokeW, StrokeCap.Round)

                            // Subtle center crosshair
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val cross = 8.dp.toPx()
                            drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - cross, cy), Offset(cx + cross, cy), 1.5.dp.toPx())
                            drawLine(Color.White.copy(alpha = 0.85f), Offset(cx, cy - cross), Offset(cx, cy + cross), 1.5.dp.toPx())
                        }

                        // Animated Tap-to-Focus Ring
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showFocusRing && focusTapOffset != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val pt = focusTapOffset ?: Offset.Zero
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0xFFFFCA28),
                                    radius = 30.dp.toPx(),
                                    center = pt,
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                            }
                        }

                        // Top clarity status chip
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusStrong,
                                    contentDescription = null,
                                    tint = Color(0xFF7FD11D),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "HD 4:3 • Ketuk layar untuk fokus",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White
                                )
                            }
                        }

                        // Bottom Zoom Selector + Framing Pill
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(1f, 1.5f, 2f, 3f).filter { it <= maxZoom + 0.1f }.forEach { zoom ->
                                    val isSel = kotlin.math.abs(selectedZoom - zoom) < 0.05f
                                    Surface(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                selectedZoom = zoom.coerceAtMost(maxZoom)
                                                activeCamera?.cameraControl?.setZoomRatio(selectedZoom)
                                            },
                                        color = if (isSel) Color(0xFF7FD11D) else Color.Black.copy(alpha = 0.60f),
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = if (isSel) 0.8f else 0.25f))
                                    ) {
                                        Text(
                                            text = if (zoom == zoom.toInt().toFloat()) "${zoom.toInt()}×" else "${zoom}×",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSel) Color(0xFF0A1F04) else Color.White,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.68f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Tempatkan indikator tepat di kotak hijau",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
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
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = cameraError ?: "Izinkan akses kamera untuk memindai indikator warna dengan resolusi tinggi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            if (cameraError == null) {
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    modifier = Modifier.height(48.dp).testTag("btn_grant_camera")
                                ) {
                                    Text("Izinkan Kamera")
                                }
                            }
                        }
                    }
                }

                // Quick Zoom + Flash info hint row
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
                        modifier = Modifier.weight(1f).height(52.dp).testTag("btn_ambil_foto")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("AMBIL FOTO")
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("btn_pilih_galeri")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("GALERI")
                    }
                }

                SectionCard(title = "Contoh Produk di Galeri", icon = Icons.Rounded.PhotoLibrary) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onUseSampleProduct)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.sample_keripik_pisang),
                            contentDescription = "Foto contoh Keripik Pisang",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Keripik Pisang (Contoh)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tersimpan di folder Galeri SMARTPACK FOOD. Ketuk untuk langsung menganalisis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onUseSampleProduct,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_use_sample_keripik")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Gunakan Foto Keripik Pisang")
                    }
                }

                SectionCard(title = "Tips Hasil Foto Jernih & Akurat", icon = Icons.Rounded.CheckCircle) {
                    val tips = listOf(
                        "Ketuk layar pada titik indikator untuk mengunci fokus & pencahayaan otomatis.",
                        "Gunakan tombol zoom 1.5× atau 2× untuk indikator kecil agar tidak blur.",
                        "Aktifkan ikon flash (pojok kanan atas) jika ruangan kurang terang.",
                        "Hindari bayangan tangan dan pantulan kilap plastik kemasan.",
                        "Gunakan kartu referensi warna apabila tersedia."
                    )
                    tips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 2.5.dp)
                        )
                    }
                }
            } else {
                // HIGH-CLARITY PREVIEW + INTERACTIVE ROI SELECTOR + LIVE LOUPE
                var roiCenterX by remember(capturedBitmap) { mutableFloatStateOf((roi.left + roi.right) / 2f) }
                var roiCenterY by remember(capturedBitmap) { mutableFloatStateOf((roi.top + roi.bottom) / 2f) }
                var roiSize by remember(capturedBitmap) { mutableFloatStateOf((roi.right - roi.left).coerceIn(0.10f, 0.85f)) }

                val currentRoi = remember(roiCenterX, roiCenterY, roiSize) {
                    val half = roiSize / 2f
                    val cx = roiCenterX.coerceIn(half, 1f - half)
                    val cy = roiCenterY.coerceIn(half, 1f - half)
                    NormalizedRoi(cx - half, cy - half, cx + half, cy + half)
                }

                val liveCrop = remember(capturedBitmap, currentRoi) {
                    ColorMathEngine.cropBitmapToRoi(capturedBitmap, currentRoi)
                }
                val livePreviewColor = remember(capturedBitmap, currentRoi) {
                    ColorMathEngine.analyzeBitmapRoi(capturedBitmap, currentRoi, null)
                }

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
                        text = "Geser kotak hijau tepat di atas area indikator warna. Pratinjau di bawah akan menampilkan hasil potongan & warna aktual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                (capturedBitmap.width.toFloat() / capturedBitmap.height.toFloat().coerceAtLeast(1f))
                                    .coerceIn(0.6f, 1.8f)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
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
                            contentDescription = "Pratinjau foto indikator resolusi tinggi",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.High,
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
                                style = Stroke(width = 3.5.dp.toPx())
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Live Magnified ROI Loupe + Live HEX/RGB Readout
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                bitmap = liveCrop.asImageBitmap(),
                                contentDescription = "Perbesaran area ROI",
                                contentScale = ContentScale.Crop,
                                filterQuality = FilterQuality.High,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(2.dp, Color(0xFF7FD11D), RoundedCornerShape(12.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(livePreviewColor.averageRgb.r, livePreviewColor.averageRgb.g, livePreviewColor.averageRgb.b))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.ZoomIn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Pratinjau Warna Langsung", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    text = livePreviewColor.hex,
                                    style = MonoTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "R:${livePreviewColor.averageRgb.r}  G:${livePreviewColor.averageRgb.g}  B:${livePreviewColor.averageRgb.b}",
                                    style = MonoTextStyle.copy(fontSize = 11.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Ukuran Area ROI: ${(roiSize * 100).toInt()}%  •  Resolusi: ${capturedBitmap.width}×${capturedBitmap.height} px",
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
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_ulangi_foto")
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
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).height(50.dp)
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
