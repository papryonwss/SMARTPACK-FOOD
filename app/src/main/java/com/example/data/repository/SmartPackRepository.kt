package com.example.data.repository

import com.example.data.db.AnalysisDao
import com.example.data.db.AnalysisEntity
import com.example.data.db.CalibrationDao
import com.example.data.db.CalibrationEntity
import com.example.data.db.DemoDataSeeder
import com.example.data.db.ProductDao
import com.example.data.db.ProductEntity
import kotlinx.coroutines.flow.Flow

class SmartPackRepository(
    private val productDao: ProductDao,
    private val analysisDao: AnalysisDao,
    private val calibrationDao: CalibrationDao
) {
    fun observeProducts(includeDemo: Boolean): Flow<List<ProductEntity>> =
        if (includeDemo) productDao.getAllProducts() else productDao.getRealProducts()

    fun observeAnalyses(includeDemo: Boolean): Flow<List<AnalysisEntity>> =
        if (includeDemo) analysisDao.getAllAnalyses() else analysisDao.getRealAnalyses()

    fun observeAnalysisById(id: Long): Flow<AnalysisEntity?> =
        analysisDao.observeAnalysisById(id)

    fun observeCalibrations(includeDemo: Boolean): Flow<List<CalibrationEntity>> =
        if (includeDemo) calibrationDao.getAllCalibrations() else calibrationDao.getRealCalibrations()

    suspend fun getProductById(id: Long): ProductEntity? = productDao.getProductById(id)
    suspend fun saveProduct(product: ProductEntity): Long = productDao.insertProduct(product)
    suspend fun deleteProduct(product: ProductEntity) = productDao.deleteProduct(product)

    suspend fun getAnalysisById(id: Long): AnalysisEntity? = analysisDao.getAnalysisById(id)
    suspend fun saveAnalysis(analysis: AnalysisEntity): Long = analysisDao.insertAnalysis(analysis)
    suspend fun updateAnalysis(analysis: AnalysisEntity) = analysisDao.updateAnalysis(analysis)
    suspend fun deleteAnalysisById(id: Long) = analysisDao.deleteAnalysisById(id)

    suspend fun saveCalibration(calibration: CalibrationEntity): Long =
        calibrationDao.insertCalibration(calibration)

    suspend fun saveCalibrations(list: List<CalibrationEntity>) =
        calibrationDao.insertCalibrations(list)

    suspend fun deleteCalibrationById(id: Long) =
        calibrationDao.deleteCalibrationById(id)

    suspend fun enableDemoSeed() {
        // Refresh demo items cleanly without duplicating
        productDao.deleteDemoProducts()
        analysisDao.deleteDemoAnalyses()
        calibrationDao.deleteDemoCalibrations()
        DemoDataSeeder.buildDemoProducts().forEach { productDao.insertProduct(it) }
        calibrationDao.insertCalibrations(DemoDataSeeder.buildDemoCalibrations())
        DemoDataSeeder.buildDemoAnalyses().forEach { analysisDao.insertAnalysis(it) }
    }

    suspend fun clearDemoData() {
        productDao.deleteDemoProducts()
        analysisDao.deleteDemoAnalyses()
        calibrationDao.deleteDemoCalibrations()
    }

    suspend fun clearAllLocalData() {
        productDao.deleteAllProducts()
        analysisDao.deleteAllAnalyses()
        calibrationDao.deleteAllCalibrations()
    }
}
