package com.example.data.db

import com.example.data.model.FreshnessCategory
import com.example.domain.ColorMathEngine

/**
 * Provides clearly labeled DEMO / SIMULATION datasets (isDemo = true)
 * covering: Ikan Segar, Daging Ayam, Susu Pasteurisasi, Buah Mangga, Roti.
 * Only inserted when user explicitly enables Mode Demo.
 */
object DemoDataSeeder {
    fun buildDemoProducts(): List<ProductEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            ProductEntity(
                productName = "Ikan Segar (Kembung)",
                productCode = "DEMO-IKN-01",
                productCategory = "Ikan",
                productionDate = "2026-12-28",
                storageStartDate = "2026-12-28",
                testingDate = "2026-12-31",
                storageTempC = 4.0,
                relativeHumidity = 85.0,
                storageDuration = 48.0,
                durationUnit = "Jam",
                packagingType = "Tray PP + Film Seal",
                indicatorType = "Anthocyanin Indicator",
                initialColorHex = "#4C6EF5",
                referenceColorHex = "#4C6EF5",
                referenceShelfLife = 96.0,
                calibrationNotes = "DATA SIMULASI: Kurva kalibrasi antosianin terhadap TVB-N pada 4°C.",
                testingNotes = "DATA SIMULASI untuk pengujian fitur aplikasi.",
                isDemo = true,
                createdAt = now - 5_000L
            ),
            ProductEntity(
                productName = "Daging Ayam Fillet",
                productCode = "DEMO-AYM-01",
                productCategory = "Daging ayam",
                productionDate = "2026-12-29",
                storageStartDate = "2026-12-29",
                testingDate = "2026-12-31",
                storageTempC = 4.0,
                relativeHumidity = 80.0,
                storageDuration = 2.0,
                durationUnit = "Hari",
                packagingType = "Plastik Vakum (PE/PA)",
                indicatorType = "pH Indicator",
                initialColorHex = "#2E9E1F",
                referenceColorHex = "#2E9E1F",
                referenceShelfLife = 5.0,
                calibrationNotes = "DATA SIMULASI: Kurva pH bromothymol blue pada 4°C.",
                testingNotes = "DATA SIMULASI untuk evaluasi penurunan mutu daging ayam.",
                isDemo = true,
                createdAt = now - 4_000L
            ),
            ProductEntity(
                productName = "Susu Pasteurisasi",
                productCode = "DEMO-SUS-01",
                productCategory = "Susu",
                productionDate = "2026-12-26",
                storageStartDate = "2026-12-26",
                testingDate = "2026-12-31",
                storageTempC = 5.0,
                relativeHumidity = 70.0,
                storageDuration = 5.0,
                durationUnit = "Hari",
                packagingType = "Botol Kaca / HDPE",
                indicatorType = "Time Temperature Indicator",
                initialColorHex = "#7AC142",
                referenceColorHex = "#7AC142",
                referenceShelfLife = 7.0,
                calibrationNotes = "DATA SIMULASI: TTI berbasis enzim lipase untuk rantai dingin susu.",
                testingNotes = "DATA SIMULASI suhu penyimpanan fluktuatif 4–6°C.",
                isDemo = true,
                createdAt = now - 3_000L
            ),
            ProductEntity(
                productName = "Buah Mangga Harum Manis",
                productCode = "DEMO-MNG-01",
                productCategory = "Buah-buahan",
                productionDate = "2026-12-27",
                storageStartDate = "2026-12-27",
                testingDate = "2026-12-31",
                storageTempC = 14.0,
                relativeHumidity = 88.0,
                storageDuration = 4.0,
                durationUnit = "Hari",
                packagingType = "Standing Pouch Kraft",
                indicatorType = "Colorimetric Indicator",
                initialColorHex = "#34A853",
                referenceColorHex = "#34A853",
                referenceShelfLife = 10.0,
                calibrationNotes = "DATA SIMULASI: Indikator pematangan etilen mangga.",
                testingNotes = "DATA SIMULASI tingkat kematangan buah.",
                isDemo = true,
                createdAt = now - 2_000L
            ),
            ProductEntity(
                productName = "Roti Tawar Gandum",
                productCode = "DEMO-RTI-01",
                productCategory = "Roti",
                productionDate = "2026-12-28",
                storageStartDate = "2026-12-28",
                testingDate = "2026-12-31",
                storageTempC = 25.0,
                relativeHumidity = 65.0,
                storageDuration = 3.0,
                durationUnit = "Hari",
                packagingType = "Biodegradable Film",
                indicatorType = "Gas Indicator",
                initialColorHex = "#248A3D",
                referenceColorHex = "#248A3D",
                referenceShelfLife = 6.0,
                calibrationNotes = "DATA SIMULASI: Indikator CO2 pertumbuhan kapang roti.",
                testingNotes = "DATA SIMULASI kondisi suhu ruang.",
                isDemo = true,
                createdAt = now - 1_000L
            )
        )
    }

    fun buildDemoCalibrations(): List<CalibrationEntity> {
        fun cal(
            indicator: String,
            category: String,
            code: String,
            duration: Double,
            unit: String,
            temp: Double,
            hex: String,
            refHex: String,
            ph: Double,
            moisture: Double,
            microbe: String,
            status: String
        ): CalibrationEntity {
            val rgb = ColorMathEngine.parseHexToRgb(hex) ?: ColorMathEngine.parseHexToRgb("#777777")!!
            val lab = ColorMathEngine.rgbToLab(rgb)
            val refRgb = ColorMathEngine.parseHexToRgb(refHex) ?: rgb
            val refLab = ColorMathEngine.rgbToLab(refRgb)
            val dE = ColorMathEngine.calculateDeltaE(refLab, lab).deltaE
            return CalibrationEntity(
                indicatorName = indicator,
                productCategory = category,
                sampleCode = code,
                storageDuration = duration,
                durationUnit = unit,
                storageTempC = temp,
                rgbR = rgb.r,
                rgbG = rgb.g,
                rgbB = rgb.b,
                labL = lab.l,
                labA = lab.a,
                labB = lab.b,
                deltaE = dE,
                phValue = ph,
                moisturePercent = moisture,
                totalMicrobe = microbe,
                otherQualityParam = "DATA SIMULASI",
                labQualityStatus = status,
                isDemo = true
            )
        }

        return listOf(
            // Ikan (Anthocyanin, Jam, 4°C & 12°C)
            cal("Anthocyanin Indicator", "Ikan", "CAL-IKN-0", 0.0, "Jam", 4.0, "#4C6EF5", "#4C6EF5", 6.2, 77.5, "3.2×10³ CFU/g", "Segar"),
            cal("Anthocyanin Indicator", "Ikan", "CAL-IKN-24", 24.0, "Jam", 4.0, "#4B86B4", "#4C6EF5", 6.5, 76.8, "1.8×10⁴ CFU/g", "Segar"),
            cal("Anthocyanin Indicator", "Ikan", "CAL-IKN-48", 48.0, "Jam", 4.0, "#6BA368", "#4C6EF5", 6.8, 76.1, "9.5×10⁴ CFU/g", "Kesegaran Menurun"),
            cal("Anthocyanin Indicator", "Ikan", "CAL-IKN-72", 72.0, "Jam", 4.0, "#C9B43B", "#4C6EF5", 7.1, 75.3, "4.1×10⁵ CFU/g", "Mendekati Batas Mutu"),
            cal("Anthocyanin Indicator", "Ikan", "CAL-IKN-96", 96.0, "Jam", 4.0, "#C96A2B", "#4C6EF5", 7.4, 74.9, "2.2×10⁶ CFU/g", "Indikasi Penurunan Mutu Tinggi"),
            cal("Anthocyanin Indicator", "Ikan", "CAL-IKN-12T-24", 24.0, "Jam", 12.0, "#91A84C", "#4C6EF5", 7.0, 75.8, "3.4×10⁵ CFU/g", "Mendekati Batas Mutu"),
            // Daging ayam (pH Indicator, Hari, 4°C)
            cal("pH Indicator", "Daging ayam", "CAL-AYM-0", 0.0, "Hari", 4.0, "#2E9E1F", "#2E9E1F", 5.9, 74.2, "1.1×10³ CFU/g", "Segar"),
            cal("pH Indicator", "Daging ayam", "CAL-AYM-1", 1.0, "Hari", 4.0, "#50AC22", "#2E9E1F", 6.1, 73.9, "7.0×10³ CFU/g", "Segar"),
            cal("pH Indicator", "Daging ayam", "CAL-AYM-3", 3.0, "Hari", 4.0, "#C9B126", "#2E9E1F", 6.5, 72.8, "8.2×10⁴ CFU/g", "Kesegaran Menurun"),
            cal("pH Indicator", "Daging ayam", "CAL-AYM-5", 5.0, "Hari", 4.0, "#D96624", "#2E9E1F", 7.0, 71.9, "1.5×10⁶ CFU/g", "Indikasi Penurunan Mutu Tinggi"),
            // Susu (TTI, Hari, 5°C)
            cal("Time Temperature Indicator", "Susu", "CAL-SUS-0", 0.0, "Hari", 5.0, "#7AC142", "#7AC142", 6.7, 87.5, "8.0×10² CFU/mL", "Segar"),
            cal("Time Temperature Indicator", "Susu", "CAL-SUS-3", 3.0, "Hari", 5.0, "#A9C938", "#7AC142", 6.5, 87.4, "1.4×10⁴ CFU/mL", "Segar"),
            cal("Time Temperature Indicator", "Susu", "CAL-SUS-5", 5.0, "Hari", 5.0, "#DFB823", "#7AC142", 6.2, 87.2, "6.5×10⁴ CFU/mL", "Kesegaran Menurun"),
            cal("Time Temperature Indicator", "Susu", "CAL-SUS-7", 7.0, "Hari", 5.0, "#D95F2B", "#7AC142", 5.8, 87.0, "5.2×10⁵ CFU/mL", "Mendekati Batas Mutu"),
            // Buah Mangga (Colorimetric, Hari, 14°C)
            cal("Colorimetric Indicator", "Buah-buahan", "CAL-MNG-0", 0.0, "Hari", 14.0, "#34A853", "#34A853", 3.7, 82.0, "-", "Segar"),
            cal("Colorimetric Indicator", "Buah-buahan", "CAL-MNG-4", 4.0, "Hari", 14.0, "#81C43D", "#34A853", 4.1, 81.2, "-", "Segar"),
            cal("Colorimetric Indicator", "Buah-buahan", "CAL-MNG-7", 7.0, "Hari", 14.0, "#E3B922", "#34A853", 4.5, 80.1, "-", "Kesegaran Menurun"),
            cal("Colorimetric Indicator", "Buah-buahan", "CAL-MNG-10", 10.0, "Hari", 14.0, "#E66D1F", "#34A853", 4.9, 78.8, "-", "Mendekati Batas Mutu"),
            // Roti (Gas Indicator, Hari, 25°C)
            cal("Gas Indicator", "Roti", "CAL-RTI-0", 0.0, "Hari", 25.0, "#248A3D", "#248A3D", 5.6, 36.2, "2.0×10¹ CFU/g", "Segar"),
            cal("Gas Indicator", "Roti", "CAL-RTI-3", 3.0, "Hari", 25.0, "#83B73E", "#248A3D", 5.5, 35.1, "4.5×10² CFU/g", "Kesegaran Menurun"),
            cal("Gas Indicator", "Roti", "CAL-RTI-6", 6.0, "Hari", 25.0, "#E07B24", "#248A3D", 5.3, 33.8, "3.1×10⁴ CFU/g", "Mendekati Batas Mutu")
        )
    }

    fun buildDemoAnalyses(): List<AnalysisEntity> {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 86_400_000L

        fun makeAnalysis(
            productName: String,
            productCode: String,
            category: String,
            packaging: String,
            indicator: String,
            prodDate: String,
            testDate: String,
            timestamp: Long,
            temp: Double,
            rh: Double,
            duration: Double,
            unit: String,
            initialHex: String,
            measuredHex: String,
            refShelfLife: Double,
            freshnessIndex: Double,
            status: FreshnessCategory,
            remaining: Double,
            note: String
        ): AnalysisEntity {
            val rgb = ColorMathEngine.parseHexToRgb(measuredHex)!!
            val hsv = ColorMathEngine.rgbToHsv(rgb)
            val lab = ColorMathEngine.rgbToLab(rgb)
            val initLab = ColorMathEngine.rgbToLab(ColorMathEngine.parseHexToRgb(initialHex)!!)
            val dE = ColorMathEngine.calculateDeltaE(initLab, lab)
            val remPct = ((remaining / refShelfLife) * 100.0).coerceIn(0.0, 100.0)
            return AnalysisEntity(
                productName = productName,
                productCode = productCode,
                productCategory = category,
                packagingType = packaging,
                indicatorType = indicator,
                productionDate = prodDate,
                storageStartDate = prodDate,
                testingDate = testDate,
                testingTimestamp = timestamp,
                storageTempC = temp,
                relativeHumidity = rh,
                storageDuration = duration,
                durationUnit = unit,
                initialColorHex = initialHex,
                referenceColorHex = initialHex,
                measuredHex = measuredHex,
                rgbR = rgb.r,
                rgbG = rgb.g,
                rgbB = rgb.b,
                dominantHex = measuredHex,
                hsvH = hsv.h,
                hsvS = hsv.s,
                hsvV = hsv.v,
                labL = lab.l,
                labA = lab.a,
                labB = lab.b,
                deltaL = dE.deltaL,
                deltaA = dE.deltaA,
                deltaB = dE.deltaB,
                deltaE = dE.deltaE,
                sampledPixelCount = 14_400,
                freshnessIndex = freshnessIndex,
                freshnessStatus = status.name,
                predictionMethod = "LINEAR_REGRESSION",
                predictedTotalShelfLife = refShelfLife,
                remainingShelfLife = remaining,
                remainingPercent = remPct,
                predictionNote = "DATA SIMULASI: Hasil dihitung dari kurva kalibrasi contoh.",
                referenceShelfLife = refShelfLife,
                calibrationSummary = "DATA SIMULASI (${category})",
                recommendations = "Pertahankan suhu rantai dingin stabil dan lakukan uji laboratorium berkala.",
                testingNotes = note,
                isDemo = true
            )
        }

        return listOf(
            // Ikan progression (allows instant Comparison Analysis demo!)
            makeAnalysis(
                "Ikan Segar (Kembung)", "DEMO-IKN-01", "Ikan", "Tray PP + Film Seal", "Anthocyanin Indicator",
                "2026-12-28", "2026-12-28", now - 48 * hour, 4.0, 85.0, 0.0, "Jam",
                "#4C6EF5", "#4C6EF5", 96.0, 96.0, FreshnessCategory.FRESH, 96.0,
                "DATA SIMULASI — Titik awal penyimpanan (0 jam)."
            ),
            makeAnalysis(
                "Ikan Segar (Kembung)", "DEMO-IKN-01", "Ikan", "Tray PP + Film Seal", "Anthocyanin Indicator",
                "2026-12-28", "2026-12-29", now - 24 * hour, 4.0, 85.0, 24.0, "Jam",
                "#4C6EF5", "#4B86B4", 96.0, 78.0, FreshnessCategory.FRESH, 72.0,
                "DATA SIMULASI — Pengamatan 24 jam."
            ),
            makeAnalysis(
                "Ikan Segar (Kembung)", "DEMO-IKN-01", "Ikan", "Tray PP + Film Seal", "Anthocyanin Indicator",
                "2026-12-28", "2026-12-30", now - 2 * hour, 4.0, 85.0, 48.0, "Jam",
                "#4C6EF5", "#6BA368", 96.0, 56.0, FreshnessCategory.DECREASING, 48.0,
                "DATA SIMULASI — Pengamatan 48 jam, mulai terjadi pergeseran warna."
            ),
            // Daging Ayam
            makeAnalysis(
                "Daging Ayam Fillet", "DEMO-AYM-01", "Daging ayam", "Plastik Vakum (PE/PA)", "pH Indicator",
                "2026-12-29", "2026-12-31", now - 5 * hour, 4.0, 80.0, 2.0, "Hari",
                "#2E9E1F", "#87B623", 5.0, 62.0, FreshnessCategory.DECREASING, 3.0,
                "DATA SIMULASI — Pemantauan daging ayam hari ke-2."
            ),
            // Susu Pasteurisasi
            makeAnalysis(
                "Susu Pasteurisasi", "DEMO-SUS-01", "Susu", "Botol Kaca / HDPE", "Time Temperature Indicator",
                "2026-12-26", "2026-12-31", now - 8 * hour, 5.0, 70.0, 5.0, "Hari",
                "#7AC142", "#DFB823", 7.0, 38.0, FreshnessCategory.NEAR_LIMIT, 2.0,
                "DATA SIMULASI — Susu mendekati akhir umur simpan."
            ),
            // Buah Mangga
            makeAnalysis(
                "Buah Mangga Harum Manis", "DEMO-MNG-01", "Buah-buahan", "Standing Pouch Kraft", "Colorimetric Indicator",
                "2026-12-27", "2026-12-31", now - 1 * day, 14.0, 88.0, 4.0, "Hari",
                "#34A853", "#81C43D", 10.0, 74.0, FreshnessCategory.FRESH, 6.0,
                "DATA SIMULASI — Buah masih berada dalam kategori segar."
            ),
            // Roti
            makeAnalysis(
                "Roti Tawar Gandum", "DEMO-RTI-01", "Roti", "Biodegradable Film", "Gas Indicator",
                "2026-12-28", "2026-12-31", now - 16 * hour, 25.0, 65.0, 3.0, "Hari",
                "#248A3D", "#83B73E", 6.0, 53.0, FreshnessCategory.DECREASING, 3.0,
                "DATA SIMULASI — Roti suhu ruang hari ke-3."
            )
        )
    }
}
