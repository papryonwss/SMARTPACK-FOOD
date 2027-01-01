package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PredictionMethod
import com.example.data.preferences.AppSettings
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onClearDemo: () -> Unit,
    onClearAllData: () -> Unit,
    onUpdateTimeUnit: (String) -> Unit,
    onUpdateDefaultModel: (String) -> Unit,
    onUpdateThresholds: (Double, Double, Double) -> Unit,
    onOpenCalibration: () -> Unit,
    onBack: () -> Unit
) {
    var confirmClearAll by remember { mutableStateOf(false) }
    var freshVal by remember(settings.freshThreshold) { mutableFloatStateOf(settings.freshThreshold.toFloat()) }
    var decVal by remember(settings.decreasingThreshold) { mutableFloatStateOf(settings.decreasingThreshold.toFloat()) }
    var nearVal by remember(settings.nearLimitThreshold) { mutableFloatStateOf(settings.nearLimitThreshold.toFloat()) }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Hapus Semua Data Lokal?") },
            text = { Text("Seluruh produk, riwayat analisis, dan data kalibrasi lokal pada perangkat akan dihapus permanen.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllData()
                    confirmClearAll = false
                }) { Text("Hapus Semua", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmClearAll = false }) { Text("Batal") } }
        )
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Pengaturan",
                subtitle = "SMARTPACK FOOD • Tanpa API Key",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Display & Mode
            item {
                SectionCard(title = "Tampilan & Bahasa", icon = Icons.Rounded.DarkMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mode Gelap", style = MaterialTheme.typography.titleSmall)
                            Text("Tema gelap nyaman untuk ruang laboratorium", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("switch_dark_mode")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Bahasa Aplikasi: ${settings.languageLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Mode Demo
            item {
                SectionCard(title = "Mode Demo (DATA SIMULASI)", icon = Icons.Rounded.Science) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Aktifkan Data Contoh", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ikan, Ayam, Susu, Mangga, Roti dengan label jelas DATA SIMULASI (terpisah dari data aktual).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.demoModeEnabled,
                            onCheckedChange = onToggleDemoMode,
                            modifier = Modifier.testTag("switch_demo_mode")
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onClearDemo, shape = RoundedCornerShape(12.dp)) {
                        Text("Hapus DATA SIMULASI")
                    }
                }
            }

            // Units & Prediction Model
            item {
                SectionCard(title = "Satuan & Model Prediksi", icon = Icons.Rounded.Tune) {
                    Text("Satuan Waktu Default", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.defaultTimeUnit == "Jam",
                            onClick = { onUpdateTimeUnit("Jam") },
                            label = { Text("Jam") }
                        )
                        FilterChip(
                            selected = settings.defaultTimeUnit == "Hari",
                            onClick = { onUpdateTimeUnit("Hari") },
                            label = { Text("Hari") }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    SmartDropdownField(
                        label = "Model Prediksi Default",
                        selected = PredictionMethod.fromName(settings.defaultPredictionModel).displayName,
                        options = PredictionMethod.entries.map { it.displayName },
                        onSelect = { name ->
                            val found = PredictionMethod.entries.first { it.displayName == name }
                            onUpdateDefaultModel(found.name)
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onOpenCalibration, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Kelola Kalibrasi Indikator")
                    }
                }
            }

            // Freshness Thresholds
            item {
                SectionCard(title = "Batas Kategori Kesegaran (0–100)") {
                    Text("Batas Hijau (Segar): ≥ ${freshVal.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = freshVal, onValueChange = { freshVal = it }, valueRange = 55f..95f)
                    Text("Batas Kuning (Menurun): ≥ ${decVal.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = decVal, onValueChange = { decVal = it }, valueRange = 30f..(freshVal - 5f).coerceAtLeast(31f))
                    Text("Batas Oranye (Mendekati Batas): ≥ ${nearVal.toInt()}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = nearVal, onValueChange = { nearVal = it }, valueRange = 10f..(decVal - 5f).coerceAtLeast(11f))
                    OutlinedButton(
                        onClick = { onUpdateThresholds(freshVal.toDouble(), decVal.toDouble(), nearVal.toDouble()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan Batas Kategori")
                    }
                }
            }

            // Local Data Management
            item {
                SectionCard(title = "Pengelolaan Data Lokal", icon = Icons.Rounded.DeleteForever) {
                    Text(
                        "Seluruh foto, produk, kalibrasi, dan riwayat analisis disimpan lokal di perangkat (offline-first). Aplikasi tidak menyimpan API Key atau akun ChatGPT.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { confirmClearAll = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus Seluruh Data Lokal", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Panduan
            item {
                SectionCard(title = "Panduan Singkat Penggunaan", icon = Icons.Rounded.HelpOutline) {
                    Text(
                        "1. Isi data produk dan warna awal referensi.\n" +
                            "2. Ambil foto indikator atau pilih dari galeri.\n" +
                            "3. Geser kotak ROI tepat di area indikator warna.\n" +
                            "4. Tekan Analisis Indikator untuk RGB/HSV/CIELAB/ΔE.\n" +
                            "5. Tekan Open ChatGPT untuk interpretasi tanpa API Key.\n" +
                            "6. Import hasil ChatGPT (JSON/teks) & unduh laporan PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // About
            item {
                SectionCard(title = "Tentang Aplikasi", icon = Icons.Rounded.Info) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.smartpack_logo),
                            contentDescription = "Logo SMARTPACK FOOD",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                "SMARTPACK FOOD",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            )
                            Text("Smart Food Packaging and Freshness Monitoring System", style = MaterialTheme.typography.bodySmall)
                            Text("Versi 1.0 Lite", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            Text("Developed for Smart Food Technology.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
