package com.example.data.model

data class RgbColor(
    val r: Int,
    val g: Int,
    val b: Int
) {
    fun toFormatted(): String = "R:$r  G:$g  B:$b"
    fun toCompact(): String = "($r, $g, $b)"
    fun toHex(): String = String.format("#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
}

data class HsvColor(
    val h: Float, // 0..360
    val s: Float, // 0..100 %
    val v: Float  // 0..100 %
) {
    fun toFormatted(): String = String.format("H:%.1f°  S:%.1f%%  V:%.1f%%", h, s, v)
}

data class LabColor(
    val l: Double, // 0..100
    val a: Double, // -128..127
    val b: Double  // -128..127
) {
    fun toFormatted(): String = String.format("L*:%.2f  a*:%.2f  b*:%.2f", l, a, b)
}

data class DeltaEResult(
    val deltaL: Double,
    val deltaA: Double,
    val deltaB: Double,
    val deltaE: Double,
    val referenceHex: String
)

data class ColorSwatch(
    val hex: String,
    val rgb: RgbColor,
    val percentage: Float
)

data class ColorHistogramData(
    val redBins: List<Float>,   // 16 normalized bins 0..1
    val greenBins: List<Float>,
    val blueBins: List<Float>
)

data class NormalizedRoi(
    val left: Float = 0.25f,
    val top: Float = 0.25f,
    val right: Float = 0.75f,
    val bottom: Float = 0.75f
)

data class ColorAnalysisResult(
    val averageRgb: RgbColor,
    val dominantRgb: RgbColor,
    val hex: String,
    val hsv: HsvColor,
    val lab: LabColor,
    val deltaE: DeltaEResult?,
    val palette: List<ColorSwatch>,
    val histogram: ColorHistogramData,
    val sampledPixelCount: Int,
    val roi: NormalizedRoi
)

data class QualityDataPoint(
    val timeValue: Double,
    val qualityPercent: Double,
    val deltaEValue: Double? = null
)

data class RegressionResult(
    val equationText: String,
    val slope: Double,
    val intercept: Double,
    val rSquared: Double,
    val sampleCount: Int,
    val minTime: Double,
    val maxTime: Double,
    val dataPoints: List<Pair<Double, Double>>,
    val modelType: String = "Linear"
)

data class ShelfLifePredictionResult(
    val isAvailable: Boolean,
    val method: PredictionMethod,
    val message: String,
    val totalShelfLife: Double? = null,
    val elapsedTime: Double? = null,
    val remainingShelfLife: Double? = null,
    val remainingPercent: Double? = null,
    val unit: StorageTimeUnit = StorageTimeUnit.DAYS,
    val equationText: String? = null,
    val rSquared: Double? = null,
    val extrapolationWarning: String? = null,
    val curvePoints: List<QualityDataPoint> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val limitations: List<String> = emptyList()
)

data class ChatGptImportResult(
    val isJson: Boolean,
    val rawText: String,
    val namaProduk: String = "",
    val kodeProduk: String = "",
    val analisisWarna: String = "",
    val interpretasiKesegaran: String = "",
    val statusKesegaran: String = "",
    val indeksKesegaran: Double? = null,
    val prediksiUmurSimpan: Double? = null,
    val sisaUmurSimpan: Double? = null,
    val satuanWaktu: String = "",
    val penjelasanIlmiah: String = "",
    val rekomendasiPenyimpanan: String = "",
    val rekomendasiPengujian: String = "",
    val tingkatKetidakpastian: String = "",
    val kesimpulan: String = "",
    val keterbatasan: String = ""
)
