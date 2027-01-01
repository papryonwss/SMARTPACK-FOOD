package com.example.domain

import com.example.data.db.CalibrationEntity
import com.example.data.model.FreshnessCategory
import com.example.data.model.PredictionMethod
import com.example.data.model.QualityDataPoint
import com.example.data.model.RegressionResult
import com.example.data.model.ShelfLifePredictionResult
import com.example.data.model.StorageTimeUnit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

object ShelfLifeEngine {

    private const val MISSING_CALIBRATION_MESSAGE =
        "Data kalibrasi belum tersedia. Prediksi umur simpan belum dapat ditentukan secara ilmiah."

    /**
     * Fits a simple OLS linear regression: y = slope * x + intercept
     * where x = storage duration, y = Delta E.
     */
    fun fitLinearRegression(calibrations: List<CalibrationEntity>): RegressionResult? {
        if (calibrations.size < 2) return null
        val points = calibrations.map { it.storageDuration to it.deltaE }
        val n = points.size.toDouble()
        val sumX = points.sumOf { it.first }
        val sumY = points.sumOf { it.second }
        val sumXY = points.sumOf { it.first * it.second }
        val sumXX = points.sumOf { it.first * it.first }
        val denom = n * sumXX - sumX * sumX
        if (abs(denom) < 1e-12) return null

        val slope = (n * sumXY - sumX * sumY) / denom
        val intercept = (sumY - slope * sumX) / n
        val meanY = sumY / n
        val ssTot = points.sumOf { (it.second - meanY).pow(2) }
        val ssRes = points.sumOf { (it.second - (slope * it.first + intercept)).pow(2) }
        val r2 = if (ssTot < 1e-12) 1.0 else (1.0 - ssRes / ssTot).coerceIn(0.0, 1.0)

        val eq = String.format("ΔE = %.4f·t %s %.4f", slope, if (intercept >= 0) "+" else "−", abs(intercept))
        return RegressionResult(
            equationText = eq,
            slope = slope,
            intercept = intercept,
            rSquared = r2,
            sampleCount = calibrations.size,
            minTime = points.minOf { it.first },
            maxTime = points.maxOf { it.first },
            dataPoints = points,
            modelType = "Linear"
        )
    }

    /**
     * Calculates Freshness Index (0–100) strictly when calibration records or reference shelf-life exist.
     */
    fun evaluateFreshness(
        deltaE: Double?,
        storageDuration: Double,
        referenceShelfLife: Double?,
        calibrations: List<CalibrationEntity>,
        freshThreshold: Double,
        decreasingThreshold: Double,
        nearLimitThreshold: Double
    ): Pair<Double?, FreshnessCategory> {
        if (deltaE == null && calibrations.isEmpty()) {
            return null to FreshnessCategory.UNKNOWN
        }
        val index: Double? = when {
            calibrations.size >= 2 && deltaE != null -> {
                val maxDeltaE = calibrations.maxOf { it.deltaE }.coerceAtLeast(1.0)
                val minDeltaE = calibrations.minOf { it.deltaE }
                val ratio = ((deltaE - minDeltaE) / (maxDeltaE - minDeltaE).coerceAtLeast(1.0))
                (100.0 * (1.0 - ratio)).coerceIn(0.0, 100.0)
            }
            referenceShelfLife != null && referenceShelfLife > 0.0 -> {
                val progress = (storageDuration / referenceShelfLife).coerceIn(0.0, 1.2)
                (100.0 * (1.0 - progress)).coerceIn(0.0, 100.0)
            }
            else -> null
        }

        if (index == null) return null to FreshnessCategory.UNKNOWN

        val category = when {
            index >= freshThreshold -> FreshnessCategory.FRESH
            index >= decreasingThreshold -> FreshnessCategory.DECREASING
            index >= nearLimitThreshold -> FreshnessCategory.NEAR_LIMIT
            else -> FreshnessCategory.HIGH_DROP
        }
        return index to category
    }

    /**
     * Runs the requested prediction model strictly using available calibration and reference data.
     * Never invents arbitrary numbers when calibration data are missing.
     */
    fun predict(
        method: PredictionMethod,
        productCategory: String,
        storageTempC: Double,
        storageDuration: Double,
        unit: StorageTimeUnit,
        deltaE: Double?,
        referenceShelfLife: Double?,
        calibrations: List<CalibrationEntity>
    ): ShelfLifePredictionResult {
        val matching = calibrations.filter {
            it.productCategory.equals(productCategory, ignoreCase = true)
        }.sortedBy { it.storageDuration }

        val standardLimitations = listOf(
            "Prediksi bergantung pada akurasi data kalibrasi laboratorium dan konsistensi suhu penyimpanan.",
            "Hasil perubahan warna indikator tidak menggantikan uji mikrobiologi, kimia, atau penilaian keamanan pangan."
        )

        return when (method) {
            PredictionMethod.EMPIRICAL -> {
                if (referenceShelfLife == null || referenceShelfLife <= 0.0) {
                    return unavailable(method, unit, MISSING_CALIBRATION_MESSAGE)
                }
                val criticalDE = matching.maxOfOrNull { it.deltaE }?.takeIf { it > 1.0 }
                val total = referenceShelfLife
                val usedFraction = if (deltaE != null && criticalDE != null && deltaE > 0.0) {
                    (deltaE / criticalDE).coerceIn(0.0, 1.0)
                } else {
                    (storageDuration / total).coerceIn(0.0, 1.0)
                }
                val remaining = (total * (1.0 - usedFraction)).coerceAtLeast(0.0)
                val remPct = (remaining / total * 100.0).coerceIn(0.0, 100.0)
                val curve = buildLinearCurve(total, criticalDE)
                val extraWarn = if (storageDuration > total) {
                    "Peringatan: lama penyimpanan melebihi umur simpan referensi."
                } else null
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Estimasi empiris dihitung dari umur simpan referensi" +
                        if (criticalDE != null && deltaE != null) " dan rasio ΔE terkalibrasi." else " serta durasi simpan.",
                    totalShelfLife = total,
                    elapsedTime = storageDuration,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = "Sisa = SL_ref × (1 − rasio degradasi)",
                    extrapolationWarning = extraWarn,
                    curvePoints = curve,
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations + "Model empiris tidak memodelkan perubahan suhu non-linier."
                )
            }

            PredictionMethod.LINEAR_REGRESSION -> {
                val reg = fitLinearRegression(matching)
                    ?: return unavailable(method, unit, MISSING_CALIBRATION_MESSAGE)
                if (reg.slope <= 1e-6) {
                    return unavailable(
                        method,
                        unit,
                        "Slope regresi linier tidak menunjukkan peningkatan ΔE terhadap waktu. Periksa data kalibrasi."
                    )
                }
                val criticalDE = matching.maxOf { it.deltaE }.takeIf { it > reg.intercept }
                    ?: return unavailable(method, unit, "Rentang ΔE kalibrasi terlalu kecil untuk menentukan batas mutu.")
                val predictedTotal = ((criticalDE - reg.intercept) / reg.slope).coerceAtLeast(0.0)
                val effectiveElapsed = if (deltaE != null) {
                    ((deltaE - reg.intercept) / reg.slope).coerceAtLeast(0.0)
                } else storageDuration
                val remaining = (predictedTotal - effectiveElapsed).coerceAtLeast(0.0)
                val remPct = if (predictedTotal > 0) (remaining / predictedTotal * 100.0).coerceIn(0.0, 100.0) else 0.0
                val extraWarn = if (storageDuration > reg.maxTime || (deltaE != null && deltaE > matching.maxOf { it.deltaE })) {
                    "Peringatan ekstrapolasi: nilai uji berada di luar rentang data kalibrasi (${formatNum(reg.minTime)}–${formatNum(reg.maxTime)} ${unit.label})."
                } else null
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Model regresi linier dibangun dari ${reg.sampleCount} titik kalibrasi kategori $productCategory.",
                    totalShelfLife = predictedTotal,
                    elapsedTime = effectiveElapsed,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = reg.equationText,
                    rSquared = reg.rSquared,
                    extrapolationWarning = extraWarn,
                    curvePoints = buildLinearCurve(predictedTotal, criticalDE),
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations + "Nilai R² = ${String.format("%.3f", reg.rSquared)}."
                )
            }

            PredictionMethod.POLYNOMIAL_REGRESSION -> {
                if (matching.size < 3) {
                    return unavailable(
                        method,
                        unit,
                        "Data kalibrasi belum mencukupi (minimal 3 titik untuk regresi polinomial orde 2)."
                    )
                }
                val poly = fitQuadratic(matching.map { it.storageDuration to it.deltaE })
                    ?: return unavailable(method, unit, "Matriks regresi polinomial singular. Variasikan waktu penyimpanan.")
                val criticalDE = matching.maxOf { it.deltaE }
                val maxT = matching.maxOf { it.storageDuration }.coerceAtLeast(1.0)
                // Numerically locate t where a*t^2 + b*t + c = criticalDE
                var totalT = maxT
                val steps = 200
                for (i in 0..steps) {
                    val t = (maxT * 1.3) * i / steps
                    val y = poly.a * t * t + poly.b * t + poly.c
                    if (y >= criticalDE && t > 0.0) {
                        totalT = t
                        break
                    }
                }
                val remaining = (totalT - storageDuration).coerceAtLeast(0.0)
                val remPct = (remaining / totalT * 100.0).coerceIn(0.0, 100.0)
                val curve = (0..10).map { i ->
                    val t = totalT * i / 10.0
                    val dE = (poly.a * t * t + poly.b * t + poly.c).coerceAtLeast(0.0)
                    val q = (100.0 * (1.0 - dE / criticalDE.coerceAtLeast(1.0))).coerceIn(0.0, 100.0)
                    QualityDataPoint(t, q, dE)
                }
                val eq = String.format("ΔE = %.4f·t² %+.4f·t %+.4f", poly.a, poly.b, poly.c)
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Model polinomial orde 2 dibangun dari ${matching.size} titik kalibrasi.",
                    totalShelfLife = totalT,
                    elapsedTime = storageDuration,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = eq,
                    rSquared = poly.rSquared,
                    extrapolationWarning = if (storageDuration > maxT) "Peringatan: ekstrapolasi di luar rentang kalibrasi." else null,
                    curvePoints = curve,
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations + "Polinomial sensitif terhadap ekstrapolasi di luar rentang data."
                )
            }

            PredictionMethod.ZERO_ORDER -> {
                val reg = fitLinearRegression(matching)
                    ?: return unavailable(method, unit, MISSING_CALIBRATION_MESSAGE)
                if (reg.slope <= 1e-6) {
                    return unavailable(method, unit, "Konstanta laju k₀ tidak positif pada data kalibrasi.")
                }
                val a0 = max(reg.intercept, 0.0)
                val aCrit = matching.maxOf { it.deltaE }
                val totalT = ((aCrit - a0) / reg.slope).coerceAtLeast(0.0)
                val remaining = (totalT - storageDuration).coerceAtLeast(0.0)
                val remPct = if (totalT > 0) (remaining / totalT * 100.0).coerceIn(0.0, 100.0) else 0.0
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Kinetika Orde 0 (ΔE = ΔE₀ + k₀·t) dari ${matching.size} titik kalibrasi.",
                    totalShelfLife = totalT,
                    elapsedTime = storageDuration,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = String.format("ΔE = %.3f + %.4f·t", a0, reg.slope),
                    rSquared = reg.rSquared,
                    extrapolationWarning = if (storageDuration > reg.maxTime) "Peringatan: durasi melebihi rentang kalibrasi." else null,
                    curvePoints = buildLinearCurve(totalT, aCrit),
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations
                )
            }

            PredictionMethod.FIRST_ORDER -> {
                val posPoints = matching.filter { it.deltaE > 0.01 }
                if (posPoints.size < 2) {
                    return unavailable(
                        method,
                        unit,
                        "Kinetika Orde 1 memerlukan minimal 2 titik kalibrasi dengan nilai ΔE > 0."
                    )
                }
                val logCal = posPoints.map { it.copy(deltaE = ln(it.deltaE)) }
                val reg = fitLinearRegression(logCal)
                    ?: return unavailable(method, unit, MISSING_CALIBRATION_MESSAGE)
                if (reg.slope <= 1e-6) {
                    return unavailable(method, unit, "Konstanta laju k₁ tidak positif pada data kalibrasi.")
                }
                val aCrit = posPoints.maxOf { it.deltaE }
                val totalT = ((ln(aCrit) - reg.intercept) / reg.slope).coerceAtLeast(0.0)
                val remaining = (totalT - storageDuration).coerceAtLeast(0.0)
                val remPct = if (totalT > 0) (remaining / totalT * 100.0).coerceIn(0.0, 100.0) else 0.0
                val curve = (0..10).map { i ->
                    val t = totalT * i / 10.0
                    val dE = exp(reg.intercept + reg.slope * t)
                    val q = (100.0 * (1.0 - dE / aCrit.coerceAtLeast(1.0))).coerceIn(0.0, 100.0)
                    QualityDataPoint(t, q, dE)
                }
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Kinetika Orde 1 (ln ΔE = ln ΔE₀ + k₁·t) dari ${posPoints.size} titik kalibrasi.",
                    totalShelfLife = totalT,
                    elapsedTime = storageDuration,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = String.format("ln(ΔE) = %.3f + %.4f·t", reg.intercept, reg.slope),
                    rSquared = reg.rSquared,
                    extrapolationWarning = if (storageDuration > reg.maxTime) "Peringatan: ekstrapolasi di luar rentang kalibrasi." else null,
                    curvePoints = curve,
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations
                )
            }

            PredictionMethod.Q10_METHOD -> {
                if (referenceShelfLife == null || referenceShelfLife <= 0.0) {
                    return unavailable(method, unit, MISSING_CALIBRATION_MESSAGE)
                }
                val tempGroups = matching.groupBy { it.storageTempC }
                if (tempGroups.size < 2) {
                    return unavailable(
                        method,
                        unit,
                        "Metode Q10 memerlukan data kalibrasi pada minimal 2 suhu penyimpanan berbeda untuk menentukan Q10."
                    )
                }
                val sortedTemps = tempGroups.entries.sortedBy { it.key }
                val low = sortedTemps.first()
                val high = sortedTemps.last()
                val rateLow = computeRate(low.value) ?: return unavailable(method, unit, "Laju perubahan suhu rendah tidak valid.")
                val rateHigh = computeRate(high.value) ?: return unavailable(method, unit, "Laju perubahan suhu tinggi tidak valid.")
                val dT = high.key - low.key
                if (dT < 1.0 || rateLow <= 0.0 || rateHigh <= 0.0) {
                    return unavailable(method, unit, "Perbedaan suhu kalibrasi terlalu kecil untuk menghitung Q10.")
                }
                val q10 = (rateHigh / rateLow).pow(10.0 / dT).coerceIn(1.01, 10.0)
                val refTemp = low.key
                val adjustedTotal = referenceShelfLife * q10.pow((refTemp - storageTempC) / 10.0)
                val remaining = (adjustedTotal - storageDuration).coerceAtLeast(0.0)
                val remPct = (remaining / adjustedTotal.coerceAtLeast(0.01) * 100.0).coerceIn(0.0, 100.0)
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Faktor Q10 = ${String.format("%.2f", q10)} dihitung dari suhu kalibrasi ${formatNum(low.key)}°C & ${formatNum(high.key)}°C.",
                    totalShelfLife = adjustedTotal,
                    elapsedTime = storageDuration,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = String.format("SL(T) = %.1f × %.2f^((%.1f − T)/10)", referenceShelfLife, q10, refTemp),
                    curvePoints = buildLinearCurve(adjustedTotal, null),
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations + "Q10 hanya akurat pada rentang suhu di sekitar data kalibrasi."
                )
            }

            PredictionMethod.ARRHENIUS -> {
                val tempGroups = matching.groupBy { it.storageTempC }
                if (tempGroups.size < 2) {
                    return unavailable(
                        method,
                        unit,
                        "Metode Arrhenius memerlukan minimal 2 variasi suhu penyimpanan pada data kalibrasi untuk menghitung energi aktivasi (Ea)."
                    )
                }
                val rates = tempGroups.mapNotNull { (tempC, rows) ->
                    val rate = computeRate(rows)
                    if (rate != null && rate > 0.0) (1.0 / (tempC + 273.15)) to ln(rate) else null
                }
                if (rates.size < 2) {
                    return unavailable(method, unit, "Laju reaksi tidak dapat dihitung dari data kalibrasi yang tersedia.")
                }
                val n = rates.size.toDouble()
                val sumX = rates.sumOf { it.first }
                val sumY = rates.sumOf { it.second }
                val sumXY = rates.sumOf { it.first * it.second }
                val sumXX = rates.sumOf { it.first * it.first }
                val denom = n * sumXX - sumX * sumX
                if (abs(denom) < 1e-18) {
                    return unavailable(method, unit, "Variasi suhu terlalu kecil untuk regresi Arrhenius.")
                }
                val slope = (n * sumXY - sumX * sumY) / denom // -Ea/R
                val intercept = (sumY - slope * sumX) / n // ln k0
                val rGas = 8.314
                val eaJ = -slope * rGas
                val kAtT = exp(intercept + slope / (storageTempC + 273.15))
                val criticalDE = matching.maxOf { it.deltaE }.coerceAtLeast(1.0)
                val totalT = (criticalDE / kAtT.coerceAtLeast(1e-6)).coerceAtLeast(0.0)
                val remaining = (totalT - storageDuration).coerceAtLeast(0.0)
                val remPct = if (totalT > 0) (remaining / totalT * 100.0).coerceIn(0.0, 100.0) else 0.0
                ShelfLifePredictionResult(
                    isAvailable = true,
                    method = method,
                    message = "Ea = ${String.format("%.2f", eaJ / 1000.0)} kJ/mol dihitung dari ${rates.size} suhu kalibrasi.",
                    totalShelfLife = totalT,
                    elapsedTime = storageDuration,
                    remainingShelfLife = remaining,
                    remainingPercent = remPct,
                    unit = unit,
                    equationText = String.format("ln(k) = %.2f − (%.1f / T_K)", intercept, -slope),
                    curvePoints = buildLinearCurve(totalT, criticalDE),
                    recommendations = defaultRecommendations(remPct, storageTempC),
                    limitations = standardLimitations + "Asumsi kinetika suhu mengikuti persamaan Arrhenius ln(k) vs 1/T(K)."
                )
            }
        }
    }

    private fun computeRate(rows: List<CalibrationEntity>): Double? {
        if (rows.size >= 2) {
            return fitLinearRegression(rows)?.slope?.takeIf { it > 0.0 }
        }
        val single = rows.firstOrNull() ?: return null
        return if (single.storageDuration > 0.0 && single.deltaE > 0.0) {
            single.deltaE / single.storageDuration
        } else null
    }

    private fun unavailable(method: PredictionMethod, unit: StorageTimeUnit, message: String) =
        ShelfLifePredictionResult(
            isAvailable = false,
            method = method,
            message = message,
            unit = unit,
            limitations = listOf(
                "Tambahkan data kalibrasi pada menu Mode Kalibrasi untuk mengaktifkan prediksi ilmiah.",
                "Aplikasi tidak menghasilkan angka prediksi acak atau tanpa dasar data."
            )
        )

    private fun buildLinearCurve(totalShelfLife: Double, criticalDE: Double?): List<QualityDataPoint> {
        val safeTotal = totalShelfLife.coerceAtLeast(1.0)
        return (0..10).map { i ->
            val t = safeTotal * i / 10.0
            val q = (100.0 * (1.0 - i / 10.0)).coerceIn(0.0, 100.0)
            val dE = criticalDE?.let { it * i / 10.0 }
            QualityDataPoint(t, q, dE)
        }
    }

    private data class QuadraticFit(val a: Double, val b: Double, val c: Double, val rSquared: Double)

    private fun fitQuadratic(points: List<Pair<Double, Double>>): QuadraticFit? {
        val n = points.size.toDouble()
        var sX = 0.0; var sX2 = 0.0; var sX3 = 0.0; var sX4 = 0.0
        var sY = 0.0; var sXY = 0.0; var sX2Y = 0.0
        for ((x, y) in points) {
            val x2 = x * x
            sX += x; sX2 += x2; sX3 += x2 * x; sX4 += x2 * x2
            sY += y; sXY += x * y; sX2Y += x2 * y
        }
        // Solve 3x3 linear system via Gaussian elimination
        val m = arrayOf(
            doubleArrayOf(sX4, sX3, sX2, sX2Y),
            doubleArrayOf(sX3, sX2, sX, sXY),
            doubleArrayOf(sX2, sX, n, sY)
        )
        for (i in 0 until 3) {
            var pivot = i
            for (r in i + 1 until 3) {
                if (abs(m[r][i]) > abs(m[pivot][i])) pivot = r
            }
            if (abs(m[pivot][i]) < 1e-12) return null
            val tmp = m[i]; m[i] = m[pivot]; m[pivot] = tmp
            for (r in i + 1 until 3) {
                val factor = m[r][i] / m[i][i]
                for (c in i until 4) m[r][c] -= factor * m[i][c]
            }
        }
        val sol = DoubleArray(3)
        for (i in 2 downTo 0) {
            var sum = m[i][3]
            for (c in i + 1 until 3) sum -= m[i][c] * sol[c]
            sol[i] = sum / m[i][i]
        }
        val a = sol[0]; val b = sol[1]; val c = sol[2]
        val meanY = sY / n
        val ssTot = points.sumOf { (it.second - meanY).pow(2) }
        val ssRes = points.sumOf { (it.second - (a * it.first * it.first + b * it.first + c)).pow(2) }
        val r2 = if (ssTot < 1e-12) 1.0 else (1.0 - ssRes / ssTot).coerceIn(0.0, 1.0)
        return QuadraticFit(a, b, c, r2)
    }

    private fun defaultRecommendations(remainingPercent: Double, tempC: Double): List<String> = buildList {
        when {
            remainingPercent >= 65.0 -> add("Pertahankan suhu penyimpanan stabil sekitar ${formatNum(tempC)}°C dan hindari fluktuasi rantai dingin.")
            remainingPercent >= 35.0 -> add("Prioritaskan distribusi/penggunaan produk dan pantau perubahan warna indikator lebih sering.")
            else -> add("Segera lakukan verifikasi laboratorium (pH, TVB-N, TPC/mikrobiologi) sebelum keputusan keamanan pangan.")
        }
        add("Simpan dokumentasi foto dengan pencahayaan seragam untuk perbandingan longitudinal.")
    }

    private fun formatNum(value: Double): String =
        if (abs(value - value.toLong()) < 0.01) value.toLong().toString() else String.format("%.1f", value)
}
