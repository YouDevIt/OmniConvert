package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.db.RateAlert
import com.example.viewmodel.ConverterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    viewModel: ConverterViewModel,
    modifier: Modifier = Modifier
) {
    val activeAlerts by viewModel.activeAlerts.collectAsState()
    val currencyUnits = viewModel.categoryUnits["Currency"] ?: listOf("EUR", "USD")

    var fromCur by remember { mutableStateOf("EUR") }
    var toCur by remember { mutableStateOf("USD") }
    var targetRateStr by remember { mutableStateOf("1.10") }
    var isAbove by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Alert Creator Form ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Nuova Allerta di Cambio 🚨",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                // Row for Currencies Selectors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // From
                    var showFromMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { showFromMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(fromCur)
                        }
                        DropdownMenu(expanded = showFromMenu, onDismissRequest = { showFromMenu = false }) {
                            currencyUnits.forEach { c ->
                                DropdownMenuItem(text = { Text(c) }, onClick = { fromCur = c; showFromMenu = false })
                            }
                        }
                    }

                    Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)

                    // To
                    var showToMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { showToMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(toCur)
                        }
                        DropdownMenu(expanded = showToMenu, onDismissRequest = { showToMenu = false }) {
                            currencyUnits.forEach { c ->
                                DropdownMenuItem(text = { Text(c) }, onClick = { toCur = c; showToMenu = false })
                            }
                        }
                    }
                }

                // Threshold direction (Above or Below)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilterChip(
                        selected = isAbove,
                        onClick = { isAbove = true },
                        leadingIcon = { Icon(Icons.Filled.TrendingUp, contentDescription = null) },
                        label = { Text("Se sale sopra") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isAbove,
                        onClick = { isAbove = false },
                        leadingIcon = { Icon(Icons.Filled.TrendingDown, contentDescription = null) },
                        label = { Text("Se scende sotto") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Target threshold numeric field
                OutlinedTextField(
                    value = targetRateStr,
                    onValueChange = { targetRateStr = it },
                    label = { Text("Tasso di Cambio Bersaglio") },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_rate_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = {
                        val dVal = targetRateStr.toDoubleOrNull() ?: 0.0
                        if (dVal > 0) {
                            viewModel.createRateAlert(fromCur, toCur, dVal, isAbove)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_alert_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salva Allerta Attiva", fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- 2. Active Alerts List ---
        Text(
            text = "Allerte Attive Configurate (${activeAlerts.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (activeAlerts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    Text(
                        "Nessun avviso di cambio attivo.",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Crea un avviso in alto. Verrai notificato non appena i tassi di Gemini intercettano il target.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(activeAlerts) { alert ->
                    AlertItemRow(alert = alert, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun AlertItemRow(
    alert: RateAlert,
    viewModel: ConverterViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("alert_row_${alert.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (alert.isAbove) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                        contentDescription = null,
                        tint = if (alert.isActive) MaterialTheme.colorScheme.primary else Color.Gray,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "1 ${alert.fromCurrency} ➡️ ${alert.toCurrency}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                IconButton(
                    onClick = { viewModel.deleteAlert(alert.id) },
                    modifier = Modifier.size(28.dp).testTag("delete_alert_btn_${alert.id}")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Elimina", tint = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Trigger: ${if (alert.isAbove) "Salita sopra" else "Discesa sotto"} tassi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Valore target: ${String.format("%.4f", alert.targetRate)}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (alert.isActive) {
                        Button(
                            onClick = { viewModel.simulateAlertTrigger(alert) },
                            modifier = Modifier.testTag("simulate_alert_btn_${alert.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Simula Ora", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Gray.copy(alpha = 0.3f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("TRIGGERATO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}
