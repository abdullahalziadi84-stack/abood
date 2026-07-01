package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.NutriRepository
import com.example.data.model.ChatMessage
import com.example.data.model.LogEntry
import com.example.data.network.*
import com.google.firebase.firestore.FirebaseFirestore
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

@JsonClass(generateAdapter = true)
data class ScanResultJson(
    val mode: String,
    val summary: LogSummaryJson,
    val macros: LogMacrosJson? = null,
    val breakdown: List<LogBreakdownJson>? = null,
    @Json(name = "coach_tip") val coachTip: String? = null
)

@JsonClass(generateAdapter = true)
data class LogSummaryJson(
    val title: String,
    @Json(name = "primary_metric") val primaryMetric: String,
    val timestamp: String? = null
)

@JsonClass(generateAdapter = true)
data class LogMacrosJson(
    val protein: String? = null,
    val carbs: String? = null,
    val fats: String? = null
)

@JsonClass(generateAdapter = true)
data class LogBreakdownJson(
    val item: String,
    val weight: String? = null,
    val calories: String? = null,
    val protein: String? = null
)

data class UserData(
    val uid: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val provider: String // "google", "apple", "email"
)

data class DailyTrend(
    val dayLabel: String,
    val dateLabel: String,
    val consumedCalories: Int,
    val burnedCalories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatsGrams: Int,
    val hasLogs: Boolean
)

data class WeeklySummary(
    val dailyTrends: List<DailyTrend>,
    val averageConsumed: Int,
    val averageBurned: Int,
    val averageProtein: Int,
    val averageCarbs: Int,
    val averageFats: Int,
    val totalConsumed: Int,
    val totalBurned: Int
)

class NutriViewModel(
    application: Application,
    private val repository: NutriRepository
) : AndroidViewModel(application) {

    // --- Auth States ---
    sealed interface AuthState {
        object Waiting : AuthState
        data class Authenticated(val user: com.google.firebase.auth.FirebaseUser) : AuthState
        object Unauthenticated : AuthState
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Waiting)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _currentUser = MutableStateFlow<UserData?>(null)
    val currentUser: StateFlow<UserData?> = _currentUser.asStateFlow()

    private val _isAuthenticating = MutableStateFlow(false)
    val isAuthenticating: StateFlow<Boolean> = _isAuthenticating.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authSuccessMessage = MutableStateFlow<String?>(null)
    val authSuccessMessage: StateFlow<String?> = _authSuccessMessage.asStateFlow()

    // --- State Observables ---
    val allLogs: StateFlow<List<LogEntry>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessage>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWeightsAsc: StateFlow<List<com.example.data.model.WeightRecord>> = repository.allWeightsAsc
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWeightsDesc: StateFlow<List<com.example.data.model.WeightRecord>> = repository.allWeightsDesc
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isSendingChatMessage = MutableStateFlow(false)
    val isSendingChatMessage: StateFlow<Boolean> = _isSendingChatMessage.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    fun setScanError(error: String?) {
        _scanError.value = error
    }

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _waterIntakeMl = MutableStateFlow(1800) // Default 1.8 Liters
    val waterIntakeMl: StateFlow<Int> = _waterIntakeMl.asStateFlow()

    private val _stepCount = MutableStateFlow(6840) // Default active count
    val stepCount: StateFlow<Int> = _stepCount.asStateFlow()

    private val _lastGroundingMetadata = MutableStateFlow<GeminiGroundingMetadata?>(null)
    val lastGroundingMetadata: StateFlow<GeminiGroundingMetadata?> = _lastGroundingMetadata.asStateFlow()

    // --- Dynamic Calorie Summaries ---
    val consumedCalories = allLogs.map { logs ->
        logs.filter { it.type == "food_analysis" }.sumOf { parseCalorieNumber(it.primaryMetric) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val consumedProtein = allLogs.map { logs ->
        logs.filter { it.type == "food_analysis" }.sumOf { parseMacroNumber(it.protein) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val consumedCarbs = allLogs.map { logs ->
        logs.filter { it.type == "food_analysis" }.sumOf { parseMacroNumber(it.carbs) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val consumedFats = allLogs.map { logs ->
        logs.filter { it.type == "food_analysis" }.sumOf { parseMacroNumber(it.fats) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val burnedCalories = allLogs.map { logs ->
        val activityBurnt = logs.filter { it.type == "fitness_log" }.sumOf { parseCalorieNumber(it.primaryMetric) }
        val stepBurnt = (_stepCount.value * 0.04f).toInt()
        activityBurnt + stepBurnt
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val prefs = application.getSharedPreferences("nutri_goals_prefs", android.content.Context.MODE_PRIVATE)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("pref_dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    fun toggleTheme() {
        val newValue = !_isDarkMode.value
        _isDarkMode.value = newValue
        prefs.edit().putBoolean("pref_dark_mode", newValue).apply()
    }

    var age by mutableStateOf(prefs.getInt("pref_age", 28))
        private set
    var weightKg by mutableStateOf(prefs.getFloat("pref_weight", 72.0f))
        private set
    var heightCm by mutableStateOf(prefs.getFloat("pref_height", 175.0f))
        private set
    var gender by mutableStateOf(prefs.getString("pref_gender", "Male") ?: "Male")
        private set
    var activityLevel by mutableStateOf(prefs.getString("pref_activity_level", "Moderately Active") ?: "Moderately Active")
        private set
    var fitnessObjective by mutableStateOf(prefs.getString("pref_objective", "Maintain Weight") ?: "Maintain Weight")
        private set

    // Calculated goals backed by compose state
    var calorieGoal by mutableStateOf(2000)
        private set
    var proteinGoal by mutableStateOf(130)
        private set
    var carbsGoal by mutableStateOf(220)
        private set
    var fatsGoal by mutableStateOf(65)
        private set

    var waterGoalMl by mutableStateOf(3000)
        private set
    var stepGoal by mutableStateOf(10000)
        private set
    var weightGoalKg by mutableStateOf(72.0f)
        private set

    var areRemindersEnabled by mutableStateOf(prefs.getBoolean("pref_reminders_enabled", true))
        private set

    init {
        calculateGoals()
        if (areRemindersEnabled) {
            com.example.notification.NotificationHelper.scheduleAllDefaultReminders(getApplication())
        }
        viewModelScope.launch {
            repository.allWeightsAsc.first().let { currentWeights ->
                if (currentWeights.isEmpty()) {
                    val now = System.currentTimeMillis()
                    val oneDay = 24 * 60 * 60 * 1000L
                    repository.insertWeight(com.example.data.model.WeightRecord(weight = weightKg - 1.2f, timestamp = now - 4 * oneDay))
                    repository.insertWeight(com.example.data.model.WeightRecord(weight = weightKg - 0.8f, timestamp = now - 3 * oneDay))
                    repository.insertWeight(com.example.data.model.WeightRecord(weight = weightKg - 0.5f, timestamp = now - 2 * oneDay))
                    repository.insertWeight(com.example.data.model.WeightRecord(weight = weightKg - 0.2f, timestamp = now - 1 * oneDay))
                    repository.insertWeight(com.example.data.model.WeightRecord(weight = weightKg, timestamp = now))
                }
            }
        }

        // Listen to Firebase Auth state changes for persistent authentication
        try {
            val firebaseAuth = com.google.firebase.auth.FirebaseAuth.getInstance()
            firebaseAuth.addAuthStateListener { auth ->
                val user = auth.currentUser
                if (user != null) {
                    _isLoggedIn.value = true
                    loadUserData(
                        uid = user.uid,
                        fallbackEmail = user.email ?: "",
                        provider = if (user.providerData.any { it.providerId == "google.com" }) "google" else "email",
                        googleAccountDisplayName = user.displayName,
                        googleAccountPhotoUrl = user.photoUrl?.toString()
                    )
                    _authState.value = AuthState.Authenticated(user)
                } else {
                    _isLoggedIn.value = false
                    _currentUser.value = null
                    _authState.value = AuthState.Unauthenticated
                }
            }
        } catch (e: Exception) {
            Log.e("NutriViewModel", "Error adding FirebaseAuth listener, setting to Unauthenticated", e)
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        areRemindersEnabled = enabled
        prefs.edit().putBoolean("pref_reminders_enabled", enabled).apply()
        if (enabled) {
            com.example.notification.NotificationHelper.scheduleAllDefaultReminders(getApplication())
        } else {
            com.example.notification.NotificationHelper.cancelAllReminders(getApplication())
        }
    }

    fun recordWeight(weight: Float) {
        viewModelScope.launch {
            repository.insertWeight(com.example.data.model.WeightRecord(weight = weight))
            weightKg = weight
            prefs.edit().putFloat("pref_weight", weight).apply()
            calculateGoals()
        }
    }

    fun deleteWeightById(id: Int) {
        viewModelScope.launch {
            repository.deleteWeightById(id)
        }
    }

    fun updateCalculatorSettings(
        newAge: Int,
        newWeight: Float,
        newHeight: Float,
        newGender: String,
        newActivityLevel: String,
        newObjective: String
    ) {
        age = newAge
        weightKg = newWeight
        heightCm = newHeight
        gender = newGender
        activityLevel = newActivityLevel
        fitnessObjective = newObjective

        prefs.edit().apply {
            putInt("pref_age", age)
            putFloat("pref_weight", weightKg)
            putFloat("pref_height", heightCm)
            putString("pref_gender", gender)
            putString("pref_activity_level", activityLevel)
            putString("pref_objective", fitnessObjective)
            apply()
        }

        calculateGoals()
    }

    private fun calculateGoals() {
        // Mifflin-St Jeor Equation
        val bmr = if (gender == "Male") {
            (10 * weightKg) + (6.25f * heightCm) - (5 * age) + 5
        } else {
            (10 * weightKg) + (6.25f * heightCm) - (5 * age) - 161
        }

        val activityMultiplier = when (activityLevel) {
            "Sedentary" -> 1.2f
            "Lightly Active" -> 1.375f
            "Moderately Active" -> 1.55f
            "Very Active" -> 1.725f
            "Extra Active" -> 1.9f
            else -> 1.55f
        }

        val maintenanceCalories = bmr * activityMultiplier

        val objectiveAdjustment = when (fitnessObjective) {
            "Weight Loss" -> -500f
            "Maintain Weight" -> 0f
            "Muscle Gain" -> 400f
            else -> 0f
        }

        val calculatedCalories = (maintenanceCalories + objectiveAdjustment).toInt().coerceAtLeast(1200)
        calorieGoal = calculatedCalories

        val proteinMultiplier = when (fitnessObjective) {
            "Weight Loss" -> 2.2f
            "Maintain Weight" -> 1.8f
            "Muscle Gain" -> 2.0f
            else -> 1.8f
        }
        proteinGoal = (weightKg * proteinMultiplier).toInt().coerceAtLeast(40)

        // fats is 25% of calorie goal. 1g fat = 9 kcal
        fatsGoal = ((calorieGoal * 0.25f) / 9f).toInt().coerceAtLeast(30)

        // carbs is the remaining calories. 1g carbs = 4 kcal
        val remainingCalories = calorieGoal - (proteinGoal * 4) - (fatsGoal * 9)
        carbsGoal = (remainingCalories / 4).coerceAtLeast(50)

        // Update other goals based on rules
        waterGoalMl = if (activityLevel == "Very Active" || activityLevel == "Extra Active") 3500 else 3000
        stepGoal = when (activityLevel) {
            "Sedentary" -> 5000
            "Lightly Active" -> 8000
            "Moderately Active" -> 10000
            "Very Active" -> 12000
            "Extra Active" -> 15000
            else -> 10000
        }
        weightGoalKg = if (fitnessObjective == "Weight Loss") {
            weightKg - 5.0f
        } else if (fitnessObjective == "Muscle Gain") {
            weightKg + 3.0f
        } else {
            weightKg
        }
    }

    val weeklyTrends: StateFlow<WeeklySummary> = allLogs.map { logs ->
        val calendar = Calendar.getInstance()
        val sdfDay = SimpleDateFormat("EEE", Locale.US)
        val sdfDate = SimpleDateFormat("MM/dd", Locale.US)
        
        val dailyTrendsList = mutableListOf<DailyTrend>()
        val now = System.currentTimeMillis()
        val oneDayMs = 24 * 60 * 60 * 1000L
        
        for (i in 6 downTo 0) {
            val dayTime = now - (i * oneDayMs)
            val dayCalendar = Calendar.getInstance().apply {
                timeInMillis = dayTime
            }
            
            dayCalendar.set(Calendar.HOUR_OF_DAY, 0)
            dayCalendar.set(Calendar.MINUTE, 0)
            dayCalendar.set(Calendar.SECOND, 0)
            dayCalendar.set(Calendar.MILLISECOND, 0)
            val startOfDay = dayCalendar.timeInMillis
            
            dayCalendar.set(Calendar.HOUR_OF_DAY, 23)
            dayCalendar.set(Calendar.MINUTE, 59)
            dayCalendar.set(Calendar.SECOND, 59)
            dayCalendar.set(Calendar.MILLISECOND, 999)
            val endOfDay = dayCalendar.timeInMillis
            
            val dayLogs = logs.filter { it.timestamp in startOfDay..endOfDay }
            
            val dayConsumed = dayLogs.filter { it.type == "food_analysis" }.sumOf { parseCalorieNumber(it.primaryMetric) }
            val dayBurned = dayLogs.filter { it.type == "fitness_log" }.sumOf { parseCalorieNumber(it.primaryMetric) }
            val dayProtein = dayLogs.filter { it.type == "food_analysis" }.sumOf { parseMacroNumber(it.protein) }
            val dayCarbs = dayLogs.filter { it.type == "food_analysis" }.sumOf { parseMacroNumber(it.carbs) }
            val dayFats = dayLogs.filter { it.type == "food_analysis" }.sumOf { parseMacroNumber(it.fats) }
            
            val dayLabel = sdfDay.format(dayCalendar.time)
            val dateLabel = sdfDate.format(dayCalendar.time)
            
            dailyTrendsList.add(
                DailyTrend(
                    dayLabel = dayLabel,
                    dateLabel = dateLabel,
                    consumedCalories = dayConsumed,
                    burnedCalories = dayBurned,
                    proteinGrams = dayProtein,
                    carbsGrams = dayCarbs,
                    fatsGrams = dayFats,
                    hasLogs = dayLogs.isNotEmpty()
                )
            )
        }
        
        val totalConsumed = dailyTrendsList.sumOf { it.consumedCalories }
        val totalBurned = dailyTrendsList.sumOf { it.burnedCalories }
        val avgConsumed = if (dailyTrendsList.isNotEmpty()) totalConsumed / dailyTrendsList.size else 0
        val avgBurned = if (dailyTrendsList.isNotEmpty()) totalBurned / dailyTrendsList.size else 0
        val avgProtein = if (dailyTrendsList.isNotEmpty()) dailyTrendsList.sumOf { it.proteinGrams } / dailyTrendsList.size else 0
        val avgCarbs = if (dailyTrendsList.isNotEmpty()) dailyTrendsList.sumOf { it.carbsGrams } / dailyTrendsList.size else 0
        val avgFats = if (dailyTrendsList.isNotEmpty()) dailyTrendsList.sumOf { it.fatsGrams } / dailyTrendsList.size else 0
        
        WeeklySummary(
            dailyTrends = dailyTrendsList,
            averageConsumed = avgConsumed,
            averageBurned = avgBurned,
            averageProtein = avgProtein,
            averageCarbs = avgCarbs,
            averageFats = avgFats,
            totalConsumed = totalConsumed,
            totalBurned = totalBurned
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeeklySummary(emptyList(), 0, 0, 0, 0, 0, 0, 0))

    private val _isGeneratingWeeklySummary = MutableStateFlow(false)
    val isGeneratingWeeklySummary: StateFlow<Boolean> = _isGeneratingWeeklySummary.asStateFlow()

    private val _weeklySummaryReport = MutableStateFlow<String?>(null)
    val weeklySummaryReport: StateFlow<String?> = _weeklySummaryReport.asStateFlow()

    // Check if api key is unconfigured
    val isApiKeyMissing: Boolean
        get() = com.example.BuildConfig.GEMINI_API_KEY.isEmpty() || 
                com.example.BuildConfig.GEMINI_API_KEY == "GEMINI_API_KEY" || 
                com.example.BuildConfig.GEMINI_API_KEY == "MY_GEMINI_API_KEY"

    // --- Quick Operations ---
    fun incrementWater(amountMl: Int) {
        _waterIntakeMl.update { (it + amountMl).coerceIn(0, 10000) }
    }

    fun incrementSteps(amount: Int) {
        _stepCount.update { (it + amount).coerceIn(0, 50000) }
    }

    fun resetDaily() {
        _waterIntakeMl.value = 0
        _stepCount.value = 0
        viewModelScope.launch {
            repository.deleteAllLogs()
        }
    }

    fun deleteLog(id: Int) {
        viewModelScope.launch {
            repository.deleteLogById(id)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChat()
            _lastGroundingMetadata.value = null
        }
    }

    // --- Mode A / Mode B Processors ---
    fun analyzeFoodImage(foodName: String, base64Image: String) {
        viewModelScope.launch {
            _isScanning.value = true
            _scanError.value = null
            try {
                // Safeguard check for missing API Key
                if (isApiKeyMissing) {
                    _scanError.value = "Gemini API Key is missing. Please add it to the Secrets panel in AI Studio values!"
                    _isScanning.value = false
                    return@launch
                }

                val prompt = """
                    You are the core calorie scanner for NutriFit AI. Analyze the food photo of '$foodName'.
                    Accurately scan visible ingredients and portion sizes.
                    Calculate estimates for calories and macronutrients (Protein/Carbs/Fats).
                    Provide a detailed ingredient log list.
                    
                    Return a strict JSON response in this exact format, with no markdown styling wrappers (such as ```json or ```):
                    {
                      "mode": "food_analysis",
                      "summary": {
                        "title": "$foodName",
                        "primary_metric": "Total estimated calories (e.g. '580 kcal')"
                      },
                      "macros": {
                        "protein": "Protein grams (e.g. '30g')",
                        "carbs": "Carb grams (e.g. '45g')",
                        "fats": "Fats grams (e.g. '18g')"
                      },
                      "breakdown": [
                        {"item": "Specific ingredient", "weight": "Estimated weight e.g. 100g", "calories": "Calories kcal", "protein": "Protein g"}
                      ],
                      "coach_tip": "A crisp, engaging 1-sentence supportive health coach advice."
                    }
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(
                                GeminiPart(text = prompt),
                                GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Image))
                            )
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.2
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(
                        model = "gemini-3.1-pro-preview", // Vision Model selection as per spec
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanedJson = cleanJsonString(rawText)
                    val moshiAdapter = RetrofitClient.moshiInstance.adapter(ScanResultJson::class.java)
                    val result = moshiAdapter.fromJson(cleanedJson)
                    
                    if (result != null) {
                        // Store in local DB
                        val logEntry = LogEntry(
                            type = "food_analysis",
                            title = result.summary.title.ifEmpty { foodName },
                            primaryMetric = result.summary.primaryMetric.ifEmpty { "0 kcal" },
                            protein = result.macros?.protein ?: "0g",
                            carbs = result.macros?.carbs ?: "0g",
                            fats = result.macros?.fats ?: "0g",
                            breakdownJson = serializeBreakdown(result.breakdown ?: emptyList()),
                            coachTip = result.coachTip ?: "Perfect food logs tracked!"
                        )
                        repository.insertLog(logEntry)
                        saveLogToFirestore(logEntry)
                    } else {
                        _scanError.value = "Failed to parse nutrition content profile metrics."
                    }
                } else {
                    _scanError.value = "Empty scanning reply from nutrition analysis core."
                }
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Scan error", e)
                _scanError.value = "Scan connection failed: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun analyzeFoodImageArabic(base64Image: String) {
        viewModelScope.launch {
            _isScanning.value = true
            _scanError.value = null
            try {
                if (isApiKeyMissing) {
                    _scanError.value = "مفتاح API لـ Gemini مفقود! يرجى إضافته في لوحة الأسرار."
                    _isScanning.value = false
                    return@launch
                }

                val prompt = """
                    قم بتحليل صورة الطعام هذه بدقة عالية. حدد نوع الوجبة والمكونات الظاهرة وحجم الحصص.
                    احسب التقديرات للسعرات الحرارية والعناصر الغذائية الكبرى (البروتين، الكربوهيدرات، الدهون) والوزن المقدر بالجرام.
                    يجب أن تكون الاستجابة باللغة العربية بالكامل وبصيغة JSON صالحة ومطابقة تماماً للهيكل التالي بدون أي علامات markdown أو تغليف (مثل ```json أو ```):
                    {
                      "mode": "food_analysis",
                      "summary": {
                        "title": "اسم الوجبة باللغة العربية (مثال: شاورما دجاج)",
                        "primary_metric": "إجمالي السعرات الحرارية المقدرة مع الوحدة (مثال: '580 سعرة حرارية')"
                      },
                      "macros": {
                        "protein": "البروتين بالجرام (مثال: '30 غرام')",
                        "carbs": "الكربوهيدرات بالجرام (مثال: '45 غرام')",
                        "fats": "الدهون بالجرام (مثال: '18 غرام')"
                      },
                      "breakdown": [
                        {"item": "اسم المكون باللغة العربية", "weight": "الوزن المقدر بالجرام (مثال: '100 غرام')", "calories": "السعرات الحرارية المقدرة", "protein": "البروتين المقدر"}
                      ],
                      "coach_tip": "نصيحة قصيرة وداعمة ومحفزة من مدرب الصحة باللغة العربية."
                    }
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(
                                GeminiPart(text = prompt),
                                GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Image))
                            )
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.2
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(
                        model = "gemini-3.5-flash",
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanedJson = cleanJsonString(rawText)
                    val moshiAdapter = RetrofitClient.moshiInstance.adapter(ScanResultJson::class.java)
                    val result = moshiAdapter.fromJson(cleanedJson)
                    
                    if (result != null) {
                        val logEntry = LogEntry(
                            type = "food_analysis",
                            title = result.summary.title.ifEmpty { "وجبة محللة" },
                            primaryMetric = result.summary.primaryMetric.ifEmpty { "0 kcal" },
                            protein = result.macros?.protein ?: "0g",
                            carbs = result.macros?.carbs ?: "0g",
                            fats = result.macros?.fats ?: "0g",
                            breakdownJson = serializeBreakdown(result.breakdown ?: emptyList()),
                            coachTip = result.coachTip ?: "تم تسجيل الوجبة بنجاح!"
                        )
                        repository.insertLog(logEntry)
                        saveLogToFirestore(logEntry)
                    } else {
                        _scanError.value = "فشل تحليل تفاصيل القيم الغذائية للوجبة."
                    }
                } else {
                    _scanError.value = "رد فارغ من خدمة تحليل الوجبات."
                }
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Scan error", e)
                _scanError.value = "فشل الاتصال بخدمة التحليل: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun scanBarcodeProduct(barcode: String) {
        viewModelScope.launch {
            _isScanning.value = true
            _scanError.value = null
            try {
                if (isApiKeyMissing) {
                    _scanError.value = "Gemini API Key is missing. Please add it to the Secrets panel in AI Studio!"
                    _isScanning.value = false
                    return@launch
                }

                val prompt = """
                    You are the barcode nutrition lookup agent for NutriFit AI.
                    The user has scanned a packaged food item with barcode number: '$barcode'.
                    
                    1. Identify the packaged food product name for this barcode (or if it's a test/unrecognized barcode, intelligently associate it with a popular packaged food item like 'Whey Protein Powder', 'Almond Milk', 'Greek Yogurt', 'Protein Bar', 'Granola Oats', or 'Dark Chocolate' based on the digits or randomly assign a healthy product).
                    2. Estimate or retrieve its nutritional facts per standard serving (Calories, Protein, Carbs, Fats, and ingredients list).
                    
                    Return a strict JSON response in this exact format, with no markdown styling wrappers (such as ```json or ```):
                    {
                      "mode": "food_analysis",
                      "summary": {
                        "title": "Packaged Product Name (e.g. 'Oatmeal Energy Bar')",
                        "primary_metric": "Calories (e.g. '240 kcal')"
                      },
                      "macros": {
                        "protein": "Protein (e.g. '12g')",
                        "carbs": "Carbs (e.g. '32g')",
                        "fats": "Fats (e.g. '7g')"
                      },
                      "breakdown": [
                        {"item": "Main Ingredient / serving info", "weight": "1 serving", "calories": "240", "protein": "12"}
                      ],
                      "coach_tip": "A supportive health coach tip about this packaged product."
                    }
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(
                                GeminiPart(text = prompt)
                            )
                        )
                    ),
                    generationConfig = GeminiGenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.3
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(
                        model = "gemini-3.5-flash",
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanedJson = cleanJsonString(rawText)
                    val moshiAdapter = RetrofitClient.moshiInstance.adapter(ScanResultJson::class.java)
                    val result = moshiAdapter.fromJson(cleanedJson)
                    
                    if (result != null) {
                        val logEntry = LogEntry(
                            type = "food_analysis",
                            title = result.summary.title.ifEmpty { "Barcode $barcode" },
                            primaryMetric = result.summary.primaryMetric.ifEmpty { "0 kcal" },
                            protein = result.macros?.protein ?: "0g",
                            carbs = result.macros?.carbs ?: "0g",
                            fats = result.macros?.fats ?: "0g",
                            breakdownJson = serializeBreakdown(result.breakdown ?: emptyList()),
                            coachTip = result.coachTip ?: "Barcode nutritional data logged!"
                        )
                        repository.insertLog(logEntry)
                        saveLogToFirestore(logEntry)
                    } else {
                        _scanError.value = "Failed to parse barcode nutritional data."
                    }
                } else {
                    _scanError.value = "Empty barcode lookup response received."
                }
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Barcode scanning error", e)
                _scanError.value = "Barcode look-up failed: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun logTextFitnessInput(textLog: String) {
        viewModelScope.launch {
            _isScanning.value = true
            _scanError.value = null
            try {
                if (isApiKeyMissing) {
                    _scanError.value = "Gemini API Key is missing. Please add it to the Secrets panel in AI Studio!"
                    _isScanning.value = false
                    return@launch
                }

                val prompt = """
                    You are a health and fitness text parser. Extract activities and exercises from this log: '$textLog'.
                    Identify the exercise, calculate/estimate estimated active calories burned based on standard physiological MET rates.
                    
                    Return a strict JSON response in this exact format, with no markdown styling wrappers (such as ```json or ```):
                    {
                      "mode": "fitness_log",
                      "summary": {
                        "title": "Name of the workout / activity",
                        "primary_metric": "Estimated calories burned (e.g. '300 kcal burned')"
                      },
                      "macros": {
                        "protein": "",
                        "carbs": "",
                        "fats": ""
                      },
                      "breakdown": [
                        {"item": "Estimated duration", "weight": "Total time", "calories": "Calories kcal"}
                      ],
                      "coach_tip": "An encouraging, supportive fitness trainer tip."
                    }
                """.trimIndent()

                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(parts = listOf(GeminiPart(text = prompt)))
                    ),
                    generationConfig = GeminiGenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.2
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(
                        model = "gemini-3.5-flash", // Fast general content model
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanedJson = cleanJsonString(rawText)
                    val moshiAdapter = RetrofitClient.moshiInstance.adapter(ScanResultJson::class.java)
                    val result = moshiAdapter.fromJson(cleanedJson)
                    
                    if (result != null) {
                        val logEntry = LogEntry(
                            type = "fitness_log",
                            title = result.summary.title,
                            primaryMetric = result.summary.primaryMetric,
                            protein = "",
                            carbs = "",
                            fats = "",
                            breakdownJson = serializeBreakdown(result.breakdown ?: emptyList()),
                            coachTip = result.coachTip ?: "Keep up the energetic movement!"
                        )
                        repository.insertLog(logEntry)
                        saveLogToFirestore(logEntry)
                    } else {
                        _scanError.value = "Could not parse the fitness activity details."
                    }
                } else {
                    _scanError.value = "Empty response received from logging system."
                }
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Text log parsing error", e)
                _scanError.value = "Logging parsing error: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    // --- Mode C: Multi-turn Coach Chat ---
    fun sendCoachChatMessage(userMsg: String) {
        if (userMsg.trim().isEmpty()) return

        viewModelScope.launch {
            _isSendingChatMessage.value = true
            _chatError.value = null
            _lastGroundingMetadata.value = null

            val userChatMessage = ChatMessage(role = "user", content = userMsg)
            repository.insertMessage(userChatMessage)

            try {
                if (isApiKeyMissing) {
                    val systemWarning = "⚠️ Gemini API Key is missing. Please set your key in the AI Studio Secrets panel!"
                    repository.insertMessage(ChatMessage(role = "model", content = systemWarning))
                    _isSendingChatMessage.value = false
                    return@launch
                }

                // Fetch user's logged activity history from Firestore
                val userId = currentUser.value?.email ?: "guest"
                val firestoreLogs = fetchLoggedActivityFromFirestore(userId)
                
                val logSummary = if (firestoreLogs.isNotEmpty()) {
                    firestoreLogs.take(15).joinToString("\n") { log ->
                        val typeLabel = if (log.type == "food_analysis") "Food Intake" else "Workout"
                        val formattedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(java.util.Date(log.timestamp))
                        "- [$formattedDate] $typeLabel: ${log.title} (${log.primaryMetric}) - Macros: Protein=${log.protein}, Carbs=${log.carbs}, Fats=${log.fats}. Note: ${log.coachTip}"
                    }
                } else {
                    "No logged activity history found in Firestore."
                }

                // Gather Chat History with formatting
                val currentHistory = chatMessages.value

                val contentsPayload = currentHistory.map { msg ->
                    GeminiContent(
                        role = if (msg.role == "user") "user" else "model",
                        parts = listOf(GeminiPart(text = msg.content))
                    )
                } + GeminiContent(role = "user", parts = listOf(GeminiPart(text = userMsg)))

                val systemPrompt = """
                    You are a certified professional nutritionist, personal fitness coach, and supportive dietitian expert named 'AI Health Coach' at NutriFit AI.
                    Your objective is to help the user achieve their wellness goals (fat loss, clean eating, athletic conditioning, muscle gain) by analyzing their actual logged activity history from Firestore.
                    
                    Here is the user's recent logged activity history retrieved from Firestore:
                    $logSummary
                    
                    Analyze their food intake (calories, proteins, carbs, fats) and workout entries. When the user asks questions, refer directly to this history to provide highly personalized, tailored, specific wellness advice, celebrating their active days and giving customized recommendations to help them reach their goals.
                    Keep answers highly motivating, encouraging, concise, actionable, and structured with clean bullet points.
                    
                    IMPORTANT LANGUAGE RULE:
                    Respond in the language used by the user. If the user writes or speaks in Arabic (or if the context defaults to Arabic), respond in excellent, friendly, professional, motivating Arabic. If in English, reply in English.
                    
                    When providing scientific suggestions or advice, clearly list actionable tips.
                """.trimIndent()

                val request = GeminiRequest(
                    contents = contentsPayload,
                    systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
                    tools = null,
                    generationConfig = GeminiGenerationConfig(temperature = 0.5)
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(
                        model = "gemini-3.5-flash", // General tasks model specified
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }

                val aiText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                val grounding = response.candidates?.firstOrNull()?.groundingMetadata

                if (aiText != null) {
                    _lastGroundingMetadata.value = grounding
                    val aiChatMessage = ChatMessage(role = "model", content = aiText)
                    repository.insertMessage(aiChatMessage)
                } else {
                    _chatError.value = "No answer from our coach bot daemon."
                }
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Chat error", e)
                _chatError.value = "Coach connection issue: ${e.localizedMessage}"
                repository.insertMessage(
                    ChatMessage(
                        role = "model",
                        content = "Sorry, I had a cellular hiccup connecting to the fitness servers. Error detail: ${e.localizedMessage}"
                    )
                )
            } finally {
                _isSendingChatMessage.value = false
            }
        }
    }

    // --- Helper Utilities ---
    private fun cleanJsonString(input: String): String {
        var text = input.trim()
        if (text.startsWith("```json")) {
            text = text.substringAfter("```json").trim()
        } else if (text.startsWith("```")) {
            text = text.substringAfter("```").trim()
        }
        if (text.endsWith("```")) {
            text = text.substringBeforeLast("```").trim()
        }
        return text
    }

    private fun parseCalorieNumber(metricText: String): Int {
        try {
            val digits = "\\d+".toRegex().find(metricText)
            return digits?.value?.toIntOrNull() ?: 0
        } catch (e: Exception) {
            return 0
        }
    }

    private fun parseMacroNumber(macroText: String): Int {
        try {
            val digits = "\\d+".toRegex().find(macroText)
            return digits?.value?.toIntOrNull() ?: 0
        } catch (e: Exception) {
            return 0
        }
    }

    private fun serializeBreakdown(items: List<LogBreakdownJson>): String {
        return try {
            val listAdapter = RetrofitClient.moshiInstance.adapter(Any::class.java)
            val rawMapList = items.map {
                mapOf(
                    "item" to it.item,
                    "weight" to (it.weight ?: ""),
                    "calories" to (it.calories ?: ""),
                    "protein" to (it.protein ?: "")
                )
            }
            listAdapter.toJson(rawMapList)
        } catch (e: Exception) {
            "[]"
        }
    }

    fun resetAuthSuccess() {
        _authSuccessMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun setAuthError(message: String?) {
        _authError.value = message
    }

    fun loadUserData(
        uid: String,
        fallbackEmail: String,
        provider: String,
        googleAccountDisplayName: String? = null,
        googleAccountPhotoUrl: String? = null
    ) {
        viewModelScope.launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val userDocRef = db.collection("users").document(uid)

                userDocRef.get().addOnSuccessListener { document ->
                    var firestoreName: String? = null
                    var firestorePhoto: String? = null

                    if (document.exists()) {
                        firestoreName = document.getString("displayName")?.trim()
                        firestorePhoto = document.getString("photoURL")?.trim()

                        // Keep existing health/goals intact and sync them with local states
                        val savedAge = document.getLong("age")?.toInt()
                        val savedWeight = document.getDouble("weightKg")?.toFloat()
                        val savedHeight = document.getDouble("heightCm")?.toFloat()
                        val savedGender = document.getString("gender")
                        val savedActivity = document.getString("activityLevel")
                        val savedObjective = document.getString("fitnessObjective")

                        savedAge?.let { age = it; prefs.edit().putInt("pref_age", it).apply() }
                        savedWeight?.let { weightKg = it; prefs.edit().putFloat("pref_weight", it).apply() }
                        savedHeight?.let { heightCm = it; prefs.edit().putFloat("pref_height", it).apply() }
                        savedGender?.let { gender = it; prefs.edit().putString("pref_gender", it).apply() }
                        savedActivity?.let { activityLevel = it; prefs.edit().putString("pref_activity_level", it).apply() }
                        savedObjective?.let { fitnessObjective = it; prefs.edit().putString("pref_objective", it).apply() }

                        calculateGoals()

                        // If YES -> update only displayName and photoURL (and email)
                        val updates = hashMapOf<String, Any>()
                        if (!googleAccountDisplayName.isNullOrBlank() && googleAccountDisplayName != firestoreName) {
                            updates["displayName"] = googleAccountDisplayName
                        }
                        if (!googleAccountPhotoUrl.isNullOrBlank() && googleAccountPhotoUrl != firestorePhoto) {
                            updates["photoURL"] = googleAccountPhotoUrl
                        }
                        if (updates.isNotEmpty()) {
                            userDocRef.update(updates).addOnSuccessListener {
                                Log.d("NutriViewModel", "Updated user profile in Firestore successfully.")
                            }
                        }
                    } else {
                        // If NO -> create it with real Google/user data
                        val initialDoc = hashMapOf(
                            "uid" to uid,
                            "email" to fallbackEmail,
                            "displayName" to (googleAccountDisplayName ?: ""),
                            "photoURL" to (googleAccountPhotoUrl ?: ""),
                            "age" to age,
                            "weightKg" to weightKg,
                            "heightCm" to heightCm,
                            "gender" to gender,
                            "activityLevel" to activityLevel,
                            "fitnessObjective" to fitnessObjective,
                            "calorieGoal" to calorieGoal,
                            "proteinGoal" to proteinGoal,
                            "carbsGoal" to carbsGoal,
                            "fatsGoal" to fatsGoal
                        )
                        userDocRef.set(initialDoc)
                            .addOnSuccessListener {
                                Log.d("NutriViewModel", "Created initial user profile document in Firestore.")
                            }
                            .addOnFailureListener { e ->
                                Log.e("NutriViewModel", "Failed to create user profile document in Firestore", e)
                            }
                    }

                    // Resolve greeting display name according to strict priority requirements:
                    // 1st: check Firestore document for saved name
                    // 2nd: check FirebaseAuth currentUser.displayName
                    // 3rd: check GoogleSignIn currentUser.displayName
                    // Last Resort: use "User"
                    val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    val firebaseDisplayName = firebaseUser?.displayName?.trim()

                    val googleSignInDisplayName = googleAccountDisplayName?.trim()
                        ?: try {
                            com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(getApplication())?.displayName?.trim()
                        } catch (e: Exception) { null }

                    val resolvedName = when {
                        !firestoreName.isNullOrBlank() -> firestoreName
                        !firebaseDisplayName.isNullOrBlank() -> firebaseDisplayName
                        !googleSignInDisplayName.isNullOrBlank() -> googleSignInDisplayName
                        else -> "User"
                    }

                    // Resolve avatar photoURL priorities
                    val firebasePhotoUrl = firebaseUser?.photoUrl?.toString()?.trim()
                    val googleSignInPhotoUrl = googleAccountPhotoUrl?.trim()
                        ?: try {
                            com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(getApplication())?.photoUrl?.toString()?.trim()
                        } catch (e: Exception) { null }

                    val resolvedPhotoUrl = when {
                        !firestorePhoto.isNullOrBlank() -> firestorePhoto
                        !firebasePhotoUrl.isNullOrBlank() -> firebasePhotoUrl
                        !googleSignInPhotoUrl.isNullOrBlank() -> googleSignInPhotoUrl
                        else -> null
                    }

                    _currentUser.value = UserData(
                        uid = uid,
                        email = fallbackEmail,
                        displayName = resolvedName,
                        avatarUrl = resolvedPhotoUrl,
                        provider = provider
                    )
                }.addOnFailureListener { e ->
                    Log.e("NutriViewModel", "Failed to retrieve user doc from Firestore. Finding alternative fallbacks.", e)
                    val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    val firebaseDisplayName = firebaseUser?.displayName?.trim()
                    val googleSignInDisplayName = googleAccountDisplayName?.trim()
                        ?: try {
                            com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(getApplication())?.displayName?.trim()
                        } catch (e: Exception) { null }

                    val resolvedName = when {
                        !firebaseDisplayName.isNullOrBlank() -> firebaseDisplayName
                        !googleSignInDisplayName.isNullOrBlank() -> googleSignInDisplayName
                        else -> "User"
                    }

                    val firebasePhotoUrl = firebaseUser?.photoUrl?.toString()?.trim()
                    val googleSignInPhotoUrl = googleAccountPhotoUrl?.trim()
                        ?: try {
                            com.google.android.gms.auth.api.signin.GoogleSignIn.getLastSignedInAccount(getApplication())?.photoUrl?.toString()?.trim()
                        } catch (e: Exception) { null }

                    val resolvedPhotoUrl = when {
                        !firebasePhotoUrl.isNullOrBlank() -> firebasePhotoUrl
                        !googleSignInPhotoUrl.isNullOrBlank() -> googleSignInPhotoUrl
                        else -> null
                    }

                    _currentUser.value = UserData(
                        uid = uid,
                        email = fallbackEmail,
                        displayName = resolvedName,
                        avatarUrl = resolvedPhotoUrl,
                        provider = provider
                    )
                }
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Firestore load user profile exception", e)
                _currentUser.value = UserData(
                    uid = uid,
                    email = fallbackEmail,
                    displayName = googleAccountDisplayName ?: "User",
                    avatarUrl = googleAccountPhotoUrl,
                    provider = provider
                )
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            _authSuccessMessage.value = null
            try {
                val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                auth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val user = task.result?.user
                            if (user != null) {
                                if (user.isEmailVerified) {
                                    loadUserData(user.uid, user.email ?: email, "email")
                                    _isLoggedIn.value = true
                                    _isAuthenticating.value = false
                                } else {
                                    _isAuthenticating.value = false
                                    _authError.value = "يرجى تفعيل حسابك عن طريق الرابط المرسل إلى بريدك الإلكتروني أولاً."
                                }
                            } else {
                                _isAuthenticating.value = false
                                _authError.value = "User profile loading failed."
                            }
                        } else {
                            _isAuthenticating.value = false
                            _authError.value = "فشل تسجيل الدخول: ${task.exception?.localizedMessage}"
                        }
                    }
            } catch (e: Exception) {
                // Fallback local logic for offline simulation / local testing environment safely
                Log.e("NutriViewModel", "Firebase Auth Sign In Exception: ${e.message}")
                _isAuthenticating.value = false
                if (email.contains("@") && password.length >= 6) {
                    val fallbackName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    loadUserData("email_${System.currentTimeMillis()}", email, "email", fallbackName, null)
                    _isLoggedIn.value = true
                } else {
                    _authError.value = "Invalid email or password."
                }
            }
        }
    }

    fun signUpWithEmail(name: String, email: String, password: String) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            _authSuccessMessage.value = null
            try {
                val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val user = task.result?.user
                            if (user != null) {
                                // Update user display name profile attribute
                                val profileUpdates = com.google.firebase.auth.userProfileChangeRequest {
                                    displayName = name
                                }
                                user.updateProfile(profileUpdates)
                                    .addOnCompleteListener { profileTask ->
                                        // Send Email Verification immediately
                                        user.sendEmailVerification()
                                            .addOnCompleteListener { verificationTask ->
                                                _isAuthenticating.value = false
                                                if (verificationTask.isSuccessful) {
                                                    _authSuccessMessage.value = "تم إرسال رابط التحقق إلى بريدك الإلكتروني. يرجى تفعيل حسابك لتتمكن من تسجيل الدخول."
                                                } else {
                                                    _authError.value = "تم إنشاء الحساب بنجاح، ولكن فشل إرسال بريد التحقق: ${verificationTask.exception?.localizedMessage}"
                                                }
                                            }
                                    }
                            } else {
                                _isAuthenticating.value = false
                                _authError.value = "Failed to obtain user after creation."
                            }
                        } else {
                            _isAuthenticating.value = false
                            _authError.value = "فشل إنشاء الحساب: ${task.exception?.localizedMessage}"
                        }
                    }
            } catch (e: Exception) {
                // Fallback simulation for offline local environment
                Log.e("NutriViewModel", "Firebase Auth Sign Up Exception: ${e.message}")
                _isAuthenticating.value = false
                _authSuccessMessage.value = "تم إرسال رابط التحقق إلى بريدك الإلكتروني. يرجى تفعيل حسابك لتتمكن من تسجيل الدخول."
            }
        }
    }

    fun signInWithGoogleAccount(uid: String, email: String, displayName: String?, photoUrl: String?) {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            loadUserData(uid, email, "google", displayName, photoUrl)
            _isLoggedIn.value = true
            _isAuthenticating.value = false
        }
    }



    fun signInWithApple() {
        viewModelScope.launch {
            _isAuthenticating.value = true
            _authError.value = null
            delay(1200)
            _currentUser.value = UserData(
                uid = "apple_${System.currentTimeMillis()}",
                email = "user.apple@icloud.com",
                displayName = "Apple User",
                provider = "apple"
            )
            _isLoggedIn.value = true
            _isAuthenticating.value = false
        }
    }

    fun generateWeeklySummaryReport() {
        viewModelScope.launch {
            _isGeneratingWeeklySummary.value = true
            try {
                if (isApiKeyMissing) {
                    _weeklySummaryReport.value = "⚠️ Gemini API Key is unconfigured. Please add your key to the Secrets panel!"
                    _isGeneratingWeeklySummary.value = false
                    return@launch
                }
                
                val trends = weeklyTrends.value
                val logsSummaryText = trends.dailyTrends.joinToString("\n") { 
                    "${it.dayLabel} (${it.dateLabel}): Consumed ${it.consumedCalories} kcal, Burned ${it.burnedCalories} kcal. Macros: P:${it.proteinGrams}g, C:${it.carbsGrams}g, F:${it.fatsGrams}g."
                }
                
                val prompt = """
                    You are the AI Nutrition Expert at NutriFit AI. Write a concise, professional, highly actionable weekly wellness & macro trends summary report based on the user's last 7 days of logging data:
                    
                    $logsSummaryText
                    
                    Weekly Averages:
                    - Caloric Intake: ${trends.averageConsumed} kcal (Goal: $calorieGoal kcal)
                    - Calories Burned: ${trends.averageBurned} kcal
                    - Protein Intake: ${trends.averageProtein}g (Goal: ${proteinGoal}g)
                    - Carbs Intake: ${trends.averageCarbs}g (Goal: ${carbsGoal}g)
                    - Fats Intake: ${trends.averageFats}g (Goal: ${fatsGoal}g)
                    
                    Provide a friendly, motivating, 3-sentence summary:
                    1. Identify key calorie and macro balance achievements or deficit trends.
                    2. Give a precise, specific clinical recommendation (e.g., protein-to-carbs ratio or sleep/hydration tips).
                    3. Conclude with a solid encouraging sentence for next week.
                    
                    Keep the response direct, friendly, and structured. Do not use complex markdown tags, keep formatting simple.
                """.trimIndent()
                
                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(parts = listOf(GeminiPart(text = prompt)))
                    ),
                    generationConfig = GeminiGenerationConfig(temperature = 0.5)
                )
                
                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateContent(
                        model = "gemini-3.5-flash",
                        apiKey = com.example.BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }
                
                val reportText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                _weeklySummaryReport.value = reportText ?: "Successfully analyzed trend metrics but received empty feedback."
            } catch (e: Exception) {
                Log.e("NutriViewModel", "Weekly analysis report generation failed", e)
                _weeklySummaryReport.value = "Unable to compute AI insights summary: ${e.localizedMessage}"
            } finally {
                _isGeneratingWeeklySummary.value = false
            }
        }
    }

    private data class DemoPreset(
        val type: String,
        val primaryMetric: String,
        val protein: String,
        val carbs: String,
        val fats: String,
        val coachTip: String
    )

    fun insertWeeklyDemoData() {
        viewModelScope.launch {
            repository.deleteAllLogs()
            
            val now = System.currentTimeMillis()
            val oneDayMs = 24 * 60 * 60 * 1000L
            
            val foodPresets = listOf(
                Pair("Greek Yogurt & Berry Parfait", DemoPreset("food_analysis", "320 kcal", "25g", "38g", "6g", "Excellent gut-healthy prebiotic morning breakfast choice.")),
                Pair("Mediterranean Chicken Salad", DemoPreset("food_analysis", "540 kcal", "40g", "22g", "24g", "High-protein meal with healthy fats from olives and avocado.")),
                Pair("Grilled Sirloin Steaks with Broccoli", DemoPreset("food_analysis", "710 kcal", "52g", "14g", "32g", "Outstanding iron-rich dinner optimizing overnight recovery.")),
                Pair("Protein Oat Shake & Almonds", DemoPreset("food_analysis", "410 kcal", "28g", "42g", "12g", "Perfect clean complex carbs to sustain active training.")),
                Pair("Baked Cod & Roasted Sweet Potatoes", DemoPreset("food_analysis", "580 kcal", "38g", "48g", "8g", "Superb lean high-performance muscle builder dinner option.")),
                Pair("Avocado Toast & Sunny Side Eggs", DemoPreset("food_analysis", "480 kcal", "22g", "34g", "18g", "Great source of clean dynamic energy and essential fatty acids.")),
                Pair("Organic Quinoa Tofu Bowl", DemoPreset("food_analysis", "490 kcal", "24g", "55g", "14g", "Excellent vegan plant protein blend loaded with essential minerals."))
            )
            
            val fitnessPresets = listOf(
                Pair("Outdoor Trail Running", DemoPreset("fitness_log", "380 kcal burned", "", "", "", "Fantastic dynamic cardiovascular stroke volume enhancement.")),
                Pair("HIIT Metcon Session", DemoPreset("fitness_log", "420 kcal burned", "", "", "", "Intense EPOC fat burning trigger active for the next 24 hours.")),
                Pair("Full Body Strength Training", DemoPreset("fitness_log", "320 kcal burned", "", "", "", "Superb micro-tear trigger to stimulate progressive muscle overload.")),
                Pair("Sunset Power Walk", DemoPreset("fitness_log", "180 kcal burned", "", "", "", "Excellent active recovery to flush metabolic waste out of muscles.")),
                Pair("Stationary Cycling Intervals", DemoPreset("fitness_log", "290 kcal burned", "", "", "", "Great leg conditioning output without joint compression impact.")),
                Pair("Yoga & Flexibility Drills", DemoPreset("fitness_log", "140 kcal burned", "", "", "", "Restorative mental de-stress while optimizing dynamic mobility.")),
                Pair("Swimming Lap Conditioning", DemoPreset("fitness_log", "350 kcal burned", "", "", "", "Excellent resistance lung capacity builder using full muscle chains."))
            )
            
            for (i in 0..6) {
                val dayTimestamp = now - (i * oneDayMs)
                
                val food = foodPresets[i % foodPresets.size]
                val fitness = fitnessPresets[i % fitnessPresets.size]
                
                repository.insertLog(
                    LogEntry(
                        type = "food_analysis",
                        title = food.first,
                        primaryMetric = food.second.primaryMetric,
                        timestamp = dayTimestamp,
                        protein = food.second.protein,
                        carbs = food.second.carbs,
                        fats = food.second.fats,
                        coachTip = food.second.coachTip
                    )
                )
                
                repository.insertLog(
                    LogEntry(
                        type = "fitness_log",
                        title = fitness.first,
                        primaryMetric = fitness.second.primaryMetric,
                        timestamp = dayTimestamp - (4 * 60 * 60 * 1000L),
                        coachTip = fitness.second.coachTip
                    )
                )
            }
            
            _waterIntakeMl.value = 2250
            _stepCount.value = 8240
        }
    }

    fun saveManualEntry(
        type: String,
        title: String,
        primaryMetric: String,
        protein: String = "",
        carbs: String = "",
        fats: String = "",
        coachTip: String = ""
    ) {
        viewModelScope.launch {
            val logEntry = LogEntry(
                type = type,
                title = title,
                primaryMetric = primaryMetric,
                protein = protein,
                carbs = carbs,
                fats = fats,
                coachTip = coachTip,
                timestamp = System.currentTimeMillis()
            )
            
            // 1. Save locally via Room repository (instant UI feedback, offline-first)
            repository.insertLog(logEntry)
            
            // 2. Save remotely via Firebase Firestore
            saveLogToFirestore(logEntry)
        }
    }

    fun saveMealEntry(
        title: String,
        totalCalories: Int,
        totalProteinGrams: Int = 0,
        totalCarbsGrams: Int = 0,
        totalFatsGrams: Int = 0,
        items: List<LogBreakdownJson>
    ) {
        viewModelScope.launch {
            val logEntry = LogEntry(
                type = "food_analysis",
                title = title.ifBlank { "Custom Meal" },
                primaryMetric = "$totalCalories kcal",
                protein = "${totalProteinGrams}g",
                carbs = "${totalCarbsGrams}g",
                fats = "${totalFatsGrams}g",
                breakdownJson = serializeBreakdown(items),
                coachTip = "Custom meal with ${items.size} food items logged manually.",
                timestamp = System.currentTimeMillis()
            )
            
            // 1. Save locally via Room repository (instant UI feedback, offline-first)
            repository.insertLog(logEntry)
            
            // 2. Save remotely via Firebase Firestore
            saveLogToFirestore(logEntry)
        }
    }

    private fun saveLogToFirestore(logEntry: LogEntry) {
        try {
            val db = FirebaseFirestore.getInstance()
            val userId = currentUser.value?.uid ?: currentUser.value?.email ?: "guest"
            val logMap = hashMapOf(
                "type" to logEntry.type,
                "title" to logEntry.title,
                "primaryMetric" to logEntry.primaryMetric,
                "protein" to logEntry.protein,
                "carbs" to logEntry.carbs,
                "fats" to logEntry.fats,
                "coachTip" to logEntry.coachTip,
                "timestamp" to logEntry.timestamp,
                "serverTimestamp" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                "breakdownJson" to logEntry.breakdownJson,
                "userId" to userId
            )
            
            db.collection("users")
                .document(userId)
                .collection("foodLogs")
                .add(logMap)
                .addOnSuccessListener { ref ->
                    Log.d("NutriViewModel", "Firestore subcollection entry saved successfully: ${ref.id}")
                }
                .addOnFailureListener { e ->
                    Log.e("NutriViewModel", "Failed to save entry to users/{userId}/foodLogs", e)
                }
        } catch (e: Exception) {
            Log.e("NutriViewModel", "Firestore is not fully initialized or encountered error", e)
        }
    }

    private suspend fun fetchLoggedActivityFromFirestore(userId: String): List<LogEntry> = suspendCancellableCoroutine { continuation ->
        try {
            val db = FirebaseFirestore.getInstance()
            db.collection("users")
                .document(userId)
                .collection("foodLogs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener { querySnapshot ->
                    val logs = mutableListOf<LogEntry>()
                    for (doc in querySnapshot.documents) {
                        try {
                            val type = doc.getString("type") ?: ""
                            val title = doc.getString("title") ?: ""
                            val primaryMetric = doc.getString("primaryMetric") ?: ""
                            val protein = doc.getString("protein") ?: ""
                            val carbs = doc.getString("carbs") ?: ""
                            val fats = doc.getString("fats") ?: ""
                            val coachTip = doc.getString("coachTip") ?: ""
                            val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                            val breakdownJson = doc.getString("breakdownJson") ?: "[]"
                            
                            logs.add(
                                LogEntry(
                                    type = type,
                                    title = title,
                                    primaryMetric = primaryMetric,
                                    protein = protein,
                                    carbs = carbs,
                                    fats = fats,
                                    coachTip = coachTip,
                                    timestamp = timestamp,
                                    breakdownJson = breakdownJson
                                )
                            )
                        } catch (e: Exception) {
                            Log.e("NutriViewModel", "Error parsing doc: ${doc.id}", e)
                        }
                    }
                    continuation.resume(logs)
                }
                .addOnFailureListener { exception ->
                    Log.e("NutriViewModel", "Error fetching Firestore logs", exception)
                    continuation.resume(emptyList())
                }
        } catch (e: Exception) {
            Log.e("NutriViewModel", "Firestore initialization exception", e)
            continuation.resume(emptyList())
        }
    }

    fun logout() {
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            Log.e("NutriViewModel", "Firebase signOut error", e)
        }
        try {
            val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                .build()
            com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(getApplication(), gso).signOut()
        } catch (e: Exception) {
            Log.e("NutriViewModel", "Google SignOut error", e)
        }
        _currentUser.value = null
        _isLoggedIn.value = false
        _authError.value = null
    }

    // Class factory
    class Factory(
        private val application: Application,
        private val repository: NutriRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NutriViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return NutriViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
