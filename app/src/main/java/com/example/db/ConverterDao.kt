package com.example.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ConverterDao {
    // --- Conversion History ---
    @Query("SELECT * FROM conversion_history ORDER BY timestamp DESC")
    fun getHistoryFlow(): Flow<List<ConversionRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(record: ConversionRecord)

    @Query("DELETE FROM conversion_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM conversion_history")
    suspend fun clearHistory()

    // --- Offline Currency Rates ---
    @Query("SELECT * FROM offline_rates")
    suspend fun getAllOfflineRates(): List<OfflineRate>

    @Query("SELECT * FROM offline_rates")
    fun getAllOfflineRatesFlow(): Flow<List<OfflineRate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfflineRates(rates: List<OfflineRate>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOfflineRate(rate: OfflineRate)

    // --- Currency Alerts ---
    @Query("SELECT * FROM rate_alerts ORDER BY timestamp DESC")
    fun getAlertsFlow(): Flow<List<RateAlert>>

    @Query("SELECT * FROM rate_alerts WHERE isActive = 1")
    suspend fun getActiveAlerts(): List<RateAlert>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: RateAlert)

    @Query("UPDATE rate_alerts SET isActive = :isActive WHERE id = :id")
    suspend fun updateAlertStatus(id: Long, isActive: Boolean)

    @Query("DELETE FROM rate_alerts WHERE id = :id")
    suspend fun deleteAlertById(id: Long)

    // --- Custom Settings ---
    @Query("SELECT * FROM custom_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): CustomSetting?

    @Query("SELECT * FROM custom_settings")
    fun getSettingsFlow(): Flow<List<CustomSetting>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetting(setting: CustomSetting)
}
