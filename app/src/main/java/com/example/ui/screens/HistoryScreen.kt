package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.ConversionRecord
import com.example.viewmodel.ConverterViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: ConverterViewModel,
    modifier: Modifier = Modifier
) {
    val historyLogs by viewModel.historyLogs.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

    val filteredLogs = historyLogs.filter { log ->
        val matchesQuery = log.fromUnit.contains(searchQuery, ignoreCase = true) ||
                log.toUnit.contains(searchQuery, ignoreCase = true) ||
                translateCategoryLabel(log.category).contains(searchQuery, ignoreCase = true)
        
        val matchesFilter = selectedCategoryFilter == null || log.category == selectedCategoryFilter
        matchesQuery && matchesFilter
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- Search bar & Wipe All Control ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Cerca in cronologia...") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_search_input"),
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Clear, contentDescription = null)
                        }
                    }
                }
            )

            // Clear database history log trigger
            IconButton(
                onClick = { viewModel.clearAllHistory() },
                modifier = Modifier
                    .testTag("clear_history_btn")
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f))
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = "Pulisci tutto",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        // --- Category Filters Chips ---
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            viewModel.categories.forEach { cat ->
                val active = selectedCategoryFilter == cat
                FilterChip(
                    selected = active,
                    onClick = {
                        selectedCategoryFilter = if (active) null else cat
                    },
                    label = { Text(translateCategoryLabel(cat)) }
                )
            }
        }

        // --- History List Feed ---
        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Filled.HistoryToggleOff,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    Text(
                        "Nessuna conversione trovata.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        "Le conversioni salvate compariranno qui in ordine cronologico.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredLogs) { log ->
                    HistoryItemRow(log = log, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun HistoryItemRow(
    log: ConversionRecord,
    viewModel: ConverterViewModel
) {
    val dateString = remember(log.timestamp) {
        val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        formatter.format(Date(log.timestamp))
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("history_row_${log.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = getHistoryIcon(log.category),
                        contentDescription = log.category,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = translateCategoryLabel(log.category),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${String.format("%.4f", log.fromValue)} ${log.fromUnit}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Icon(
                        Icons.Filled.ArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "${String.format("%.4f", log.toValue)} ${log.toUnit}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Quick Delete option
            IconButton(
                onClick = { viewModel.deleteHistoryRecord(log.id) },
                modifier = Modifier.testTag("delete_history_btn_${log.id}")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Elimina", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }
        }
    }
}

private fun getHistoryIcon(cat: String) = when (cat) {
    "Currency" -> Icons.Default.Paid
    "Length" -> Icons.Default.Straighten
    "Weight" -> Icons.Default.Scale
    "Temperature" -> Icons.Default.Thermostat
    "Volume" -> Icons.Default.WaterDrop
    "Speed" -> Icons.Default.Speed
    else -> Icons.Default.Compare
}

private fun translateCategoryLabel(cat: String) = when (cat) {
    "Currency" -> "Valuta"
    "Length" -> "Lunghezza"
    "Weight" -> "Peso"
    "Temperature" -> "Temperatura"
    "Volume" -> "Volume"
    "Speed" -> "Velocità"
    else -> cat
}
