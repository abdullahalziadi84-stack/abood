package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel
import com.example.data.model.LogEntry
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: NutriViewModel) {
    val context = LocalContext.current
    
    // Auth and User Profile
    val currentUser by viewModel.currentUser.collectAsState()
    val username = remember(currentUser) {
        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        val firebaseDisplayName = firebaseUser?.displayName?.trim()
        val googleSignInDisplayName = try {
            com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(context)?.displayName?.trim()
        } catch (e: Exception) { null }

        val resolved = currentUser?.displayName?.trim()?.ifEmpty { null }
            ?: firebaseDisplayName?.ifEmpty { null }
            ?: googleSignInDisplayName?.ifEmpty { null }
            ?: "User"

        if (resolved == "Google User") "User" else resolved
    }

    // Consumed stats
    val consumedCal by viewModel.consumedCalories.collectAsState()
    val burnedCal by viewModel.burnedCalories.collectAsState()
    val waterMl by viewModel.waterIntakeMl.collectAsState()
    val stepsCount by viewModel.stepCount.collectAsState()

    // Macro stats
    val proteinEaten by viewModel.consumedProtein.collectAsState()
    val carbsEaten by viewModel.consumedCarbs.collectAsState()
    val fatsEaten by viewModel.consumedFats.collectAsState()

    // Goals (Direct from ViewModel state properties)
    val calGoal = viewModel.calorieGoal
    val proteinGoal = viewModel.proteinGoal
    val carbsGoal = viewModel.carbsGoal
    val fatsGoal = viewModel.fatsGoal
    val waterGoal = viewModel.waterGoalMl
    val stepsGoal = viewModel.stepGoal

    // Daily Alerts & Reminders toggle
    var remindersEnabled by remember { mutableStateOf(viewModel.areRemindersEnabled) }

    // Weekly summary / Trends
    val trends by viewModel.weeklyTrends.collectAsState()
    val summaryReport by viewModel.weeklySummaryReport.collectAsState()
    val isGeneratingWeeklySummary by viewModel.isGeneratingWeeklySummary.collectAsState()

    // UI Dialog flags
    var showManualLogDialog by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Log collections
    val allLogs by viewModel.allLogs.collectAsState()
    val todayLogs = remember(allLogs) {
        val startOfDay = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        allLogs.filter { it.timestamp >= startOfDay }
    }

    // Animations for ring progress
    val remainingCalories = calGoal - consumedCal + burnedCal
    val isOverGoal = remainingCalories < 0
    val absRemainingCalories = kotlin.math.abs(remainingCalories)
    val caloriePercentage = if (calGoal > 0) consumedCal.toFloat() / calGoal.toFloat() else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = caloriePercentage,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "calorieRingProgress"
    )
    val burnedPercentage = if (calGoal > 0) burnedCal.toFloat() / calGoal.toFloat() else 0f
    val animatedBurnedProgress by animateFloatAsState(
        targetValue = burnedPercentage,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "burnedRingProgress"
    )

    // Local Composable blocks to prevent duplication across responsive layouts
    val calorieRingBlock = @Composable {
        PremiumCard(
            modifier = Modifier.fillMaxWidth().testTag("calorie_ring_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // High-fidelity dynamic Canvas Calorie Dual-Rings
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clickable { showProfileDialog = true }
                            .testTag("interactive_calorie_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidthOuter = 10.dp.toPx()
                            val strokeWidthInner = 6.dp.toPx()
                            val diameterOuter = size.minDimension - strokeWidthOuter
                            val diameterInner = size.minDimension - (strokeWidthOuter * 2.5f) - strokeWidthInner
                            
                            // 1. Outer Consumed Calories Ring (Translucent Track)
                            drawArc(
                                color = Color.White.copy(alpha = 0.04f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidthOuter, cap = StrokeCap.Round),
                                size = Size(diameterOuter, diameterOuter),
                                topLeft = Offset((size.width - diameterOuter) / 2f, (size.height - diameterOuter) / 2f)
                            )
                            
                            // 2. Outer Consumed Calories Ring (Active Gradient Path)
                            val sweepEaten = (animatedProgress * 360f).coerceIn(0f, 360f)
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(PremiumCoralDark, PremiumCoral, PremiumCoralLight, PremiumCoralDark),
                                    center = center
                                ),
                                startAngle = -90f,
                                sweepAngle = if (sweepEaten > 0f) sweepEaten else 0.1f,
                                useCenter = false,
                                style = Stroke(width = strokeWidthOuter, cap = StrokeCap.Round),
                                size = Size(diameterOuter, diameterOuter),
                                topLeft = Offset((size.width - diameterOuter) / 2f, (size.height - diameterOuter) / 2f)
                            )

                            // 3. Inner Burned Calories Ring (Translucent Track)
                            drawArc(
                                color = Color.White.copy(alpha = 0.04f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidthInner, cap = StrokeCap.Round),
                                size = Size(diameterInner, diameterInner),
                                topLeft = Offset((size.width - diameterInner) / 2f, (size.height - diameterInner) / 2f)
                            )

                            // 4. Inner Burned Calories Ring (Active Color Path)
                            val sweepBurned = (animatedBurnedProgress * 360f).coerceIn(0f, 360f)
                            drawArc(
                                color = PremiumCarbsYellow,
                                startAngle = -90f,
                                sweepAngle = if (sweepBurned > 0f) sweepBurned else 0.1f,
                                useCenter = false,
                                style = Stroke(width = strokeWidthInner, cap = StrokeCap.Round),
                                size = Size(diameterInner, diameterInner),
                                topLeft = Offset((size.width - diameterInner) / 2f, (size.height - diameterInner) / 2f)
                            )
                        }
                        
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isOverGoal) "🔥" else "🎯",
                                fontSize = 18.sp,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            Text(
                                text = "$absRemainingCalories",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isOverGoal) PremiumFatsRed else Color.White,
                                letterSpacing = (-0.5).sp
                            )
                            Text(
                                text = if (isOverGoal) "kcal over" else "kcal left",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverGoal) PremiumFatsRed.copy(alpha = 0.9f) else PremiumTextSecondary
                            )
                        }
                    }

                    // Calorie Balance Details & Actions
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Calorie Balance",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            IconButton(
                                onClick = { showResetConfirmDialog = true },
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("reset_calories_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Daily Calorie Tracker",
                                    tint = PremiumCoralLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        
                        StatProgressRow(
                            label = "Eaten (Goal: $calGoal)",
                            value = "$consumedCal kcal",
                            color = PremiumCoral,
                            fraction = if (calGoal > 0) (consumedCal.toFloat() / calGoal).coerceIn(0f, 1f) else 0f
                        )
                        
                        StatProgressRow(
                            label = "Burned",
                            value = "$burnedCal kcal",
                            color = PremiumCarbsYellow,
                            fraction = if (calGoal > 0) (burnedCal.toFloat() / calGoal).coerceIn(0f, 1f) else 0f
                        )
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { showProfileDialog = true }
                        ) {
                            Text(
                                text = "Net Balance: ${consumedCal - burnedCal} kcal",
                                fontSize = 11.sp,
                                color = PremiumTextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Calorie Goal",
                                tint = PremiumCoralLight,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val macroRowBlock = @Composable {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("macros_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MacroColCard(
                label = "Protein",
                eaten = proteinEaten,
                goal = proteinGoal,
                color = PremiumProteinGreen,
                modifier = Modifier.weight(1f)
            )
            MacroColCard(
                label = "Carbs",
                eaten = carbsEaten,
                goal = carbsGoal,
                color = PremiumCarbsYellow,
                modifier = Modifier.weight(1f)
            )
            MacroColCard(
                label = "Fats",
                eaten = fatsEaten,
                goal = fatsGoal,
                color = PremiumFatsRed,
                modifier = Modifier.weight(1f)
            )
        }
    }

    val journalBlock = @Composable {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Today's Food & Activity Log",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Your entries updating your progress bar in real-time",
                        fontSize = 11.sp,
                        color = PremiumTextSecondary
                    )
                }
                
                TextButton(
                    onClick = { showManualLogDialog = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("today_journal_add_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = PremiumCoral)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 12.sp, color = PremiumCoral, fontWeight = FontWeight.Bold)
                }
            }

            if (todayLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.02f))
                        .border(
                            width = 1.dp,
                            color = PremiumBorder.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(vertical = 32.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("🍽️", fontSize = 32.sp)
                        Text(
                            text = "Your daily log is empty",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Log food or workouts to dynamically update your calorie progress bar!",
                            fontSize = 11.sp,
                            color = PremiumTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showManualLogDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("journal_empty_quick_log_btn")
                            ) {
                                Text("Quick Log Food", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                todayLogs.forEach { log ->
                    LogRowItem(
                        log = log,
                        onDeleteClick = {
                            viewModel.deleteLog(log.id)
                            Toast.makeText(context, "${log.title} deleted", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    val trackersBlock = @Composable {
        Column(
            modifier = Modifier.fillMaxWidth().testTag("trackers_section"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Water Tracker Tile
            TrackerTileRow(
                title = "Water Intake",
                subtitle = "${DecimalFormat("#.#").format(waterMl.toFloat() / 1000f)}L / ${DecimalFormat("#.#").format(waterGoal.toFloat() / 1000f)}L",
                emoji = "💧",
                iconColor = PremiumWaterBlue,
                onActionClick = { viewModel.incrementWater(250) },
                actionLabel = "+250ml",
                testTag = "water_tracker_tile"
            )

            // Steps Tracker Tile
            TrackerTileRow(
                title = "Daily Walk",
                subtitle = "$stepsCount / $stepsGoal steps",
                emoji = "👟",
                iconColor = PremiumProteinGreen,
                onActionClick = { viewModel.incrementSteps(1000) },
                actionLabel = "+1000",
                testTag = "steps_tracker_tile"
            )

            // Weight Tracker Tile
            TrackerTileRow(
                title = "Current Weight",
                subtitle = "${viewModel.weightKg} kg",
                emoji = "⚖️",
                iconColor = PremiumCarbsYellow,
                onActionClick = { showWeightDialog = true },
                actionLabel = "Update",
                testTag = "weight_tracker_tile"
            )
        }
    }

    val remindersBlock = @Composable {
        PremiumCard(
            modifier = Modifier.fillMaxWidth().testTag("reminders_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI Health Alerts & Reminders",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Toggle active daily wellness alerts",
                        fontSize = 11.sp,
                        color = PremiumTextSecondary
                    )
                }
                Switch(
                    checked = remindersEnabled,
                    onCheckedChange = {
                        remindersEnabled = it
                        viewModel.setRemindersEnabled(it)
                        Toast.makeText(
                            context,
                            if (it) "Reminders Activated" else "Reminders Muted",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PremiumCoral,
                        uncheckedThumbColor = PremiumTextSecondary,
                        uncheckedTrackColor = PremiumBorder
                    ),
                    modifier = Modifier.testTag("reminders_toggle_switch")
                )
            }

            AnimatedVisibility(visible = remindersEnabled) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReminderItem(title = "Log Protein Breakfast", time = "8:30 AM", isChecked = consumedCal > 0)
                    ReminderItem(title = "Healthy Lunch check", time = "1:15 PM", isChecked = consumedCal > 400)
                    ReminderItem(title = "Hydration alert", time = "11:00 AM & 4:00 PM", isChecked = waterMl >= 1000)
                }
            }
        }
    }

    val trendsBlock = @Composable {
        PremiumCard(
            modifier = Modifier.fillMaxWidth().testTag("weekly_trends_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Weekly Calorie Trends",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Calorie intake over past 7 days",
                        fontSize = 11.sp,
                        color = PremiumTextSecondary
                    )
                }

                // Seed Demo button to quickly insert beautiful mock trends
                TextButton(
                    onClick = {
                        viewModel.insertWeeklyDemoData()
                        Toast.makeText(context, "Mock weekly calories prefilled!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("seed_demo_trends_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp), tint = PremiumCoral)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Prefill Demo", fontSize = 11.sp, color = PremiumCoral, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Column layout plotting 7 days
            val daysList = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val defaultCalories = listOf(1650, 1850, 1420, 1950, 1200, 1750, consumedCal)
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                daysList.forEachIndexed { index, day ->
                    val trendVal = trends.dailyTrends.getOrNull(index)?.consumedCalories ?: defaultCalories[index]
                    val maxLimit = 2500f
                    val barHeightFraction = (trendVal.toFloat() / maxLimit).coerceIn(0.1f, 1.0f)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight(barHeightFraction)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (index == 6) {
                                            listOf(PremiumCoralLight, PremiumCoral)
                                        } else {
                                            listOf(PremiumBorder, PremiumBG)
                                        }
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (index == 6) PremiumCoral else Color.Transparent,
                                    RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = day,
                            fontSize = 10.sp,
                            color = if (index == 6) PremiumCoral else PremiumTextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    val coachInsightsBlock = @Composable {
        PremiumCard(
            modifier = Modifier.fillMaxWidth().testTag("coach_insights_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(PremiumCoral.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("👩‍⚕️", fontSize = 18.sp)
                }
                Column {
                    Text(
                        text = "AI Health Coach Insights",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Gemini powered diagnostic analysis",
                        fontSize = 11.sp,
                        color = PremiumTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isGeneratingWeeklySummary) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(color = PremiumCoral, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Analyzing weekly nutrition telemetry...", color = PremiumTextSecondary, fontSize = 12.sp)
                }
            } else if (summaryReport != null) {
                Text(
                    text = summaryReport!!,
                    fontSize = 12.sp,
                    fontStyle = FontStyle.Italic,
                    color = Color.White.copy(alpha = 0.9f),
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .border(BorderStroke(1.dp, PremiumBorder), RoundedCornerShape(12.dp))
                        .background(PremiumCardBgSecondary)
                        .padding(14.dp)
                        .fillMaxWidth()
                )
            } else {
                Text(
                    text = "Generate a personalized health report review. Review active macros, weekly calories, and obtain recommended guidelines compiled dynamically from your active Firestore telemetry.",
                    fontSize = 11.sp,
                    color = PremiumTextSecondary,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Glowing Gradient button "Analyze Last 7 Days"
            Button(
                onClick = { viewModel.generateWeeklySummaryReport() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("trigger_weekly_analysis_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PremiumCoral, PremiumCoralLight)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Analyze Last 7 Days",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }
            }
        }
    }

    PremiumBackground {
        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxSize(),
            floatingActionButton = {
                // SCREEN 1 FAB — Floating Action Button (+) coral gradient as requested
                FloatingActionButton(
                    onClick = { showManualLogDialog = true },
                    modifier = Modifier
                        .testTag("add_meal_fab")
                        .size(56.dp)
                        .clip(CircleShape),
                    containerColor = Color.Transparent,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(PremiumCoralLight, PremiumCoralDark)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Log Manual Food",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        ) { paddingValues ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val isWideScreen = maxWidth > 720.dp
                val horizontalPadding = if (isWideScreen) 24.dp else 16.dp

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
                ) {
                    // --- 1. GREETING SECTION ---
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().testTag("home_greeting_section"),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // User Avatar (Real Google profile photo if available, otherwise fallback initials)
                            val avatarUrl = currentUser?.avatarUrl
                            val initials = remember(username) {
                                if (username.isBlank()) "U"
                                else {
                                    val parts = username.trim().split("\\s+".toRegex())
                                    if (parts.size >= 2) {
                                        "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
                                    } else {
                                        parts[0].take(1).uppercase()
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(PremiumCardBgSecondary)
                                    .border(1.dp, PremiumBorder, CircleShape)
                                    .testTag("user_avatar_container"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!avatarUrl.isNullOrBlank()) {
                                    coil.compose.AsyncImage(
                                        model = avatarUrl,
                                        contentDescription = "Profile Photo",
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        error = androidx.compose.ui.graphics.painter.ColorPainter(Color.Transparent)
                                    )
                                }
                                // Backing initials text (will display if image fails to load or is null)
                                Text(
                                    text = initials,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PremiumCoralLight
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Good morning, $username 👋",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = (-0.5).sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Track your daily vitals & crush your physical targets.",
                                    fontSize = 11.sp,
                                    color = PremiumTextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            // Sleek, Premium Outlined Log Out Button
                            IconButton(
                                onClick = {
                                    viewModel.logout()
                                    Toast.makeText(context, "Logged out successfully!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .testTag("logout_button")
                                    .size(40.dp)
                                    .background(PremiumCardBgSecondary, shape = CircleShape)
                                    .border(1.dp, PremiumBorder, shape = CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExitToApp,
                                    contentDescription = "Log Out",
                                    tint = PremiumCoralLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // --- 2. PROFILE TAGS ROW ---
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showProfileDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("profile_tags_row"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileTag(
                                    text = "${viewModel.age}y · ${viewModel.weightKg.toInt()}kg · ${viewModel.heightCm.toInt()}cm",
                                    icon = Icons.Default.Person,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileTag(
                                    text = viewModel.activityLevel,
                                    icon = Icons.Default.FitnessCenter,
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileTag(
                                    text = viewModel.fitnessObjective,
                                    icon = Icons.Default.Star,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "💡 Tap profile tags to calibrate your physical target goals",
                                fontSize = 10.sp,
                                color = PremiumTextSecondary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }

                    if (isWideScreen) {
                        // --- RESPONSIVE SIDE-BY-SIDE GRID LAYOUT (Tablet / Foldable / Desktop) ---
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Left Column: Core Vitals & Progress Indicators (weight 1.1f)
                                Column(
                                    modifier = Modifier.weight(1.1f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    calorieRingBlock()
                                    macroRowBlock()
                                    trendsBlock()
                                }

                                // Right Column: Fitness Milestones & Journals (weight 0.9f)
                                Column(
                                    modifier = Modifier.weight(0.9f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    journalBlock()
                                    trackersBlock()
                                    remindersBlock()
                                    coachInsightsBlock()
                                }
                            }
                        }
                    } else {
                        // --- MOBILE-FIRST SINGLE-COLUMN LAYOUT ---
                        item { calorieRingBlock() }
                        item { macroRowBlock() }
                        item { journalBlock() }
                        item { trackersBlock() }
                        item { remindersBlock() }
                        item { trendsBlock() }
                        item { coachInsightsBlock() }
                    }
                }
            }
        }
    }

    // --- DIALOG 1: MANUAL FOOD LOG DIALOG ---
    if (showManualLogDialog) {
        var mealName by remember { mutableStateOf("") }
        val mealItems = remember { mutableStateListOf<TempMealItem>() }
        
        // Temp fields for current item being entered
        var itemName by remember { mutableStateOf("") }
        var itemWeight by remember { mutableStateOf("") }
        var itemCals by remember { mutableStateOf("") }
        var itemProtein by remember { mutableStateOf("") }
        var itemCarbs by remember { mutableStateOf("") }
        var itemFats by remember { mutableStateOf("") }

        val totalCals = remember(mealItems.size) { mealItems.sumOf { it.calories } }
        val totalProt = remember(mealItems.size) { mealItems.sumOf { it.protein } }
        val totalCarbs = remember(mealItems.size) { mealItems.sumOf { it.carbs } }
        val totalFats = remember(mealItems.size) { mealItems.sumOf { it.fats } }

        AlertDialog(
            onDismissRequest = { showManualLogDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🍳", fontSize = 24.sp)
                    Text("Create Structured Meal", fontWeight = FontWeight.Black, color = Color.White, fontSize = 20.sp)
                }
            },
            containerColor = PremiumCardBg,
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Meal General details
                    Text(
                        text = "Specify a name for this meal, then list your food items to compile the total nutrition automatically.",
                        fontSize = 11.sp,
                        color = PremiumTextSecondary,
                        lineHeight = 15.sp
                    )

                    OutlinedTextField(
                        value = mealName,
                        onValueChange = { mealName = it },
                        label = { Text("Meal Name (e.g. Healthy breakfast)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PremiumCoral,
                            unfocusedBorderColor = PremiumBorder,
                            focusedLabelColor = PremiumCoral,
                            unfocusedLabelColor = PremiumTextSecondary,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meal_name_field")
                    )

                    Divider(color = PremiumBorder.copy(alpha = 0.5f), thickness = 1.dp)

                    // Current added items list
                    Text(
                        text = "Meal Items (${mealItems.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    if (mealItems.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.02f))
                                .border(1.dp, PremiumBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No items added yet. Enter items below.",
                                fontSize = 11.sp,
                                color = PremiumTextSecondary
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            mealItems.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PremiumCardBgSecondary)
                                        .border(1.dp, PremiumBorder, RoundedCornerShape(10.dp))
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${item.weight.ifEmpty { "1 serving" }} · ${item.calories} kcal · P: ${item.protein}g | C: ${item.carbs}g | F: ${item.fats}g",
                                            fontSize = 10.sp,
                                            color = PremiumTextSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = { mealItems.removeAt(index) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove Item",
                                            tint = PremiumFatsRed.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Divider(color = PremiumBorder.copy(alpha = 0.5f), thickness = 1.dp)

                    // Add item section
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.02f))
                            .border(1.dp, PremiumBorder.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add Food Item",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PremiumCoralLight
                        )

                        OutlinedTextField(
                            value = itemName,
                            onValueChange = { itemName = it },
                            label = { Text("Item Name (e.g. Oatmeal)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PremiumCoral,
                                unfocusedBorderColor = PremiumBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("meal_item_name_field")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itemWeight,
                                onValueChange = { itemWeight = it },
                                label = { Text("Qty/Weight") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("meal_item_weight_field")
                            )

                            OutlinedTextField(
                                value = itemCals,
                                onValueChange = { itemCals = it },
                                label = { Text("Cals (kcal)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("meal_item_cals_field")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = itemProtein,
                                onValueChange = { itemProtein = it },
                                label = { Text("Prot (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("meal_item_protein_field")
                            )

                            OutlinedTextField(
                                value = itemCarbs,
                                onValueChange = { itemCarbs = it },
                                label = { Text("Carb (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("meal_item_carbs_field")
                            )

                            OutlinedTextField(
                                value = itemFats,
                                onValueChange = { itemFats = it },
                                label = { Text("Fat (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("meal_item_fats_field")
                            )
                        }

                        Button(
                            onClick = {
                                val calsVal = itemCals.toIntOrNull()
                                if (itemName.isNotBlank() && calsVal != null) {
                                    mealItems.add(
                                        TempMealItem(
                                            name = itemName.trim(),
                                            weight = itemWeight.trim(),
                                            calories = calsVal,
                                            protein = itemProtein.toIntOrNull() ?: 0,
                                            carbs = itemCarbs.toIntOrNull() ?: 0,
                                            fats = itemFats.toIntOrNull() ?: 0
                                        )
                                    )
                                    // Clear fields
                                    itemName = ""
                                    itemWeight = ""
                                    itemCals = ""
                                    itemProtein = ""
                                    itemCarbs = ""
                                    itemFats = ""
                                } else {
                                    Toast.makeText(context, "Item Name and Calories are required", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral.copy(alpha = 0.15f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("add_item_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = PremiumCoral)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Food Item to Meal", fontSize = 12.sp, color = PremiumCoral, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Total running values card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(PremiumCardBgSecondary, PremiumBG)
                                )
                            )
                            .border(1.dp, PremiumBorder, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Running Meal Total",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PremiumTextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$totalCals kcal",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Text(
                                    text = "P: ${totalProt}g  |  C: ${totalCarbs}g  |  F: ${totalFats}g",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PremiumCoralLight
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        // If they have added items in the current session list, save them!
                        // Or if they didn't add anything to list but filled the form, we can auto-add it to save them the click!
                        if (itemName.isNotBlank() && itemCals.isNotBlank()) {
                            val calsVal = itemCals.toIntOrNull()
                            if (calsVal != null) {
                                mealItems.add(
                                    TempMealItem(
                                        name = itemName.trim(),
                                        weight = itemWeight.trim(),
                                        calories = calsVal,
                                        protein = itemProtein.toIntOrNull() ?: 0,
                                        carbs = itemCarbs.toIntOrNull() ?: 0,
                                        fats = itemFats.toIntOrNull() ?: 0
                                    )
                                )
                            }
                        }

                        if (mealItems.isEmpty()) {
                            Toast.makeText(context, "Please add at least one food item to your meal.", Toast.LENGTH_SHORT).show()
                        } else {
                            val finalMealName = mealName.trim().ifBlank { "Custom Meal" }
                            val finalCals = mealItems.sumOf { it.calories }
                            val finalProt = mealItems.sumOf { it.protein }
                            val finalCarb = mealItems.sumOf { it.carbs }
                            val finalFat = mealItems.sumOf { it.fats }
                            val breakdownList = mealItems.map {
                                com.example.ui.viewmodel.LogBreakdownJson(
                                    item = it.name,
                                    weight = it.weight.ifEmpty { "1 serving" },
                                    calories = "${it.calories} kcal",
                                    protein = "${it.protein}g"
                                )
                            }
                            
                            viewModel.saveMealEntry(
                                title = finalMealName,
                                totalCalories = finalCals,
                                totalProteinGrams = finalProt,
                                totalCarbsGrams = finalCarb,
                                totalFatsGrams = finalFat,
                                items = breakdownList
                            )
                            Toast.makeText(context, "Structured Meal saved to Firestore!", Toast.LENGTH_LONG).show()
                            showManualLogDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral),
                    modifier = Modifier.testTag("save_meal_btn")
                ) {
                    Text("Save Meal", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showManualLogDialog = false },
                    modifier = Modifier.testTag("cancel_meal_btn")
                ) {
                    Text("Cancel", color = PremiumTextSecondary)
                }
            }
        )
    }

    // --- DIALOG 2: RECORD WEIGHT DIALOG ---
    if (showWeightDialog) {
        var userWeight by remember { mutableStateOf(viewModel.weightKg.toString()) }

        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Record Body Weight", fontWeight = FontWeight.Bold, color = Color.White) },
            containerColor = PremiumCardBg,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your updated body weight metrics:", fontSize = 11.sp, color = PremiumTextSecondary)
                    OutlinedTextField(
                        value = userWeight,
                        onValueChange = { userWeight = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PremiumCoral,
                            unfocusedBorderColor = PremiumBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("weight_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val wt = userWeight.toFloatOrNull()
                        if (wt != null && wt > 20f) {
                            viewModel.recordWeight(wt)
                            Toast.makeText(context, "Weight updated: $wt kg", Toast.LENGTH_SHORT).show()
                            showWeightDialog = false
                        } else {
                            Toast.makeText(context, "Please enter a valid weight number", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) {
                    Text("Close", color = PremiumTextSecondary)
                }
            }
        )
    }

    // --- DIALOG 3: UPDATE PROFILE & GOALS ---
    if (showProfileDialog) {
        var userAge by remember { mutableStateOf(viewModel.age.toString()) }
        var userWeight by remember { mutableStateOf(viewModel.weightKg.toString()) }
        var userHeight by remember { mutableStateOf(viewModel.heightCm.toString()) }
        var selectedGender by remember { mutableStateOf(viewModel.gender) }
        var selectedActivity by remember { mutableStateOf(viewModel.activityLevel) }
        var selectedObjective by remember { mutableStateOf(viewModel.fitnessObjective) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Update Profile & Target Goals", fontWeight = FontWeight.Bold, color = Color.White) },
            containerColor = PremiumCardBg,
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Personalize your health metrics to automatically calculate precision daily calorie and macronutrient targets.", fontSize = 11.sp, color = PremiumTextSecondary)
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = userAge,
                                onValueChange = { userAge = it },
                                label = { Text("Age (yrs)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f).testTag("dialog_age_field")
                            )

                            OutlinedTextField(
                                value = userWeight,
                                onValueChange = { userWeight = it },
                                label = { Text("Weight (kg)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PremiumCoral,
                                    unfocusedBorderColor = PremiumBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f).testTag("dialog_weight_field")
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = userHeight,
                            onValueChange = { userHeight = it },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PremiumCoral,
                                unfocusedBorderColor = PremiumBorder,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("dialog_height_field")
                        )
                    }

                    // Gender Selection Chips
                    item {
                        Column {
                            Text("Gender", fontSize = 11.sp, color = PremiumTextSecondary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Male", "Female").forEach { gen ->
                                    val isSel = selectedGender == gen
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSel) PremiumCoral else PremiumCardBgSecondary)
                                            .border(1.dp, if (isSel) PremiumCoral else PremiumBorder, RoundedCornerShape(10.dp))
                                            .clickable { selectedGender = gen }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(gen, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Activity Level Selection Dropdown or Chips
                    item {
                        Column {
                            Text("Activity Level", fontSize = 11.sp, color = PremiumTextSecondary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            val levels = listOf("Sedentary", "Lightly Active", "Moderately Active", "Very Active")
                            levels.chunked(2).forEach { rowLevels ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowLevels.forEach { lvl ->
                                        val isSel = selectedActivity == lvl
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSel) PremiumCoral else PremiumCardBgSecondary)
                                                .border(1.dp, if (isSel) PremiumCoral else PremiumBorder, RoundedCornerShape(10.dp))
                                                .clickable { selectedActivity = lvl }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(lvl, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Fitness Objective Selection Chips
                    item {
                        Column {
                            Text("Fitness Goal", fontSize = 11.sp, color = PremiumTextSecondary, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            val goals = listOf("Weight Loss", "Maintain Weight", "Muscle Gain")
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                goals.forEach { obj ->
                                    val isSel = selectedObjective == obj
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSel) PremiumCoral else PremiumCardBgSecondary)
                                            .border(1.dp, if (isSel) PremiumCoral else PremiumBorder, RoundedCornerShape(10.dp))
                                            .clickable { selectedObjective = obj }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(obj, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ageVal = userAge.toIntOrNull()
                        val wtVal = userWeight.toFloatOrNull()
                        val htVal = userHeight.toFloatOrNull()

                        if (ageVal != null && wtVal != null && htVal != null && ageVal > 0 && wtVal > 20f && htVal > 50f) {
                            viewModel.updateCalculatorSettings(
                                newAge = ageVal,
                                newWeight = wtVal,
                                newHeight = htVal,
                                newGender = selectedGender,
                                newActivityLevel = selectedActivity,
                                newObjective = selectedObjective
                            )
                            Toast.makeText(context, "Calorie & macro targets updated!", Toast.LENGTH_SHORT).show()
                            showProfileDialog = false
                        } else {
                            Toast.makeText(context, "Please verify all numeric inputs.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral)
                ) {
                    Text("Save Goals", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Cancel", color = PremiumTextSecondary)
                }
            }
        )
    }

    // --- DIALOG 4: CONFIRM DAILY RESET ---
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset Today's Progress?", fontWeight = FontWeight.Bold, color = Color.White) },
            containerColor = PremiumCardBg,
            text = {
                Text(
                    text = "Are you sure you want to reset your daily calorie summary? This action will clear all logged meals, foods, active water intake, and daily steps count.",
                    fontSize = 14.sp,
                    color = PremiumTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetDaily()
                        Toast.makeText(context, "Daily calorie summary reset successfully!", Toast.LENGTH_SHORT).show()
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumCoral)
                ) {
                    Text("Yes, Reset", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel", color = PremiumTextSecondary)
                }
            }
        )
    }
}

@Composable
fun ProfileTag(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PremiumCardBg)
            .border(1.dp, PremiumBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PremiumCoral,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatProgressRow(
    label: String,
    value: String,
    color: Color,
    fraction: Float
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PremiumTextSecondary)
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.05f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun MacroColCard(
    label: String,
    eaten: Int,
    goal: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val progress = if (goal > 0) eaten.toFloat() / goal.toFloat() else 0f
    
    PremiumCard(
        modifier = modifier,
        backgroundColor = PremiumCardBg
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = PremiumTextSecondary
            )
            Text(
                text = "${eaten}g",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Text(
                text = "of ${goal}g",
                fontSize = 10.sp,
                color = PremiumTextSecondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TrackerTileRow(
    title: String,
    subtitle: String,
    emoji: String,
    iconColor: Color,
    onActionClick: () -> Unit,
    actionLabel: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    PremiumCard(
        modifier = modifier.fillMaxWidth().testTag(testTag)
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 20.sp)
                }

                Column {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = PremiumTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(containerColor = iconColor.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = iconColor
                )
            }
        }
    }
}

@Composable
fun ReminderItem(
    title: String,
    time: String,
    isChecked: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isChecked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isChecked) PremiumProteinGreen else PremiumTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isChecked) PremiumTextSecondary else Color.White
            )
        }
        Text(
            text = time,
            fontSize = 10.sp,
            color = PremiumTextSecondary,
            fontWeight = FontWeight.Bold
        )
    }
}

internal data class TempMealItem(
    val name: String,
    val weight: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fats: Int
)

internal data class SimpleFoodItem(
    val name: String,
    val weight: String,
    val calories: String,
    val protein: String
)

@Composable
fun LogRowItem(
    log: LogEntry,
    onDeleteClick: () -> Unit
) {
    val isFood = log.type == "food_analysis"
    val icon = if (isFood) "🍎" else "⚡"
    val accentColor = if (isFood) PremiumCoral else PremiumProteinGreen
    val timeLabel = remember(log.timestamp) {
        val sdf = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
        sdf.format(java.util.Date(log.timestamp))
    }

    // Parse the sub-items breakdown if it exists
    val parsedItems = remember(log.breakdownJson) {
        try {
            if (log.breakdownJson.isNotBlank() && log.breakdownJson != "[]") {
                val adapter = com.squareup.moshi.Moshi.Builder().build().adapter(List::class.java)
                val rawList = adapter.fromJson(log.breakdownJson) as? List<Map<String, Any>>
                rawList?.map {
                    SimpleFoodItem(
                        name = it["item"]?.toString() ?: "",
                        weight = it["weight"]?.toString() ?: "",
                        calories = it["calories"]?.toString() ?: "",
                        protein = it["protein"]?.toString() ?: ""
                    )
                } ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    PremiumCard(
        modifier = Modifier.fillMaxWidth().testTag("log_row_item_${log.id}"),
        backgroundColor = PremiumCardBg
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(icon, fontSize = 18.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(2.dp))
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = timeLabel,
                            fontSize = 10.sp,
                            color = PremiumTextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                        
                        if (isFood && (log.protein.isNotBlank() || log.carbs.isNotBlank() || log.fats.isNotBlank())) {
                            Text("•", fontSize = 10.sp, color = PremiumBorder)
                            Text(
                                text = "P: ${log.protein} | C: ${log.carbs} | F: ${log.fats}",
                                fontSize = 10.sp,
                                color = PremiumTextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Render sub-items if present
                    if (parsedItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp)
                        ) {
                            parsedItems.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "• ${item.name} (${item.weight})",
                                        fontSize = 11.sp,
                                        color = PremiumTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = item.calories,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PremiumTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isFood) "+${log.primaryMetric}" else "-${log.primaryMetric}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isFood) PremiumCoralLight else PremiumProteinGreen
                )
                
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(28.dp).testTag("delete_log_btn_${log.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete entry",
                        tint = PremiumFatsRed.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
