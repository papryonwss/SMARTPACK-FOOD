package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smartpack_settings")

data class AppSettings(
    val darkMode: Boolean = false,
    val demoModeEnabled: Boolean = false,
    val defaultTimeUnit: String = "Hari",
    val defaultReferenceHex: String = "#39A80F",
    val defaultPredictionModel: String = "LINEAR_REGRESSION",
    val freshThreshold: Double = 70.0,
    val decreasingThreshold: Double = 45.0,
    val nearLimitThreshold: Double = 25.0,
    val languageLabel: String = "Bahasa Indonesia"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val TIME_UNIT = stringPreferencesKey("time_unit")
        val REF_HEX = stringPreferencesKey("ref_hex")
        val PRED_MODEL = stringPreferencesKey("pred_model")
        val FRESH_THRESH = doublePreferencesKey("fresh_thresh")
        val DEC_THRESH = doublePreferencesKey("dec_thresh")
        val NEAR_THRESH = doublePreferencesKey("near_thresh")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            demoModeEnabled = prefs[Keys.DEMO_MODE] ?: false,
            defaultTimeUnit = prefs[Keys.TIME_UNIT] ?: "Hari",
            defaultReferenceHex = prefs[Keys.REF_HEX] ?: "#39A80F",
            defaultPredictionModel = prefs[Keys.PRED_MODEL] ?: "LINEAR_REGRESSION",
            freshThreshold = prefs[Keys.FRESH_THRESH] ?: 70.0,
            decreasingThreshold = prefs[Keys.DEC_THRESH] ?: 45.0,
            nearLimitThreshold = prefs[Keys.NEAR_THRESH] ?: 25.0
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEMO_MODE] = enabled }
    }

    suspend fun setDefaultTimeUnit(unit: String) {
        context.dataStore.edit { it[Keys.TIME_UNIT] = unit }
    }

    suspend fun setDefaultReferenceHex(hex: String) {
        context.dataStore.edit { it[Keys.REF_HEX] = hex }
    }

    suspend fun setDefaultPredictionModel(model: String) {
        context.dataStore.edit { it[Keys.PRED_MODEL] = model }
    }

    suspend fun setThresholds(fresh: Double, decreasing: Double, nearLimit: Double) {
        context.dataStore.edit {
            it[Keys.FRESH_THRESH] = fresh
            it[Keys.DEC_THRESH] = decreasing
            it[Keys.NEAR_THRESH] = nearLimit
        }
    }
}
