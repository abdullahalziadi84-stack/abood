package com.example.data

import com.example.data.dao.ChatMessageDao
import com.example.data.dao.LogEntryDao
import com.example.data.dao.WeightRecordDao
import com.example.data.model.ChatMessage
import com.example.data.model.LogEntry
import com.example.data.model.WeightRecord
import kotlinx.coroutines.flow.Flow

class NutriRepository(
    private val logEntryDao: LogEntryDao,
    private val chatMessageDao: ChatMessageDao,
    private val weightRecordDao: WeightRecordDao
) {
    val allLogs: Flow<List<LogEntry>> = logEntryDao.getAllLogs()
    val allMessages: Flow<List<ChatMessage>> = chatMessageDao.getAllMessages()
    val allWeightsAsc: Flow<List<WeightRecord>> = weightRecordDao.getAllWeightsAsc()
    val allWeightsDesc: Flow<List<WeightRecord>> = weightRecordDao.getAllWeightsDesc()

    suspend fun insertWeight(weightRecord: WeightRecord) {
        weightRecordDao.insert(weightRecord)
    }

    suspend fun deleteWeightById(id: Int) {
        weightRecordDao.deleteById(id)
    }

    suspend fun deleteAllWeights() {
        weightRecordDao.deleteAll()
    }

    suspend fun insertLog(logEntry: LogEntry) {
        logEntryDao.insert(logEntry)
    }

    suspend fun deleteLogById(id: Int) {
        logEntryDao.deleteById(id)
    }

    suspend fun deleteAllLogs() {
        logEntryDao.deleteAll()
    }

    suspend fun insertMessage(message: ChatMessage) {
        chatMessageDao.insert(message)
    }

    suspend fun clearChat() {
        chatMessageDao.deleteAll()
    }
}
