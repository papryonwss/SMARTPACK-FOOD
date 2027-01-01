package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.AnalysisEntity
import com.example.data.model.ChatGptImportResult
import com.example.data.model.FreshnessCategory
import com.example.domain.ChatGptPromptBuilder
import com.example.domain.ColorMathEngine
import com.example.ui.components.ColorSwatchBox
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.components.SmartPackTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.MonoTextStyle

private val ChatGptBrandGreen = Color(0xFF0E6F52)

@Composable
fun OpenChatGptScreen(
    analysis: AnalysisEntity?,
    onMessage: (String) -> Unit,
    onOpenImport: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isOnline = remember { ChatGptPromptBuilder.isOnline(context) }
    val prompt = remember(analysis) {
        analysis?.let { ChatGptPromptBuilder.buildAnalysisPrompt(it) } ?: ""
    }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "OPEN CHATGPT",
                subtitle = "Tanpa API Key • Clipboard & Intent",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (analysis == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Belum Ada Hasil Pemindaian",
                    description = "Lakukan pemindaian indikator atau pilih riwayat analisis terlebih dahulu untuk membuat prompt ChatGPT otomatis."
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isOnline) {
                item {
                    Surface(
                        color = AmberGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = AmberGold)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Perangkat sedang offline. Fitur analisis warna tetap berjalan, tetapi Open ChatGPT memerlukan koneksi internet.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Alur Integrasi Tanpa API Key", icon = Icons.Rounded.AutoAwesome) {
                    Text(
                        "1. Tekan 'ANALISIS DENGAN CHATGPT' untuk menyalin prompt otomatis & membuka ChatGPT.\n" +
                            "2. Tempelkan prompt pada kolom chat dan lampirkan foto indikator secara manual.\n" +
                            "3. Salin jawaban ChatGPT lalu masukkan kembali melalui 'Import Hasil ChatGPT'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            ChatGptPromptBuilder.copyToClipboard(context, "SMARTPACK FOOD Prompt", prompt)
                            onMessage("Prompt analisis berhasil disalin. Silakan tempelkan pada ChatGPT dan lampirkan foto indikator kemasan.")
                            ChatGptPromptBuilder.openChatGpt(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChatGptBrandGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("btn_open_chatgpt_main")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("OPEN CHATGPT")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                ChatGptPromptBuilder.copyToClipboard(context, "SMARTPACK FOOD Prompt", prompt)
                                onMessage("Prompt analisis berhasil disalin ke clipboard.")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Salin Prompt", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { ChatGptPromptBuilder.shareIndicatorImage(context, analysis.imagePath, prompt) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bagikan Foto", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onOpenImport,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_go_import_chatgpt")
                    ) {
                        Icon(Icons.Rounded.Input, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import Hasil ChatGPT")
                    }
                }
            }

            item {
                SectionCard(title = "Pratinjau Prompt Otomatis", icon = Icons.Rounded.ContentCopy) {
                    Text(
                        text = prompt,
                        style = MonoTextStyle.copy(fontSize = 11.sp, lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ImportChatGptScreen(
    analysis: AnalysisEntity?,
    parsedResult: ChatGptImportResult?,
    onParse: (String) -> Boolean,
    onSave: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var rawText by remember { mutableStateOf(parsedResult?.rawText.orEmpty()) }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "Import Hasil ChatGPT",
                subtitle = analysis?.productName ?: "Masukkan Teks atau JSON",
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
                SectionCard(title = "Paste Hasil ChatGPT", icon = Icons.Rounded.ContentPaste) {
                    if (analysis != null) {
                        Text(
                            "Produk target: ${analysis.productName} (${analysis.productCode})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        label = { Text("Tempel jawaban teks biasa atau JSON terstruktur") },
                        minLines = 6,
                        maxLines = 14,
                        modifier = Modifier.fillMaxWidth().testTag("input_chatgpt_paste")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { rawText = ChatGptPromptBuilder.readFromClipboard(context) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tempel Clipboard")
                        }
                        OutlinedButton(
                            onClick = {
                                rawText = ""
                                onReset()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onParse(rawText) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_process_chatgpt")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Proses Hasil")
                    }
                }
            }

            if (parsedResult != null) {
                item {
                    SectionCard(
                        title = if (parsedResult.isJson) "Hasil JSON Terstruktur" else "Hasil Teks Biasa",
                        icon = Icons.Rounded.AutoAwesome
                    ) {
                        if (parsedResult.isJson) {
                            if (parsedResult.statusKesegaran.isNotBlank()) {
                                Text("Status Kesegaran (AI): ${parsedResult.statusKesegaran}", style = MaterialTheme.typography.titleSmall)
                            }
                            if (parsedResult.indeksKesegaran != null) {
                                Text("Indeks Kesegaran (AI): ${parsedResult.indeksKesegaran}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (parsedResult.prediksiUmurSimpan != null) {
                                Text(
                                    "Prediksi Umur Simpan (AI): ${parsedResult.prediksiUmurSimpan} ${parsedResult.satuanWaktu}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (parsedResult.analisisWarna.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Analisis Warna: ${parsedResult.analisisWarna}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (parsedResult.kesimpulan.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Kesimpulan: ${parsedResult.kesimpulan}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                        } else {
                            Text(parsedResult.rawText.take(600), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(10.dp))
                        DisclaimerBanner("Data pengukuran RGB/HSV/CIELAB/ΔE asli tidak akan diubah. Nilai dari ChatGPT diberi label sebagai Interpretasi AI.")
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onSave,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_save_chatgpt_result")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Simpan Hasil Interpretasi")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatGptResultScreen(
    analysis: AnalysisEntity?,
    onDownloadPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onShareText: () -> Unit,
    onReanalyze: () -> Unit,
    onBackHome: () -> Unit,
    onBack: () -> Unit
) {
    val photoBmp = remember(analysis?.imagePath) { ColorMathEngine.loadBitmapFromPath(analysis?.imagePath, 600) }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "CHATGPT ANALYSIS RESULT",
                subtitle = "SMARTPACK FOOD",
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
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Belum Ada Hasil",
                    description = "Pilih riwayat analisis untuk melihat ringkasan lengkap hasil pengukuran dan interpretasi ChatGPT."
                )
            }
            return@Scaffold
        }

        val freshnessCat = FreshnessCategory.fromKey(analysis.freshnessStatus)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionCard(title = "1. Informasi Produk (Pengukuran Aktual)", trailing = { StatusPill(freshnessCat) }) {
                    Text("${analysis.productName} (${analysis.productCode})", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${analysis.productCategory} • ${analysis.packagingType} • ${analysis.indicatorType}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Suhu: ${analysis.storageTempC}°C • RH: ${analysis.relativeHumidity}% • Lama Simpan: ${analysis.storageDuration} ${analysis.durationUnit}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                SectionCard(title = "2–4. Foto & Hasil Analisis Warna Aktual") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (photoBmp != null) {
                            Image(
                                bitmap = photoBmp.asImageBitmap(),
                                contentDescription = "Foto indikator",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            )
                        }
                        ColorSwatchBox(analysis.initialColorHex, "Awal", modifier = Modifier.weight(1f))
                        ColorSwatchBox(analysis.measuredHex, "Terkini", modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    ColorParamRow("RGB", "${analysis.rgbR}, ${analysis.rgbG}, ${analysis.rgbB}")
                    ColorParamRow("HSV", String.format("%.1f°, %.1f%%, %.1f%%", analysis.hsvH, analysis.hsvS, analysis.hsvV))
                    ColorParamRow("CIELAB", String.format("L*%.2f a*%.2f b*%.2f", analysis.labL, analysis.labA, analysis.labB))
                    ColorParamRow("Delta E*ab", analysis.deltaE?.let { String.format("%.2f", it) } ?: "N/A")
                }
            }

            item {
                SectionCard(title = "5–8. Model Matematis Terkalibrasi") {
                    ColorParamRow("Status Kesegaran", freshnessCat.label)
                    ColorParamRow("Indeks Kesegaran", analysis.freshnessIndex?.let { String.format("%.1f / 100", it) } ?: "Belum terkalibrasi")
                    ColorParamRow("Total Umur Simpan", analysis.predictedTotalShelfLife?.let { String.format("%.1f %s", it, analysis.durationUnit) } ?: "Belum tersedia")
                    ColorParamRow("Sisa Umur Simpan", analysis.remainingShelfLife?.let { String.format("%.1f %s", it, analysis.durationUnit) } ?: "Belum tersedia")
                    if (analysis.predictionNote.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(analysis.predictionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                SectionCard(
                    title = "9–13. Interpretasi ChatGPT (AI)",
                    icon = Icons.Rounded.AutoAwesome
                ) {
                    if (analysis.chatGptRawText.isNullOrBlank()) {
                        Text(
                            "Belum ada interpretasi ChatGPT yang diimpor untuk analisis ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val sections = listOf(
                            "Analisis Warna (AI)" to analysis.chatGptColorAnalysis,
                            "Interpretasi Kesegaran (AI)" to analysis.chatGptFreshnessInterpretation,
                            "Penjelasan Ilmiah (AI)" to analysis.chatGptScientificExplanation,
                            "Rekomendasi Penyimpanan (AI)" to analysis.chatGptStorageRecommendation,
                            "Rekomendasi Pengujian (AI)" to analysis.chatGptTestingRecommendation,
                            "Tingkat Ketidakpastian (AI)" to analysis.chatGptUncertainty,
                            "Kesimpulan (AI)" to analysis.chatGptConclusion,
                            "Keterbatasan (AI)" to analysis.chatGptLimitations
                        ).filter { !it.second.isNullOrBlank() }

                        if (sections.isNotEmpty()) {
                            sections.forEach { (title, body) ->
                                Text(title, style = MaterialTheme.typography.labelMedium, color = ChatGptBrandGreen)
                                Text(body!!, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                            }
                        } else {
                            Text(analysis.chatGptRawText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                DisclaimerBanner(
                    "Pemisahan Validitas: Pengukuran warna & perhitungan matematis berasal dari citra/kalibrasi perangkat, sedangkan bagian AI berasal dari teks ChatGPT yang diimpor pengguna."
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onDownloadPdf,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unduh PDF")
                        }
                        OutlinedButton(
                            onClick = onPrintPdf,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cetak")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onShareText,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bagikan")
                        }
                        OutlinedButton(
                            onClick = onReanalyze,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Analisis Ulang")
                        }
                    }
                    OutlinedButton(
                        onClick = onBackHome,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Kembali ke Dashboard")
                    }
                }
            }
        }
    }
}

@Composable
fun AiAssistantScreen(
    analyses: List<AnalysisEntity>,
    activeAnalysis: AnalysisEntity?,
    onSelectAnalysis: (Long) -> Unit,
    onMessage: (String) -> Unit,
    onOpenImport: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val topics = listOf(
        "Analisis kesegaran produk",
        "Prediksi umur simpan",
        "Interpretasi perubahan warna",
        "Penjelasan nilai Delta E",
        "Analisis indikator kemasan",
        "Rekomendasi penyimpanan",
        "Penjelasan ilmiah hasil pengujian",
        "Rekomendasi penelitian lanjutan"
    )
    var selectedTopic by remember { mutableStateOf(topics.first()) }
    var customQuestion by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            SmartPackTopBar(
                title = "SMARTPACK AI ASSISTANT",
                subtitle = "Pembuat Prompt ChatGPT Tanpa API Key",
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
                DisclaimerBanner(
                    "Menu ini membantu menyusun pertanyaan ilmiah dari data uji Anda lalu membuka ChatGPT resmi. Aplikasi tidak menampilkan jawaban chatbot palsu/simulasi."
                )
            }

            if (analyses.isNotEmpty()) {
                item {
                    SectionCard(title = "Sertakan Data Analisis (Opsional)") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            analyses.take(10).forEach { a ->
                                FilterChip(
                                    selected = a.id == activeAnalysis?.id,
                                    onClick = { onSelectAnalysis(a.id) },
                                    label = { Text(a.productName) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Pilih Topik Siap Pakai", icon = Icons.Rounded.AutoAwesome) {
                    topics.forEach { topic ->
                        val isSel = topic == selectedTopic
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { selectedTopic = topic },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                1.dp,
                                if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Text(
                                text = topic,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            )
                        }
                    }
                }
            }

            item {
                SectionCard(title = "Pertanyaan Tambahan") {
                    OutlinedTextField(
                        value = customQuestion,
                        onValueChange = { customQuestion = it },
                        label = { Text("Tulis pertanyaan Anda sendiri (opsional)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val prompt = ChatGptPromptBuilder.buildAssistantPrompt(selectedTopic, customQuestion, activeAnalysis)
                            ChatGptPromptBuilder.copyToClipboard(context, "SMARTPACK Assistant", prompt)
                            onMessage("Prompt disalin. Silakan tempelkan di ChatGPT.")
                            ChatGptPromptBuilder.openChatGpt(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChatGptBrandGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Salin Prompt & Open ChatGPT")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenImport,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Input, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import Jawaban ChatGPT")
                    }
                }
            }
        }
    }
}
