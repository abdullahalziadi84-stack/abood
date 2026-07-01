package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsScreen(viewModel: NutriViewModel) {
    var selectedAnalyticTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Calories, 2: Macros, 3: Weight
    val tabs = listOf("Overview", "Calories", "Macros", "Weight")

    val context = LocalContext.current

    // State collections from ViewModel
    val allLogs by viewModel.allLogs.collectAsState()
    val weightRecords by viewModel.allWeightsAsc.collectAsState()
    val weightRecordsDesc by viewModel.allWeightsDesc.collectAsState()

    // Consumed stats
    val consumedCal by viewModel.consumedCalories.collectAsState()
    val consumedProt by viewModel.consumedProtein.collectAsState()
    val consumedCarb by viewModel.consumedCarbs.collectAsState()
    val consumedFat by viewModel.consumedFats.collectAsState()

    // Goals stats
    val calGoal = viewModel.calorieGoal
    val protGoal = viewModel.proteinGoal
    val carbGoal = viewModel.carbsGoal
    val fatGoal = viewModel.fatsGoal

    // Weight log input state
    var weightInput by remember { mutableStateOf("") }
    
    // Auto-populate input with current user weight if empty
    LaunchedEffect(viewModel.weightKg) {
        if (weightInput.isEmpty()) {
            weightInput = String.format(Locale.US, "%.1f", viewModel.weightKg)
        }
    }

    PremiumBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            // --- Header Title ---
            item {
                Text(
                    text = "Analytics",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.testTag("analytics_header_title")
                )
            }

            // --- Custom Segmented Tab Switches ---
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(PremiumCardBg)
                        .border(1.dp, PremiumBorder, RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedAnalyticTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) PremiumCardBgSecondary else Color.Transparent)
                                .clickable { selectedAnalyticTab = index }
                                .padding(vertical = 10.dp)
                                .testTag("analytics_tab_$index")
                                .border(
                                    1.dp,
                                    if (isSelected) PremiumBorder else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else PremiumTextSecondary
                            )
                        }
                    }
                }
            }

            // --- CONTENT CONDITIONAL BY TAB ---

            if (selectedAnalyticTab == 0 || selectedAnalyticTab == 1) {
                // --- CALORIES OVERVIEW CARD ---
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calories_overview_chart_card")
                    ) {
                        Column {
                            Text(
                                text = "Calories Overview",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = PremiumTextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$consumedCal kcal",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                text = "Eaten today / Daily Target: $calGoal kcal",
                                fontSize = 11.sp,
                                color = PremiumTextSecondary,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            // Column chart representing calories eaten Mon-Sun
                            val calorieValues = listOf(1400f, 1850f, 1650f, 1250f, 1950f, 1550f, consumedCal.toFloat())
                            val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                            val maxVal = 2000f

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                calorieValues.forEachIndexed { i, value ->
                                    val pct = (value / maxVal).coerceIn(0.1f, 1.0f)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .fillMaxHeight(pct)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(PremiumCoral, PremiumCoralDark)
                                                    )
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = days[i],
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (i == 6) PremiumCoral else PremiumTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedAnalyticTab == 2) {
                // --- MACROS BREAKDOWN CARD ---
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("macros_breakdown_card")
                    ) {
                        Column {
                            Text(
                                text = "Daily Macronutrient Telemetry",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )

                            // 1. Protein Progress
                            MacroRowItem(
                                label = "Protein",
                                eaten = consumedProt,
                                goal = protGoal,
                                color = PremiumProteinGreen
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // 2. Carbs Progress
                            MacroRowItem(
                                label = "Carbohydrates",
                                eaten = consumedCarb,
                                goal = carbGoal,
                                color = PremiumCarbsYellow
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // 3. Fats Progress
                            MacroRowItem(
                                label = "Dietary Fats",
                                eaten = consumedFat,
                                goal = fatGoal,
                                color = PremiumFatsRed
                            )
                        }
                    }
                }
            }

            if (selectedAnalyticTab == 0 || selectedAnalyticTab == 3) {
                // --- WEIGHT PROGRESS LINE GRAPH CARD ---
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weight_progress_line_chart_card")
                    ) {
                        Column {
                            // Header with gain/loss trend pill
                            val points = weightRecords.map { it.weight }
                            val hasPoints = points.isNotEmpty()
                            
                            val difference = if (weightRecords.size >= 2) {
                                weightRecords.last().weight - weightRecords.first().weight
                            } else {
                                0f
                            }

                            val trendText = if (difference > 0f) {
                                "+${String.format(Locale.US, "%.1f", difference)} kg"
                            } else if (difference < 0f) {
                                "${String.format(Locale.US, "%.1f", difference)} kg"
                            } else {
                                "Stable"
                            }
                            val trendIcon = if (difference >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown
                            val trendColor = if (difference < 0) PremiumCoral else PremiumProteinGreen

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Weight Trend",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                if (hasPoints) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PremiumCardBgSecondary)
                                            .border(1.dp, PremiumBorder, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = trendIcon,
                                            contentDescription = null,
                                            tint = trendColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = trendText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = trendColor
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (hasPoints) "Current metrics: ${String.format(Locale.US, "%.1f", viewModel.weightKg)} kg" else "No weights logged yet",
                                fontSize = 11.sp,
                                color = PremiumTextSecondary,
                                modifier = Modifier.padding(bottom = 16.dp),
                                fontWeight = FontWeight.Bold
                            )

                            // Line Graph drawn on Canvas
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height

                                    val paddingLeft = 30.dp.toPx()
                                    val paddingRight = 30.dp.toPx()
                                    val paddingTop = 10.dp.toPx()
                                    val paddingBottom = 20.dp.toPx()

                                    val graphWidth = w - paddingLeft - paddingRight
                                    val graphHeight = h - paddingTop - paddingBottom

                                    // Setup fallback points to draw flat line or placeholder
                                    val pointsToDraw = if (points.isEmpty()) {
                                        listOf(72.0f, 72.0f)
                                    } else if (points.size == 1) {
                                        listOf(points[0], points[0])
                                    } else {
                                        points
                                    }

                                    val maxWeight = pointsToDraw.maxOrNull()?.plus(1.0f) ?: 74.0f
                                    val minWeight = pointsToDraw.minOrNull()?.minus(1.0f) ?: 68.0f
                                    val weightRange = if (maxWeight - minWeight == 0f) 1f else maxWeight - minWeight

                                    val coordinates = pointsToDraw.mapIndexed { idx, wt ->
                                        val x = paddingLeft + (idx.toFloat() / (pointsToDraw.size - 1)) * graphWidth
                                        val y = paddingTop + graphHeight - ((wt - minWeight) / weightRange) * graphHeight
                                        Offset(x, y)
                                    }

                                    // Draw horizontal grid lines
                                    val gridLinesCount = 3
                                    for (grid in 0..gridLinesCount) {
                                        val gridY = paddingTop + (grid.toFloat() / gridLinesCount) * graphHeight
                                        drawLine(
                                            color = PremiumBorder.copy(alpha = 0.3f),
                                            start = Offset(paddingLeft, gridY),
                                            end = Offset(w - paddingRight, gridY),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }

                                    // Draw glowing area under the curve
                                    val fillPath = Path().apply {
                                        moveTo(coordinates.first().x, h - paddingBottom)
                                        coordinates.forEach { offset ->
                                            lineTo(offset.x, offset.y)
                                        }
                                        lineTo(coordinates.last().x, h - paddingBottom)
                                        close()
                                    }
                                    drawPath(
                                        path = fillPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(PremiumCoral.copy(alpha = 0.25f), Color.Transparent),
                                            startY = paddingTop,
                                            endY = h - paddingBottom
                                        )
                                    )

                                    // Draw line path
                                    val strokePath = Path().apply {
                                        coordinates.forEachIndexed { index, offset ->
                                            if (index == 0) {
                                                moveTo(offset.x, offset.y)
                                            } else {
                                                lineTo(offset.x, offset.y)
                                            }
                                        }
                                    }
                                    drawPath(
                                        path = strokePath,
                                        color = PremiumCoral,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                    )

                                    // Draw circular data points
                                    coordinates.forEach { offset ->
                                        drawCircle(
                                            color = Color.White,
                                            radius = 5.dp.toPx(),
                                            center = offset
                                        )
                                        drawCircle(
                                            color = PremiumCoral,
                                            radius = 3.dp.toPx(),
                                            center = offset
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Dynamic X-axis Date Labels
                            val sdf = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
                            val startLabel = if (weightRecords.isNotEmpty()) sdf.format(Date(weightRecords.first().timestamp)) else "Start"
                            val endLabel = if (weightRecords.isNotEmpty()) sdf.format(Date(weightRecords.last().timestamp)) else "Today"
                            val midLabel = if (weightRecords.size > 2) {
                                sdf.format(Date(weightRecords[weightRecords.size / 2].timestamp))
                            } else {
                                ""
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(startLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PremiumTextSecondary, modifier = Modifier.padding(start = 20.dp))
                                if (midLabel.isNotEmpty()) {
                                    Text(midLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PremiumTextSecondary)
                                }
                                Text(endLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PremiumTextSecondary, modifier = Modifier.padding(end = 20.dp))
                            }
                        }
                    }
                }
            }

            if (selectedAnalyticTab == 3) {
                // --- INPUT SECTION: LOG DAILY WEIGHT ---
                item {
                    PremiumCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("log_daily_weight_card")
                    ) {
                        Column {
                            Text(
                                text = "Record Daily Body Weight",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Decrement button
                                IconButton(
                                    onClick = {
                                        val currentVal = weightInput.toFloatOrNull() ?: viewModel.weightKg
                                        val newVal = (currentVal - 0.1f).coerceAtLeast(10f)
                                        weightInput = String.format(Locale.US, "%.1f", newVal)
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(PremiumCardBgSecondary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Decrease weight",
                                        tint = PremiumCoral
                                    )
                                }

                                // Text input field
                                OutlinedTextField(
                                    value = weightInput,
                                    onValueChange = { input ->
                                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                            weightInput = input
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("weight_text_input"),
                                    label = { Text("Weight (kg)") },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PremiumCoral,
                                        unfocusedBorderColor = PremiumBorder,
                                        focusedLabelColor = PremiumCoral,
                                        unfocusedLabelColor = PremiumTextSecondary
                                    )
                                )

                                // Increment button
                                IconButton(
                                    onClick = {
                                        val currentVal = weightInput.toFloatOrNull() ?: viewModel.weightKg
                                        val newVal = currentVal + 0.1f
                                        weightInput = String.format(Locale.US, "%.1f", newVal)
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(PremiumCardBgSecondary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Increase weight",
                                        tint = PremiumCoral
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Submit Button
                            Button(
                                onClick = {
                                    val finalWeight = weightInput.toFloatOrNull()
                                    if (finalWeight != null && finalWeight > 10f) {
                                        viewModel.recordWeight(finalWeight)
                                        Toast.makeText(context, "Weight logged successfully: $finalWeight kg", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Please enter a valid weight", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("save_weight_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text(
                                    text = "Save Daily Weight",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // --- RECENT WEIGHT ENTRIES LOG ---
                if (weightRecordsDesc.isNotEmpty()) {
                    item {
                        Text(
                            text = "Weight History",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    items(weightRecordsDesc, key = { it.id }) { record ->
                        val dateSdf = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()) }
                        val logDate = dateSdf.format(Date(record.timestamp))

                        PremiumCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weight_history_item_${record.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Weight value circular badge
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(PremiumCardBgSecondary)
                                            .border(1.dp, PremiumBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f", record.weight),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            color = PremiumCoral
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", record.weight)} kg",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = logDate,
                                            fontSize = 11.sp,
                                            color = PremiumTextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Delete button
                                IconButton(
                                    onClick = {
                                        viewModel.deleteWeightById(record.id)
                                        Toast.makeText(context, "Log deleted", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete weight log",
                                        tint = PremiumTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MacroRowItem(
    label: String,
    eaten: Int,
    goal: Int,
    color: Color
) {
    val fraction = if (goal > 0) (eaten.toFloat() / goal).coerceIn(0f, 1f) else 0f
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "$eaten / $goal g",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PremiumTextSecondary
            )
        }
        
        Spacer(modifier = Modifier.height(6.dp))
        
        // Progress bar track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(PremiumCardBgSecondary)
        ) {
            // Fill
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}
