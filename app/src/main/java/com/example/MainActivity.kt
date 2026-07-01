package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.data.AppDatabase
import com.example.data.NutriRepository
import com.example.ui.screens.MainContainer
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NutriViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Firebase securely using environment variables / BuildConfig
        try {
            val apiKey = BuildConfig.FIREBASE_API_KEY
            val appId = BuildConfig.FIREBASE_APP_ID
            val projectId = BuildConfig.FIREBASE_PROJECT_ID
            val storageBucket = BuildConfig.FIREBASE_STORAGE_BUCKET
            val messagingSenderId = BuildConfig.FIREBASE_MESSAGING_SENDER_ID
            
            // Log verification state safely (avoiding printing actual api keys completely)
            android.util.Log.d("MainActivity", "Loading Firebase credentials from BuildConfig... API Key: ${if (apiKey.startsWith("YOUR_")) "using default placeholder" else "secured custom value"}")

            if (apiKey.isNotBlank() && !apiKey.startsWith("YOUR_") && appId.isNotBlank() && !appId.startsWith("YOUR_")) {
                val options = FirebaseOptions.Builder()
                    .setApiKey(apiKey)
                    .setApplicationId(appId)
                    .setProjectId(projectId)
                    .setStorageBucket(storageBucket)
                    .setGcmSenderId(messagingSenderId)
                    .build()
                
                FirebaseApp.initializeApp(this, options)
                android.util.Log.i("MainActivity", "Firebase initialized successfully with secure custom options.")
            } else {
                android.util.Log.w("MainActivity", "No valid Firebase custom credentials detected. Falling back to default initialization.")
                FirebaseApp.initializeApp(this)
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Secure Firebase initialization failed: ${e.message}. Attempting fallback initialization...")
            try {
                FirebaseApp.initializeApp(this)
            } catch (fallbackEx: Exception) {
                android.util.Log.e("MainActivity", "Fallback Firebase initialization failed: ${fallbackEx.message}")
            }
        }
        
        // Initialize Room Database & Repositories
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = NutriRepository(database.logEntryDao(), database.chatMessageDao(), database.weightRecordDao())
        
        // Instantiate the ViewModel
        val viewModel: NutriViewModel by viewModels {
            NutriViewModel.Factory(application, repository)
        }

        enableEdgeToEdge()
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            MyApplicationTheme(darkTheme = isDarkMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isDarkMode) Color(0xFF121212) else Color(0xFFECEFF1)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 480.dp)
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        MainContainer(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
