package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StatusDecreasing
import com.example.ui.theme.StatusFresh
import com.example.ui.theme.StatusHighDrop
import com.example.ui.theme.StatusNearLimit
import com.example.ui.theme.StatusUnknown

object ProductCategories {
    val ALL = listOf(
        "Ikan",
        "Daging ayam",
        "Daging sapi",
        "Susu",
        "Produk olahan susu",
        "Buah-buahan",
        "Sayuran",
        "Roti",
        "Makanan olahan",
        "Makanan siap saji",
        "Produk pangan kering",
        "Produk pangan lainnya"
    )
}

object IndicatorTypes {
    val ALL = listOf(
        "pH Indicator",
        "Natural Pigment Indicator",
        "Anthocyanin Indicator",
        "Time Temperature Indicator",
        "Gas Indicator",
        "Colorimetric Indicator",
        "Freshness Indicator",
        "Custom Indicator"
    )
}

object PackagingTypes {
    val ALL = listOf(
        "Standing Pouch Kraft",
        "Plastik Vakum (PE/PA)",
        "Tray PP + Film Seal",
        "Kotak Karton Food Grade",
        "Botol Kaca / HDPE",
        "Wrapping LDPE",
        "Biodegradable Film",
        "Kemasan Lainnya"
    )
}

enum class FreshnessCategory(
    val label: String,
    val shortLabel: String,
    val color: Color,
    val description: String
) {
    FRESH(
        label = "Segar",
        shortLabel = "Segar",
        color = StatusFresh,
        description = "Indikator berada pada rentang kalibrasi mutu segar."
    ),
    DECREASING(
        label = "Kesegaran Menurun",
        shortLabel = "Menurun",
        color = StatusDecreasing,
        description = "Terdeteksi pergeseran warna awal. Pantau suhu penyimpanan."
    ),
    NEAR_LIMIT(
        label = "Mendekati Batas Mutu",
        shortLabel = "Batas Mutu",
        color = StatusNearLimit,
        description = "Perubahan warna signifikan mendekati ambang batas mutu."
    ),
    HIGH_DROP(
        label = "Indikasi Penurunan Mutu Tinggi",
        shortLabel = "Mutu Rendah",
        color = StatusHighDrop,
        description = "Indikator melewati ambang batas. Wajib verifikasi laboratorium."
    ),
    UNKNOWN(
        label = "Belum Teridentifikasi",
        shortLabel = "Belum Diketahui",
        color = StatusUnknown,
        description = "Data kalibrasi atau warna referensi belum tersedia."
    );

    companion object {
        fun fromKey(key: String?): FreshnessCategory {
            if (key.isNullOrBlank()) return UNKNOWN
            val normalized = key.trim().lowercase()
            return when {
                normalized == "fresh" || normalized.contains("segar") -> FRESH
                normalized == "decreasing" || normalized.contains("menurun") -> DECREASING
                normalized == "near_limit" || normalized.contains("mendekati") || normalized.contains("batas") -> NEAR_LIMIT
                normalized == "high_drop" || normalized.contains("tinggi") || normalized.contains("busuk") || normalized.contains("rusak") -> HIGH_DROP
                else -> UNKNOWN
            }
        }
    }
}

enum class PredictionMethod(
    val displayName: String,
    val shortName: String,
    val requirementNote: String
) {
    EMPIRICAL(
        "Empirical Model",
        "Empiris",
        "Membutuhkan umur simpan referensi dan minimal 1 data perubahan ΔE atau data kalibrasi."
    ),
    LINEAR_REGRESSION(
        "Linear Regression",
        "Regresi Linier",
        "Membutuhkan minimal 2 titik data kalibrasi (lama simpan vs ΔE)."
    ),
    POLYNOMIAL_REGRESSION(
        "Polynomial Regression",
        "Polinomial Orde 2",
        "Membutuhkan minimal 3 titik data kalibrasi dengan variasi lama simpan."
    ),
    ZERO_ORDER(
        "Zero Order Kinetics",
        "Kinetika Orde 0",
        "Membutuhkan minimal 2 titik kalibrasi (A = A₀ + k·t) dan batas ΔE kritis."
    ),
    FIRST_ORDER(
        "First Order Kinetics",
        "Kinetika Orde 1",
        "Membutuhkan minimal 2 titik kalibrasi bernilai positif (ln A = ln A₀ + k·t)."
    ),
    Q10_METHOD(
        "Q10 Method",
        "Metode Q10",
        "Membutuhkan umur simpan referensi, suhu referensi, dan minimal 2 variasi suhu atau faktor Q10 kalibrasi."
    ),
    ARRHENIUS(
        "Arrhenius Method",
        "Metode Arrhenius",
        "Membutuhkan minimal 2 variasi suhu penyimpanan berbeda pada data kalibrasi (untuk menghitung Ea)."
    );

    companion object {
        fun fromName(name: String?): PredictionMethod =
            entries.firstOrNull { it.name == name || it.displayName.equals(name, ignoreCase = true) }
                ?: LINEAR_REGRESSION
    }
}

enum class StorageTimeUnit(val label: String) {
    HOURS("Jam"),
    DAYS("Hari");

    companion object {
        fun fromLabel(value: String?): StorageTimeUnit =
            if (value.equals("Jam", ignoreCase = true) || value.equals("HOURS", ignoreCase = true)) HOURS else DAYS
    }
}
