package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.ConverterViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainConverterScreen(
    viewModel: ConverterViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val fromUnit by viewModel.fromUnit.collectAsState()
    val toUnit by viewModel.toUnit.collectAsState()
    val inputValue by viewModel.inputValue.collectAsState()
    val outputValue by viewModel.outputValue.collectAsState()

    val focusManager = LocalFocusManager.current
    val isFav = viewModel.isFavorite(fromUnit, toUnit)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- 1. Category Selector Ribbon (High Density Accent) ---
        Text(
            text = "Scegli Categoria",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            viewModel.categories.forEach { cat ->
                val active = (selectedCategory == cat)
                val bg = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                val fg = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                val borderStroke = if (active) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .then(if (borderStroke != null) Modifier.border(borderStroke, RoundedCornerShape(12.dp)) else Modifier)
                        .clickable { viewModel.selectCategory(cat) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = getCategoryIcon(cat),
                            contentDescription = cat,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = translateCategory(cat),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = fg,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // --- 2. Primary High-Density Converter Card ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header of Card with Pin Favorite
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Configurazione",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "LIVE",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.toggleFavorite(fromUnit, toUnit) },
                        modifier = Modifier.testTag("favorite_button").size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Pin Favorite",
                            tint = if (isFav) Color.Red else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // FROM CONTAINER (Purple Hue Light Container)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DA: ${fromUnit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            
                            // Drop-down selector
                            var showFromMenu by remember { mutableStateOf(false) }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clickable { showFromMenu = true }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = fromUnit,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                DropdownMenu(expanded = showFromMenu, onDismissRequest = { showFromMenu = false }) {
                                    viewModel.categoryUnits[selectedCategory]?.forEach { u ->
                                        DropdownMenuItem(
                                            text = { Text(u) },
                                            onClick = {
                                                viewModel.setFromUnit(u)
                                                showFromMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Completely borderless numerical input
                            TextField(
                                value = inputValue,
                                onValueChange = { viewModel.updateInputValue(it) },
                                placeholder = { Text("0.0") },
                                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_value_field")
                            )
                        }

                        // Circular design Emoji representation
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = getCategoryEmoji(selectedCategory),
                                fontSize = 18.sp
                            )
                        }
                    }
                }

                // SWAP BUTTON SPLIT INTERSECTION
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = { viewModel.swapUnits() },
                        modifier = Modifier
                            .testTag("swap_button")
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = "Inverti unità",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // TO CONTAINER (Accent Lavender Color block)
                val outString = if (inputValue.toDoubleOrNull() == null) "---" else String.format("%.4f", outputValue)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "A: ${toUnit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            
                            // Drop-down selector
                            var showToMenu by remember { mutableStateOf(false) }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clickable { showToMenu = true }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = toUnit,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                DropdownMenu(expanded = showToMenu, onDismissRequest = { showToMenu = false }) {
                                    viewModel.categoryUnits[selectedCategory]?.forEach { u ->
                                        DropdownMenuItem(
                                            text = { Text(u) },
                                            onClick = {
                                                viewModel.setToUnit(u)
                                                showToMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Dynamic read-only results label
                            Text(
                                text = outString,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }

                        // Circular design Emoji representation
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = getCategoryEmoji(selectedCategory),
                                fontSize = 18.sp
                            )
                        }
                    }
                }

                // INTEGRATED CANVAS GRAPHIC BLOCK
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), thickness = 1.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val floatVal = inputValue.toDoubleOrNull()?.toFloat() ?: 0f
                    val outFloatVal = outputValue.toFloat()
                    when (selectedCategory) {
                        "Currency" -> CurrencyBarChart(floatVal, outFloatVal, fromUnit, toUnit)
                        "Length" -> SlidingTapeMeasure(floatVal)
                        "Weight" -> AsymmetricWeightBalance(floatVal, outFloatVal)
                        "Temperature" -> ThermometerVisualizer(floatVal, fromUnit)
                        "Volume" -> VolumeFlaskVisualizer(floatVal)
                        "Speed" -> SpeedometerVisualizer(floatVal)
                    }
                }

                // Action Save Button
                Button(
                    onClick = {
                        viewModel.saveCurrentConversionToHistory()
                        focusManager.clearFocus()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_history_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salva in cronologia", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==========================================
// CUSTOM INTUITIVE GRAPHICAL CONVERTERS
// ==========================================

@Composable
fun CurrencyBarChart(currVal: Float, outVal: Float, from: String, to: String) {
    val barColor = MaterialTheme.colorScheme.primary
    val outColor = MaterialTheme.colorScheme.tertiary
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 16.dp, bottom = 4.dp)
    ) {
        val width = size.width
        val height = size.height
        val maxVal = maxOf(currVal, outVal, 0.1f)
        
        // Draw Chart Base
        drawLine(
            color = Color.Gray.copy(alpha = 0.4f),
            start = Offset(0f, height - 20f),
            end = Offset(width, height - 20f),
            strokeWidth = 3f
        )

        // Bar 1 (From)
        val bar1Height = (currVal / maxVal) * (height - 40f)
        val barWidth = 60.dp.toPx()
        val spacing = 40.dp.toPx()

        drawRoundRect(
            color = barColor,
            topLeft = Offset((width / 2) - barWidth - spacing / 2, height - 20f - bar1Height),
            size = Size(barWidth, bar1Height),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Bar 2 (To)
        val bar2Height = (outVal / maxVal) * (height - 40f)
        drawRoundRect(
            color = outColor,
            topLeft = Offset((width / 2) + spacing / 2, height - 20f - bar2Height),
            size = Size(barWidth, bar2Height),
            cornerRadius = CornerRadius(10f, 10f)
        )
    }
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(from, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
        Text(to, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SlidingTapeMeasure(valToMeasure: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "MeasureAnimation")
    val shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(animation = tween(3000, easing = LinearEasing)),
        label = "TapeMeasureShift"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseLineY = h / 2f
        
        // Horizontal line of the ruler
        drawLine(
            color = Color.LightGray,
            start = Offset(0f, baseLineY),
            end = Offset(w, baseLineY),
            strokeWidth = 4f
        )

        // Graduations
        val step = 15f
        val offsetVal = (shift + valToMeasure * 5) % 100f
        var currentX = -offsetVal
        while (currentX < w) {
            if (currentX >= 0) {
                val isMajor = (currentX.toInt() % 3 == 0)
                val lineH = if (isMajor) 35f else 15f
                val strokeW = if (isMajor) 3f else 1.5f
                drawLine(
                    color = Color.DarkGray,
                    start = Offset(currentX, baseLineY),
                    end = Offset(currentX, baseLineY - lineH),
                    strokeWidth = strokeW
                )
            }
            currentX += step
        }

        // Center cursor reference
        val path = Path().apply {
            moveTo(w / 2, baseLineY)
            lineTo(w / 2 - 15f, baseLineY + 25f)
            lineTo(w / 2 + 15f, baseLineY + 25f)
            close()
        }
        drawPath(path, color = Color.Red)
    }
}

@Composable
fun AsymmetricWeightBalance(w1: Float, w2: Float) {
    // Weight Scales Graphic
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Draw Base Pivot Stand
        drawLine(Color.DarkGray, Offset(cx, cy), Offset(cx, h - 10f), strokeWidth = 8f)
        drawRoundRect(Color.DarkGray, Offset(cx - 30f, h - 20f), Size(60f, 15f), CornerRadius(4f, 4f))

        // Balance angle estimation
        val balanceFactor = if (w1 + w2 == 0f) 0f else (w1 - w2) / (w1 + w2)
        val angle = (balanceFactor * 18f).coerceIn(-18f, 18f) * (PI / 180f)

        val beamLength = w / 3.2f
        val leftTrayX = cx - beamLength * cos(angle).toFloat()
        val leftTrayY = cy - beamLength * sin(angle).toFloat()
        val rightTrayX = cx + beamLength * cos(angle).toFloat()
        val rightTrayY = cy + beamLength * sin(angle).toFloat()

        // Draw Tilt Balance bar
        drawLine(Color.Gray, Offset(leftTrayX, leftTrayY), Offset(rightTrayX, rightTrayY), strokeWidth = 5f)

        // Draw Scales Left and Right Platter
        drawLine(Color.LightGray, Offset(leftTrayX, leftTrayY), Offset(leftTrayX - 25f, leftTrayY + 30f), strokeWidth = 2.5f)
        drawLine(Color.LightGray, Offset(leftTrayX, leftTrayY), Offset(leftTrayX + 25f, leftTrayY + 30f), strokeWidth = 2.5f)
        drawRoundRect(Color.Gray, Offset(leftTrayX - 35f, leftTrayY + 30f), Size(70f, 8f), CornerRadius(3f, 3f))

        drawLine(Color.LightGray, Offset(rightTrayX, rightTrayY), Offset(rightTrayX - 25f, rightTrayY + 30f), strokeWidth = 2.5f)
        drawLine(Color.LightGray, Offset(rightTrayX, rightTrayY), Offset(rightTrayX + 25f, rightTrayY + 30f), strokeWidth = 2.5f)
        drawRoundRect(Color.Gray, Offset(rightTrayX - 35f, rightTrayY + 30f), Size(70f, 8f), CornerRadius(3f, 3f))
    }
}

@Composable
fun ThermometerVisualizer(temp: Float, unit: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2

        // Translate temperature to filling percentage 0 - 100
        val tempInC = when(unit) {
            "°C" -> temp
            "°F" -> (temp - 32f) * 5/9
            "K" -> temp - 273.15f
            else -> temp
        }
        val pct = ((tempInC + 20f) / 120f).coerceIn(0.04f, 0.95f)

        val thermoTop = h - 110f
        val thermoBottom = h - 20f
        val thermoH = thermoBottom - thermoTop

        // Thermometer envelope
        drawRoundRect(
            color = Color.LightGray.copy(alpha = 0.8f),
            topLeft = Offset(cx - 14f, thermoTop),
            size = Size(28f, thermoH),
            cornerRadius = CornerRadius(14f, 14f)
        )
        // Thermometer bulb at base
        drawCircle(
            color = Color.LightGray.copy(alpha = 0.8f),
            center = Offset(cx, thermoBottom),
            radius = 24f
        )

        // Thermometer fill (mercury)
        val fillH = thermoH * pct
        drawRoundRect(
            color = Color.Red,
            topLeft = Offset(cx - 8f, thermoBottom - fillH),
            size = Size(16f, fillH),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawCircle(
            color = Color.Red,
            center = Offset(cx, thermoBottom),
            radius = 18f
        )
    }
}

@Composable
fun VolumeFlaskVisualizer(volume: Float) {
    val levelPct = (volume / 100f).coerceIn(0.12f, 0.88f)
    val liquidColor = Color(0xFF00B4D8)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2

        // Beaker Outline Paths
        val leftWallX = cx - 45f
        val rightWallX = cx + 45f
        val bottomY = h - 15f
        val topY = h - 95f
        val capHeight = 15f

        // Fluid Level inside
        val fillLevelY = bottomY - (bottomY - topY) * levelPct

        // Draw Liquid
        val liquidPath = Path().apply {
            moveTo(leftWallX + 2f, bottomY - 2f)
            lineTo(rightWallX - 2f, bottomY - 2f)
            lineTo(rightWallX - 2f, fillLevelY)
            // Waves visual effect shape
            quadraticTo(cx, fillLevelY - 5f, leftWallX + 2f, fillLevelY)
            close()
        }
        drawPath(liquidPath, color = liquidColor.copy(alpha = 0.8f))

        // Draw Empty Beaker Frame
        drawRect(
            color = Color.Gray,
            topLeft = Offset(leftWallX, topY),
            size = Size(90f, bottomY - topY),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        // Beaker lips
        drawLine(Color.Gray, Offset(leftWallX - 10f, topY), Offset(rightWallX + 10f, topY), strokeWidth = 5f)

        // Beaker labels hash marks
        val step = (bottomY - topY) / 4f
        for (i in 1..3) {
            val hy = bottomY - step * i
            drawLine(
                color = Color.White.copy(alpha = 0.9f),
                start = Offset(rightWallX - 15f, hy),
                end = Offset(rightWallX - 3f, hy),
                strokeWidth = 3f
            )
        }
    }
}

@Composable
fun SpeedometerVisualizer(speed: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        val cy = h - 20f
        val r = h - 25f

        // Draw Arc gauge
        drawArc(
            color = Color.LightGray.copy(alpha = 0.7f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2, r * 2),
            style = Stroke(width = 10f, cap = StrokeCap.Round)
        )

        // Angle scale for speed values (input values scaled to max 120 approx)
        val angleDeg = (180f + (speed / 120f).coerceIn(0f, 1f) * 180f)
        val angleRad = angleDeg * (PI / 180f)

        // Draw Gauge ticks
         for (tick in 0..6) {
             val tickAngle = (180f + tick * 30f) * (PI / 180f)
             val startX = cx + (r - 18f) * cos(tickAngle).toFloat()
             val startY = cy + (r - 18f) * sin(tickAngle).toFloat()
             val endX = cx + r * cos(tickAngle).toFloat()
             val endY = cy + r * sin(tickAngle).toFloat()
             drawLine(Color.Gray, Offset(startX, startY), Offset(endX, endY), strokeWidth = 3f)
         }

        // Draw Speed Pointer needle
        val ptrX = cx + (r - 10f) * cos(angleRad).toFloat()
        val ptrY = cy + (r - 10f) * sin(angleRad).toFloat()
        drawLine(Color.Red, Offset(cx, cy), Offset(ptrX, ptrY), strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(Color.DarkGray, center = Offset(cx, cy), radius = 12f)
    }
}

private fun getCategoryIcon(cat: String) = when (cat) {
    "Currency" -> Icons.Default.Paid
    "Length" -> Icons.Default.Straighten
    "Weight" -> Icons.Default.Scale
    "Temperature" -> Icons.Default.Thermostat
    "Volume" -> Icons.Default.WaterDrop
    "Speed" -> Icons.Default.Speed
    else -> Icons.Default.Compare
}

private fun translateCategory(cat: String) = when (cat) {
    "Currency" -> "Valute"
    "Length" -> "Lunghezza"
    "Weight" -> "Peso"
    "Temperature" -> "Temp."
    "Volume" -> "Volume"
    "Speed" -> "Velocità"
    else -> cat
}

private fun getCategoryEmoji(cat: String) = when (cat) {
    "Currency" -> "💶"
    "Length" -> "📏"
    "Weight" -> "⚖️"
    "Temperature" -> "🌡️"
    "Volume" -> "🧪"
    "Speed" -> "⚡"
    else -> "🔄"
}
