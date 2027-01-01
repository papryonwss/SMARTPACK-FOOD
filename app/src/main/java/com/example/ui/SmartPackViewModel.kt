package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AnalysisEntity
import com.example.data.db.CalibrationEntity
import com.example.data.db.ProductEntity
import com.example.data.db.SmartPackDatabase
import com.example.data.model.ChatGptImportResult
import com.example.data.model.ColorAnalysisResult
import com.example.data.model.FreshnessCategory
import com.example.data.model.NormalizedRoi
import com.example.data.model.PredictionMethod
import com.example.data.model.ShelfLifePredictionResult
import com.example.data.model.StorageTimeUnit
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.SmartPackRepository
import com.example.domain.ChatGptPromptBuilder
import com.example.domain.ColorMathEngine
import com.example.domain.ShelfLifeEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ProductDraft(
    val id: Long = 0,
    val productName: String = "",
    val productCode: String = "",
    val productCategory: String = "Ikan",
    val productionDate: String = todayString(),
    val storageStartDate: String = todayString(),
    val testingDate: String = todayString(),
    val storageTempC: String = "4",
    val relativeHumidity: String = "80",
    val storageDuration: String = "0",
    val durationUnit: String = "Hari",
    val packagingType: String = "Standing Pouch Kraft",
    val indicatorType: String = "Anthocyanin Indicator",
    val initialColorHex: String = "#39A80F",
    val referenceColorHex: String = "#39A80F",
    val referenceShelfLife: String = "",
    val calibrationNotes: String = "",
    val testingNotes: String = ""
) {
    companion object {
        fun todayString(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SmartPackViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SmartPackDatabase.getInstance(application)
    val repository = SmartPackRepository(
        productDao = database.productDao(),
        analysisDao = database.analysisDao(),
        calibrationDao = database.calibrationDao()
    )
    val settingsRepo = SettingsRepository(application)

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val products: StateFlow<List<ProductEntity>> = settings
        .flatMapLatest { repository.observeProducts(it.demoModeEnabled) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val analyses: StateFlow<List<AnalysisEntity>> = settings
        .flatMapLatest { repository.observeAnalyses(it.demoModeEnabled) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calibrations: StateFlow<List<CalibrationEntity>> = settings
        .flatMapLatest { repository.observeCalibrations(it.demoModeEnabled) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _draft = MutableStateFlow(ProductDraft())
    val draft: StateFlow<ProductDraft> = _draft.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    private val _capturedImagePath = MutableStateFlow<String?>(null)
    val capturedImagePath: StateFlow<String?> = _capturedImagePath.asStateFlow()

    private val _roi = MutableStateFlow(NormalizedRoi())
    val roi: StateFlow<NormalizedRoi> = _roi.asStateFlow()

    private val _colorResult = MutableStateFlow<ColorAnalysisResult?>(null)
    val colorResult: StateFlow<ColorAnalysisResult?> = _colorResult.asStateFlow()

    private val _predictionResult = MutableStateFlow<ShelfLifePredictionResult?>(null)
    val predictionResult: StateFlow<ShelfLifePredictionResult?> = _predictionResult.asStateFlow()

    private val _selectedMethod = MutableStateFlow(PredictionMethod.LINEAR_REGRESSION)
    val selectedMethod: StateFlow<PredictionMethod> = _selectedMethod.asStateFlow()

    private val _activeAnalysisId = MutableStateFlow<Long?>(null)
    val activeAnalysisId: StateFlow<Long?> = _activeAnalysisId.asStateFlow()

    val activeAnalysis: StateFlow<AnalysisEntity?> = _activeAnalysisId
        .flatMapLatest { id ->
            if (id != null && id > 0) repository.observeAnalysisById(id)
            else MutableStateFlow(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isProcessingImage = MutableStateFlow(false)
    val isProcessingImage: StateFlow<Boolean> = _isProcessingImage.asStateFlow()

    private val _comparisonSelection = MutableStateFlow<Set<Long>>(emptySet())
    val comparisonSelection: StateFlow<Set<Long>> = _comparisonSelection.asStateFlow()

    private val _parsedChatGpt = MutableStateFlow<ChatGptImportResult?>(null)
    val parsedChatGpt: StateFlow<ChatGptImportResult?> = _parsedChatGpt.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent = _toastEvent.asSharedFlow()

    fun emitMessage(msg: String) {
        viewModelScope.launch { _toastEvent.emit(msg) }
    }

    fun updateDraft(transform: (ProductDraft) -> ProductDraft) {
        _draft.value = transform(_draft.value)
    }

    fun resetDraft() {
        _draft.value = ProductDraft(
            durationUnit = settings.value.defaultTimeUnit,
            initialColorHex = settings.value.defaultReferenceHex,
            referenceColorHex = settings.value.defaultReferenceHex
        )
    }

    fun loadProductIntoDraft(product: ProductEntity) {
        _draft.value = ProductDraft(
            id = product.id,
            productName = product.productName,
            productCode = product.productCode,
            productCategory = product.productCategory,
            productionDate = product.productionDate,
            storageStartDate = product.storageStartDate,
            testingDate = product.testingDate,
            storageTempC = product.storageTempC.toString(),
            relativeHumidity = product.relativeHumidity.toString(),
            storageDuration = product.storageDuration.toString(),
            durationUnit = product.durationUnit,
            packagingType = product.packagingType,
            indicatorType = product.indicatorType,
            initialColorHex = product.initialColorHex,
            referenceColorHex = product.referenceColorHex,
            referenceShelfLife = product.referenceShelfLife?.toString() ?: "",
            calibrationNotes = product.calibrationNotes,
            testingNotes = product.testingNotes
        )
    }

    fun saveDraftProduct(onSaved: (Long) -> Unit = {}) {
        val d = _draft.value
        if (d.productName.isBlank()) {
            emitMessage("Nama produk wajib diisi.")
            return
        }
        val code = d.productCode.ifBlank {
            "SPF-${System.currentTimeMillis().toString().takeLast(5)}"
        }
        val entity = ProductEntity(
            id = d.id,
            productName = d.productName.trim(),
            productCode = code.trim(),
            productCategory = d.productCategory,
            productionDate = d.productionDate,
            storageStartDate = d.storageStartDate,
            testingDate = d.testingDate,
            storageTempC = d.storageTempC.toDoubleOrNull() ?: 4.0,
            relativeHumidity = d.relativeHumidity.toDoubleOrNull() ?: 75.0,
            storageDuration = d.storageDuration.toDoubleOrNull() ?: 0.0,
            durationUnit = d.durationUnit,
            packagingType = d.packagingType,
            indicatorType = d.indicatorType,
            initialColorHex = d.initialColorHex.trim().ifBlank { "#39A80F" },
            referenceColorHex = d.referenceColorHex.trim(),
            referenceShelfLife = d.referenceShelfLife.toDoubleOrNull(),
            calibrationNotes = d.calibrationNotes.trim(),
            testingNotes = d.testingNotes.trim(),
            isDemo = false
        )
        viewModelScope.launch {
            val savedId = repository.saveProduct(entity)
            _draft.value = d.copy(id = savedId, productCode = code.trim())
            emitMessage("Data produk '${entity.productName}' berhasil disimpan.")
            onSaved(savedId)
        }
    }

    fun setCapturedBitmap(bitmap: Bitmap) {
        _capturedBitmap.value = bitmap
        _roi.value = NormalizedRoi()
        viewModelScope.launch(Dispatchers.IO) {
            val path = ColorMathEngine.saveScanBitmap(getApplication(), bitmap)
            _capturedImagePath.value = path
        }
    }

    fun loadImageFromGallery(uri: Uri) {
        viewModelScope.launch {
            _isProcessingImage.value = true
            val bmp = withContext(Dispatchers.IO) {
                ColorMathEngine.loadBitmapFromUri(getApplication(), uri)
            }
            if (bmp != null) {
                _capturedBitmap.value = bmp
                _roi.value = NormalizedRoi()
                val path = withContext(Dispatchers.IO) {
                    ColorMathEngine.saveScanBitmap(getApplication(), bmp)
                }
                _capturedImagePath.value = path
            } else {
                emitMessage("Gagal memuat foto dari galeri.")
            }
            _isProcessingImage.value = false
        }
    }

    fun clearCapturedImage() {
        _capturedBitmap.value = null
        _capturedImagePath.value = null
        _colorResult.value = null
    }

    fun loadSampleKeripikPisang() {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                com.example.domain.SampleGalleryHelper.loadSampleKeripikPisang(getApplication())
            }
            if (bmp != null) {
                if (_draft.value.productName.isBlank()) {
                    _draft.value = _draft.value.copy(
                        productName = "Keripik Pisang",
                        productCode = _draft.value.productCode.ifBlank { "KRP-001" },
                        productCategory = "Produk pangan kering",
                        packagingType = "Standing Pouch Kraft",
                        indicatorType = "Colorimetric Indicator"
                    )
                }
                _capturedBitmap.value = bmp
                _roi.value = NormalizedRoi()
                val path = withContext(Dispatchers.IO) {
                    ColorMathEngine.saveScanBitmap(getApplication(), bmp)
                }
                _capturedImagePath.value = path
                emitMessage("Foto contoh Keripik Pisang dimuat. Atur kotak ROI lalu tekan Analisis.")
            } else {
                emitMessage("Gagal memuat foto contoh Keripik Pisang.")
            }
        }
    }

    fun updateRoi(newRoi: NormalizedRoi) {
        _roi.value = newRoi
    }

    fun analyzeCurrentIndicator(onDone: (Long) -> Unit) {
        val bmp = _capturedBitmap.value
        if (bmp == null) {
            emitMessage("Ambil atau pilih foto indikator terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isProcessingImage.value = true
            val d = _draft.value
            val refHex = d.referenceColorHex.trim().ifBlank { null }
            val currentRoi = _roi.value
            val result = withContext(Dispatchers.Default) {
                ColorMathEngine.analyzeBitmapRoi(bmp, currentRoi, refHex)
            }
            _colorResult.value = result

            // Evaluate calibration & freshness strictly
            val matchingCals = calibrations.value.filter {
                it.productCategory.equals(d.productCategory, ignoreCase = true)
            }
            val durationVal = d.storageDuration.toDoubleOrNull() ?: 0.0
            val tempVal = d.storageTempC.toDoubleOrNull() ?: 4.0
            val refSlVal = d.referenceShelfLife.toDoubleOrNull()
            val curSettings = settings.value

            val (freshnessIndex, freshnessCat) = ShelfLifeEngine.evaluateFreshness(
                deltaE = result.deltaE?.deltaE,
                storageDuration = durationVal,
                referenceShelfLife = refSlVal,
                calibrations = matchingCals,
                freshThreshold = curSettings.freshThreshold,
                decreasingThreshold = curSettings.decreasingThreshold,
                nearLimitThreshold = curSettings.nearLimitThreshold
            )

            val method = PredictionMethod.fromName(curSettings.defaultPredictionModel)
            val pred = ShelfLifeEngine.predict(
                method = method,
                productCategory = d.productCategory,
                storageTempC = tempVal,
                storageDuration = durationVal,
                unit = StorageTimeUnit.fromLabel(d.durationUnit),
                deltaE = result.deltaE?.deltaE,
                referenceShelfLife = refSlVal,
                calibrations = calibrations.value
            )
            _predictionResult.value = pred
            _selectedMethod.value = method

            val imagePath = _capturedImagePath.value ?: withContext(Dispatchers.IO) {
                ColorMathEngine.saveScanBitmap(getApplication(), bmp)
            }

            val savedEntity = AnalysisEntity(
                productId = d.id,
                productName = d.productName.ifBlank { "Sampel Kemasan" },
                productCode = d.productCode.ifBlank { "SPF-${System.currentTimeMillis().toString().takeLast(5)}" },
                productCategory = d.productCategory,
                packagingType = d.packagingType,
                indicatorType = d.indicatorType,
                productionDate = d.productionDate,
                storageStartDate = d.storageStartDate,
                testingDate = d.testingDate,
                storageTempC = tempVal,
                relativeHumidity = d.relativeHumidity.toDoubleOrNull() ?: 75.0,
                storageDuration = durationVal,
                durationUnit = d.durationUnit,
                imagePath = imagePath,
                roiLeft = currentRoi.left,
                roiTop = currentRoi.top,
                roiRight = currentRoi.right,
                roiBottom = currentRoi.bottom,
                initialColorHex = d.initialColorHex.ifBlank { "-" },
                referenceColorHex = d.referenceColorHex,
                measuredHex = result.hex,
                rgbR = result.averageRgb.r,
                rgbG = result.averageRgb.g,
                rgbB = result.averageRgb.b,
                dominantHex = result.dominantRgb.toHex(),
                hsvH = result.hsv.h,
                hsvS = result.hsv.s,
                hsvV = result.hsv.v,
                labL = result.lab.l,
                labA = result.lab.a,
                labB = result.lab.b,
                deltaL = result.deltaE?.deltaL,
                deltaA = result.deltaE?.deltaA,
                deltaB = result.deltaE?.deltaB,
                deltaE = result.deltaE?.deltaE,
                sampledPixelCount = result.sampledPixelCount,
                freshnessIndex = freshnessIndex,
                freshnessStatus = freshnessCat.name,
                predictionMethod = if (pred.isAvailable) pred.method.displayName else null,
                predictedTotalShelfLife = pred.totalShelfLife,
                remainingShelfLife = pred.remainingShelfLife,
                remainingPercent = pred.remainingPercent,
                predictionEquation = pred.equationText,
                predictionRSquared = pred.rSquared,
                predictionNote = pred.message,
                referenceShelfLife = refSlVal,
                calibrationSummary = if (matchingCals.isNotEmpty()) "${matchingCals.size} titik kalibrasi (${d.productCategory})" else "Belum ada data kalibrasi",
                recommendations = pred.recommendations.joinToString(" "),
                testingNotes = d.testingNotes,
                isDemo = false
            )
            val newId = repository.saveAnalysis(savedEntity)
            _activeAnalysisId.value = newId
            _isProcessingImage.value = false
            emitMessage("Analisis warna selesai (${result.hex}).")
            onDone(newId)
        }
    }

    fun selectAnalysis(id: Long) {
        _activeAnalysisId.value = id
        viewModelScope.launch {
            val item = repository.getAnalysisById(id)
            if (item != null) {
                val method = PredictionMethod.fromName(item.predictionMethod ?: settings.value.defaultPredictionModel)
                _selectedMethod.value = method
                _predictionResult.value = ShelfLifeEngine.predict(
                    method = method,
                    productCategory = item.productCategory,
                    storageTempC = item.storageTempC,
                    storageDuration = item.storageDuration,
                    unit = StorageTimeUnit.fromLabel(item.durationUnit),
                    deltaE = item.deltaE,
                    referenceShelfLife = item.referenceShelfLife,
                    calibrations = calibrations.value
                )
            }
        }
    }

    fun selectPredictionMethod(method: PredictionMethod) {
        _selectedMethod.value = method
        val item = activeAnalysis.value
        val d = _draft.value
        val result = ShelfLifeEngine.predict(
            method = method,
            productCategory = item?.productCategory ?: d.productCategory,
            storageTempC = item?.storageTempC ?: (d.storageTempC.toDoubleOrNull() ?: 4.0),
            storageDuration = item?.storageDuration ?: (d.storageDuration.toDoubleOrNull() ?: 0.0),
            unit = StorageTimeUnit.fromLabel(item?.durationUnit ?: d.durationUnit),
            deltaE = item?.deltaE ?: _colorResult.value?.deltaE?.deltaE,
            referenceShelfLife = item?.referenceShelfLife ?: d.referenceShelfLife.toDoubleOrNull(),
            calibrations = calibrations.value
        )
        _predictionResult.value = result
    }

    fun savePredictionToActiveAnalysis() {
        val current = activeAnalysis.value ?: run {
            emitMessage("Pilih atau buat hasil analisis terlebih dahulu.")
            return
        }
        val pred = _predictionResult.value ?: return
        viewModelScope.launch {
            repository.updateAnalysis(
                current.copy(
                    predictionMethod = if (pred.isAvailable) pred.method.displayName else null,
                    predictedTotalShelfLife = pred.totalShelfLife,
                    remainingShelfLife = pred.remainingShelfLife,
                    remainingPercent = pred.remainingPercent,
                    predictionEquation = pred.equationText,
                    predictionRSquared = pred.rSquared,
                    predictionNote = pred.message,
                    recommendations = pred.recommendations.joinToString(" ")
                )
            )
            emitMessage("Hasil prediksi disimpan ke riwayat.")
        }
    }

    fun parseChatGptInput(raw: String): Boolean {
        val res = ChatGptPromptBuilder.parseImportedText(raw)
        return res.fold(
            onSuccess = {
                _parsedChatGpt.value = it
                emitMessage(
                    if (it.isJson) "JSON terstruktur berhasil dibaca."
                    else "Teks interpretasi ChatGPT berhasil diproses."
                )
                true
            },
            onFailure = {
                _parsedChatGpt.value = null
                emitMessage(it.message ?: "Format hasil ChatGPT tidak valid.")
                false
            }
        )
    }

    fun clearParsedChatGpt() {
        _parsedChatGpt.value = null
    }

    fun saveImportedChatGptToAnalysis(targetId: Long? = null, onSaved: (Long) -> Unit) {
        val parsed = _parsedChatGpt.value ?: run {
            emitMessage("Proses hasil ChatGPT terlebih dahulu.")
            return
        }
        val id = targetId ?: _activeAnalysisId.value ?: analyses.value.firstOrNull()?.id
        viewModelScope.launch {
            if (id != null && id > 0) {
                val existing = repository.getAnalysisById(id)
                if (existing != null) {
                    val updated = existing.copy(
                        chatGptRawText = parsed.rawText,
                        chatGptIsJson = parsed.isJson,
                        chatGptColorAnalysis = parsed.analisisWarna.ifBlank { null },
                        chatGptFreshnessInterpretation = parsed.interpretasiKesegaran.ifBlank { null },
                        chatGptFreshnessStatus = parsed.statusKesegaran.ifBlank { null },
                        chatGptFreshnessIndex = parsed.indeksKesegaran,
                        chatGptPredictedShelfLife = parsed.prediksiUmurSimpan,
                        chatGptRemainingShelfLife = parsed.sisaUmurSimpan,
                        chatGptTimeUnit = parsed.satuanWaktu.ifBlank { null },
                        chatGptScientificExplanation = parsed.penjelasanIlmiah.ifBlank { null },
                        chatGptStorageRecommendation = parsed.rekomendasiPenyimpanan.ifBlank { null },
                        chatGptTestingRecommendation = parsed.rekomendasiPengujian.ifBlank { null },
                        chatGptUncertainty = parsed.tingkatKetidakpastian.ifBlank { null },
                        chatGptConclusion = parsed.kesimpulan.ifBlank { null },
                        chatGptLimitations = parsed.keterbatasan.ifBlank { null }
                    )
                    repository.updateAnalysis(updated)
                    _activeAnalysisId.value = existing.id
                    emitMessage("Interpretasi ChatGPT berhasil disimpan (terpisah dari data pengukuran).")
                    onSaved(existing.id)
                    return@launch
                }
            }
            emitMessage("Pilih hasil analisis produk terlebih dahulu sebelum menyimpan interpretasi.")
        }
    }

    fun deleteAnalysis(id: Long) {
        viewModelScope.launch {
            repository.deleteAnalysisById(id)
            _comparisonSelection.value = _comparisonSelection.value - id
            if (_activeAnalysisId.value == id) _activeAnalysisId.value = null
            emitMessage("Riwayat analisis dihapus.")
        }
    }

    fun toggleComparisonSelection(id: Long) {
        val current = _comparisonSelection.value
        _comparisonSelection.value = if (id in current) current - id else current + id
    }

    fun clearComparisonSelection() {
        _comparisonSelection.value = emptySet()
    }

    fun saveCalibration(entity: CalibrationEntity) {
        viewModelScope.launch {
            repository.saveCalibration(entity)
            emitMessage("Data kalibrasi disimpan.")
        }
    }

    fun importCalibrations(list: List<CalibrationEntity>) {
        if (list.isEmpty()) {
            emitMessage("File CSV kosong atau format kolom tidak sesuai.")
            return
        }
        viewModelScope.launch {
            repository.saveCalibrations(list)
            emitMessage("${list.size} data kalibrasi berhasil diimpor.")
        }
    }

    fun deleteCalibration(id: Long) {
        viewModelScope.launch {
            repository.deleteCalibrationById(id)
            emitMessage("Data kalibrasi dihapus.")
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDarkMode(enabled) }
    }

    fun toggleDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setDemoMode(enabled)
            if (enabled) {
                repository.enableDemoSeed()
                emitMessage("Mode Demo aktif. Data contoh diberi label DATA SIMULASI.")
            } else {
                emitMessage("Mode Demo dimatikan. Menampilkan data penelitian aktual saja.")
            }
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearDemoData()
            settingsRepo.setDemoMode(false)
            emitMessage("Seluruh DATA SIMULASI telah dihapus.")
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            _activeAnalysisId.value = null
            _comparisonSelection.value = emptySet()
            emitMessage("Seluruh data lokal berhasil dibersihkan.")
        }
    }

    fun updateTimeUnit(unit: String) {
        viewModelScope.launch { settingsRepo.setDefaultTimeUnit(unit) }
    }

    fun updateDefaultReferenceHex(hex: String) {
        viewModelScope.launch { settingsRepo.setDefaultReferenceHex(hex) }
    }

    fun updateDefaultPredictionModel(modelName: String) {
        viewModelScope.launch { settingsRepo.setDefaultPredictionModel(modelName) }
    }

    fun updateThresholds(fresh: Double, decreasing: Double, nearLimit: Double) {
        viewModelScope.launch {
            settingsRepo.setThresholds(fresh, decreasing, nearLimit)
            emitMessage("Batas kategori kesegaran diperbarui.")
        }
    }
}
