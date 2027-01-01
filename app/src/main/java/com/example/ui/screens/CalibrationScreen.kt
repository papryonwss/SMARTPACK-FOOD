package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.CalibrationEntity
import com.example.data.model.ProductCategories
import com.example.data.model.RgbColor
import com.example.domain.ColorMathEngine
import com.example.domain.PdfReportGenerator
import com.example.domain.ShelfLifeEngine
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScientificLineChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.theme.MonoTextStyle

@Composable
fun CalibrationScreen(
    calibrations: List<CalibrationEntity>,
    onAddCalibration: (CalibrationEntity) -> Unit,
    onImportCsv: (List<CalibrationEntity>) -> Unit,
    onDeleteCalibration: (Long) -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(ProductCategories.ALL.first()) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(calibrations, selectedCategory) {
        calibrations.filter { it.productCategory.equals(selectedCategory, ignoreCase = true) }
            .sortedBy { it.storageDuration }
    }
    val regression = remember(filtered) { ShelfLifeEngine.fitLinearRegression(filtered) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val parsed = PdfReportGenerator.parseCalibrationCsv(content)
                onImportCsv(parsed)
            } catch (_: Exception) {
                onMessage("Gagal membaca file CSV.")
            }
        }
    }

    if (showAddDialog) {
        AddCalibrationDialog(
            defaultCategory = selectedCategory,
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddCalibration(it)
                showAddDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Mode Kalibrasi",
                subtitle = "Regresi & Data Laboratorium",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah Data Kalibrasi")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProductCategories.ALL.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tambah Data")
                    }
                    OutlinedButton(
                        onClick = { csvImportLauncher.launch(arrayOf("text/*", "application/csv")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import")
                    }
                    OutlinedButton(
                        onClick = {
                            val f = PdfReportGenerator.exportCalibrationsCsv(context, filtered.ifEmpty { calibrations })
                            if (f != null) PdfReportGenerator.shareCsv(context, f)
                            else onMessage("Gagal mengekspor CSV.")
                        },
                        enabled = calibrations.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export")
                    }
                }
            }

            // Regression Result & Chart
            if (regression != null) {
                item {
                    SectionCard(title = "Model Regresi Linier (${selectedCategory})", icon = Icons.Rounded.ShowChart) {
                        Text(
                            text = regression.equationText,
                            style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = String.format("R² = %.4f  •  n = %d titik data", regression.rSquared, regression.sampleCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        ScientificLineChart(
                            points = regression.dataPoints,
                            lineColor = MaterialTheme.colorScheme.primary,
                            xLabel = "Lama Simpan (${filtered.firstOrNull()?.durationUnit ?: "Hari"})",
                            yLabel = "Delta E*ab"
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Peringatan: hindari ekstrapolasi di luar rentang ${regression.minTime}–${regression.maxTime} ${filtered.firstOrNull()?.durationUnit ?: "Hari"} tanpa verifikasi ulang.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Tune,
                        title = "Belum Ada Data Kalibrasi $selectedCategory",
                        description = "Tambahkan minimal 2 titik data uji laboratorium (durasi, RGB/CIELAB, ΔE) untuk membentuk kurva regresi ilmiah."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { row ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(row.rgbR, row.rgbG, row.rgbB))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${row.sampleCode} • ${row.storageDuration} ${row.durationUnit} (${row.storageTempC}°C)",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    if (row.isDemo) {
                                        Spacer(Modifier.width(6.dp))
                                        DemoDataBadge()
                                    }
                                }
                                Text(
                                    String.format("ΔE %.2f • pH %s • %s", row.deltaE, row.phValue?.toString() ?: "-", row.labQualityStatus),
                                    style = MonoTextStyle.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteCalibration(row.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCalibrationDialog(
    defaultCategory: String,
    onDismiss: () -> Unit,
    onSave: (CalibrationEntity) -> Unit
) {
    var indicator by remember { mutableStateOf("Anthocyanin Indicator") }
    var sampleCode by remember { mutableStateOf("CAL-01") }
    var duration by remember { mutableStateOf("0") }
    var tempC by remember { mutableStateOf("4") }
    var deltaE by remember { mutableStateOf("0") }
    var ph by remember { mutableStateOf("") }
    var microbe by remember { mutableStateOf("") }
    var hex by remember { mutableStateOf("#39A80F") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Data Kalibrasi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = sampleCode, onValueChange = { sampleCode = it }, label = { Text("Kode Sampel") }, singleLine = true)
                OutlinedTextField(value = indicator, onValueChange = { indicator = it }, label = { Text("Nama Indikator") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = duration, onValueChange = { duration = it }, label = { Text("Durasi") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tempC, onValueChange = { tempC = it }, label = { Text("Suhu °C") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deltaE, onValueChange = { deltaE = it }, label = { Text("Delta E") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hex, onValueChange = { hex = it }, label = { Text("HEX") },
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ph, onValueChange = { ph = it }, label = { Text("pH (opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = microbe, onValueChange = { microbe = it }, label = { Text("Mikroba") },
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val rgb = ColorMathEngine.parseHexToRgb(hex) ?: RgbColor(57, 168, 15)
                val lab = ColorMathEngine.rgbToLab(rgb)
                onSave(
                    CalibrationEntity(
                        indicatorName = indicator.ifBlank { "Custom Indicator" },
                        productCategory = defaultCategory,
                        sampleCode = sampleCode.ifBlank { "CAL" },
                        storageDuration = duration.toDoubleOrNull() ?: 0.0,
                        durationUnit = "Hari",
                        storageTempC = tempC.toDoubleOrNull() ?: 4.0,
                        rgbR = rgb.r,
                        rgbG = rgb.g,
                        rgbB = rgb.b,
                        labL = lab.l,
                        labA = lab.a,
                        labB = lab.b,
                        deltaE = deltaE.toDoubleOrNull() ?: 0.0,
                        phValue = ph.toDoubleOrNull(),
                        totalMicrobe = microbe.trim(),
                        labQualityStatus = "Terkalibrasi",
                        isDemo = false
                    )
                )
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
