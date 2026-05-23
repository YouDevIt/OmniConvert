package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.ConverterViewModel
import com.example.viewmodel.SyncStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizerScreen(
    viewModel: ConverterViewModel,
    modifier: Modifier = Modifier
) {
    val favorites by viewModel.favoriteConversions.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val exchangeRates by viewModel.exchangeRates.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Header Panel with Gemini Sync ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tassi di Cambio Online 🌐",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sincronizza in tempo reale con l'IA di Gemini. Funziona offline per le conversioni essenziali.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { viewModel.syncExchangeRates() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("sync_rates_button")
                ) {
                    if (syncStatus is SyncStatus.Syncing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Sync, contentDescription = "Aggiorna", modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aggiorna", fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- Status Notices ---
        syncStatus.let { status ->
            if (status is SyncStatus.Success) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Success", tint = Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = status.message, color = Color(0xFF2E7D32), fontSize = 13.sp)
                    }
                }
            } else if (status is SyncStatus.Error) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = "Error", tint = Color(0xFFC62828))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = status.error, color = Color(0xFFC62828), fontSize = 13.sp)
                    }
                }
            }
        }

        // --- Pin feed Grid title ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Consultazione Rapida Personalizzata 📌",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            IconButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_custom_favorite_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Aggiungi", tint = MaterialTheme.colorScheme.primary)
            }
        }

        if (favorites.isEmpty()) {
            // Empty view layout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    Text(
                        "Nessuna conversione rapida appuntata.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        "Usa l'icona Cuore (Favorito) o il pulsante '+' per configurare tassi ad accesso immediato.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        } else {
            // Cards flow
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favorites) { pair ->
                    QuickConsultationCard(
                        from = pair.first,
                        to = pair.second,
                        viewModel = viewModel,
                        rates = exchangeRates
                    )
                }
            }
        }
    }

    // Modal dialog to quickly pair and add favorites
    if (showAddDialog) {
        var selectedCatInDialog by remember { mutableStateOf("Currency") }
        val categoryList = viewModel.categories
        val units = viewModel.categoryUnits[selectedCatInDialog] ?: emptyList()
        var u1 by remember { mutableStateOf(units.firstOrNull() ?: "") }
        var u2 by remember { mutableStateOf(units.getOrNull(1) ?: units.firstOrNull() ?: "") }

        @OptIn(ExperimentalLayoutApi::class)
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Aggiungi Scorciatoia", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Scegli categoria e unità da appuntare in Home:")
                    
                    // Category Picker
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categoryList.forEach { c ->
                            FilterChip(
                                selected = (selectedCatInDialog == c),
                                onClick = {
                                    selectedCatInDialog = c
                                    val newUnits = viewModel.categoryUnits[c] ?: emptyList()
                                    u1 = newUnits.firstOrNull() ?: ""
                                    u2 = newUnits.getOrNull(1) ?: newUnits.firstOrNull() ?: ""
                                },
                                label = { Text(translateCategoryChip(c)) }
                            )
                        }
                    }

                    // Unit Selection Menu Rows
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        var m1Expanded by remember { mutableStateOf(false) }
                        var m2Expanded by remember { mutableStateOf(false) }

                        // From Dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { m1Expanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(u1)
                            }
                            DropdownMenu(expanded = m1Expanded, onDismissRequest = { m1Expanded = false }) {
                                units.forEach { u ->
                                    DropdownMenuItem(text = { Text(u) }, onClick = { u1 = u; m1Expanded = false })
                                }
                            }
                        }

                        // To Dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { m2Expanded = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(u2)
                            }
                            DropdownMenu(expanded = m2Expanded, onDismissRequest = { m2Expanded = false }) {
                                units.forEach { u ->
                                    DropdownMenuItem(text = { Text(u) }, onClick = { u2 = u; m2Expanded = false })
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (u1.isNotEmpty() && u2.isNotEmpty()) {
                            viewModel.toggleFavorite(u1, u2)
                        }
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("confirm_shortcut_dialog")
                ) {
                    Text("Salva")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
fun QuickConsultationCard(
    from: String,
    to: String,
    viewModel: ConverterViewModel,
    rates: Map<String, Double>
) {
    // Dynamic single-unit conversions look super professional!
    // Shows what 1 unit of "from" parses to "to"
    var resultText by remember { mutableStateOf("---") }

    LaunchedEffect(rates, from, to) {
        val converted = viewModel.categoryUnits.keys.firstNotNullOfOrNull { cat ->
            val uList = viewModel.categoryUnits[cat]
            if (uList != null && uList.contains(from) && uList.contains(to)) {
                // Perform conversion calculation using repo offline rules
                val category = cat
                val sampleValue = 1.0
                val output = when (category) {
                    "Currency" -> {
                        val fallback = mapOf(
                            "USD" to 1.0, "EUR" to 0.92, "GBP" to 0.79, "JPY" to 155.0,
                            "CHF" to 0.90, "CAD" to 1.36, "AUD" to 1.50, "MXN" to 16.70,
                            "CNY" to 7.24, "INR" to 83.30, "BRL" to 5.15, "SGD" to 1.35
                        )
                        val fromRateToUsd = rates[from] ?: fallback[from] ?: 1.0
                        val toRateToUsd = rates[to] ?: fallback[to] ?: 1.0
                        (sampleValue / fromRateToUsd) * toRateToUsd
                    }
                    "Length" -> {
                        val mFactors = mapOf("m" to 1.0, "km" to 1000.0, "cm" to 0.01, "mm" to 0.001, "mi" to 1609.344, "yd" to 0.9144, "ft" to 0.3048, "in" to 0.0254)
                        val valueInMeters = sampleValue * (mFactors[from] ?: 1.0)
                        valueInMeters / (mFactors[to] ?: 1.0)
                    }
                    "Weight" -> {
                        val mFactors = mapOf("kg" to 1.0, "g" to 0.001, "mg" to 0.000001, "t" to 1000.0, "lbs" to 0.45359237, "oz" to 0.02834952)
                        val valueInKg = sampleValue * (mFactors[from] ?: 1.0)
                        valueInKg / (mFactors[to] ?: 1.0)
                    }
                    "Temperature" -> {
                        if (from == to) sampleValue
                        else {
                            val celsius = when (from) {
                                "°C" -> sampleValue
                                "°F" -> (sampleValue - 32.0) * 5.0 / 9.0
                                "K" -> sampleValue - 273.15
                                else -> sampleValue
                            }
                            when (to) {
                                "°C" -> celsius
                                "°F" -> (celsius * 9.0 / 5.0) + 32.0
                                "K" -> celsius + 273.15
                                else -> celsius
                            }
                        }
                    }
                    "Volume" -> {
                        val mFactors = mapOf("L" to 1.0, "mL" to 0.001, "gal" to 3.78541, "qt" to 0.946353, "cup" to 0.236588, "fl oz" to 0.0295735)
                        val valueInLiters = sampleValue * (mFactors[from] ?: 1.0)
                        valueInLiters / (mFactors[to] ?: 1.0)
                    }
                    "Speed" -> {
                        val mFactors = mapOf("m/s" to 1.0, "km/h" to 0.27777778, "mph" to 0.44704, "kt" to 0.51444444)
                        val valueInMs = sampleValue * (mFactors[from] ?: 1.0)
                        valueInMs / (mFactors[to] ?: 1.0)
                    }
                    else -> 1.0
                }
                output
            } else null
        }
        resultText = if (converted != null) String.format("%.4f", converted) else "---"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // Fast load this conversion onto the main conversion screen
                val cat = viewModel.categoryUnits.keys.firstNotNullOfOrNull { c ->
                    val units = viewModel.categoryUnits[c]
                    if (units != null && units.contains(from) && units.contains(to)) c else null
                }
                if (cat != null) {
                    viewModel.selectCategory(cat)
                    viewModel.setFromUnit(from)
                    viewModel.setToUnit(to)
                }
            }
            .testTag("fav_card_${from}_${to}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$from ➡️ $to",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                IconButton(
                    onClick = { viewModel.toggleFavorite(from, to) },
                    modifier = Modifier.size(24.dp).testTag("delete_shortcut_${from}_${to}")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Delete", modifier = Modifier.size(16.dp), tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tasso Equivalente:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            Text(
                text = "1 $from = $resultText $to",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun translateCategoryChip(cat: String) = when (cat) {
    "Currency" -> "Valute"
    "Length" -> "Lunghezza"
    "Weight" -> "Peso"
    "Temperature" -> "Temp."
    "Volume" -> "Volume"
    "Speed" -> "Velocità"
    else -> cat
}
