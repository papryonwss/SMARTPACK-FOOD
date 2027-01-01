package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.AnalysisEntity
import com.example.data.model.FreshnessCategory
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScientificLineChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.hexToComposeColor
import com.example.ui.theme.MonoTextStyle

@Composable
fun HistoryScreen(
    analyses: List<AnalysisEntity>,
    comparisonSelection: Set<Long>,
    onToggleCompare: (Long) -> Unit,
    onOpenComparison: () -> Unit,
    onSelectAnalysis: (Long) -> Unit,
    onDeleteAnalysis: (Long) -> Unit,
    onExportPdf: (AnalysisEntity) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<FreshnessCategory?>(null) }
    var deleteCandidate by remember { mutableStateOf<AnalysisEntity?>(null) }

    val filtered = remember(analyses, query, selectedStatus) {
        analyses.filter { item ->
            val matchQ = query.isBlank() ||
                item.productName.contains(query, ignoreCase = true) ||
                item.productCode.contains(query, ignoreCase = true) ||
                item.productCategory.contains(query, ignoreCase = true)
            val matchS = selectedStatus == null || FreshnessCategory.fromKey(item.freshnessStatus) == selectedStatus
            matchQ && matchS
        }
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Hapus Riwayat?") },
            text = { Text("Data analisis '${deleteCandidate!!.productName}' akan dihapus dari perangkat.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAnalysis(deleteCandidate!!.id)
                    deleteCandidate = null
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Riwayat Analisis",
                subtitle = "${filtered.size} data tersimpan lokal",
                onBack = onBack,
                actions = {
                    if (comparisonSelection.size >= 2) {
                        Button(
                            onClick = onOpenComparison,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bandingkan (${comparisonSelection.size})", fontSize = 12.sp)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama, kode, atau kategori produk...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("input_history_search")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("Semua") }
                    )
                    FreshnessCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedStatus == cat,
                            onClick = { selectedStatus = if (selectedStatus == cat) null else cat },
                            label = { Text(cat.shortLabel) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.History,
                        title = "Tidak Ada Riwayat Ditemukan",
                        description = "Simpan hasil pemindaian indikator atau ubah kata kunci pencarian Anda."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val checked = item.id in comparisonSelection
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAnalysis(item.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            if (checked) 2.dp else 1.dp,
                            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleCompare(item.id) }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(hexToComposeColor(item.measuredHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (item.isDemo) {
                                            Spacer(Modifier.width(6.dp))
                                            DemoDataBadge()
                                        }
                                    }
                                    Text(
                                        text = "${item.productCode} • ${item.testingDate} • ${item.storageDuration} ${item.durationUnit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(FreshnessCategory.fromKey(item.freshnessStatus))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "RGB(${item.rgbR},${item.rgbG},${item.rgbB}) • ${item.measuredHex}" +
                                        (item.deltaE?.let { " • ΔE ${String.format("%.2f", it)}" } ?: ""),
                                    style = MonoTextStyle.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row {
                                    IconButton(onClick = { onExportPdf(item) }) {
                                        Icon(Icons.Rounded.Download, contentDescription = "Ekspor PDF", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { deleteCandidate = item }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Hapus",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComparisonScreen(
    analyses: List<AnalysisEntity>,
    selectedIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    onBack: () -> Unit
) {
    val selected = remember(analyses, selectedIds) {
        val list = analyses.filter { it.id in selectedIds }
        if (list.size >= 2) list.sortedBy { it.storageDuration }
        else {
            // Auto-suggest first product code that has >=2 observations
            val grouped = analyses.groupBy { it.productCode }.values.firstOrNull { it.size >= 2 }
            grouped?.sortedBy { it.storageDuration } ?: emptyList()
        }
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Perbandingan Analisis",
                subtitle = "Comparison Analysis",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard(title = "Pilih Sampel untuk Dibandingkan", icon = Icons.Rounded.CompareArrows) {
                    if (analyses.isEmpty()) {
                        Text("Belum ada data analisis tersimpan.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            analyses.take(15).forEach { item ->
                                FilterChip(
                                    selected = item.id in selectedIds || selected.any { it.id == item.id },
                                    onClick = { onToggleSelect(item.id) },
                                    label = { Text("${item.productCode} • ${item.storageDuration}${item.durationUnit.take(1)}") }
                                )
                            }
                        }
                    }
                }
            }

            if (selected.size < 2) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CompareArrows,
                        title = "Pilih Minimal 2 Hasil Pengujian",
                        description = "Centang dua atau lebih riwayat dari produk yang sama untuk melihat grafik perubahan ΔE dan kesegaran terhadap waktu."
                    )
                }
            } else {
                // Visual Swatch Timeline
                item {
                    SectionCard(title = "Perubahan Warna Indikator", icon = Icons.Rounded.CompareArrows) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            selected.forEach { item ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(hexToComposeColor(item.measuredHex))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("${item.storageDuration} ${item.durationUnit}", style = MaterialTheme.typography.labelSmall)
                                    Text(item.measuredHex, style = MonoTextStyle.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "ΔE ${item.deltaE?.let { String.format("%.1f", it) } ?: "-"}",
                                        style = MonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Delta E Chart
                item {
                    val deltaPoints = selected.mapNotNull { row -> row.deltaE?.let { row.storageDuration to it } }
                    SectionCard(title = "Grafik Perubahan Delta E terhadap Waktu", icon = Icons.Rounded.ShowChart) {
                        ScientificLineChart(
                            points = deltaPoints,
                            lineColor = MaterialTheme.colorScheme.secondary,
                            xLabel = "Waktu (${selected.first().durationUnit})",
                            yLabel = "Delta E*ab"
                        )
                    }
                }

                // Freshness Chart
                item {
                    val freshPoints = selected.mapNotNull { row -> row.freshnessIndex?.let { row.storageDuration to it } }
                    SectionCard(title = "Grafik Indeks Kesegaran terhadap Waktu", icon = Icons.Rounded.ShowChart) {
                        ScientificLineChart(
                            points = freshPoints,
                            lineColor = MaterialTheme.colorScheme.primary,
                            xLabel = "Waktu (${selected.first().durationUnit})",
                            yLabel = "Indeks (0–100)",
                            yMinOverride = 0.0,
                            yMaxOverride = 100.0
                        )
                    }
                }

                // Detailed Table
                item {
                    SectionCard(title = "Tabel Perbandingan RGB / CIELAB / ΔE") {
                        selected.forEachIndexed { idx, row ->
                            if (idx > 0) HorizontalDivider(Modifier.padding(vertical = 6.dp))
                            Text(
                                "${row.productCode} • ${row.storageDuration} ${row.durationUnit} (${row.testingDate})",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                String.format(
                                    "RGB(%d,%d,%d)  |  L*%.1f a*%.1f b*%.1f  |  ΔE %s",
                                    row.rgbR, row.rgbG, row.rgbB, row.labL, row.labA, row.labB,
                                    row.deltaE?.let { String.format("%.2f", it) } ?: "-"
                                ),
                                style = MonoTextStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
