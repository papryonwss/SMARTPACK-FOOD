package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productName: String,
    val productCode: String,
    val productCategory: String,
    val productionDate: String,
    val storageStartDate: String,
    val testingDate: String,
    val storageTempC: Double,
    val relativeHumidity: Double,
    val storageDuration: Double,
    val durationUnit: String, // "Jam" or "Hari"
    val packagingType: String,
    val indicatorType: String,
    val initialColorHex: String,
    val referenceColorHex: String,
    val referenceShelfLife: Double?,
    val calibrationNotes: String,
    val testingNotes: String,
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "analyses")
data class AnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long = 0,
    val productName: String,
    val productCode: String,
    val productCategory: String,
    val packagingType: String,
    val indicatorType: String,
    val productionDate: String,
    val storageStartDate: String,
    val testingDate: String,
    val testingTimestamp: Long = System.currentTimeMillis(),
    val storageTempC: Double,
    val relativeHumidity: Double,
    val storageDuration: Double,
    val durationUnit: String,
    val imagePath: String? = null,
    val roiLeft: Float = 0.25f,
    val roiTop: Float = 0.25f,
    val roiRight: Float = 0.75f,
    val roiBottom: Float = 0.75f,
    // Measured colors
    val initialColorHex: String,
    val referenceColorHex: String,
    val measuredHex: String,
    val rgbR: Int,
    val rgbG: Int,
    val rgbB: Int,
    val dominantHex: String,
    val hsvH: Float,
    val hsvS: Float,
    val hsvV: Float,
    val labL: Double,
    val labA: Double,
    val labB: Double,
    val deltaL: Double?,
    val deltaA: Double?,
    val deltaB: Double?,
    val deltaE: Double?,
    val sampledPixelCount: Int = 0,
    // Freshness & Shelf life
    val freshnessIndex: Double? = null, // 0..100 when calibrated
    val freshnessStatus: String = "UNKNOWN", // FreshnessCategory.name
    val predictionMethod: String? = null,
    val predictedTotalShelfLife: Double? = null,
    val remainingShelfLife: Double? = null,
    val remainingPercent: Double? = null,
    val predictionEquation: String? = null,
    val predictionRSquared: Double? = null,
    val predictionNote: String = "",
    val referenceShelfLife: Double? = null,
    val calibrationSummary: String = "",
    // ChatGPT Imported Interpretation (strictly separated from measured values)
    val chatGptRawText: String? = null,
    val chatGptIsJson: Boolean = false,
    val chatGptColorAnalysis: String? = null,
    val chatGptFreshnessInterpretation: String? = null,
    val chatGptFreshnessStatus: String? = null,
    val chatGptFreshnessIndex: Double? = null,
    val chatGptPredictedShelfLife: Double? = null,
    val chatGptRemainingShelfLife: Double? = null,
    val chatGptTimeUnit: String? = null,
    val chatGptScientificExplanation: String? = null,
    val chatGptStorageRecommendation: String? = null,
    val chatGptTestingRecommendation: String? = null,
    val chatGptUncertainty: String? = null,
    val chatGptConclusion: String? = null,
    val chatGptLimitations: String? = null,
    // General metadata
    val recommendations: String = "",
    val testingNotes: String = "",
    val isDemo: Boolean = false
)

@Entity(tableName = "calibrations")
data class CalibrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val indicatorName: String,
    val productCategory: String,
    val sampleCode: String,
    val storageDuration: Double,
    val durationUnit: String, // "Jam" or "Hari"
    val storageTempC: Double,
    val rgbR: Int,
    val rgbG: Int,
    val rgbB: Int,
    val labL: Double,
    val labA: Double,
    val labB: Double,
    val deltaE: Double,
    val phValue: Double? = null,
    val moisturePercent: Double? = null,
    val totalMicrobe: String = "",
    val otherQualityParam: String = "",
    val labQualityStatus: String = "Segar",
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
