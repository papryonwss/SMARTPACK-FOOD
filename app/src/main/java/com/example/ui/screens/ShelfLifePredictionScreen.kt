package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.AnalysisEntity
import com.example.data.model.PredictionMethod
import com.example.data.model.ShelfLifePredictionResult
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.ScientificLineChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MonoTextStyle

@Composable
fun ShelfLifePredictionScreen(
    activeAnalysis: AnalysisEntity?,
    analyses: List<AnalysisEntity>,
    selectedMethod: PredictionMethod,
    predictionResult: ShelfLifePredictionResult?,
    onSelectAnalysis: (Long) -> Unit,
    onSelectMethod: (PredictionMethod) -> Unit,
    onCalculate: () -> Unit,
    onSaveResult: () -> Unit,
    onOpenChatGpt: () -> Unit,
    onOpenCalibration: () -> Unit,
    onDownloadPdf: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Prediksi Umur Simpan",
                subtitle = activeAnalysis?.productName ?: "Shelf-Life Prediction",
                onBack = onBack,
                actions = {
                    if (activeAnalysis?.isDemo == true) DemoDataBadge(Modifier.padding(end = 12.dp))
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active sample selector
            if (analyses.isNotEmpty()) {
                item {
                    SectionCard(title = "Sampel Pengujian", icon = Icons.Rounded.Science) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            analyses.take(12).forEach { item ->
                                FilterChip(
                                    selected = item.id == activeAnalysis?.id,
                                    onClick = { onSelectAnalysis(item.id) },
                                    label = { Text("${item.productName} (${item.productCode})") }
                                )
                            }
                        }
                        if (activeAnalysis != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Kategori: ${activeAnalysis.productCategory} • Suhu: ${activeAnalysis.storageTempC}°C • RH: ${activeAnalysis.relativeHumidity}% • Durasi: ${activeAnalysis.storageDuration} ${activeAnalysis.durationUnit}" +
                                    (activeAnalysis.deltaE?.let { " • ΔE: ${String.format("%.2f", it)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 7 Prediction Methods
            item {
                SectionCard(title = "Pilih Metode Prediksi", icon = Icons.Rounded.Calculate) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PredictionMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = method == selectedMethod,
                                    onClick = { onSelectMethod(method) },
                                    label = { Text(method.shortName) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = selectedMethod.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = selectedMethod.requirementNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onCalculate,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_hitung_prediksi")
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Hitung Prediksi")
                        }
                    }
                }
            }

            // Prediction Output
            item {
                if (predictionResult == null || !predictionResult.isAvailable) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = AmberGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberGold)
                                Spacer(Modifier.width(8.dp))
                                Text("Data Kalibrasi Belum Tersedia", style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = predictionResult?.message
                                    ?: "Data kalibrasi belum tersedia. Prediksi umur simpan belum dapat ditentukan secara ilmiah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = onOpenCalibration, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buka Mode Kalibrasi")
                            }
                        }
                    }
                } else {
                    SectionCard(title = "Hasil Prediksi Umur Simpan", icon = Icons.Rounded.ShowChart) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShelfStatCard(
                                label = "Total Umur Simpan",
                                value = String.format("%.1f %s", predictionResult.totalShelfLife ?: 0.0, predictionResult.unit.label),
                                modifier = Modifier.weight(1f)
                            )
                            ShelfStatCard(
                                label = "Lama Simpan",
                                value = String.format("%.1f %s", predictionResult.elapsedTime ?: 0.0, predictionResult.unit.label),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Estimasi Sisa Umur Simpan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = String.format(
                                            "%.1f %s",
                                            predictionResult.remainingShelfLife ?: 0.0,
                                            predictionResult.unit.label
                                        ),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                    Text(
                                        text = String.format("%.0f%% tersisa", predictionResult.remainingPercent ?: 0.0),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { ((predictionResult.remainingPercent ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                                )
                            }
                        }

                        if (!predictionResult.equationText.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Persamaan: ${predictionResult.equationText}",
                                style = MonoTextStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (predictionResult.rSquared != null) {
                            Text(
                                text = "Koefisien determinasi R² = ${String.format("%.4f", predictionResult.rSquared)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = predictionResult.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!predictionResult.extrapolationWarning.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "⚠ ${predictionResult.extrapolationWarning}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = AmberGold
                            )
                        }
                    }
                }
            }

            // Quality Degradation Curve
            if (predictionResult != null && predictionResult.isAvailable && predictionResult.curvePoints.isNotEmpty()) {
                item {
                    SectionCard(title = "Grafik Penurunan Mutu Produk", icon = Icons.Rounded.ShowChart) {
                        ScientificLineChart(
                            points = predictionResult.curvePoints.map { it.timeValue to it.qualityPercent },
                            lineColor = MaterialTheme.colorScheme.primary,
                            xLabel = "Waktu (${predictionResult.unit.label})",
                            yLabel = "Mutu (%)",
                            yMinOverride = 0.0,
                            yMaxOverride = 100.0
                        )
                    }
                }
            }

            // Recommendations & Limitations
            if (predictionResult != null) {
                item {
                    SectionCard(title = "Rekomendasi & Keterbatasan") {
                        if (predictionResult.recommendations.isNotEmpty()) {
                            Text("Rekomendasi Penyimpanan", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(4.dp))
                            predictionResult.recommendations.forEach {
                                Text("• $it", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Text("Keterbatasan Prediksi", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        predictionResult.limitations.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenChatGpt,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0E6F52), contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Analisis dengan ChatGPT")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onSaveResult,
                            enabled = activeAnalysis != null && predictionResult?.isAvailable == true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simpan Hasil")
                        }
                        OutlinedButton(
                            onClick = onDownloadPdf,
                            enabled = activeAnalysis != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Laporan PDF")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                DisclaimerBanner(
                    text = "SMARTPACK FOOD tidak pernah menghasilkan angka prediksi secara sembarangan. Seluruh estimasi bergantung pada data kalibrasi aktual."
                )
            }
        }
    }
}

@Composable
private fun ShelfStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}
