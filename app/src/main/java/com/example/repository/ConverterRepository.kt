package com.example.repository

import android.content.Context
import androidx.core.app.NotificationCompat
import android.app.NotificationManager
import android.app.NotificationChannel
import android.os.Build
import com.example.db.ConverterDao
import com.example.db.ConversionRecord
import com.example.db.OfflineRate
import com.example.db.RateAlert
import com.example.db.CustomSetting
import com.example.api.GeminiClient
import com.example.api.GenerateContentRequest
import com.example.api.Content
import com.example.api.Part
import com.example.api.GenerationConfig
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class ConverterRepository(
    private val context: Context,
    private val converterDao: ConverterDao
) {
    // Flows exposed to ViewModel
    val historyFlow: Flow<List<ConversionRecord>> = converterDao.getHistoryFlow()
    val offlineRatesFlow: Flow<List<OfflineRate>> = converterDao.getAllOfflineRatesFlow()
    val alertsFlow: Flow<List<RateAlert>> = converterDao.getAlertsFlow()
    val settingsFlow: Flow<List<CustomSetting>> = converterDao.getSettingsFlow()

    // Base fallback rates relative to USD (1 USD = X Currency)
    val fallbackRates = mapOf(
        "USD" to 1.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "JPY" to 155.0,
        "CHF" to 0.90,
        "CAD" to 1.36,
        "AUD" to 1.50,
        "MXN" to 16.70,
        "CNY" to 7.24,
        "INR" to 83.30,
        "BRL" to 5.15,
        "SGD" to 1.35
    )

    // Unit factors relative to base unit
    private val lengthFactors = mapOf(
        "m" to 1.0,
        "km" to 1000.0,
        "cm" to 0.01,
        "mm" to 0.001,
        "mi" to 1609.344,
        "yd" to 0.9144,
        "ft" to 0.3048,
        "in" to 0.0254
    )

    private val weightFactors = mapOf(
        "kg" to 1.0,
        "g" to 0.001,
        "mg" to 0.000001,
        "t" to 1000.0,
        "lbs" to 0.45359237,
        "oz" to 0.02834952
    )

    private val volumeFactors = mapOf(
        "L" to 1.0,
        "mL" to 0.001,
        "gal" to 3.78541,
        "qt" to 0.946353,
        "cup" to 0.236588,
        "fl oz" to 0.0295735
    )

    private val speedFactors = mapOf(
        "m/s" to 1.0,
        "km/h" to 0.27777778,
        "mph" to 0.44704,
        "kt" to 0.51444444
    )

    suspend fun getCurrencyRatesMap(): Map<String, Double> {
        val dbRates = converterDao.getAllOfflineRates()
        if (dbRates.isEmpty()) {
            // Seed base fallback rates
            val initList = fallbackRates.map { OfflineRate(it.key, it.value) }
            converterDao.insertOfflineRates(initList)
            return fallbackRates
        }
        return dbRates.associate { it.currency to it.rateToUsd }
    }

    /**
     * Call Gemini API to sync exchange rates, falls back to offline DB.
     */
    suspend fun syncRatesFromGemini(): Boolean = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        // If API Key is default or missing, return false, relying on local offline mode
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext false
        }

        val prompt = """
            Strictly return a JSON object containing currency exchange rates relative to USD (where 1 USD is the base). 
            Limit rates to exactly these keys: EUR, GBP, JPY, CAD, CHF, AUD, MXN, CNY, INR, BRL, SGD, USD. 
            Example format of output:
            {
              "rates": {
                "USD": 1.0,
                "EUR": 0.92,
                "GBP": 0.78,
                "JPY": 154.50,
                "CAD": 1.37,
                "CHF": 0.91,
                "AUD": 1.51,
                "MXN": 16.90,
                "CNY": 7.24,
                "INR": 83.50,
                "BRL": 5.12,
                "SGD": 1.36
              }
            }
            Do not include any Markdown tags, backticks, or other explanatory text. Return only valid parseable JSON.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2
            )
        )

        try {
            val response = GeminiClient.apiService.generateContent(apiKey, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (text != null) {
                val parsed = GeminiClient.parseRates(text)
                if (parsed != null && parsed.rates.isNotEmpty()) {
                    val dbEntities = parsed.rates.map { OfflineRate(it.key, it.value) }
                    converterDao.insertOfflineRates(dbEntities)
                    
                    // Trigger alert checking
                    checkAlertsWithRates(parsed.rates)
                    return@withContext true
                }
            }
            false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Checks if any alerts are triggered and pushes a local alert notification.
     */
    private suspend fun checkAlertsWithRates(currentRates: Map<String, Double>) {
        val alerts = converterDao.getActiveAlerts()
        for (alert in alerts) {
            val fromRate = currentRates[alert.fromCurrency] ?: fallbackRates[alert.fromCurrency] ?: 1.0
            val toRate = currentRates[alert.toCurrency] ?: fallbackRates[alert.toCurrency] ?: 1.0
            
            // Calculate cross exchange rate: 1 FromCurrency = X ToCurrency
            // USD relative: 1 USD = fromRate From, 1 USD = toRate To.
            // So: 1 From = (toRate / fromRate) To
            val calculatedRate = toRate / fromRate
            
            val isTriggered = if (alert.isAbove) {
                calculatedRate >= alert.targetRate
            } else {
                calculatedRate <= alert.targetRate
            }

            if (isTriggered) {
                pushNotification(alert, calculatedRate)
                // Mark alert as inactive so it doesn't trigger repeatedly
                converterDao.updateAlertStatus(alert.id, false)
            }
        }
    }

    fun pushCustomNotification(title: String, message: String) {
        val channelId = "rate_alerts_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Avvisi di Cambio",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifiche push istantanee per avvisi di variazione valuta"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }

    private fun pushNotification(alert: RateAlert, currentRate: Double) {
        val directionText = if (alert.isAbove) "salito sopra" else "sceso sotto"
        val formattedRate = String.format("%.4f", currentRate)
        val formattedTarget = String.format("%.4f", alert.targetRate)
        
        pushCustomNotification(
            title = "Allerta Cambio Valuta Triggered! 🚨",
            message = "Il tasso 1 ${alert.fromCurrency} -> ${alert.toCurrency} è $directionText $formattedTarget (Attuale: $formattedRate)"
        )
    }

    // --- Core Conversions Engine ---
    suspend fun convert(
        category: String,
        fromUnit: String,
        toUnit: String,
        value: Double,
        saveToHistory: Boolean = true
    ): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0

        val convertedValue = when (category) {
            "Currency" -> {
                val rates = getCurrencyRatesMap()
                val fromRateToUsd = rates[fromUnit] ?: fallbackRates[fromUnit] ?: 1.0
                val toRateToUsd = rates[toUnit] ?: fallbackRates[toUnit] ?: 1.0
                // 1 USD = fromRateToUsd (e.g. 1 USD = 0.92 EUR)
                // => converted to USD: value / fromRateToUsd
                // => converted to target currency: (value / fromRateToUsd) * toRateToUsd
                (value / fromRateToUsd) * toRateToUsd
            }
            "Length" -> {
                val fromFactor = lengthFactors[fromUnit] ?: 1.0
                val toFactor = lengthFactors[toUnit] ?: 1.0
                // Convert to base (meter), then to targets
                val valueInMeters = value * fromFactor
                valueInMeters / toFactor
            }
            "Weight" -> {
                val fromFactor = weightFactors[fromUnit] ?: 1.0
                val toFactor = weightFactors[toUnit] ?: 1.0
                val valueInKg = value * fromFactor
                valueInKg / toFactor
            }
            "Temperature" -> {
                convertTemperature(fromUnit, toUnit, value)
            }
            "Volume" -> {
                val fromFactor = volumeFactors[fromUnit] ?: 1.0
                val toFactor = volumeFactors[toUnit] ?: 1.0
                val valueInLiters = value * fromFactor
                valueInLiters / toFactor
            }
            "Speed" -> {
                val fromFactor = speedFactors[fromUnit] ?: 1.0
                val toFactor = speedFactors[toUnit] ?: 1.0
                val valueInMs = value * fromFactor
                valueInMs / toFactor
            }
            else -> value
        }

        if (saveToHistory) {
            // Write record asynchronously to history log DB
            withContext(Dispatchers.IO) {
                converterDao.insertHistory(
                    ConversionRecord(
                        category = category,
                        fromUnit = fromUnit,
                        toUnit = toUnit,
                        fromValue = value,
                        toValue = convertedValue
                    )
                )
            }
        }

        return convertedValue
    }

    private fun convertTemperature(from: String, to: String, value: Double): Double {
        if (from == to) return value
        // Standardize to Celsius first
        val celsius = when (from) {
            "°C" -> value
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        // Celsius to Target
        return when (to) {
            "°C" -> celsius
            "°F" -> (celsius * 9.0 / 5.0) + 32.0
            "K" -> celsius + 273.15
            else -> celsius
        }
    }

    // --- DAO CRUD wrappers ---
    suspend fun insertHistoryRecord(record: ConversionRecord) = withContext(Dispatchers.IO) {
        converterDao.insertHistory(record)
    }

    suspend fun deleteHistoryRecord(id: Long) = withContext(Dispatchers.IO) {
        converterDao.deleteHistoryById(id)
    }

    suspend fun clearHistoryLogs() = withContext(Dispatchers.IO) {
        converterDao.clearHistory()
    }

    suspend fun insertRateAlert(alert: RateAlert) = withContext(Dispatchers.IO) {
        converterDao.insertAlert(alert)
        // Instantly run a preview check
        val rates = getCurrencyRatesMap()
        checkAlertsWithRates(rates)
    }

    suspend fun deleteRateAlert(id: Long) = withContext(Dispatchers.IO) {
        converterDao.deleteAlertById(id)
    }

    suspend fun updateRateAlertIsActive(id: Long, isActive: Boolean) = withContext(Dispatchers.IO) {
        converterDao.updateAlertStatus(id, isActive)
    }

    suspend fun saveCustomPreference(key: String, value: String) = withContext(Dispatchers.IO) {
        converterDao.insertSetting(CustomSetting(key, value))
    }

    suspend fun getCustomPreference(key: String): String? = withContext(Dispatchers.IO) {
        converterDao.getSetting(key)?.value
    }
}
