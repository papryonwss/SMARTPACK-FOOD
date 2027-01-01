package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.AnalysisEntity
import com.example.data.model.FreshnessCategory
import com.example.data.preferences.AppSettings
import com.example.domain.ColorMathEngine
import com.example.ui.components.ColorSwatchBox
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FreshnessGauge
import com.example.ui.components.ScientificLineChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.components.StatusPill

@Composable
fun FreshnessMonitoringScreen(
    activeAnalysis: AnalysisEntity?,
    analyses: List<AnalysisEntity>,
    settings: AppSettings,
    onSelectAnalysis: (Long) -> Unit,
    onOpenScan: () -> Unit,
    onBack: () -> Unit
) {
    val productCodes = remember(analyses) { analyses.map { it.productCode }.distinct() }
    val selectedSeries = remember(analyses, activeAnalysis) {
        if (activeAnalysis == null) emptyList()
        else analyses
            .filter { it.productCode == activeAnalysis.productCode }
            .sortedBy { it.storageDuration }
    }
    val photoBmp = remember(activeAnalysis?.imagePath) {
        ColorMathEngine.loadBitmapFromPath(activeAnalysis?.imagePath, 600)
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Pemantauan Kesegaran",
                subtitle = "Freshness Monitoring",
                onBack = onBack,
                actions = {
                    if (activeAnalysis?.isDemo == true) DemoDataBadge(Modifier.padding(end = 12.dp))
                }
            )
        }
    ) { innerPadding ->
        if (activeAnalysis == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Rounded.Eco,
                    title = "Belum Ada Data Pemantauan",
                    description = "Pindai indikator kemasan produk atau aktifkan Mode Demo untuk melihat gauge dan grafik kesegaran.",
                    actionLabel = "Scan Indikator",
                    onAction = onOpenScan
                )
            }
            return@Scaffold
        }

        val cat = FreshnessCategory.fromKey(activeAnalysis.freshnessStatus)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Product Code Selector (longitudinal tracking)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    productCodes.forEach { code ->
                        val firstForCode = analyses.first { it.productCode == code }
                        FilterChip(
                            selected = activeAnalysis.productCode == code,
                            onClick = { onSelectAnalysis(firstForCode.id) },
                            label = { Text("${firstForCode.productName} ($code)") }
                        )
                    }
                }
            }

            // Gauge Hero Card
            item {
                SectionCard(
                    title = activeAnalysis.productName,
                    icon = Icons.Rounded.Eco,
                    trailing = { StatusPill(cat) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FreshnessGauge(
                            score = activeAnalysis.freshnessIndex,
                            category = cat,
                            size = 210.dp
                        )
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = cat.color
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = cat.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Batas Kalibrasi: Hijau ≥${settings.freshThreshold.toInt()} • Kuning ≥${settings.decreasingThreshold.toInt()} • Oranye ≥${settings.nearLimitThreshold.toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Photo + Metadata + Current Color
            item {
                SectionCard(title = "Detail Pengamatan Terkini", icon = Icons.Rounded.QrCodeScanner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (photoBmp != null) {
                            Image(
                                bitmap = photoBmp.asImageBitmap(),
                                contentDescription = "Foto indikator",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            )
                        }
                        ColorSwatchBox(
                            hex = activeAnalysis.measuredHex,
                            label = "Warna Terkini",
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text("Tanggal: ${activeAnalysis.testingDate}", style = MaterialTheme.typography.bodySmall)
                            Text("Durasi: ${activeAnalysis.storageDuration} ${activeAnalysis.durationUnit}", style = MaterialTheme.typography.bodySmall)
                            Text("Suhu: ${activeAnalysis.storageTempC}°C", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Sisa Umur: " + (activeAnalysis.remainingShelfLife?.let {
                                    String.format("%.1f %s", it, activeAnalysis.durationUnit)
                                } ?: "Belum diketahui"),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            // Freshness Trend Graph
            item {
                SectionCard(title = "Grafik Perkembangan Kesegaran", icon = Icons.Rounded.ShowChart) {
                    val chartPoints = selectedSeries.mapNotNull { row ->
                        row.freshnessIndex?.let { row.storageDuration to it }
                    }
                    ScientificLineChart(
                        points = chartPoints,
                        lineColor = cat.color,
                        xLabel = "Waktu (${activeAnalysis.durationUnit})",
                        yLabel = "Indeks (0–100)",
                        yMinOverride = 0.0,
                        yMaxOverride = 100.0
                    )
                }
            }

            // Legend of all 5 categories
            item {
                SectionCard(title = "Kategori Status Kesegaran", icon = Icons.Rounded.History) {
                    FreshnessCategory.entries.forEach { status ->
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(status.color)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "${status.label}: ",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = status.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                DisclaimerBanner(
                    text = "Jangan menyatakan produk aman dikonsumsi hanya berdasarkan perubahan warna indikator. Gunakan pengujian laboratorium dan sensoris sesuai standar keamanan pangan."
                )
            }
        }
    }
}
