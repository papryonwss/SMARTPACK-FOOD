package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.ChatGptPromptBuilder
import com.example.domain.PdfReportGenerator
import com.example.ui.SmartPackViewModel
import com.example.ui.components.BottomTab
import com.example.ui.components.SmartPackBottomBar
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.CameraScannerScreen
import com.example.ui.screens.ChatGptResultScreen
import com.example.ui.screens.ColorAnalysisResultScreen
import com.example.ui.screens.ComparisonScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FreshnessMonitoringScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ImportChatGptScreen
import com.example.ui.screens.OpenChatGptScreen
import com.example.ui.screens.ProductInputScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShelfLifePredictionScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.SmartPackFoodTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SmartPackViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            SmartPackFoodTheme(darkTheme = settings.darkMode) {
                SmartPackAppRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun SmartPackAppRoot(vm: SmartPackViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by vm.settings.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val analyses by vm.analyses.collectAsStateWithLifecycle()
    val calibrations by vm.calibrations.collectAsStateWithLifecycle()
    val draft by vm.draft.collectAsStateWithLifecycle()
    val capturedBitmap by vm.capturedBitmap.collectAsStateWithLifecycle()
    val roi by vm.roi.collectAsStateWithLifecycle()
    val colorResult by vm.colorResult.collectAsStateWithLifecycle()
    val predictionResult by vm.predictionResult.collectAsStateWithLifecycle()
    val selectedMethod by vm.selectedMethod.collectAsStateWithLifecycle()
    val activeAnalysis by vm.activeAnalysis.collectAsStateWithLifecycle()
    val isProcessing by vm.isProcessingImage.collectAsStateWithLifecycle()
    val comparisonSelection by vm.comparisonSelection.collectAsStateWithLifecycle()
    val parsedChatGpt by vm.parsedChatGpt.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.example.domain.SampleGalleryHelper.seedSampleProductToGallery(context)
        }
    }

    LaunchedEffect(Unit) {
        vm.toastEvent.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "splash"

    val showBottomBar = currentRoute in setOf(
        "dashboard", "prediction", "history", "settings", "freshness", "comparison"
    )

    fun exportAndSharePdf(item: com.example.data.db.AnalysisEntity?) {
        if (item == null) {
            vm.emitMessage("Pilih hasil analisis terlebih dahulu.")
            return
        }
        val file = PdfReportGenerator.generateAnalysisPdf(context, item)
        if (file != null) {
            vm.emitMessage("Laporan PDF A4 berhasil dibuat.")
            PdfReportGenerator.sharePdf(context, file)
        } else {
            vm.emitMessage("Gagal membuat laporan PDF.")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                SmartPackBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { tab ->
                        val dest = when (tab) {
                            BottomTab.HOME -> "dashboard"
                            BottomTab.SCAN -> "product_input"
                            BottomTab.PREDICTION -> "prediction"
                            BottomTab.HISTORY -> "history"
                            BottomTab.SETTINGS -> "settings"
                        }
                        if (currentRoute != dest) {
                            navController.navigate(dest) {
                                popUpTo("dashboard") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { outerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = outerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = "splash"
            ) {
                composable("splash") {
                    SplashScreen(
                        onFinished = {
                            navController.navigate("dashboard") {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    )
                }

                composable("dashboard") {
                    DashboardScreen(
                        analyses = analyses,
                        totalProducts = products.size,
                        demoModeActive = settings.demoModeEnabled,
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenScanFlow = { navController.navigate("product_input") },
                        onOpenPrediction = {
                            if (activeAnalysis == null && analyses.isNotEmpty()) {
                                vm.selectAnalysis(analyses.first().id)
                            }
                            navController.navigate("prediction")
                        },
                        onOpenFreshness = {
                            if (activeAnalysis == null && analyses.isNotEmpty()) {
                                vm.selectAnalysis(analyses.first().id)
                            }
                            navController.navigate("freshness")
                        },
                        onOpenAiAssistant = { navController.navigate("ai_assistant") },
                        onOpenCalibration = { navController.navigate("calibration") },
                        onOpenComparison = { navController.navigate("comparison") },
                        onOpenHistory = { navController.navigate("history") },
                        onSelectAnalysis = { id ->
                            vm.selectAnalysis(id)
                            navController.navigate("chatgpt_result")
                        },
                        onToggleDemo = { vm.toggleDemoMode(true) }
                    )
                }

                composable("product_input") {
                    ProductInputScreen(
                        draft = draft,
                        savedProducts = products,
                        onUpdateDraft = vm::updateDraft,
                        onLoadProduct = vm::loadProductIntoDraft,
                        onSaveProduct = { vm.saveDraftProduct() },
                        onContinueScan = {
                            if (draft.productName.isNotBlank()) {
                                vm.saveDraftProduct { navController.navigate("camera_scanner") }
                            } else {
                                navController.navigate("camera_scanner")
                            }
                        },
                        onReset = vm::resetDraft,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("camera_scanner") {
                    CameraScannerScreen(
                        productName = draft.productName,
                        capturedBitmap = capturedBitmap,
                        roi = roi,
                        isProcessing = isProcessing,
                        onBitmapCaptured = vm::setCapturedBitmap,
                        onGalleryUriSelected = vm::loadImageFromGallery,
                        onRetake = vm::clearCapturedImage,
                        onRoiChanged = vm::updateRoi,
                        onUseSampleProduct = vm::loadSampleKeripikPisang,
                        onAnalyze = {
                            vm.analyzeCurrentIndicator {
                                navController.navigate("color_result")
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("color_result") {
                    ColorAnalysisResultScreen(
                        analysis = activeAnalysis ?: analyses.firstOrNull(),
                        liveResult = colorResult,
                        onOpenPrediction = { navController.navigate("prediction") },
                        onOpenChatGpt = { navController.navigate("open_chatgpt") },
                        onOpenImportChatGpt = { navController.navigate("import_chatgpt") },
                        onDownloadPdf = { exportAndSharePdf(activeAnalysis ?: analyses.firstOrNull()) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("prediction") {
                    val target = activeAnalysis ?: analyses.firstOrNull()
                    ShelfLifePredictionScreen(
                        activeAnalysis = target,
                        analyses = analyses,
                        selectedMethod = selectedMethod,
                        predictionResult = predictionResult,
                        onSelectAnalysis = vm::selectAnalysis,
                        onSelectMethod = vm::selectPredictionMethod,
                        onCalculate = { vm.selectPredictionMethod(selectedMethod) },
                        onSaveResult = vm::savePredictionToActiveAnalysis,
                        onOpenChatGpt = { navController.navigate("open_chatgpt") },
                        onOpenCalibration = { navController.navigate("calibration") },
                        onDownloadPdf = { exportAndSharePdf(target) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("freshness") {
                    val target = activeAnalysis ?: analyses.firstOrNull()
                    FreshnessMonitoringScreen(
                        activeAnalysis = target,
                        analyses = analyses,
                        settings = settings,
                        onSelectAnalysis = vm::selectAnalysis,
                        onOpenScan = { navController.navigate("product_input") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("open_chatgpt") {
                    OpenChatGptScreen(
                        analysis = activeAnalysis ?: analyses.firstOrNull(),
                        onMessage = vm::emitMessage,
                        onOpenImport = { navController.navigate("import_chatgpt") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("import_chatgpt") {
                    val target = activeAnalysis ?: analyses.firstOrNull()
                    ImportChatGptScreen(
                        analysis = target,
                        parsedResult = parsedChatGpt,
                        onParse = vm::parseChatGptInput,
                        onSave = {
                            vm.saveImportedChatGptToAnalysis(target?.id) {
                                navController.navigate("chatgpt_result")
                            }
                        },
                        onReset = vm::clearParsedChatGpt,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("chatgpt_result") {
                    val target = activeAnalysis ?: analyses.firstOrNull()
                    ChatGptResultScreen(
                        analysis = target,
                        onDownloadPdf = { exportAndSharePdf(target) },
                        onPrintPdf = {
                            target?.let {
                                val f = PdfReportGenerator.generateAnalysisPdf(context, it)
                                if (f != null) PdfReportGenerator.printPdf(context, f)
                                else vm.emitMessage("Gagal mencetak PDF.")
                            }
                        },
                        onShareText = {
                            target?.let {
                                ChatGptPromptBuilder.shareText(
                                    context,
                                    "Hasil SMARTPACK FOOD - ${it.productName}",
                                    ChatGptPromptBuilder.buildAnalysisPrompt(it)
                                )
                            }
                        },
                        onReanalyze = { navController.navigate("camera_scanner") },
                        onBackHome = {
                            navController.navigate("dashboard") {
                                popUpTo("dashboard") { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("ai_assistant") {
                    AiAssistantScreen(
                        analyses = analyses,
                        activeAnalysis = activeAnalysis ?: analyses.firstOrNull(),
                        onSelectAnalysis = vm::selectAnalysis,
                        onMessage = vm::emitMessage,
                        onOpenImport = { navController.navigate("import_chatgpt") },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("history") {
                    HistoryScreen(
                        analyses = analyses,
                        comparisonSelection = comparisonSelection,
                        onToggleCompare = vm::toggleComparisonSelection,
                        onOpenComparison = { navController.navigate("comparison") },
                        onSelectAnalysis = { id ->
                            vm.selectAnalysis(id)
                            navController.navigate("chatgpt_result")
                        },
                        onDeleteAnalysis = vm::deleteAnalysis,
                        onExportPdf = { exportAndSharePdf(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("comparison") {
                    ComparisonScreen(
                        analyses = analyses,
                        selectedIds = comparisonSelection,
                        onToggleSelect = vm::toggleComparisonSelection,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("calibration") {
                    CalibrationScreen(
                        calibrations = calibrations,
                        onAddCalibration = vm::saveCalibration,
                        onImportCsv = vm::importCalibrations,
                        onDeleteCalibration = vm::deleteCalibration,
                        onMessage = vm::emitMessage,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        settings = settings,
                        onToggleDarkMode = vm::toggleDarkMode,
                        onToggleDemoMode = vm::toggleDemoMode,
                        onClearDemo = vm::clearDemoData,
                        onClearAllData = vm::clearAllLocalData,
                        onUpdateTimeUnit = vm::updateTimeUnit,
                        onUpdateDefaultModel = vm::updateDefaultPredictionModel,
                        onUpdateThresholds = vm::updateThresholds,
                        onOpenCalibration = { navController.navigate("calibration") },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
