package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY createdAt DESC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isDemo = 0 ORDER BY createdAt DESC")
    fun getRealProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE isDemo = 1")
    suspend fun deleteDemoProducts()

    @Query("DELETE FROM products")
    suspend fun deleteAllProducts()
}

@Dao
interface AnalysisDao {
    @Query("SELECT * FROM analyses ORDER BY testingTimestamp DESC")
    fun getAllAnalyses(): Flow<List<AnalysisEntity>>

    @Query("SELECT * FROM analyses WHERE isDemo = 0 ORDER BY testingTimestamp DESC")
    fun getRealAnalyses(): Flow<List<AnalysisEntity>>

    @Query("SELECT * FROM analyses WHERE id = :id LIMIT 1")
    fun observeAnalysisById(id: Long): Flow<AnalysisEntity?>

    @Query("SELECT * FROM analyses WHERE id = :id LIMIT 1")
    suspend fun getAnalysisById(id: Long): AnalysisEntity?

    @Query("SELECT * FROM analyses WHERE productCode = :code ORDER BY testingTimestamp ASC")
    fun getAnalysesByProductCode(code: String): Flow<List<AnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(analysis: AnalysisEntity): Long

    @Update
    suspend fun updateAnalysis(analysis: AnalysisEntity)

    @Query("DELETE FROM analyses WHERE id = :id")
    suspend fun deleteAnalysisById(id: Long)

    @Query("DELETE FROM analyses WHERE isDemo = 1")
    suspend fun deleteDemoAnalyses()

    @Query("DELETE FROM analyses")
    suspend fun deleteAllAnalyses()
}

@Dao
interface CalibrationDao {
    @Query("SELECT * FROM calibrations ORDER BY productCategory ASC, storageDuration ASC")
    fun getAllCalibrations(): Flow<List<CalibrationEntity>>

    @Query("SELECT * FROM calibrations WHERE isDemo = 0 ORDER BY productCategory ASC, storageDuration ASC")
    fun getRealCalibrations(): Flow<List<CalibrationEntity>>

    @Query("SELECT * FROM calibrations WHERE productCategory = :category ORDER BY storageDuration ASC")
    suspend fun getCalibrationsForCategory(category: String): List<CalibrationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalibration(calibration: CalibrationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalibrations(list: List<CalibrationEntity>)

    @Update
    suspend fun updateCalibration(calibration: CalibrationEntity)

    @Query("DELETE FROM calibrations WHERE id = :id")
    suspend fun deleteCalibrationById(id: Long)

    @Query("DELETE FROM calibrations WHERE isDemo = 1")
    suspend fun deleteDemoCalibrations()

    @Query("DELETE FROM calibrations")
    suspend fun deleteAllCalibrations()
}
