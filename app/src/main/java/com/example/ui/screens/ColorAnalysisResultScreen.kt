package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.AnalysisEntity
import com.example.data.model.ColorAnalysisResult
import com.example.data.model.FreshnessCategory
import com.example.domain.ColorMathEngine
import com.example.ui.components.ColorSwatchBox
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RgbHistogramChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoTextStyle

@Composable
fun ColorAnalysisResultScreen(
    analysis: AnalysisEntity?,
    liveResult: ColorAnalysisResult?,
    onOpenPrediction: () -> Unit,
    onOpenChatGpt: () -> Unit,
    onOpenImportChatGpt: () -> Unit,
    onDownloadPdf: () -> Unit,
    onBack: () -> Unit
) {
    val photoBmp = remember(analysis?.imagePath) {
        ColorMathEngine.loadBitmapFromPath(analysis?.imagePath, 700)
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Hasil Analisis Warna",
                subtitle = analysis?.productName ?: "Pengolahan Citra Digital",
                onBack = onBack,
                actions = {
                    if (analysis?.isDemo == true) DemoDataBadge(Modifier.padding(end = 12.dp))
                }
            )
        }
    ) { innerPadding ->
        if (analysis == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Rounded.ColorLens,
                    title = "Belum Ada Hasil Analisis",
                    description = "Lakukan pemindaian indikator kemasan untuk melihat pembacaan RGB, HEX, HSV, CIELAB, dan Delta E."
                )
            }
            return@Scaffold
        }

        val freshnessCat = FreshnessCategory.fromKey(analysis.freshnessStatus)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Color Preview + Photo
            item {
                SectionCard(
                    title = "Perbandingan Warna Indikator",
                    icon = Icons.Rounded.Compare,
                    trailing = { StatusPill(freshnessCat) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (photoBmp != null) {
                            Image(
                                bitmap = photoBmp.asImageBitmap(),
                                contentDescription = "Foto indikator kemasan",
                                contentScale = ContentScale.Crop,
                                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            )
                        }
                        ColorSwatchBox(
                            hex = analysis.initialColorHex,
                            label = "Awal",
                            modifier = Modifier.weight(1f)
                        )
                        ColorSwatchBox(
                            hex = analysis.measuredHex,
                            label = "Terkini",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Delta E*ab (CIE76)", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = analysis.deltaE?.let { ColorMathEngine.describeDeltaE(it) }
                                        ?: "Warna referensi belum tersedia",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = analysis.deltaE?.let { String.format("%.2f", it) } ?: "N/A",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }

            // Palette (when liveResult available)
            if (liveResult != null && liveResult.palette.isNotEmpty()) {
                item {
                    SectionCard(title = "Palet Warna Dominan (ROI)", icon = Icons.Rounded.Palette) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            liveResult.palette.forEach { sw ->
                                ColorSwatchBox(
                                    hex = sw.hex,
                                    label = String.format("%.0f%%", sw.percentage),
                                    sublabel = sw.hex,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Histogram
            if (liveResult != null) {
                item {
                    SectionCard(title = "Histogram Distribusi RGB", icon = Icons.Rounded.ShowChart) {
                        RgbHistogramChart(histogram = liveResult.histogram)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Dihitung dari ${liveResult.sampledPixelCount} piksel aktual dalam area ROI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Tables: RGB, HSV, CIELAB, Delta E
            item {
                SectionCard(title = "Parameter Warna (Pengukuran Aktual)", icon = Icons.Rounded.ColorLens) {
                    ColorParamRow("HEX Color", analysis.measuredHex)
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    ColorParamRow("RGB (R, G, B)", "${analysis.rgbR}  |  ${analysis.rgbG}  |  ${analysis.rgbB}")
                    ColorParamRow("Dominan HEX", analysis.dominantHex)
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    ColorParamRow(
                        "HSV (H, S, V)",
                        String.format("%.1f°  |  %.1f%%  |  %.1f%%", analysis.hsvH, analysis.hsvS, analysis.hsvV)
                    )
                    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    ColorParamRow(
                        "CIELAB (L*, a*, b*)",
                        String.format("%.2f  |  %.2f  |  %.2f", analysis.labL, analysis.labA, analysis.labB)
                    )
                    if (analysis.deltaE != null) {
                        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ColorParamRow(
                            "ΔL*, Δa*, Δb*",
                            String.format("%.2f  |  %.2f  |  %.2f", analysis.deltaL ?: 0.0, analysis.deltaA ?: 0.0, analysis.deltaB ?: 0.0)
                        )
                        ColorParamRow("ΔE*ab (CIE76)", String.format("%.2f", analysis.deltaE))
                    }
                }
            }

            // Lighting Disclaimer
            item {
                DisclaimerBanner(
                    text = "Hasil pengukuran warna dapat dipengaruhi pencahayaan, karakteristik kamera, white balance, dan kondisi pengambilan gambar. Selalu gunakan pencahayaan konsisten saat membandingkan sampel."
                )
            }

            // Primary Action Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenChatGpt,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF0E6F52),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_analyze_chatgpt")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("ANALISIS DENGAN CHATGPT")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenPrediction,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Prediksi")
                        }
                        OutlinedButton(
                            onClick = onOpenImportChatGpt,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Input, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import AI")
                        }
                    }
                    OutlinedButton(
                        onClick = onDownloadPdf,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_download_pdf_color")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Unduh Laporan PDF (A4)")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun ColorParamRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoTextStyle.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
