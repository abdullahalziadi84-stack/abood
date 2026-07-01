package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SearchFoodScreen(viewModel: NutriViewModel) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Highlight border state on focus for coral glow
    var isSearchFocused by remember { mutableStateOf(false) }

    // Selected food state for Food Detail screen (SCREEN 6)
    var selectedFoodForDetail by remember { mutableStateOf<RecentFoodItem?>(null) }

    val popularSearches = listOf("Mansaf", "Shawarma", "Falafel", "Hummus", "Maqluba", "Kunafa")
    
    val categories = listOf(
        CategoryItem("🍲", "Meals", "meals_cat"),
        CategoryItem("🍎", "Fruits", "fruits_cat"),
        CategoryItem("🍪", "Snacks", "snacks_cat"),
        CategoryItem("🥤", "Drinks", "drinks_cat"),
        CategoryItem("➕", "More", "more_cat")
    )

    val recentFoods = listOf(
        RecentFoodItem("Chicken Breast", "165 kcal / 100g", 165, 31, 0, 3, "🍗", "Packed with premium lean protein, ideal for repairing and building muscle fibers."),
        RecentFoodItem("White Rice", "130 kcal / 100g", 130, 2, 28, 0, "🍚", "Provides clean carbohydrate energy. Perfect to replenish muscle glycogen stores."),
        RecentFoodItem("Banana", "89 kcal / 100g", 89, 1, 23, 0, "🍌", "A quick source of energy, loaded with essential potassium to avoid mid-workout cramps."),
        RecentFoodItem("Olive Oil", "120 kcal / 15ml", 120, 0, 0, 14, "🫒", "Rich in monounsaturated fats. Excellent for cardiovascular health and inflammation reduction."),
        RecentFoodItem("Greek Yogurt", "120 kcal / 100g", 120, 10, 4, 3, "🍦", "High in protein and probiotics, facilitating gut health and muscle recovery.")
    )

    // Filter based on search query or category
    val displayedRecent = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            recentFoods
        } else {
            recentFoods.filter { it.name.contains(searchQuery, ignoreCase = true) }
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
            // --- Header ---
            item {
                Text(
                    text = "Search Food",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.testTag("search_header_title")
                )
            }

            // --- Search Bar with Coral Glow Focus ---
            item {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(PremiumCoral.copy(alpha = 0.18f), Color.Transparent)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSearchFocused) PremiumCoral.copy(alpha = 0.05f) else Color.Transparent, RoundedCornerShape(24.dp))
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search for foods, meals, calories...", color = PremiumTextSecondary, fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PremiumTextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = PremiumTextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = PremiumCardBg,
                            unfocusedContainerColor = PremiumCardBg,
                            focusedBorderColor = PremiumCoral,
                            unfocusedBorderColor = PremiumBorder,
                            cursorColor = PremiumCoral,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("food_search_input")
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .border(
                                1.dp,
                                if (isSearchFocused) PremiumCoral else Color.Transparent,
                                RoundedCornerShape(24.dp)
                            )
                    )
                }
            }

            // --- Popular Searches Section ---
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Popular Searches",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        popularSearches.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PremiumCardBg)
                                    .clickable {
                                        searchQuery = item
                                    }
                                    .border(BorderStroke(1.dp, PremiumBorder), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("popular_search_$item")
                            ) {
                                Text(
                                    text = item,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PremiumTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // --- Categories Grid Section ---
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Categories",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        categories.forEach { cat ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { searchQuery = cat.name }
                                    .testTag(cat.tag)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(PremiumCardBg)
                                        .border(BorderStroke(1.dp, PremiumBorder), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = cat.emoji, fontSize = 24.sp)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = cat.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PremiumTextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // --- Recent Searches Section ---
            item {
                Text(
                    text = "Recent Searches",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            items(displayedRecent) { food ->
                PremiumCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedFoodForDetail = food }
                        .testTag("recent_food_item_${food.name}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PremiumCardBgSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = food.emoji, fontSize = 22.sp)
                            }

                            Column {
                                Text(
                                    text = food.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = food.metricLabel,
                                    fontSize = 12.sp,
                                    color = PremiumTextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Plus icon to log instantly
                        IconButton(
                            onClick = {
                                viewModel.saveManualEntry(
                                    type = "food_analysis",
                                    title = food.name,
                                    primaryMetric = "${food.calories} kcal",
                                    protein = "${food.protein} g",
                                    carbs = "${food.carbs} g",
                                    fats = "${food.fat} g",
                                    coachTip = "Excellent natural choice! Packed with high quality nutrients."
                                )
                                Toast.makeText(context, "Logged ${food.name} instantly!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(PremiumCoral.copy(alpha = 0.12f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Log instantly",
                                tint = PremiumCoral,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // --- SCREEN 6 — FOOD DETAIL (FULLSCREEN MODAL DIALOG) ---
    selectedFoodForDetail?.let { food ->
        var detailWaterMl by remember { mutableStateOf(1200) } // Local hydration state
        val dailyWaterGoal = 3000

        Dialog(
            onDismissRequest = { selectedFoodForDetail = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = PremiumBG
            ) {
                PremiumBackground {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 24.dp, bottom = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header bar: close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { selectedFoodForDetail = null },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PremiumCardBg)
                            ) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Close details", tint = Color.White)
                            }
                            Text(
                                text = "Meal Specifications",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            IconButton(
                                onClick = {
                                    viewModel.saveManualEntry(
                                        type = "food_analysis",
                                        title = food.name,
                                        primaryMetric = "${food.calories} kcal",
                                        protein = "${food.protein} g",
                                        carbs = "${food.carbs} g",
                                        fats = "${food.fat} g",
                                        coachTip = food.coachTip
                                    )
                                    Toast.makeText(context, "Logged ${food.name} to diary!", Toast.LENGTH_SHORT).show()
                                    selectedFoodForDetail = null
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PremiumCoral)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Add to diary", tint = Color.White)
                            }
                        }

                        // 1. Food Name + Calorie Count in Coral
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${food.emoji} ${food.name}",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${food.calories} kcal",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = PremiumCoral,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Standard reference metric: ${food.metricLabel}",
                                fontSize = 12.sp,
                                color = PremiumTextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 2. Calorie Dial Indicator (custom drawn semicircle gauge)
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Calorie Dial Indicator",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 14.dp.toPx()
                                    val arcSize = Size(size.width * 0.7f, size.height * 1.5f)
                                    val arcOffset = Offset((size.width - arcSize.width) / 2f, size.height * 0.1f)

                                    // Draw background semicircle
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.05f),
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        topLeft = arcOffset,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )

                                    // Draw food percentage dial (illustrating 45% load)
                                    drawArc(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(PremiumCoralDark, PremiumCoral, PremiumCoralLight)
                                        ),
                                        startAngle = 180f,
                                        sweepAngle = 80f, // 45% loaded sweep
                                        useCenter = false,
                                        topLeft = arcOffset,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(bottom = 10.dp)
                                ) {
                                    Text(text = "Healthy Load", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PremiumProteinGreen)
                                    Text(text = "45% Daily Limit", fontSize = 11.sp, color = PremiumTextSecondary)
                                }
                            }
                        }

                        // 3. 3 Macro progress bars (Protein/Carbs/Fats)
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Macronutrient Distribution",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            MacroProgressBar(label = "Protein", current = food.protein, max = 50, color = PremiumProteinGreen)
                            Spacer(modifier = Modifier.height(12.dp))
                            MacroProgressBar(label = "Carbohydrates", current = food.carbs, max = 150, color = PremiumCarbsYellow)
                            Spacer(modifier = Modifier.height(12.dp))
                            MacroProgressBar(label = "Dietary Fats", current = food.fat, max = 70, color = PremiumFatsRed)
                        }

                        // 4. Activity Log card (yellow/golden gradient) with steps + calories burned
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFFE5A118), Color(0xFFF5B63F))
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = Color.Black)
                                        Text(
                                            text = "Activity Energy Match",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp,
                                            color = Color.Black
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "To burn off this meal's calories completely, you will need to complete:",
                                        fontSize = 11.sp,
                                        color = Color.Black.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "🏃 45 mins Walk  •  3,450 Steps  •  ${food.calories} kcal",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color.Black
                                    )
                                }
                            }
                        }

                        // 5. Diet Target card with status bars
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Diet Targets & Budgets",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TargetBarItem(label = "Daily Intake", value = "${food.calories}/2000 kcal", fraction = (food.calories.toFloat() / 2000f), color = PremiumCoral, modifier = Modifier.weight(1f))
                                TargetBarItem(label = "Daily Target", value = "90% Fit Balance", fraction = 0.9f, color = PremiumProteinGreen, modifier = Modifier.weight(1f))
                            }
                        }

                        // 6. Hydration log with progress bar + quick add button
                        PremiumCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Water Log Check",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Hydration logs linked to this meal",
                                        fontSize = 11.sp,
                                        color = PremiumTextSecondary
                                    )
                                }

                                Button(
                                    onClick = {
                                        detailWaterMl = (detailWaterMl + 250).coerceAtMost(dailyWaterGoal)
                                        viewModel.incrementWater(250)
                                        Toast.makeText(context, "Water intake updated!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PremiumWaterBlue.copy(alpha = 0.12f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.LocalCafe, contentDescription = null, tint = PremiumWaterBlue, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+250ml", fontSize = 11.sp, color = PremiumWaterBlue, fontWeight = FontWeight.Black)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val waterFrac = (detailWaterMl.toFloat() / dailyWaterGoal.toFloat()).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "Intake Today: ${detailWaterMl}ml / ${dailyWaterGoal}ml", fontSize = 11.sp, color = PremiumTextSecondary, fontWeight = FontWeight.Bold)
                                Text(text = "${(waterFrac * 100).toInt()}%", fontSize = 11.sp, color = PremiumWaterBlue, fontWeight = FontWeight.Black)
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.05f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(waterFrac)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(PremiumWaterBlue)
                                )
                            }
                        }

                        // 7. AI Coach Tip Card (italic quote style)
                        PremiumCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = PremiumCardBgSecondary
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text("👩‍⚕️", fontSize = 20.sp)
                                Column {
                                    Text(
                                        text = "AI Health Coach Consultation",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PremiumCoral
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "\"${food.coachTip}\"",
                                        fontStyle = FontStyle.Italic,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.9f),
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    current: Int,
    max: Int,
    color: Color
) {
    val progress = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PremiumTextSecondary)
            Text(text = "${current}g / ${max}g", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.05f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun TargetBarItem(
    label: String,
    value: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PremiumCardBgSecondary)
            .border(1.dp, PremiumBorder, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PremiumTextSecondary)
            Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

data class CategoryItem(val emoji: String, val name: String, val tag: String)
data class RecentFoodItem(
    val name: String,
    val metricLabel: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val emoji: String,
    val coachTip: String
)
