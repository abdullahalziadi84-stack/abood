package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "log_entries")
data class LogEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "food_analysis" or "fitness_log"
    val title: String,
    val primaryMetric: String, // Let's keep total calories here like "650 kcal"
    val timestamp: Long = System.currentTimeMillis(),
    val protein: String = "",
    val carbs: String = "",
    val fats: String = "",
    val breakdownJson: String = "[]", // Stores the array of items in JSON format
    val coachTip: String = ""
)
