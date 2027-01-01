package com.example.domain

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.db.AnalysisEntity
import com.example.data.model.ChatGptImportResult
import org.json.JSONObject
import java.io.File

object ChatGptPromptBuilder {

    const val CHATGPT_PACKAGE = "com.openai.chatgpt"
    const val CHATGPT_WEB_URL = "https://chatgpt.com"

    /**
     * Exact automatic prompt template required by Section 11 of the specification.
     */
    fun buildAnalysisPrompt(analysis: AnalysisEntity): String {
        val deltaEStr = analysis.deltaE?.let { String.format("%.2f (ΔL*: %.2f, Δa*: %.2f, Δb*: %.2f)", it, analysis.deltaL ?: 0.0, analysis.deltaA ?: 0.0, analysis.deltaB ?: 0.0) }
            ?: "Tidak tersedia (warna referensi belum diatur)"
        val refShelfStr = analysis.referenceShelfLife?.let { "${formatNum(it)} ${analysis.durationUnit}" } ?: "Belum tersedia"
        val calibStr = analysis.calibrationSummary.ifBlank { "Data kalibrasi belum tersedia" }
        val modelStr = analysis.predictionMethod ?: "Belum dipilih / belum terkalibrasi"
        val notesStr = analysis.testingNotes.ifBlank { "-" }

        return buildString {
            appendLine("Anda adalah ahli teknologi pangan, smart packaging, intelligent packaging, analisis citra digital, dan prediksi umur simpan produk pangan.")
            appendLine()
            appendLine("Saya menggunakan aplikasi SMARTPACK FOOD untuk menganalisis indikator warna pada kemasan pangan.")
            appendLine()
            appendLine("Berikut data hasil pengujian saya:")
            appendLine()
            appendLine("**IDENTITAS PRODUK**")
            appendLine("Nama Produk: ${analysis.productName.ifBlank { "-" }}")
            appendLine("Kode Produk: ${analysis.productCode.ifBlank { "-" }}")
            appendLine("Jenis Produk: ${analysis.productCategory.ifBlank { "-" }}")
            appendLine("Jenis Kemasan: ${analysis.packagingType.ifBlank { "-" }}")
            appendLine("Jenis Indikator: ${analysis.indicatorType.ifBlank { "-" }}")
            appendLine("Tanggal Produksi: ${analysis.productionDate.ifBlank { "-" }}")
            appendLine("Tanggal Pengujian: ${analysis.testingDate.ifBlank { "-" }}")
            appendLine("Suhu Penyimpanan: ${formatNum(analysis.storageTempC)} °C")
            appendLine("Kelembapan: ${formatNum(analysis.relativeHumidity)} %RH")
            appendLine("Lama Penyimpanan: ${formatNum(analysis.storageDuration)} ${analysis.durationUnit}")
            appendLine()
            appendLine("**HASIL ANALISIS WARNA**")
            appendLine("Warna Awal: ${analysis.initialColorHex.ifBlank { "-" }}")
            appendLine("Warna Terkini: ${analysis.measuredHex}")
            appendLine("RGB: (${analysis.rgbR}, ${analysis.rgbG}, ${analysis.rgbB})")
            appendLine("HEX: ${analysis.measuredHex}")
            appendLine(String.format("HSV: H %.1f°, S %.1f%%, V %.1f%%", analysis.hsvH, analysis.hsvS, analysis.hsvV))
            appendLine(String.format("CIELAB: L* %.2f, a* %.2f, b* %.2f", analysis.labL, analysis.labA, analysis.labB))
            appendLine("Delta E: $deltaEStr")
            appendLine()
            appendLine("**DATA PENDUKUNG**")
            appendLine("Data Kalibrasi: $calibStr")
            appendLine("Umur Simpan Referensi: $refShelfStr")
            appendLine("Model Prediksi: $modelStr")
            appendLine("Catatan Pengujian: $notesStr")
            appendLine()
            appendLine("Berdasarkan data tersebut dan foto indikator yang saya lampirkan, lakukan analisis berikut:")
            appendLine("1. Analisis perubahan warna indikator kemasan.")
            appendLine("2. Interpretasi perubahan warna berdasarkan karakteristik indikator.")
            appendLine("3. Analisis tingkat kesegaran produk pangan.")
            appendLine("4. Identifikasi potensi penurunan mutu produk.")
            appendLine("5. Prediksi umur simpan apabila data mencukupi.")
            appendLine("6. Estimasi sisa umur simpan apabila model mendukung.")
            appendLine("7. Penjelasan ilmiah mengenai perubahan indikator.")
            appendLine("8. Rekomendasi kondisi penyimpanan.")
            appendLine("9. Rekomendasi pengujian laboratorium.")
            appendLine("10. Kesimpulan hasil analisis.")
            appendLine("11. Tingkat ketidakpastian hasil.")
            appendLine("12. Keterbatasan analisis.")
            appendLine()
            appendLine("Gunakan bahasa Indonesia yang ilmiah, sederhana, dan mudah dipahami.")
            appendLine("Jangan mengarang data pengujian, nilai laboratorium, atau hasil prediksi.")
            appendLine("Jangan menyatakan keamanan pangan hanya berdasarkan perubahan warna indikator.")
            appendLine("Apabila data kalibrasi tidak mencukupi, jelaskan bahwa prediksi umur simpan belum dapat ditentukan.")
            appendLine("Berikan hasil dalam format JSON terstruktur agar dapat dimasukkan kembali ke aplikasi SMARTPACK FOOD dengan struktur kunci:")
            appendLine("""
{
  "nama_produk": "${analysis.productName}",
  "kode_produk": "${analysis.productCode}",
  "analisis_warna": "",
  "interpretasi_kesegaran": "",
  "status_kesegaran": "",
  "indeks_kesegaran": null,
  "prediksi_umur_simpan": null,
  "sisa_umur_simpan": null,
  "satuan_waktu": "${analysis.durationUnit}",
  "penjelasan_ilmiah": "",
  "rekomendasi_penyimpanan": "",
  "rekomendasi_pengujian": "",
  "tingkat_ketidakpastian": "",
  "kesimpulan": "",
  "keterbatasan": ""
}
            """.trimIndent())
        }
    }

    fun buildAssistantPrompt(topic: String, customQuestion: String, analysis: AnalysisEntity?): String {
        return buildString {
            appendLine("Anda adalah asisten ilmiah teknologi pangan dan smart packaging untuk aplikasi SMARTPACK FOOD.")
            appendLine()
            appendLine("Topik Permintaan: $topic")
            if (customQuestion.isNotBlank()) {
                appendLine("Pertanyaan Tambahan: $customQuestion")
            }
            if (analysis != null) {
                appendLine()
                appendLine("**DATA PENGUJIAN TERKAIT**")
                appendLine("Produk: ${analysis.productName} (${analysis.productCode}) - ${analysis.productCategory}")
                appendLine("Indikator: ${analysis.indicatorType}")
                appendLine("Suhu / RH / Lama Simpan: ${formatNum(analysis.storageTempC)}°C / ${formatNum(analysis.relativeHumidity)}% / ${formatNum(analysis.storageDuration)} ${analysis.durationUnit}")
                appendLine("RGB: (${analysis.rgbR}, ${analysis.rgbG}, ${analysis.rgbB}), HEX: ${analysis.measuredHex}")
                appendLine(String.format("CIELAB: L* %.2f, a* %.2f, b* %.2f", analysis.labL, analysis.labA, analysis.labB))
                appendLine("Delta E: ${analysis.deltaE?.let { String.format("%.2f", it) } ?: "Belum tersedia"}")
                appendLine("Status Kalibrasi: ${analysis.calibrationSummary.ifBlank { "Belum tersedia" }}")
            }
            appendLine()
            appendLine("Jawab dalam bahasa Indonesia yang ilmiah, ringkas, dan tidak mengarang data atau menyatakan keamanan pangan hanya dari warna indikator.")
        }
    }

    /**
     * Parses either raw plain-text or structured JSON returned by ChatGPT.
     */
    fun parseImportedText(input: String): Result<ChatGptImportResult> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Kolom hasil ChatGPT masih kosong."))
        }

        // Try extracting JSON block (even if wrapped in ```json ... ```)
        val jsonCandidate = extractJsonObject(trimmed)
        if (jsonCandidate != null) {
            return try {
                val obj = JSONObject(jsonCandidate)
                Result.success(
                    ChatGptImportResult(
                        isJson = true,
                        rawText = trimmed,
                        namaProduk = obj.optString("nama_produk", ""),
                        kodeProduk = obj.optString("kode_produk", ""),
                        analisisWarna = obj.optString("analisis_warna", ""),
                        interpretasiKesegaran = obj.optString("interpretasi_kesegaran", ""),
                        statusKesegaran = obj.optString("status_kesegaran", ""),
                        indeksKesegaran = obj.optNullableDouble("indeks_kesegaran"),
                        prediksiUmurSimpan = obj.optNullableDouble("prediksi_umur_simpan"),
                        sisaUmurSimpan = obj.optNullableDouble("sisa_umur_simpan"),
                        satuanWaktu = obj.optString("satuan_waktu", ""),
                        penjelasanIlmiah = obj.optString("penjelasan_ilmiah", ""),
                        rekomendasiPenyimpanan = obj.optString("rekomendasi_penyimpanan", ""),
                        rekomendasiPengujian = obj.optString("rekomendasi_pengujian", ""),
                        tingkatKetidakpastian = obj.optString("tingkat_ketidakpastian", ""),
                        kesimpulan = obj.optString("kesimpulan", ""),
                        keterbatasan = obj.optString("keterbatasan", "")
                    )
                )
            } catch (_: Exception) {
                Result.failure(
                    IllegalArgumentException("Format JSON tidak valid. Periksa tanda kurung/koma atau gunakan teks biasa tanpa tanda '{ }'.")
                )
            }
        }

        return Result.success(
            ChatGptImportResult(
                isJson = false,
                rawText = trimmed,
                interpretasiKesegaran = trimmed
            )
        )
    }

    private fun extractJsonObject(text: String): String? {
        val fenced = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?})\\s*```", RegexOption.IGNORE_CASE).find(text)
        if (fenced != null) return fenced.groupValues[1]
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start in 0 until end && text.trimStart().startsWith("{")) {
            text.substring(start, end + 1)
        } else null
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val value = optDouble(key, Double.NaN)
        return if (value.isNaN()) null else value
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readFromClipboard(context: Context): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun openChatGpt(context: Context): Boolean {
        val appIntent = context.packageManager.getLaunchIntentForPackage(CHATGPT_PACKAGE)
        return try {
            if (appIntent != null) {
                appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(appIntent)
            } else {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(CHATGPT_WEB_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }
            true
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka ChatGPT. Pastikan browser atau aplikasi tersedia.", Toast.LENGTH_LONG).show()
            false
        }
    }

    fun shareIndicatorImage(context: Context, imagePath: String?, promptText: String? = null) {
        if (imagePath.isNullOrBlank()) {
            Toast.makeText(context, "Foto indikator belum tersedia untuk dibagikan.", Toast.LENGTH_SHORT).show()
            return
        }
        val file = File(imagePath)
        if (!file.exists()) {
            Toast.makeText(context, "File foto tidak ditemukan di perangkat.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!promptText.isNullOrBlank()) {
                    putExtra(Intent.EXTRA_TEXT, promptText)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Bagikan Foto Indikator ke ChatGPT"))
        } catch (_: Exception) {
            Toast.makeText(context, "Gagal membagikan foto indikator.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Hasil Analisis"))
    }

    private fun formatNum(value: Double): String =
        if (kotlin.math.abs(value - value.toLong()) < 0.01) value.toLong().toString() else String.format("%.1f", value)
}
