package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.ConversionRecord
import com.example.db.RateAlert
import com.example.repository.ConverterRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SyncStatus {
    object Idle : SyncStatus
    object Syncing : SyncStatus
    data class Success(val message: String) : SyncStatus
    data class Error(val error: String) : SyncStatus
}

class ConverterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ConverterRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ConverterRepository(application, database.converterDao())
    }

    // List of Categories
    val categories = listOf("Currency", "Length", "Weight", "Temperature", "Volume", "Speed")

    // Default Units map
    val categoryUnits = mapOf(
        "Currency" to listOf("EUR", "USD", "GBP", "JPY", "CHF", "CAD", "AUD", "MXN", "CNY", "INR", "BRL", "SGD"),
        "Length" to listOf("m", "km", "cm", "mm", "mi", "yd", "ft", "in"),
        "Weight" to listOf("kg", "g", "mg", "t", "lbs", "oz"),
        "Temperature" to listOf("°C", "°F", "K"),
        "Volume" to listOf("L", "mL", "gal", "qt", "cup", "fl oz"),
        "Speed" to listOf("m/s", "km/h", "mph", "kt")
    )

    // Current State for active sheet in converter
    private val _selectedCategory = MutableStateFlow("Currency")
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _fromUnit = MutableStateFlow("EUR")
    val fromUnit = _fromUnit.asStateFlow()

    private val _toUnit = MutableStateFlow("USD")
    val toUnit = _toUnit.asStateFlow()

    private val _inputValue = MutableStateFlow("1")
    val inputValue = _inputValue.asStateFlow()

    private val _outputValue = MutableStateFlow(0.0)
    val outputValue = _outputValue.asStateFlow()

    // Realtime Exchange rates map
    private val _exchangeRates = MutableStateFlow<Map<String, Double>>(emptyMap())
    val exchangeRates = _exchangeRates.asStateFlow()

    // Sync state
    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus = _syncStatus.asStateFlow()

    // Wear OS Smartwatch Synchronization Status (Simulated)
    private val _isSmartwatchSynced = MutableStateFlow(true)
    val isSmartwatchSynced = _isSmartwatchSynced.asStateFlow()

    private val _smartwatchSyncProgress = MutableStateFlow(100f) // percent
    val smartwatchSyncProgress = _smartwatchSyncProgress.asStateFlow()

    // Lists from DB Flows
    val historyLogs: StateFlow<List<ConversionRecord>> = repository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAlerts: StateFlow<List<RateAlert>> = repository.alertsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Customizable User Favorites (stored in SQLite preferences key-value)
    private val _favoriteConversions = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val favoriteConversions = _favoriteConversions.asStateFlow()

    init {
        // Load initial favorites and rates
        viewModelScope.launch {
            _exchangeRates.value = repository.getCurrencyRatesMap()
            loadFavorites()
            recalculate()
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        val units = categoryUnits[category] ?: emptyList()
        if (units.isNotEmpty()) {
            _fromUnit.value = units[0]
            _toUnit.value = if (units.size > 1) units[1] else units[0]
        }
        recalculate()
    }

    fun setFromUnit(unit: String) {
        _fromUnit.value = unit
        recalculate()
    }

    fun setToUnit(unit: String) {
        _toUnit.value = unit
        recalculate()
    }

    fun updateInputValue(value: String) {
        _inputValue.value = value
        recalculate()
    }

    fun swapUnits() {
        val temp = _fromUnit.value
        _fromUnit.value = _toUnit.value
        _toUnit.value = temp
        recalculate()
    }

    fun recalculate() {
        viewModelScope.launch {
            val dValue = _inputValue.value.toDoubleOrNull() ?: 0.0
            _outputValue.value = repository.convert(
                category = _selectedCategory.value,
                fromUnit = _fromUnit.value,
                toUnit = _toUnit.value,
                value = dValue,
                saveToHistory = false // Only save manually or upon specific trigger
            )
        }
    }

    fun saveCurrentConversionToHistory() {
        viewModelScope.launch {
            val dValue = _inputValue.value.toDoubleOrNull() ?: 0.0
            if (dValue > 0) {
                repository.convert(
                    category = _selectedCategory.value,
                    fromUnit = _fromUnit.value,
                    toUnit = _toUnit.value,
                    value = dValue,
                    saveToHistory = true
                )
            }
        }
    }

    // --- Currency rates sync ---
    fun syncExchangeRates() {
        viewModelScope.launch {
            _syncStatus.value = SyncStatus.Syncing
            val success = repository.syncRatesFromGemini()
            if (success) {
                _exchangeRates.value = repository.getCurrencyRatesMap()
                _syncStatus.value = SyncStatus.Success("Tassi di cambio aggiornati in tempo reale con Gemini! 🚀")
                recalculate()
                // Auto sync Wear OS as well
                syncWithSmartwatch()
            } else {
                _syncStatus.value = SyncStatus.Error("Impossibile contattare server. Attivata modalità Offline.")
            }
        }
    }

    fun clearSyncStatus() {
        _syncStatus.value = SyncStatus.Idle
    }

    // --- History Control ---
    fun deleteHistoryRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryRecord(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistoryLogs()
        }
    }

    // --- Alerts management ---
    fun createRateAlert(fromCur: String, toCur: String, target: Double, isAbove: Boolean) {
        viewModelScope.launch {
            val newAlert = RateAlert(
                fromCurrency = fromCur,
                toCurrency = toCur,
                targetRate = target,
                isAbove = isAbove,
                isActive = true
            )
            repository.insertRateAlert(newAlert)
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch {
            repository.deleteRateAlert(id)
        }
    }

    fun toggleAlertStatus(id: Long, isActive: Boolean) {
        viewModelScope.launch {
            repository.updateRateAlertIsActive(id, isActive)
        }
    }

    /**
     * For interactive simulation: Instantly trigger an alert to demonstrate push notifications!
     */
    fun simulateAlertTrigger(alert: RateAlert) {
        viewModelScope.launch {
            // Push simulated system notification
            val direction = if (alert.isAbove) "superato al rialzo" else "superato al ribasso"
            repository.pushCustomNotification(
                title = "Notifica Cambio: ${alert.fromCurrency} -> ${alert.toCurrency} 🚨",
                message = "Il target di ${String.format("%.4f", alert.targetRate)} è stato $direction! (Simulazione Offline)"
            )
            repository.updateRateAlertIsActive(alert.id, false)
        }
    }

    // --- Smartwatch Sync (Simulation) ---
    fun syncWithSmartwatch() {
        viewModelScope.launch {
            _isSmartwatchSynced.value = false
            _smartwatchSyncProgress.value = 0f
            // Smooth progress incremental simulation
            for (i in 1..10) {
                kotlinx.coroutines.delay(150)
                _smartwatchSyncProgress.value = (i * 10).toFloat()
            }
            _isSmartwatchSynced.value = true
            repository.pushCustomNotification(
                title = "Wear OS Smartwatch Sincronizzato ⌚",
                message = "Tutti i tassi di cambio e le preferenze rapide sono stati inviati al tuo smartwatch."
            )
        }
    }

    // --- Customizable Quick reference favorites ---
    private suspend fun loadFavorites() {
        val favsStr = repository.getCustomPreference("pinned_favorites") ?: "EUR-USD,kg-lbs,m-ft"
        _favoriteConversions.value = favsStr.split(",").filter { it.contains("-") }.map {
            val parts = it.split("-")
            parts[0] to parts[1]
        }
    }

    fun toggleFavorite(from: String, to: String) {
        viewModelScope.launch {
            val current = _favoriteConversions.value.toMutableList()
            val pair = from to to
            if (current.contains(pair)) {
                current.remove(pair)
            } else {
                current.add(pair)
            }
            _favoriteConversions.value = current
            val savedString = current.joinToString(",") { "${it.first}-${it.second}" }
            repository.saveCustomPreference("pinned_favorites", savedString)
            
            // Sync with widget automatically when favorites change
            syncWithSmartwatch()
        }
    }

    fun isFavorite(from: String, to: String): Boolean {
        return _favoriteConversions.value.contains(from to to)
    }
}
