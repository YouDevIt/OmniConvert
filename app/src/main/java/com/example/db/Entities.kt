package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_history")
data class ConversionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String, // Currency, Length, Weight, Temperature, Volume, Speed
    val fromUnit: String,
    val toUnit: String,
    val fromValue: Double,
    val toValue: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_rates")
data class OfflineRate(
    @PrimaryKey val currency: String, // e.g. "EUR", "GBP", "USD", etc.
    val rateToUsd: Double,           // 1 USD = rateToUsd units of this currency (or relative rate)
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "rate_alerts")
data class RateAlert(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fromCurrency: String,
    val toCurrency: String,
    val targetRate: Double,
    val isAbove: Boolean, // True if alert triggers when rate goes above target, False if below
    val isActive: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_settings")
data class CustomSetting(
    @PrimaryKey val key: String,
    val value: String
)
